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
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;

/** Three broad pads take turns bearing a pair of freight baskets. A caravan
 * walks the actual path. It cannot teleport cargo or keep a distant chunk live. */
public final class Sailback extends Animal {
    public static EntityType<Sailback> TYPE;
    private static final EntityDataAccessor<Boolean> PACK=SynchedEntityData.defineId(Sailback.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PALE=SynchedEntityData.defineId(Sailback.class,EntityDataSerializers.BOOLEAN);
    // Only the wrapped silhouette is public. Recompute from the saved
    // slots on load so old caravans need no data conversion.
    private static final EntityDataAccessor<Integer> LOAD=SynchedEntityData.defineId(Sailback.class,EntityDataSerializers.INT);
    private UUID keeper;
    private boolean following;
    private final SimpleContainer freight=new SimpleContainer(27){
        @Override public void setChanged(){
            super.setChanged();
            updateLoad();
        }
        @Override public ItemStack removeItemNoUpdate(int slot){
            var taken=super.removeItemNoUpdate(slot);
            updateLoad();
            return taken;
        }
        @Override public boolean stillValid(Player p){
            return packed() && accessible(p) && p.getUUID().equals(keeper);
        }
    };

    private Sailback(EntityType<? extends Sailback> type,Level w){
        super(type,w);
        setPersistenceRequired();
        if(!w.isClientSide())entityData.set(PALE,random.nextBoolean());
    }
    static void register(){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("sailback"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(Sailback::new,MobCategory.CREATURE)
                .sized(1.16f,1.82f).eyeHeight(1.62f).noLootTable().clientTrackingRange(8).build(key));
        FabricDefaultAttributeRegistry.register(TYPE,Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH,36).add(Attributes.MOVEMENT_SPEED,.25).add(Attributes.STEP_HEIGHT,1));
        var keyEgg=ResourceKey.create(Registries.ITEM,Jugcraft.id("sailback_spawn_egg"));
        var egg=Registry.register(BuiltInRegistries.ITEM,keyEgg,new SpawnEggItem(new Item.Properties().setId(keyEgg).spawnEgg(TYPE)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out->out.accept(egg));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);
        b.define(PACK,false);
        b.define(PALE,false);
        b.define(LOAD,0);
    }
    private void updateLoad(){
        int occupied=0;
        for(var stack:freight.getItems())if(!stack.isEmpty())occupied++;
        entityData.set(LOAD,occupied==0 ? 0 : occupied*2<freight.getContainerSize() ? 1 : 2);
    }
    public int cargoLevel(){return entityData.get(LOAD);}
    public boolean packed(){return entityData.get(PACK);}
    public boolean pale(){return entityData.get(PALE);}
    // Crate checks run on capture and on the restored animal before release.
    // Drovers own the freight. Bonding does not enroll an animal in the pet journal.
    public boolean mayTransport(Player p){return keeper==null || keeper.equals(p.getUUID());}
    boolean follows(Player p){return following && p.getUUID().equals(keeper);}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putBoolean("SaltCoat",pale());
        out.putBoolean("Panniers",packed());
        out.putBoolean("Caravan",following);
        if(keeper!=null)out.store("Drover",UUIDUtil.CODEC,keeper);
        ContainerHelper.saveAllItems(out,freight.getItems());
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        entityData.set(PALE,in.getBooleanOr("SaltCoat",false));
        keeper=in.read("Drover",UUIDUtil.CODEC).orElse(null);
        following=keeper!=null && in.getBooleanOr("Caravan",false);
        freight.clearContent();
        ContainerHelper.loadAllItems(in,freight.getItems());
        updateLoad();
        entityData.set(PACK,in.getBooleanOr("Panniers",false) || !freight.isEmpty());
    }
    @Override protected void dropEquipment(ServerLevel w){
        super.dropEquipment(w);
        if(packed())spawnAtLocation(w,Items.CHEST);
        entityData.set(PACK,false);
        for(var item:freight.removeAllItems())spawnAtLocation(w,item);
        updateLoad();
    }

    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.25));
        goalSelector.addGoal(2,new BreedGoal(this,1));
        goalSelector.addGoal(3,new Trail());
        goalSelector.addGoal(4,new TemptGoal(this,1.1,this::isFood,false){
            @Override public boolean canUse(){return keeper==null && super.canUse();}
        });
        goalSelector.addGoal(5,new FollowParentGoal(this,1.1));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.7){
            @Override public boolean canUse(){return keeper==null && super.canUse();}
        });
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(8,new RandomLookAroundGoal(this));
    }
    private final class Trail extends Goal {
        private Player lead;
        private int retry;
        Trail(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        private boolean near(){
            return lead!=null && follows(lead) && lead.level()==level() && lead.isAlive() && !lead.isSpectator()
                    && !isLeashed() && !isPassenger() && distanceToSqr(lead)<=48*48;
        }
        @Override public boolean canUse(){
            lead=following && keeper!=null ? level().getPlayerByUUID(keeper) : null;
            return near() && distanceToSqr(lead)>12;
        }
        @Override public boolean canContinueToUse(){return near() && distanceToSqr(lead)>5;}
        @Override public void start(){retry=0;}
        @Override public void stop(){lead=null;getNavigation().stop();}
        @Override public void tick(){
            getLookControl().setLookAt(lead,20,20);
            if(--retry<=0){
                retry=adjustedTickDelay(12);
                getNavigation().moveTo(lead,distanceToSqr(lead)>81 ? 1.35 : 1.1);
            }
        }
    }

    @Override public boolean isFood(ItemStack stack){return stack.is(CanalFarm.FIG);}
    @Override public Sailback getBreedOffspring(ServerLevel w,AgeableMob mate){
        var young=TYPE.create(w,EntitySpawnReason.BREEDING);
        if(young!=null && mate instanceof Sailback other)young.entityData.set(PALE,random.nextBoolean() ? pale() : other.pale());
        return young;
    }
    private boolean accessible(Player p){
        return isAlive() && p.isAlive() && !p.isSpectator() && p.level()==level() && distanceToSqr(p)<=36;
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        var item=player.getItemInHand(hand);
        if(isFood(item) || !(item.isEmpty() || item.is(MirrorBasin.FRUIT) || item.is(Items.CHEST)
                || item.is(Items.SHEARS) && player.isSecondaryUseActive()))return super.mobInteract(player,hand);
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(!accessible(p))return InteractionResult.FAIL;
        var w=p.level();
        if(isBaby()){Mars.tell(p,"sail_young");return InteractionResult.SUCCESS;}
        if(keeper!=null && !keeper.equals(p.getUUID())){Mars.tell(p,"sail_other");return InteractionResult.SUCCESS;}
        if(keeper==null){
            if(!item.is(MirrorBasin.FRUIT)){Mars.tell(p,"sail_wild");return InteractionResult.SUCCESS;}
            if(!Authority.mayChange(w,p,blockPosition()))return InteractionResult.FAIL;
            keeper=p.getUUID();
            following=false;
            getNavigation().stop();
            item.consume(1,p);
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,getX(),getY()+1.85,getZ(),6,.24,.22,.24,.02);
            Mars.tell(p,"sail_bond");
        }else if(item.is(Items.CHEST) && !packed()){
            entityData.set(PACK,true);
            item.consume(1,p);
            playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(),1,1);
            Mars.tell(p,"sail_packed");
        }else if(item.is(Items.SHEARS)){
            if(!freight.isEmpty())Mars.tell(p,"sail_unload");
            else{
                if(packed())Milkglass.give(p,new ItemStack(Items.CHEST));
                entityData.set(PACK,false);
                keeper=null;
                following=false;
                getNavigation().stop();
                Mars.tell(p,"sail_free");
            }
        }else if(item.isEmpty() && p.isSecondaryUseActive()){
            following=!following;
            getNavigation().stop();
            Mars.tell(p,following ? "sail_follow" : "sail_wait");
        }else if(packed() && item.isEmpty()){
            p.openMenu(new SimpleMenuProvider((id,inv,who)->ChestMenu.threeRows(id,inv,freight),getDisplayName()));
        }else Mars.tell(p,"sail_bond");
        return InteractionResult.SUCCESS;
    }

    static void herd(ServerLevel w,BlockPos c){
        String key="sailbacks/"+c.asLong();
        var data=GuildLedger.of(w);
        for(int i=0;i<2;i++){
            if((data.flags(key)&(1<<i))!=0)continue;
            var at=c.offset(26+6*i,1,13);
            if(!w.isPositionEntityTicking(at) || !w.areEntitiesLoaded(ChunkPos.containing(at).pack())
                    || !w.getBlockState(at.below()).is(GlassCut.KILN))continue;
            UUID id=UUID.nameUUIDFromBytes((key+"/"+i).getBytes(StandardCharsets.UTF_8));
            if(w.getEntity(id)!=null){data.add(key,1<<i);continue;}
            var animal=TYPE.create(w,EntitySpawnReason.STRUCTURE);
            if(animal==null)continue;
            animal.setUUID(id);
            animal.entityData.set(PALE,i==1);
            animal.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,180,0);
            if(w.noCollision(animal) && w.addFreshEntity(animal))data.add(key,1<<i);
        }
    }
}
