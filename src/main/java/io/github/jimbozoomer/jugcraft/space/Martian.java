package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.syncher.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.Lunaryan.sell;

/** Each visitor gets a separate vanilla trade session. Water is rechecked on
 * collection so a drained quay cannot keep selling through an old menu. */
public final class Martian extends PathfinderMob {
    public static EntityType<Martian> SURVEYOR,GROWER,PILOT,GLAZIER;
    private static final EntityDataAccessor<Boolean> POLING=SynchedEntityData.defineId(Martian.class,EntityDataSerializers.BOOLEAN);
    private final SurveyRun run;
    private BlockPos plaza=BlockPos.ZERO;

    private Martian(EntityType<? extends Martian> type,Level w){
        super(type,w);
        setPersistenceRequired();
        run=type==PILOT ? new SurveyRun() : null;
        if(run!=null)setNoGravity(true);
    }
    private static EntityType<Martian> create(String name){
        boolean pilot=name.equals("martian_pilot");
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        var type=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                EntityType.Builder.of(Martian::new,MobCategory.MISC).sized(pilot ? .96f : .74f,pilot ? 2.88f : 2.56f)
                        .eyeHeight(pilot ? 2.42f : 2.13f).noLootTable().clientTrackingRange(7).build(key));
        FabricDefaultAttributeRegistry.register(type,Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,30).add(Attributes.MOVEMENT_SPEED,0));
        return type;
    }
    static void register(){
        SURVEYOR=create("martian_surveyor");
        GROWER=create("martian_grower");
        PILOT=create("martian_pilot");
        GLAZIER=create("martian_glazier");
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%60!=0)return;
            var w=server.getLevel(Spaceflight.MARS);
            if(w==null || w.players().isEmpty())return;
            var grid=CanalSites.of(w);
            if(!grid.enabled())return;
            Set<BlockPos> visited=new HashSet<>();
            for(var p:w.players()){
                var c=grid.nearest(w.getSeed(),p.blockPosition());
                if(c.closerThan(p.blockPosition(),96) && visited.add(c))staff(w,c);
                var cut=GlassCut.nearest(grid,p.blockPosition());
                if(cut.closerThan(p.blockPosition(),96) && visited.add(cut) && !PortHistory.predatesSite(w,cut)){
                    postTrader(w,cut,GlassCut.shop(cut),GLAZIER,0);
                    Sailback.herd(w,cut);
                }
            }
        });
    }
    static BlockPos post(BlockPos c,boolean grower){return grower ? c.offset(12,1,13) : c.offset(-17,1,-1);}
    static UUID id(BlockPos feet){
        return UUID.nameUUIDFromBytes(("jugcraft:canal/"+feet.asLong()).getBytes(StandardCharsets.UTF_8));
    }
    static void staff(ServerLevel w,BlockPos c){
        CanalChicken.flock(w,c);
        SurveyRun.staff(w,c);
        postTrader(w,c,post(c,false),SURVEYOR,-90);
        postTrader(w,c,post(c,true),GROWER,90);
    }
    static void postTrader(ServerLevel w,BlockPos c,BlockPos feet,EntityType<Martian> kind,float yaw){
        if(!w.isPositionEntityTicking(feet) || !w.areEntitiesLoaded(ChunkPos.containing(feet).pack())
                || !w.getBlockState(feet.below()).is(SUN))return;
        UUID key=id(feet);
        var old=w.getEntity(key);
        if(old!=null && (old.getType()!=kind || old.blockPosition().equals(feet)))return;
        if(!w.isEmptyBlock(feet) || !w.isEmptyBlock(feet.above()) || !w.isEmptyBlock(feet.above(2)))return;
        var trader=old instanceof Martian m ? m : kind.create(w,EntitySpawnReason.STRUCTURE);
        if(trader==null)return;
        trader.plaza=c;
        trader.snapTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,yaw,0);
        trader.setYHeadRot(yaw);
        trader.setYBodyRot(yaw);
        if(old==null){
            trader.setUUID(key);
            w.addFreshEntity(trader);
        }
    }
    void chartHome(BlockPos c){plaza=c;}
    private float stroke,previousStroke;
    public float stroke(float partial){return previousStroke+(stroke-previousStroke)*partial;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder data){
        super.defineSynchedData(data);
        data.define(POLING,false);
    }
    @Override public void travel(Vec3 input){
        if(run==null)super.travel(input);
        else setDeltaMovement(Vec3.ZERO);
    }
    @Override public void tick(){
        super.tick();
        if(run==null)return;
        if(level() instanceof ServerLevel w)entityData.set(POLING,!isNoAi() && run.advance(w,this,plaza));
        else{
            previousStroke=stroke;
            stroke=Math.clamp(stroke+(entityData.get(POLING) ? .1f : -.1f),0,1);
        }
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,8,1f));
        goalSelector.addGoal(2,new RandomLookAroundGoal(this));
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putLong("CanalPlaza",plaza.asLong());
        if(run!=null)run.save(out);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        plaza=BlockPos.of(in.getLongOr("CanalPlaza",0));
        if(run!=null)run.load(in);
    }
    @Override public boolean hurtServer(ServerLevel w,net.minecraft.world.damagesource.DamageSource source,float amount){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected boolean canRide(Entity vehicle){return false;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(){
        return net.minecraft.world.level.material.PushReaction.IGNORE_ENTITY;
    }
    @Override public boolean canBeLeashed(){return false;}
    static boolean open(ServerLevel w,BlockPos c){
        // Both ends need water. A decorative handle on a disconnected gate is insufficient.
        for(int z=6;z<=30;z++){
            var at=c.offset(0,-1,z);
            if(!w.hasChunkAt(at))return false;
            var state=w.getBlockState(at);
            if(!state.is(z==6 ? GATE : CHANNEL) || !state.getValue(WET))return false;
        }
        return true;
    }
    static MerchantOffers stock(boolean grower){
        var out=new MerchantOffers();
        if(grower){
            sell(out,OCHRE,8,CACTUS,1);
            sell(out,OCHRE,8,REED,1);
            sell(out,FIG,2,CHANNEL,8);
            sell(out,GRAIN,4,GATE,1);
            sell(out,GRAIN,2,FarmLetters.QUAY,1);
            sell(out,FIG,4,CanalChicken.EGG,1);
            sell(out,LOAF,1,STRIPE,6);
            sell(out,LOAF,1,INDIGO,6);
            sell(out,FIG,3,MirrorBasin.POD,1);
            sell(out,GRAIN,2,MirrorBasin.BASIN,1);
            sell(out,MirrorBasin.FRUIT,2,LAMP,8);
        }else{
            sell(out,OCHRE,12,WAVE,8);
            sell(out,FIG,2,SUN,6);
            sell(out,GRAIN,2,LOTUS,6);
            sell(out,LOAF,1,LAMP,4);
            sell(out,OCHRE,8,TideArchive.TABLET,1);
            sell(out,OCHRE,8,TideArchive.DIAL,1);
            TempleCraft.replacements(out);
            sell(out,LOAF,1,TideArchive.SEAL,1);
            sell(out,LOAF,1,TideArchive.RECORD,1);
            sell(out,GRAIN,1,GlassCut.CHART,1);
            sell(out,MirrorBasin.FRUIT,2,WillowPost.SKY,2);
        }
        return out;
    }
    private boolean available(ServerPlayer p){
        return isAlive() && p.level()==level() && p.distanceToSqr(this)<=36
                && (getType()==GLAZIER ? level().getBlockState(GlassCut.shop(plaza).below()).is(SUN)
                        : getType()==GROWER || open(p.level(),plaza));
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            if(run!=null){run.visit(p,this,plaza);return InteractionResult.SUCCESS;}
            if(getType()==GLAZIER){
                if(available(p)){
                    tell(p,p.isSecondaryUseActive() ? "glass_history" : "glazier");
                    if(!p.isSecondaryUseActive())new Lunaryan.Counter(p,position(),MarketPrize.shop(p),this::available,offer->{})
                            .openTradingScreen(p,getDisplayName(),1);
                }
                return InteractionResult.SUCCESS;
            }
            boolean grower=getType()==GROWER;
            if(RiverWork.visit(p,plaza,grower,hand))return InteractionResult.SUCCESS;
            if(!available(p)){if(!grower)tell(p,"dry_quay",plaza.getX(),plaza.getZ()+6);}
            else {
                tell(p,p.isSecondaryUseActive() ? (grower ? "field_history" : "survey_history")
                        : (grower ? "grower" : "surveyor"));
                if(!p.isSecondaryUseActive()){
                    var offers=stock(grower);
                    if(!grower && GuildLedger.of(p.level()).flags(TideArchive.visit(p,plaza))!=0)
                        for(var tile:TideArchive.MURAL)sell(offers,FIG,2,tile,1);
                    var counter=new Lunaryan.Counter(p,position(),offers,this::available,offer->{});
                    counter.openTradingScreen(p,getDisplayName(),1);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
}
