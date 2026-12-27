package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MirrorBasin.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** Mirror beetles follow the glint straight across a furrow. The living
 * brood is always stored in the basin. Losing the short-lived flying form
 * to chunk unload only costs the trip. No tickets, edits or detached drops. */
public final class MirrorBeetle extends Entity {
    public static EntityType<MirrorBeetle> TYPE;
    private static final EntityDataAccessor<Integer> CARGO=
            SynchedEntityData.defineId(MirrorBeetle.class,EntityDataSerializers.INT);
    private static final int RANGE=5;
    private BlockPos home,reed,fig;
    private int rest;
    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("mirror_beetle"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(MirrorBeetle::new,MobCategory.MISC)
                .sized(.72f,.44f).clientTrackingRange(5).updateInterval(2).noSave().noSummon().noLootTable().build(key));
    }
    private MirrorBeetle(EntityType<? extends MirrorBeetle> type,Level level){
        super(type,level);
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(CARGO,0);}
    @Override public LinearInterpolationHandler createInterpolationHandler(){return SmoothFlight.handler(this);}
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override protected void addAdditionalSaveData(ValueOutput out){}
    @Override protected void readAdditionalSaveData(ValueInput in){}
    public int cargo(){return entityData.get(CARGO);}
    static UUID id(BlockPos at){
        return UUID.nameUUIDFromBytes(("jugcraft:beetle/"+at.asLong()).getBytes(StandardCharsets.UTF_8));
    }
    private static boolean clear(ServerLevel w,BlockPos q){
        return w.getWorldBorder().isWithinBounds(q) && w.getChunkSource().getChunkNow(q.getX()>>4,q.getZ()>>4)!=null
                && w.isEmptyBlock(q.above());
    }
    private static boolean flowering(ServerLevel w,BlockPos q,Block plant){
        var s=w.getBlockState(q);
        return s.is(plant) && s.getValue(AGE)==3 && lit(w,q);
    }
    private static BlockPos find(ServerLevel w,BlockPos home,Direction side,Block plant){
        for(int i=1;i<=RANGE;i++){
            var q=home.relative(side,i);
            if(!clear(w,q))break;
            if(flowering(w,q,plant))return q;
        }
        return null;
    }
    static String launch(ServerLevel w,BlockPos at){
        if(!clear(w,at))return "roof";
        if(w.getEntity(id(at))!=null)return "away";
        boolean found=false;
        for(var side:Direction.Plane.HORIZONTAL){
            var reed=find(w,at,side,REED);
            if(reed==null)continue;
            found=true;
            var fig=find(w,at,side.getOpposite(),CACTUS);
            if(fig==null)continue;
            var b=TYPE.create(w,EntitySpawnReason.EVENT);
            if(b==null || !change(w,at,CHARGED,AWAY))return "retry";
            b.home=at.immutable();
            b.reed=reed;
            b.fig=fig;
            b.setUUID(id(at));
            b.snapTo(at.getX()+.5,at.getY()+.5,at.getZ()+.5,side.toYRot(),0);
            if(!w.addFreshEntity(b)){change(w,at,AWAY,CHARGED);return "retry";}
            w.playSound(null,at,SoundEvents.BAT_TAKEOFF,SoundSource.BLOCKS,.55f,1.65f);
            return "away";
        }
        return found ? "cactus" : "reed";
    }
    private boolean valid(ServerLevel w){
        if(!clear(w,home) || !stage(w,home,AWAY) || water(w,home)!=0 || !lit(w,home))return false;
        for(var q:BlockPos.betweenClosed(reed,fig))if(!clear(w,q))return false;
        return flowering(w,reed,REED) && flowering(w,fig,CACTUS);
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w))return;
        if(home==null || !valid(w) || tickCount>500){
            if(home!=null && w.hasChunkAt(home) && change(w,home,AWAY,CHARGED))w.scheduleTick(home,BASIN,50);
            discard();
            return;
        }
        if(rest>0){rest--;return;}
        int leg=cargo();
        var dest=leg==0 ? reed : leg==1 ? fig : home;
        double height=home.getY()+1.22;
        Vec3 target=new Vec3(dest.getX()+.5,height,dest.getZ()+.5);
        Vec3 delta=target.subtract(position());
        if(delta.horizontalDistanceSqr()>.0001)setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
        // Rise vertically out of the bowl before crossing the first plant.
        if(getY()<height-.001){setPos(getX(),Math.min(height,getY()+.06),getZ());return;}
        if(delta.length()>.065){
            setPos(position().add(delta.normalize().scale(.065)));
            if(leg!=0 && tickCount%6==0)w.sendParticles(ParticleTypes.WAX_ON,getX(),getY(),getZ(),1,.06,.02,.06,0);
            return;
        }
        if(leg<2){
            entityData.set(CARGO,leg+1);
            rest=26;
            w.sendParticles(ParticleTypes.WAX_ON,getX(),getY(),getZ(),7,.16,.11,.16,0);
            w.playSound(null,dest,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.NEUTRAL,.45f,leg==0 ? .8f : 1.2f);
        }else{
            if(change(w,home,AWAY,RIPE))
                w.playSound(null,home,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,1.6f);
            discard();
        }
    }
}
