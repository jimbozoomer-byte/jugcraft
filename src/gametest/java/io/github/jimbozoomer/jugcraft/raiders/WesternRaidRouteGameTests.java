package io.github.jimbozoomer.jugcraft.raiders;

import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import io.github.jimbozoomer.jugcraft.town.Town;
import io.github.jimbozoomer.jugcraft.town.WesternDistrict;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class WesternRaidRouteGameTests {
    @GameTest(structure="jugcraft-test:drone_tower",skyAccess=true)
    public void landingChecksEntirePartyFootprint(GameTestHelper h) {
        var level=h.getLevel();
        var centre=h.absolutePos(new BlockPos(19,4,19));
        var origin=centre.offset(202,50,-24);
        for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) {
            var ground=centre.offset(dx,dx==3 ? 0 : -1,dz);
            level.setBlockAndUpdate(ground,Blocks.GRASS_BLOCK.defaultBlockState());
        }
        h.assertTrue(centre.equals(WesternRaidRoute.gathering(level,origin,true)),"Natural beach handles a one-block slope");
        h.assertTrue(WesternRaidRoute.spawnFloor(level,centre.getX()+2.1,centre.getZ()+.5,2.6)==centre.getY()+1,
            "Machine rests on the uphill edge");
        var edge=centre.offset(-3,-1,3);
        level.setBlockAndUpdate(edge,Blocks.WATER.defaultBlockState());
        h.assertTrue(WesternRaidRoute.gathering(level,origin,true)==null,"Water at the far corner rejects the beach");
        level.setBlockAndUpdate(edge,Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(edge.above(21),Blocks.CHEST.defaultBlockState());
        h.assertTrue(WesternRaidRoute.gathering(level,origin,true)==null,"Occupancy above the gathering area rejects it");
        level.removeBlock(edge.above(21),false);
        var p=h.makeMockServerPlayerInLevel();
        var land=LandRegistry.get(level.getServer());
        var finance=Ledger.get(level.getServer()).book();
        var key=LandRegistry.keyOf(edge);
        var result=land.assign(finance,key,finance.account(p.getUUID(),p.getName().getString()),0);
        h.assertTrue(result.ok(),"Setup land claim");
        try {
            h.assertTrue(WesternRaidRoute.gathering(level,origin,true)==null,"Claimed ground rejects the landing");
        } finally {
            land.abandon(p,finance,key,true,0);
        }
        h.succeed();
    }

    /** Used by the furnished-save walkthrough. Actual collision, goals, steering and movement tick every step. */
    public static void checkInstalledCoast(ServerLevel level) {
        var origin=Town.origin(level);
        if (origin==null || !WesternDistrict.coastalWalksInstalled(level,origin)) throw new AssertionError("Install the coastal walks in the supplied reference first");
        for (int x=(origin.getX()-244)>>4;x<=(origin.getX()-155)>>4;x++)
            for (int z=(origin.getZ()+15)>>4;z<=(origin.getZ()+207)>>4;z++) level.getChunk(x,z);
        var gate=WesternRaidRoute.approach(origin);
        for (boolean north:new boolean[]{true,false}) {
            var landing=WesternRaidRoute.gathering(level,origin,north);
            if (landing==null) throw new AssertionError("Protected, wet or obstructed "+(north?"north":"south")+" landing");
            checkMarch(level,origin,landing,false,gate.entrance().inside());
            checkMarch(level,origin,landing,true,landing);
            // An existing walker starting on the wide quay can reach the gate's defended forecourt.
            checkMarch(level,origin,origin.offset(-236,-49,north ? 65 : 134),true,gate.front());
        }
    }

    private static void checkMarch(ServerLevel level,BlockPos origin,BlockPos start,boolean tall,BlockPos end) {
        var type=tall ? JugcraftRaiders.WALKER : JugcraftRaiders.GRUNT;
        var mob=(PathfinderMob)type.create(level,EntitySpawnReason.EVENT);
        var at=Vec3.atBottomCenterOf(start);
        int y=WesternRaidRoute.atLanding(origin,start,true) || WesternRaidRoute.atLanding(origin,start,false)
                ? WesternRaidRoute.spawnFloor(level,at.x,at.z,mob.getBbWidth()) : start.getY();
        mob.snapTo(at.x,y,at.z,0,0);
        mob.setOnGround(true);
        mob.removeFreeWill(); // Isolate the march from unrelated combat and wandering goals.
        var march=new MarchGoal(mob,()->Town.centre(origin),1,()->origin);
        if (!march.canUse() || march.approach()==null || march.approach().index()!=WesternRaidRoute.APPROACH)
            throw new AssertionError("Western march did not select customs at "+start);
        march.start();
        int ticks=0;
        while (march.canUse() && ticks++<2200) {
            march.tick();
            mob.tickCount++;
            mob.tick();
            if(mob.isInWater() || mob.getY()<origin.getY()-52) throw new AssertionError(type+" left the dry route at "+mob.position());
        }
        if (ticks>=2200 || mob.position().distanceToSqr(Vec3.atBottomCenterOf(end))>=10)
            throw new AssertionError(type+" failed to reach "+end+" from "+start+" after "+ticks+" ticks at "+mob.position());
        if (tall && (!march.holding() || !((Raider)mob).engagement().holding() || march.canUse()))
            throw new AssertionError("Walker did not hold at "+end);
        mob.discard();
    }
}
