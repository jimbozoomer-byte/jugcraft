package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A hanging planter fed by the ice in its ceiling anchor. */
final class RootSling extends Block {
    static final IntegerProperty LENGTH=IntegerProperty.create("length",0,3);
    private static final VoxelShape[] OUTLINES=new VoxelShape[4];
    static {
        for(int i=0;i<4;i++)OUTLINES[i]=Shapes.or(box(3,8,3,13,13,13),
                box(6,13,6,10,16,10),box(5,7-i*2,5,11,8,11));
    }
    RootSling(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(LENGTH,0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(LENGTH); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
        return OUTLINES[s.getValue(LENGTH)];
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        return Block.canSupportCenter(w,p.above(),Direction.DOWN);
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos pos,
            Direction dir,BlockPos neighbor,BlockState other,RandomSource random) {
        return dir==Direction.UP && !canSurvive(s,w,pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(s,w,ticks,pos,dir,neighbor,other,random);
    }
    private static boolean fed(LevelReader w,BlockPos p) {
        var anchor=w.getBlockState(p.above());
        return anchor.is(DriftBelt.BRINE) || anchor.is(DriftBelt.SEAM);
    }
    @Override protected boolean isRandomlyTicking(BlockState state) { return state.getValue(LENGTH)<3; }
    @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos p,RandomSource random) {
        if(s.getValue(LENGTH)<3 && fed(w,p))w.setBlockAndUpdate(p,s.cycle(LENGTH));
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(player instanceof ServerPlayer p && level instanceof ServerLevel w && !p.isSpectator()) {
            if(s.getValue(LENGTH)==3) {
                if(Authority.mayChange(w,p,pos) && w.setBlockAndUpdate(pos,s.setValue(LENGTH,0)))
                    Milkglass.give(p,new ItemStack(DriftBelt.ROOT,3));
            } else p.sendOverlayMessage(Component.translatable(fed(w,pos) ? "drift.jugcraft.growing" : "drift.jugcraft.anchor"));
        }
        return InteractionResult.SUCCESS;
    }
}
