package io.github.jimbozoomer.jugcraft.snowmobile;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Runner contact, driver input, towing and collisions are resolved on the same server tick. */
public final class HillSled extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> MOTION =
            SynchedEntityData.defineId(HillSled.class, EntityDataSerializers.INT);
    private static final int TOW_BIT = 1 << 16;
    private static final TagKey<Block> SLED_SNOW = TagKey.create(Registries.BLOCK, Jugcraft.id("sled_snow"));
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID owner;
    private float lean;
    private boolean lastForward;
    private int strokeCooldown;
    private int kickPhase;
    private int previousMotion, currentPose;

    public HillSled(EntityType<? extends HillSled> type, Level level) {
        super(type, level);
    }

    public HillSleds.Kind kind() {
        if (getType() == HillSleds.TOBOGGAN) return HillSleds.Kind.TOBOGGAN;
        if (getType() == HillSleds.KICKSLED) return HillSleds.Kind.KICKSLED;
        return HillSleds.Kind.RUNNER;
    }

    void assign(UUID id) { owner = id; }
    public @Nullable UUID owner() { return owner; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(MOTION, 0); }
    @Override public LinearInterpolationHandler createInterpolationHandler() { return SmoothFlight.handler(this); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return !isRemoved(); }
    @Override public boolean canCollideWith(Entity other) { return !other.isPassengerOfSameVehicle(this); }
    @Override public float maxUpStep() { return 1.01F; }

    private AABB footprint(Vec3 position, float yaw) {
        var k = kind();
        double a = Math.toRadians(yaw), c = Math.abs(Math.cos(a)), s = Math.abs(Math.sin(a));
        double x = (k.width*c + k.length*s)*.5, z = (k.length*c + k.width*s)*.5;
        return new AABB(position.x-x, position.y, position.z-z, position.x+x, position.y+k.height, position.z+z);
    }
    @Override protected AABB makeBoundingBox(Vec3 pos) { return footprint(pos, getYRot()); }

    @Override protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < kind().seats;
    }

    public double seatForward(Entity rider) {
        return seatForward(rider == getFirstPassenger());
    }
    private double seatForward(boolean driver) {
        return switch (kind()) {
            case RUNNER -> -.07;
            case TOBOGGAN -> driver ? .32 : -.60;
            case KICKSLED -> driver ? -.62 : .26;
        };
    }
    public double seatHeight(Entity rider) {
        return seatHeight(rider == getFirstPassenger());
    }
    private double seatHeight(boolean driver) {
        return switch (kind()) {
            case RUNNER -> .36;
            case TOBOGGAN -> .26;
            case KICKSLED -> driver ? .83 : .48;
        };
    }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size, float scale) {
        return new Vec3(0, seatHeight(rider), seatForward(rider)).yRot(-getYRot()*Mth.DEG_TO_RAD);
    }
    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        passenger.setYBodyRot(getYRot());
    }
    @Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
        if (!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator() || isRemoved())
            return InteractionResult.FAIL;
        if (p.isSecondaryUseActive()) {
            if ((owner != null && !owner.equals(p.getUUID())) || isVehicle() || !onGround()
                    || getDeltaMovement().horizontalDistanceSqr() > .0025)
                return InteractionResult.FAIL;
            var floor = BlockPos.containing(getX(), getY()-.02, getZ());
            boolean publicLaunch = LanternHillRaces.isLaunchPad(p.level(), floor)
                    && SnowVehicles.clearToTravel(p.level(), p.getUUID(), getBoundingBox());
            if (!publicLaunch && !SnowVehicles.mayHandle(p, getBoundingBox())) return InteractionResult.FAIL;
            var item = switch (kind()) {
                case RUNNER -> HillSleds.RUNNER_ITEM;
                case TOBOGGAN -> HillSleds.TOBOGGAN_ITEM;
                case KICKSLED -> HillSleds.KICKSLED_ITEM;
            };
            if (!p.getInventory().add(new ItemStack(item))) {
                p.sendOverlayMessage(Component.translatable("hint.jugcraft.snow_vehicle_space"));
                return InteractionResult.FAIL;
            }
            discard();
            return InteractionResult.SUCCESS;
        }
        boolean frontSeat = getPassengers().isEmpty();
        Vec3 hip = position().add(new Vec3(0, seatHeight(frontSeat), seatForward(frontSeat)).yRot(-getYRot()*Mth.DEG_TO_RAD));
        double half = p.getBbWidth()*.5;
        var headroom = new AABB(hip.x-half, hip.y+.06, hip.z-half, hip.x+half, hip.y+1.02*p.getScale(), hip.z+half);
        if (!SnowVehicles.clearToTravel(p.level(), p.getUUID(), getBoundingBox())
                || p.level().getBlockCollisions(p,headroom).iterator().hasNext() || !p.startRiding(this))
            return InteractionResult.FAIL;
        if (owner == null) assign(p.getUUID());
        if (p == getFirstPassenger()) {
            p.sendOverlayMessage(Component.translatable("hint.jugcraft." + kind().id, Component.keybind("key.forward"),
                    Component.keybind("key.back")));
        }
        return InteractionResult.SUCCESS;
    }

    /** Terrain height beneath a runner sample. A cliff or wall outside the contact range contributes no grade. */
    private double support(ServerLevel world, double x, double z) {
        int blockX = Mth.floor(x), blockZ = Mth.floor(z);
        int start = Mth.floor(getY() + .99);
        var sample = new BlockPos.MutableBlockPos();
        double localX = x-blockX, localZ = z-blockZ;
        for (int y = start; y >= Mth.floor(getY()-1.15); y--) {
            sample.set(blockX, y, blockZ);
            if (!world.hasChunkAt(sample)) return getY();
            var state = world.getBlockState(sample);
            if (state.isAir()) continue;
            if (state.is(Blocks.POWDER_SNOW) && Math.abs(y + 1 - getY()) <= 1.04) return y + 1;
            double top = Double.NEGATIVE_INFINITY;
            for (var box : state.getCollisionShape(world, sample).toAabbs()) {
                if (box.minX <= localX && box.maxX >= localX && box.minZ <= localZ && box.maxZ >= localZ) {
                    top = Math.max(top, y + box.maxY);
                }
            }
            if (Math.abs(top-getY()) <= 1.04) return top;
        }
        return getY();
    }

    private boolean snow(BlockState state) {
        return state.is(SLED_SNOW);
    }

    private boolean orient(ServerLevel world, UUID driver, float targetYaw) {
        var rotated = footprint(position(), targetYaw);
        if (!SnowVehicles.clearToTravel(world, driver, rotated) || !world.noCollision(this, rotated.deflate(.0001)))
            return false;
        setYRot(Mth.wrapDegrees(targetYaw));
        setBoundingBox(rotated);
        return true;
    }

    /** Make room for a slow pivot when a runner tip is resting against a bank. */
    private void shuffleClear(ServerLevel world, UUID driver, float yaw) {
        Vec3 axis = Vec3.directionFromRotation(0, getYRot()).scale(.04);
        Vec3 side = new Vec3(axis.z, 0, -axis.x);
        for (Vec3 step : new Vec3[]{axis.reverse(), side, side.reverse(), axis}) {
            var target = footprint(position().add(step), yaw);
            var swept = getBoundingBox().expandTowards(step).minmax(target);
            if (!SnowVehicles.clearToTravel(world, driver, swept) || !world.noCollision(this, swept.deflate(.0001))) continue;
            move(MoverType.SELF, step);
            orient(world, driver, yaw);
            return;
        }
    }

    @Override public void tick() {
        super.tick();
        setBoundingBox(makeBoundingBox());
        if (!(level() instanceof ServerLevel world)) {
            previousMotion = currentPose;
            currentPose = entityData.get(MOTION);
            return;
        }
        ServerPlayer driver = getFirstPassenger() instanceof ServerPlayer p ? p : null;
        if (GoblinRopeTow.tick(this, world, driver)) {
            lastForward = false;
            lean = 0;
            publishPose();
            return;
        }
        var input = driver == null ? null : driver.getLastClientInput();
        var previous = getDeltaMovement();
        boolean liquid = isInWater() || isInLava();
        var speed = new Vec3(previous.x, 0, previous.z);
        var k = kind();
        boolean forward = input != null && input.forward();
        int turn = input == null ? 0 : (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        boolean brake = input != null && (input.backward() || input.jump());
        lean += Math.clamp(turn - lean, -.25F, .25F);
        if (strokeCooldown > 0) strokeCooldown--;
        if (kickPhase > 0) kickPhase--;
        if (onGround() && !liquid && driver != null) {
            var below = world.getBlockState(BlockPos.containing(getX(), getY()-.045, getZ()));
            boolean ice = below.is(BlockTags.ICE);
            boolean snow = snow(below) || snow(world.getBlockState(blockPosition()));
            double friction = ice ? .48 : snow ? 1 : 4.6;
            double speedBefore = speed.length();
            double steer = Math.min(1, speedBefore/.15) * k.turnDegrees * (ice ? .70 : 1)
                    * (1-.34*Math.min(1,speedBefore/k.speedLimit));
            boolean shuffling = turn != 0 && speedBefore < .065;
            if (shuffling) steer = Math.max(steer, k.turnDegrees * .22);
            if (Math.abs(lean * steer) > .01) {
                float yaw = getYRot() + (float)(lean * steer);
                if (!orient(world, driver.getUUID(), yaw) && shuffling) shuffleClear(world, driver.getUUID(), yaw);
            }
            var aim = Vec3.directionFromRotation(0, getYRot());
            double along = speed.dot(aim);
            double sideRetention = 1-k.grip*(ice ? .53 : 1);
            speed = aim.scale(along).add(speed.subtract(aim.scale(along)).scale(sideRetention));
            double probe = 1.35;
            double dx = (support(world, getX()-probe, getZ())-support(world, getX()+probe, getZ()))/(2*probe);
            double dz = (support(world, getX(), getZ()-probe)-support(world, getX(), getZ()+probe))/(2*probe);
            speed = speed.add(.085*dx, 0, .085*dz);
            // A kick is a single ground stroke. A held key cannot continuously power the kicksled.
            if (k == HillSleds.Kind.KICKSLED) {
                if (forward && !lastForward && strokeCooldown == 0 && !brake && along < .47) {
                    speed = speed.add(aim.scale(ice || snow ? .135 : .053));
                    strokeCooldown = 8; kickPhase = 9;
                }
            } else if (forward && !brake && along < .16) {
                speed = speed.add(aim.scale(k == HillSleds.Kind.RUNNER ? .032 : .024));
            }
            double drag = (brake ? .069 : k.drag*.27) * friction;
            speed = speed.scale(Math.max(0, 1-drag/Math.max(.00001,speed.length())));
        } else {
            speed = speed.scale(liquid ? .65 : driver == null ? .64 : .997);
        }
        lastForward = forward && (onGround() || lastForward);
        double limit = k.speedLimit;
        if (speed.lengthSqr() > limit*limit) speed = speed.normalize().scale(limit);
        if (driver == null && speed.lengthSqr() < .0002) speed = Vec3.ZERO;
        var motion = new Vec3(speed.x, Math.max(-.98,(previous.y-.08)*.98), speed.z);
        var authority = driver != null ? driver.getUUID() : owner;
        if (!SnowVehicles.clearToTravel(world, authority, getBoundingBox().expandTowards(motion))) {
            motion = new Vec3(0, motion.y, 0);
        }
        var before = position();
        move(MoverType.SELF, motion);
        var travelled = position().subtract(before);
        // Ascending a step spends momentum, including on stairs built outside the marked racecourse.
        double uphill = Math.max(0, travelled.y);
        double retention = Math.max(.25, 1 - uphill*.56);
        setDeltaMovement(travelled.x*retention, verticalCollision ? 0 : motion.y, travelled.z*retention);
        publishPose();
    }

    /** Move a single tow increment. The controller can release rather than pulling through a blocked bay. */
    public boolean pullTow(Vec3 target) {
        if (!(level() instanceof ServerLevel world) || !(getFirstPassenger() instanceof ServerPlayer rider)) return false;
        Vec3 delta = target.subtract(position());
        if (!Double.isFinite(delta.lengthSqr()) || delta.horizontalDistance() > 1.1 || Math.abs(delta.y) > 1.15) return false;
        double distance = delta.horizontalDistance();
        if (distance > .008) {
            float yaw = (float)Math.toDegrees(Math.atan2(-delta.x, delta.z));
            if (Math.abs(Mth.wrapDegrees(yaw-getYRot())) > .05F && !orient(world, rider.getUUID(), yaw)) return false;
        }
        double scale = Math.min(1,.19/Math.max(.00001,distance));
        // The overhead cable supplies traction across the ground. Y comes from actual runner
        // contact and vanilla step-up; lifting toward a distant uphill anchor ungrounds the sled.
        Vec3 moveBy = new Vec3(delta.x*scale, -.12, delta.z*scale);
        if (!SnowVehicles.clearToTravel(world, rider.getUUID(), getBoundingBox().expandTowards(moveBy))) return false;
        Vec3 before = position();
        move(MoverType.SELF, moveBy);
        var travelled = position().subtract(before);
        setDeltaMovement(travelled.x, 0, travelled.z);
        return distance < .018 || travelled.horizontalDistance() >= moveBy.horizontalDistance()*.55;
    }

    private void publishPose() {
        int tow = GoblinRopeTow.isAttached(this) ? TOW_BIT : 0;
        entityData.set(MOTION, (Math.round(lean*100)&255) | (kickPhase<<8) | tow);
    }
    public boolean isTowed() { return (entityData.get(MOTION) & TOW_BIT) != 0; }
    public float lean(float partial) {
        return Mth.lerp(partial,(byte)previousMotion*.01F,(byte)currentPose*.01F);
    }
    public float stroke(float partial) {
        float t = Mth.lerp(partial, (previousMotion>>8)&255, (currentPose>>8)&255);
        return t <= 0 ? 0 : Mth.sin((9-t)/9 * Mth.PI);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        if (owner != null) out.putString("Owner",owner.toString());
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        try { owner = UUID.fromString(in.getStringOr("Owner","")); }
        catch (IllegalArgumentException ignored) { owner = null; }
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}

