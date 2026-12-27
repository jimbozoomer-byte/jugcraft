package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Passive shells and internals. The control logic lives on one of the connected valves. */
public class SteamBlock extends Block {
    SteamBlock(Properties properties) { super(properties); }

    private void changed(ServerLevel level) {
        SteamPlant.invalidate(level);
        if (this instanceof Valve) FluidNetworks.invalidate(level);
        if (this instanceof BoilerValve) HeatConductor.invalidate(level);
        if (this instanceof PowerValve) EnergyNetworks.invalidate(level);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (level instanceof ServerLevel server && !previous.is(this)) changed(server);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        changed(level);
    }

    public static class Valve extends SteamBlock implements EntityBlock, FluidConnectable {
        Valve(Properties properties) { super(properties); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SteamPlant(pos, state); }
        @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            if (!(level instanceof ServerLevel server) || type != Juganism.steamPlantType) return null;
            return (world, pos, block, entity) -> ((SteamPlant)entity).tick(server);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
            if (level instanceof ServerLevel && !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
                return InteractionResult.FAIL;
            if (level.getBlockEntity(pos) instanceof SteamPlant plant
                    && FluidStorageUtil.interactWithFluidStorage(plant.port, player, hand)) return InteractionResult.SUCCESS;
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                             Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof SteamPlant plant) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
                plant.inspect(server);
            }
            return InteractionResult.SUCCESS;
        }
    }

    // Preserve the original lit flag for existing water and steam valves.
    public static final BooleanProperty COOLANT = BooleanProperty.create("coolant");
    static final class BoilerValve extends Valve {
        BoilerValve(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(COOLANT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT, COOLANT);
        }
    }

    static final class PowerValve extends Valve implements EnergyConnectable {
        PowerValve(Properties properties) { super(properties); }
    }

    /** A lit element switches off after its last heat pulse even if the boiler is dismantled. */
    static class Element extends SteamBlock {
        Element(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT)) {
                if (level.getBlockEntity(pos) instanceof Shaft shaft && shaft.until > level.getGameTime())
                    level.scheduleTick(pos, this, 20);
                else level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
            }
        }
    }

    public static final class Shaft extends BlockEntity {
        private long until;
        Shaft(BlockPos pos, BlockState state) { super(Juganism.turbineRotorType, pos, state); }
    }

    static void pulse(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof Element element)) return;
        if (level.getBlockEntity(pos) instanceof Shaft shaft) shaft.until = level.getGameTime() + 25;
        if (!state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, element, 40);
        }
    }

    public static final class Rotor extends Element implements EntityBlock {
        public static final IntegerProperty BLADES = IntegerProperty.create("blades", 0, 2);
        private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);
        Rotor(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(BLADES, 0));
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Shaft(pos, state); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
            return POST;
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BLADES);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Juganism.turbineBlade)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
            if (level instanceof ServerLevel server) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), stack)) return InteractionResult.FAIL;
                int count = state.getValue(BLADES);
                if (count < 2 && level.setBlock(pos, state.setValue(BLADES, count + 1), Block.UPDATE_CLIENTS)) {
                    SteamPlant.invalidate(server);
                    stack.consume(1, player);
                } else player.sendOverlayMessage(Component.literal("Two blades fitted. Add another rotor above."));
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                             Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server) {
                int count = state.getValue(BLADES);
                if (player.isShiftKeyDown() && count > 0) {
                    if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
                    if (level.setBlock(pos, state.setValue(BLADES, count - 1), Block.UPDATE_CLIENTS)) {
                        SteamPlant.invalidate(server.level());
                        if (!player.hasInfiniteMaterials()) player.getInventory().placeItemBackInInventory(
                                new ItemStack(Juganism.turbineBlade), net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                } else server.sendOverlayMessage(Component.literal("Turbine blades   " + count + " / 2"));
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
            var drops = new ArrayList<>(super.getDrops(state, loot));
            int count = state.getValue(BLADES);
            if (count > 0 && !drops.isEmpty()) drops.add(new ItemStack(Juganism.turbineBlade, count));
            return drops;
        }
    }
}
