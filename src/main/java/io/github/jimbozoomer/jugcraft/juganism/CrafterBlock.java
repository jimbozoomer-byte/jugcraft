package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public final class CrafterBlock extends FacingWorkshopBlock implements EnergyConnectable {
    CrafterBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrafterEntity(pos, state);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                      @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof CrafterEntity unit)
            unit.assign(player);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                     Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Juganism.portableDashboard)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (player instanceof ServerPlayer actor && level.getBlockEntity(pos) instanceof CrafterEntity unit) {
            if (!unit.assign(actor)) return InteractionResult.FAIL;
            int number = stack.getOrDefault(Juganism.qioFrequency, 0);
            actor.sendSystemMessage(Component.literal(unit.bind(actor, number)
                    ? "Autocrafter linked to your QIO frequency " + (1 + number)
                    : "Finish or cancel the queue before switching frequency."), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof CrafterEntity unit) {
            if (!unit.assign(server)) return InteractionResult.FAIL;
            player.openMenu(unit);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                              @Nullable Orientation orientation, boolean moved) {
        if (level.getBlockEntity(pos) instanceof CrafterEntity unit) unit.wake();
    }

    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof CrafterEntity unit) unit.tick(world);
    }
}
