package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.UtilityReview.*;
import io.github.jimbozoomer.jugcraft.agriculture.StockRelay;
import io.github.jimbozoomer.jugcraft.client.LinePlans;
import io.github.jimbozoomer.jugcraft.fluid.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;

public final class RelayReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -12 129 -8 12 129 8 jugcraft:millworks_tread");
            server.runCommand("fill -12 130 -3 12 137 -3 bricks");
            server.runCommand("fill -12 130 -2 12 130 -2 polished_deepslate");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runOnServer(s->{
                var l=s.overworld();
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                RelayGameTests.build(l,8,P.west(2),Rotation.NONE);
            });
            w.getConnection().waitForChunksRender();
            c.waitTicks(40);
            use(c,P);
            c.waitFor(mc->mc.player.containerMenu instanceof StockRelay.Menu,100);
            shot(c,"alarm_empty");
            press(c,"Power when low");
            press(c,"Full");
            c.runOnClient(mc->check(((StockRelay.Menu)mc.player.containerMenu).settings().equals(
                    new StockRelay.Setting(10,15,false)),"High mode reached server and came back"));
            server.runOnServer(s->{
                var t=(FluidTankBlockEntity)s.overworld().getBlockEntity(P.west(2));
                UtilityGameTests.fill(t,FluidVariant.of(Fluids.WATER),t.storage.getCapacity());
            });
            c.waitFor(mc->((StockRelay.Menu)mc.player.containerMenu).on(),100);
            shot(c,"alarm_full");
            press(c,"Build guides");
            c.waitForScreen(LinePlans.class);
            shot(c,"alarm_guide");
            press(c,"Refill");
            shot(c,"alarm_refill");
            close(c);
            server.runCommand("tp @p -0.1 130 3.6 175 19");
            c.waitTicks(12);
            c.runOnClient(mc->{mc.gui.hud.getChat().clearMessages(true);if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
            shot(c,"alarm_line");
            server.runCommand("tp @p 0.25 130 1.8 171 33");
            c.waitTicks(12);
            shot(c,"alarm_case");
            c.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        }
    }
}
