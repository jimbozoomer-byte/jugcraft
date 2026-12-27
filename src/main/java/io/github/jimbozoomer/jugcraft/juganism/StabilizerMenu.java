package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

public final class StabilizerMenu extends AbstractContainerMenu {
    public static final int TOGGLE = 25, RESET = 26, MAX = WorkshopTickets.OWNER_LIMIT;
    private static final StabilizerBlock.State[] STATES = StabilizerBlock.State.values();
    private final StabilizerBlock.@Nullable Controller controller;
    private final Player viewer;
    public final ChunkPos center;
    private final SimpleContainerData fields = new SimpleContainerData(5);

    StabilizerMenu(int id, Inventory inventory, BlockPos pos, StabilizerBlock.@Nullable Controller controller) {
        super(Juganism.stabilizerMenu, id);
        viewer = inventory.player;
        this.controller = controller;
        center = ChunkPos.containing(pos);
        addDataSlots(fields);
        refresh();
    }
    private void refresh() {
        if (controller == null) return;
        fields.set(0, (int)controller.energy.getAmount());
        fields.set(1, controller.selected & 0xffff);
        fields.set(2, controller.selected >>> 16);
        fields.set(3, controller.status.ordinal());
        fields.set(4, controller.enabled ? 1 : 0);
    }
    public int power() { return fields.get(0) & 0xffff; }
    private int mask() { return (fields.get(1) & 0xffff) | (fields.get(2) << 16); }
    public int count() { return Integer.bitCount(mask()); }
    public boolean selected(int index) { return (mask() & (1 << index)) != 0; }
    public boolean enabled() { return fields.get(4) != 0; }
    public StabilizerBlock.State status() { return STATES[Math.clamp(fields.get(3), 0, STATES.length - 1)]; }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        return viewer == player && player.isAlive()
                && (controller == null || player instanceof ServerPlayer server && controller.allowed(server));
    }
    @Override public boolean clickMenuButton(Player player, int command) {
        if (controller == null || !(player instanceof ServerPlayer server) || !stillValid(player)) return false;
        boolean result = controller.control(server, command);
        refresh();
        return result;
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
