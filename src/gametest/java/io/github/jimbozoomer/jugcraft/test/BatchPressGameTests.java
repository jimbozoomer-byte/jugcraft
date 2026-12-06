package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.workshop.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.test.CastingGameTests.stack;
import static io.github.jimbozoomer.jugcraft.workshop.WorkshopBlockEntity.*;

public final class BatchPressGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    static BatchPressEntity install(ServerLevel l,BlockPos p,Direction front) {
        var block=JugcraftWorkshop.BLOCKS[BatchPress.STATION];
        var state=block.defaultBlockState().setValue(WorkshopBlock.FACING,front);
        l.setBlockAndUpdate(p,state);
        block.setPlacedBy(l,p,state,null,new ItemStack(block));
        return (BatchPressEntity)l.getBlockEntity(p);
    }
    static void choose(WorkshopBlockEntity m,String product) {
        if(!m.select(Jugcraft.id("starter_workshop/die_"+product)))throw new AssertionError("Cannot select "+product);
    }
    static void drive(ServerLevel l,BlockPos p,Direction socket) {
        l.setBlockAndUpdate(p.relative(socket),JugcraftKinetics.IRON_SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS,socket.getAxis()));
        var end=p.relative(socket,2);
        l.setBlockAndUpdate(end,JugcraftKinetics.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING,socket.getOpposite()));
        ((HandCrankBlockEntity)l.getBlockEntity(end)).addTurns(400);
        KineticNetworks.invalidate(l);
    }

    @GameTest(structure=ROOM) public void everyJobConsumesExactlyOneBatch(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(10,1,10));
        var m=install(l,p,Direction.NORTH);
        h.assertTrue(m.catalog().entries().size()==18,"Sixteen plate metals, rods and beams");
        for(var e:m.catalog().entries()) {
            h.assertTrue(m.select(e.id()),"Job selectable");
            var r=e.recipe();var part=r.parts().getFirst();
            var feed=new ItemStack(part.ingredient().items().findFirst().orElseThrow(),part.count());
            m.setItem(0,feed.copy());m.setItem(TOOL,r.toolStack());
            h.assertTrue(!m.canPlaceItem(FUEL,new ItemStack(Items.COAL)) && m.status()==17,"Shaft only");
            for(int i=0;i<r.time();i++) {
                h.assertTrue(m.acceptKinetic(Direction.NORTH,32)==0 && m.acceptKinetic(Direction.EAST,48)==16,"One paid tick through correct socket");
                m.tick(l);
            }
            var out=m.removeItem(OUTPUT,64);
            h.assertTrue(m.getItem(0).isEmpty() && ItemStack.matches(out,r.result().create())
                    && ItemStack.matches(m.getItem(TOOL),r.toolStack()) && !m.busy(),"Paid "+e.id());
            boolean beam=out.is(stack("steel_i_beam",1).getItem());
            h.assertTrue(feed.getCount()==(beam?7:4) && out.getCount()==(beam?6:4),"Usual metal yield");
        }
        h.succeed();
    }

    @GameTest(structure=ROOM) public void toolingFromBenchAndKiln(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(10,1,10));
        var block=JugcraftWorkshop.BLOCKS[0];
        l.setBlockAndUpdate(p,block.defaultBlockState());
        block.setPlacedBy(l,p,block.defaultBlockState(),null,new ItemStack(block));
        l.setBlockAndUpdate(p.south(2),JugcraftWorkshop.BLOCKS[1].defaultBlockState());
        var bench=(WorkshopBlockEntity)l.getBlockEntity(p);
        var kiln=(WorkshopBlockEntity)l.getBlockEntity(p.south(2));
        var worker=CastingGameTests.worker(h,bench);
        bench.setItem(TOOL,stack("workshop_hammer",1));
        kiln.setItem(FUEL,new ItemStack(Items.COAL));
        for(String die:new String[]{"plate_die","rod_die","beam_die"}) {
            choose(bench,"green_"+die);choose(kiln,die);
            bench.setItem(0,stack("steel_plate",2));
            bench.setItem(1,new ItemStack(Items.CLAY_BALL,4));
            bench.setItem(2,new ItemStack(Items.SAND));
            for(int i=0;i<120;i++){bench.pulse(worker);bench.tick(l);}
            kiln.setItem(0,bench.removeItem(OUTPUT,1));
            for(int i=0;i<400;i++)kiln.tick(l);
            h.assertTrue(ItemStack.matches(kiln.removeItem(OUTPUT,1),stack(die,1)),"Fired "+die);
        }
        h.assertTrue(kiln.fuelCredit()==400,"Shared fuel credit");
        h.succeed();
    }

    @GameTest(structure=ROOM) public void rotateSaveBlockAndCancel(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(10,1,10));
        for(Direction front:Direction.Plane.HORIZONTAL) {
            var m=install(l,p,front);
            var b=(BatchPress)m.getBlockState().getBlock();
            var end=b.footprint().partPos(p,front,17);
            h.assertTrue(b.complete(l,p,m.getBlockState()) && b.master(end,l.getBlockState(end)).equals(p),"Rotated controller");
            choose(m,"iron_plate");
            m.setItem(0,new ItemStack(Items.IRON_INGOT,4));
            m.setItem(TOOL,stack("beam_die",1));
            h.assertTrue(m.status()==16 && m.acceptKinetic(m.socket(),16)==0,"Wrong die");
            m.setItem(TOOL,stack("plate_die",1));
            m.acceptKinetic(m.socket(),16);m.tick(l);
            h.assertTrue(m.locked(TOOL) && m.progress()==1 && m.acceptKinetic(m.socket(),6)==6,"Busy and partial clutch");
            var save=m.saveWithoutMetadata(l.registryAccess());
            m.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),save));
            m.setItem(OUTPUT,new ItemStack(Items.STONE));
            m.tick(l);
            h.assertTrue(m.status()==5 && m.progress()==1 && m.acceptKinetic(m.socket(),16)==0,"Blocked output stops the drive");
            m.setItem(OUTPUT,ItemStack.EMPTY);
            h.assertTrue(m.acceptKinetic(m.socket(),16)==10,"Retain metered work on load");
            m.tick(l);
            h.assertTrue(m.progress()==2 && m.cancel() && !m.cancel() && m.getItem(0).getCount()==4,"One refund");
            l.removeBlock(end,false);
            for(int i=0;i<18;i++)h.assertTrue(!l.getBlockState(b.footprint().partPos(p,front,i)).is(b),"No orphan");
        }
        h.succeed();
    }

    @GameTest(structure=ROOM,maxTicks=220) public void crankProducesPlatesThroughShaft(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(10,1,10));
        var m=install(l,p,Direction.SOUTH);
        choose(m,"steel_plate");m.setItem(0,stack("steel_ingot",4));m.setItem(TOOL,stack("plate_die",1));
        drive(l,p,m.socket());
        h.succeedWhen(()->h.assertTrue(ItemStack.matches(m.getItem(OUTPUT),stack("steel_plate",4)),"Physical drive powers press"));
    }
}
