package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A nine-cell masonry clock. Shared assembly handles placement permissions, cleanup and a single drop. */
final class TowerClock extends MultiDecorationBlock {
    private static final int[][] CELLS=box(3,3,1);
    private static final IntegerProperty PART=IntegerProperty.create("part",0,8);
    TowerClock(Properties properties) { super(properties); }
    @Override public int[][] cells() { return CELLS; }
    @Override public IntegerProperty partProperty() { return PART; }

    static Component time(ServerPlayer player) {
        long time=player.level().getServer().overworld().getOverworldClockTime();
        long minutes=Math.floorMod(time+6000,24000)*60L/1000;
        return Component.translatable("message.jugcraft.meridian.elapsed","%02d:%02d".formatted(minutes/60,minutes%60));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer s) s.sendSystemMessage(time(s));
        return InteractionResult.SUCCESS;
    }
}
