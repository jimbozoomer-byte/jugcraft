package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.SmoothFlight;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.EnumMap;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** The server owns the vehicle. Vanilla transfers the complete passenger tree once. */
public final class Lander extends Entity implements HasCustomInventoryScreen {
    private static final EntityDataAccessor<String> CAPTAIN = SynchedEntityData.defineId(Lander.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> POWER = SynchedEntityData.defineId(Lander.class, EntityDataSerializers.INT);
    private static final int COUNTDOWN = 100, ASCENT = 60;
    final SimpleContainer hold = new SimpleContainer(9) {
        @Override public void setChanged() {
            super.setChanged();
            updateCourse(false);
        }
    };
    private final EnumMap<Port,BlockPos> berths = new EnumMap<>(Port.class);
    private Port destination;
    private UUID readyGuest;
    private BerthCard.Address address;
    private int revision;
    private int remaining;
    private boolean approach;
    private boolean transferring;
    private BlockPos departure;

    public Lander(EntityType<? extends Lander> type, Level level) {
        super(type, level);
    }

    // Tie consent to the route actually displayed to both travelers, including
    // a pad address replaced while the passenger still has the old chart open.
    private void updateCourse(boolean changedPort) {
        var next=BerthCard.read(hold.getItem(BerthCard.SLOT));
        if (next!=null && next.port()!=destination) next=null;
        if (!changedPort && java.util.Objects.equals(address,next)) return;
        if (underway() && !transferring) abort("Berth changed");
        address=next;
        readyGuest=null;
        revision=(revision+1)&32767;
    }
    int revision() { return revision; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(CAPTAIN, "");
        b.define(POWER, 0);
    }
    @Override public LinearInterpolationHandler createInterpolationHandler() { return SmoothFlight.handler(this); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return !isRemoved() && !hasPassenger(other); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource damage, float amount) { return false; }
    // A powered descent is ordinary vehicle motion. Entity's default landing callback
    // forwards the entire altitude change as fall damage to every passenger.
    @Override public boolean causeFallDamage(double distance,float scale,DamageSource cause) { return false; }
    @Override public boolean canUsePortal(boolean passenger) { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    public int thrust() { return entityData.get(POWER); }
    public boolean owns(Player p) { return entityData.get(CAPTAIN).equals(p.getStringUUID()); }
    public boolean underway() { return remaining > 0; }
    public int seconds() { return Math.max(0, (remaining - ASCENT + 19) / 20); }
    public Port target() { return destination; }
    public boolean approaching() { return approach; }
    private static int loadedFuel(Container hold) {
        var stack=hold.getItem(0);
        return stack.is(FUEL) ? stack.getCount() : 0;
    }
    public int fuel() { return loadedFuel(hold); }

    /** One unit per transfer. Cargo is a manual refill, never a substitute for fuel in slot zero. */
    public record FuelPlan(int loaded,int stored,Port destination) {
        static FuelPlan read(Container hold,Port destination) {
            int loaded=loadedFuel(hold);
            return new FuelPlan(loaded,hold.countItem(FUEL)-loaded,destination);
        }

        private boolean lastOutbound() { return loaded==1 && destination!=null && destination!=Port.HOME; }
        public boolean oneWay() { return lastOutbound() && stored==0; }
        public boolean reloadForReturn() { return lastOutbound() && stored>0; }
    }
    public Player pilot() {
        for (var e : getPassengers()) if (e instanceof Player p && owns(p)) return p;
        return null;
    }
    public Player guest() {
        for (var e : getPassengers()) if (e instanceof Player p && !owns(p)) return p;
        return null;
    }
    public boolean ready() { return guest() == null || guest().getUUID().equals(readyGuest); }

    @Override protected boolean canAddPassenger(Entity e) {
        return !underway() && e instanceof Player p && (owns(p) ? pilot()==null : guest()==null);
    }
    @Override protected void removePassenger(Entity e) {
        super.removePassenger(e);
        if (!transferring) {
            if (e instanceof ServerPlayer p && level() instanceof ServerLevel w) FlightReading.left(p,w,blockPosition());
            readyGuest=null;
            if (underway()) abort("Crew changed");
        }
    }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions dims, float scale) {
        return new Vec3(rider instanceof Player p && owns(p) ? .58 : -.58, 1.96, -.19)
                .yRot(-getYRot()*Mth.DEG_TO_RAD);
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        if (!(level() instanceof ServerLevel world)) return super.getDismountLocationForPassenger(rider);
        Vec3 fallback = null;
        for (int y : new int[]{0,1,-1,2}) for (int[] dir : new int[][]{{0,-1},{1,0},{-1,0},{0,1}}) {
            Vec3 at = position().add(dir[0]*2.55,y,dir[1]*2.55);
            AABB box=rider.getDimensions(Pose.STANDING).makeBoundingBox(at);
            if (!world.getWorldBorder().isWithinBounds(box) || !world.noCollision(rider,box)
                    || world.containsAnyLiquid(box)) continue;
            if (!world.noBlockCollision(rider,box.move(0,-.15,0))) return at;
            if (fallback==null) fallback=at;
        }
        return fallback==null ? position().add(0,getBbHeight(),0) : fallback;
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        out.putString("Captain", entityData.get(CAPTAIN));
        for (var e : berths.entrySet()) out.putLong("Berth"+e.getKey().name(),e.getValue().asLong());
        out.putBoolean("Approach",approach);
        var items=NonNullList.withSize(hold.getContainerSize(),ItemStack.EMPTY);
        for (int i=0;i<items.size();i++) items.set(i,hold.getItem(i));
        ContainerHelper.saveAllItems(out,items);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        entityData.set(CAPTAIN,in.getStringOr("Captain",""));
        berths.clear();
        for (var port : Port.values()) in.getLong("Berth"+port.name()).ifPresent(n -> berths.put(port,BlockPos.of(n)));
        // A reload cancels unspent launch requests and requires fresh crew consent.
        remaining=0; destination=null; readyGuest=null;
        approach=in.getBooleanOr("Approach",false);
        var items=NonNullList.withSize(hold.getContainerSize(),ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in,items);
        for (int i=0;i<items.size();i++) hold.setItem(i,items.get(i));
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
        if (player.isSpectator() || !player.isAlive() || isRemoved()) return InteractionResult.FAIL;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.FAIL;
        if (p.getVehicle()==this) {
            openCustomInventoryScreen(p);
            return InteractionResult.SUCCESS;
        }
        if (p.isSecondaryUseActive()) {
            if (!owns(p) || isVehicle() || !hold.isEmpty() || underway() || Spaceflight.vacuum(level())
                    || !Authority.mayChange(p.level(),p,blockPosition())) {
                p.sendOverlayMessage(Component.literal("Only the pilot can pack an empty lander back on the Overworld."));
                return InteractionResult.FAIL;
            }
            if (!p.getInventory().add(new ItemStack(KIT))) return InteractionResult.FAIL;
            discard();
            return InteractionResult.SUCCESS;
        }
        if (entityData.get(CAPTAIN).isEmpty()) entityData.set(CAPTAIN,p.getStringUUID());
        if (!canAddPassenger(p) || !p.startRiding(this)) return InteractionResult.FAIL;
        p.setYRot(getYRot()); p.setYHeadRot(getYRot());
        p.sendSystemMessage(Component.literal("Open your inventory for the orbital chart. Sneak to leave the cabin."));
        return InteractionResult.SUCCESS;
    }

    @Override public void openCustomInventoryScreen(Player player) {
        if (player instanceof ServerPlayer p && p.getVehicle()==this && isAlive())
            p.openMenu(new SimpleMenuProvider((id,inv,who) -> new FlightMenu(id,inv,this),Component.literal("Wayfarer")));
    }

    public enum Check {
        OK("Ready for departure"), PILOT("Waiting for the pilot"), WORLD("Destination unavailable"),
        SAME("Choose a different destination"), PAD("Center the ship on launch plating"),
        FUEL("Put orbital fuel in the first slot"), SUIT("Each traveler needs a full suit and 2 min of air"),
        CREW("Passenger must confirm this route"), BLOCKED("Clear the launch column above the ship"),
        ARRIVAL("No clear arrival nearby"), CHANGED("Select the destination first");
        public final String message;
        Check(String message) { this.message=message; }
    }

    public Check check(Port target) {
        if (!(level() instanceof ServerLevel here) || Port.at(here)==null || target==null
                || here.getServer().getLevel(target.key)==null) return Check.WORLD;
        if (target==Port.at(here)) return Check.SAME;
        if (!(pilot() instanceof ServerPlayer p) || !p.isAlive()) return Check.PILOT;
        if (here.dimension().equals(Level.OVERWORLD) && (!underway() || remaining>=ASCENT) && !onPad()) return Check.PAD;
        if (fuel()<1) return Check.FUEL;
        if (target!=Port.HOME) for (var rider : getPassengers()) {
            if (!(rider instanceof ServerPlayer crew) || !crew.isAlive()) return Check.CREW;
            if (!crew.isCreative() && (!Suit.sealed(crew) || Suit.air(crew.getItemBySlot(EquipmentSlot.CHEST))<120)) return Check.SUIT;
        }
        if (!ready()) return Check.CREW;
        return Check.OK;
    }

    private boolean onPad() {
        return level().getBlockState(BlockPos.containing(getX(),getY()-.1,getZ())).is(PAD);
    }

    public void select(Player p, Port port) {
        if (p==pilot() && !underway() && destination!=port && port!=Port.at(level())) {
            destination=port;
            updateCourse(true);
        }
    }

    public void consent(Player p) {
        if (p!=guest() || destination==null) return;
        if (underway()) abort("Passenger canceled");
        else readyGuest=ready() ? null : p.getUUID();
    }

    public boolean launch(Player p) {
        if (p!=pilot() || underway() || check(destination)!=Check.OK) return false;
        var path=getBoundingBox().expandTowards(0,30,0);
        if (path.maxY>=level().getMaxY() || !level().noCollision(this,path)) {
            tell(Check.BLOCKED.message); return false;
        }
        departure=blockPosition();
        remaining=COUNTDOWN+ASCENT;
        approach=false;
        setDeltaMovement(Vec3.ZERO);
        for (var e : getPassengers()) if (e instanceof ServerPlayer crew) crew.closeContainer();
        return true;
    }

    public void cancel(Player p) {
        if (underway() && hasPassenger(p)) abort("Launch canceled");
    }

    private void tell(String text) {
        for (var e : getPassengers()) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal(text));
    }

    private void abort(String reason) {
        if (remaining>0 && remaining<ASCENT) approach=true;
        remaining=0; readyGuest=null;
        setDeltaMovement(Vec3.ZERO);
        entityData.set(POWER,0);
        tell(reason+" • Fuel retained");
    }

    /** Deploy one player-supplied foundation directly below the cabin, even in empty orbit. */
    public boolean anchor(Player actor) {
        if (!(level() instanceof ServerLevel world) || !world.dimension().equals(ORBIT)
                || actor!=pilot() || underway()) return false;
        BlockPos at=BlockPos.containing(getX(),getY()-1.01,getZ());
        if (!world.isInWorldBounds(at) || !world.getWorldBorder().isWithinBounds(at)
                || !world.isEmptyBlock(at) || !Authority.mayChange(world,actor,at)
                || !world.getEntities(null,new AABB(at)).isEmpty()) return false;
        for (int i=1;i<hold.getContainerSize();i++) {
            if (hold.getItem(i).is(HULL.asItem()) && world.setBlockAndUpdate(at,HULL.defaultBlockState())) {
                hold.removeItem(i,1);
                setDeltaMovement(Vec3.ZERO);
                return true;
            }
        }
        return false;
    }

    private void cross(ServerLevel here) {
        Port origin=Port.at(here), target=destination;
        var there=here.getServer().getLevel(target.key);
        if (origin==null || there==null) { abort(Check.WORLD.message); return; }
        BlockPos from=departure;
        BlockPos anchor=berths.get(target);
        if (anchor==null) anchor=target.firstBerth(there.getSeed(), from);
        Vec3 at=address==null ? target.approach(there,anchor) : address.arrival(there);
        if (address!=null && at==null) {
            abort("Marked pad missing, occupied or obstructed");
            return;
        }
        if (at==null || there.getEntity(getUUID())!=null) { abort(Check.ARRIVAL.message); return; }
        for (var rider : getPassengers()) {
            if (!rider.isAlive() || !rider.canTeleport(here,there)) { abort("Crew cannot transfer"); return; }
        }
        for (var rider : getPassengers()) if (rider instanceof ServerPlayer p) p.closeContainer();
        transferring=true;
        // Vanilla serializes this vehicle, transfers its passengers and remounts them on the new copy.
        var result=teleport(new TeleportTransition(there,at,Vec3.ZERO,getYRot(),0,TeleportTransition.PLACE_PORTAL_TICKET));
        transferring=false;
        if (!(result instanceof Lander arrived)) { abort("Transfer interrupted"); return; }
        arrived.berths.put(origin,from);
        if(origin==Port.HOME)for(var rider:arrived.getPassengers())
            if(rider instanceof ServerPlayer p)HarborPassage.sailed(p,from);
        arrived.hold.removeItem(0,1);
        arrived.approach=target!=Port.ORBIT;
        arrived.setDeltaMovement(Vec3.ZERO);
        arrived.tell(target.title+(arrived.approach ? " • Landing assist engaged" : " • Hovering. Open the chart to place a hull block."));
    }

    private void burn(ServerLevel world, int power) {
        entityData.set(POWER,power);
        if (power==0 || tickCount%2!=0) return;
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,getX(),getY()+.5,getZ(),power*3,.18,.34,.18,.025);
        if (power>1) world.sendParticles(ParticleTypes.CLOUD,getX(),getY(),getZ(),5,.44,.23,.44,.065);
        if (tickCount%12==0) world.playSound(null,blockPosition(),SoundEvents.CAMPFIRE_CRACKLE,
                SoundSource.NEUTRAL,.85f,.55f);
    }

    private void depart(ServerLevel world) {
        Check status=check(destination);
        if (status!=Check.OK) { abort(status.message); return; }
        if (remaining>ASCENT) {
            if ((remaining-ASCENT)%20==0) {
                String line=destination.title+" in "+seconds();
                boolean oneWay=FuelPlan.read(hold,destination).oneWay();
                for (ServerPlayer p : world.players()) if (p.distanceToSqr(this)<48*48) {
                    String warning=oneWay && hasPassenger(p) ? " • No return fuel in hold" : "";
                    p.sendOverlayMessage(Component.literal(line+warning+" • Open chart to cancel"));
                }
                world.playSound(null,blockPosition(),SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,1,.85f);
            }
            burn(world,remaining<=ASCENT+20 ? 1 : 0);
        } else {
            if (remaining==ASCENT) world.playSound(null,blockPosition(),SoundEvents.FIREWORK_ROCKET_LAUNCH,SoundSource.BLOCKS,2,.5f);
            burn(world,2);
            double rise=.08+.72*(ASCENT-remaining)/ASCENT;
            if (!world.noCollision(this,getBoundingBox().move(0,rise,0))) { abort(Check.BLOCKED.message); return; }
            move(MoverType.SELF,new Vec3(0,rise,0));
        }
        if (remaining==1) cross(world);
        else remaining--;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) return;
        resetFallDistance();
        for (var rider : getPassengers()) rider.resetFallDistance();
        if (underway()) { depart(world); return; }
        boolean orbit=Spaceflight.microgravity(world), offworld=Spaceflight.vacuum(world);
        var controls=pilot() instanceof ServerPlayer p ? p.getLastClientInput() : null;
        int turn=controls==null ? 0 : (controls.left() ? -1 : 0)+(controls.right() ? 1 : 0);
        int drive=controls==null ? 0 : (controls.forward() ? 1 : 0)-(controls.backward() ? 1 : 0);
        boolean up=controls!=null && controls.jump() && (offworld);
        boolean down=controls!=null && controls.sprint();
        if (up) approach=false;
        double vertical=up ? .23 : approach ? -.20 : orbit ? (down ? -.25 : 0) : -.32;
        // A nearby fallback berth can miss the original pad. Allow slow taxiing to align again.
        boolean maneuver=offworld || approach || onGround();
        if (maneuver) setYRot(getYRot()+turn*2.3f);
        Vec3 goal=Vec3.directionFromRotation(0,getYRot()).scale(maneuver ? drive*(offworld ? .28 : .11) : 0).add(0,vertical,0);
        Vec3 step=getDeltaMovement().lerp(goal,.22);
        if (step.lengthSqr()<.000001) step=Vec3.ZERO;
        AABB next=getBoundingBox().move(step);
        if (step.y>0 && next.maxY>world.getMaxY()-32 || step.y<0 && next.minY<world.getMinY()+(orbit ? 5 : 0)) {
            step=new Vec3(step.x,0,step.z);
            next=getBoundingBox().move(step);
        }
        if (!world.getWorldBorder().isWithinBounds(next) || !world.hasChunksAt(BlockPos.containing(next.getMinPosition()),
                BlockPos.containing(next.getMaxPosition()))) step=Vec3.ZERO;
        setDeltaMovement(step);
        move(MoverType.SELF,step);
        if (onGround()) {
            if (approach) tell("Touchdown • Sneak to leave. Open your inventory for the return flight.");
            approach=false;
        }
        burn(world,!onGround() && (approach || up || (orbit && (drive!=0 || down))) ? 1 : 0);
    }

    public static final class Kit extends Item {
        Kit(Properties p) { super(p); }
        @Override public InteractionResult useOn(UseOnContext ctx) {
            if (ctx.getClickedFace()!=Direction.UP) return InteractionResult.PASS;
            if (!(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            ServerLevel level=p.level();
            BlockPos pad=ctx.getClickedPos();
            if (p.isSpectator() || !level.dimension().equals(Level.OVERWORLD) || !level.getBlockState(pad).is(PAD)) {
                p.sendOverlayMessage(Component.literal("Place on launch plating in the Overworld."));
                return InteractionResult.FAIL;
            }
            var ship=LANDER.create(level,EntitySpawnReason.SPAWN_ITEM_USE);
            if (ship==null) return InteractionResult.FAIL;
            ship.snapTo(pad.getX()+.5,pad.getY()+1,pad.getZ()+.5,Math.round(p.getYRot()/90)*90,0);
            var bounds=ship.getBoundingBox();
            if (bounds.maxY+30>=level.getMaxY() || !level.getWorldBorder().isWithinBounds(bounds)
                    || !level.noCollision(ship,bounds) || !level.getEntities(null,bounds).isEmpty()) {
                p.sendOverlayMessage(Component.literal("Stand clear. Allow 5 × 5 blocks and an open sky above the pad."));
                return InteractionResult.FAIL;
            }
            for (var pos : BlockPos.betweenClosed(pad.offset(-2,0,-2),pad.offset(2,6,2)))
                if (!Authority.mayChange(level,p,pos)) return InteractionResult.FAIL;
            ship.entityData.set(CAPTAIN,p.getStringUUID());
            ship.berths.put(Port.HOME,pad.above());
            if (!level.addFreshEntity(ship)) return InteractionResult.FAIL;
            ctx.getItemInHand().consume(1,p);
            p.sendSystemMessage(Component.literal("Board the Wayfarer, then open your inventory. Bring fuel for each leg and a charged EVA suit. Type /flightguide for the checklist."));
            return InteractionResult.SUCCESS;
        }
    }
}
