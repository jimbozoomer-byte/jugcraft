package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.DracoJailer.*;

/** Exercise the real ramp and advance the guard while the mock clients stand still.
 * Separate Bellmarket sites keep these trials independent of the convoy route reviews. */
public final class DracoJailerGameTests {
    private static BlockPos deck(GameTestHelper h,ServerLevel w,int row){
        var site=LunarDistricts.of(w).site(w.getSeed(),8,row);
        var port=ReliefPlan.center(site).south(48);
        var c=port.south(25);
        for(int x:new int[]{-7,7})for(int z:new int[]{-7,7})w.getChunkAt(c.offset(x,0,z));
        w.getChunkAt(port);
        w.setBlockAndUpdate(port,Convoy.PORT.defaultBlockState());
        w.setBlockAndUpdate(c.north(9),Convoy.RAMP.defaultBlockState());
        w.setBlockAndUpdate(c,Convoy.CELL.defaultBlockState());
        w.setBlockAndUpdate(c.south(8).above(),Convoy.HOLD.defaultBlockState());
        for(int z=1;z<=6;z++)for(int x=0;x<=3;x++){
            var floor=c.north(z).east(x);
            if(w.isEmptyBlock(floor))w.setBlockAndUpdate(floor,Convoy.GRATE.defaultBlockState());
        }
        h.assertTrue(Convoy.real(w,port),"A staged deck at a real lunar berth");
        return c;
    }
    private static ServerPlayer visitor(GameTestHelper h,ServerLevel w,BlockPos c){
        var p=TestPlayers.survivor(h);
        ReliefCrewGameTests.visit(p,w,c.north(9).above());
        p.setInvulnerableTime(0);
        p.damageCooldownTime=0;
        return p;
    }
    private static void stand(ServerPlayer p,BlockPos floor){
        p.snapTo(Vec3.atBottomCenterOf(floor.above()));
        p.setDeltaMovement(Vec3.ZERO);
    }
    private static DracoJailer begin(GameTestHelper h,ServerPlayer p,BlockPos c){
        // New players can arrive holding a guide. Vanilla sends sneak-use to a held item first.
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.setShiftKeyDown(true);
        try{ChoirGameTests.use(p,c.north(9));}
        finally{p.setShiftKeyDown(false);}
        var guards=p.level().getEntitiesOfClass(DracoJailer.class,new AABB(c.above()));
        h.assertTrue(guards.size()==1,"One challenge at the ramp summons one guard");
        return guards.getFirst();
    }
    private static void ticks(DracoJailer guard,int count){
        for(int i=0;i<count;i++)guard.tick();
    }
    private static boolean hit(DracoJailer guard,ServerPlayer p,float amount){
        return guard.hurtServer(p.level(),p.damageSources().playerAttack(p),amount);
    }

    @GameTest public void rampConsentAndAbandonedAttempts(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=deck(h,w,14);
        var p=visitor(h,w,c);
        var port=c.north(25);
        var ramp=c.north(9);
        challenge(p,c);
        Convoy.trace(p,port);
        ChoirGameTests.use(p,ramp);
        stand(p,c.north(2));
        challenge(p,c);
        stand(p,ramp);
        p.setGameMode(GameType.CREATIVE);
        challenge(p,c);
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(w.getEntitiesOfClass(DracoJailer.class,new AABB(c.above())).isEmpty(),
                "No guard for a missing lead, ordinary use, a distant request or a creative visitor");
        var guard=begin(h,p,c);
        try{
            float max=guard.getMaxHealth();
            challenge(p,c);
            ticks(guard,APPROACH-1);
            h.assertTrue(guard.isAlive() && guard.getMaxHealth()==max && !hit(guard,p,1000),
                    "Repeated signup leaves time to enter and no attacks from the ramp");
            guard.tick();
            h.assertTrue(guard.isRemoved() && !Convoy.cleared(p,port),"Waiting at the ramp eventually resets the attempt");
        }finally{guard.discard();}
        guard=begin(h,p,c);
        try{
            stand(p,c.north(5));
            ticks(guard,10);
            stand(p,ramp);
            guard.tick();
            h.assertTrue(guard.isRemoved() && !Convoy.cleared(p,port),"Leaving during a warning cancels the fight");
        }finally{guard.discard();}

        guard=begin(h,p,c);
        var wall=c.north(2).above();
        var before=w.getBlockState(wall);
        try{
            stand(p,c.north(5));
            ticks(guard,1+WINDUP);
            w.setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
            ticks(guard,IMPACT-WINDUP);
            h.assertTrue(w.getBlockState(wall).is(Blocks.STONE) && guard.getZ()>wall.getZ()+1 && p.getHealth()==p.getMaxHealth(),
                    "A new obstruction cancels the charge and stays in place");
            w.setBlockAndUpdate(wall,before);
            w.removeBlock(ramp,false);
            h.assertTrue(!hit(guard,p,1000),"A missing ramp invalidates the killing blow immediately");
            guard.tick();
            h.assertTrue(guard.isRemoved() && !Convoy.cleared(p,port),"No award from a damaged barge");
        }finally{
            w.setBlockAndUpdate(wall,before);
            w.setBlockAndUpdate(ramp,Convoy.RAMP.defaultBlockState());
            guard.discard();
        }
        stand(p,ramp);
        guard=begin(h,p,c);
        h.assertTrue(!TYPE.canSerialize() && !TYPE.canSummon() && !guard.canBeLeashed(),"A fight cannot be saved, summoned or led away");
        guard.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        guard=begin(h,p,c);
        try{
            TestPlayers.leave(p);
            guard.tick();
            h.assertTrue(guard.isRemoved() && !Convoy.cleared(p,port),"Logout also ends a deserted retry");
        }finally{guard.discard();}
        h.succeed();
    }

    @GameTest public void sidestepTheMarkedCircleAndStrikeDuringRecovery(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=deck(h,w,16);
        var p=visitor(h,w,c);
        var guest=visitor(h,w,c);
        var port=c.north(25);
        Convoy.trace(p,port);
        Convoy.trace(guest,port);
        var guard=begin(h,p,c);
        try{
            stand(p,c.north(5));
            stand(guest,c.north(5));
            ticks(guard,1+WINDUP);
            h.assertTrue(guard.windup(0)==1 && guard.swing(0)==0 && guard.blockPosition().equals(c.above())
                    && !hit(guard,p,1000),"Club stays raised and armor closed before the charge");
            stand(p,c.north(5).east(3));
            ticks(guard,IMPACT-WINDUP);
            h.assertTrue(guard.swing(0)==1 && guard.windup(0)==0 && guard.getZ()<c.getZ()-3
                    && p.getHealth()==p.getMaxHealth(),"Moving three blocks evades a charge locked to the original mark");
            h.assertTrue(!guard.doHurtTarget(w,guest) && guest.getHealth()==guest.getMaxHealth()
                    && !hit(guard,guest,1000) && !guard.hurtServer(w,w.damageSources().generic(),1000),
                    "A visitor on the mark is safe and cannot help, and environmental damage does nothing");
            for(int round=0;round<2;round++){
                if(round==1){
                    ticks(guard,RECOVERY-40+IMPACT-1);
                    h.assertTrue(p.getHealth()==p.getMaxHealth(),"No early contact damage");
                    guard.tick();
                    h.assertTrue(p.getHealth()<p.getMaxHealth() && p.getDeltaMovement().equals(Vec3.ZERO),
                            "Standing in the circle takes one hit without throwing the traveler over the rim");
                }
                for(int i=0;i<3;i++){
                    if(i!=0)ticks(guard,20);
                    h.assertTrue(hit(guard,p,7),"A sword-strength blow per second during recovery");
                }
            }
            h.assertTrue(guard.isDeadOrDying() && Convoy.cleared(p,port) && !Convoy.cleared(guest,port)
                    && !hit(guard,p,1000),"Two openings clear the hold for the solo fighter exactly once");
        }finally{guard.discard();}
        stand(p,c.north(9));
        challenge(p,c);
        h.assertTrue(w.getEntitiesOfClass(DracoJailer.class,new AABB(c.above())).isEmpty(),
                "A traveler with clearance cannot start a second fight");
        h.succeed();
    }

    @GameTest public void fourVolunteersShareOneGuardAndOnlyThosePresentGetClearance(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=deck(h,w,18);
        var port=c.north(25);
        var a=visitor(h,w,c);
        var b=visitor(h,w,c);
        var departing=visitor(h,w,c);
        var waiting=visitor(h,w,c);
        var fifth=visitor(h,w,c);
        for(var p:new ServerPlayer[]{a,b,departing,waiting,fifth})Convoy.trace(p,port);
        var guard=begin(h,a,c);
        try{
            float solo=guard.getMaxHealth();
            stand(a,c.north(5));
            ticks(guard,1+WINDUP);
            for(var p:new ServerPlayer[]{b,departing,waiting,fifth})challenge(p,c);
            h.assertTrue(guard.getMaxHealth()==solo*2.5f && w.getEntitiesOfClass(DracoJailer.class,new AABB(c.above())).size()==1,
                    "A single guard scales for four volunteers");
            stand(b,c.north(5));
            stand(fifth,c.north(5));
            stand(departing,c.east(3));
            ticks(guard,IMPACT-WINDUP);
            h.assertTrue(a.getHealth()<a.getMaxHealth() && b.getHealth()==b.getMaxHealth()
                    && fifth.getHealth()==fifth.getMaxHealth(),"A late arrival missed the warning and is safe from this blow");
            stand(departing,c.north(9));
            h.assertTrue(!hit(guard,fifth,1000) && !hit(guard,departing,1000) && hit(guard,a,1000),
                    "Only a present volunteer can finish the fight");
            h.assertTrue(Convoy.cleared(a,port) && Convoy.cleared(b,port) && !Convoy.cleared(departing,port)
                    && !Convoy.cleared(waiting,port) && !Convoy.cleared(fifth,port),
                    "Both fighters can free the crew, while those at the ramp and the fifth visitor cannot");
        }finally{guard.discard();}
        h.succeed();
    }
}
