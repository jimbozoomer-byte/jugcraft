package io.github.jimbozoomer.jugcraft.space;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** A ground-nesting bee. The spores on its belly survive a chunk unload. */
public final class Burrowbee extends Animal {
    private static final EntityDataAccessor<Boolean> SPORES=SynchedEntityData.defineId(Burrowbee.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DIGGING=SynchedEntityData.defineId(Burrowbee.class,EntityDataSerializers.BOOLEAN);

    Burrowbee(EntityType<? extends Burrowbee> type,Level w){super(type,w);setPersistenceRequired();}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(SPORES,false);b.define(DIGGING,false);}
    public boolean spores(){return entityData.get(SPORES);}
    public boolean digging(){return entityData.get(DIGGING);}
    @Override public boolean isFood(ItemStack stack){return stack.is(DriftBelt.ROOT);}
    @Override public Burrowbee getBreedOffspring(ServerLevel w,AgeableMob mate){return DriftCrew.BEE.create(w,EntitySpawnReason.BREEDING);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.1));
        goalSelector.addGoal(2,new BreedGoal(this,.95));
        goalSelector.addGoal(3,new TemptGoal(this,.95,this::isFood,false));
        goalSelector.addGoal(4,new SowBed());
        goalSelector.addGoal(5,new FollowParentGoal(this,.9));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.75));
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putBoolean("MicaSpores",spores());}
    @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);entityData.set(SPORES,in.getBooleanOr("MicaSpores",false));}

    private final class SowBed extends Goal {
        private BlockPos bed;
        private int nextSearch,workUntil,deadline;
        SowBed(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        private boolean usable(BlockPos at){
            var w=level();
            return w.hasChunkAt(at) && MineralBeds.atStage(w,at,spores()?0:3) && w.isEmptyBlock(at.above());
        }
        @Override public boolean canUse(){
            if(isBaby() || tickCount<nextSearch)return false;
            nextSearch=tickCount+75+getRandom().nextInt(39);
            int stage = spores() ? 0 : 3;
            bed = PollinatorSearch.nearest(Burrowbee.this, 5, 1, 49,
                    state -> state.is(MineralBeds.BED) && state.getValue(MineralBeds.CROP) == stage,
                    pos -> MineralBeds.moist(level(), pos));
            return bed!=null;
        }
        @Override public void start(){
            deadline=tickCount+150;workUntil=0;
            getNavigation().moveTo(bed.getX()+.5,bed.getY(),bed.getZ()+.5,.95);
        }
        @Override public boolean canContinueToUse(){
            return bed!=null && tickCount<deadline && usable(bed) && (!getNavigation().isDone() || near());
        }
        private boolean near(){return bed.distToCenterSqr(position())<1.30;}
        @Override public void stop(){
            getNavigation().stop();entityData.set(DIGGING,false);bed=null;
        }
        @Override public void tick(){
            if(!near())return;
            getNavigation().stop();
            var center=Vec3.atCenterOf(bed);
            getLookControl().setLookAt(center.x,center.y-.25,center.z);
            if(workUntil==0){workUntil=tickCount+24;entityData.set(DIGGING,true);return;}
            if(tickCount<workUntil || !(level() instanceof ServerLevel w) || !usable(bed))return;
            if(spores()){
                if(!w.setBlockAndUpdate(bed,MineralBeds.BED.defaultBlockState().setValue(MineralBeds.CROP,1)))return;
                entityData.set(SPORES,false);
            }else {
                entityData.set(SPORES,true);
                // Start looking for the receiving bed before a long idle stroll can take the worker out of its patch.
                nextSearch=tickCount+2;
            }
            w.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,center.x,center.y,center.z,5,.22,.10,.22,0);
            deadline=tickCount;
        }
    }
}
