package io.github.jimbozoomer.jugcraft.krampus;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Two roaming elves and an invited encounter. No terrain damage, inventory theft or global invasion ticks. */
public final class WinterCourt extends Monster {
    private final ServerBossEvent bar;
    private int toll;

    public WinterCourt(EntityType<? extends WinterCourt> type, Level level) {
        super(type,level);
        bar = type == Krampus.KING ? new ServerBossEvent(UUID.randomUUID(),type.getDescription(),
            BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS) : null;
        xpReward = bar == null ? 6 : 80;
    }

    static AttributeSupplier.Builder attributes(double hp, double speed, double damage) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.MOVEMENT_SPEED,speed)
            .add(Attributes.ATTACK_DAMAGE,damage).add(Attributes.FOLLOW_RANGE,22)
            .add(Attributes.KNOCKBACK_RESISTANCE,hp>100?.75:0);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.05,false));
        goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.65));
        goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    @Override public int getMaxSpawnClusterSize() { return 2; }
    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bar!=null) bar.addPlayer(player);
    }
    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bar!=null) bar.removePlayer(player);
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (bar==null) {
            if (getType()==Krampus.THIEF && getTarget()!=null && tickCount%100==0)
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME,.8F,1.5F);
            return;
        }
        bar.setProgress(getHealth()/getMaxHealth());
        if (getTarget()==null) { toll=0; return; }
        // Two warnings before a short chill. Players can leave the ring or break line of sight.
        toll++;
        if (toll==100 || toll==120 || toll==140) {
            playSound(SoundEvents.BELL_BLOCK,2F,toll==140?.55F:.85F);
            for (int i=0;i<36;i++) {
                double a=2*Math.PI*i/36;
                world.sendParticles(ParticleTypes.SNOWFLAKE,getX()+6*Math.cos(a),getY()+.6,getZ()+6*Math.sin(a),2,.08,.2,.08,0);
            }
        }
        if (toll>=140) {
            toll=0;
            for (var p:world.getEntitiesOfClass(ServerPlayer.class,getBoundingBox().inflate(6)))
                if (!p.isCreative() && !p.isSpectator() && distanceToSqr(p)<=36 && hasLineOfSight(p))
                    p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,50,1),this);
        }
    }

    static boolean call(ServerPlayer p, BlockPos altar) {
        var level=p.level();
        if (!level.dimension().equals(Krampus.HOLLOW) || level.getDifficulty()==Difficulty.PEACEFUL
                || p.isSpectator() || !level.getEntitiesOfClass(WinterCourt.class,new AABB(altar).inflate(64),
                    e -> e.isAlive() && e.getType()==Krampus.KING).isEmpty()) {
            p.sendOverlayMessage(Component.translatable("message.jugcraft.krampus.unavailable"));
            return false;
        }
        var king=Krampus.KING.create(level,EntitySpawnReason.EVENT);
        if (king==null) return false;
        for (int radius=2;radius<=5;radius++) for (int x=-radius;x<=radius;x++) for (int z=-radius;z<=radius;z++) {
            if (Math.max(Math.abs(x),Math.abs(z))!=radius) continue;
            var pos=altar.offset(x,0,z);
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos.below()).isSolidRender()) continue;
            king.snapTo(Vec3.atBottomCenterOf(pos),0,0);
            if (!level.noCollision(king) || level.containsAnyLiquid(king.getBoundingBox())
                    || !level.getEntities(king,king.getBoundingBox(),Entity::isAlive).isEmpty()) continue;
            king.setPersistenceRequired();
            if (!p.isCreative()) king.setTarget(p);
            if (!level.addFreshEntity(king)) return false;
            level.playSound(null,altar,SoundEvents.BELL_BLOCK,SoundSource.HOSTILE,3,.55F);
            return true;
        }
        p.sendOverlayMessage(Component.translatable("message.jugcraft.krampus.room"));
        return false;
    }
}
