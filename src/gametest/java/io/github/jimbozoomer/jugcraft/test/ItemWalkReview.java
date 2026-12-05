package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.LineMeterScreen;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.test.UtilityReview.*;

public final class ItemWalkReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -10 129 -5 10 129 6 polished_deepslate");
            server.runCommand("fill -10 130 -2 10 136 -2 bricks");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FactoryDiagnostics.DEBUGGER));
                p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.APPLE));
                ItemWalkGameTests.line(s.overworld(),P);
            });
            w.getConnection().waitForChunksRender();
            c.waitTicks(20);
            c.getInput().holdKey(o->o.keyShift);
            c.waitTicks(6);use(c,P);
            c.waitForScreen(LineMeterScreen.class);
            c.getInput().releaseKey(o->o.keyShift);
            press(c,"Connections");press(c,"East");shot(c,"cargo_connections");
            press(c,"Items");press(c,"Pin route");shot(c,"cargo_filter");
            server.runOnServer(s->((net.minecraft.world.Container)s.overworld().getBlockEntity(P.east(2)))
                    .setItem(0,new ItemStack(Items.APPLE)));
            press(c,"Refresh");press(c,"Pin route");shot(c,"cargo_sorted");
            close(c);
            server.runCommand("fill -10 129 7 10 129 12 polished_deepslate");
            server.runCommand("setblock 4 130 5 polished_deepslate");
            photo(c,w,"cargo_path","4.5 131 5.5 152 20");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runOnServer(s->PowerWalkGameTests.line(s.overworld(),P));
            c.waitTicks(15);
            c.getInput().holdKey(o->o.keyShift);
            c.waitTicks(6);use(c,P);
            c.waitForScreen(LineMeterScreen.class);
            c.getInput().releaseKey(o->o.keyShift);
            press(c,"Connections");press(c,"East");press(c,"Power");
            press(c,">");shot(c,"power_store");
            press(c,">");press(c,"Pin route");shot(c,"power_branch");
            close(c);
            server.runCommand("fill -2 130 4 -2 132 4 polished_deepslate");
            photo(c,w,"power_path","-1.5 133 4.5 216 37");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runOnServer(s->ShaftWalkGameTests.line(s.overworld(),P));
            c.waitTicks(15);
            c.getInput().holdKey(o->o.keyShift);
            c.waitTicks(6);use(c,P,5.0/16); // The crank face is recessed three pixels.
            c.waitForScreen(LineMeterScreen.class);
            c.getInput().releaseKey(o->o.keyShift);
            press(c,"Connections");press(c,"East");press(c,"Shaft");
            press(c,"Pin route");shot(c,"shaft_belt");
            close(c);
            server.runCommand("fill 6 130 7 6 131 7 polished_deepslate");
            photo(c,w,"shaft_path","6.5 132 7.5 142 20");
        }
    }
}
