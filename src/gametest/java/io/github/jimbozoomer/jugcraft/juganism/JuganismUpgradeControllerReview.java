package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.UpgradeControllerScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismUpgradeControllerReview implements FabricClientGameTest {
    private static final BlockPos START = new BlockPos(8, 80, 9);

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
            server.runCommand("fill -4 80 5 24 87 5 minecraft:stone_bricks");
            server.runCommand("fill -4 83 5 24 83 5 minecraft:cut_copper");
            server.runCommand("fill 5 79 7 11 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 6 82 15 201 20");


            server.runOnServer(s -> {
                var level = s.overworld();
                var actor = s.getPlayerList().getPlayers().getFirst();
                level.setBlockAndUpdate(START, Juganism.upgradeController.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                var unit = (UpgradeControllerEntity)level.getBlockEntity(START);
                if (!unit.assign(actor)) throw new AssertionError("No controller access");
                unit.energy.setAmount(153000);
                unit.stock[0] = 36;
                unit.stock[1] = 6;
                unit.stock[2] = 104;
                unit.stock[5] = 4;
                unit.stock[8] = 12;
                unit.equipment.setItem(1, new ItemStack(Juganism.speedUpgrade, 2));
                unit.setChanged();
                for (int offset : new int[]{-3, -2, -1, 1, 2, 3}) {
                    var station = offset < 0 ? Juganism.Station.SMELTER : offset == 1 ? Juganism.Station.CHAMBER : Juganism.Station.CRUSHER;
                    level.setBlockAndUpdate(START.east(offset), station.block.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                }
            });
            context.waitTicks(32);
            server.runCommand("tp @p 7.25 80 11.6 210 26");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var variant : Juganism.upgradeController.getStateDefinition().getPossibleStates())
                    if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("controller_lineup");
            server.runOnServer(s -> {
                var unit = (UpgradeControllerEntity)s.overworld().getBlockEntity(START);
                s.getPlayerList().getPlayers().getFirst().openMenu(unit);
            });
            context.waitTicks(14);
            context.takeScreenshot("controller_ready");
            context.clickScreenButton("Scan");
            context.waitTicks(12);
            server.runOnServer(s -> {
                var actor = s.getPlayerList().getPlayers().getFirst();
                var menu = (UpgradeControllerMenu)actor.containerMenu;
                if (menu.rows() != 3 || !menu.scanned()) throw new AssertionError("Scan failed");
                for (int i = 0; i < 3; i++) {
                    menu.clickMenuButton(actor, UpgradeControllerMenu.TOGGLE + i);
                    for (int n = 0; n <= i; n++) menu.clickMenuButton(actor, UpgradeControllerMenu.MORE + i);
                }
            });
            context.waitTicks(7);
            context.takeScreenshot("controller_targets");
            context.clickScreenButton("Apply");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var actor = s.getPlayerList().getPlayers().getFirst();
                var menu = (UpgradeControllerMenu)actor.containerMenu;
                if (menu.stock(0) >= 36 || menu.demand() > 0) throw new AssertionError("Application failed");
                menu.clickMenuButton(actor, UpgradeControllerMenu.LESS + 1);
            });
            context.waitTicks(6);
            context.takeScreenshot("controller_warning");
            context.clickScreenButton("Apply");
            context.waitTicks(12);
            context.clickScreenButton("More");
            context.waitTicks(4);
            context.takeScreenshot("controller_more");
            context.clickScreenButton("Range");
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof UpgradeControllerScreen screen)
                        || screen.getMenu().returning() > 0 || screen.getMenu().demand() > 0)
                    throw new AssertionError("Incomplete recovery");
                screen.onClose();
            });
            server.runCommand("tp @p 8.5 87 23.5 180 23");
            context.waitTicks(12);
            context.takeScreenshot("controller_range");
        }
    }
}
