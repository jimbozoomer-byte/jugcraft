package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.FissionScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.SteamScreen;
import io.github.jimbozoomer.jugcraft.test.JuganismSteamGameTests;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismFissionReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(6, 80, 8);
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 4 79 8 8 79 8 minecraft:smooth_stone");


            server.runCommand("tp @p 10.2 80 15 149 -9");
            server.runCommand("fill -3 83 4 23 83 4 minecraft:sea_lantern");
            server.runCommand("fill 5 79 7 12 79 11 minecraft:polished_andesite");
            server.runCommand("setblock 10 80 9 jugcraft:radioactive_waste_barrel[facing=south]");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var rig = JuganismFissionGameTests.place(s.overworld(), RIG);
                rig.fill(12500, 2350000);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(21);
            context.takeScreenshot("reactor");
            server.runCommand("tp @p 7.5 80 12.4 180 0");
            context.waitTicks(8);
            server.runOnServer(s -> ((FissionPlant)s.overworld().getBlockEntity(RIG.offset(1, 1, 2)))
                    .inspect(s.getPlayerList().getPlayers().getFirst()));
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof FissionScreen screen)) throw new AssertionError("Valve panel");
                var menu = screen.getMenu();
                if (menu.enabled() || menu.amount(1) != 2350000 || menu.capacity(2) != 7200000
                        || menu.mode() != FissionBlock.Mode.WATER) throw new AssertionError("Initial gauge sync");
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 2);
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            });
            context.waitTicks(37);
            context.runOnClient(mc -> {
                var menu = ((FissionScreen)mc.gui.screen()).getMenu();
                if (menu.status() != FissionPlant.Status.RUNNING || menu.flow() != 2000
                        || menu.amount(3) <= 0 || menu.amount(2) != 1000 * menu.amount(3))
                    throw new AssertionError("Bad outputs " + menu.flow() + " " + menu.status());
            });
            context.takeScreenshot("reactor_panel");
            server.runCommand("setblock 5 82 9 minecraft:redstone_block");
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = ((FissionScreen)mc.gui.screen()).getMenu();
                if (menu.status() != FissionPlant.Status.REDSTONE || menu.flow() != 0)
                    throw new AssertionError("Power pause");
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 3);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((FissionScreen)mc.gui.screen()).getMenu();
                if (menu.mode() != FissionBlock.Mode.STEAM) throw new AssertionError("Port switch");
            });
            context.takeScreenshot("reactor_paused");
            server.runCommand("setblock 7 82 10 minecraft:air");
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof FissionScreen) throw new AssertionError("Still open after removal");
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            var second = RIG.east(7);
            var boiler = second.east(5);
            server.runCommand("tp @p 14.5 80 12.4 180 0");
            server.runOnServer(s -> {
                var rig = JuganismFissionGameTests.place(s.overworld(), second);
                rig.water().inspect(s.getPlayerList().getPlayers().getFirst());
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = ((FissionScreen)mc.gui.screen()).getMenu();
                if (!menu.canSwitchCoolant() || menu.sodium()) throw new AssertionError("Empty selector");
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 4);
            });
            context.waitTicks(8);
            server.runOnServer(s -> {
                var level = s.overworld();
                var reactor = ((FissionPlant)level.getBlockEntity(second.offset(1, 1, 2))).resolve();
                if (!reactor.sodium()) throw new AssertionError("Server did not switch coolant");
                long mb = SteamPlant.MB;
                var pack = new ItemStack(Juganism.fissionPort);
                pack.set(Juganism.fissionContents, new FissionPlant.Contents(9200*mb, 2200000*mb, 600000*mb, 3000*mb, true));
                reactor.applyComponentsFromItemStack(pack);
                reactor.resolve();
                reactor.toggle();
            });
            context.waitTicks(20);
            context.runOnClient(mc -> {
                var menu = ((FissionScreen)mc.gui.screen()).getMenu();
                if (!menu.sodium() || menu.canSwitchCoolant() || menu.flow() != 10_000)
                    throw new AssertionError("Sodium flow mismatch");
            });
            context.takeScreenshot("reactor_sodium");
            server.runCommand("setblock 14 82 10 minecraft:air");
            context.waitTicks(10);
            server.runCommand("tp @p 19.5 80 12.4 180 0");
            server.runOnServer(s -> {
                var level = s.overworld();
                var inlet = JuganismSteamGameTests.boiler(level, boiler);
                var hot = JuganismFissionGameTests.coolantValve(level, boiler.offset(0, 3, 1), false);
                JuganismFissionGameTests.coolantValve(level, boiler.offset(0, 1, 1), true);
                var master = inlet.resolve();
                var pack = new ItemStack(Juganism.boilerValve);
                long mb = SteamPlant.MB;
                pack.set(Juganism.steamContents, new SteamPlant.Contents(222000*mb, 1650000*mb, 0, 0, 124000*mb, 2880000*mb));
                master.applyComponentsFromItemStack(pack);
                hot.inspect(s.getPlayerList().getPlayers().getFirst());
            });
            context.waitTicks(16);
            context.runOnClient(mc -> {
                var menu = ((SteamScreen)mc.gui.screen()).getMenu();
                if (menu.selectedGauge() != 2 || menu.amount(2) != 124000 || menu.amount(3) != 2880000
                        || menu.capacity(3) != 2880000 || menu.amount(0) != 222000)
                    throw new AssertionError("Four boiler gauges did not synchronize");
            });
            context.takeScreenshot("boiler_sodium_return");
        }
    }
}
