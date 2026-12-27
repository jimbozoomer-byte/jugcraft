package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.lair.LairBosses;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** One temporary guard per barge. The club strikes a fixed circle on the deck.
 * Only volunteers who saw that warning can be hit, even if others walk through. */
public final class DracoJailer extends Monster {
    public static EntityType<DracoJailer> TYPE;
    static final int APPROACH=200, WINDUP=32, IMPACT=WINDUP+12, RECOVERY=44;
    private static final float HEALTH=42;
    private static final double REACH=2;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(DracoJailer.class,EntityDataSerializers.LONG);

    private static final class Volunteer {
        int grace=APPROACH;
        boolean warned;
    }
    private final LinkedHashMap<ServerPlayer,Volunteer> crew=new LinkedHashMap<>();
    private BlockPos arena;
    private ServerBossEvent bar;
    private Vec3 mark,destination;
    private int age=-1,turn;
    private boolean vulnerable;

    private DracoJailer(EntityType<? extends DracoJailer> type,Level level){
        super(type,level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
        xpReward=0;
    }

    public static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("draco_jailer"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(DracoJailer::new,MobCategory.MISC)
                .sized(1.25f,2.45f).eyeHeight(2.12f).fireImmune().noSave().noSummon().noLootTable()
                .clientTrackingRange(6).build(key));
        FabricDefaultAttributeRegistry.register(TYPE,Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,HEALTH)
                .add(Attributes.MOVEMENT_SPEED,0).add(Attributes.KNOCKBACK_RESISTANCE,1));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity,level)->{
            if(entity instanceof DracoJailer guard)guard.close();
        });
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);
        b.define(START,-1L);
    }
    private float elapsed(float partial){
        long start=entityData.get(START);
        if(start<0)return -1;
        return (level().isClientSide()?level().getGameTime()-start:age)+partial;
    }
    public float windup(float partial){
        float t=elapsed(partial);
        float f=Math.clamp(Math.min(t/12,(IMPACT-t)/5),0f,1f);
        return f*f*(3-2*f);
    }
    public float swing(float partial){
        float t=elapsed(partial)-IMPACT;
        return Math.clamp(1+(t<0?t/5:-t/10),0f,1f);
    }

    private static Component text(String key){return Component.translatable("draco_jailer.jugcraft."+key);}
    private static boolean ready(ServerLevel w,BlockPos c){
        return w.getDifficulty()!=Difficulty.PEACEFUL && w.hasChunksAt(c.offset(-7,0,-7),c.offset(7,5,7));
    }
    private static boolean eligible(ServerPlayer p,ServerLevel w,BlockPos c){
        return p.level()==w && !p.isRemoved() && LairBosses.eligible(p) && !Authority.isStandIn(p)
                && p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL && !p.isPassenger() && !p.isVehicle()
                && w.getServer().getPlayerList().getPlayer(p.getUUID())==p && Convoy.canFight(p,c);
    }

    public static void challenge(ServerPlayer p,BlockPos arena){
        var w=p.level();
        if(!ReliefJobs.canReach(p,arena.north(9)) || !ready(w,arena) || !eligible(p,w,arena)){
            p.sendSystemMessage(text("unavailable"));
            return;
        }
        var id=UUID.nameUUIDFromBytes(("jugcraft:draco_jailer/"+arena.asLong()).getBytes(StandardCharsets.UTF_8));
        var old=w.getEntity(id);
        if(old instanceof DracoJailer guard && guard.live(w)){
            guard.join(p);
            return;
        }
        var guard=old==null?TYPE.create(w,EntitySpawnReason.EVENT):null;
        if(guard==null){p.sendSystemMessage(text("unavailable"));return;}
        guard.arena=arena.immutable();
        guard.setUUID(id);
        guard.snapTo(Vec3.atBottomCenterOf(arena.above()),180,0);
        guard.setYBodyRot(180);
        guard.setYHeadRot(180);
        var box=guard.getBoundingBox();
        if(!w.getWorldBorder().isWithinBounds(box) || !w.noCollision(guard,box) || w.containsAnyLiquid(box)
                || !w.addFreshEntity(guard)){
            p.sendSystemMessage(text("unavailable"));
            return;
        }
        guard.bar=new ServerBossEvent(id,guard.getDisplayName(),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.PROGRESS);
        guard.join(p);
    }

    private void join(ServerPlayer p){
        if(crew.containsKey(p))return;
        if(crew.size()>=4){p.sendSystemMessage(text("full"));return;}
        crew.put(p,new Volunteer());
        scaleHealth();
        bar.addPlayer(p);
        p.sendSystemMessage(text("joined"));
    }
    private void scaleHealth(){
        float ratio=getHealth()/getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH*LairBosses.partyScale(crew.size(),.5,2.5));
        setHealth(getMaxHealth()*ratio);
    }
    private boolean live(ServerLevel w){
        return arena!=null && level()==w && isAlive() && w.getEntity(getUUID())==this && ready(w,arena)
                && getY()==arena.getY()+1 && position().subtract(Vec3.atCenterOf(arena)).horizontalDistanceSqr()<=36;
    }
    private boolean inside(Entity e){
        return e.getY()>=arena.getY()+1 && e.getY()<arena.getY()+6
                && e.position().subtract(Vec3.atCenterOf(arena)).horizontalDistanceSqr()<=49;
    }
    private boolean fighting(ServerPlayer p,ServerLevel w){
        var volunteer=crew.get(p);
        return volunteer!=null && volunteer.grace==0 && inside(p) && eligible(p,w,arena);
    }

    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w) || isDeadOrDying())return;
        if(!live(w)){discard();return;}
        boolean departed=crew.entrySet().removeIf(entry->{
            var p=entry.getKey();
            var volunteer=entry.getValue();
            if(eligible(p,w,arena)){
                if(inside(p)){volunteer.grace=0;return false;}
                // The ramp is two blocks outside the ring. Once inside, leaving is final.
                if(--volunteer.grace>0 && p.distanceToSqr(Vec3.atCenterOf(arena.north(9)))<=36)return false;
            }
            bar.removePlayer(p);
            if(!p.isRemoved())p.sendSystemMessage(text("left"));
            return true;
        });
        if(crew.isEmpty()){discard();return;}
        if(departed)scaleHealth();

        if(age<0 || ++age>=IMPACT+RECOVERY){
            aim(w);
            return;
        }
        if(age>WINDUP && age<=IMPACT && !advance(w)){
            // A new obstruction cancels the blow. Never break or phase through it.
            entityData.set(START,-1L);
            recover();
        }else if(age==IMPACT){
            for(var e:crew.entrySet())if(e.getValue().warned)strike(w,e.getKey());
            recover();
        }else if(age<IMPACT && age%8==0)warn(w);
    }

    private void aim(ServerLevel w){
        vulnerable=false;
        var fighters=crew.keySet().stream().filter(p->crew.get(p).grace==0).toList();
        if(fighters.isEmpty()){age=-1;return;}
        var target=fighters.get(turn++%fighters.size());
        mark=target.position().with(Direction.Axis.Y,getY());
        var direction=mark.subtract(position());
        if(direction.lengthSqr()>.01){
            float yaw=(float)Math.toDegrees(Math.atan2(-direction.x,direction.z));
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        var center=Vec3.atBottomCenterOf(arena.above());
        var stop=mark.subtract(direction.normalize().scale(Math.min(1.25,direction.length()))).subtract(center);
        destination=stop.length()>5.75 ? center.add(stop.normalize().scale(5.75)) : center.add(stop);
        age=0;
        entityData.set(START,w.getGameTime());
        bar.setColor(BossEvent.BossBarColor.RED);
        bar.setName(text("warning"));
        for(var p:fighters){
            crew.get(p).warned=true;
            p.sendOverlayMessage(text("warning"));
            p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.CHAIN_PLACE),
                    SoundSource.HOSTILE,getX(),getY(),getZ(),1,.65f,getRandom().nextLong()));
        }
        warn(w);
    }

    private void warn(ServerLevel w){
        for(var e:crew.entrySet())if(e.getValue().warned)for(int i=0;i<16;i++){
            double angle=i*Math.PI/8;
            w.sendParticles(e.getKey(),ParticleTypes.ELECTRIC_SPARK,false,true,mark.x+REACH*Math.cos(angle),
                    mark.y+.18,mark.z+REACH*Math.sin(angle),2,.05,.1,.05,.01);
        }
    }

    private boolean advance(ServerLevel w){
        var step=destination.subtract(position()).scale(1.0/(IMPACT-age+1));
        var box=getBoundingBox().expandTowards(step);
        var next=position().add(step);
        var floor=BlockPos.containing(next).below();
        if(!w.getWorldBorder().isWithinBounds(box) || !w.noCollision(this,box) || w.containsAnyLiquid(box)
                || !w.getBlockState(floor).isFaceSturdy(w,floor,Direction.UP))return false;
        setPos(next);
        return true;
    }

    private void strike(ServerLevel w,ServerPlayer p){
        w.sendParticles(p,ParticleTypes.CRIT,false,true,mark.x,mark.y+.3,mark.z,20,.6,.2,.6,.15);
        p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.IRON_GOLEM_ATTACK),
                SoundSource.HOSTILE,mark.x,mark.y,mark.z,1,.8f,getRandom().nextLong()));
        if(!fighting(p,w) || p.position().subtract(mark).horizontalDistanceSqr()>REACH*REACH || !hasLineOfSight(p))return;
        // Keep the vanilla hit and shield checks without knocking a volunteer off the deck.
        var before=p.getDeltaMovement();
        if(!p.hurtServer(w,damageSources().mobAttack(this),LairBosses.damage(5)) || !p.isAlive())return;
        p.setDeltaMovement(before);
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    private void recover(){
        // Finish the entire swing before accepting damage. Reflected hits during
        // a strike must not end the encounter halfway through the crew.
        vulnerable=true;
        age=IMPACT;
        bar.setColor(BossEvent.BossBarColor.GREEN);
        bar.setName(text("open"));
        crew.forEach((p,v)->{
            v.warned=false;
            if(v.grace==0)p.sendOverlayMessage(text("open"));
        });
    }

    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){
        if(!vulnerable || !live(w) || !(source.getEntity() instanceof ServerPlayer p) || !fighting(p,w)
                || source.getDirectEntity()==null || source.getDirectEntity().level()!=w
                || !inside(source.getDirectEntity()) || !hasLineOfSight(p) || !super.hurtServer(w,source,amount))return false;
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0f,1f));
        if(isDeadOrDying() && w.getEntity(getUUID())==this && ready(w,arena)){
            for(var member:crew.keySet())if(fighting(member,w))Convoy.victory(member,arena);
            close();
        }
        return true;
    }
    private void close(){
        if(bar!=null)bar.removeAllPlayers();
        crew.clear();
        arena=null;
    }
    @Override public void remove(RemovalReason reason){close();super.remove(reason);}
    @Override public void travel(Vec3 input){setDeltaMovement(Vec3.ZERO);}
    @Override public boolean canAttack(LivingEntity other){return false;}
    @Override public boolean doHurtTarget(ServerLevel w,Entity target){return false;}
    @Override public boolean isPushable(){return false;}
    @Override public void push(Entity e){}
    @Override protected void doPush(Entity e){}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public PushReaction getPistonPushReaction(){return PushReaction.IGNORE_ENTITY;}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override protected boolean canRide(Entity vehicle){return false;}
    @Override public boolean canBeAffected(MobEffectInstance effect){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public boolean shouldDropExperience(){return false;}
    @Override protected void dropAllDeathLoot(ServerLevel w,DamageSource source){}
}
