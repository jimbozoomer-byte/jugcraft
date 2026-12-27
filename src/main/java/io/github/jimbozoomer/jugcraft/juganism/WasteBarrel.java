package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/** Only the spent by-product clears. Keep usable waste for the advanced processing line. */
public final class WasteBarrel extends FacingWorkshopBlock implements FluidConnectable {
    private static final long CAPACITY = 512_000 * FissionPlant.MB;
    static final int INTERVAL = 1200;

    WasteBarrel(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Cell(pos, state); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) FluidNetworks.invalidate(level);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        FluidNetworks.invalidate(level);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Cell cell && cell.spent()
                && JugcraftConfig.isFeatureEnabled("machines")) {
            cell.storage.amount = Math.max(0, cell.storage.amount - FissionPlant.MB);
            if (cell.storage.amount == 0) cell.storage.variant = FluidVariant.blank();
            cell.changed();
        }
    }
    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel && !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
            return InteractionResult.FAIL;
        if (level.getBlockEntity(pos) instanceof Cell cell
                && FluidStorageUtil.interactWithFluidStorage(cell.storage, player, hand)) return InteractionResult.SUCCESS;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof Cell cell) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            var stored = StoredFluid.of(cell.storage);
            player.sendOverlayMessage(stored == null ? Component.literal("Empty   512,000 mB capacity")
                    : stored.describe().copy().append(cell.spent() ? "   Clearing 1 mB/min" : "   Stored"));
        }
        return InteractionResult.SUCCESS;
    }

    static final class Cell extends BlockEntity {
        final SingleFluidStorage storage = new SingleFluidStorage() {
            @Override protected long getCapacity(FluidVariant type) { return CAPACITY; }
            @Override protected boolean canInsert(FluidVariant type) {
                return JugcraftConfig.isFeatureEnabled("machines") && accepts(type);
            }
            @Override protected void onFinalCommit() { changed(); }
        };
        Cell(BlockPos pos, BlockState state) { super(Juganism.wasteType, pos, state); }
        private static boolean accepts(FluidVariant type) {
            return type.getFluid() == PetroFluids.GASES.get("nuclear_waste").fluid()
                    || type.getFluid() == PetroFluids.GASES.get("spent_nuclear_waste").fluid();
        }
        private boolean spent() {
            return storage.amount > 0 && storage.variant.getFluid() == PetroFluids.GASES.get("spent_nuclear_waste").fluid();
        }
        private void changed() {
            setChanged();
            if (spent() && level instanceof ServerLevel server && !isRemoved())
                server.scheduleTick(worldPosition, getBlockState().getBlock(), INTERVAL);
        }
        @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
            super.collectImplicitComponents(builder);
            var saved = StoredFluid.of(storage);
            if (saved != null) {
                builder.set(JugcraftFluids.STORED_FLUID, saved);
                builder.set(DataComponents.MAX_STACK_SIZE, 1);
            }
        }
        @Override protected void applyImplicitComponents(DataComponentGetter components) {
            super.applyImplicitComponents(components);
            var saved = components.get(JugcraftFluids.STORED_FLUID);
            if (saved != null && saved.amount() > 0 && accepts(saved.variant())) {
                saved.restore(storage);
                changed();
            }
        }
        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            storage.writeValue(output);
        }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            storage.readValue(input);
            if (storage.amount <= 0 || !accepts(storage.variant)) {
                storage.amount = 0;
                storage.variant = FluidVariant.blank();
            } else storage.amount = Math.min(storage.amount, CAPACITY);
        }
    }
}
