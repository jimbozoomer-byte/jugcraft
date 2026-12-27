package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.SolarHeatScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.presets.WorldPresets;


public final class JuganismSolarHeatReview implements FabricClientGameTest {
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
            server.runCommand("tp @p 15.7 85 15.5 122 14");
            context.waitTicks(25);
            server.runOnServer(s -> {
                var worldLevel = s.overworld();
                var b = Juganism.solarHeat;
                var state = b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                worldLevel.setBlockAndUpdate(RIG, state);
                b.setPlacedBy(worldLevel, RIG, state, null, new ItemStack(b));
                var plant = (SolarHeatEntity)worldLevel.getBlockEntity(RIG);
                for (int i = 0; i < 4; i++) plant.setItem(i, item("reflector"));
                plant.water.store(16_380_000L * SteamPlant.MB);
                plant.cold.store(21_800_000L * SteamPlant.MB);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(38);
            context.takeScreenshot("solar_heat");
            server.runCommand("tp @p 15.1 88 11.7 106 24");
            server.runCommand("time set 1500");
            context.waitTicks(12);
            context.takeScreenshot("morning");
            server.runCommand("time set 10500");
            context.waitTicks(12);
            context.takeScreenshot("evening");
            server.runCommand("tp @p 11.2 80 8.5 90 4");
            server.runCommand("time set noon");
            context.waitTicks(18);
            context.takeScreenshot("solar_console");
            server.runCommand("tp @p -2.2 80 8.5 -90 7");
            context.waitTicks(14);
            context.takeScreenshot("solar_ports");
            server.runCommand("tp @p 9.1 80 8.5 90 8");
            server.runCommand("gamemode creative @p");
            context.waitTicks(8);
            server.runOnServer(s -> {
                var plant = (SolarHeatEntity)s.overworld().getBlockEntity(RIG);
                if (plant.energy.getAmount() <= 0) throw new AssertionError("No generation " + plant.status + " " + plant.light);
                s.getPlayerList().getPlayers().getFirst().openMenu(plant);
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = ((SolarHeatScreen)mc.gui.screen()).getMenu();
                if (menu.exposure() != 25 || menu.hot() == 0 || menu.cold() + menu.hot() != 21_800_000
                        || !menu.tracksSun() || menu.getSlot(3).getItem().isEmpty())
                    throw new AssertionError("Solar display " + menu.status() + " " + menu.exposure());
            });
            context.takeScreenshot("solar_power");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 15.7 85 15.5 122 14");
            server.runOnServer(s -> {
                var plant = (SolarHeatEntity)s.overworld().getBlockEntity(RIG);
                plant.setItem(1, ItemStack.EMPTY);
                plant.setItem(3, ItemStack.EMPTY);
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (((SolarHeatEntity)mc.level.getBlockEntity(RIG)).panelMask() != 5)
                    throw new AssertionError("Reflector changes did not sync");
            });
            context.takeScreenshot("solar_refit");
            server.runCommand("gamemode creative @p");
            server.runCommand("item replace entity @p weapon.mainhand with jugcraft:solar_heat_generator");
            server.runOnServer(s -> s.overworld().destroyBlock(RIG, false));
            server.runCommand("tp @p 4.5 80 0.5 0 11.5");
            context.waitTicks(18);
            context.takeScreenshot("solar_preview");
            server.runCommand("setblock 6 80 6 minecraft:iron_block");
            context.waitTicks(10);
            context.takeScreenshot("solar_obstructed");
            server.runCommand("tp @p 4.5 80 0.5 0 -24");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                mc.gui.hud.getChat().clearMessages(false);
            });
            context.waitTicks(4);
            context.takeScreenshot("solar_item");
        }
    }
}
