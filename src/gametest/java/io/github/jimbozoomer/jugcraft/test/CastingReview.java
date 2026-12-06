package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.workshop.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.test.CastingGameTests.*;
import static io.github.jimbozoomer.jugcraft.test.QuestReview.*;
import static io.github.jimbozoomer.jugcraft.workshop.WorkshopBlockEntity.*;

/** Real recipe paging, manual pump and shaft-driven pour in a disposable foundry. */
public final class CastingReview implements FabricClientGameTest {
    private static final BlockPos ROOT=new BlockPos(0,100,0), BASIN=ROOT.north(), BENCH=ROOT.west(4).north(3);
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            w.getConnection().waitForChunksRender();
            var server=w.getServer();
            server.runCommand("tp @p 0 102 -5");
            server.runCommand("time set 3000");
            server.runCommand("weather clear");
            server.runCommand("fill -20 99 -18 20 99 22 minecraft:smooth_stone");
            server.runCommand("fill -18 99 -4 18 99 -4 minecraft:deepslate_tiles");
            server.runCommand("fill -18 100 13 18 107 13 minecraft:bricks");
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p -2 100 -4");
            server.runOnServer(s->{
                var l=s.overworld();
                install(l,ROOT,Direction.NORTH);
                var basin=fit(l,BASIN,Direction.NORTH);
                select(basin,"steel_gear");
                basin.setItem(LINING,stack("fired_fireclay_lining",1));
                basin.setItem(TOOL,stack("steel_gear_mould",1));
                basin.setItem(FUEL,new ItemStack(Items.COAL,3));
                basin.setItem(0,stack("steel_ingot",32));
                var block=JugcraftWorkshop.BLOCKS[0];
                l.setBlockAndUpdate(BENCH,block.defaultBlockState());
                block.setPlacedBy(l,BENCH,block.defaultBlockState(),null,new ItemStack(block));
                s.getPlayerList().getPlayers().getFirst().openMenu((WorkshopBlockEntity)l.getBlockEntity(BENCH));
            });
            c.runOnClient(mc->{mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);});
            press(c,">");press(c,">");
            press(c,"Unfired Gear Mould");
            server.waitFor(s->((WorkshopBlockEntity)s.overworld().getBlockEntity(BENCH)).selection().recipe()
                    .result().create().is(stack("green_gear_mould",1).getItem()),80);
            c.takeScreenshot("casting_patterns");
            back(c);
            server.runOnServer(s->s.getPlayerList().getPlayers().getFirst().openMenu((WorkshopBlockEntity)s.overworld().getBlockEntity(BASIN)));
            press(c,"Start Pumping");
            server.waitFor(s->((WorkshopBlockEntity)s.overworld().getBlockEntity(BASIN)).progress()>15,100);
            c.takeScreenshot("casting_pump");
            back(c);
            server.runCommand("gamemode spectator @p");
            c.getInput().pressKey(InputConstants.KEY_F1);
            HearthReview.photo(c,w,"gear",1.4,101.25,-3,0.6,100.6,-0.5);
            server.runOnServer(s->{
                var l=s.overworld();
                l.setBlockAndUpdate(BASIN.east(2),JugcraftKinetics.IRON_SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS,Direction.Axis.X));
                var crank=BASIN.east(3);
                l.setBlockAndUpdate(crank,JugcraftKinetics.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING,Direction.WEST));
                ((HandCrankBlockEntity)l.getBlockEntity(crank)).addTurns(400);
                KineticNetworks.invalidate(l);
            });
            server.waitFor(s->s.overworld().getBlockState(BASIN).getValue(WorkshopBlock.LIT),100);
            HearthReview.photo(c,w,"pour",1.5,100.95,-2.6,0.6,100.6,-0.5);
            HearthReview.photo(c,w,"bank",4.8,101.4,-5,1,101,0);
            server.waitFor(s->!((WorkshopBlockEntity)s.overworld().getBlockEntity(BASIN)).getItem(OUTPUT).isEmpty(),240);
            c.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
