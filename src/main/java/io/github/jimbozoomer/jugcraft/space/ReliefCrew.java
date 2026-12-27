package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** Three stations and one sheltered moon calf per Bellmarket relief ship. */
public final class ReliefCrew {
    public static EntityType<Pleiadian> TYPE;
    public static EntityType<Patient> CALF;
    private static final int STALL=3, ALL=15, REST_SECONDS=180;

    public static void register(){
        var crew=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("pleiadian"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,crew,EntityType.Builder.of(Pleiadian::new,MobCategory.MISC)
                .sized(.73f,2.4f).eyeHeight(2.12f).clientTrackingRange(6).noLootTable().build(crew));
        FabricDefaultAttributeRegistry.register(TYPE,Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,30).add(Attributes.MOVEMENT_SPEED,0));
        var calf=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("relief_calf"));
        CALF=Registry.register(BuiltInRegistries.ENTITY_TYPE,calf,EntityType.Builder.of(Patient::new,MobCategory.MISC)
                .sized(1.15f,1.38f).eyeHeight(1.18f).clientTrackingRange(6).noLootTable().build(calf));
        FabricDefaultAttributeRegistry.register(CALF,Patient.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH,28).add(Attributes.MOVEMENT_SPEED,0));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%40!=0)return;
            var moon=server.getLevel(Spaceflight.MOON);
            if(moon==null || moon.players().isEmpty())return;
            var seen=new HashSet<BlockPos>();
            for(var p:moon.players()){
                var at=p.blockPosition();
                if(!p.isAlive() || p.isSpectator() || Authority.isStandIn(p) || Math.abs(at.getY()-ReliefPlan.DECK)>24)continue;
                for(int spacing=2;spacing<=6;spacing++){
                    var site=new LunarDistricts(1,true,spacing).nearby(moon.getSeed(),at.west(ReliefPlan.EAST));
                    if(site.kind()!=LunarDistricts.Kind.BELL)continue;
                    var c=ReliefPlan.center(site);
                    if(c.closerThan(at,36) && seen.add(c))staff(moon,c);
                }
            }
        });
    }

    /** The original helm identifies a real ship even if district spacing has
     * changed. The underground market need not be loaded or visited first. */
    public static boolean authentic(ServerLevel w,BlockPos c){
        if(!w.dimension().equals(Spaceflight.MOON) || c.getY()!=ReliefPlan.DECK)return false;
        var helm=ReliefPlan.worker(c,Pleiadian.PILOT).below();
        if(!w.hasChunkAt(helm) || !w.getBlockState(helm).is(Relief.HELM))return false;
        for(int spacing=2;spacing<=6;spacing++){
            var site=new LunarDistricts(1,true,spacing).nearby(w.getSeed(),c.west(ReliefPlan.EAST));
            if(site.kind()==LunarDistricts.Kind.BELL && ReliefPlan.center(site).equals(c))return true;
        }
        return false;
    }
    private static String key(BlockPos c){return "relief_crew/"+c.asLong();}
    private static UUID id(BlockPos c,int slot){
        return UUID.nameUUIDFromBytes(("jugcraft:"+key(c)+"/"+slot).getBytes(StandardCharsets.UTF_8));
    }

    /** Blocked and unloaded berths can finish independently. A missing resident
     * from a completed berth cannot cause another copy to be issued. */
    public static void staff(ServerLevel w,BlockPos c){
        var ledger=GuildLedger.of(w);
        String key=key(c);
        if(ledger.flags(key)==ALL || !authentic(w,c))return;
        for(int i=0;i<=STALL;i++){
            int bit=1<<i;
            if((ledger.flags(key)&bit)!=0)continue;
            var feet=i==STALL?ReliefPlan.calf(c):ReliefPlan.worker(c,i);
            if(!w.isPositionEntityTicking(feet) || !w.areEntitiesLoaded(ChunkPos.containing(feet).pack())
                    || !w.hasChunksAt(feet.offset(-1,0,-1),feet.offset(1,0,1)))continue;
            var floor=switch(i){
                case Pleiadian.PILOT -> Relief.HELM;
                case STALL -> LunarMaterials.HONEY;
                default -> Relief.PEARL;
            };
            if(!w.getBlockState(feet.below()).is(floor))continue;
            var uuid=id(c,i);
            if(w.getEntity(uuid)!=null){ledger.add(key,bit);continue;}
            Mob mob=(i==STALL?CALF:TYPE).create(w,EntitySpawnReason.STRUCTURE);
            if(mob==null)continue;
            if(mob instanceof Pleiadian worker)worker.assign(c,i);
            mob.setUUID(uuid);
            float yaw=i==STALL?-90:ReliefPlan.facing(i);
            mob.snapTo(Vec3.atBottomCenterOf(feet),yaw,0);
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            var box=mob.getBoundingBox();
            if(w.getWorldBorder().isWithinBounds(box) && w.noCollision(mob,box) && !w.containsAnyLiquid(box)
                    && w.getEntities(mob,box,e->e instanceof LivingEntity && !e.isSpectator()).isEmpty()
                    && w.addFreshEntity(mob))ledger.add(key,bit);
        }
    }

    static boolean onDuty(ServerLevel w,Pleiadian worker){
        var c=worker.ship();
        int role=worker.role();
        return worker.blockPosition().equals(ReliefPlan.worker(c,role)) && authentic(w,c)
                && w.getEntity(id(c,role))==worker && (GuildLedger.of(w).flags(key(c)) & 1<<role)!=0;
    }
    public static Patient patient(ServerLevel w,BlockPos c){
        return authentic(w,c) && w.getEntity(id(c,STALL)) instanceof Patient calf && calf.isAlive()
                && calf.blockPosition().equals(ReliefPlan.calf(c))?calf:null;
    }

    /** Overworld game time in the Moon's saved ledger. Treating a cut must
     * not use up a later emergency refill, or another visitor's turn. */
    static void aid(ServerPlayer p){
        var pack=p.getItemBySlot(EquipmentSlot.CHEST);
        int air=Suit.air(pack);
        boolean low=Suit.sealed(p) && air<=60;
        float health=p.getHealth();
        boolean hurt=health<p.getMaxHealth();
        if(!low && !hurt)return;
        var ledger=GuildLedger.of(p.level());
        int now=(int)(p.level().getServer().overworld().getGameTime()/20);
        String care="relief_health/"+p.getUUID(),oxygen="relief_air/"+p.getUUID();
        int nextCare=ledger.flags(care),nextAir=ledger.flags(oxygen);
        if(hurt && nextCare<=now){
            p.heal(6f);
            if(p.getHealth()>health)ledger.set(care,now+REST_SECONDS);
        }
        if(low && nextAir<=now){
            Suit.charge(pack,air+120);
            ledger.set(oxygen,now+REST_SECONDS);
        }
        float hearts=(p.getHealth()-health)/2;
        int seconds=Suit.air(pack)-air;
        if(hearts>0 || seconds>0){
            ReliefJobs.say(p,"aid",hearts,seconds);
        }else{
            int next=Math.min(hurt?nextCare:Integer.MAX_VALUE,low?nextAir:Integer.MAX_VALUE);
            if(next>now)ReliefJobs.say(p,"wait",next-now);
        }
    }

    /** A rescued calf stays under observation. The regular breeding herd and
     * its portable calves keep their normal behavior. */
    public static final class Patient extends MoonCow {
        private Patient(EntityType<? extends Patient> type,Level level){
            super(type,level);
            setBaby(true);
            setAgeLocked(true);
            setPermanentlyInvulnerable(true);
            setNoGravity(true);
            setHealth(16);
        }
        @Override protected void registerGoals(){
            goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,4,1f));
            goalSelector.addGoal(2,new LookAtPlayerGoal(this,Pleiadian.class,5,1f));
        }
        @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 hit){return InteractionResult.SUCCESS;}
        @Override public boolean isFood(ItemStack stack){return false;}
        @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){return false;}
        @Override public boolean canBeAffected(MobEffectInstance effect){return false;}
        @Override public boolean canUsePortal(boolean passenger){return false;}
        @Override public boolean canBeLeashed(){return false;}
        @Override protected boolean canRide(Entity vehicle){return false;}
        @Override public boolean isPushable(){return false;}
        @Override protected void doPush(Entity e){}
        @Override public boolean isPushedByFluid(){return false;}
        @Override public PushReaction getPistonPushReaction(){return PushReaction.IGNORE_ENTITY;}
        @Override public void travel(Vec3 input){setDeltaMovement(Vec3.ZERO);}
    }

    private ReliefCrew(){}
}
