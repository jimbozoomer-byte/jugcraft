package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.jspecify.annotations.Nullable;

/** A real tame flying pet. The pet journal manages orders, storage and recall.
 * Two blue eyespots turn amber when its owner's last two minutes of air begin. */
public final class BellMoth extends TamableAnimal {
    public static EntityType<BellMoth> TYPE;
    private static final EntityDataAccessor<Integer> COLOR=SynchedEntityData.defineId(BellMoth.class,EntityDataSerializers.INT);
    private int echoTicks,echo;
    private boolean low;
    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("bell_moth"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(BellMoth::new,MobCategory.CREATURE)
            .sized(.53f,.48f).eyeHeight(.28f).clientTrackingRange(6).noLootTable().build(key));
        FabricDefaultAttributeRegistry.register(TYPE,Mob.createMobAttributes().add(Attributes.MAX_HEALTH,22)
            .add(Attributes.FLYING_SPEED,.32).add(Attributes.MOVEMENT_SPEED,.21).add(Attributes.FOLLOW_RANGE,20));
    }
    private BellMoth(EntityType<? extends BellMoth> type,Level level){
        super(type,level);
        moveControl=new FlyingMoveControl<>(this,14,true);
        setNoGravity(true);
        setPersistenceRequired();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(COLOR,0);}
    public int color(){return entityData.get(COLOR);}
    @Override protected PathNavigation createNavigation(Level w){return new FlyingPathNavigation(this,w);}
    @Override protected boolean canFlyToOwner(){return true;}
    @Override public boolean isFood(ItemStack s){return false;}
    @Override public @Nullable BellMoth getBreedOffspring(ServerLevel w,AgeableMob other){return null;}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2,new FollowOwnerGoal(this,1.1,5,2));
        goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,7,1f));
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
    }
    static void echo(ServerPlayer owner,int note){
        for(var pet:owner.level().getEntitiesOfClass(BellMoth.class,owner.getBoundingBox().inflate(10),m->m.isOwnedBy(owner))){
            pet.echo=note+1;
            pet.echoTicks=100;
            if(!pet.low)pet.entityData.set(COLOR,pet.echo);
        }
    }
    @Override protected void customServerAiStep(ServerLevel w){
        super.customServerAiStep(w);
        if(echoTicks>0 && --echoTicks==0 && !low)entityData.set(COLOR,0);
        if(tickCount%20!=0)return;
        boolean alert=false;
        if(getOwner() instanceof ServerPlayer p && p.level()==w && !p.isCreative() && !p.isSpectator()
            && p.distanceToSqr(this)<24*24 && Spaceflight.vacuum(w)){
            var pack=p.getItemBySlot(EquipmentSlot.CHEST);
            alert=pack.is(Spaceflight.PACK) && Suit.air(pack)<=120;
            if(alert && !low){
                w.playSound(null,blockPosition(),SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.NEUTRAL,.55f,.7f);
                MoonTown.say(p,"low");
            }
        }
        low=alert;
        int next=low ? 4 : echoTicks>0 ? echo : 0;
        if(next!=color())entityData.set(COLOR,next);
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        if(isOwnedBy(player) && player.getItemInHand(hand).is(Milkglass.CLOVER) && getHealth()<getMaxHealth()){
            if(!level().isClientSide()){
                heal(6);player.getItemInHand(hand).consume(1,player);
                playSound(SoundEvents.NOTE_BLOCK_CHIME.value(),.5f,1.8f);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player,hand);
    }

    static final class Cocoon extends Item {
        Cocoon(Properties p){super(p.stacksTo(1));}
        @Override public InteractionResult useOn(UseOnContext ctx){
            var at=ctx.getClickedPos().relative(ctx.getClickedFace());
            if(!(ctx.getLevel() instanceof ServerLevel w))return InteractionResult.SUCCESS;
            if(!(ctx.getPlayer() instanceof ServerPlayer p) || p.isSpectator()
                || !p.mayUseItemAt(at,ctx.getClickedFace(),ctx.getItemInHand()) || !Authority.mayChange(w,p,at))return InteractionResult.FAIL;
            if(!hatch(p,w,at)){MoonTown.say(p,"hatch_space");return InteractionResult.FAIL;}
            ctx.getItemInHand().consume(1,p);
            MoonTown.say(p,"companion");
            return InteractionResult.SUCCESS;
        }
    }
    static boolean hatch(ServerPlayer p,ServerLevel w,BlockPos at){
        var moth=TYPE.create(w,EntitySpawnReason.SPAWN_ITEM_USE);
        if(moth==null)return false;
        moth.snapTo(at.getX()+.5,at.getY()+.26,at.getZ()+.5,p.getYRot()+180,0);
        var bounds=moth.getBoundingBox();
        if(w.isOutsideBuildHeight(at) || !w.getWorldBorder().isWithinBounds(bounds) || !w.noCollision(moth,bounds)
            || w.containsAnyLiquid(bounds) || !w.getEntities(moth,bounds,e->e instanceof LivingEntity && !e.isSpectator()).isEmpty())return false;
        moth.tame(p);
        if(!w.addFreshEntity(moth))return false;
        w.playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.NEUTRAL,.8f,1.6f);
        return true;
    }
}
