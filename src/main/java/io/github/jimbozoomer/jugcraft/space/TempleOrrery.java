package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;


import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A tabletop sky travels around a miniature of its temple while the four
 * marks play. Only schedule ticks during a performance. */
final class TempleOrrery extends Block {
    static final IntegerProperty BEAT=IntegerProperty.create("beat",0,4);
    static final BooleanProperty RETURN=BooleanProperty.create("returning");
    private static final VoxelShape OUTLINE=Shapes.or(box(1,0,1,15,5,15),box(2,5,2,14,14,14));
    static final Block[] GIFTS={make("cistern_orrery",0),make("tomb_orrery",1),make("harp_orrery",2)};
    private final int k;
    private static Block make(String id,int k){
        return Spaceflight.block(id,rock(MapColor.GOLD).noOcclusion().lightLevel(s->s.getValue(BEAT)==0?5:13),
                p->new TempleOrrery(p,k));
    }
    private TempleOrrery(Properties p,int k){
        super(p);
        this.k=k;
        registerDefaultState(defaultBlockState().setValue(RETURN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BEAT,RETURN);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){return OUTLINE;}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos q,Player user,BlockHitResult hit){
        if(user instanceof ServerPlayer p && !p.isSpectator() && s.getValue(BEAT)==0
                && io.github.jimbozoomer.jugcraft.concordance.Authority.mayChange(p.level(),p,q)){
            boolean moon=p.isShiftKeyDown();
            tell(p,moon?"orrery_moon":"orrery_mars");
            play(p.level(),q,s.setValue(RETURN,moon),1);
        }
        return InteractionResult.SUCCESS;
    }
    private void play(ServerLevel w,BlockPos q,BlockState state,int beat){
        boolean moon=state.getValue(RETURN);
        int index=moon?4-beat:beat-1;
        var court=ChoirField.site(w.getSeed(),k-1,1);
        int n=LunarChoir.phrase(w.getSeed(),court)[3-index];
        w.setBlockAndUpdate(q,state.setValue(BEAT,beat));
        w.playSound(null,q,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,1,LunarChoir.pitch(n));
        w.sendParticles(ParticleTypes.END_ROD,q.getX()+.5,q.getY()+1,q.getZ()+.5,4,.13,0,.13,.008);
        w.scheduleTick(q,this,10);
    }
    @Override protected void tick(BlockState state,ServerLevel w,BlockPos q,RandomSource r){
        int beat=state.getValue(BEAT);
        if(beat==4)w.setBlockAndUpdate(q,defaultBlockState());
        else if(beat!=0)play(w,q,state,beat+1);
    }
    static void register(){}
}
