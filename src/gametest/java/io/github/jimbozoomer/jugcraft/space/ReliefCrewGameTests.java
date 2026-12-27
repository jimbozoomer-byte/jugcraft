package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Pleiadian.*;
import static io.github.jimbozoomer.jugcraft.space.ReliefPlan.worker;

public final class ReliefCrewGameTests {
    // The embedded client never sends a stream of view updates. Pin one ring of
    // entity-ticking cabin chunks during the test. An early failure also releases
    // these non-persistent tickets within 40 ticks, unlike permanent force loads.
    private static final int RADIUS=3;
    static void release(ServerLevel w,BlockPos c){
        w.getChunkSource().removeTicketWithRadius(TicketType.ENDER_PEARL,ChunkPos.containing(c),RADIUS);
    }
    static BlockPos ship(GameTestHelper h,ServerLevel w,int row){
        var site=LunarDistricts.of(w).site(w.getSeed(),4,row);
        var c=ReliefPlan.center(site);
        var center=ChunkPos.containing(c);
        w.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL,center,RADIUS);
        h.onEachTick(()->{
            if(h.getTick()%20==0)w.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL,center,RADIUS);
        });
        w.getChunkAt(worker(c,PILOT));
        h.assertTrue(ReliefCrew.authentic(w,c),"The real helm at "+c+" marks a generated relief ship");
        return c;
    }
    static void visit(ServerPlayer p,ServerLevel w,BlockPos at){
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),90,0,true);
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Spaceflight.HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Spaceflight.PACK));
        p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Spaceflight.LEGS));
        p.setItemSlot(EquipmentSlot.FEET,new ItemStack(Spaceflight.BOOTS));
        Suit.charge(pack(p),300);
    }
    private static ItemStack pack(ServerPlayer p){return p.getItemBySlot(EquipmentSlot.CHEST);}
    static void ready(GameTestHelper h,ServerLevel w,BlockPos c){
        for(var pos:new BlockPos[]{worker(c,PILOT),worker(c,MEDIC),worker(c,GARDENER),ReliefPlan.calf(c)})
            h.assertTrue(w.isPositionEntityTicking(pos) && w.areEntitiesLoaded(ChunkPos.containing(pos).pack()),
                    "Waiting for occupied deck at "+pos);
    }
    static Pleiadian crew(GameTestHelper h,ServerLevel w,BlockPos c,int role){
        var staff=w.getEntitiesOfClass(Pleiadian.class,new AABB(worker(c,role)));
        h.assertTrue(staff.size()==1 && staff.getFirst().role()==role && ReliefCrew.onDuty(w,staff.getFirst()),
                "Exactly one worker at station "+role);
        return staff.getFirst();
    }
    private static <T extends Entity> T reload(ServerLevel w,T actor,EntityType<T> type){
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
        actor.saveWithoutId(out);
        var copy=type.create(w,EntitySpawnReason.LOAD);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),out.buildResult()));
        return copy;
    }

    @GameTest(maxTicks=320)
    public void reliefStationsOpenIndividuallyAndKeepTheirPatients(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=ship(h,w,4);
        var p=TestPlayers.survivor(h);
        var helm=worker(c,PILOT).below();
        var garden=worker(c,GARDENER);
        var marker=w.getBlockState(helm);
        w.setBlockAndUpdate(helm,Blocks.AIR.defaultBlockState());
        visit(p,w,c.above());
        h.startSequence().thenWaitUntil(()->ready(h,w,c)).thenExecute(()->{
            try{
                ReliefCrew.staff(w,c);
                h.assertTrue(w.getEntitiesOfClass(Pleiadian.class,new AABB(c).inflate(16)).isEmpty(),
                        "No residents appear in old terrain without a helm");
            }finally{w.setBlockAndUpdate(helm,marker);}
            var previous=w.getBlockState(garden);
            try {
                w.setBlockAndUpdate(garden,Blocks.STONE.defaultBlockState());
                ReliefCrew.staff(w,c);
                crew(h,w,c,PILOT);
                crew(h,w,c,MEDIC);
                h.assertTrue(w.getEntitiesOfClass(Pleiadian.class,new AABB(garden)).isEmpty(),
                        "A blocked nursery keeps only its own assignment pending");
            }finally{w.setBlockAndUpdate(garden,previous);}
            ReliefCrew.staff(w,c);
            ReliefCrew.staff(w,c);
            for(int role=PILOT;role<=GARDENER;role++){
                var person=crew(h,w,c,role);
                var copy=reload(w,person,ReliefCrew.TYPE);
                h.assertTrue(copy.ship().equals(c) && copy.role()==role && copy.isPersistenceRequired()
                        && !ReliefCrew.onDuty(w,copy),"A save keeps the assignment without authorizing a second worker");
                h.assertTrue(!person.hurtServer(w,p.damageSources().playerAttack(p),50)
                        && !person.doHurtTarget(w,p) && !person.canBeLeashed(),"Civilian workers cannot join combat or be led away");
            }
            var patient=ReliefCrew.patient(w,c);
            h.assertTrue(patient!=null && patient.isBaby() && patient.getHealth()<patient.getMaxHealth(),"An injured calf in the bay");
            var kept=reload(w,patient,ReliefCrew.CALF);
            h.assertTrue(kept.isBaby() && kept.isAgeLocked() && !kept.canBeLeashed()
                    && !kept.hurtServer(w,p.damageSources().playerAttack(p),40),"Saved patient stays a protected calf");
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Milkglass.CLOVER));
            patient.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(p.getMainHandItem().is(Milkglass.CLOVER) && !patient.isInLove(),"The patient cannot be bred");
            crew(h,w,c,GARDENER).discard();
            ReliefCrew.staff(w,c);
            h.assertTrue(w.getEntitiesOfClass(Pleiadian.class,new AABB(garden)).isEmpty(),"An emptied post never restocks");
            p.snapTo(Vec3.atBottomCenterOf(worker(c,MEDIC).east(2)),90,0);
        }).thenExecuteAfter(19,()->h.assertTrue(crew(h,w,c,MEDIC).greeting(0)>.85f,
                "The medic raises an open hand on approach"))
          .thenExecuteAfter(34,()->h.assertTrue(crew(h,w,c,MEDIC).greeting(0)==0,
                "The greeting ends even when a visitor stays")).thenExecute(()->release(w,c)).thenSucceed();
    }

    private static void ask(Pleiadian medic,ServerPlayer p){
        medic.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
    }
    @GameTest(maxTicks=320)
    public void reliefCareIsPersonalAndSurvivesLogout(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=ship(h,w,6);
        var p=TestPlayers.survivor(h);
        visit(p,w,c.above());
        var bedside=worker(c,MEDIC).east(2);
        h.startSequence().thenWaitUntil(()->ready(h,w,c)).thenExecute(()->{
            ReliefCrew.staff(w,c);
            var medic=crew(h,w,c,MEDIC);
            p.setHealth(10);
            var original=pack(p);
            Suit.charge(original,0);
            ask(medic,p);
            h.assertTrue(p.getHealth()==10 && Suit.air(original)==0,"No treatment from across the ship");
            p.snapTo(Vec3.atBottomCenterOf(bedside),90,0);
            medic.interact(p,InteractionHand.OFF_HAND,Vec3.ZERO);
            h.assertTrue(p.getHealth()==10 && Suit.air(original)==0,"No duplicate off-hand interaction");
            var helm=worker(c,PILOT).below();
            var marker=w.getBlockState(helm);
            try{
                w.setBlockAndUpdate(helm,Blocks.AIR.defaultBlockState());
                ask(medic,p);
                h.assertTrue(p.getHealth()==10 && Suit.air(original)==0,"Only a ship with its true helm may dispense aid");
            }finally{w.setBlockAndUpdate(helm,marker);}
            ask(medic,p);
            h.assertTrue(p.getHealth()==16 && pack(p)==original && Suit.air(original)==120,
                    "A stranger receives three hearts and two minutes in the same worn pack");
            var id=p.getUUID();
            TestPlayers.leave(p);
            var back=TestPlayers.again(h,id);
            visit(back,w,bedside);
            back.setHealth(8);
            Suit.charge(pack(back),5);
            ask(medic,back);
            h.assertTrue(back.getHealth()==8 && Suit.air(pack(back))==5,"Relogging cannot reset either reserve");

            var q=TestPlayers.survivor(h);
            visit(q,w,bedside);
            q.setHealth(18);
            Suit.charge(pack(q),60);
            q.setGameMode(GameType.SPECTATOR);
            ask(medic,q);
            h.assertTrue(q.getHealth()==18 && Suit.air(pack(q))==60,"Spectators cannot claim aid");
            q.setGameMode(GameType.SURVIVAL);
            q.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
            ask(medic,q);
            h.assertTrue(q.getHealth()==20 && Suit.air(pack(q))==60,"A second visitor is treated, but the suit must be sealed");
            q.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Spaceflight.HELMET));
            q.setHealth(10);
            Suit.charge(pack(q),61);
            ask(medic,q);
            h.assertTrue(q.getHealth()==10 && Suit.air(pack(q))==61,"No repeated heal or early air top-up");
            Suit.charge(pack(q),60);
            ask(medic,q);
            h.assertTrue(q.getHealth()==10 && Suit.air(pack(q))==180,"Medical cooldown leaves emergency air available");
        }).thenExecute(()->release(w,c)).thenSucceed();
    }
}
