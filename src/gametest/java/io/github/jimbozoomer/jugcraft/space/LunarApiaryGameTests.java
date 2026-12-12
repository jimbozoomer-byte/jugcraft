package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.OrchardApiary.*;

public final class LunarApiaryGameTests {
    private static Silverbee worker(GameTestHelper h,ServerLevel w,BlockPos home){
        var bees=w.getEntitiesOfClass(Silverbee.class,new AABB(home).inflate(8));
        h.assertTrue(bees.size()==1,"Exactly one worker in the test orchard, found "+bees.size());
        return bees.getFirst();
    }

    private static void finish(GameTestHelper h,Silverbee bee){
        for(int i=0;i<1001 && !bee.isRemoved();i++)bee.tick();
        h.assertTrue(bee.isRemoved(),"Worker returns or abandons its trip");
    }

    private static BlockPos site(GameTestHelper h,int height){
        var w=h.getLevel();
        var at=h.absolutePos(BlockPos.ZERO).above(height);
        for(int x:new int[]{-8,8})for(int z:new int[]{-8,8})w.getChunkAt(at.offset(x,0,z));
        w.setBlockAndUpdate(at,HIVE.defaultBlockState());
        return at;
    }

    private static String launch(ServerLevel w,BlockPos at){
        return Silverbee.launch(w,at,w.getBlockState(at));
    }

    @GameTest
    public void homeOrchardPollinatesPearsAndYieldsOnce(GameTestHelper h){
        ServerLevel w=h.getLevel();
        var home=site(h,43);
        var bed=home.north(3);
        var fruit=bed.east(2).above();
        w.setBlockAndUpdate(bed,Milkglass.BED.defaultBlockState());
        h.assertTrue(launch(w,home).equals("bee_clover"),"Unflowered clover cannot supply nectar");
        w.setBlockAndUpdate(bed,Milkglass.BED.defaultBlockState().setValue(MoonDairy.AGE,3));
        w.setBlockAndUpdate(fruit.above(),LunarTimber.PEAR.leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
        w.setBlockAndUpdate(fruit,LunarTimber.PEAR.buds.defaultBlockState());
        for(int n=1;n<=3;n++){
            h.assertTrue(launch(w,home).equals("bee_out") && launch(w,home).equals("bee_out"),"Working hive");
            var bee=worker(h,w,home);
            h.assertTrue(!bee.dusted(),"Clean wings on leaving");
            finish(h,bee);
            h.assertTrue(bee.dusted(),"Visible pollen after clover");
            h.assertTrue(w.getBlockState(home).getValue(COMB)==n,"One deposit per round trip");
            h.assertTrue(w.getBlockState(fruit).getValue(LunarGrove.AGE)==n,"One stage of pear growth");
            h.assertTrue(w.getBlockState(bed).getValue(MoonDairy.AGE)==3,"Pollination leaves the crop intact");
        }
        h.assertTrue(launch(w,home).equals("bee_wait"),"Full colony rests");
        var p=TestPlayers.survivor(h);
        p.teleportTo(w,home.getX()+.5,home.getY(),home.getZ()+2,Set.of(),0,0,true);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        ChoirGameTests.use(p,home);
        // Free the hand without throwing away the first harvest.
        if(p.getMainHandItem().is(HONEY)){
            var held=p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.getInventory().setItem(12,held);
        }
        h.assertTrue(w.getBlockState(home).getValue(COMB)==0,"Collected hive resets");
        h.assertTrue(p.getInventory().countItem(HONEY)==2,"Exactly two combs from a full colony");
        ChoirGameTests.use(p,home);
        h.assertTrue(p.getInventory().countItem(HONEY)==2,"Repeated use cannot pay again");
        w.removeBlock(home,false);
        h.succeed();
    }

    @GameTest
    public void interruptionsGiveNoNectarAndMovingPreservesProgress(GameTestHelper h){
        ServerLevel w=h.getLevel();
        var home=site(h,24);
        var bed=home.north(2);
        var flowers=Milkglass.BED.defaultBlockState().setValue(MoonDairy.AGE,2);
        w.setBlockAndUpdate(bed,flowers);
        w.setBlockAndUpdate(home.north(),Blocks.GLASS.defaultBlockState());
        h.assertTrue(launch(w,home).equals("bee_blocked"),"Glass stops flight");
        w.removeBlock(home.north(),false);
        launch(w,home);
        var bee=worker(h,w,home);
        w.removeBlock(bed,false);
        finish(h,bee);
        h.assertTrue(!bee.dusted() && w.getBlockState(home).getValue(COMB)==0,"Flower removed before arrival");
        w.setBlockAndUpdate(bed,flowers);
        launch(w,home);
        finish(h,worker(h,w,home));
        h.assertTrue(w.getBlockState(home).getValue(COMB)==1,"Flowers alone give comb");
        launch(w,home);
        bee=worker(h,w,home);
        var drops=Block.getDrops(w.getBlockState(home),w,home,null);
        h.assertTrue(drops.size()==1 && drops.getFirst().is(HIVE.asItem()),"One portable colony");
        var original=w.getBlockState(home);
        w.removeBlock(home,false);
        w.setBlockAndUpdate(home,original);
        h.assertTrue(bee.isRemoved(),"An identical replacement cannot inherit a flight");
        w.removeBlock(home,false);
        finish(h,bee);
        var p=TestPlayers.survivor(h);
        var floor=home.south().below();
        w.setBlockAndUpdate(floor,LunarTimber.PEAR.planks.defaultBlockState());
        p.teleportTo(w,home.getX()+.5,home.getY(),home.getZ()+3,Set.of(),90,0,true);
        p.setItemInHand(InteractionHand.MAIN_HAND,drops.getFirst());
        var hit=new BlockHitResult(Vec3.atCenterOf(floor),Direction.UP,floor,false);
        var use=new UseOnContext(p,InteractionHand.MAIN_HAND,hit);
        h.assertTrue(p.getMainHandItem().useOn(use).consumesAction(),"Replant the colony");
        var moved=w.getBlockState(floor.above());
        h.assertTrue(moved.is(HIVE) && moved.getValue(COMB)==1 && moved.getValue(FACE)==Direction.EAST,
                "Stored comb survives, entrance faces placer, interrupted trip earns nothing");
        h.assertTrue(TART.asItem().getDefaultInstance().has(DataComponents.FOOD),"Plated tart is also edible");
        h.succeed();
    }

    @GameTest(maxTicks = 400)
    public void wildHollowsCanReachTheGeneratedClover(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=LunarGameTests.find(w,LunarDistricts.Kind.MILK).center();
        // Merely generating a remote chunk does not make its entities tick or
        // appear in queries. Keep the orchard active for an actual return trip.
        var tickets=new HashSet<net.minecraft.world.level.ChunkPos>();
        for(int x : new int[]{-12,0,12})for(int z : new int[]{-8,0,8}){
            var chunk=net.minecraft.world.level.ChunkPos.containing(c.offset(x,0,z));
            if(w.setChunkForced(chunk.x(),chunk.z(),true))tickets.add(chunk);
        }
        h.runAfterDelay(300,()->{
            try {
                for(int side:LunarPlan.SIDES){
                    var home=c.offset(8*side,3,1);
                    var colony=w.getBlockState(home);
                    h.assertTrue(colony.is(HOLLOW),"Hollow pear limb");
                    h.assertTrue(colony.getValue(COMB)>0,"Wild worker returned without player intervention at "+home);
                }
            } finally {
                for(var chunk:tickets)w.setChunkForced(chunk.x(),chunk.z(),false);
            }
            h.succeed();
        });
    }
}
