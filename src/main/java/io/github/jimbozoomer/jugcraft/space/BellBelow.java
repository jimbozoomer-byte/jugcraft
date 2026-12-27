package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.lair.Encounter;
import io.github.jimbozoomer.jugcraft.lair.LairBosses;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The mask is fixed to one heart. Each toll gives a full warning on a fixed
 * patch of floor, then a chance to walk in and hit the lowered mask. Only a
 * player who signs up at the rostrum is ever targeted or paid. */
public final class BellBelow extends Monster {
    public enum Phase {
        GATHER(100,"gather"), INNER(56,"inner"), OUTER(56,"outer"),
        EAST(56,"east"), WEST(56,"west"), OPEN(60,"open");

        final int ticks;
        final Component name;
        Phase(int ticks,String key){this.ticks=ticks;this.name=Component.translatable("bell_below.jugcraft."+key);}
        boolean rising(){return this==INNER || this==EAST;}

        // Use the same *block* boundaries as the inlay, also when airborne.
        boolean marked(int x,int z){
            int r2=x*x+z*z;
            return r2<=81 && switch(this){
                case INNER -> r2<=25;
                case OUTER -> r2>25;
                case EAST -> x>0;
                case WEST -> x<0;
                default -> false;
            };
        }
    }
    private static final Phase[] PHASES=Phase.values(), TOLLS={Phase.INNER,Phase.OUTER,Phase.EAST,Phase.WEST};
    private static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(BellBelow.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SINCE=SynchedEntityData.defineId(BellBelow.class,EntityDataSerializers.LONG);
    private static final float HEALTH=84;
    private static final int MAX_CREW=4;
    private final Encounter encounter=new Encounter(this,this::position);
    private final Set<UUID> signed=new HashSet<>();
    private final LinkedHashMap<UUID,Singer> crew=new LinkedHashMap<>();
    private BlockPos home;
    private ServerBossEvent bar;
    private int elapsed,next;

    // Encounter also observes support near an arena. Start each helper's
    // tally on signup, so helping before joining cannot earn a reward.
    private record Singer(ServerPlayer player,float healed,float warded){
        boolean earned(Encounter.Share share){
            return share!=null && (share.damage()>0 || share.healing()-healed>=Encounter.HEALING
                    || share.warding()-warded>=Encounter.WARDING);
        }
    }

    public BellBelow(EntityType<? extends BellBelow> type,Level level){
        super(type,level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
        xpReward=0;
    }
    public static AttributeSupplier.Builder createAttributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,HEALTH)
                .add(Attributes.MOVEMENT_SPEED,0).add(Attributes.KNOCKBACK_RESISTANCE,1);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);
        b.define(MOTION,Phase.GATHER.ordinal());
        b.define(SINCE,0L);
    }
    public Phase phase(){return PHASES[entityData.get(MOTION)];}
    public float progress(float partialTick){
        return Math.clamp((level().getGameTime()-entityData.get(SINCE)+partialTick)/phase().ticks,0f,1f);
    }
    private static Component text(String key){return Component.translatable("bell_below.jugcraft."+key);}
    private static boolean refuse(ServerPlayer player,String key){
        player.sendSystemMessage(text(key));
        return false;
    }
    private static UUID id(BlockPos c){
        return UUID.nameUUIDFromBytes(("jugcraft:bell_below/"+c.asLong()).getBytes(StandardCharsets.UTF_8));
    }
    private static boolean arena(ServerLevel w,BlockPos c){
        return w.dimension().equals(Spaceflight.MOON) && w.getDifficulty()!=Difficulty.PEACEFUL
                && w.hasChunksAt(c.offset(-9,0,-9),c.offset(9,14,9)) && InvertedChoir.authentic(w,c);
    }
    private static boolean inside(Entity e,BlockPos c){
        var pos=e.blockPosition();
        int dx=pos.getX()-c.getX(), dz=pos.getZ()-c.getZ();
        return pos.getY()>c.getY() && pos.getY()<=c.getY()+14
                && Math.abs(dx)<=9 && Math.abs(dz)<=9 && dx*dx+dz*dz<=81;
    }
    private static boolean eligible(ServerPlayer p,ServerLevel w,BlockPos c){
        return p.level()==w && !p.isRemoved() && LairBosses.eligible(p) && !Authority.isStandIn(p)
                && p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL && !p.isPassenger() && !p.isVehicle()
                && w.getServer().getPlayerList().getPlayer(p.getUUID())==p && inside(p,c);
    }

    public static boolean start(ServerPlayer p,BlockPos c){
        var w=p.level();
        if(!arena(w,c) || p.distanceToSqr(Vec3.atCenterOf(c.south(8)))>16)return refuse(p,"broken");
        if(!eligible(p,w,c) || !Suit.sealed(p) || Suit.air(p.getItemBySlot(EquipmentSlot.CHEST))<=0)
            return refuse(p,"survival");

        var old=w.getEntity(id(c));
        if(old instanceof BellBelow bell && bell.live(w))return bell.join(p);
        if(old!=null)return refuse(p,"reset");
        var bell=InvertedChoir.BELL.create(w,EntitySpawnReason.EVENT);
        if(bell==null)return refuse(p,"broken");
        bell.home=c.immutable();
        bell.setUUID(id(c));
        bell.snapTo(c.getX()+.5,c.getY()+1,c.getZ()+.5,0,0);
        bell.setYBodyRot(0);
        bell.setYHeadRot(0);
        if(!w.noCollision(bell,bell.getBoundingBox()) || !w.addFreshEntity(bell))return refuse(p,"broken");
        bell.bar=new ServerBossEvent(bell.getUUID(),Phase.GATHER.name,
                BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS);
        bell.entityData.set(SINCE,w.getGameTime());
        bell.encounter.begin();
        return bell.join(p);
    }

    private boolean join(ServerPlayer p){
        UUID key=p.getUUID();
        if(signed.contains(key))return refuse(p,active(p,p.level()) ? "joined" : "left");
        if(signed.size()>=MAX_CREW)return refuse(p,"full");
        if(phase()!=Phase.GATHER && phase()!=Phase.OPEN)return refuse(p,"wait");
        var before=encounter.share(p);
        signed.add(key);
        crew.put(key,new Singer(p,before==null ? 0 : before.healing(),before==null ? 0 : before.warding()));
        float ratio=getHealth()/getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH*LairBosses.partyScale(signed.size(),.5,2.5));
        setHealth(getMaxHealth()*ratio);
        bar.addPlayer(p);
        p.sendSystemMessage(text("joined"));
        return true;
    }

    private boolean live(ServerLevel w){
        return home!=null && level()==w && isAlive() && encounter.underway() && w.getEntity(getUUID())==this
                && blockPosition().equals(home.above()) && arena(w,home);
    }
    private boolean active(ServerPlayer p,ServerLevel w){
        var entry=crew.get(p.getUUID());
        return entry!=null && entry.player==p && eligible(p,w,home);
    }

    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w) || isDeadOrDying())return;
        if(!live(w)){
            discard();
            return;
        }
        crew.values().removeIf(s->{
            var p=s.player;
            if(eligible(p,w,home))return false;
            bar.removePlayer(p);
            if(!p.isRemoved())p.sendSystemMessage(text("left"));
            return true;
        });
        if(crew.isEmpty()){
            discard();
            return;
        }

        Phase phase=phase();
        if(++elapsed>=phase.ticks){
            if(phase==Phase.OPEN || phase==Phase.GATHER){
                change(w,TOLLS[next]);
                next=(next+1)%TOLLS.length;
            }else{
                for(var s:crew.values())strike(w,s.player,phase);
                if(isAlive())change(w,Phase.OPEN);
            }
        }else if(phase!=Phase.OPEN && phase!=Phase.GATHER && elapsed%14==0){
            for(var s:crew.values())warn(w,s.player,phase);
        }
    }

    private void change(ServerLevel w,Phase phase){
        elapsed=0;
        entityData.set(MOTION,phase.ordinal());
        entityData.set(SINCE,w.getGameTime());
        bar.setName(phase.name);
        bar.setColor(phase==Phase.OPEN ? BossEvent.BossBarColor.GREEN :
                phase.rising() ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.RED);
        for(var s:crew.values()){
            var p=s.player;
            p.sendOverlayMessage(phase.name);
            p.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.NOTE_BLOCK_CHIME.value()),SoundSource.HOSTILE,
                    p.getX(),p.getEyeY(),p.getZ(),.85f,phase==Phase.OPEN ? 1f : phase.rising() ? 1.55f : .55f,
                    p.getRandom().nextLong()));
            if(phase!=Phase.OPEN)warn(w,p,phase);
        }
    }

    // Two rings of sparks, clipped to the warned tiles. Four pulses per
    // warning and at most four recipients. Never broadcast into the city.
    private void warn(ServerLevel w,ServerPlayer p,Phase phase){
        var spark=phase.rising() ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK;
        for(int radius:new int[]{4,7})for(int i=0;i<16;i++){
            double angle=i*Math.PI/8;
            int x=(int)Math.round(Math.sin(angle)*radius), z=(int)Math.round(Math.cos(angle)*radius);
            if(phase.marked(x,z))
                w.sendParticles(p,spark,false,true,getX()+x,getY()+.18,getZ()+z,3,.17,.12,.17,.02);
        }
    }

    private void strike(ServerLevel w,ServerPlayer p,Phase phase){
        if(!active(p,w) || !phase.marked(p.getBlockX()-home.getX(),p.getBlockZ()-home.getZ()))return;
        var was=p.getDeltaMovement();
        if(!p.hurtServer(w,damageSources().mobAttack(this),LairBosses.damage(4f)) || !active(p,w))return;
        // Cancel the vanilla horizontal knockback at the rim. A lift rises
        // about two blocks in lunar gravity; a press arrests a jump.
        p.setDeltaMovement(phase.rising() ? new Vec3(was.x,.29,was.z) : new Vec3(was.x*.35,-.38,was.z*.35));
        p.resetFallDistance();
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){
        if(phase()!=Phase.OPEN || !live(w) || !(Encounter.striker(source) instanceof ServerPlayer p)
                || !active(p,w) || source.getDirectEntity()==null || source.getDirectEntity().level()!=w
                || !inside(source.getDirectEntity(),home))return false;
        float before=getHealth();
        if(!super.hurtServer(w,source,amount))return false;
        float lost=before-getHealth();
        if(lost>0)encounter.damage(p,lost);
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0f,1f));
        if(lost>0 && isDeadOrDying() && w.getEntity(getUUID())==this && arena(w,home)
                && active(p,w) && encounter.claim()){
            bar.removeAllPlayers();
            for(var s:crew.values()){
                if(!active(s.player,w))continue;
                if(s.earned(encounter.share(s.player)))InvertedChoir.win(s.player,home);
                else s.player.sendSystemMessage(text("assist"));
            }
        }
        return true;
    }

    @Override public void remove(RemovalReason reason){
        if(bar!=null)bar.removeAllPlayers();
        if(encounter.underway()){
            encounter.abandon();
            for(var s:crew.values())if(!s.player.isRemoved())s.player.sendSystemMessage(text("reset"));
        }
        super.remove(reason);
    }
    @Override public void travel(Vec3 input){setDeltaMovement(Vec3.ZERO);}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity e){}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override protected boolean canRide(Entity vehicle){return false;}
    @Override public boolean canBeAffected(MobEffectInstance effect){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public boolean shouldDropExperience(){return false;}
    @Override protected void dropAllDeathLoot(ServerLevel level,DamageSource source){}
}
