package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Length sets the pitch. Check at most six neighbours even on a tower of strings. */
final class WindString extends Block {
    private static final VoxelShape SHAPE=box(5,0,5,11,16,11);
    static final Block STRING=Spaceflight.block("martian_wind_string",Properties.of()
            .strength(.5f).sound(SoundType.BAMBOO).noOcclusion(),WindString::new);
    private static final int[] SCALE={12,10,7,5,3,2,0};
    WindString(Properties p){super(p);}
    static void register(){}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
    static int tone(LevelReader w,BlockPos at){
        int n=0;
        for(var dir:new Direction[]{Direction.DOWN,Direction.UP}){
            for(var pos=at.relative(dir);n<6 && w.getBlockState(pos).is(STRING);pos=pos.relative(dir))n++;
        }
        return SCALE[n];
    }
    private static void play(ServerLevel w,BlockPos at){
        int pitch=tone(w,at);
        w.playSound(null,at,SoundEvents.NOTE_BLOCK_FLUTE.value(),SoundSource.BLOCKS,1,(float)Math.pow(2,pitch/12.0));
        w.sendParticles(ParticleTypes.NOTE,at.getX()+.5,at.getY()+.6,at.getZ()+.5,0,(pitch+12)/24.,0,0,1);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player p,BlockHitResult hit){
        if(level instanceof ServerLevel w && !p.isSpectator())play(w,at);
        return InteractionResult.SUCCESS;
    }
}
