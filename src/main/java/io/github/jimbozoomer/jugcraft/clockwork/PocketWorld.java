package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** A mechanical miniature with two stable poses. Idle displays need no ticking block entity. */
final class PocketWorld extends FacingDecorationBlock {
    private final int voice;

    PocketWorld(Properties props,double[] bounds,String name){
        super(props.lightLevel(s->s.getValue(LIT)?14:5),bounds);
        voice=Workshop.GIFTS.indexOf(name);
        registerDefaultState(defaultBlockState().setValue(LIT,false).setValue(POWERED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);
        b.add(LIT,POWERED);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit){
        if(!level.isClientSide() && !level.dimension().equals(Clockwork.REALM))turn(level,pos,state);
        return InteractionResult.SUCCESS;
    }
    @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block neighbor,
            @Nullable Orientation orientation,boolean moving){
        if(level.isClientSide())return;
        boolean signal=level.hasNeighborSignal(pos);
        if(signal==state.getValue(POWERED))return;
        state=state.setValue(POWERED,signal);
        if(signal)turn(level,pos,state);
        else level.setBlock(pos,state,Block.UPDATE_CLIENTS);
    }
    private void turn(Level level,BlockPos pos,BlockState state){
        boolean open=!state.getValue(LIT);
        level.setBlock(pos,state.setValue(LIT,open),Block.UPDATE_CLIENTS);
        level.playSound(null,pos,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,.5F,
                Hours.pitch(voice*3+(open?0:-7)));
    }
}
