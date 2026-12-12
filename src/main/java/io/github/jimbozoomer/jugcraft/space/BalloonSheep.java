package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.*;

/** Nectar feeds the two air-filled fleece lobes on a Venusian flock animal. */
public final class BalloonSheep extends Animal implements Shearable {
    private static final EntityDataAccessor<Boolean> COAT = SynchedEntityData.defineId(BalloonSheep.class, EntityDataSerializers.BOOLEAN);
    static final int REGROW_TICKS = 2400;
    private long regrowAt = -1;

    BalloonSheep(EntityType<? extends BalloonSheep> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COAT, true);
    }
    public boolean coated() { return entityData.get(COAT); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.1));
        goalSelector.addGoal(2, new BreedGoal(this, .9));
        goalSelector.addGoal(3, new TemptGoal(this, 1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .72));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack stack) { return stack.is(OrchidFlotilla.NECTAR); }
    @Override public BalloonSheep getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return OrchidCrew.SHEEP.create(level, EntitySpawnReason.BREEDING);
    }
    @Override public boolean readyForShearing() { return isAlive() && !isBaby() && coated(); }
    @Override public void shear(ServerLevel level, SoundSource sound, ItemStack tool) {
        if (!readyForShearing()) return;
        entityData.set(COAT, false);
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, sound, 1, 1.12f);
        spawnAtLocation(level, new ItemStack(OrchidFlotilla.FLEECE, 2 + getRandom().nextInt(2)));
        gameEvent(GameEvent.SHEAR);
    }
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean clip = stack.is(Items.SHEARS) && readyForShearing();
        boolean feed = isFood(stack) && !isBaby() && !coated() && regrowAt < 0;
        if (!clip && !feed) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer who && !who.isSpectator() && Authority.mayChange(who.level(), who, blockPosition())) {
            if (clip) {
                shear(who.level(), SoundSource.PLAYERS, stack);
                stack.hurtAndBreak(1, who, hand);
            } else {
                stack.consume(1, who);
                regrowAt = who.level().getServer().overworld().getGameTime() + REGROW_TICKS;
                who.sendOverlayMessage(Component.translatable("venus.jugcraft.fleece_growing"));
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override public void tick() {
        super.tick();
        if (regrowAt >= 0 && level() instanceof ServerLevel level) growCoat(level.getServer().overworld().getGameTime());
        if (coated() && !onGround() && getDeltaMovement().y < -.085 && !isInWater()) {
            var motion = getDeltaMovement();
            setDeltaMovement(motion.x, -.085, motion.z);
            fallDistance = 0;
        }
    }
    void growCoat(long time) {
        if (regrowAt >= 0 && time >= regrowAt) {
            entityData.set(COAT, true);
            regrowAt = -1;
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("BuoyantCoat", coated());
        out.putLong("GrowFleeceAt", regrowAt);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(COAT, in.getBooleanOr("BuoyantCoat", true));
        regrowAt = in.getLongOr("GrowFleeceAt", -1);
    }
}
