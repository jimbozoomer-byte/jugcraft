package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.RedArchive.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.tell;

/** One live performance per transmitter. A deserted or unloaded hall can
 * always be started again. Only water levels and victory need to persist.
 * The ring and the marked columns lock onto a place before they break. */
public final class Undertow extends Monster {
    public static EntityType<Undertow> KEEPER,SCRIBE;
    private static final EntityDataAccessor<Integer> WINDUP=SynchedEntityData.defineId(Undertow.class,EntityDataSerializers.INT);
    private BlockPos home;
    private int absent,cooldown=50,cast;
    private boolean ring;
    private Vec3 mark;
    private ServerBossEvent bar;

    private Undertow(EntityType<? extends Undertow> type,Level w){
        super(type,w);
        setPersistenceRequired();
        xpReward=0;
    }
    private static EntityType<Undertow> type(String name,boolean large){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        var type=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(Undertow::new,MobCategory.MONSTER)
                .sized(large ? 3.4f : .74f,large ? 5.2f : 2.26f).eyeHeight(large ? 4 : 1.76f)
                .noSave().noSummon().noLootTable().clientTrackingRange(8).build(key));
        FabricDefaultAttributeRegistry.register(type,Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,large ? 144 : 24).add(Attributes.MOVEMENT_SPEED,large ? .19 : .24)
                .add(Attributes.FOLLOW_RANGE,32).add(Attributes.KNOCKBACK_RESISTANCE,large ? 1 : .2));
        return type;
    }
    static void register(){
        KEEPER=type("keeper_of_tides",true);
        SCRIBE=type("red_archivist",false);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);
        b.define(WINDUP,0);
    }
    public int warning(){return entityData.get(WINDUP);}
    private boolean keeper(){return getType()==KEEPER;}
    private static UUID id(BlockPos h,int slot){
        return UUID.nameUUIDFromBytes(("jugcraft:undertow/"+h.asLong()+"/"+slot).getBytes(StandardCharsets.UTF_8));
    }
    static boolean running(ServerLevel w,BlockPos h){
        return w.getEntity(id(h,0)) instanceof Undertow k && k.isAlive();
    }
    private static Undertow create(ServerLevel w,BlockPos h,int slot){
        var a=(slot==0 ? KEEPER : SCRIBE).create(w,EntitySpawnReason.EVENT);
        if(a==null)return null;
        a.home=h.immutable();
        a.setUUID(id(h,slot));
        a.cooldown=35+slot*23;
        var at=h.offset(slot==0 ? 0 : slot==1 ? -4 : 4,0,slot==0 ? 0 : -3);
        a.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,180,0);
        a.setYBodyRot(180);
        a.setYHeadRot(180);
        return w.noCollision(a,a.getBoundingBox()) ? a : null;
    }
    static void begin(ServerPlayer p,BlockPos h){
        var w=p.level();
        if(w.getDifficulty()==Difficulty.PEACEFUL){tell(p,"red_peace");return;}
        if(running(w,h)){tell(p,"red_busy");return;}
        var group=new ArrayList<Undertow>();
        for(int i=0;i<3;i++){
            if(w.getEntity(id(h,i)) instanceof Undertow old)old.discard();
            var a=create(w,h,i);
            if(a==null){tell(p,"red_room");return;}
            group.add(a);
        }
        for(var a:group)if(!w.addFreshEntity(a)){
            for(var b:group)b.discard();
            tell(p,"red_room");
            return;
        }
        w.playSound(null,h,SoundEvents.BEACON_ACTIVATE,SoundSource.HOSTILE,1,.6f);
        for(var q:w.players())if(inside(q.position(),h))tell(q,"red_alarm");
    }
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){
        if(home==null || !(source.getEntity() instanceof ServerPlayer p) || p.isSpectator()
                || !inside(p.position(),home) || !inside(position(),home))return false;
        // The shell closes between songs. Its bright throat opens during
        // the warning and stays exposed briefly after the wave passes.
        if(keeper() && warning()==0)amount*=.35f;
        return super.hurtServer(w,source,amount);
    }
    @Override public void die(DamageSource source){
        if(level() instanceof ServerLevel w && keeper() && home!=null && source.getEntity() instanceof ServerPlayer p
                && inside(p.position(),home) && w.getEntity(id(home,0))==this){
            silence(w,home);
            for(int i=1;i<=2;i++)if(w.getEntity(id(home,i)) instanceof Undertow a)a.discard();
        }
        if(bar!=null)bar.removeAllPlayers();
        super.die(source);
    }
    @Override public void remove(RemovalReason reason){
        if(bar!=null)bar.removeAllPlayers();
        super.remove(reason);
    }

    private void audience(ServerLevel w){
        if(!keeper())return;
        if(bar==null)bar=new ServerBossEvent(getUUID(),getDisplayName(),BossEvent.BossBarColor.BLUE,BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0,1));
        for(var p:List.copyOf(bar.getPlayers()))if(p.level()!=w || !inside(p.position(),home) || p.isRemoved())bar.removePlayer(p);
        for(var p:w.players())if(inside(p.position(),home) && !bar.getPlayers().contains(p))bar.addPlayer(p);
    }
    static boolean danger(Vec3 feet,Vec3 mark,boolean ring,double radius){
        double d=Math.hypot(feet.x-mark.x,feet.z-mark.z);
        return ring ? d>=2.5 && d<=7.25 : d<=radius;
    }
    private double radius(){return keeper() ? 2.7 : 1.35;}
    private void trace(ServerLevel w,boolean breaking){
        double[] edges=ring ? new double[]{2.5,7.25} : new double[]{radius()};
        for(double r:edges){
            int count=12+(int)(r*6);
            for(int i=0;i<count;i++){
                double t=2*Math.PI*i/count;
                var point=mark.add(Math.cos(t)*r,0,Math.sin(t)*r);
                if(!inside(point,home))continue;
                w.sendParticles(breaking ? ParticleTypes.SPLASH : keeper() ? ParticleTypes.END_ROD : ParticleTypes.FLAME,
                        point.x,home.getY()+.23,point.z,breaking ? 4 : 1,0,breaking ? .7 : .04,0,.003);
            }
        }
    }
    private void strike(ServerLevel w){
        trace(w,true);
        w.playSound(null,BlockPos.containing(mark),SoundEvents.GENERIC_SPLASH,SoundSource.HOSTILE,1.3f,.55f);
        for(var p:w.players())if(vulnerable(p) && danger(p.position(),mark,ring,radius())){
            p.hurtServer(w,damageSources().mobAttack(this),keeper() ? 8 : 4);
        }
        entityData.set(WINDUP,-1);
        cooldown=keeper() ? (getHealth()<getMaxHealth()/2 ? 32 : 52) : 62;
    }
    private boolean vulnerable(ServerPlayer p){
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && inside(p.position(),home);
    }
    @Override protected void customServerAiStep(ServerLevel w){
        if(home==null || (!keeper() && !running(w,home)) || !w.hasChunkAt(voice(home))
                || !w.getBlockState(voice(home)).is(VOICE) || !inside(position(),home)){
            discard();
            return;
        }
        if(tickCount%5==0)audience(w);
        ServerPlayer target=null;
        double distance=Double.MAX_VALUE;
        boolean occupied=false;
        for(var p:w.players()){
            if(p.isAlive() && !p.isSpectator() && inside(p.position(),home))occupied=true;
            if(vulnerable(p) && distanceToSqr(p)<distance){
                distance=distanceToSqr(p);
                target=p;
            }
        }
        if(occupied)absent=0;
        else if(++absent>=200){discard();return;}
        if(cast>0){
            if(cast%6==0)trace(w,false);
            if(--cast==0)strike(w);
            return;
        }
        if(cooldown>0 && --cooldown==12)entityData.set(WINDUP,0);
        if(target==null){getNavigation().stop();return;}
        getLookControl().setLookAt(target,35,30);
        if(distance>36 && tickCount%12==0)getNavigation().moveTo(target,1);
        if(distance<=36)getNavigation().stop();
        if(cooldown!=0 || distance>225)return;
        getNavigation().stop();
        ring=keeper() && !ring && distance<=64;
        mark=ring ? position() : target.position();
        cast=keeper() ? 48 : 36;
        entityData.set(WINDUP,ring ? 2 : 1);
        w.playSound(null,blockPosition(),SoundEvents.CONDUIT_ACTIVATE,SoundSource.HOSTILE,1,keeper() ? .6f : 1.4f);
        for(var p:w.players())if(vulnerable(p) && danger(p.position(),mark,ring,radius()))
            p.sendOverlayMessage(Component.translatable("mars.jugcraft."+(ring ? "red_ring" : "red_step")));
        trace(w,false);
    }
}
