package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;

/** A tether-root browser. A pale loose scale can be gathered by hand. */
public final class StoneGrazer extends Animal {
    private static final EntityDataAccessor<Boolean> LOOSE=SynchedEntityData.defineId(StoneGrazer.class,EntityDataSerializers.BOOLEAN);
    static final int GROW_TICKS=2400;
    private long nextMolt=-1;
    StoneGrazer(EntityType<? extends StoneGrazer> type,Level world){super(type,world);setPersistenceRequired();}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(LOOSE,true);}
    public boolean loose(){return !isBaby() && entityData.get(LOOSE);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.1));
        goalSelector.addGoal(2,new BreedGoal(this,.9));
        goalSelector.addGoal(3,new TemptGoal(this,1,this::isFood,false));
        goalSelector.addGoal(4,new FollowParentGoal(this,1));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.65));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,6));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack stack){return stack.is(DriftBelt.ROOT);}
    @Override public StoneGrazer getBreedOffspring(ServerLevel w,AgeableMob mate){return DriftCrew.GRAZER.create(w,EntitySpawnReason.BREEDING);}
    @Override public void tick(){
        super.tick();
        if(nextMolt>=0 && level() instanceof ServerLevel w)updateMolt(w.getServer().overworld().getGameTime());
    }
    void updateMolt(long worldTime){
        if(nextMolt>=0 && worldTime>=nextMolt){
            nextMolt=-1;
            entityData.set(LOOSE,true);
        }
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!stack.isEmpty() && (!isFood(stack) || loose() || isBaby() || nextMolt>=0))return super.mobInteract(player,hand);
        if(player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(p.level(),p,blockPosition())){
            if(stack.isEmpty()){
                if(loose()){
                    entityData.set(LOOSE,false);
                    Milkglass.give(p,new ItemStack(DriftBelt.PLATE,2));
                } else p.sendOverlayMessage(Component.translatable(isBaby() ? "drift.jugcraft.calf"
                        : nextMolt<0 ? "drift.jugcraft.feed" : "drift.jugcraft.molting"));
            }else{
                stack.consume(1,p);
                nextMolt=p.level().getServer().overworld().getGameTime()+GROW_TICKS;
                p.sendOverlayMessage(Component.translatable("drift.jugcraft.molting"));
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);out.putBoolean("LooseScale",entityData.get(LOOSE));out.putLong("NextMolt",nextMolt);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);entityData.set(LOOSE,in.getBooleanOr("LooseScale",true));nextMolt=in.getLongOr("NextMolt",-1);
    }
}
