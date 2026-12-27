package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The two upgrade slots are player-managed. Restoring a save or removing modules never sheds stored JE. */
public abstract class FluidWorkshopEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    private static final int[] NO_SLOTS = {};
    private NonNullList<ItemStack> items;
    protected final SimpleEnergyStorage energy;
    private final long capacity;
    private boolean restoring;

    protected FluidWorkshopEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int rate) {
        this(type, pos, state, capacity, rate, 2);
    }

    protected FluidWorkshopEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int rate, int slots) {
        this(type, pos, state, (long)capacity, rate, slots);
    }

    protected FluidWorkshopEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long capacity, int rate, int slots) {
        super(type, pos, state);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
        this.capacity = capacity;
        energy = new SimpleEnergyStorage(Math.max(capacity * 10L, rate * 100L), rate * 256L, 0,
                this::setChanged, this::ceiling);
    }

    private long ceiling() {
        return restoring ? Long.MAX_VALUE : Math.max(energy.getAmount(),
                bufferSize(WorkshopUpgrades.rates(getItem(0), getItem(1))));
    }

    protected long bufferSize(WorkshopUpgrades.Rates rates) {
        return capacity > Integer.MAX_VALUE ? (long)(capacity * rates.storage()) : rates.capacity((int)capacity);
    }
    net.fabricmc.fabric.api.transfer.v1.fluid.base.@Nullable SingleFluidStorage gauge(int index) { return null; }
    public SimpleEnergyStorage energy() { return energy; }
    @Override public int[] getSlotsForFace(@Nullable Direction side) { return NO_SLOTS; }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) { return false; }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, @Nullable Direction side) { return false; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        restoreEnergy(input.getLongOr("je", 0));
    }

    protected final void restoreEnergy(long amount) {
        restoring = true;
        try {
            energy.setAmount(amount);
        } finally {
            restoring = false;
        }
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putLong("je", energy.getAmount());
    }
}
