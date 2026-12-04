package io.github.jimbozoomer.jugcraft.krampus;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Local elf bands and invited encounters. Only ordinary elves take part in biome spawning. */
public final class WinterCourt extends Monster {
    private static final EntityDataAccessor<Boolean> CAPTAIN=SynchedEntityData.defineId(WinterCourt.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CASTING=SynchedEntityData.defineId(WinterCourt.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CROWNED=SynchedEntityData.defineId(WinterCourt.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CREW=SynchedEntityData.defineId(WinterCourt.class,EntityDataSerializers.INT);
    private final CourtLord lord;
    private final ServerBossEvent bar;
    private ElfPatrol patrol;
    private WinterRite rite, displayedRite;
    private int displayedPhase=-1;
    private Component displayedName;
    private boolean displayedCrown;
    private int remaining, delay=65, turn, waves;

    public WinterCourt(EntityType<? extends WinterCourt> type,Level level) {
        super(type,level);
        lord=CourtLord.of(type);
        bar=lord==null ? null : new ServerBossEvent(UUID.randomUUID(),type.getDescription(),
            lord.color,BossEvent.BossBarOverlay.NOTCHED_6);
        xpReward=lord==null?6:lord==CourtLord.KING?120:40;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CREW,-1).define(CAPTAIN,false).define(CASTING,false).define(CROWNED,false);
    }

    public CourtLord lord() { return lord; }
    public boolean isCaptain() { return entityData.get(CAPTAIN); }
    void captain(boolean value) { entityData.set(CAPTAIN,value); }
    public ElfCrew crew() { return ElfCrew.fromIndex(entityData.get(CREW)); }
    void crew(ElfCrew crew) { entityData.set(CREW,crew==null?-1:crew.ordinal()); }
    @Override protected Component getTypeName() {
        return isCaptain() && crew()!=null ? Component.translatable("crew.jugcraft.captain",
            Component.translatable("crew.jugcraft."+crew().id)) : super.getTypeName();
    }
    public boolean casting() { return entityData.get(CASTING); }
    public boolean crowned() { return entityData.get(CROWNED); }
    boolean patrolFollows(UUID id) { return patrol!=null && patrol.follows(id); }

    static AttributeSupplier.Builder attributes(double hp,double speed,double damage) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.MOVEMENT_SPEED,speed)
            .add(Attributes.ATTACK_DAMAGE,damage).add(Attributes.FOLLOW_RANGE,hp>100?32:22)
            .add(Attributes.ARMOR,hp>=300?10:hp>=150?8:hp>100?4:0)
            .add(Attributes.KNOCKBACK_RESISTANCE,hp>100?.78:0);
    }

    @Override protected void registerGoals() {
        // Called from the base constructor before instance fields are initialized.
        goalSelector.addGoal(0,new FloatGoal(this));
        if (CourtLord.of(getType())==null) {
            patrol=new ElfPatrol(this);
            goalSelector.addGoal(3,patrol);
        } else goalSelector.addGoal(1,new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK)); }
            @Override public boolean canUse() { return casting(); }
            @Override public void start() { getNavigation().stop(); }
        });
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.05,false));
        goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.72,50));
        goalSelector.addGoal(5,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(6,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    @Override public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor world,EntitySpawnReason reason) {
        if (!super.checkSpawnRules(world,reason)) return false;
        if (reason!=EntitySpawnReason.NATURAL || patrol==null || !(world instanceof ServerLevel level)) return true;
        // Allow siblings placed by the same spawn pass to gather. A later pack must start
        // well away from an existing one. This only queries loaded entities after vanilla
        // finds valid ground. No extra spawn timer, chunk tickets or changes to mob caps.
        int siblings=0;
        for (var other:level.getEntitiesOfClass(WinterCourt.class,getBoundingBox().inflate(48,16,48),
                e->e.isAlive() && e.lord()==null)) {
            double distance=distanceToSqr(other);
            if (distance>48*48) continue;
            if (other.tickCount>0 || distance>14*14 || ++siblings>=4) return false;
        }
        return true;
    }

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,
            EntitySpawnReason reason,SpawnGroupData group) {
        var result=super.finalizeSpawn(level,difficulty,reason,group);
        return patrol!=null && reason==EntitySpawnReason.NATURAL ? patrol.enlist(result) : result;
    }

    @Override public int getMaxSpawnClusterSize() { return 4; }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (patrol!=null) patrol.save(out);
        else {
            out.putBoolean("LongNightCrown",crowned());
            out.putInt("LongNightWaves",waves);
            out.putInt("LongNightTurn",turn);
        }
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        if (patrol!=null) patrol.read(in);
        else {
            entityData.set(CROWNED,in.getBooleanOr("LongNightCrown",false));
            waves=in.getIntOr("LongNightWaves",0);
            turn=in.getIntOr("LongNightTurn",0);
            // Always show a fresh warning after load, even if the chunk unloaded on the last beat.
            cancelRite();
        }
    }

    @Override protected void dropCustomDeathLoot(ServerLevel w,DamageSource source,boolean byPlayer) {
        super.dropCustomDeathLoot(w,source,byPlayer);
        if (isCaptain()) {
            spawnAtLocation(w,new ItemStack(Krampus.item("black_mark"),2));
            if (crew()!=null) spawnAtLocation(w,Krampus.tribute(crew().standard()));
        }
        if (crowned()) {
            spawnAtLocation(w,Krampus.item("long_night_crown"));
            spawnAtLocation(w,Krampus.item("aurora_bridle"));
            spawnAtLocation(w,Krampus.tribute("throne"));
            spawnAtLocation(w,new ItemStack(net.minecraft.world.item.Items.NETHERITE_INGOT,2));
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bar!=null) bar.addPlayer(player);
    }
    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bar!=null) bar.removePlayer(player);
    }

    private int phase() {
        float fraction=getHealth()/getMaxHealth();
        return fraction<=1f/3?2:fraction<=2f/3?1:0;
    }

    private void cancelRite() {
        rite=null;
        entityData.set(CASTING,false);
        delay=55;
    }

    @Override protected void customServerAiStep(ServerLevel world) {
        super.customServerAiStep(world);
        if (!isAlive()) return;
        if (patrol!=null) {
            patrol.update(world);
            if (getType()==Krampus.THIEF && getTarget()!=null && tickCount%100==0)
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME,.8F,1.5F);
            return;
        }
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0f,1f));
        if (getTarget()==null || !getTarget().isAlive()) {
            cancelRite();
            refreshTitle();
            return;
        }
        int phase=phase();
        if (lord==CourtLord.KING && waves<phase+(crowned()?1:0) && rite==null) {
            waves++;
            callBand(world);
        }
        if (rite==null && --delay<=0) {
            rite=WinterRite.plan(this,world,turn++,phase,crowned());
            remaining=rite.duration();
            entityData.set(CASTING,true);
            getNavigation().stop();
        }
        if (rite!=null) {
            rite.signal(world,this,remaining);
            if (remaining--==0) {
                rite.resolve(world,this);
                cancelRite();
                delay=lord==CourtLord.KING ? 66-14*phase-(crowned()?10:0) : 74-8*phase;
            }
        }
        refreshTitle();
    }

    private void refreshTitle() {
        if (displayedPhase==phase() && displayedRite==rite && displayedCrown==crowned()
                && java.util.Objects.equals(displayedName,getCustomName())) return;
        displayedPhase=phase();
        displayedRite=rite;
        displayedCrown=crowned();
        displayedName=getCustomName();
        var label=title();
        if (rite!=null) label.append("   ").append(rite.warning());
        bar.setName(label);
    }

    private net.minecraft.network.chat.MutableComponent title() {
        var name=crowned()?Component.translatable("message.jugcraft.krampus.crowned"):getDisplayName().copy();
        if (lord==CourtLord.KING) name.append("  "+new String[]{"I","II","III"}[phase()]);
        return name;
    }

    private void callBand(ServerLevel world) {
        playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst().value(),1.5f,.8f);
        int count=crowned()?3:2;
        for (int i=0;i<count;i++) {
            var elf=(i==1?Krampus.THIEF:Krampus.ELF).create(world,EntitySpawnReason.EVENT);
            if (elf==null || !place(world,elf,blockPosition(),i*3)) continue;
            elf.setTarget(getTarget());
            if (world.addFreshEntity(elf)) world.sendParticles(ParticleTypes.SNOWFLAKE,elf.getX(),elf.getY()+1,elf.getZ(),20,.3,.6,.3,.02);
        }
    }

    private void prepare(ServerPlayer summoner,boolean crown) {
        entityData.set(CROWNED,crown);
        int players=level().getEntitiesOfClass(ServerPlayer.class,getBoundingBox().inflate(22),
            p->p.isAlive() && !p.isCreative() && !p.isSpectator()).size();
        double extra=Math.clamp(players-1,0,4)*(lord==CourtLord.KING?80:28)+(crown?160:0);
        if (extra>0) getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(
            Jugcraft.id("long_night_company"),extra,AttributeModifier.Operation.ADD_VALUE));
        setHealth(getMaxHealth());
        setPersistenceRequired();
        if (!summoner.isCreative()) setTarget(summoner);
    }

    static boolean call(ServerPlayer p,BlockPos altar,CourtLord lord,boolean crowned) {
        var level=p.level();
        if (!level.dimension().equals(Krampus.HOLLOW) || level.getDifficulty()==Difficulty.PEACEFUL
                || p.isSpectator() || !level.getEntitiesOfClass(WinterCourt.class,new AABB(altar).inflate(64),
                    e->e.isAlive() && e.lord()==lord).isEmpty()) {
            p.sendOverlayMessage(Component.translatable("message.jugcraft.krampus.unavailable"));
            return false;
        }
        var guest=lord.type.create(level,EntitySpawnReason.EVENT);
        if (guest!=null && place(level,guest,altar,0)) {
            guest.prepare(p,crowned);
            if (!level.addFreshEntity(guest)) return false;
            level.playSound(null,altar,SoundEvents.BELL_BLOCK,SoundSource.HOSTILE,3,.55F);
            return true;
        }
        p.sendOverlayMessage(Component.translatable("message.jugcraft.krampus.room"));
        return false;
    }

    private static boolean place(ServerLevel level, WinterCourt guest, BlockPos altar,int rotation) {
        // Prefer the open floor just in front of the stone, trying the other sides and adjacent heights.
        for (int dy:new int[]{0,1,-1}) for (int radius=2;radius<=5;radius++) {
            for (int i=0;i<8*radius;i++) {
                int edge=(i+rotation*radius+radius)%(8*radius), t=edge%(2*radius)-radius;
                int x=switch(edge/(2*radius)){case 0->t;case 1->radius;case 2->-t;default->-radius;};
                int z=switch(edge/(2*radius)){case 0->-radius;case 1->t;case 2->radius;default->-t;};
                var pos=altar.offset(x,dy,z);
                if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.getBlockState(pos.below()).isSolidRender()) continue;
                guest.snapTo(Vec3.atBottomCenterOf(pos),0,0);
                if (level.noCollision(guest) && !level.containsAnyLiquid(guest.getBoundingBox())
                        && level.getEntities(guest,guest.getBoundingBox(),Entity::isAlive).isEmpty()) return true;
            }
        }
        return false;
    }
}
