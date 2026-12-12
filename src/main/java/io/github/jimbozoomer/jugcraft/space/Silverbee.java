package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.OrchardApiary.*;

/** A short-lived orchard worker. Travel through connected air, pick up
 * silver pollen at a flowering bed, visit an unripe pear if one is reachable,
 * then carry a measure of nectar back through the same entrance. */
public final class Silverbee extends Entity {
    public static EntityType<Silverbee> TYPE;
    private static final EntityDataAccessor<Boolean> DUSTED =
            SynchedEntityData.defineId(Silverbee.class,EntityDataSerializers.BOOLEAN);
    private static final int RANGE=6;
    private static final double SPEED=.105;
    private BlockPos home,bed,pear;
    private BlockState colony;
    private final List<BlockPos> flight=new ArrayList<>();
    private int step,flowerStop,fruitStop=-1,pause;

    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("silverbee"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                EntityType.Builder.of(Silverbee::new,MobCategory.MISC).sized(.56f,.46f)
                        .clientTrackingRange(5).updateInterval(2).noSave().noSummon().noLootTable().build(key));
    }

    private Silverbee(EntityType<? extends Silverbee> type,Level w){
        super(type,w);
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(DUSTED,false);}
    @Override public LinearInterpolationHandler createInterpolationHandler(){return SmoothFlight.handler(this);}
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
    @Override protected void addAdditionalSaveData(ValueOutput out){}
    @Override protected void readAdditionalSaveData(ValueInput in){}
    public boolean dusted(){return entityData.get(DUSTED);}

    private static boolean loaded(ServerLevel w,BlockPos p){
        return !w.isOutsideBuildHeight(p) && w.getWorldBorder().isWithinBounds(p)
                && w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    private static boolean flowering(BlockState s){
        return s.is(Milkglass.BED) && s.getValue(MoonDairy.AGE)>=2;
    }
    private static boolean unripe(BlockState s){
        return s.is(LunarTimber.PEAR.buds) && s.getValue(LunarGrove.AGE)<3;
    }

    private record Visit(BlockPos plant,List<BlockPos> route) {}

    // Most home hives have no pear nearby. Rule out empty sections using
    // their palettes before allocating a path search. A positive palette hit
    // is only a hint, since it can include blocks outside the flight radius.
    private static boolean nearby(ServerLevel w, BlockPos home, boolean nectar) {
        java.util.function.Predicate<BlockState> match = nectar ? Silverbee::flowering : Silverbee::unripe;
        int lo = Math.max(0,w.getSectionIndex(home.getY()-RANGE));
        int hi = Math.min(w.getSectionsCount()-1,w.getSectionIndex(home.getY()+RANGE));
        for (int x=(home.getX()-RANGE)>>4; x<=(home.getX()+RANGE)>>4; x++)
            for (int z=(home.getZ()-RANGE)>>4; z<=(home.getZ()+RANGE)>>4; z++) {
                var chunk=w.getChunkSource().getChunkNow(x,z);
                if (chunk==null) continue;
                for (int y=lo;y<=hi;y++) if (chunk.getSection(y).maybeHas(match)) return true;
            }
        return false;
    }

    // A bounded search once per stop. Never ask for a block in unloaded terrain.
    // The shortest route bends around trunks, but never passes through glass,
    // sealed walls or water. The flower must have room to land directly above.
    private static Visit find(ServerLevel w,BlockPos home,BlockPos start,boolean nectar){
        if(!nearby(w,home,nectar))return null;
        var previous=new HashMap<BlockPos,BlockPos>();
        var open=new ArrayDeque<BlockPos>();
        previous.put(start,start);
        open.add(start);
        while(!open.isEmpty()){
            var p=open.remove();
            for(Direction dir:Direction.values()){
                var n=p.relative(dir);
                if(previous.containsKey(n) || !n.closerThan(home,RANGE+1) || !loaded(w,n))continue;
                BlockState s=w.getBlockState(n);
                if(nectar ? dir==Direction.DOWN && flowering(s) : unripe(s)){
                    var path=new ArrayList<BlockPos>();
                    for(var q=p;!q.equals(start);q=previous.get(q))path.add(q);
                    path.add(start);
                    Collections.reverse(path);
                    return new Visit(n,path);
                }
                if(s.isAir()){
                    previous.put(n,p);
                    open.add(n);
                }
            }
        }
        return null;
    }

    static void cancel(ServerLevel w, BlockPos home) {
        for (var bee : w.getEntitiesOfClass(Silverbee.class, new AABB(home).inflate(RANGE+2),
                worker -> home.equals(worker.home))) bee.discard();
    }

    static String launch(ServerLevel w,BlockPos home,BlockState colony){
        if(!(colony.getBlock() instanceof OrchardApiary) || colony.getValue(COMB)==3
                || !w.getBlockState(home).equals(colony))return "bee_wait";
        var start=home.relative(colony.getValue(FACE));
        if(!loaded(w,start) || !w.getBlockState(start).isAir())return "bee_blocked";
        if(!w.getEntitiesOfClass(Silverbee.class,new AABB(home).inflate(RANGE+2),b->home.equals(b.home)).isEmpty())
            return "bee_out";
        var flowers=find(w,home,start,true);
        if(flowers==null)return "bee_clover";
        var bee=new Silverbee(TYPE,w);
        bee.home=home.immutable();
        bee.colony=colony;
        bee.bed=flowers.plant();
        bee.flight.addAll(flowers.route());
        bee.flowerStop=bee.flight.size()-1;
        var fruit=find(w,home,bee.flight.getLast(),false);
        if(fruit!=null){
            bee.pear=fruit.plant();
            // A pear may hang beside the clover. Keep a separate landing
            // even when both stops occupy the same air block.
            bee.flight.addAll(fruit.route());
            bee.fruitStop=bee.flight.size()-1;
        }
        for(int i=bee.flight.size()-2;i>=0;i--)bee.flight.add(bee.flight.get(i));
        bee.snapTo(center(start),colony.getValue(FACE).toYRot(),0);
        if(!w.addFreshEntity(bee))return "bee_wait";
        w.playSound(null,home,SoundEvents.BEEHIVE_EXIT,SoundSource.NEUTRAL,.4f,1.3f);
        return "bee_out";
    }

    private static Vec3 center(BlockPos p){return Vec3.atCenterOf(p).add(0,-.22,0);}

    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w))return;
        if(home==null || tickCount>1000 || !loaded(w,home) || !w.getBlockState(home).equals(colony)){
            discard();
            return;
        }
        if(!loaded(w,blockPosition()) || !w.getBlockState(blockPosition()).isAir()){
            discard();
            return;
        }
        if(pause>0){pause--;return;}
        if(step==flight.size()){
            if(dusted() && w.setBlockAndUpdate(home,colony.cycle(COMB)))
                w.playSound(null,home,SoundEvents.BEEHIVE_ENTER,SoundSource.NEUTRAL,.45f,1.1f);
            discard();
            return;
        }
        BlockPos next=flight.get(step);
        if(!loaded(w,next) || !w.getBlockState(next).isAir()){
            discard();
            return;
        }
        Vec3 delta=center(next).subtract(position());
        if(delta.horizontalDistanceSqr()>.001){
            float yaw=(float)(Mth.atan2(-delta.x,delta.z)*Mth.RAD_TO_DEG);
            setYRot(Mth.approachDegrees(getYRot(),yaw,25));
        }
        if(delta.lengthSqr()>SPEED*SPEED){
            setPos(position().add(delta.normalize().scale(SPEED)));
            return;
        }
        setPos(center(next));
        if(step==flowerStop){
            if(!loaded(w,bed) || !flowering(w.getBlockState(bed))){discard();return;}
            entityData.set(DUSTED,true);
            pause=22;
            w.playSound(null,bed,SoundEvents.BEE_POLLINATE,SoundSource.NEUTRAL,.45f,1.2f);
            pollen(w);
        }
        if(step==fruitStop && loaded(w,pear)){
            var state=w.getBlockState(pear);
            if(unripe(state) && state.canSurvive(w,pear)){
                w.setBlockAndUpdate(pear,state.cycle(LunarGrove.AGE));
                pollen(w);
                pause=15;
            }
        }
        step++;
    }

    private void pollen(ServerLevel w){
        w.sendParticles(ParticleTypes.END_ROD,getX(),getY()+.15,getZ(),6,.14,.13,.14,.012);
    }
}
