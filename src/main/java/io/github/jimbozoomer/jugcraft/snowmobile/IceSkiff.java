package io.github.jimbozoomer.jugcraft.snowmobile;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import java.util.UUID;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One seat. The entity type fixes both the visible racing number and the server's speed limit. */
public final class IceSkiff extends Entity implements GeoEntity {
    public enum Race {
        LAGOON(50, 12, .31, 6.8),
        CITRUS(100, 20, .21, 5.4),
        COMET(150, 28, .14, 4.6);

        public final String id;
        public final int cc, blocksPerSecond;
        private final double grip, turn;
        private EntityType<IceSkiff> type;
        private Item item;

        Race(int cc, int speed, double grip, double turn) {
            this.cc = cc;
            id = "ice_racing_boat_" + cc + "cc";
            blocksPerSecond = speed;
            this.grip = grip;
            this.turn = turn;
        }
        public EntityType<IceSkiff> type() { return type; }
        public Item item() { return item; }
    }

    static void register() {
        IceCircuit.register();
        for (Race r : Race.values()) {
            var key = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id(r.id));
            r.type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<IceSkiff>of((type, level) -> new IceSkiff(type, level, r), MobCategory.MISC)
                    .sized(1.36F, .58F).clientTrackingRange(10).updateInterval(1).noLootTable().build(key));
            r.item = SnowVehicles.kit(r.id, r.type, (boat, id) -> boat.owner = id);
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> {
            for (Race r : Race.values()) out.accept(r.item);
        });
    }

    private static final EntityDataAccessor<Byte> RUDDER =
        SynchedEntityData.defineId(IceSkiff.class, EntityDataSerializers.BYTE);
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Race race;
    private UUID owner;
    private float turn, previousTurn;
    private float lastSeatYaw;

    private IceSkiff(EntityType<? extends IceSkiff> type, Level level, Race race) {
        super(type, level);
        this.race = race;
    }

    public Race race() { return race; }
    public float steering(float partial) { return Mth.lerp(partial, previousTurn, turn); }
    @Override public LinearInterpolationHandler createInterpolationHandler() { return SmoothFlight.handler(this); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(RUDDER, (byte)0); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return !isRemoved(); }
    @Override public boolean canCollideWith(Entity other) { return !other.isPassengerOfSameVehicle(this); }
    @Override public float maxUpStep() { return .55F; }
    @Override protected boolean canAddPassenger(Entity e) { return e instanceof Player && !isVehicle(); }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions size, float scale) {
        return new Vec3(0, .35, -.13).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        // Start the driver looking down the bow, even when boarding from the side.
        lastSeatYaw = passenger.getYRot();
    }

    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        passenger.setYBodyRot(getYRot());
        // Consume each interpolated heading change once. The rider can still glance to either
        // side. Only the local driver changes the camera, since the server receives that yaw.
        if (passenger instanceof Player player && player.isLocalPlayer()) {
            float delta = Mth.wrapDegrees(getYRot() - lastSeatYaw);
            lastSeatYaw = getYRot();
            player.setYRot(player.getYRot() + delta);
            player.yRotO += delta;
        }
        float relative = Mth.wrapDegrees(passenger.getYRot()-getYRot());
        float correction = Mth.clamp(relative, -75F, 75F) - relative;
        passenger.setYRot(passenger.getYRot()+correction);
        passenger.yRotO += correction;
        passenger.setYHeadRot(passenger.getYRot());
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
        if (!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p) || p.isSpectator() || !p.isAlive() || isRemoved() || isVehicle())
            return InteractionResult.FAIL;
        if (p.isSecondaryUseActive()) {
            if (owner != null && !owner.equals(p.getUUID()) || getDeltaMovement().horizontalDistanceSqr() > .0025
                    || !SnowVehicles.mayHandle(p, getBoundingBox())) return InteractionResult.FAIL;
            if (!p.getInventory().add(new ItemStack(race.item))) {
                p.sendOverlayMessage(Component.translatable("hint.jugcraft.snow_vehicle_space"));
                return InteractionResult.FAIL;
            }
            discard();
        } else {
            Vec3 seat = position().add(getPassengerAttachmentPoint(p, p.getDimensions(p.getPose()), 1));
            double half = p.getBbWidth() * .5;
            var headroom = new AABB(seat.x-half,seat.y,seat.z-half,seat.x+half,seat.y+1.25*p.getScale(),seat.z+half);
            if (!SnowVehicles.clearToTravel(p.level(), p.getUUID(), getBoundingBox())
                    || p.level().getBlockCollisions(p,headroom).iterator().hasNext()
                    || !p.startRiding(this)) return InteractionResult.FAIL;
            if (owner == null) owner = p.getUUID();
            p.sendOverlayMessage(Component.translatable("hint.jugcraft.ice_skiff", race.cc, race.blocksPerSecond));
        }
        return InteractionResult.SUCCESS;
    }

    private boolean runnersOnIce() {
        // Sample both rails so crossing a seam or clipping a snowy verge does not instantly stall a boat.
        double angle = -getYRot() * Mth.DEG_TO_RAD;
        for (double x = -.44; x < .5; x += .88)
            for (double z = -.44; z < .5; z += .88)
                if (level().getBlockState(BlockPos.containing(position().add(new Vec3(x,-.055,z).yRot((float)angle))))
                    .is(BlockTags.ICE)) return true;
        return false;
    }

    @Override public void tick() {
        super.tick();
        previousTurn = turn;
        if (!(level() instanceof ServerLevel world)) {
            turn = entityData.get(RUDDER) / 100f;
            if (tickCount % 3 == 0 && position().distanceToSqr(new Vec3(xo,yo,zo)) > .16 && runnersOnIce()) {
                Vec3 wake = new Vec3(.48 * (tickCount % 2 == 0 ? 1 : -1), .07, -.6).yRot(-getYRot() * Mth.DEG_TO_RAD);
                level().addParticle(ParticleTypes.SNOWFLAKE, getX()+wake.x, getY()+wake.y, getZ()+wake.z, 0,.02,0);
            }
            return;
        }
        ServerPlayer rider = getFirstPassenger() instanceof ServerPlayer p ? p : null;
        var keys = rider == null ? null : rider.getLastClientInput();
        int steering = keys == null ? 0 : (keys.right() ? 1 : 0) - (keys.left() ? 1 : 0);
        int throttle = keys == null ? 0 : (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
        boolean braking = keys != null && keys.jump();
        var waterAt = blockPosition();
        var fluid = world.getFluidState(waterAt);
        boolean afloat = fluid.is(FluidTags.WATER);
        boolean ice = !afloat && runnersOnIce();
        boolean grounded = ice || afloat || onGround();
        turn += (steering - turn) * (steering == 0 ? .44F : .26F);
        entityData.set(RUDDER, (byte)Math.round(turn * 100));
        Vec3 v = getDeltaMovement();
        double limit = race.blocksPerSecond / 20.0;
        double yawRate = ice ? race.turn : 5;
        if (grounded) setYRot(Mth.wrapDegrees(getYRot() + (float)(turn * yawRate * (braking ? 1.35 : 1))));
        Vec3 forward = new Vec3(0,0,1).yRot(-getYRot()*Mth.DEG_TO_RAD);
        double along = v.dot(forward);
        double grip = ice ? race.grip : afloat ? .42 : grounded ? .6 : .01;
        Vec3 sideways = v.subtract(forward.scale(along)).multiply(1,0,1).scale(1 - grip);
        double drag = ice ? .987 : afloat ? .9 : grounded ? .62 : .995;
        if (grounded && !braking) {
            double drive = ice ? .032 : afloat ? .033 : .021;
            along += throttle * (throttle * along < 0 ? .067 : throttle < 0 ? drive * .55 : drive);
        }
        Vec3 flat = forward.scale(Math.max(-.25, along)).add(sideways).scale(grounded && (braking || rider == null) ? .76 : drag);
        double speed = flat.horizontalDistance();
        if (speed > limit) flat = flat.scale(limit / speed);
        if (speed < .002) flat = Vec3.ZERO;
        double vertical = afloat ? Mth.clamp(v.y*.45 + (waterAt.getY()+fluid.getHeight(world,waterAt)-getY()-.24)*.28,-.18,.16)
                                 : Math.max(-2, v.y-.065);
        if (rider == null && onGround() && flat == Vec3.ZERO && !afloat && tickCount % 10 != 0) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        // Vanilla stepping requires ground contact. A floating hull has none at the lip
        // of an ice track. Lift only onto ice within normal step height, with clearance
        // for both the driver and hull. Collision and claim checks still cover the move.
        boolean climbing = false;
        if (afloat && flat.horizontalDistanceSqr() > 0) {
            double lip = waterAt.getY()+1-getY();
            if (lip > 0 && lip <= maxUpStep() && reachesIce(world, flat, waterAt.getY())) {
                var swept = getBoundingBox().expandTowards(flat.x,lip+(rider==null ? 0 : 1.45*rider.getScale()),flat.z);
                var above = new AABB(swept.minX, getY()+lip, swept.minZ, swept.maxX, swept.maxY, swept.maxZ);
                if (world.hasChunksAt(BlockPos.containing(swept.minX,swept.minY,swept.minZ),
                        BlockPos.containing(swept.maxX,swept.maxY,swept.maxZ))
                        && !world.getBlockCollisions(this,above).iterator().hasNext()) {
                    vertical=lip;
                    climbing=true;
                }
            }
        }
        Vec3 requested = flat.add(0,vertical,0);
        if (!SnowVehicles.clearToTravel(world, rider == null ? owner : rider.getUUID(), getBoundingBox().expandTowards(requested))) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 before = position();
        move(MoverType.SELF,requested);
        Vec3 actual = position().subtract(before);
        setDeltaMovement(actual.x, verticalCollision || climbing ? 0 : vertical, actual.z);
    }

    private boolean reachesIce(ServerLevel world, Vec3 travel, int y) {
        var swept=getBoundingBox().expandTowards(travel);
        for (var pos:BlockPos.betweenClosed(BlockPos.containing(swept.minX,y,swept.minZ),
                BlockPos.containing(swept.maxX,y,swept.maxZ))) {
            if (world.hasChunkAt(pos) && world.getBlockState(pos).is(BlockTags.ICE)) return true;
        }
        return false;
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
