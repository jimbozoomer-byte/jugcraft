package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.LargeGeneratorScreen;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGenerationGameTests.place;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.presets.WorldPresets;


public final class JuganismWindTowerReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(4, 80, 8);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -34 79 -27 42 79 40 minecraft:grass_block");
            server.runCommand("fill -2 79 2 10 79 14 minecraft:polished_deepslate");
            server.runCommand("fill 0 79 4 8 79 12 minecraft:smooth_stone");
            server.runCommand("fill 2 79 13 6 79 31 minecraft:stone_bricks");
            server.runCommand("tp @p 22 100 48 156 -5");
            context.waitTicks(25);
            server.runOnServer(s -> place(s.overworld(), RIG, Juganism.largeWind, Direction.SOUTH));
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(25);
            context.takeScreenshot("wind_tower");
            context.waitTicks(6);
            context.takeScreenshot("wind_spin");
            server.runCommand("tp @p 11.8 112.8 21 150 0");
            context.waitTicks(13);
            context.takeScreenshot("wind_hub");
            server.runCommand("tp @p 6.3 80 1.1 26 3");
            context.waitTicks(17);
            context.takeScreenshot("wind_console");
            server.runCommand("tp @p 4.5 80 3.55 0 0");
            server.runCommand("gamemode creative @p");
            context.waitTicks(8);
            server.runOnServer(s -> {
                var tower = (LargeGeneratorEntity)s.overworld().getBlockEntity(RIG);
                if (tower.energy.getAmount() <= 0) throw new AssertionError("No wind " + tower.wind);
                tower.energy.setAmount(24_567_000);
                s.getPlayerList().getPlayers().getFirst().openMenu(tower);
            });
            context.waitTicks(9);
            context.runOnClient(mc -> {
                var menu = ((LargeGeneratorScreen)mc.gui.screen()).getMenu();
                if (menu.kind() != LargeGeneratorBlock.Kind.WIND || menu.getSlot(0).isActive()
                        || menu.generated() != menu.ambient() || menu.ambient() < 2_250_000)
                    throw new AssertionError("Turbine display " + menu.status() + " " + menu.ambient());
            });
            context.takeScreenshot("wind_output");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(5);
            server.runCommand("item replace entity @p weapon.mainhand with jugcraft:large_wind_generator");
            server.runOnServer(s -> s.overworld().destroyBlock(RIG, false));
            server.runCommand("tp @p 4.5 80 0.5 0 11.5");
            context.waitTicks(18);
            context.takeScreenshot("wind_preview");
            server.runCommand("setblock 6 80 6 minecraft:iron_block");
            context.waitTicks(10);
            context.takeScreenshot("wind_obstructed");
            server.runCommand("tp @p 4.5 80 0.5 0 -24");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                mc.gui.hud.getChat().clearMessages(false);
            });
            context.waitTicks(4);
            context.takeScreenshot("wind_item");
        }
    }
}
