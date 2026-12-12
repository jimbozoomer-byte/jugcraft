package io.github.jimbozoomer.jugcraft.snowmobile;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Single-seat handling, rider alignment and GeckoLib tracks. */
public final class SnowVehicle extends TrackedVehicle implements GeoEntity {
    private static final RawAnimation IDLE=RawAnimation.begin().thenLoop("idle"), DRIVE=RawAnimation.begin().thenLoop("drive"),
            REVERSE=RawAnimation.begin().thenLoop("reverse");
    private final AnimatableInstanceCache animations=GeckoLibUtil.createInstanceCache(this);
    public SnowVehicle(EntityType<? extends SnowVehicle> type,Level level) { super(type,level); }
    @Override public boolean bike() { return getType()==SnowVehicles.BIKE; }

    @Override protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player && (owner==null || passenger.getUUID().equals(owner));
    }
    // The hip contact sits in the middle of the bike cushion and on the front tier of the sled seat.
    public float seatHeightPixels() { return bike() ? 14F : 13F; }
    public float seatRearPixels() { return bike() ? 2.75F : 3.25F; }

    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger,EntityDimensions dimensions,float scale) {
        return new Vec3(0, seatHeightPixels() / 16, -seatRearPixels() / 16).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        alignDriver(passenger);
    }

    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        alignDriver(passenger);
    }

    @Override public void onPassengerTurned(Entity passenger) {
        alignDriver(passenger);
    }

    private void alignDriver(Entity passenger) {
        if (!(passenger instanceof Player rider) || rider.getVehicle() != this) return;
        float yaw = getYRot();
        // Use the same interpolation as the chassis, including across the -180/+180 seam.
        float previous = yaw - Mth.wrapDegrees(yaw - yRotO);
        rider.setYRot(yaw);
        rider.setYBodyRot(yaw);
        rider.setYHeadRot(yaw);
        rider.yRotO = previous;
        rider.yBodyRotO = previous;
        rider.yHeadRotO = previous;
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 location) {
        if(!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if(level().isClientSide()) return InteractionResult.SUCCESS;
        if(!(player instanceof ServerPlayer pilot) || !pilot.isAlive() || pilot.isSpectator() || isRemoved()) return InteractionResult.FAIL;
        if(owner!=null && !owner.equals(pilot.getUUID())) return InteractionResult.FAIL;
        if(pilot.isSecondaryUseActive()) {
            if(isVehicle() || !onGround() || getDeltaMovement().horizontalDistanceSqr()>.005 || !SnowVehicles.mayHandle(pilot,getBoundingBox()))
                return InteractionResult.FAIL;
            var kit=new ItemStack(bike()?SnowVehicles.BIKE_KIT:SnowVehicles.SLED_KIT);
            if(!pilot.getInventory().add(kit)) {
                pilot.sendOverlayMessage(Component.translatable("hint.jugcraft.snow_vehicle_space")); return InteractionResult.FAIL;
            }
            discard(); return InteractionResult.SUCCESS;
        }
        if(!SnowVehicles.clearToTravel(pilot.level(),pilot.getUUID(),getBoundingBox()) || !pilot.startRiding(this)) return InteractionResult.FAIL;
        owner=pilot.getUUID();
        pilot.sendOverlayMessage(Component.translatable("hint.jugcraft.snow_vehicle_controls", Component.keybind("key.jump")));
        return InteractionResult.SUCCESS;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SnowVehicle>("tracks",0,event->{
            float speed=signedSpeed(1);
            if(!moving() || Math.abs(speed)<.012F) {
                event.setControllerSpeed(isVehicle()?1:0);
                return event.setAndContinue(IDLE);
            }
            // A capped visual cadence keeps individual tread cleats legible at trail speed.
            event.setControllerSpeed(Math.min(5.5F,Math.abs(speed)*7F));
            return event.setAndContinue(speed<0?REVERSE:DRIVE);
        }));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
