package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.juganism.QuantumMining.FILLER;

/** Separate shell inventories prevent a hopper on one socket reaching the other. */
record MinerPorts(DigitalMinerEntity miner, boolean input) implements WorldlyContainer {
    private static final int[] FEED = java.util.stream.IntStream.rangeClosed(0, MinerPlan.LIMIT).toArray();
    private static final int[] TAKE = java.util.stream.IntStream.range(0, DigitalMinerEntity.OUTPUTS).toArray();
    @Override public int getContainerSize() { return input ? FEED.length : TAKE.length; }
    @Override public int[] getSlotsForFace(Direction face) { return input ? FEED : TAKE; }
    @Override public boolean canPlaceItem(int i, ItemStack stack) { return input && i >= 0 && i < FEED.length && miner.canPlaceItem(FILLER + i, stack); }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction face) { return canPlaceItem(i, stack); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction face) { return !input; }
    @Override public boolean stillValid(Player player) { return miner.stillValid(player); }
    @Override public boolean isEmpty() {
        for (int i = 0; i < getContainerSize(); i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }
    @Override public void clearContent() { for (int i = 0; i < getContainerSize(); i++) setItem(i, ItemStack.EMPTY); }
    @Override public void setChanged() { miner.setChanged(); }
    @Override public ItemStack getItem(int i) { return miner.getItem(input ? FILLER + i : i); }
    @Override public ItemStack removeItem(int i, int n) { return miner.removeItem(input ? FILLER + i : i, n); }
    @Override public ItemStack removeItemNoUpdate(int i) { return miner.removeItemNoUpdate(input ? FILLER + i : i); }
    @Override public void setItem(int i, ItemStack stack) { miner.setItem(input ? FILLER + i : i, stack); }
}
