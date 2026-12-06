package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** One pulse starts a phrase. A held signal never loops, and an idle box never ticks. */
final class Resonator extends FacingDecorationBlock {
    private static final IntegerProperty BEAT=IntegerProperty.create("beat",0,7);
    private static final net.minecraft.world.level.block.state.properties.BooleanProperty POWERED=
            net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;
    private static final int[][] SONGS={{-5,0,4,0,-5},{7,2,-2,-2,2,7},{-12,-8,-4,0,1},{-12,-5,0,4,7,4,7,12},
            {-5},{0},{4}};
    private final int track;

    Resonator(Properties props,double[] bounds,String name) {
        super(props,bounds);
        track=Hours.BOXES.contains(name)?Hours.BOXES.indexOf(name):4+Hours.KEYS.indexOf(name);
        registerDefaultState(defaultBlockState().setValue(BEAT,0).setValue(POWERED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(BEAT,POWERED);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (level instanceof ServerLevel server && state.getValue(BEAT)==0) play(server,pos,state);
        return InteractionResult.SUCCESS;
    }
    @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block neighbor,
            @Nullable Orientation orientation,boolean moving) {
        if (!(level instanceof ServerLevel server)) return;
        boolean powered=level.hasNeighborSignal(pos);
        if (powered==state.getValue(POWERED)) return;
        state=state.setValue(POWERED,powered);
        server.setBlock(pos,state,Block.UPDATE_CLIENTS);
        if (powered && state.getValue(BEAT)==0) play(server,pos,state);
    }
    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
        if (state.getValue(BEAT)>0) play(level,pos,state);
    }
    private void play(ServerLevel level,BlockPos pos,BlockState state) {
        int i=state.getValue(BEAT);
        int[] notes=SONGS[track];
        if (i<notes.length) {
            var voice=switch(track) {
                case 0->SoundEvents.NOTE_BLOCK_BELL;
                case 1->SoundEvents.NOTE_BLOCK_CHIME;
                case 2->SoundEvents.NOTE_BLOCK_PLING;
                default->SoundEvents.NOTE_BLOCK_HARP;
            };
            level.playSound(null,pos,voice.value(),SoundSource.BLOCKS,.58F,Hours.pitch(notes[i]));
        }
        int next=i+1<notes.length?i+1:0;
        if (next!=i) level.setBlock(pos,state.setValue(BEAT,next),Block.UPDATE_CLIENTS);
        if (next!=0) level.scheduleTick(pos,this,track==2?13:8);
    }
}
