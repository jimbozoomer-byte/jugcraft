package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.SmoothFlight;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.WillowPost.*;

/** The diving bell and the Martian courier share a single parcel transfer.
 * Search only on interaction. No background scanning or chunk tickets. */
public final class PostBoat extends Entity {
    public static EntityType<PostBoat> TYPE,SAUCER;
    static final int RANGE=48;
    record Route(Locker end,List<BlockPos> points) {}
    private Locker from;
    private Route route;
    private UUID sender;
    private int next;

    static void register(){
        TYPE=register("willow_post_boat");
        SAUCER=register("post_saucer");
    }
    private static EntityType<PostBoat> register(String name){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(PostBoat::new,MobCategory.MISC)
                .sized(.74f,.48f).clientTrackingRange(5).updateInterval(2).noSave().noSummon().noLootTable().build(key));
    }
    private PostBoat(EntityType<? extends PostBoat> type,Level w){super(type,w);setNoGravity(true);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){}
    @Override public LinearInterpolationHandler createInterpolationHandler(){return SmoothFlight.handler(this);}
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override protected void addAdditionalSaveData(ValueOutput out){}
    @Override protected void readAdditionalSaveData(ValueInput in){}

    private static boolean water(ServerLevel w,BlockPos at){
        return w.hasChunkAt(at) && w.getWorldBorder().isWithinBounds(at)
                && w.getBlockState(at).is(Blocks.WATER) && w.getFluidState(at).isSource();
    }

    private static Locker dock(ServerLevel w,BlockPos at,boolean sky){
        return w.hasChunkAt(at) && w.getBlockState(at).is(sky ? SKY : POST) && w.getBlockEntity(at) instanceof Locker box ? box : null;
    }

    // Breadth first, with a consistent order at junctions. A busy landing is
    // still the destination. Never redirect someone's parcel to a farther bank.
    static Route find(ServerLevel w,Locker start){
        if(start.getBlockState().is(SKY))return SkyPost.line(w,start);
        var queue=new ArrayDeque<BlockPos>();
        var parent=new HashMap<BlockPos,BlockPos>();
        for(var dir:Direction.Plane.HORIZONTAL)for(int depth=1;depth<=2;depth++){
            var p=start.getBlockPos().relative(dir).below(depth);
            if(water(w,p)){parent.put(p,null);queue.add(p);}
        }
        for(int distance=0;distance<=RANGE && !queue.isEmpty();distance++){
            for(int n=queue.size();n>0;n--){
                var p=queue.removeFirst();
                for(var dir:Direction.Plane.HORIZONTAL){
                    var q=p.relative(dir);
                    for(int height=1;height<=2;height++){
                        var end=dock(w,q.above(height),false);
                        if(end==null || end==start)continue;
                        var path=new ArrayList<BlockPos>();
                        for(var step=p;step!=null;step=parent.get(step))path.add(step);
                        Collections.reverse(path);
                        return new Route(end,List.copyOf(path));
                    }
                    if(distance<RANGE && !parent.containsKey(q) && water(w,q)){parent.put(q,p);queue.addLast(q);}
                }
            }
        }
        return null;
    }

    static void preview(ServerPlayer p,Locker box){
        describe(p,box,find(p.level(),box));
    }

    private static void describe(ServerPlayer p,Locker box,Route route){
        box.advertised=null;
        box.reader=p.getUUID();
        boolean sky=box.getBlockState().is(SKY);
        if(route==null){tell(p,sky ? "blocked" : "dry");return;}
        var at=route.end.getBlockPos();
        box.advertised=at;
        tell(p,sky ? "sky_address" : "address",at.getX(),at.getY(),at.getZ(),route.points.size()-(sky ? 1 : 0));
        if(!route.end.stack.isEmpty())tell(p,"full");
        if(box.stack.isEmpty())tell(p,"pack");
    }

    static void launch(ServerPlayer p,Locker box){
        var w=p.level();
        var route=find(w,box);
        if(route==null || !p.getUUID().equals(box.reader) || !route.end.getBlockPos().equals(box.advertised)){
            describe(p,box,route);
            if(route!=null)tell(p,"check");
            return;
        }
        if(!route.end.stack.isEmpty()){tell(p,"full");return;}
        if(!Authority.mayChange(w,p,route.end.getBlockPos())){tell(p,"protected");return;}
        boolean sky=box.getBlockState().is(SKY);
        var hull=(sky ? SAUCER : TYPE).create(w,EntitySpawnReason.EVENT);
        if(hull==null)return;
        hull.from=box;
        hull.route=route;
        hull.sender=p.getUUID();
        var start=hull.position(w,0);
        hull.snapTo(start.x,start.y,start.z,0,0);
        if(!w.addFreshEntity(hull))return;
        box.trip=hull.getUUID();
        w.playSound(null,box.getBlockPos(),SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.8f,.85f);
        tell(p,sky ? "launched" : "sent");
    }

    private Vec3 position(ServerLevel w,int i){
        var p=route.points.get(i);
        if(getType()==SAUCER)return Vec3.atBottomCenterOf(p).add(0,.22,0);
        boolean dive=false;
        for(int k=Math.max(0,i-1);k<=Math.min(i+1,route.points.size()-1);k++){
            var q=route.points.get(k);
            if(!w.hasChunkAt(q) || !w.isEmptyBlock(q.above()))dive=true;
        }
        return Vec3.atBottomCenterOf(p).add(0,dive ? .18 : .70,0);
    }

    private void stop(ServerPlayer p,boolean report){
        if(from!=null && getUUID().equals(from.trip)){
            from.trip=null;
            if(report && p!=null)tell(p,"interrupted");
        }
        discard();
    }

    private boolean passable(ServerLevel w,BlockPos q){
        return getType()==SAUCER ? SkyPost.clear(w,q) : water(w,q);
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel w))return;
        if(from==null || route==null){discard();return;}
        var p=w.getServer().getPlayerList().getPlayer(sender);
        var end=route.end;
        boolean sky=getType()==SAUCER;
        if(p==null || p.level()!=w || p.isSpectator() || !getUUID().equals(from.trip)
                || dock(w,from.getBlockPos(),sky)!=from || dock(w,end.getBlockPos(),sky)!=end
                || from.stack.isEmpty() || !end.stack.isEmpty() || !passable(w,route.points.get(next))
                || (next>0 && !passable(w,route.points.get(next-1)))){
            stop(p,true);
            return;
        }
        var target=position(w,next);
        var delta=target.subtract(position());
        if(delta.horizontalDistanceSqr()>.0001)setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
        double speed=sky ? .19 : .095;
        if(delta.length()>speed){
            setPos(position().add(delta.normalize().scale(speed)));
            if(tickCount%4==0)w.sendParticles(ParticleTypes.END_ROD,getX(),getY()+.2,getZ(),1,.04,.03,.04,0);
            return;
        }
        setPos(target);
        if(++next<route.points.size())return;
        if(!Authority.mayChange(w,p,from.getBlockPos()) || !Authority.mayChange(w,p,end.getBlockPos())){
            stop(p,true);
            return;
        }
        // Move ownership first. Either block may be broken by a comparator
        // update, so never keep a second copy across either signal.
        end.stack=from.stack.copyAndClear();
        from.trip=null;
        end.advertised=null;
        from.setChanged();
        end.setChanged();
        from.signal(w,0);
        if(!end.isRemoved())end.signal(w,2);
        w.playSound(null,end.getBlockPos(),SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,1,1.65f);
        tell(p,"arrived");
        discard();
    }
}
