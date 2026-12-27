package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public class FusionBlock extends Block {
    FusionBlock(Properties properties) { super(properties); }

    private void changed(ServerLevel world) {
        FusionPlant.invalidate(world);
        if (this instanceof Port) {
            EnergyNetworks.invalidate(world);
            FluidNetworks.invalidate(world);
        }
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server && (!old.is(this) || this instanceof Port)) changed(server);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        changed(level);
    }

    static class Node extends FusionBlock implements EntityBlock {
        Node(Properties properties) { super(properties); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FusionPlant(pos, state); }
        @Override public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                     Player player, InteractionHand hand, BlockHitResult hit) {
            if (level instanceof ServerLevel world && player instanceof ServerPlayer server) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), stack)) return InteractionResult.FAIL;
                if (world.getBlockEntity(pos) instanceof FusionPlant node) {
                    if (stack.is(Juganism.hohlraum)) {
                        node.fit(server, stack);
                        return InteractionResult.SUCCESS;
                    }
                    if (this instanceof Port && FluidStorageUtil.interactWithFluidStorage(node.pipes, player, hand))
                        return InteractionResult.SUCCESS;
                }
            }
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                             Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof FusionPlant node) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
                if (this instanceof Port && player.isShiftKeyDown()) {
                    node.switchMode(server.level());
                    server.sendOverlayMessage(Component.literal(node.output() ? "JE and steam out" : "Fuel and water in"));
                } else node.inspect(server);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static class Control extends Node {
        Control(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }
        @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            if (this instanceof Port || !(level instanceof ServerLevel server) || type != Juganism.fusionType) return null;
            return (world, pos, block, entity) -> ((FusionPlant)entity).tick(server);
        }
    }

    static final class Port extends Control implements FluidConnectable, EnergyConnectable {
        Port(Properties properties) { super(properties); }
    }
}
