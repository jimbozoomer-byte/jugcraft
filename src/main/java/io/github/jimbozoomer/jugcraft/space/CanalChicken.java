package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.nio.charset.StandardCharsets;
import java.util.*;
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
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** A receding tide exposes food. A bird must actually reach the mud and feed
 * before it can offer one egg. No polling of nearby chunks by idle flocks. */
public final class CanalChicken extends Animal {
    public static EntityType<CanalChicken> TYPE;
    static final Item EGG=Spaceflight.item("delta_egg",p->new Egg(p.stacksTo(16)));
    static final net.minecraft.world.level.block.Block PIE=MoonDairy.serving("sunrise_tart",9,.7f);
    private static EntityDataAccessor<Boolean> flag(){
        return SynchedEntityData.defineId(CanalChicken.class,EntityDataSerializers.BOOLEAN);
    }
    private static final EntityDataAccessor<Boolean> BLUE=flag(),READY=flag(),PECK=flag();
    private BlockPos mud;
    private long expires,rest;
    private int bites;
    private CanalChicken(EntityType<? extends CanalChicken> t,Level w){
        super(t,w);
        setPersistenceRequired();
        if(!w.isClientSide())entityData.set(BLUE,random.nextBoolean());
    }
    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("canal_chicken"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(CanalChicken::new,MobCategory.CREATURE)
            .sized(.65f,1.46f).eyeHeight(1.27f).noLootTable().clientTrackingRange(7).build(key));
        FabricDefaultAttributeRegistry.register(TYPE,Animal.createAnimalAttributes()
            .add(Attributes.MAX_HEALTH,12).add(Attributes.MOVEMENT_SPEED,.22).add(Attributes.SAFE_FALL_DISTANCE,9));
        var id=ResourceKey.create(Registries.ITEM,Jugcraft.id("canal_chicken_spawn_egg"));
        var spawn=Registry.register(BuiltInRegistries.ITEM,id,new SpawnEggItem(new Item.Properties().setId(id).spawnEgg(TYPE)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out->out.accept(spawn));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);
        b.define(BLUE,false);
        b.define(READY,false);
        b.define(PECK,false);
    }
    public boolean blue(){return entityData.get(BLUE);}
    public boolean ready(){return entityData.get(READY);}
    public boolean pecking(){return entityData.get(PECK);}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putBoolean("Ibis",blue());
        out.putBoolean("HasEgg",ready());
        out.putLong("NextTide",rest);
        if(mud!=null){
            out.putLong("Mud",mud.asLong());
            out.putLong("MudUntil",expires);
            out.putString("Bank",level().dimension().toString());
        }
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        entityData.set(BLUE,in.getBooleanOr("Ibis",false));
        entityData.set(READY,in.getBooleanOr("HasEgg",false));
        rest=in.getLongOr("NextTide",0);
        expires=in.getLongOr("MudUntil",0);
        mud=expires>0 && level().dimension().toString().equals(in.getStringOr("Bank","")) ?
                BlockPos.of(in.getLongOr("Mud",0)) : null;
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.35));
        goalSelector.addGoal(2,new BreedGoal(this,1));
        goalSelector.addGoal(3,new TemptGoal(this,1.1,this::isFood,false));
        goalSelector.addGoal(4,new Forage());
        goalSelector.addGoal(5,new FollowParentGoal(this,1));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.74));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(8,new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack stack){return stack.is(GRAIN);}
    @Override public CanalChicken getBreedOffspring(ServerLevel w,AgeableMob mate){
        var chick=TYPE.create(w,EntitySpawnReason.BREEDING);
        if(chick!=null && mate instanceof CanalChicken other)
            chick.entityData.set(BLUE,random.nextBoolean() ? blue() : other.blue());
        return chick;
    }
    static void ebb(ServerLevel w,Collection<BlockPos> exposed){
        if(exposed.isEmpty())return;
        var bounds=new AABB(exposed.iterator().next());
        for(var pos:exposed)bounds=bounds.minmax(new AABB(pos));
        for(var bird:w.getEntitiesOfClass(CanalChicken.class,bounds.inflate(9,4,9))){
            long now=w.getGameTime();
            if(!bird.isAlive() || bird.isBaby() || bird.ready() || now<bird.rest)continue;
            BlockPos best=null;
            double nearest=81;
            for(var pos:exposed){
                double distance=bird.distanceToSqr(Vec3.atBottomCenterOf(pos.above()));
                if(distance>=nearest || !w.isEmptyBlock(pos.above()) || !w.isEmptyBlock(pos.above(2)))continue;
                nearest=distance;
                best=pos;
            }
            if(best!=null){
                bird.mud=best;
                bird.expires=now+20*45;
                bird.bites=0;
            }
        }
    }
    private boolean fresh(){
        if(mud==null)return false;
        if(ready() || isBaby() || level().getGameTime()>=expires || !level().hasChunkAt(mud)
                || !blockPosition().closerThan(mud,16)){mud=null;return false;}
        var s=level().getBlockState(mud);
        if(!s.is(CHANNEL) || s.getValue(WET)){mud=null;return false;}
        return true;
    }
    final class Forage extends Goal {
        private int retry;
        Forage(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return fresh();}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void start(){retry=0;}
        @Override public void tick(){
            if(!fresh())return;
            var target=Vec3.atBottomCenterOf(mud.above());
            getLookControl().setLookAt(target.x,target.y,target.z,30,35);
            if(distanceToSqr(target)>1.45 || Math.abs(getY()-target.y)>.6){
                entityData.set(PECK,false);
                bites=0;
                if(retry--<=0){
                    getNavigation().moveTo(target.x,target.y,target.z,1.0);
                    retry=30;
                }
                return;
            }
            getNavigation().stop();
            entityData.set(PECK,true);
            if(++bites>=80){
                entityData.set(READY,true);
                mud=null;
                playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(),.8f,1.6f);
            }
        }
        @Override public void stop(){getNavigation().stop();entityData.set(PECK,false);bites=0;}
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        if(!player.getItemInHand(hand).isEmpty())return super.mobInteract(player,hand);
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            if(ready() && !isBaby()){
                entityData.set(READY,false);
                rest=level().getGameTime()+1200;
                Milkglass.give(p,new ItemStack(EGG));
                Mars.tell(p,"egg");
            }else if(rest>level().getGameTime())Mars.tell(p,"rest",(rest-level().getGameTime()+19)/20);
            else Mars.tell(p,isBaby() ? "chick" : "forage");
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean place(ServerLevel w,BlockPos at,boolean baby,boolean blue,UUID id){
        if(!w.getWorldBorder().isWithinBounds(at) || !w.getBlockState(at.below()).isCollisionShapeFullBlock(w,at.below()))return false;
        var bird=TYPE.create(w,EntitySpawnReason.STRUCTURE);
        if(bird==null)return false;
        bird.setBaby(baby);
        bird.entityData.set(BLUE,blue);
        if(id!=null)bird.setUUID(id);
        bird.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,90,0);
        var box=bird.getBoundingBox();
        return w.getWorldBorder().isWithinBounds(box) && w.noCollision(bird,box) && !w.containsAnyLiquid(box)
                && w.getEntities(bird,box,e->e instanceof LivingEntity && !e.isSpectator()).isEmpty() && w.addFreshEntity(bird);
    }
    static void flock(ServerLevel w,BlockPos plaza){
        String key="flock/"+plaza.asLong();
        var data=GuildLedger.of(w);
        for(int i=0;i<3;i++){
            if((data.flags(key)&(1<<i))!=0)continue;
            var at=plaza.offset(20+2*i,1,18);
            if(!w.isPositionEntityTicking(at) || !w.areEntitiesLoaded(ChunkPos.containing(at).pack())
                    || !w.getBlockState(at.below()).is(Mars.ADOBE))continue;
            var id=UUID.nameUUIDFromBytes((key+"/"+i).getBytes(StandardCharsets.UTF_8));
            if(w.getEntity(id)!=null || place(w,at,i==2,i==1,id))data.add(key,1<<i);
        }
    }
    static final class Egg extends Item {
        Egg(Properties p){super(p);}
        @Override public InteractionResult useOn(UseOnContext ctx){
            if(!(ctx.getLevel() instanceof ServerLevel w))return InteractionResult.SUCCESS;
            var at=ctx.getClickedPos().relative(ctx.getClickedFace());
            if(!(ctx.getPlayer() instanceof ServerPlayer p) || p.isSpectator() || !p.mayUseItemAt(at,ctx.getClickedFace(),ctx.getItemInHand())
                    || !Authority.mayChange(w,p,at))return InteractionResult.FAIL;
            if(!place(w,at,true,w.getRandom().nextBoolean(),null)){Mars.tell(p,"hatch");return InteractionResult.FAIL;}
            ctx.getItemInHand().consume(1,p);
            w.playSound(null,at,SoundEvents.NOTE_BLOCK_FLUTE.value(),SoundSource.NEUTRAL,.7f,1.7f);
            return InteractionResult.SUCCESS;
        }
    }
}
