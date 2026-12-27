package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.FusionScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismFusionGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismFissionGameTests.gas;

public final class JuganismFusionReview implements FabricClientGameTest {
    private static final BlockPos CENTER = new BlockPos(6, 82, 8);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 -1 26 79 24 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 -1 26 92 -1 minecraft:stone_bricks");
            server.runCommand("fill -4 85 -1 26 85 -1 minecraft:sea_lantern");
            server.runCommand("fill 2 79 4 11 79 12 minecraft:smooth_stone");
            server.runCommand("fill 10 80 8 10 81 8 minecraft:polished_andesite");
            server.runCommand("tp @p 12 80 16 144 -5");
            context.waitTicks(12);
            server.runOnServer(s -> {
                var rig = place(s.overworld(), CENTER);
                var player = s.getPlayerList().getPlayers().getFirst();
                rig.main().fit(player, new ItemStack(Juganism.hohlraum));
                supply(rig, gas("fusion_fuel"), 700);
                supply(rig, gas("deuterium"), 560);
                supply(rig, gas("tritium"), 460);
                supply(rig, FluidVariant.of(Fluids.WATER), 830_000);
                try (var tx = Transaction.openOuter()) {
                    if (rig.light().energy.insert(FusionPlant.START, tx) != FusionPlant.START)
                        throw new AssertionError("Powering the Laser");
                    tx.commit();
                }
                rig.main().toggle();
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(52);
            context.takeScreenshot("fusion_startup");
            context.waitTicks(92);
            server.runOnServer(s -> {
                var top = (FusionPlant)s.overworld().getBlockEntity(CENTER.above(2));
                if (!top.primed() || top.last() != 2) throw new AssertionError("No laser startup " + top.status() + " " + top.charge());
            });
            context.takeScreenshot("fusion");
            server.runCommand("tp @p 6.5 80 14.3 180 -9");
            context.waitTicks(22);
            context.takeScreenshot("fusion_core");
            server.runOnServer(s -> ((FusionPlant)s.overworld().getBlockEntity(CENTER.offset(-1, 0, 2)))
                    .inspect(s.getPlayerList().getPlayers().getFirst()));
            context.waitTicks(15);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof FusionScreen screen)) throw new AssertionError("Fusion panel");
                var menu = screen.getMenu();
                if (!menu.isPort() || menu.output() || menu.power() != 1_000_000 || !menu.primed() || !menu.enabled()
                        || menu.stored() + menu.amount(2) * 500_000L != 350_000_000L
                        || menu.amount(3) + menu.amount(4) != 830_000)
                    throw new AssertionError("Synced balances " + menu.stored() + " and " + menu.amount(2));
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 3);
            });
            context.waitTicks(32);
            context.takeScreenshot("fusion_panel");
            context.runOnClient(mc -> {
                var menu = (FusionMenu)mc.player.containerMenu;
                if (menu.rate() != 4 || menu.power() != 2_000_000) throw new AssertionError("Rate control");
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 1);
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = (FusionMenu)mc.player.containerMenu;
                if (menu.enabled() || menu.power() != 0) throw new AssertionError("Reactor pause");
                mc.gui.screen().onClose();
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
        }
    }
}
