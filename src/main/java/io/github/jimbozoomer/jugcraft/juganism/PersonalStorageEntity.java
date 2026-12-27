package io.github.jimbozoomer.jugcraft.juganism;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;

public final class PersonalStorageEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    static final int SIZE = 54;
    private static final int[] NONE = {};
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private @Nullable UUID owner;

    PersonalStorageEntity(BlockPos pos, BlockState state) {
        super(Juganism.personalStorageType, pos, state);
    }

    void assign(ServerPlayer player) {
        if (owner == null) {
            owner = player.getUUID();
            setChanged();
        }
    }

    @Override public boolean canOpen(Player player) {
        return !player.isSpectator() && (owner == null || player.getUUID().equals(owner)
                || level instanceof ServerLevel server && StorageTrust.get(server).admits(owner, player.getUUID()))
                && super.canOpen(player) && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    @Override public boolean stillValid(Player player) { return super.stillValid(player) && canOpen(player); }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean canPlaceItem(int i, ItemStack stack) { return PersonalStorageMenu.accepts(stack); }
    @Override public int[] getSlotsForFace(@Nullable Direction side) { return NONE; }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) { return false; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PersonalStorageMenu(id, inventory, this, -1);
    }

    @Override public void startOpen(ContainerUser user) { setOpen(true); }
    @Override public void stopOpen(ContainerUser user) { setOpen(false); }
    private void setOpen(boolean open) {
        if (!(level instanceof ServerLevel server) || isRemoved() || getBlockState().getValue(OPEN) == open) return;
        var state = getBlockState();
        boolean barrel = state.getBlock() == Juganism.personalBarrel;
        server.setBlock(worldPosition, state.setValue(OPEN, open), Block.UPDATE_CLIENTS);
        server.playSound(null, worldPosition, barrel
                ? (open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE)
                : (open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE), SoundSource.BLOCKS, .5F, 1F);
    }

    // The loot table copies the container once. Spilling it on removal would duplicate everything.
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {}

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (owner != null) components.set(Juganism.personalOwner, owner);
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        owner = components.get(Juganism.personalOwner);
    }
}
