package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.workshop.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.workshop.WorkshopBlockEntity.*;

public final class CastingGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    static ItemStack stack(String name,int n) { return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)),n); }
    static void select(WorkshopBlockEntity m,String product) {
        if(!m.select(Jugcraft.id("starter_workshop/casting_"+product)))throw new AssertionError("Missing "+product);
    }
    private static ServerPlayer worker(GameTestHelper h,WorkshopBlockEntity m) {
        var p=TestPlayers.survivor(h);
        p.setGameMode(GameType.SURVIVAL);
        var at=m.getBlockPos();
        p.snapTo(at.getX()+.5,at.getY(),at.getZ()-1.5,0,0);
        p.containerMenu=m.createMenu(41,p.getInventory(),p);
        return p;
    }
    static void install(net.minecraft.server.level.ServerLevel l,BlockPos p,Direction facing) {
        var block=JugcraftMachines.BULK_STEEL_FOUNDRY;
        var state=block.defaultBlockState().setValue(MachineBlock.FACING,facing);
        l.setBlockAndUpdate(p,state);
        block.setPlacedBy(l,p,state,null,new ItemStack(block));
    }
    static WorkshopBlockEntity fit(net.minecraft.server.level.ServerLevel l,BlockPos p,Direction facing) {
        var air=p.relative(facing.getClockWise());
        l.setBlockAndUpdate(air.below(),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(p,JugcraftWorkshop.BLOCKS[CastingBasin.STATION].defaultBlockState().setValue(WorkshopBlock.FACING,facing));
        l.setBlockAndUpdate(air,JugcraftWorkshop.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING,facing.getCounterClockWise()));
        return (WorkshopBlockEntity)l.getBlockEntity(p);
    }
    @GameTest(structure=ROOM) public void shapeAndFireEveryReusableTool(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(new BlockPos(10,1,10));
        var block=JugcraftWorkshop.BLOCKS[0];
        l.setBlockAndUpdate(p,block.defaultBlockState());
        block.setPlacedBy(l,p,block.defaultBlockState(),null,new ItemStack(block));
        l.setBlockAndUpdate(p.south(3),JugcraftWorkshop.BLOCKS[1].defaultBlockState());
        var bench=(WorkshopBlockEntity)l.getBlockEntity(p);
        var kiln=(WorkshopBlockEntity)l.getBlockEntity(p.south(3));
        var operator=worker(h,bench);
        bench.setItem(TOOL,stack("workshop_hammer",1));
        kiln.setItem(FUEL,new ItemStack(Items.COAL));
        for(String shape:new String[]{"fireclay_lining","gear_mould","shaft_mould","beam_mould"}) {
            String blank="green_"+shape,finished=(shape.endsWith("lining")?"fired_":"steel_")+shape;
            select(bench,blank);select(kiln,finished);
            bench.setItem(0,new ItemStack(Items.CLAY_BALL,4));
            bench.setItem(1,new ItemStack(Items.SAND));
            bench.setItem(2,new ItemStack(Items.BRICK,2));
            for(int t=0;t<100;t++){h.assertTrue(bench.pulse(operator),"Manual bench work");bench.tick(l);}
            h.assertTrue(ItemStack.matches(bench.getItem(OUTPUT),stack(blank,1)),"Shaped "+blank);
            kiln.setItem(0,bench.removeItem(OUTPUT,1));
            for(int t=0;t<(shape.endsWith("lining")?400:300);t++)kiln.tick(l);
            h.assertTrue(ItemStack.matches(kiln.removeItem(OUTPUT,1),stack(finished,1)),"Fired "+finished);
        }
        h.assertTrue(kiln.fuelCredit()==300 && !bench.getItem(TOOL).isEmpty(),"Exact kiln cost and retained hammer");
        h.succeed();
    }
    @GameTest(structure=ROOM) public void castingNeedsFoundryAndSurvivesPausedPour(GameTestHelper h) {
        var l=h.getLevel();var root=h.absolutePos(new BlockPos(10,1,10));
        var basin=fit(l,root.north(),Direction.NORTH);
        select(basin,"steel_gear");
        basin.setItem(0,stack("steel_ingot",8));basin.setItem(FUEL,new ItemStack(Items.COAL));
        basin.tick(l);h.assertTrue(basin.status()==12 && !basin.busy(),"No stand-alone casting");
        install(l,root,Direction.NORTH);
        h.assertTrue(basin.status()==13,"Require lining");
        basin.setItem(LINING,stack("fired_fireclay_lining",1));
        basin.setItem(TOOL,stack("steel_beam_mould",1));
        h.assertTrue(basin.status()==14,"Reject wrong pattern");
        basin.setItem(TOOL,stack("steel_gear_mould",1));
        basin.tick(l);h.assertTrue(basin.status()==11 && basin.fuelCredit()==0,"No fuel spent without air");
        var player=worker(h,basin);
        for(int t=0;t<51;t++){h.assertTrue(basin.pulse(player),"Pump manually");basin.tick(l);}
        h.assertTrue(basin.progress()==51 && basin.locked(TOOL) && basin.locked(LINING),"Keep both fittings throughout a pour");
        var saved=basin.saveWithoutMetadata(l.registryAccess());
        basin.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),saved));
        basin.tick(l);
        h.assertTrue(basin.progress()==51 && basin.fuelCredit()==1549,"Retain work and heat, forget operator");
        var b=basin.bellows();
        basin.setItem(OUTPUT,new ItemStack(Items.STONE));
        h.assertTrue(b.acceptKinetic(Direction.EAST,8)==0 && basin.status()==5,"Blocked output refuses shaft work");
        basin.setItem(OUTPUT,ItemStack.EMPTY);
        l.removeBlock(root,false);
        h.assertTrue(b.acceptKinetic(Direction.EAST,8)==0 && basin.status()==12,"Detached basin pauses");
        install(l,root,Direction.NORTH);
        for(int t=51;t<160;t++){
            h.assertTrue(b.acceptKinetic(Direction.EAST,16)==8,"Pay only one stroke");
            basin.tick(l);
        }
        h.assertTrue(ItemStack.matches(basin.getItem(OUTPUT),stack("steel_gear",1)) && basin.fuelCredit()==1440,"One gear and exact heat");
        h.assertTrue(basin.getItem(0).getCount()==4 && !basin.locked(TOOL),"First batch debited once");
        b.acceptKinetic(Direction.EAST,8);basin.tick(l);
        h.assertTrue(basin.cancel() && !basin.cancel() && basin.getItem(0).getCount()==4,"Second batch refunds metal once");
        h.assertTrue(!basin.canTakeItemThroughFace(TOOL,basin.getItem(TOOL),Direction.DOWN),"Hoppers cannot drain reusable moulds");
        h.succeed();
    }
    @GameTest(structure=ROOM) public void rotatedFoundryCanCastStructuralBatches(GameTestHelper h) {
        var l=h.getLevel();var root=h.absolutePos(new BlockPos(10,1,10));
        for(Direction facing:Direction.Plane.HORIZONTAL) {
            install(l,root,facing);
            var p=root.relative(facing);
            var basin=fit(l,p,facing);
            var bellows=basin.bellows();
            basin.setItem(LINING,stack("fired_fireclay_lining",1));basin.setItem(FUEL,new ItemStack(Items.COAL));
            for(boolean beam:new boolean[]{false,true}) {
                String output=beam?"steel_i_beam":"steel_shaft_blank";
                select(basin,output);
                basin.setItem(TOOL,stack(beam?"steel_beam_mould":"steel_shaft_mould",1));
                basin.setItem(0,stack("steel_ingot",beam?7:2));
                h.assertTrue(bellows.acceptKinetic(facing,8)==0,"Reject wrong drive side");
                for(int t=0;t<(beam?280:100);t++){
                    h.assertTrue(bellows.acceptKinetic(facing.getClockWise(),8)==8,"Shaft reaches "+facing);
                    basin.tick(l);
                }
                h.assertTrue(ItemStack.matches(basin.removeItem(OUTPUT,64),stack(output,beam?6:2))
                    && basin.getItem(0).isEmpty() && !basin.getItem(TOOL).isEmpty(),"Exact stock yield for "+output);
            }
            l.removeBlock(bellows.getBlockPos(),false);l.removeBlock(p,false);l.removeBlock(root,false);
        }
        h.succeed();
    }
}
