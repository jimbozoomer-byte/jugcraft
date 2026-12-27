package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public final class BlueprintBuilderBlock extends FacingWorkshopBlock implements EnergyConnectable {
    BlueprintBuilderBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlueprintBuilderEntity(pos, state);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                      @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof BlueprintBuilderEntity unit)
            unit.assign(player);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Juganism.portableDashboard))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (player instanceof ServerPlayer actor && level.getBlockEntity(pos) instanceof BlueprintBuilderEntity unit) {
            if (!unit.link(actor, stack)) return InteractionResult.FAIL;
            actor.sendSystemMessage(Component.literal("Blueprint Builder linked to your QIO " + (unit.source() + 1)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer actor && level.getBlockEntity(pos) instanceof BlueprintBuilderEntity unit) {
            if (!Juganism.canModify(actor, level, pos, hit.getDirection(), ItemStack.EMPTY) || !unit.assign(actor))
                return InteractionResult.FAIL;
            player.openMenu(unit);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) EnergyNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        EnergyNetworks.invalidate(level);
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BlueprintBuilderEntity unit) unit.step(level);
    }
}
