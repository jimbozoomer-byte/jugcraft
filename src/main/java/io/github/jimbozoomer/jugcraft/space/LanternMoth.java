package io.github.jimbozoomer.jugcraft.space;

import java.util.EnumSet;
import java.util.UUID;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** A persistent pollinator that can be led with nectar, bred and kept in a home greenhouse. */
public final class LanternMoth extends Animal {
    private static final EntityDataAccessor<Integer> POLLEN=SynchedEntityData.defineId(LanternMoth.class,EntityDataSerializers.INT);
    private UUID gardener;
    private net.minecraft.core.GlobalPos roost;
    LanternMoth(EntityType<? extends LanternMoth> type,Level level){
        super(type,level);
        moveControl=new FlyingMoveControl<>(this,24,true);
        setNoGravity(true);
        setPersistenceRequired();
    }
    @Override protected PathNavigation createNavigation(Level level){
        FlyingPathNavigation nav=new FlyingPathNavigation(this,level);
        nav.setCanFloat(true);
        nav.setCanOpenDoors(false);
        return nav;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(POLLEN,0);}
    public int pollen(){return entityData.get(POLLEN);}
    @Override public boolean isFood(ItemStack food){return food.is(OrchidFlotilla.NECTAR);}
    @Override public LanternMoth getBreedOffspring(ServerLevel level,AgeableMob mate){
        return OrchidCrew.MOTH.create(level,EntitySpawnReason.BREEDING);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putInt("OrchidPollen",pollen());
        if(gardener!=null)out.store("Gardener",UUIDUtil.CODEC,gardener);
        if(roost!=null)out.store("OrchidRoost",net.minecraft.core.GlobalPos.CODEC,roost);
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!player.isSecondaryUseActive() || !isFood(stack) || isBaby())return super.mobInteract(player,hand);
        if(player instanceof ServerPlayer who && !who.isSpectator() && Authority.mayChange(who.level(),who,blockPosition())){
            if(gardener!=null && !gardener.equals(who.getUUID())){
                who.sendOverlayMessage(Component.translatable("venus.jugcraft.kept_moth"));
            }else{
                var perch=net.minecraft.core.GlobalPos.of(who.level().dimension(),blockPosition());
                if(!perch.equals(roost)){
                    gardener=who.getUUID();roost=perch;stack.consume(1,who);
                    getNavigation().stop();
                    who.level().sendParticles(ParticleTypes.HEART,getX(),getY()+.5,getZ(),3,.2,.1,.2,0);
                }
                who.sendOverlayMessage(Component.translatable("venus.jugcraft.roost"));
            }
        }
        return InteractionResult.SUCCESS;
    }
    boolean atHomeWorld(){return roost!=null && roost.dimension().equals(level().dimension());}
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        gardener=in.read("Gardener",UUIDUtil.CODEC).orElse(null);
        roost=in.read("OrchidRoost",net.minecraft.core.GlobalPos.CODEC).orElse(null);
        entityData.set(POLLEN,Math.clamp(in.getIntOr("OrchidPollen",0),0,2));
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new PanicGoal(this,1.05));
        goalSelector.addGoal(1,new BreedGoal(this,.85));
        goalSelector.addGoal(2,new TemptGoal(this,.85,this::isFood,false));
        goalSelector.addGoal(3,new ReturnToRoost());
        goalSelector.addGoal(4,new VisitFlowers());
        goalSelector.addGoal(5,new FollowParentGoal(this,.8));
        goalSelector.addGoal(6,new RandomLookAroundGoal(this));
    }
    private boolean accepts(BlockState state){
        return state.is(OrchidFlotilla.BED) && state.getValue(OrchidBasket.STAGE)==1
                && pollen()!=(state.getValue(OrchidBasket.AMBER) ? 1 : 2);
    }
    boolean visit(ServerLevel world,BlockPos at){
        if(isBaby() || !world.hasChunkAt(at))return false;
        BlockState state=world.getBlockState(at);
        if(!accepts(state) || !world.isEmptyBlock(at.above()))return false;
        if(pollen()!=0 && !world.setBlockAndUpdate(at,state.setValue(OrchidBasket.STAGE,2)))return false;
        entityData.set(POLLEN,state.getValue(OrchidBasket.AMBER) ? 1 : 2);
        var flower=Vec3.atCenterOf(at);
        world.sendParticles(ParticleTypes.WAX_ON,flower.x,flower.y+.4,flower.z,5,.19,.13,.19,0);
        return true;
    }
    private final class ReturnToRoost extends Goal {
        private int next;
        ReturnToRoost(){setFlags(EnumSet.of(Flag.MOVE));}
        @Override public boolean canUse(){
            if(!atHomeWorld() || tickCount<next)return false;
            next=tickCount+60;
            double d=roost.pos().distToCenterSqr(position());
            return d>11*11 && d<32*32 && level().hasChunkAt(roost.pos());
        }
        @Override public void start(){
            var target=roost.pos();
            getNavigation().moveTo(target.getX()+.5,target.getY()+.65,target.getZ()+.5,.8);
        }
        @Override public boolean canContinueToUse(){return atHomeWorld() && !getNavigation().isDone()
                && roost.pos().distToCenterSqr(position())>5*5;}
    }
    private final class VisitFlowers extends Goal {
        private int next,deadline,pause;
        private BlockPos flower;
        VisitFlowers(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){
            if(isBaby() || tickCount<next)return false;
            next=tickCount+75+getRandom().nextInt(45);
            boolean tethered = atHomeWorld();
            flower = PollinatorSearch.nearest(LanternMoth.this, 9, 3, 100,
                    LanternMoth.this::accepts, pos -> !tethered || roost.pos().distSqr(pos) <= 100);
            return flower!=null;
        }
        @Override public void start(){
            pause=0;deadline=tickCount+180;
            getNavigation().moveTo(flower.getX()+.5,flower.getY()+1.1,flower.getZ()+.5,.85);
        }
        @Override public boolean canContinueToUse(){
            return flower!=null && tickCount<deadline && level().hasChunkAt(flower) && accepts(level().getBlockState(flower))
                    && (!getNavigation().isDone() || near());
        }
        private boolean near(){return distanceToSqr(flower.getX()+.5,flower.getY()+1.1,flower.getZ()+.5)<1.7;}
        @Override public void tick(){
            if(!near())return;
            getNavigation().stop();
            getLookControl().setLookAt(flower.getX()+.5,flower.getY()+.75,flower.getZ()+.5);
            if(++pause>=10 && level() instanceof ServerLevel world){
                visit(world,flower);deadline=tickCount;next=tickCount+14;
            }
        }
        @Override public void stop(){getNavigation().stop();flower=null;}
    }
}
