package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.concordance.assay.TabletOutputs;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A town shop's screen. The client lists the shop's offers from {@link TownShops} for the theme the shop opened in; the
 * player's Jugs come down as menu data. Buying and selling are menu buttons (vanilla's container button packet): button
 * {@code i} buys offer {@code i} of the shop's sales in that theme, button {@link #SELL_BASE}{@code + i} sells offer
 * {@code i} of what it buys. The server checks everything again: the shopkeeper still near ({@link TownShops#tradeRange}),
 * the offer still on sale, the price, the player's Jugs and items, and at most one trade every {@link #MIN_TICKS} ticks.
 * A shop trades only in its hours ({@link TownShops.Shop#openAt}). At any hour an innkeeper opens the essentials
 * counter, which lists and sells only the General Store's essentials, at its prices, and buys nothing.
 */
public class ShopMenu extends AbstractContainerMenu {
	public static final int SELL_BASE = 64;
	public static final int MIN_TICKS = 2;
	private static final Map<UUID, Long> LAST_TRADE = new HashMap<>();

	/** What the client is told when a shop opens: which shop, its theme, the shopkeeper, and whether only its essentials. */
	public record Opening(String shop, String theme, int keeper, boolean essentials) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Opening> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Opening::shop, ByteBufCodecs.STRING_UTF8, Opening::theme, ByteBufCodecs.VAR_INT, Opening::keeper,
				ByteBufCodecs.BOOL, Opening::essentials, Opening::new);

		/** The whole shop. */
		public Opening(String shop, String theme, int keeper) {
			this(shop, theme, keeper, false);
		}
	}

	public final Opening opening;
	private final ContainerData data;
	private final @Nullable Townsfolk keeper;
	private final Player customer;
	private boolean closed;

	/** Client side. */
	public ShopMenu(int containerId, Inventory inventory, Opening opening) {
		this(containerId, inventory, opening, new SimpleContainerData(2), null);
	}

	private ShopMenu(int containerId, Inventory inventory, Opening opening, ContainerData data, @Nullable Townsfolk keeper) {
		super(JugcraftTown.SHOP_MENU, containerId);
		this.opening = opening;
		this.data = data;
		this.keeper = keeper;
		this.customer = inventory.player;
		addDataSlots(data);
	}

	/** Opens a shopkeeper's shop for a player (server side). */
	public static void open(ServerPlayer player, Townsfolk keeper) {
		TownShops.Shop shop = counter(keeper);
		if (shop != null) {
			open(player, keeper, shop, false, Component.translatable("shop.jugcraft." + shop.id()));
		}
	}

	/** Opens the essentials counter (an innkeeper's, at any hour) for a player (server side). */
	public static void openEssentials(ServerPlayer player, Townsfolk keeper) {
		TownShops.Shop shop = TownShops.get().essentialsShop();
		if (shop != null) {
			open(player, keeper, shop, true, Component.translatable("screen.jugcraft.shop.essentials"));
		}
	}

	/** The server's menu for a keeper's shop, or (with {@code essentials}) for the essentials counter; null if none. */
	public static @Nullable ShopMenu serve(int containerId, ServerPlayer player, Townsfolk keeper, boolean essentials) {
		TownShops.Shop shop = essentials ? TownShops.get().essentialsShop() : counter(keeper);
		return shop == null || !serves(keeper, shop) ? null : new ShopMenu(containerId, player.getInventory(),
				new Opening(shop.id(), TownDecor.theme(), keeper.getId(), essentials), balanceData(player.level().getServer(), player.getUUID()), keeper);
	}

	private static void open(ServerPlayer player, Townsfolk keeper, TownShops.Shop shop, boolean essentials, Component title) {
		if (!serves(keeper, shop)) return;
		Opening opening = new Opening(shop.id(), TownDecor.theme(), keeper.getId(), essentials);
		MinecraftServer server = player.level().getServer();
		player.openMenu(new ExtendedMenuProvider<Opening>() {
			@Override
			public Opening getScreenOpeningData(ServerPlayer p) {
				return opening;
			}

			@Override
			public Component getDisplayName() {
				return title;
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player p) {
				return new ShopMenu(containerId, inventory, opening, balanceData(server, p.getUUID()), keeper);
			}
		});
	}

	/** Keep the original resident IDs, work schedules and ordinary conversation. */
	static TownShops.@Nullable Shop counter(Townsfolk keeper) {
        return TownShops.get().shop(counterId(keeper.role(),keeper.shop()));
    }

    static String counterId(String role,String shop) {
		return switch (role) {
			case "baker" -> "bakery_counter";
			case "innkeeper" -> "tavern_supper";
			default -> shop;
		};
	}

	private static boolean serves(Townsfolk keeper, TownShops.Shop shop) {
		if (shop.id().equals("bakery_counter")) return keeper.role().equals("baker");
		if (shop.id().equals("tavern_supper")) return keeper.role().equals("innkeeper");
		return !DeepsteadWares.isGuildShop(shop.id()) || keeper instanceof DeepsteadDwarf dwarf
				&& dwarf.isMerchant() && shop.id().equals(keeper.shop());
	}

	@Override public void removed(Player player) {
		closed = true;
		super.removed(player);
	}

	/** A player's Jugs as two 16-bit menu values (menu data travels as shorts). */
	static ContainerData balanceData(MinecraftServer server, UUID player) {
		return new ContainerData() {
			@Override
			public int get(int index) {
				long balance = Jugs.balance(server, player);
				return (int) ((index == 0 ? balance : balance >>> 16) & 0xFFFF);
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return 2;
			}
		};
	}

	/** The player's Jugs as the client last heard. */
	public long balance() {
		return (data.get(0) & 0xFFFFL) | ((data.get(1) & 0xFFFFL) << 16);
	}

	public TownShops.@Nullable Shop shop() {
		return TownShops.get().shop(opening.shop());
	}

	/** The offers on sale, as listed (in the theme the shop opened in; only its essentials at the essentials counter). */
	public List<TownShops.Offer> sales() {
		TownShops.Shop shop = shop();
		return shop == null ? List.of() : opening.essentials() ? shop.essentialsIn(opening.theme()) : shop.sellsIn(opening.theme());
	}

	/** What the shop buys (nothing at the essentials counter). */
	public List<TownShops.Offer> purchases() {
		TownShops.Shop shop = shop();
		return shop == null || opening.essentials() ? List.of() : shop.buys();
	}

	@Override
	public boolean stillValid(Player player) {
		if (closed || customer != player || !player.isAlive() || player.isRemoved()) return false;
		if (keeper == null) {
			return true;
		}
		double range = TownShops.get().tradeRange;
		return keeper.isAlive() && keeper.level() == player.level() && !player.isSpectator()
				&& shop() != null && serves(keeper, shop())
				&& keeper.distanceToSqr(player) <= range * range;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (!(player instanceof ServerPlayer server) || keeper == null || !stillValid(player)) {
			return false;
		}
        if (id == TownMentors.LESSON_BUTTON) return TownMentors.consult(server, keeper);
		long now = server.level().getGameTime();
		Long last = LAST_TRADE.get(player.getUUID());
		if (last != null && now - last < MIN_TICKS && now >= last) {
			return false;
		}
		LAST_TRADE.put(player.getUUID(), now);
		TownShops.Shop shop = shop();
		if (shop == null) {
			return false;
		}
		// A shop left open past closing trades no more; the essentials counter never shuts.
		if (!opening.essentials() && !shop.openAt(keeper.clockTime())) {
			server.sendOverlayMessage(Component.translatable("message.jugcraft.shop.closed_now", TownRoutine.clock(shop.opens())));
			return false;
		}
		if (id >= 0 && id < SELL_BASE) {
			List<TownShops.Offer> sales = sales();
			if (id >= sales.size()) return false;
			var offer = sales.get(id);
			if ((DeepsteadWares.isGuildShop(opening.shop()) || opening.shop().equals("bakery_counter")
					|| opening.shop().equals("tavern_supper")) && !roomFor(server, offer)) {
				server.sendOverlayMessage(Component.translatable("message.jugcraft.guild_shop.full"));
				return false;
			}
			return buy(server, offer);
		}
		List<TownShops.Offer> purchases = purchases();
		int index = id - SELL_BASE;
		return index >= 0 && index < purchases.size() && sell(server, purchases.get(index));
	}

	private static boolean roomFor(ServerPlayer player, TownShops.Offer offer) {
		var wares = new ItemStack(offer.itemType());
		int needed = offer.count();
		for (ItemStack slot : player.getInventory().getNonEquipmentItems()) {
			if (slot.isEmpty()) needed -= wares.getMaxStackSize();
			else if (ItemStack.isSameItemSameComponents(slot, wares)) needed -= wares.getMaxStackSize() - slot.getCount();
			if (needed <= 0) return true;
		}
		return false;
	}

	/** The player buys an offer: the shop must still have it on sale today, and the player must have the Jugs. */
	public static boolean buy(ServerPlayer player, TownShops.Offer offer) {
		MinecraftServer server = player.level().getServer();
		if (!offer.onSale(TownDecor.theme())) {
			player.sendOverlayMessage(Component.translatable("message.jugcraft.shop.out_of_season"));
			return false;
		}
		Item item = offer.itemType();
		if (item == Items.AIR) {
			return false;
		}
		if (!Jugs.take(server, player.getUUID(), offer.price())) {
			player.sendOverlayMessage(Component.translatable("message.jugcraft.shop.too_few_jugs", offer.price()));
			return false;
		}
		int left = offer.count();
		int max = new ItemStack(item).getMaxStackSize();
		while (left > 0) {
			ItemStack stack = new ItemStack(item, Math.min(left, max));
			left -= stack.getCount();
			// Into the inventory, or dropped at the player's feet if it is full.
			player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, 1.0F);
		player.sendOverlayMessage(Component.translatable("message.jugcraft.shop.bought", offer.count(), new ItemStack(item).getHoverName(),
				offer.price()));
		return true;
	}

	/**
	 * Whether the town refuses to pay Jugs for {@code item}: anything the transmutation tablet, condensers or density gems
	 * may form ({@link TabletOutputs#ALLOWED}). Essence is renewable (collectors make it from daylight) and any dissolved
	 * item turns into it, so paying Jugs for a formable supply would turn essence into currency, which the convenience-only
	 * output rule forbids (docs/features/convenience-transmutation.md). Read live, so a data pack that widens the tag also
	 * narrows what the town buys.
	 */
	public static boolean transmutable(Item item) {
		return item != Items.AIR && new ItemStack(item).is(TabletOutputs.ALLOWED);
	}

	/** The player sells to the shop: they must carry the whole count, and their Jugs must not pass the maximum. */
	public static boolean sell(ServerPlayer player, TownShops.Offer offer) {
		MinecraftServer server = player.level().getServer();
		Item item = offer.itemType();
		if (item == Items.AIR) {
			return false;
		}
		if (transmutable(item)) {
			player.sendOverlayMessage(Component.translatableWithFallback("message.jugcraft.shop.transmutable",
					"The town does not buy %s: transmutation can make it", new ItemStack(item).getHoverName()));
			return false;
		}
		Inventory inventory = player.getInventory();
		int have = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(item)) {
				have += inventory.getItem(slot).getCount();
			}
		}
		if (have < offer.count()) {
			player.sendOverlayMessage(Component.translatable("message.jugcraft.shop.too_few_items", offer.count(), new ItemStack(item).getHoverName()));
			return false;
		}
		if (Jugs.balance(server, player.getUUID()) + offer.price() > TownShops.get().maxBalance) {
			player.sendOverlayMessage(Component.translatable("message.jugcraft.shop.purse_full"));
			return false;
		}
		int left = offer.count();
		for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(item)) {
				int take = Math.min(left, stack.getCount());
				stack.shrink(take);
				left -= take;
			}
		}
		inventory.setChanged();
		Jugs.add(server, player.getUUID(), offer.price());
		player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, 1.1F);
		player.sendOverlayMessage(Component.translatable("message.jugcraft.shop.sold", offer.count(), new ItemStack(item).getHoverName(),
				offer.price()));
		return true;
	}

	/** Forgets rate-limit records (when the server stops). */
	public static void clear() {
		LAST_TRADE.clear();
	}
}
