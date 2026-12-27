package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.ReactorLogic.Mode;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Only open panels sample redstone. Reading the display never starts a plant. */
public final class ReactorLogicMenu extends AbstractContainerMenu {
    public static ExtendedMenuType<ReactorLogicMenu, Boolean> TYPE;
    private static final Mode[] OPTIONS = Mode.values();
    private final SimpleContainerData data = new SimpleContainerData(2);
    private final ReactorLogic.@Nullable Node node;
    private final Player viewer;
    public final boolean fusion;

    static void register() {
        TYPE = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("reactor_logic"),
                new ExtendedMenuType<>((id, inventory, fusion) -> new ReactorLogicMenu(id, inventory,
                        fusion, null), ByteBufCodecs.BOOL.cast()));
    }

    static void open(ServerPlayer player, ReactorLogic.Node node, boolean fusion) {
        player.openMenu(new ExtendedMenuProvider<Boolean>() {
            @Override public Component getDisplayName() { return node.getBlockState().getBlock().getName(); }
            @Override public Boolean getScreenOpeningData(ServerPlayer p) { return fusion; }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
                return new ReactorLogicMenu(id, inv, fusion, node);
            }
        });
    }

    private ReactorLogicMenu(int id, Inventory inv, boolean fusion, ReactorLogic.@Nullable Node node) {
        super(TYPE, id);
        this.fusion = fusion;
        this.node = node;
        viewer = inv.player;
        addDataSlots(data);
        refresh();
    }

    public Mode mode() { return OPTIONS[data.get(0)]; }
    public int signal() { return data.get(1) - 1; }

    private void refresh() {
        if (node != null && viewer instanceof ServerPlayer server && !node.isRemoved()
                && server.level() == node.getLevel() && server.level().hasChunkAt(node.getBlockPos())) {
            data.set(0, node.getBlockState().getValue(ReactorLogic.MODE).ordinal());
            data.set(1, node.reading(server.level()) + 1);
        }
    }

    @Override public void broadcastChanges() {
        if (viewer.tickCount % 4 == 0) refresh();
        super.broadcastChanges();
    }

    @Override public boolean stillValid(Player player) {
        if (player != viewer || !player.isAlive() || player.isSpectator()) return false;
        if (node == null) return player.level().isClientSide();
        var pos = node.getBlockPos();
        return player instanceof ServerPlayer server && !server.hasDisconnected() && !node.isRemoved()
                && player.level() == node.getLevel() && player.level().hasChunkAt(pos)
                && Container.stillValidBlockEntity(node, player) && player.isWithinBlockInteractionRange(pos, 1)
                && Juganism.canModify(player, player.level(), pos, Direction.UP, ItemStack.EMPTY);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (node == null || !(player instanceof ServerPlayer server)
                || id < 0 || id >= OPTIONS.length || !stillValid(player)) return false;
        node.select(server.level(), OPTIONS[id]);
        refresh();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
