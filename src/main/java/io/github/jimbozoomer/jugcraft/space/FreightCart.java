package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.tell;

/** A low, single-seat lighter. Its wake follows solid ground or the free
 * surface of water. The server sweeps the cabin and the pilot together.
 * There is no remote inventory, chunk ticket or item containing cargo. */
public final class FreightCart extends Entity {
    public static EntityType<FreightCart> TYPE;
    static final Item KIT=Spaceflight.item("hover_freight_cart",Kit::new);
    private static final EntityDataAccessor<Boolean> LOADED=SynchedEntityData.defineId(FreightCart.class,EntityDataSerializers.BOOLEAN);
    private UUID owner;
    private double speed;
    private final SimpleContainer hold=new SimpleContainer(54){
        @Override public boolean stillValid(Player player){return accessible(player) && !isVehicle();}
        @Override public void setChanged(){super.setChanged();entityData.set(LOADED,!isEmpty());}
    };
    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("hover_freight_cart"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(FreightCart::new,MobCategory.MISC)
                .sized(1.66f,1.24f).clientTrackingRange(8).updateInterval(1).noSummon().noLootTable().build(key));
    }
    private FreightCart(EntityType<? extends FreightCart> type,Level w){super(type,w);setNoGravity(true);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(LOADED,false);}
    public boolean laden(){return entityData.get(LOADED);}
    @Override public LinearInterpolationHandler createInterpolationHandler(){return SmoothFlight.handler(this);}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override public boolean isPickable(){return !isRemoved();}
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        if(owner!=null)out.store("Pilot",UUIDUtil.CODEC,owner);
        ContainerHelper.saveAllItems(out,hold.getItems());
        out.putFloat("Bearing",getYRot());
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        owner=in.read("Pilot",UUIDUtil.CODEC).orElse(null);
        hold.clearContent();
        ContainerHelper.loadAllItems(in,hold.getItems());
        hold.setChanged();
        setYRot(in.getFloatOr("Bearing",getYRot()));
    }
    private boolean accessible(Player p){
        return !isRemoved() && p.isAlive() && !p.isSpectator() && p.level()==level()
                && p.getUUID().equals(owner) && distanceToSqr(p)<=36;
    }
    @Override protected boolean canAddPassenger(Entity passenger){return !isVehicle() && passenger instanceof Player p && accessible(p);}
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e,EntityDimensions size,float scale){
        return new Vec3(0,.79,.29).yRot(-getYRot()*Mth.DEG_TO_RAD);
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider){
        if(level() instanceof ServerLevel w)for(var d:Direction.Plane.HORIZONTAL){
            var at=position().add(d.getStepX()*1.65,0,d.getStepZ()*1.65);
            for(int rise:new int[]{0,1,-1}){
                var q=at.add(0,rise,0);
                var box=rider.getDimensions(Pose.STANDING).makeBoundingBox(q);
                if(loaded(w,box) && w.noCollision(rider,box) && !w.noBlockCollision(rider,box.move(0,-.15,0)))return q;
            }
        }
        return position().add(0,.83,0);
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 hit){
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(!accessible(p)){tell(p,"cart_other");return InteractionResult.FAIL;}
        if(isVehicle())return InteractionResult.FAIL;
        if(p.isSecondaryUseActive() && p.getItemInHand(hand).is(Items.SHEARS)){
            if(!hold.isEmpty())tell(p,"cart_full");
            else {
                discard();
                Milkglass.give(p,new ItemStack(KIT));
            }
        }else if(p.isSecondaryUseActive()){
            p.openMenu(new SimpleMenuProvider((id,inv,who)->ChestMenu.sixRows(id,inv,hold),getDisplayName()));
        }else if(!clear(p.level(),getBoundingBox()) || !p.startRiding(this))tell(p,"cart_clear");
        else tell(p,"cart_drive");
        return InteractionResult.SUCCESS;
    }

    private static boolean loaded(ServerLevel w,AABB b){
        if(!w.getWorldBorder().isWithinBounds(b) || b.minY<w.getMinY()+2 || b.maxY>w.getMaxY())return false;
        for(int x=Mth.floor(b.minX)>>4;x<=(Mth.floor(b.maxX)>>4);x++)
            for(int z=Mth.floor(b.minZ)>>4;z<=(Mth.floor(b.maxZ)>>4);z++)
                if(w.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    private boolean clear(ServerLevel w,AABB b){
        var room=b.expandTowards(0,1.36,0).deflate(.0001);
        return loaded(w,room.inflate(1,0,1)) && w.noBlockCollision(this,room);
    }
    /** Sample only cells under the footprint. A one-block ledge is fine.
     * An unsupported gap, a low ceiling or a closed gate stops the cart. */
    private static double surface(ServerLevel w,AABB b){
        if(!loaded(w,b.inflate(1,0,1)))return Double.NaN;
        double best=Double.NEGATIVE_INFINITY;
        for(var q:BlockPos.betweenClosed(BlockPos.containing(b.minX,b.minY-2,b.minZ),
                BlockPos.containing(b.maxX,b.minY+1,b.maxZ))){
            var state=w.getBlockState(q);
            var liquid=state.getFluidState();
            if(liquid.is(FluidTags.WATER) && q.getY()+1<=b.minY+1.001)best=Math.max(best,q.getY()+1);
            for(var box:state.getCollisionShape(w,q).toAabbs()){
                double top=q.getY()+box.maxY;
                if(top>b.minY+1.001 || top<=best)continue;
                if(box.maxX+q.getX()>b.minX && box.minX+q.getX()<b.maxX
                        && box.maxZ+q.getZ()>b.minZ && box.minZ+q.getZ()<b.maxZ)best=top;
            }
        }
        return best<b.minY-1.001 ? Double.NaN : best;
    }
    void drive(ServerLevel w,int throttle,int turn,boolean brake){
        setYRot(Mth.wrapDegrees(getYRot()+turn*4.25f));
        speed=brake ? 0 : Math.clamp(speed*.87+throttle*.032,-.12,.235);
        if(Math.abs(speed)<.002){speed=0;return;}
        Vec3 delta=Vec3.directionFromRotation(0,getYRot()).scale(speed);
        var start=getBoundingBox();
        var end=start.move(delta);
        double top=surface(w,end);
        if(!Double.isFinite(top)){speed=0;return;}
        double dy=top-getY();
        // Rise before crossing a lip, descend after the rear clears it.
        var sweep=start.minmax(end).move(0,Math.max(0,dy),0);
        var lift=dy>0 ? start.expandTowards(0,dy,0) : end.expandTowards(0,dy,0);
        if(!clear(w,sweep) || !clear(w,lift)){speed=0;return;}
        setPos(getX()+delta.x,top,getZ()+delta.z);
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w))return;
        if(!(getFirstPassenger() instanceof ServerPlayer pilot)){speed=0;return;}
        if(!accessible(pilot)){pilot.stopRiding();speed=0;return;}
        var keys=pilot.getLastClientInput();
        drive(w,(keys.forward()?1:0)-(keys.backward()?1:0),(keys.right()?1:0)-(keys.left()?1:0),keys.jump());
    }
    static FreightCart place(ServerPlayer p,BlockPos q){
        var w=p.level();
        var cart=TYPE.create(w,EntitySpawnReason.SPAWN_ITEM_USE);
        if(cart==null)return null;
        cart.snapTo(q.getX()+.5,q.getY(),q.getZ()+.5,p.getYRot(),0);
        var box=cart.getBoundingBox();
        if(!cart.clear(w,box) || surface(w,box)!=q.getY() || !w.getEntitiesOfClass(FreightCart.class,box).isEmpty())return null;
        for(var v:BlockPos.betweenClosed(q.offset(-1,0,-1),q.offset(1,0,1)))
            if(!Authority.mayChange(w,p,v))return null;
        cart.owner=p.getUUID();
        return w.addFreshEntity(cart) ? cart : null;
    }
    private static final class Kit extends Item {
        Kit(Properties p){super(p.stacksTo(1));}
        @Override public InteractionResult useOn(UseOnContext ctx){
            if(ctx.getPlayer() instanceof ServerPlayer p && !p.isSpectator()){
                var q=ctx.getClickedPos().relative(ctx.getClickedFace());
                if(place(p,q)==null){tell(p,"cart_clear");return InteractionResult.FAIL;}
                ctx.getItemInHand().consume(1,p);
                tell(p,"cart_park");
                p.level().playSound(null,q,SoundEvents.CONDUIT_ACTIVATE,SoundSource.BLOCKS,.6f,1.4f);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
