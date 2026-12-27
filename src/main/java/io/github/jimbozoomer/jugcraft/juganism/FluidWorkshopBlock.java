package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

abstract class FluidWorkshopBlock extends FacingWorkshopBlock implements EnergyConnectable {
    FluidWorkshopBlock(Properties properties) {
        super(properties);
    }

    // The model samples light from inside its own shell. Only the floor should cast a shadow below it.
    @Override protected boolean propagatesSkylightDown(BlockState state) {
        return this instanceof LargeMachine large ? state.getValue(large.part()) >= 9 : super.propagatesSkylightDown(state);
    }

    @Override protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return this instanceof LargeMachine ? 1.0F : super.getShadeBrightness(state, level, pos);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        if (this instanceof LargeMachine large) builder.add(large.part());
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!(this instanceof LargeMachine large)) return super.getStateForPlacement(context);
        var ghost = large.ghost(context);
        if (ghost.fits()) return ghost.cells().getFirst().state();
        if (context.getPlayer() instanceof ServerPlayer user)
            user.sendOverlayMessage(Component.literal("Clear a 3 x 3 floor and " + large.height() + " blocks of height inside one claim."));
        return null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, pos, state, user, stack);
        if (this instanceof LargeMachine large && level instanceof ServerLevel server) large.place(server, pos, state);
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player user) {
        if (this instanceof LargeMachine large && level instanceof ServerLevel server && user.hasInfiniteMaterials()
                && state.getValue(large.part()) != 0) large.remove(server, pos, state, false);
        return super.playerWillDestroy(level, pos, state, user);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (this instanceof LargeMachine large && level instanceof ServerLevel) {
            var controller = LargeMachine.resolve(level, pos, state, level.getBlockEntity(pos));
            if (controller == null || !Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY))
                return InteractionResult.FAIL;
            pos = controller.getBlockPos();
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (this instanceof LargeMachine && level instanceof ServerLevel) {
            var controller = LargeMachine.resolve(level, pos, state, level.getBlockEntity(pos));
            if (controller == null || !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
                return InteractionResult.FAIL;
            pos = controller.getBlockPos();
        }
        if (stack.getItem() instanceof TierInstaller installer)
            return installer.install(stack, player, level, pos, hit.getDirection());
        if (stack.getItem() instanceof EnergyItems.Tablet)
            return EnergyCubeBlock.transfer(level, pos, player, hit.getDirection(), stack);
        if (level.getBlockEntity(pos) instanceof BaseContainerBlockEntity cell) {
            if (player instanceof net.minecraft.server.level.ServerPlayer server
                    && (!Juganism.canModify(player, level, pos, hit.getDirection(), stack)
                    || !cell.canOpen(server) || !cell.stillValid(server))) return InteractionResult.FAIL;
            // A hand can fill a plant from any shell panel. Only its marked sockets accept pipes.
            var port = cell instanceof SolarHeatEntity plant ? plant.manual
                    : cell instanceof LargeGeneratorEntity unit && unit.machine.kind.volume > 0 ? unit.tank
                    : net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(level, pos, hit.getDirection());
            if (port != null && net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil.interactWithFluidStorage(
                    port, player, hand)) return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) {
            EnergyNetworks.invalidate(level);
            io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.invalidate(level);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        EnergyNetworks.invalidate(level);
        io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.invalidate(level);
        Containers.updateNeighboursAfterDestroy(state, level, pos);
        if (this instanceof LargeMachine large && !level.getBlockState(pos).is(this))
            large.remove(level, pos, state, true);
    }
}
