package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.tell;

/** One two-seat electric tram per gallery. A footway follows the whole line.
 * The guide is part of the floor, so a stranded rider can always walk out. */
public final class StudioTram extends Entity {
    public static EntityType<StudioTram> TYPE;
    static final int WEST=-14,EAST=20,Z=-8,Y=-10;
    private static final double SPEED=.17;
    private BlockPos home=BlockPos.ZERO;
    private int target,wait;
    private boolean returning;

    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("studio_tram"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(StudioTram::new,MobCategory.MISC)
                .sized(2.3f,1.6f).clientTrackingRange(8).updateInterval(1).noLootTable().build(key));
    }
    private StudioTram(EntityType<? extends StudioTram> type,Level level){super(type,level);}
    static BlockPos bell(BlockPos c,int stop){return c.offset(stop,Y+1,Z+3);}
    static UUID id(BlockPos c){return UUID.nameUUIDFromBytes(("jugcraft:tram/"+c.asLong()).getBytes(StandardCharsets.UTF_8));}
    private double center(int stop){return home.getX()+stop+.5;}
    private int dock(){return Math.abs(getX()-center(WEST))<.001 ? WEST : Math.abs(getX()-center(EAST))<.001 ? EAST : 0;}

    static void call(ServerPlayer p,BlockPos at){
        var w=p.level();
        var c=ZeroWorks.site(w,at);
        int stop=c==null ? 0 : at.equals(bell(c,WEST)) ? WEST : at.equals(bell(c,EAST)) ? EAST : 0;
        if(stop==0){tell(p,"off_site");return;}
        var existing=w.getEntity(id(c));
        if(existing==null){
            // Only replace a missing car after the entire line has loaded its
            // entities. Never add a ticket or summon a second car on unload.
            for(int x=WEST-2;x<=EAST+2;x++){
                var q=c.offset(x,Y,Z);
                if(!w.hasChunkAt(q) || !w.areEntitiesLoaded(ChunkPos.containing(q).pack())){
                    tell(p,"line_asleep");return;
                }
            }
            var car=TYPE.create(w,EntitySpawnReason.STRUCTURE);
            if(car==null)return;
            car.home=c;
            car.setUUID(id(c));
            car.snapTo(car.center(stop),c.getY()+Y+1,c.getZ()+Z+.5,0,0);
            if(!car.clear(w,car.getX()) || !w.addFreshEntity(car)){tell(p,"line_blocked");return;}
            existing=car;
        }
        if(!(existing instanceof StudioTram car) || !car.home.equals(c))return;
        if(car.isVehicle() || car.target!=0 && car.target!=stop){tell(p,"line_busy");return;}
        if(car.dock()!=stop){
            car.target=stop;
            car.returning=false;
            tell(p,"called");
        }else tell(p,"board");
        car.chime();
    }

    private boolean clear(ServerLevel w,double next){
        double lo=Math.min(getX(),next)-1.6,hi=Math.max(getX(),next)+1.6;
        int z=home.getZ()+Z,y=home.getY()+Y;
        for(int x=(int)Math.floor(lo);x<=(int)Math.floor(hi);x++){
            var floor=new BlockPos(x,y,z);
            if(!w.hasChunkAt(floor) || !w.getBlockState(floor).is(ZeroWorks.LINE))return false;
            for(int dz=-1;dz<=1;dz++){
                if(!w.hasChunkAt(floor.offset(0,0,dz)))return false;
                for(int dy=1;dy<=3;dy++)if(!w.isEmptyBlock(floor.offset(0,dy,dz)))return false;
            }
        }
        return w.getWorldBorder().isWithinBounds(new AABB(lo,y+1,z-.5,hi,y+4,z+1.5));
    }
    private void chime(){
        level().playSound(null,blockPosition(),SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.7f,1.12f);
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 hit){
        if(player.isSpectator())return InteractionResult.PASS;
        if(player instanceof ServerPlayer p){
            int stop=dock();
            if(stop==0 || target!=0 && wait==0 || !canAddPassenger(p)){tell(p,"line_busy");return InteractionResult.SUCCESS;}
            if(!p.startRiding(this))return InteractionResult.FAIL;
            if(target==0){
                target=stop==WEST ? EAST : WEST;
                returning=false;
                wait=60;
                chime();
            }
            tell(p,"riding");
        }
        return InteractionResult.SUCCESS;
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w) || target==0)return;
        if(wait>0){wait--;return;}
        double goal=center(target);
        double next=getX()+Math.clamp(goal-getX(),-SPEED,SPEED);
        if(!clear(w,next)){
            for(var rider:getPassengers())if(rider instanceof ServerPlayer p)tell(p,"line_blocked");
            if(returning || dock()!=0){
                target=0;
                ejectPassengers();
            }else{
                returning=true;
                target=target==WEST ? EAST : WEST;
                wait=15;
            }
            return;
        }
        setPos(next,getY(),getZ());
        if(tickCount%20==0)w.playSound(null,blockPosition(),SoundEvents.CHAIN_STEP,SoundSource.BLOCKS,.38f,.72f);
        if(Math.abs(goal-next)<.001){
            target=0;
            chime();
            ejectPassengers();
        }
    }
    @Override public LinearInterpolationHandler createInterpolationHandler(){return SmoothFlight.handler(this);}
    @Override public boolean isPickable(){return !isRemoved();}
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override protected boolean canAddPassenger(Entity passenger){return passenger instanceof Player && getPassengers().size()<2;}
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider,EntityDimensions dims,float scale){
        return new Vec3(getFirstPassenger()==rider ? -.64 : .64,.69,-.14);
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider){
        if(level() instanceof ServerLevel w)for(double dz:new double[]{2,-2})for(double dx:new double[]{0,1,-1}){
            var at=position().add(dx,0,dz);
            var box=rider.getDimensions(Pose.STANDING).makeBoundingBox(at);
            if(w.getWorldBorder().isWithinBounds(box) && w.noCollision(rider,box) && !w.containsAnyLiquid(box)
                    && !w.noBlockCollision(rider,box.move(0,-.12,0))
                    && w.getEntitiesOfClass(Player.class,box,p->p!=rider && !p.isSpectator()).isEmpty())return at;
        }
        return super.getDismountLocationForPassenger(rider);
    }
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b){}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        out.putLong("Depot",home.asLong());
        out.putInt("Target",target);
        out.putInt("Wait",wait);
        out.putBoolean("Returning",returning);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        home=BlockPos.of(in.getLongOr("Depot",0L));
        target=in.getIntOr("Target",0);
        if(target!=WEST && target!=EAST)target=0;
        wait=Math.clamp(in.getIntOr("Wait",0),0,60);
        returning=in.getBooleanOr("Returning",false);
    }
}
