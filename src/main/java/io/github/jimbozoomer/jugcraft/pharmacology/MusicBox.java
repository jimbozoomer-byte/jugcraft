package io.github.jimbozoomer.jugcraft.pharmacology;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;

/** The playing note is a saved block state. One scheduled tick advances the movement.
 * The power latch is independent, so a lever left on plays exactly once. */
final class MusicBox extends FacingDecorationBlock {
    private static final IntegerProperty BEAT=IntegerProperty.create("beat",0,DreamDuet.LENGTH);
    private final int song;
    MusicBox(Properties props,int song) {
        super(props.lightLevel(s->s.getValue(BEAT)==0?3:11),new double[]{1,0,2,15,13,14});
        this.song=song;
        registerDefaultState(defaultBlockState().setValue(BEAT,0).setValue(POWERED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(POWERED,BEAT);
    }
    private void play(ServerLevel level,BlockPos pos,BlockState state,int beat) {
        level.setBlockAndUpdate(pos,state.setValue(BEAT,beat));
        if (beat==0) return;
        var songDef=DreamDuet.SONGS.get(song);
        level.playSound(null,pos,songDef.sound(beat-1).value(),SoundSource.BLOCKS,.65F,songDef.pitch(beat-1));
        level.scheduleTick(pos,this,songDef.delay(beat-1));
    }
    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
        int beat=state.getValue(BEAT);
        if (beat!=0) play(level,pos,state,beat==DreamDuet.LENGTH?0:beat+1);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit) {
        if (p instanceof net.minecraft.server.level.ServerPlayer player) {
            if (!DreamWorkshop.reach(player,pos) || !io.github.jimbozoomer.jugcraft.concordance.Authority.mayChange(player.level(),player,pos))
                return InteractionResult.FAIL;
            play(player.level(),pos,state,state.getValue(BEAT)==0?1:0);
        }
        return InteractionResult.SUCCESS;
    }
    private void power(BlockState state,Level level,BlockPos pos) {
        if (!(level instanceof ServerLevel server)) return;
        boolean high=level.hasNeighborSignal(pos);
        if (state.getValue(POWERED)==high) return;
        var next=state.setValue(POWERED,high);
        if (high && state.getValue(BEAT)==0) play(server,pos,next,1);
        else level.setBlockAndUpdate(pos,next);
    }
    @Override protected void onPlace(BlockState state,Level l,BlockPos pos,BlockState old,boolean moved) {
        if (!old.is(this)) power(state,l,pos);
    }
    @Override protected void neighborChanged(BlockState state,Level l,BlockPos pos,Block block,@Nullable Orientation side,boolean moved) {
        power(state,l,pos);
    }
}
