package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.ReliefCrewGameTests.*;
import static io.github.jimbozoomer.jugcraft.space.Relief.*;
import static io.github.jimbozoomer.jugcraft.space.Pleiadian.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_3;

public final class ReliefGameTests {
    private static void move(ServerPlayer p,BlockPos at){
        p.snapTo(Vec3.atBottomCenterOf(at),0,0);
    }
    private static void speak(GameTestHelper h,ServerPlayer p,BlockPos c,int role) {
        var worker=crew(h,p.level(),c,role);
        var at=worker.blockPosition();
        move(p,switch(role){case PILOT->at.south(2);case GARDENER->at.west(2);default->at.east(2);});
        worker.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
    }
    @GameTest(maxTicks=340)
    public void threeLocalJobsAndOneThankYou(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=ship(h,w,8);
        var p=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        visit(p,w,c.above());
        visit(friend,w,c.above().north());
        h.startSequence().thenWaitUntil(()->ready(h,w,c)).thenExecute(()->{
            ReliefCrew.staff(w,c);
            var hatch=ReliefPlan.patch(c);
            h.assertTrue(w.getBlockState(hatch).is(PATCH),"Generated split hatch");
            var rocks=new ItemStack(Spaceflight.ROCK,8);
            p.setItemInHand(InteractionHand.MAIN_HAND,rocks);
            ReliefJobs.patch(p,hatch,rocks);
            h.assertTrue(rocks.getCount()==8,"Cannot repair a distant hatch");
            move(p,hatch.below().south(2));
            ReliefJobs.patch(p,hatch,rocks);
            ReliefJobs.patch(p,hatch,rocks);
            h.assertTrue(rocks.getCount()==4 && ReliefJobs.done(p,c)==ReliefJobs.SEAL,"Personal repair only once");

            var plant=ReliefPlan.orchard(c,1);
            h.assertTrue(w.getBlockState(plant).is(ORCHARD) && w.getBlockState(plant).getValue(AGE_3)==3,
                    "A ripe cutting in the real nursery");
            move(p,plant.west(2));
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            Relief.Orchard.harvest(p,plant);
            Relief.Orchard.harvest(p,plant);
            h.assertTrue(p.getInventory().countItem(FRUIT)==3 && w.getBlockState(plant).getValue(AGE_3)==1,
                    "One shared harvest leaves the plant in place");
            var fruit=new ItemStack(FRUIT,3);
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND,fruit);
            speak(h,p,c,GARDENER);
            speak(h,p,c,GARDENER);
            h.assertTrue(fruit.getCount()==2 && p.getInventory().countItem(POT.asItem())==1,
                    "A single rooted plant for one drop");
            speak(h,p,c,PILOT);
            h.assertTrue(p.getInventory().countItem(KEEPSAKE.asItem())==0,"No early nightlight");

            var food=new ItemStack(Milkglass.CLOVER,4);
            p.setItemInHand(InteractionHand.MAIN_HAND,food);
            speak(h,p,c,MEDIC);
            speak(h,p,c,MEDIC);
            var calf=ReliefCrew.patient(w,c);
            h.assertTrue(calf!=null && calf.getHealth()==calf.getMaxHealth() && food.getCount()==2,
                    "Two clovers nurse the patient and a repeat takes nothing");
            h.assertTrue(ReliefJobs.done(p,c)==ReliefJobs.COMPLETE && ReliefJobs.done(friend,c)==0,
                    "Service belongs to the person who helped");
            speak(h,friend,c,PILOT);
            h.assertTrue(friend.getInventory().countItem(KEEPSAKE.asItem())==0,"No shared reward");
            move(friend,c.above());
            for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            speak(h,p,c,PILOT);
            h.assertTrue(ReliefJobs.done(p,c)==ReliefJobs.COMPLETE,"Full pack retains the unclaimed nightlight");
            p.getInventory().setItem(12,ItemStack.EMPTY);
            speak(h,p,c,PILOT);
            speak(h,p,c,PILOT);
            h.assertTrue(p.getInventory().countItem(KEEPSAKE.asItem())==1 &&
                    ReliefJobs.done(p,c)==(ReliefJobs.COMPLETE|ReliefJobs.GIFT),"Pilot hands over one light");
        }).thenExecute(()->release(w,c)).thenSucceed();
    }

    private static BlockPos ground(ServerLevel w,BlockPos dock){
        w.getChunkAt(dock);
        for(int y=121;y>=38;y--)if(w.getBlockState(dock.atY(y)).is(LIFT))return dock.atY(y);
        return null;
    }

    @GameTest(maxTicks=340)
    public void twoWayLiftChecksTheLandingAndProtectsExistingBlocks(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var center=ship(h,w,10);
        var dock=center.south(16);
        var lift=ground(w,dock);
        h.assertTrue(lift!=null && w.getBlockState(dock).is(DOCK),"Matched stops at "+dock);
        var p=TestPlayers.survivor(h);
        visit(p,w,lift.above().north());
        var places=new BlockPos[]{dock.north().above(),dock.east().above(),dock.south().above(),dock.west().above()};
        var previous=java.util.Arrays.stream(places).map(w::getBlockState).toList();
        for(var feet:places)w.setBlockAndUpdate(feet,Blocks.STONE.defaultBlockState());
        h.assertTrue(!ReliefBoarding.travel(p,lift) && p.blockPosition().getY()==lift.getY()+1,
                "An occupied upper landing cancels launch");
        for(int i=0;i<places.length;i++)w.setBlockAndUpdate(places[i],previous.get(i));
        h.assertTrue(ReliefBoarding.travel(p,lift) && p.blockPosition().getY()==141,"Public boarding from the ground");
        h.assertTrue(ReliefBoarding.travel(p,dock) && p.blockPosition().getY()==lift.getY()+1,"Same column back down");
        var old=lift.east(1);
        var test=lift.west(2);
        w.setBlockAndUpdate(test,Blocks.CHEST.defaultBlockState());
        h.assertTrue(!ReliefBoarding.build(w,ChunkPos.containing(lift),lift)
                && w.getBlockState(test).is(Blocks.CHEST) && w.getBlockState(old).is(AZURE),"Preserve occupied stops");
        release(w,center);
        h.succeed();
    }
}
