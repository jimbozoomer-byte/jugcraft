package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Crew keep to their assigned stations. Only a fresh approach or a conversation
 * triggers a greeting, so they can resume tending the patient and the nursery. */
public final class Pleiadian extends PathfinderMob {
    public static final int PILOT=0, MEDIC=1, GARDENER=2;
    private static final EntityDataAccessor<Integer> ROLE=SynchedEntityData.defineId(Pleiadian.class,EntityDataSerializers.INT);
    private static final byte WELCOME=103;
    private BlockPos ship=BlockPos.ZERO;
    private int greetedAt=-100;
    private ServerPlayer visitor;

    Pleiadian(EntityType<? extends Pleiadian> type,Level level){
        super(type,level);
        setPersistenceRequired();
        setPermanentlyInvulnerable(true);
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);
        b.define(ROLE,PILOT);
    }
    public int role(){return entityData.get(ROLE);}
    public BlockPos ship(){return ship;}
    void assign(BlockPos center,int role){
        ship=center.immutable();
        entityData.set(ROLE,Math.clamp(role,PILOT,GARDENER));
    }
    @Override protected Component getTypeName(){
        return Component.translatable("entity.jugcraft.pleiadian."+switch(role()){
            case MEDIC -> "medic";
            case GARDENER -> "gardener";
            default -> "pilot";
        });
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putLong("Ship",ship.asLong());
        out.putInt("Role",role());
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        assign(BlockPos.of(in.getLongOr("Ship",0L)),in.getIntOr("Role",PILOT));
    }

    private void welcome(ServerLevel w){
        if(tickCount-greetedAt<35)return;
        greetedAt=tickCount;
        w.broadcastEntityEvent(this,WELCOME);
    }
    @Override public void handleEntityEvent(byte event){
        if(event==WELCOME)greetedAt=tickCount;
        else super.handleEntityEvent(event);
    }
    /** Ease the hand up, hold it open for one second, then lower it. */
    public float greeting(float partial){
        float t=tickCount-greetedAt+partial;
        float f=Math.clamp(Math.min(t/8,(40-t)/12),0f,1f);
        return f*f*(3-2*f);
    }
    private boolean local(ServerPlayer p){
        return p.level()==level() && p.isAlive() && !p.isSpectator() && !p.isRemoved()
                && !Authority.isStandIn(p) && distanceToSqr(p)<=25;
    }
    @Override protected void customServerAiStep(ServerLevel w){
        super.customServerAiStep(w);
        if(visitor!=null && !local(visitor))visitor=null;
        if((tickCount+getId())%10==0){
            if(visitor!=null && !hasLineOfSight(visitor))visitor=null;
            if(visitor==null && w.getNearestPlayer(this,5) instanceof ServerPlayer p && local(p) && hasLineOfSight(p)){
                visitor=p;
                welcome(w);
            }
        }
        if(visitor!=null){
            face(visitor.getX(),visitor.getEyeY(),visitor.getZ());
            return;
        }
        // Alternate between the aisle and work close at hand. No path searches
        // or remote queries are needed to turn towards the flowers or calf.
        int beat=Math.floorMod(tickCount+getId()*13,200);
        if(role()==MEDIC && beat<116){
            var calf=ReliefPlan.calf(ship);
            face(calf.getX()+.5,calf.getY()+.6,calf.getZ()+.5);
        }else if(role()==GARDENER && beat<135){
            var plant=ReliefPlan.orchard(ship,beat/45);
            face(plant.getX()+.5,plant.getY()+.6,plant.getZ()+.5);
        }else{
            float yaw=ReliefPlan.facing(role())+(role()==PILOT?(beat<100?-24:24):0);
            var ahead=Vec3.directionFromRotation(0,yaw);
            face(getX()+3*ahead.x,getY()+(beat<100?1.2:1.9),getZ()+3*ahead.z);
        }
    }
    private void face(double x,double y,double z){
        float yaw=(float)(Mth.atan2(z-getZ(),x-getX())*Mth.RAD_TO_DEG)-90;
        setYRot(Mth.approachDegrees(getYRot(),yaw,8));
        yBodyRot=getYRot();
        getLookControl().setLookAt(x,y,z,15,10);
    }

    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 hit){
        return mobInteract(player,hand);
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        var w=p.level();
        if(!local(p) || !isAlive() || w.getServer().getPlayerList().getPlayer(p.getUUID())!=p
                || !w.getWorldBorder().isWithinBounds(blockPosition()) || !p.isWithinEntityInteractionRange(this,0)
                || !ReliefCrew.onDuty(w,this) || !hasLineOfSight(p))return InteractionResult.FAIL;
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.SUCCESS;
        visitor=p;
        welcome(w);
        if(role()==MEDIC)ReliefCrew.aid(p);
        return ReliefJobs.meet(this,p,hand);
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
