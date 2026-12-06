package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.test.UtilityReview.*;

public final class AdapterReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -12 129 -12 12 129 12 jugcraft:millworks_tread");
            server.runCommand("fill -12 130 -2 12 136 -2 bricks");
            server.runCommand("fill -12 130 -1 12 130 -1 polished_deepslate");
            for(int x:new int[]{-6,-3,0,3,6})server.runCommand("setblock "+x+" 131 -1 lantern");
            server.runCommand("tp @p 2.5 130 3.5 180 21");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            w.getConnection().waitForChunksRender();
            var base=P.west(3);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var l=p.level();
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FactoryDiagnostics.DEBUGGER));
                for(var part:ExampleLines.all().get(7).parts()) {
                    var at=part.at(base,Rotation.NONE);
                    l.setBlockAndUpdate(at,part.state(Rotation.NONE));
                    var node=l.getBlockEntity(at);
                    if(node instanceof IndustrialHeat.Node n)n.owner=p.getUUID();
                    if(node instanceof WorkshopEngines.Node n)n.owner=p.getUUID();
                }
            });
            c.waitTicks(10);
            c.getInput().holdKey(o->o.keyShift);
            c.waitTicks(6);
            use(c,P.east(2));
            c.waitForScreen(LineMeterScreen.class);
            c.getInput().releaseKey(o->o.keyShift);
            server.runOnServer(s->((SimpleEnergyStorage)((MachineBlockEntity)s.overworld().getBlockEntity(base))
                    .energyFor(null)).setAmount(380000));
            c.waitFor(mc->mc.player.containerMenu instanceof LineMeter m && m.latest()!=null
                    && m.latest().station() instanceof LineStation.Exchange e && e.kind()==Conversion.WORKSHOP
                    && e.spent()>0 && e.credit()>0);
            c.waitTicks(105);
            shot(c,"exchange");
            press(c,"Connections");
            press(c,"West");
            shot(c,"drive_input");
            press(c,"Sent here");
            press(c,"East");
            shot(c,"drive_output");
            press(c,"Conversion");
            press(c,"Build guide");
            shot(c,"drive_plan");
            press(c,"Start + test");
            shot(c,"drive_check");
            press(c,"Alerts");
            press(c,"Basics");
            press(c,"Drives");
            press(c,"Magnet");
            shot(c,"magnet");
            close(c);
            c.getInput().pressKey(o->o.keyToggleGui);
            try {photo(c,w,"bench","4.1 130 5.2 141 15");}
            finally {c.getInput().pressKey(o->o.keyToggleGui);}
        }
    }
}
