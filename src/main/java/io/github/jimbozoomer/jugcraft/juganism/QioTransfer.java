package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.gamerules.GameRules;

/** Optional recipe viewers send a recipe ID. All matching, amounts and item moves
 * are decided by the server against the current grid, frequency and inventory. */
public final class QioTransfer {
    private QioTransfer() {}

    public record Request(int menu, int tab, int frequency, Identifier recipe, boolean maximum)
            implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Jugcraft.id("qio_transfer"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> STREAM = new StreamCodec<>() {
            @Override public Request decode(RegistryFriendlyByteBuf in) {
                return new Request(in.readVarInt(), in.readUnsignedByte(), in.readUnsignedByte(),
                        in.readIdentifier(), in.readBoolean());
            }

            @Override public void encode(RegistryFriendlyByteBuf out, Request request) {
                out.writeVarInt(request.menu);
                out.writeByte(request.tab);
                out.writeByte(request.frequency);
                out.writeIdentifier(request.recipe);
                out.writeBoolean(request.maximum);
            }
        };

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.STREAM);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> {
            var player = context.player();
            if (RateGate.allow(player, "qio_transfer", 3)) transfer(player, request);
        });
    }

    static boolean transfer(ServerPlayer player, Request request) {
        if (!(player.containerMenu instanceof QioMenu menu) || menu.kind != QioBlock.Kind.DASHBOARD
                || menu.containerId != request.menu || !menu.stillValid(player) || !menu.getCarried().isEmpty()
                || !player.isAlive() || player.isSpectator()) return false;
        var bench = menu.workbench(request.tab, request.frequency);
        if (bench == null) return false;
        var level = player.level();
        var id = ResourceKey.create(Registries.RECIPE, request.recipe);
        var holder = level.getServer().getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe) || recipe.isSpecial()
                || !(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)
                || level.getGameRules().get(GameRules.LIMITED_CRAFTING) && !player.getRecipeBook().contains(id))
            return fail(player, "Select an available crafting recipe.");
        var placement = recipe.placementInfo();
        if (placement.isImpossibleToPlace()) return false;
        int width = recipe instanceof ShapedRecipe shape ? shape.getWidth() : 3;
        int cells = placement.slotsToIngredientIndex().size();
        if (width < 1 || width > 3 || cells == 0 || cells > width * 3) return false;

        var view = menu.stock();
        var available = new StackedItemContents();
        var old = new ItemStack[9];
        var bag = new ItemStack[36];
        for (int i = 0; i < old.length; i++) {
            old[i] = bench.grid.getItem(i).copy();
            if (plain(old[i])) available.accountStack(old[i]);
        }
        for (int i = 0; i < bag.length; i++) {
            bag[i] = player.getInventory().getItem(i).copy();
            if (plain(bag[i])) available.accountStack(bag[i]);
        }
        // Account only for the recipe's possible item types, independent of the size of the drive catalog.
        var seen = new HashSet<Item>();
        for (var ingredient : placement.ingredients()) ingredient.items().forEach(option -> {
            if (!seen.add(option.value())) return;
            var key = ItemVariant.of(option.value());
            int count = (int)Math.min(9 * 64, view.amount(key));
            if (count > 0 && plain(key.toStack())) available.accountStack(key.toStack(count), count);
        });

        var matched = new ArrayList<Item>();
        int amount = available.getBiggestCraftableStack(recipe, request.maximum ? 64 : 1, h -> matched.add(h.value()));
        if (amount == 0 || matched.isEmpty()) return fail(player, "Missing ingredients. Check QIO and your inventory.");
        for (var type : matched) amount = Math.min(amount, type.getDefaultInstance().getMaxStackSize());
        var grid = new ItemStack[9];
        Arrays.fill(grid, ItemStack.EMPTY);
        var withdraw = new LinkedHashMap<ItemVariant, Long>();
        for (int i = 0; i < cells; i++) {
            int index = placement.slotsToIngredientIndex().getInt(i);
            if (index == PlacementInfo.EMPTY_SLOT) continue;
            if (index < 0 || index >= matched.size()) return false;
            var item = matched.get(index);
            grid[i / width * 3 + i % width] = new ItemStack(item, amount);
            int left = consume(old, item, amount);
            var key = ItemVariant.of(item);
            long inDrive = Math.min(left, view.amount(key) - withdraw.getOrDefault(key, 0L));
            if (inDrive > 0) withdraw.merge(key, inDrive, Long::sum);
            if (consume(bag, item, left - (int)inDrive) != 0) return false;
        }
        var input = CraftingInput.of(3, 3, Arrays.asList(grid));
        if (!recipe.matches(input, level)) return fail(player, "This recipe needs manually selected ingredients.");
        var output = recipe.assemble(input);
        if (output.isEmpty() || !output.isItemEnabled(level.enabledFeatures())) return false;

        // Reserve space for leftovers before committing any withdrawal. Never use the
        // other two tabs, armor slots or the held portable dashboard as free space.
        var returns = new LinkedHashMap<ItemVariant, Long>();
        for (var stack : old) {
            if (stack.isEmpty()) continue;
            giveBack(bag, stack);
            if (!stack.isEmpty()) returns.merge(ItemVariant.of(stack), (long)stack.getCount(), Long::sum);
        }
        if (view.transfer(withdraw, returns, true) != QioStorage.Exchange.OK)
            return fail(player, "Make room for unused ingredients in your inventory or QIO.");
        var inv = player.getInventory();
        for (int i = 0; i < bag.length; i++)
            if (!ItemStack.matches(bag[i], inv.getItem(i))) inv.setItem(i, bag[i]);
        inv.setChanged();
        @SuppressWarnings("unchecked")
        var selected = (RecipeHolder<CraftingRecipe>)holder;
        bench.fill(player, grid, selected);
        menu.changedStock();
        return true;
    }

    // An automatic transfer must never spend a named, charged or otherwise customized part.
    private static boolean plain(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(Juganism.portableDashboard) && stack.getComponentsPatch().isEmpty();
    }

    private static int consume(ItemStack[] slots, Item item, int count) {
        for (var stack : slots) {
            if (count <= 0) break;
            if (!stack.is(item) || !plain(stack)) continue;
            int take = Math.min(count, stack.getCount());
            stack.shrink(take);
            count -= take;
        }
        return count;
    }

    private static void giveBack(ItemStack[] slots, ItemStack stack) {
        for (var other : slots) {
            if (other.isEmpty() || !ItemStack.isSameItemSameComponents(stack, other)) continue;
            int room = other.getMaxStackSize() - other.getCount();
            if (room > 0) other.grow(stack.split(room).getCount());
            if (stack.isEmpty()) return;
        }
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack.copy();
                stack.setCount(0);
                return;
            }
        }
    }

    private static boolean fail(ServerPlayer player, String reason) {
        player.sendOverlayMessage(Component.literal(reason));
        return false;
    }
}
