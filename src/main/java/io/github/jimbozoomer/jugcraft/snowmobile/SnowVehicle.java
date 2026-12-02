package io.github.jimbozoomer.jugcraft.snowmobile;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Server-driven one-seat snow machine. Vanilla player input also works with remapped movement keys. */
public final class SnowVehicle extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> MOVING=SynchedEntityData.defineId(SnowVehicle.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(SnowVehicle.class,EntityDataSerializers.INT);
    // Whole thousandths of a block/tick plus a brake flag. A broadside slide still registers on the dial.
    private static final EntityDataAccessor<Integer> SPEED_AND_BRAKE=SynchedEntityData.defineId(SnowVehicle.class,EntityDataSerializers.INT);
    private static final RawAnimation IDLE=RawAnimation.begin().thenLoop("idle"), DRIVE=RawAnimation.begin().thenLoop("drive"),
            REVERSE=RawAnimation.begin().thenLoop("reverse");
    private final AnimatableInstanceCache animations=GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID owner;
    private double lastDescent;
    private float handlebar,weightShift,compression,yawRate;
    private int previousMotion,currentMotion;
    private float previousGroundSpeed,currentGroundSpeed;

    private record Chassis(double snowSpeed,double launch,double steeringDegrees,double reverseSpeed,
                           double lateralGrip,double rollingResistance,double brakeForce,float yawResponse) {}
    private static final Chassis SNOWBIKE=new Chassis(.52,.039,7.5,.19,1.19,1.0,.0094,.35F);
    private static final Chassis SNOWMOBILE=new Chassis(.66,.031,5.3,.22,.86,.80,.0092,.22F);

    private enum Trail {
        SNOW(1,.0085,.36,1,1), POWDER(.86,.023,.49,.89,.89),
        ICE(1.03,.0026,.070,.75,.41), BARE(.45,.029,.34,.86,.84);
        final double topSpeed,rollingDrag,lateralGrip,steering,brakingGrip;
        Trail(double topSpeed,double rollingDrag,double lateralGrip,double steering,double brakingGrip) {
            this.topSpeed=topSpeed; this.rollingDrag=rollingDrag; this.lateralGrip=lateralGrip;
            this.steering=steering; this.brakingGrip=brakingGrip;
        }
    }

    public SnowVehicle(EntityType<? extends SnowVehicle> type,Level level) { super(type,level); }
    public boolean bike() { return getType()==SnowVehicles.BIKE; }
    public @Nullable UUID owner() { return owner; }
    void assign(UUID id) { owner=id; }
    public boolean moving() { return entityData.get(MOVING); }
    // One tracking update holds four signed unit values. Only changed quantized values cross the network.
    private static final int STEER_SHIFT=0, SPEED_SHIFT=8, TRANSFER_SHIFT=16, SUSPENSION_SHIFT=24;
    private static int packUnit(float value,int shift) {
        return (Math.round(Math.clamp(value,-1F,1F)*100F)&255)<<shift;
    }
    private float motionValue(int shift,float partialTick) {
        float previous=(byte)(previousMotion>>>shift)*.01F, current=(byte)(currentMotion>>>shift)*.01F;
        return Mth.lerp(partialTick,previous,current);
    }
    public float steering(float partialTick) { return motionValue(STEER_SHIFT,partialTick); }
    public float signedSpeed(float partialTick) { return motionValue(SPEED_SHIFT,partialTick); }
    public float loadTransfer(float partialTick) { return motionValue(TRANSFER_SHIFT,partialTick); }
    public float suspension(float partialTick) { return motionValue(SUSPENSION_SHIFT,partialTick); }
    public float groundSpeed(float partialTick) { return Mth.lerp(partialTick,previousGroundSpeed,currentGroundSpeed); }
    public boolean braking() { return (entityData.get(SPEED_AND_BRAKE)&1)!=0; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOVING,false); builder.define(MOTION,0); builder.define(SPEED_AND_BRAKE,0);
    }
    @Override public LinearInterpolationHandler createInterpolationHandler() { return SmoothFlight.handler(this); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return !isRemoved(); }
    @Override public boolean canCollideWith(Entity other) { return !other.isPassengerOfSameVehicle(this); }
    private AABB footprint(Vec3 position,float yaw) {
        // Blockbench front-to-back lengths and ski/track widths, rounded outwards to the nearest hundredth block.
        double width=bike()?.60:1.06, length=bike()?2.25:2.70;
        double angle=Math.toRadians(yaw),sin=Math.abs(Math.sin(angle)),cos=Math.abs(Math.cos(angle));
        double x=(cos*width+sin*length)*.5, z=(sin*width+cos*length)*.5;
        return new AABB(position.x-x,position.y,position.z-z,position.x+x,position.y+(bike()?1.21:1.16),position.z+z);
    }
    @Override protected AABB makeBoundingBox(Vec3 position) { return footprint(position,getYRot()); }
    @Override public float maxUpStep() { return 1.05F; }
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

    private static boolean snow(BlockState state) {
        return state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.getBlock() instanceof SnowLayerBlock;
    }

    private Trail trail(ServerLevel world) {
        var under=world.getBlockState(BlockPos.containing(getX(),getY()-.05,getZ()));
        var at=world.getBlockState(blockPosition());
        if(under.is(Blocks.POWDER_SNOW) || at.is(Blocks.POWDER_SNOW)) return Trail.POWDER;
        if(snow(under) || snow(at)) return Trail.SNOW;
        return under.is(BlockTags.ICE)?Trail.ICE:Trail.BARE;
    }

    private void steer(ServerLevel world,Chassis chassis,Trail trail,double forward,boolean brake) {
        if(Math.abs(forward)<.012) { yawRate=0; return; }
        double running=Math.min(1,Math.abs(forward)/chassis.snowSpeed());
        // The track has to roll to turn. Quick parking turns settle into a wider arc near top speed.
        double bite=Math.min(1,Math.abs(forward)/.14)*(1-.29*running)*trail.steering;
        if(brake) bite*=bike()?1.20:1.43;
        float requested=(float)(handlebar*Math.signum(forward)*chassis.steeringDegrees()*bite);
        // The rider can centre the bars before the chassis finishes rotating. Ice and the heavy sled settle more slowly.
        float response=chassis.yawResponse()*(float)(trail==Trail.ICE?.64:1);
        yawRate=Mth.lerp(response,yawRate,requested);
        if(Math.abs(yawRate)<.018F) { yawRate=0; return; }
        float yaw=getYRot()+yawRate;
        var rotated=footprint(position(),yaw);
        if(SnowVehicles.clearToTravel(world,owner,rotated) && world.noCollision(this,rotated)) {
            setYRot(yaw); setBoundingBox(rotated);
        } else yawRate=0;
    }

    private Vec3 drive(Chassis chassis,Trail trail,Vec3 old,Vec3 heading,int throttle,boolean brake,
                       boolean counterthrottle,boolean occupied) {
        double forward=old.dot(heading);
        double target=0,rate=trail.rollingDrag*chassis.rollingResistance()+.010*forward*forward;
        if(!occupied || brake || counterthrottle) {
            // Back stops a forward roll before engaging reverse. The brake never commands reverse.
            // Rolling resistance continues under braking, including the considerable drag of deep powder.
            rate+=chassis.brakeForce()*trail.brakingGrip;
        } else if(throttle!=0) {
            double limit=throttle>0?chassis.snowSpeed():chassis.reverseSpeed();
            target=throttle*limit*trail.topSpeed;
            if(trail==Trail.SNOW) target+=throttle*Math.min(.055,lastDescent*.15);
            double fraction=Math.min(1,Math.abs(forward)/limit);
            rate=chassis.launch()*(1-.42*fraction)*Math.sqrt(trail.brakingGrip);
        }
        double along=forward+Math.clamp(target-forward,-rate,rate);
        double grip=trail.lateralGrip*chassis.lateralGrip();
        if(brake && occupied) grip*=bike()?.46:.33;
        if(!occupied) grip=Math.max(.6,grip);
        double sideways=(old.x*heading.z-old.z*heading.x)*(1-Math.min(1,grip));
        // Sliding sideways still pushes snow and scrubs the track. This brings a braked skid to an actual rest.
        double slideDrag=trail.rollingDrag*chassis.rollingResistance();
        if(brake) slideDrag+=chassis.brakeForce()*trail.brakingGrip*.10;
        sideways-=Math.clamp(sideways,-slideDrag,slideDrag);
        return new Vec3(heading.x*along+heading.z*sideways,old.y,heading.z*along-heading.x*sideways);
    }

    @Override public void tick() {
        super.tick();
        setBoundingBox(makeBoundingBox());
        previousMotion=currentMotion;
        previousGroundSpeed=currentGroundSpeed;
        if(!(level() instanceof ServerLevel world)) {
            currentMotion=entityData.get(MOTION);
            currentGroundSpeed=(entityData.get(SPEED_AND_BRAKE)>>>1)*.001F;
            return;
        }
        // Like the cavern submarine, the first passenger supplies ordinary input while the server owns vehicle movement.
        ServerPlayer pilot=getFirstPassenger() instanceof ServerPlayer p && p.getUUID().equals(owner)?p:null;
        var input=pilot==null?null:pilot.getLastClientInput();
        int throttle=input==null?0:(input.forward()?1:0)-(input.backward()?1:0);
        int turn=input==null?0:(input.right()?1:0)-(input.left()?1:0);
        boolean brake=input!=null && input.jump();
        float barRate=turn==0?.32F:bike()?.44F:.34F;
        handlebar+=Math.clamp(turn-handlebar,-barRate,barRate);
        var chassis=bike()?SNOWBIKE:SNOWMOBILE;
        boolean grounded=onGround(), inFluid=isInWater() || isInLava();
        var old=getDeltaMovement();
        var heading=Vec3.directionFromRotation(0,getYRot());
        boolean counterthrottle=throttle*old.dot(heading)<-.004;
        Vec3 horizontal;
        if(grounded && !inFluid) {
            var surface=trail(world);
            steer(world,chassis,surface,old.dot(heading),brake);
            heading=Vec3.directionFromRotation(0,getYRot());
            horizontal=drive(chassis,surface,old,heading,throttle,brake,counterthrottle,pilot!=null);
        } else {
            horizontal=old.scale(inFluid?.73:.995);
            yawRate*=inFluid?.55F:.93F;
        }
        var motion=new Vec3(horizontal.x,Math.max(-1.0,(old.y-.08)*.98),horizontal.z);
        var swept=getBoundingBox().expandTowards(motion);
        if(!SnowVehicles.clearToTravel(world,owner,swept)) motion=new Vec3(0,motion.y,0);
        var before=position();
        move(MoverType.SELF,motion);
        var travelled=position().subtract(before);
        lastDescent=onGround()?Math.max(0,-travelled.y):0;
        setDeltaMovement(travelled.x,verticalCollision?0:motion.y,travelled.z);
        currentGroundSpeed=(float)travelled.horizontalDistance();
        entityData.set(MOVING,currentGroundSpeed>.02F);
        entityData.set(SPEED_AND_BRAKE,(Math.round(currentGroundSpeed*1000F)<<1) | (brake || counterthrottle?1:0));
        // Use achieved motion: blocked tracks and an airborne throttle produce no phantom acceleration.
        double along=travelled.dot(heading);
        // Under braking the loaded front suspension takes up its travel. A throttle lift produces a gentler set.
        double transferScale=brake || counterthrottle?.031:.082;
        float longitudinal=(float)Math.clamp((along-old.dot(heading))/transferScale,-1,1);
        weightShift=Mth.lerp(.48F,weightShift,longitudinal);
        double landing=onGround() && !grounded?Math.max(0,-old.y-.075)*2:0;
        compression=Math.max(compression*.68F,(float)Math.clamp(Math.max(travelled.y,landing),0,1));
        currentMotion=packUnit(handlebar,STEER_SHIFT)|packUnit((float)(along/chassis.snowSpeed()),SPEED_SHIFT)
                |packUnit(weightShift,TRANSFER_SHIFT)|packUnit(compression,SUSPENSION_SHIFT);
        entityData.set(MOTION,currentMotion);
    }

    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount) { return false; }
    @Override protected void addAdditionalSaveData(ValueOutput out) { if(owner!=null) out.putString("Owner",owner.toString()); }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        try { owner=UUID.fromString(in.getStringOr("Owner","")); }
        catch(IllegalArgumentException ignored) { owner=null; }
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
