package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

public final class Lunaryan extends PathfinderMob {
    public enum Role {
        CHARTER, TUNER, PORTER, DAIRY, WARDEN, KEEPER, RANCHER, SHELLKEEPER, SHOREHAND;
        public EntityType<Lunaryan> type;
        public String id(){return "lunaryan_"+name().toLowerCase(Locale.ROOT);}
    }
    record Post(int x,int h,int z,Role role,float facing){}
    private static final List<Post> MARKET=List.of(
        new Post(-16,1,-7,Role.CHARTER,-90),new Post(16,1,-7,Role.TUNER,90),
        new Post(-16,1,7,Role.PORTER,-90),new Post(16,1,7,Role.DAIRY,90),
        new Post(23,1,15,Role.SHELLKEEPER,90));
    private static final List<Post> TERRACES=List.of(
        new Post(-16,1,-7,Role.CHARTER,-90),new Post(16,1,-7,Role.DAIRY,90),
        new Post(-16,1,7,Role.PORTER,-90),new Post(16,1,7,Role.DAIRY,90));
    private static final List<Post> WATCH=List.of(
        new Post(-12,1,-6,Role.WARDEN,-90),new Post(12,1,-6,Role.WARDEN,90),
        new Post(0,1,18,Role.WARDEN,180),new Post(0,4,-20,Role.WARDEN,0),
        new Post(0,-2,-24,Role.KEEPER,0));
    static List<Post> posts(Kind k){return switch(k){case BELL->MARKET;case MILK->TERRACES;case GATE->WATCH;};}
    private BlockPos district=BlockPos.ZERO;
    private Kind kind=Kind.BELL;
    private BlockPos post=BlockPos.ZERO;
    private Lunaryan(EntityType<? extends Lunaryan> type,Level w){
        super(type,w);
        setPersistenceRequired();
    }
    static void register(){
        for(Role role:Role.values()){
            var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(role.id()));
            role.type=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                EntityType.Builder.of(Lunaryan::new,MobCategory.MISC)
                    .sized(role==Role.KEEPER ? 2.3f : .72f,role==Role.KEEPER ? 4.4f : 1.97f)
                    .eyeHeight(role==Role.KEEPER ? 3.31f : 1.32f).noLootTable().clientTrackingRange(6).build(key));
            FabricDefaultAttributeRegistry.register(role.type,Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,role==Role.WARDEN ? 38 : 30)
                .add(Attributes.ATTACK_DAMAGE,5).add(Attributes.FOLLOW_RANGE,14)
                .add(Attributes.MOVEMENT_SPEED,role==Role.WARDEN ? .24 : role==Role.RANCHER || role==Role.SHOREHAND ? .23 : 0));
        }
    }
    public Role role(){
        for(Role role:Role.values())if(getType()==role.type)return role;
        throw new IllegalStateException("Unregistered Lunaryan");
    }
    @Override protected void registerGoals(){
        if(getType()==Role.RANCHER.type){
            goalSelector.addGoal(2,new MilkRounds.Walk(this,()->district));
            goalSelector.addGoal(5,new LookAtPlayerGoal(this,MoonCow.class,5,1f));
        }
        if(getType()==Role.SHOREHAND.type)goalSelector.addGoal(2,new JettyRounds.Walk(this,()->district));
        goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,8,1f));
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
        if(getType()==Role.WARDEN.type){
            goalSelector.addGoal(0,new FloatGoal(this));
            goalSelector.addGoal(1,new MeleeAttackGoal(this,1.05,true));
            goalSelector.addGoal(2,new MoveTowardsRestrictionGoal(this,1));
            goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.8));
            targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true,(e,w)->alert(e)));
        }
    }
    boolean alert(LivingEntity e){
        return e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()
            && p.level()==level() && p.level().getDifficulty()!=Difficulty.PEACEFUL
            && p.blockPosition().closerThan(district,32) && !p.blockPosition().closerThan(district.offset(0,1,4),5)
            && !Quarantine.cleared(p,district);
    }
    @Override protected void customServerAiStep(ServerLevel w){
        if(getTarget()!=null && !alert(getTarget())){setTarget(null);getNavigation().stop();}
        super.customServerAiStep(w);
    }
    @Override public boolean doHurtTarget(ServerLevel w,Entity e){
        return role()==Role.WARDEN && e instanceof LivingEntity living && alert(living) && super.doHurtTarget(w,e);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putLong("District",district.asLong());
        out.putLong("Post",post.asLong());
        out.putString("Guild",kind.name());
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        district=BlockPos.of(in.getLongOr("District",0));
        post=BlockPos.of(in.getLongOr("Post",0));
        kind=switch(in.getStringOr("Guild","")){case "MILK"->Kind.MILK;case "GATE"->Kind.GATE;default->Kind.BELL;};
        if(role()==Role.WARDEN)setHomeTo(post,12);
    }

    // Only check loaded, simulation-active counters near explorers. Merchants
    // are public services. An individual defeated patrol member stays gone.
    static void staff(ServerLevel w,Site site){
        if(!w.hasChunkAt(site.landing()) || !w.getBlockState(site.landing()).is(lift(site.kind())))return;
        if(site.kind()==Kind.MILK){
            MoonCow.herd(w,site);
            staffHand(w,site,Role.RANCHER,site.center().offset(0,1,18));
        }else if(site.kind()==Kind.BELL){
            staffHand(w,site,Role.SHOREHAND,JettyRounds.desk(site.center()));
        }
        int i=0;
        for(var counter:posts(site.kind())){
            int bit=1<<i++;
            boolean guard=counter.role()==Role.WARDEN;
            BlockPos feet=site.center().offset(counter.x(),counter.h(),counter.z());
            if(!w.isPositionEntityTicking(feet) || !w.areEntitiesLoaded(ChunkPos.containing(feet).pack()))continue;
            String watch="patrol/"+site.center().asLong();
            if(guard && (GuildLedger.of(w).flags(watch)&bit)!=0)continue;
            if(!guard && !w.getBlockState(feet.below()).is(COUNTER))continue;
            UUID id=UUID.nameUUIDFromBytes(("jugcraft:district/"+feet.asLong()).getBytes(StandardCharsets.UTF_8));
            var old=w.getEntity(id);
            if(old!=null && (!(old instanceof Lunaryan l) || guard || l.blockPosition().equals(feet)))continue;
            if(!w.isEmptyBlock(feet) || !w.isEmptyBlock(feet.above())
                || !w.getBlockState(feet.below()).isCollisionShapeFullBlock(w,feet.below()))continue;
            var resident=old instanceof Lunaryan l ? l : counter.role().type.create(w,EntitySpawnReason.STRUCTURE);
            if(resident==null)continue;
            resident.district=site.center();resident.kind=site.kind();resident.post=feet;
            resident.snapTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,counter.facing(),0);
            resident.setYBodyRot(counter.facing());resident.setYHeadRot(counter.facing());
            if(guard)resident.setHomeTo(feet,12);
            if(old==null){
                resident.setUUID(id);
                if(w.addFreshEntity(resident) && guard)GuildLedger.of(w).add(watch,bit);
            }
        }
    }
    private static void staffHand(ServerLevel w,Site site,Role role,BlockPos feet){
        var center=site.center();
        if(!w.isPositionEntityTicking(feet) || !w.areEntitiesLoaded(ChunkPos.containing(feet).pack()))return;
        var ledger=GuildLedger.of(w);
        String key=role.name().toLowerCase(Locale.ROOT)+"/"+center.asLong();
        if(ledger.flags(key)!=0)return;
        // A mobile resident can be saved in a different chunk. Record the
        // first successful arrival and never pull them back to the spawn tile.
        UUID id=UUID.nameUUIDFromBytes(("jugcraft:"+key).getBytes(StandardCharsets.UTF_8));
        if(w.getEntity(id)!=null){ledger.add(key,1);return;}
        if(role==Role.RANCHER){
            var marker=center.offset(5,0,18);
            if(!w.hasChunkAt(marker) || !w.getBlockState(marker).is(Milkglass.TILE)
                    || !w.getBlockState(feet.below()).isCollisionShapeFullBlock(w,feet.below()))return;
        }else if(!JettyRounds.staffedPier(w,center))return;
        var hand=role.type.create(w,EntitySpawnReason.STRUCTURE);
        if(hand==null)return;
        hand.district=center;
        hand.kind=site.kind();
        hand.post=feet;
        hand.setUUID(id);
        hand.snapTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,180,0);
        if(w.noCollision(hand) && w.addFreshEntity(hand))ledger.add(key,1);
    }

    @Override public boolean hurtServer(ServerLevel w,net.minecraft.world.damagesource.DamageSource source,float amount){
        return role()==Role.WARDEN && super.hurtServer(w,source,amount);
    }
    @Override public boolean isPushable(){return role()==Role.WARDEN;}
    @Override protected boolean canRide(Entity vehicle){return false;}
    @Override public boolean isPushedByFluid(){return role()==Role.WARDEN;}
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(){
        return net.minecraft.world.level.material.PushReaction.IGNORE_ENTITY;
    }
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}

    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(role()==Role.WARDEN)return InteractionResult.PASS;
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(role()==Role.SHELLKEEPER && !p.isSpectator() && MarketSkiff.landCatch(p,hand))
            return InteractionResult.SUCCESS;
        if(role()==Role.SHOREHAND){
            if(!p.isSpectator())JettyRounds.ask(this,p,district);
            return InteractionResult.SUCCESS;
        }
        if(role()==Role.RANCHER){
            if(!p.isSpectator())MilkRounds.ask(this,p,district);
            return InteractionResult.SUCCESS;
        }
        if(role()==Role.KEEPER){
            GateKeeper.begin(p,district,this,p.isSecondaryUseActive());
            return InteractionResult.SUCCESS;
        }
        if(role()==Role.TUNER && p.getItemInHand(hand).is(Bellmarket.FRAGMENT)){
            Bellmarket.repair(p,district,p.getItemInHand(hand));
            return InteractionResult.SUCCESS;
        }
        Counter counter=new Counter(this,p);
        if(!counter.stillValid(p))return InteractionResult.FAIL;
        say(p,role().id()+(kind==Kind.MILK ? "_farm" : "_market"));
        if(!p.isSecondaryUseActive())counter.openTradingScreen(p,getDisplayName(),1);
        return InteractionResult.SUCCESS;
    }
    static void sell(MerchantOffers stock,ItemLike payment,int price,ItemLike goods,int count){
        stock.add(new MerchantOffer(new ItemCost(payment,price),new ItemStack(goods,count),9999,0,0));
    }
    static MerchantOffers stock(Role role,Kind kind){
        var out=new MerchantOffers();
        switch(role){
            case CHARTER->{
                for(Kind k:Kind.values())sell(out,SELENITE,2,CHARTS[k.ordinal()],1);
                sell(out,Items.PAPER,12,crest(kind),2);
                sell(out,SELENITE,1,LunarTimber.local(kind).sapling,2);
                sell(out,LunarTimber.local(kind).harvest,6,crest(kind),2);
                sell(out,SELENITE,4,GuildDecor.MAP,1);
                sell(out,SELENITE,1,FieldPlates.NOTES,1);
                sell(out,SELENITE,1,Items.PAPER,8);
                sell(out,SELENITE,3,GuildDecor.awning(kind),6);
                for(Kind k:Kind.values())sell(out,SELENITE,8,GuildDecor.window(k),25);
            }
            case PORTER->{
                sell(out,CYLINDER,1,AIR,1);
                sell(out,SELENITE,7,AIR,1);
                sell(out,SELENITE,4,GuildDecor.AIR_RACK,1);
                sell(out,FreightCanteen.BRAID,2,SELENITE,1);
                sell(out,SELENITE,3,Items.BREAD,2);
                sell(out,SELENITE,1,LunarTimber.PEAR.harvest,2);
                if(kind==Kind.BELL){
                    sell(out,SELENITE,1,Items.CHARCOAL,2);
                    sell(out,Items.IRON_INGOT,3,Items.WATER_BUCKET,1);
                    sell(out,SELENITE,3,Items.WATER_BUCKET,1);
                    sell(out,SELENITE,1,Bellmarket.NOTICE,1);
                }
            }
            case TUNER->{
                sell(out,SELENITE,3,CHIME,1);
                for(var door:Bellmarket.DOORS)sell(out,SELENITE,2,door,1);
                sell(out,Items.AMETHYST_SHARD,4,LunarChoir.LIGHT,4);
                sell(out,SELENITE,1,LunarChoir.LIGHT,4);
                sell(out,SELENITE,1,crest(Kind.BELL),2);
            }
            case SHELLKEEPER->{
                sell(out,SELENITE,6,MarketSkiff.ITEM,1);
                sell(out,SELENITE,1,Bellwater.MUSSEL,2);
                sell(out,SELENITE,2,Bellwater.TRAY,1);
                for(var order:MarketSkiff.orders())sell(out,order.goods(),order.count(),SELENITE,1);
            }
            case DAIRY->{
                sell(out,SELENITE,1,MoonDairy.CAP,2);
                sell(out,SELENITE,2,MoonDairy.FRESH,1);
                sell(out,MoonDairy.AGED,1,crest(Kind.MILK),4);
                if(kind==Kind.MILK){
                    sell(out,SELENITE,2,Milkglass.BED,1);
                    sell(out,SELENITE,6,OrchardApiary.HIVE,1);
                    sell(out,OrchardApiary.TART,1,Milkglass.TILE,16);
                    sell(out,OrchardApiary.HONEY,3,OrchardApiary.RACK,2);
                    sell(out,SELENITE,2,Milkglass.CULTURE,1);
                    sell(out,SELENITE,2,Milkglass.TIN,1);
                    sell(out,SELENITE,2,CheeseFair.BOARD,1);
                    sell(out,SELENITE,8,Milkglass.CARRIER,1);
                    sell(out,MoonDairy.CREAM,1,FarmLetters.ORCHARD,1);
                    sell(out,MoonDairy.SWISS_WHEEL,1,Milkglass.TILE,32);
                    sell(out,MoonDairy.BLUE_WHEEL,1,Milkglass.PLUSH,1);
                }
                if(kind==Kind.BELL){
                    sell(out,MoonDairy.ROSE_WHEEL,1,SELENITE,6);
                    sell(out,SELENITE,1,Bellwater.MUSSEL,2);
                    sell(out,SELENITE,2,Bellwater.TRAY,1);
                    sell(out,Bellwater.CHOWDER,2,SELENITE,1);
                }
            }
            default->{}
        }
        return out;
    }

    // MerchantMenu expects an Entity for the shift-click sound. Each session
    // gets its own unspawned marker and offers, including on a busy server.
    static final class Counter extends Marker implements Merchant {
        private final java.util.function.Predicate<ServerPlayer> valid;
        private final java.util.function.Consumer<MerchantOffer> sold;
        private final MerchantOffers offers;
        private final ServerPlayer owner;
        private @Nullable Player customer;
        Counter(Lunaryan trader,ServerPlayer p){
            this(p,trader.position(),stock(trader.role(),trader.kind),
                user->trader.isAlive() && user.level()==trader.level() && user.distanceToSqr(trader)<=36,offer->{});
        }
        Counter(ServerPlayer p,net.minecraft.world.phys.Vec3 pos,MerchantOffers stock,
                java.util.function.Predicate<ServerPlayer> valid,java.util.function.Consumer<MerchantOffer> sold){
            super(EntityTypes.MARKER,p.level());
            setPos(pos);
            owner=p;customer=p;offers=stock;this.valid=valid;this.sold=sold;
        }
        @Override public boolean stillValid(Player p){
            return p==owner && p==customer && !p.isSpectator() && p.isAlive() && valid.test(owner);
        }
        @Override public void setTradingPlayer(@Nullable Player player){customer=player;}
        @Override public @Nullable Player getTradingPlayer(){return customer;}
        @Override public MerchantOffers getOffers(){return offers;}
        @Override public void overrideOffers(MerchantOffers ignored){}
        @Override public void notifyTrade(MerchantOffer offer){offer.increaseUses();sold.accept(offer);}
        @Override public void notifyTradeUpdated(ItemStack stack){}
        @Override public int getVillagerXp(){return 0;}
        @Override public void overrideXp(int xp){}
        @Override public boolean showProgressBar(){return false;}
        @Override public SoundEvent getNotifyTradeSound(){return SoundEvents.NOTE_BLOCK_CHIME.value();}
        @Override public boolean isClientSide(){return false;}
    }
}
