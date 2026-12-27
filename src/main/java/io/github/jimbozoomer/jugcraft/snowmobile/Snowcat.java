package io.github.jimbozoomer.jugcraft.snowmobile;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

/** Enclosed tracked transports. Seat zero is reserved for the owner, even while the driver is outside. */
public final class Snowcat extends TrackedVehicle {
    private static final Chassis CREW=new Chassis(.45,.025,5.0,.18,1.14,1.04,.013,.25F);
    private static final Chassis TOUR=new Chassis(.40,.017,3.05,.14,1.01,.89,.008,.17F);
    // Only sent when somebody boards or leaves. A stable seat map prevents shuffling on a middle-row exit.
    private static final EntityDataAccessor<String> SEATS=SynchedEntityData.defineId(Snowcat.class,EntityDataSerializers.STRING);
    private final UUID[] seats=new UUID[8];
    private final Map<UUID,Integer> restoring=new HashMap<>();
    private double leftTravel,rightTravel,lastLeft,lastRight;
    private Vec3 previous;
    private float previousYaw;

    public Snowcat(EntityType<? extends Snowcat> type,Level level){super(type,level);}
    public boolean coach(){return getType()==SnowVehicles.COACH;}
    public int capacity(){return coach()?8:4;}
    @Override protected Chassis chassis(){return coach()?TOUR:CREW;}
    @Override protected double width(){return coach()?3.625:3.5;}
    @Override protected double length(){return coach()?7.875:5.125;}
    @Override protected double height(){return coach()?3.875:3.81;}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override protected boolean canRide(Entity vehicle){return false;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);b.define(SEATS,"");
    }
    private String layout(){
        StringJoiner row=new StringJoiner(",");
        for(UUID id:seats)row.add(id==null?"":id.toString());
        return row.toString();
    }
    private static void decode(String value,java.util.function.BiConsumer<Integer,UUID> accept){
        String[] slots=value.split(",",-1);
        for(int i=0;i<Math.min(8,slots.length);i++)if(!slots[i].isEmpty()){
            try{accept.accept(i,UUID.fromString(slots[i]));}catch(IllegalArgumentException ignored){}
        }
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key);
        if(SEATS.equals(key) && level().isClientSide()){
            Arrays.fill(seats,null);
            decode(entityData.get(SEATS),(i,id)->seats[i]=id);
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putString("Cabin",layout());
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        restoring.clear();
        decode(in.getStringOr("Cabin",""),(i,id)->restoring.put(id,i));
    }
    public int seat(Entity passenger){
        for(int i=0;i<capacity();i++)if(passenger.getUUID().equals(seats[i]))return i;
        return -1;
    }
    private int available(Entity passenger){
        UUID id=passenger.getUUID();
        if(owner==null || owner.equals(id))return seats[0]==null?0:-1;
        int saved=restoring.getOrDefault(id,-1);
        if(saved>0 && saved<capacity() && seats[saved]==null)return saved;
        for(int i=1;i<capacity();i++)if(seats[i]==null)return i;
        return -1;
    }
    @Override protected boolean canAddPassenger(Entity passenger){
        return passenger instanceof Player && !passenger.isSpectator() && available(passenger)>=0;
    }
    @Override protected void addPassenger(Entity passenger){
        int slot=available(passenger);
        super.addPassenger(passenger);
        if(!level().isClientSide()){
            if(slot<0){passenger.stopRiding();return;}
            if(owner==null)assign(passenger.getUUID());
            seats[slot]=passenger.getUUID();
            restoring.remove(passenger.getUUID());
            entityData.set(SEATS,layout());
        }
        face(passenger);
    }
    @Override protected void removePassenger(Entity passenger){
        super.removePassenger(passenger);
        int slot=seat(passenger);
        if(!level().isClientSide() && slot>=0){
            seats[slot]=null;
            entityData.set(SEATS,layout());
        }
    }
    @Override protected ServerPlayer pilot(){
        for(Entity e:getPassengers())if(e instanceof ServerPlayer p && p.getUUID().equals(owner) && seat(p)==0)return p;
        return null;
    }
    public double seatZ(int i){return coach()?-23+22*(i/2):-14+21*(i/2);}
    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger,EntityDimensions dims,float scale){
        int i=seat(passenger);
        if(i<0)i=Math.max(0,getPassengers().indexOf(passenger));
        return new Vec3((i%2==0?11:-11)/16.,26.5/16.,-seatZ(i)/16.).yRot(-getYRot()*Mth.DEG_TO_RAD);
    }
    private void face(Entity rider){
        if(!(rider instanceof Player p))return;
        float yaw=getYRot(),old=yaw-Mth.wrapDegrees(yaw-yRotO);
        p.setYBodyRot(yaw);p.yBodyRotO=old;
        if(seat(p)==0){
            p.setYRot(yaw);p.yRotO=old;p.setYHeadRot(yaw);p.yHeadRotO=old;
        }
    }
    @Override protected void positionRider(Entity rider,Entity.MoveFunction move){
        super.positionRider(rider,move);
        face(rider);
    }
    @Override public void onPassengerTurned(Entity rider){face(rider);}

    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 location){
        if(!player.getItemInHand(hand).isEmpty())return InteractionResult.PASS;
        if(level().isClientSide())return InteractionResult.SUCCESS;
        if(!(player instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()||isRemoved())return InteractionResult.FAIL;
        if(p.isSecondaryUseActive()){
            if((owner!=null && !owner.equals(p.getUUID())) || isVehicle() || !onGround()
                    || getDeltaMovement().horizontalDistanceSqr()>.0004 || !SnowVehicles.mayHandle(p,getBoundingBox())){
                p.sendOverlayMessage(Component.translatable("hint.jugcraft.snowcat_pack"));
                return InteractionResult.FAIL;
            }
            if(!p.getInventory().add(new ItemStack(coach()?SnowVehicles.COACH_KIT:SnowVehicles.CREW_KIT))){
                p.sendOverlayMessage(Component.translatable("hint.jugcraft.snow_vehicle_space"));
                return InteractionResult.FAIL;
            }
            discard();return InteractionResult.SUCCESS;
        }
        if(!SnowVehicles.clearToTravel(p.level(),p.getUUID(),getBoundingBox()))return InteractionResult.FAIL;
        if(!canAddPassenger(p)||!p.startRiding(this)){
            p.sendOverlayMessage(Component.translatable("hint.jugcraft.snowcat_full"));
            return InteractionResult.FAIL;
        }
        p.setYRot(getYRot());p.setYHeadRot(getYRot());
        p.sendOverlayMessage(seat(p)==0?Component.translatable("hint.jugcraft.snow_vehicle_controls",Component.keybind("key.jump"))
                :Component.translatable("hint.jugcraft.snowcat_passenger",seat(p)/2+1,Component.keybind("key.sneak")));
        return InteractionResult.SUCCESS;
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider){
        if(!(level() instanceof ServerLevel world))return super.getDismountLocationForPassenger(rider);
        AABB box=getBoundingBox();
        int x0=Mth.floor(box.minX-.85),x1=Mth.ceil(box.maxX+.35);
        int z0=Mth.floor(box.minZ-.85),z1=Mth.ceil(box.maxZ+.35);
        double best=Double.MAX_VALUE;
        Vec3 landing=null;
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){
            if(x!=x0 && x!=x1 && z!=z0 && z!=z1)continue;
            for(int dy=2;dy>=-3;dy--){
                var at=new BlockPos(x,Mth.floor(box.minY)+dy,z);
                if(!world.hasChunkAt(at)||!world.getWorldBorder().isWithinBounds(at)||!world.getFluidState(at).isEmpty())continue;
                Vec3 feet=DismountHelper.findSafeDismountLocation(rider.getType(),world,at,true);
                if(feet==null)continue;
                AABB body=rider.getDimensions(Pose.STANDING).makeBoundingBox(feet);
                if(body.intersects(box)||!world.noCollision(rider,body)||world.containsAnyLiquid(body)
                        ||!world.getEntities(rider,body,e->e instanceof LivingEntity).isEmpty())continue;
                double score=rider.position().distanceToSqr(feet)+dy*dy;
                if(score<best){best=score;landing=feet;}
            }
        }
        if(landing!=null)return landing;
        // A tunnel can block both doors. Prefer the roof when it has headroom.
        Vec3 roof=new Vec3(getX(),box.maxY+.01,getZ());
        if(world.noCollision(rider,rider.getDimensions(Pose.STANDING).makeBoundingBox(roof)))return roof;
        return super.getDismountLocationForPassenger(rider);
    }
    public double tread(boolean left,float partial){
        return left?Mth.lerp(partial,lastLeft,leftTravel):Mth.lerp(partial,lastRight,rightTravel);
    }
    @Override public void tick(){
        super.tick();
        if(!restoring.isEmpty() && tickCount>20)restoring.clear();
        if(!level().isClientSide())return;
        lastLeft=leftTravel;lastRight=rightTravel;
        if(previous!=null && previous.distanceToSqr(position())<4){
            double turn=Math.toRadians(Mth.wrapDegrees(getYRot()-previousYaw));
            double travel=16*position().subtract(previous).dot(Vec3.directionFromRotation(0,previousYaw+(float)Math.toDegrees(turn*.5)));
            leftTravel+=travel+18*turn;
            rightTravel+=travel-18*turn;
        }
        previous=position();previousYaw=getYRot();
    }
}
