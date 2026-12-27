package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Eight tuned pipes. A ripe singing reed beside the instrument adds
 * the upper fifth. A held redstone signal strikes only once. */
final class ReedCarillon extends Block {
    static final IntegerProperty NOTE=IntegerProperty.create("pipe",0,7);
    private static final BooleanProperty ON=BlockStateProperties.POWERED;
    private static final int[] STEPS={0,2,3,5,7,8,10,12};
    private static final String[] NAMES={"C","D","Eb","F","G","Ab","Bb","C +"};
    private static final VoxelShape SHAPE=box(1,0,3,15,16,13);

    ReedCarillon(Properties p){
        super(p);
        registerDefaultState(defaultBlockState().setValue(NOTE,0).setValue(ON,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(NOTE,ON);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos at,Direction d){return s.getValue(NOTE)+1;}

    private static void play(ServerLevel w,BlockPos at,int n){
        float pitch=(float)Math.pow(2,(STEPS[n]-7)/12.);
        w.playSound(null,at,SoundEvents.NOTE_BLOCK_FLUTE.value(),SoundSource.RECORDS,1,pitch);
        w.sendParticles(ParticleTypes.NOTE,at.getX()+.5,at.getY()+1.1,at.getZ()+.5,0,STEPS[n]/24.,0,0,1);
        for(Direction dir:Direction.Plane.HORIZONTAL){
            var q=at.relative(dir);
            if(!w.hasChunkAt(q))continue;
            if(!w.getBlockState(q).is(CanalFarm.REED))q=q.below();
            var reed=w.getBlockState(q);
            if(reed.is(CanalFarm.REED) && reed.getValue(CanalFarm.AGE)==3){
                w.playSound(null,q,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.RECORDS,.65f,Math.min(2,pitch*1.498f));
                w.sendParticles(ParticleTypes.NOTE,q.getX()+.5,q.getY()+1,q.getZ()+.5,0,(STEPS[n]+7)/24.,0,0,1);
                break;
            }
        }
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            var w=p.level();
            int n=s.getValue(NOTE);
            if(p.isSecondaryUseActive()){
                if(!Authority.mayChange(w,p,at))return InteractionResult.FAIL;
                n=(n+1)%8;
                w.setBlockAndUpdate(at,s.setValue(NOTE,n));
            }
            play(w,at,n);
            p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(NAMES[n]));
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void neighborChanged(BlockState s,Level world,BlockPos at,Block neighbor,Orientation orientation,boolean moved){
        if(world instanceof ServerLevel w){
            boolean on=w.hasNeighborSignal(at);
            if(on!=s.getValue(ON)){
                w.setBlockAndUpdate(at,s.setValue(ON,on));
                if(on)play(w,at,s.getValue(NOTE));
            }
        }
    }
}
