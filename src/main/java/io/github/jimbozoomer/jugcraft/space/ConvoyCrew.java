package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** Cast of the two shuttles. The prisoner and their returned self are never
 * tracked by the same visitor. Only the posed recording repeats for everyone. */
public final class ConvoyCrew extends PathfinderMob {
    public static EntityType<ConvoyCrew> GREY, DAIRY, TUNER, PORTER, GHOST, ECHO_TUNER, ECHO_PORTER;
    private static final int ALL=(1<<9)-1;
    private BlockPos port=BlockPos.ZERO;
    private int slot=-1;

    private ConvoyCrew(EntityType<? extends ConvoyCrew> type,Level level){
        super(type,level);
        setPersistenceRequired();
        setPermanentlyInvulnerable(true);
        setNoGravity(true);
    }
    private static EntityType<ConvoyCrew> cast(String name,boolean grey){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        var type=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(ConvoyCrew::new,MobCategory.MISC)
                .sized(grey?.57f:.72f,grey?1.32f:1.97f).eyeHeight(grey?1.03f:1.32f)
                .clientTrackingRange(5).noLootTable().build(key));
        FabricDefaultAttributeRegistry.register(type,Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,0));
        return type;
    }
    static void register(){
        GREY=cast("grey_observer",true);
        DAIRY=cast("convoy_survivor",false);
        TUNER=cast("convoy_tuner",false);
        PORTER=cast("convoy_porter",false);
        GHOST=cast("convoy_echo",false);
        ECHO_TUNER=cast("echo_tuner",false);
        ECHO_PORTER=cast("echo_porter",false);
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%40!=20)return;
            var w=server.getLevel(Spaceflight.MOON);
            if(w==null || w.players().isEmpty())return;
            var seen=new HashSet<BlockPos>();
            for(var p:w.players()){
                var pos=p.blockPosition();
                if(!p.isAlive() || p.isSpectator() || Authority.isStandIn(p)
                        || Math.abs(pos.getY()-ReliefPlan.DECK)>17)continue;
                for(int spacing=2;spacing<=6;spacing++){
                    var site=new LunarDistricts(1,true,spacing).nearby(w.getSeed(),pos.north(48).west(ReliefPlan.EAST));
                    if(site.kind()!=LunarDistricts.Kind.BELL)continue;
                    var c=ConvoyPlan.center(site);
                    if(c.closerThan(pos,41) && seen.add(c))staff(w,c);
                }
            }
        });
    }
    private record Post(int x,int z,float yaw,EntityType<ConvoyCrew> type){}
    private static final class Cast {
        static final Post[] POSTS={
                new Post(-9,0,-90,DAIRY),new Post(9,0,90,GREY),
                new Post(-3,34,180,TUNER),new Post(3,34,180,PORTER),
                new Post(-19,-2,0,TUNER),new Post(-19,2,180,PORTER),
                new Post(19,-2,0,ECHO_TUNER),new Post(19,2,180,ECHO_PORTER),new Post(21,0,90,GHOST)
        };
    }
    private static UUID id(BlockPos port,int i){
        return UUID.nameUUIDFromBytes(("convoy/"+port.asLong()+"/"+i).getBytes(StandardCharsets.UTF_8));
    }

    static void staff(ServerLevel w,BlockPos c){
        if(!Convoy.real(w,c))return;
        var ledger=GuildLedger.of(w);
        var key="convoy/staff/"+c.asLong();
        int flags=ledger.flags(key);
        if(flags==ALL)return;
        for(int i=0;i<Cast.POSTS.length;i++){
            if((flags&(1<<i))!=0)continue;
            var post=Cast.POSTS[i];
            var feet=c.offset(post.x,1,post.z);
            var mark=switch(i){
                case 0,1 -> feet.below();
                case 2,3 -> c.offset(0,1,33);
                case 4,5 -> c.offset(-19,1,0);
                default -> c.offset(19,1,0);
            };
            var required=switch(i){
                case 0 -> Convoy.SURVIVOR;
                case 1 -> Convoy.OBSERVER;
                case 2,3 -> Convoy.HOLD;
                case 4,5 -> Convoy.WRECK;
                default -> Convoy.RECORD;
            };
            if(!w.hasChunkAt(mark) || !w.isPositionEntityTicking(feet)
                    || !w.areEntitiesLoaded(ChunkPos.containing(feet).pack()) || !w.getBlockState(mark).is(required)
                    || !w.getBlockState(feet.below()).isFaceSturdy(w,feet.below(),Direction.UP))continue;
            var uuid=id(c,i);
            if(w.getEntity(uuid)!=null){ledger.add(key,1<<i);continue;}
            var m=post.type.create(w,EntitySpawnReason.STRUCTURE);
            if(m==null)continue;
            m.port=c.immutable();
            m.slot=i;
            m.setUUID(uuid);
            m.snapTo(Vec3.atBottomCenterOf(feet),post.yaw,0);
            m.setYHeadRot(post.yaw);
            m.setYBodyRot(post.yaw);
            var box=m.getBoundingBox();
            if(w.getWorldBorder().isWithinBounds(box) && w.noCollision(m,box) && !w.containsAnyLiquid(box)
                    && w.getEntities(m,box,e->e instanceof LivingEntity && !e.isSpectator()).isEmpty()
                    && w.addFreshEntity(m))ledger.add(key,1<<i);
        }
    }

    @Override public boolean broadcastToPlayer(ServerPlayer p){
        if(!super.broadcastToPlayer(p))return false;
        if(slot<2 || slot>5)return true;
        return (slot>=4)==((Convoy.done(p,port)&Convoy.FREE)!=0);
    }
    @Override protected void registerGoals(){
        if(getType()==GREY || getType()==DAIRY)goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,6f,1f));
    }
    @Override public InteractionResult interact(Player who,InteractionHand hand,Vec3 hit){
        if(!(who instanceof ServerPlayer p) || hand!=InteractionHand.MAIN_HAND)return InteractionResult.SUCCESS;
        if(!isAlive() || !p.isAlive() || p.isSpectator() || Authority.isStandIn(p) || p.level()!=level()
                || slot<0 || slot>=Cast.POSTS.length || !broadcastToPlayer(p)
                || !p.isWithinEntityInteractionRange(this,0) || !hasLineOfSight(p)
                || !Convoy.real(p.level(),port) || !getUUID().equals(id(port,slot)))return InteractionResult.FAIL;
        var post=Cast.POSTS[slot];
        if(!blockPosition().equals(port.offset(post.x,1,post.z)))return InteractionResult.FAIL;
        if(slot<2)Convoy.meet(p,port,slot==0?Convoy.SURVIVOR:Convoy.OBSERVER);
        else if(slot>=6)Convoy.say(p,"echo");
        else Convoy.say(p,slot>=4?"safe":"prisoner");
        return InteractionResult.SUCCESS;
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putLong("Port",port.asLong());
        out.putInt("Post",slot);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        port=BlockPos.of(in.getLongOr("Port",0L));
        slot=in.getIntOr("Post",-1);
    }
    @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
    @Override public boolean doHurtTarget(ServerLevel w,Entity target){return false;}
    @Override public boolean canBeAffected(MobEffectInstance effect){return false;}
    @Override public boolean canUsePortal(boolean passenger){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override protected boolean canRide(Entity vehicle){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity e){}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public PushReaction getPistonPushReaction(){return PushReaction.IGNORE_ENTITY;}
    @Override public void travel(Vec3 input){setDeltaMovement(Vec3.ZERO);}
}
