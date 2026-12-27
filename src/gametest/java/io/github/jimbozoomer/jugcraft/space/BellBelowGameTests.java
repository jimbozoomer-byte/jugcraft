package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.lair.Encounter;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.BellBelow.Phase.*;
import static io.github.jimbozoomer.jugcraft.space.InvertedChoir.*;

/** Run the real entity's server ticks without advancing mock client connections. */
public final class BellBelowGameTests {
    private static BlockPos arena(GameTestHelper h,ServerLevel w,int index){
        var districts=LunarDistricts.of(w);
        var gate=districts.site(w.getSeed(),-1,index*2);
        h.assertTrue(gate.kind()==LunarDistricts.Kind.GATE,"A different Closed Gate for each trial");
        var c=gate.center().north(InvertedPlan.NORTH);
        for(int x=-9;x<=9;x+=9)for(int z=-9;z<=9;z+=9)w.getChunkAt(c.offset(x,0,z));
        h.assertTrue(authentic(w,c),"Generated heart and rostrum at "+c);
        return c;
    }

    private static ServerPlayer traveler(GameTestHelper h,ServerLevel w,BlockPos c){
        var p=TestPlayers.survivor(h);
        p.teleportTo(w,c.getX()+.5,c.getY()+1,c.getZ()+7.5,Set.of(),180,0,true);
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        p.setInvulnerableTime(0);
        p.damageCooldownTime=0;
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Spaceflight.HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Spaceflight.PACK));
        p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Spaceflight.LEGS));
        p.setItemSlot(EquipmentSlot.FEET,new ItemStack(Spaceflight.BOOTS));
        Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),300);
        return p;
    }
    private static void stand(ServerPlayer p,BlockPos floor){
        p.snapTo(Vec3.atBottomCenterOf(floor.above()));
        p.setDeltaMovement(Vec3.ZERO);
    }
    private static BellBelow begin(GameTestHelper h,ServerPlayer first,BlockPos c){
        first.setShiftKeyDown(true);
        try{ChoirGameTests.use(first,c.south(8));}
        finally{first.setShiftKeyDown(false);}
        var bells=first.level().getEntitiesOfClass(BellBelow.class,new AABB(c.above()));
        h.assertTrue(bells.size()==1 && bells.getFirst().phase()==GATHER,"Crouch-use starts one gathering");
        return bells.getFirst();
    }
    private static void finish(GameTestHelper h,BellBelow bell,BellBelow.Phase phase){
        h.assertTrue(bell.phase()==phase,"Expected "+phase+" but got "+bell.phase());
        for(int i=0;i<phase.ticks;i++)bell.tick();
        h.assertTrue(!bell.isRemoved() && bell.phase()!=phase,"A full "+phase+" elapsed");
    }
    private static boolean hit(BellBelow bell,ServerPlayer p,float amount){
        return bell.hurtServer(p.level(),p.damageSources().playerAttack(p),amount);
    }

    private static void meleeWindow(GameTestHelper h,BellBelow bell,ServerPlayer p,BlockPos c){
        h.assertTrue(bell.phase()==OPEN,"A full opening follows every toll");
        stand(p,c.south(3));
        for(int i=0;i<OPEN.ticks && bell.isAlive();i++){
            if(i%20==0)h.assertTrue(hit(bell,p,7),"One sword-strength hit per second");
            if(bell.isAlive())bell.tick();
        }
    }

    @GameTest public void voluntaryEntryAndAbandonedOrBrokenArenas(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=arena(h,w,0);
        var p=traveler(h,w,c);
        ChoirGameTests.use(p,c.south(8));
        h.assertTrue(w.getEntitiesOfClass(BellBelow.class,new AABB(c.above())).isEmpty(),"Reading the offer is safe");
        var pack=p.getItemBySlot(EquipmentSlot.CHEST);
        Suit.charge(pack,0);
        h.assertTrue(!BellBelow.start(p,c),"No empty life pack");
        Suit.charge(pack,300);
        stand(p,c.north(4));
        h.assertTrue(!BellBelow.start(p,c),"A remote request cannot enroll a player");
        stand(p,c.south(7));
        var bell=begin(h,p,c);
        try{
            h.assertTrue(!BellBelow.start(p,c) && !hit(bell,p,1000),"Repeated signup and early attacks do nothing");
            stand(p,c.south(10));
            bell.tick();
            h.assertTrue(bell.isRemoved() && !won(p,c) && Encounter.around(p).isEmpty(),
                    "Leaving the rim ends a deserted battle without a reward");
        }finally{bell.discard();}

        stand(p,c.south(7));
        bell=begin(h,p,c);
        var rostrum=w.getBlockState(c.south(8));
        try{
            finish(h,bell,GATHER);
            finish(h,bell,INNER);
            w.removeBlock(c.south(8),false);
            h.assertTrue(!hit(bell,p,1000),"A missing rostrum invalidates even a killing blow");
            bell.tick();
            h.assertTrue(bell.isRemoved() && !won(p,c),"Broken hall resets unpaid");
        }finally{
            w.setBlockAndUpdate(c.south(8),rostrum);
            bell.discard();
        }
        h.succeed();
    }

    @GameTest public void theBrassCircleAndIvorySeamMatchTheTolls(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=arena(h,w,1);
        var p=traveler(h,w,c);
        var guest=traveler(h,w,c);
        var bell=begin(h,p,c);
        try{
            finish(h,bell,GATHER);
            h.assertTrue(!BellBelow.start(guest,c),"Cannot join under a live warning");
            stand(p,c.offset(3,0,4)); // exactly five blocks
            stand(guest,c.east(4));
            h.assertTrue(!hit(bell,p,1000),"The raised mask is closed");
            finish(h,bell,INNER);
            h.assertTrue(p.getHealth()<p.getMaxHealth() && p.getDeltaMovement().y>0,"The brass edge lifts, health "+p.getHealth()+" and velocity "+p.getDeltaMovement());
            h.assertTrue(guest.getHealth()==guest.getMaxHealth() && guest.getDeltaMovement().equals(Vec3.ZERO),
                    "Unregistered visitor on a marked tile is untouched");
            h.assertTrue(!hit(bell,guest,1000),"A visitor cannot hit even during an opening");
            float left=p.getHealth();
            meleeWindow(h,bell,p,c);
            stand(p,c.offset(3,0,4));
            p.setInvulnerableTime(0); // the mock player did not tick between tolls
            p.damageCooldownTime=0;
            finish(h,bell,OUTER);
            h.assertTrue(p.getHealth()==left && p.getDeltaMovement().equals(Vec3.ZERO),"The brass edge is safe on outer crush");
            meleeWindow(h,bell,p,c);
            stand(p,c.north(4));
            finish(h,bell,EAST);
            h.assertTrue(p.getHealth()==left && p.getDeltaMovement().equals(Vec3.ZERO),"The ivory seam is safe");
            meleeWindow(h,bell,p,c);
            stand(p,c.west(4));
            finish(h,bell,WEST);
            h.assertTrue(p.getHealth()<left && p.getDeltaMovement().y<0,"The west floor presses down");
            h.assertTrue(!won(guest,c) && !won(p,c),"No loot from surviving a cycle");
            meleeWindow(h,bell,p,c);
            h.assertTrue(bell.isDeadOrDying() && won(p,c) && !won(guest,c),
                    "Four openings suffice for one EVA traveler even after two mistakes");
        }finally{bell.discard();}
        h.succeed();
    }

    @GameTest public void lateSingersEarnPersonalTrophiesOnce(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=arena(h,w,2);
        var a=traveler(h,w,c);
        var b=traveler(h,w,c);
        var helper=traveler(h,w,c);
        var idle=traveler(h,w,c);
        var guest=traveler(h,w,c);
        var bell=begin(h,a,c);
        try{
            h.assertTrue(BellBelow.start(helper,c),"A healer joins during gathering");
            finish(h,bell,GATHER);
            stand(a,c.west(3));
            finish(h,bell,INNER);
            h.assertTrue(hit(bell,a,10),"First fighter landed a hit");
            float ratio=bell.getHealth()/bell.getMaxHealth(),max=bell.getMaxHealth();
            h.assertTrue(BellBelow.start(b,c) && BellBelow.start(idle,c) && !BellBelow.start(guest,c),
                    "An opening allows late signups up to four");
            h.assertTrue(bell.getMaxHealth()>max && Math.abs(bell.getHealth()/bell.getMaxHealth()-ratio)<.001,
                    "New singers scale health and keep previous progress");
            // On Easy one hit alone is too small to qualify a healer.
            stand(a,c.south(7));
            a.setInvulnerableTime(0);
            a.damageCooldownTime=0;
            finish(h,bell,OPEN);
            finish(h,bell,OUTER);
            // Credit the actual harm via the Concordance healing callback.
            float lost=a.getMaxHealth()-a.getHealth();
            a.heal(lost);
            Encounter.helped(helper,a,true,lost,0);
            h.assertTrue(lost>=Encounter.HEALING,"The EVA wearer lost at least two hearts, measured "+lost);
            stand(b,c.east(3));
            for(int i=0;i<36;i++)b.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            for(int i=0;i<20;i++)bell.tick();
            h.assertTrue(hit(bell,b,1000) && bell.isDeadOrDying(),"The late fighter lands the killing blow");
            h.assertTrue(won(a,c) && won(b,c) && won(helper,c) && !won(idle,c) && !won(guest,c),
                    "Both fighters and the healer earn receipts, idle singers and visitors do not");
            h.assertTrue(a.getInventory().countItem(SKYLINE.asItem())==1 && b.getInventory().countItem(SKYLINE.asItem())==0,
                    "Full pockets leave the late fighter's own trophy pending");
            b.getInventory().setItem(0,ItemStack.EMPTY);
            stand(b,c.south(7));
            ChoirGameTests.use(b,c.south(8));
            ChoirGameTests.use(b,c.south(8));
            h.assertTrue(!hit(bell,b,1000) && b.getInventory().countItem(SKYLINE.asItem())==1,
                    "One trophy even after repeated collection and another damage callback");
        }finally{bell.discard();}
        h.succeed();
    }
}
