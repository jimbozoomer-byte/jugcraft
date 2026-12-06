package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.ReverieGameTests.*;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import java.util.HashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

public final class TwilightGameTests {
    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void everyCastFromEverySide(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var level=h.getLevel();
        var lamps=new HashSet<Block>();
        for (var front:Direction.Plane.HORIZONTAL) {
            for (int n=0;n<27;n++) {
                for (int i=0;i<3;i++) level.setBlockAndUpdate(
                        pos.relative(front.getOpposite()).relative(front.getCounterClockWise(),i-1),
                        ShadowTheatre.puppet(ShadowTheatre.actor(n,i)).defaultBlockState());
                h.assertTrue(ShadowTheatre.read(level,pos,front)==n,"Viewer order "+front+" "+n);
                lamps.add(ShadowTheatre.lantern(n));
            }
        }
        h.assertTrue(!lamps.contains(null) && lamps.size()==27,"Distinct keepsakes");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",environment="jugcraft-test:workshop_day")
    public void sixShoresAndTheirProcession(GameTestHelper h) {
        for (long start:new long[]{-8000,4000,16000,28000}) {
            h.assertTrue(!TideBasin.open(start-1) && TideBasin.open(start) && TideBasin.open(start+3999)
                    && !TideBasin.open(start+4000),"Both tide boundaries");
            h.assertTrue(TideBasin.remaining(start-1).equals("0:01") && TideBasin.remaining(start).equals("3:20"),"Clock rounds up");
        }
        var pos=h.absolutePos(new BlockPos(9,3,9));
        var level=h.getLevel();
        var front=Direction.WEST;
        var p=place(h,pos,TideBasin.basin,front);
        vision(p,PsychedelicPharmacy.PSILOCYBIN);
        h.assertTrue(TideBasin.read(level,pos,front)==TideBasin.NO_WATER,"Requires water");
        var water=pos.east();
        // Enclose the spring so it cannot flood the player's position.
        for (var d:Direction.values()) if (d!=Direction.UP && d!=front) level.setBlockAndUpdate(water.relative(d),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(water,Blocks.WATER.defaultBlockState());
        for (int i=0;i<6;i++) {
            level.setBlockAndUpdate(pos.below(),TideBasin.BEDS.get(i).defaultBlockState());
            h.assertTrue(TideBasin.read(level,pos,front)==i,"Guide "+i);
        }
        use(p,pos);
        h.assertTrue(p.getInventory().countItem(TideBasin.prize(5).asItem())==8,"A complete tile batch");
        for (int i=0;i<6;i++) level.setBlockAndUpdate(water.north(i),TideBasin.prize(i%5).defaultBlockState());
        h.assertTrue(TideBasin.read(level,pos,front)==TideBasin.PARTIAL,"A repeated tile cannot fill the missing one");
        level.setBlockAndUpdate(water.north(5),TideBasin.prize(5).defaultBlockState());
        for (int i=0;i<6;i++) h.assertTrue(TideBasin.read(level,pos.north(i),front)==TideBasin.CROWN,"Every position along the row");
        h.runAfterDelay(6,()->{
            use(p,pos);
            h.assertTrue(p.getInventory().countItem(TideBasin.prize(6).asItem())==1,"One crown");
            h.assertTrue(ReverieIndex.tides(DreamStudies.folio(p))==96,"Turtle and procession");
            h.succeed();
        });
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void extendFriezeByClickingItsEnd(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,TideBasin.prize(0),Direction.NORTH);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TideBasin.prize(1)));
        use(p,pos);
        h.assertTrue(p.getMainHandItem().isEmpty() && h.getLevel().getBlockState(pos.north()).is(TideBasin.prize(1)),
                "A builder can place the next tile without crouching or starting a replay");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void castAndPrint(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,ShadowTheatre.stage,Direction.NORTH);
        vision(p,PsychedelicPharmacy.PSILOCYBIN);
        for (int i=0;i<3;i++) h.getLevel().setBlockAndUpdate(pos.offset(1-i,0,1),ShadowTheatre.puppet(8).defaultBlockState());
        use(p,pos);
        h.assertTrue(p.getMainHandItem().getCount()==2 && ReverieIndex.plays(DreamStudies.folio(p))==0,"Wrong cast stays free");
        h.runAfterDelay(5,()->{
            h.getLevel().setBlockAndUpdate(pos.south().east(),ShadowTheatre.puppet(2).defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos.south(),ShadowTheatre.puppet(5).defaultBlockState());
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            use(p,pos);
            h.assertTrue(ReverieIndex.plays(DreamStudies.folio(p))==0,"A preview is free");
        });
        h.runAfterDelay(10,()->{
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(canvas(),2));
            use(p,pos);use(p,pos);
            h.assertTrue(p.getMainHandItem().getCount()==1 && p.getInventory().countItem(ShadowTheatre.lantern(26).asItem())==1,"One print");
            var book=DreamStudies.folio(p).copy();
            h.assertTrue(ReverieIndex.plays(book)==1<<26 && ReverieIndex.marks(book)==0,"Final mark travels separately");
            h.succeed();
        });
    }
}
