package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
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
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;

/** Native six-footed herd animal. Its tin refill clock uses game time so moving
 * between dimensions or saving a farm never grants an extra immediate milking. */
public final class MoonCow extends Animal {
    public static EntityType<MoonCow> TYPE;
    static final int REFILL=20*90;
    private long readyAt;
    private MilkRounds.Call call;
    long waitForMilk(long now){return Math.max(0,readyAt-now);}
    void callToRail(BlockPos center,int side){call.invite(center,side);}
    private static final EntityDataAccessor<Boolean> DARK=SynchedEntityData.defineId(MoonCow.class,EntityDataSerializers.BOOLEAN);
    private MoonCow(EntityType<? extends MoonCow> type,Level level){
        super(type,level);
        setPersistenceRequired();
        if(!level.isClientSide())entityData.set(DARK,random.nextInt(4)==0);
    }
    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("moon_cow"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(MoonCow::new,MobCategory.CREATURE)
            .sized(1.15f,1.38f).eyeHeight(1.18f).noLootTable().clientTrackingRange(8).build(key));
        FabricDefaultAttributeRegistry.register(TYPE,Animal.createAnimalAttributes()
            .add(Attributes.MAX_HEALTH,28).add(Attributes.MOVEMENT_SPEED,.20));
        var egg=ResourceKey.create(Registries.ITEM,Jugcraft.id("moon_cow_spawn_egg"));
        var spawn=Registry.register(BuiltInRegistries.ITEM,egg,new SpawnEggItem(new Item.Properties().setId(egg).spawnEgg(TYPE)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out->out.accept(spawn));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(DARK,false);}
    public boolean dark(){return entityData.get(DARK);}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);out.putBoolean("Basalt",dark());out.putLong("NextMilk",readyAt);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);entityData.set(DARK,in.getBooleanOr("Basalt",false));readyAt=in.getLongOr("NextMilk",0);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.4));
        goalSelector.addGoal(2,new BreedGoal(this,1));
        goalSelector.addGoal(3,new TemptGoal(this,1.15,this::isFood,false));
        goalSelector.addGoal(4,new FollowParentGoal(this,1.15));
        call=new MilkRounds.Call(this);
        goalSelector.addGoal(4,call);
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.8));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack stack){return stack.is(CLOVER);}
    @Override public MoonCow getBreedOffspring(ServerLevel w,AgeableMob mate){
        var calf=TYPE.create(w,EntitySpawnReason.BREEDING);
        if(calf!=null && mate instanceof MoonCow other)calf.entityData.set(DARK,random.nextBoolean() ? dark() : other.dark());
        return calf;
    }
    private static SoundEvent voice(){
        return SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.MOODY).ambientSound().value();
    }
    @Override protected SoundEvent getAmbientSound(){return voice();}
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(!stack.is(TIN.asItem()) && !stack.isEmpty())return super.mobInteract(player,hand);
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            long now=p.level().getServer().overworld().getGameTime();
            if(isBaby())hint(p,"calf");
            else if(now<readyAt)hint(p,"refill",(readyAt-now+19)/20);
            else if(stack.isEmpty())hint(p,"cow");
            else {
                readyAt=now+REFILL;
                stack.consume(1,p);
                give(p,new ItemStack(MILK));
                p.level().playSound(null,blockPosition(),SoundEvents.COW_MILK,SoundSource.NEUTRAL,1,.75f);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean place(ServerLevel w,BlockPos at,boolean baby,boolean dark,UUID id){
        if(!w.getWorldBorder().isWithinBounds(at) || !w.getBlockState(at.below()).isCollisionShapeFullBlock(w,at.below()))return false;
        var cow=TYPE.create(w,EntitySpawnReason.STRUCTURE);
        if(cow==null)return false;
        cow.setBaby(baby);
        cow.entityData.set(DARK,dark);
        if(id!=null)cow.setUUID(id);
        var v=Vec3.atBottomCenterOf(at);
        cow.snapTo(v.x,v.y,v.z,180,0);
        var bounds=cow.getBoundingBox();
        return w.getWorldBorder().isWithinBounds(bounds) && w.noCollision(cow,bounds) && !w.containsAnyLiquid(bounds)
            && w.getEntities(cow,bounds,e->e instanceof LivingEntity && !e.isSpectator()).isEmpty() && w.addFreshEntity(cow);
    }
    static void herd(ServerLevel w,LunarDistricts.Site site){
        // Never restock a pen someone has emptied. Mark the initial herd per
        // pen animal, so a partially unloaded pasture can finish next visit.
        String key="herd/"+site.center().asLong();
        var data=GuildLedger.of(w);
        if(data.flags(key)==15)return;
        for(int i=0;i<4;i++){
            if((data.flags(key)&(1<<i))!=0)continue;
            var at=site.center().offset(new int[]{-8,-5,5,8}[i],1,18);
            if(!w.isPositionEntityTicking(at) || !w.areEntitiesLoaded(ChunkPos.containing(at).pack())
                || !w.getBlockState(at.below()).is(TILE))continue;
            var id=UUID.nameUUIDFromBytes((key+"/"+i).getBytes(StandardCharsets.UTF_8));
            if(w.getEntity(id)!=null || place(w,at,i==3,i==1,id))data.add(key,1<<i);
        }
    }

    static final class Carrier extends Item {
        Carrier(Properties p){super(p);}
        @Override public InteractionResult useOn(UseOnContext ctx){
            if(!(ctx.getLevel() instanceof ServerLevel w))return InteractionResult.SUCCESS;
            var at=ctx.getClickedPos().relative(ctx.getClickedFace());
            if(!(ctx.getPlayer() instanceof ServerPlayer p) || p.isSpectator() || !p.mayUseItemAt(at,ctx.getClickedFace(),ctx.getItemInHand())
                    || !Authority.mayChange(w,p,at))return InteractionResult.FAIL;
            if(!place(w,at,true,w.getRandom().nextInt(4)==0,null)){hint(p,"space");return InteractionResult.FAIL;}
            ctx.getItemInHand().consume(1,p);
            w.playSound(null,at,voice(),SoundSource.NEUTRAL,.7f,1.45f);
            return InteractionResult.SUCCESS;
        }
    }
}
