package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.MachineRotors;
import io.github.jimbozoomer.jugcraft.workshop.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.test.BatchPressGameTests.*;
import static io.github.jimbozoomer.jugcraft.test.CastingGameTests.stack;
import static io.github.jimbozoomer.jugcraft.test.QuestReview.*;
import static io.github.jimbozoomer.jugcraft.workshop.WorkshopBlockEntity.*;

public final class BatchPressReview implements FabricClientGameTest {
    private static final BlockPos ROOT=new BlockPos(0,100,0);
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            w.getConnection().waitForChunksRender();
            var server=w.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 0 102 -5");
            server.runCommand("time set 3000");
            server.runCommand("weather clear");
            server.runCommand("fill -20 99 -18 20 99 22 minecraft:smooth_stone");
            server.runCommand("fill -18 99 -3 18 99 -3 minecraft:deepslate_tiles");
            server.runCommand("fill -18 100 9 18 105 9 minecraft:bricks");
            for(int x=-16;x<=16;x+=4) {
                server.runCommand("fill "+x+" 100 8 "+x+" 106 8 minecraft:polished_basalt");
                server.runCommand("fill "+(x+1)+" 102 9 "+(x+3)+" 104 9 minecraft:light_blue_stained_glass");
            }
            server.runOnServer(s->{
                var m=install(s.overworld(),ROOT,Direction.NORTH);
                choose(m,"steel_plate");m.setItem(TOOL,stack("plate_die",1));m.setItem(0,stack("steel_ingot",32));
            });
            c.getInput().pressKey(InputConstants.KEY_F1);
            HearthReview.photo(c,w,"press_idle",2.8,101,-4,-.5,101.5,1);
            server.runOnServer(s->drive(s.overworld(),ROOT,Direction.EAST));
            server.waitFor(s->s.overworld().getBlockState(ROOT).getValue(WorkshopBlock.LIT),100);
            HearthReview.photo(c,w,"press_front",.2,100.05,-3.8,-.45,101.45,.65);
            var spins=new ArrayList<List<Float>>();
            for(int i=0;i<10;i++) {
                c.runOnClient(mc->spins.add(MachineRotors.extract(mc.level.getBlockEntity(ROOT),0).stream().map(MachineRotors.Spin::angle).toList()));
                c.waitTicks(2);
            }
            for(int i=0;i<2;i++) {
                int part=i;
                if(spins.stream().map(row->row.get(part)).distinct().count()<4)throw new AssertionError("Drive stalled "+spins);
            }
            HearthReview.photo(c,w,"press_drive",3.5,101.35,-3.6,-.3,101.5,.85);
            HearthReview.photo(c,w,"press_back",-3.6,101.25,5,-.5,101.5,1);
            c.getInput().pressKey(InputConstants.KEY_F1);
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 0 100 -3 0 0");
            server.runOnServer(s->s.getPlayerList().getPlayers().getFirst().openMenu((BatchPressEntity)s.overworld().getBlockEntity(ROOT)));
            await(c,"Cancel");
            c.runOnClient(mc->{mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);});
            c.waitTicks(6);c.takeScreenshot("press_running");
            back(c);
            server.waitFor(s->((BatchPressEntity)s.overworld().getBlockEntity(ROOT)).getItem(OUTPUT).getCount()>=4,160);
        }
    }
}
