package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ForgeScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.EngineeringForge.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class JuganismForgeReview implements FabricClientGameTest {
    private static BlockPos at(int index) { return new BlockPos(10 - index % 5, index < 5 ? 81 : 80, 8); }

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
            server.runCommand("tp @p 8.5 80 12.8 180 10");
            server.runOnServer(s -> {
                for (int i = 0; i < 10; i++) {
                    var forge = Juganism.FORGES.get(i);
                    s.overworld().setBlockAndUpdate(at(i), forge.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                }
            });
            context.waitTicks(40);
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(4);
            context.takeScreenshot("forge_lineup");
            server.runCommand("tp @p 8.5 80 11.5 180 8");
            context.waitTicks(8);
            server.runOnServer(s -> {
                var forge = (ForgeEntity)s.overworld().getBlockEntity(at(0));
                forge.energy.setAmount(80_000);
                forge.setItem(0, new ItemStack(Items.REDSTONE_BLOCK, 5));
                forge.setItem(1, item("enriched_diamond").copyWithCount(7));
                forge.setItem(input(0), new ItemStack(Items.IRON_BLOCK, 3));
                s.getPlayerList().getPlayers().getFirst().openMenu(forge);
            });
            context.waitTicks(18);
            context.runOnClient(mc -> {
                var menu = ((ForgeScreen)mc.gui.screen()).getMenu();
                if (menu.balance(1) != 560 || menu.cost(2) != 360 || menu.yieldCount() != 9 || menu.stored() != 80_000)
                    throw new AssertionError("Alloy batch or cost lost in sync");
            });
            context.takeScreenshot("alloy_shortage");
            server.runOnServer(s -> {
                var forge = (ForgeEntity)s.overworld().getBlockEntity(at(0));
                forge.setItem(2, item("enriched_refined_obsidian").copyWithCount(10));
                forge.setItem(SPEED, new ItemStack(Juganism.speedUpgrade, 4));
                forge.setItem(ECONOMY, new ItemStack(Juganism.energyUpgrade, 4));
            });
            context.waitTicks(58);
            context.takeScreenshot("atomic_alloy");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(4);
            server.runOnServer(s -> {
                var forge = (ForgeEntity)s.overworld().getBlockEntity(at(9));
                forge.energy.setAmount(360_000);
                forge.setItem(input(0), item("osmium_ingot").copyWithCount(18));
                forge.setItem(0, new ItemStack(Items.REDSTONE_BLOCK, 9));
                for (int i = 1; i <= 3; i++) forge.setItem(i, new ItemStack(ForgeRecipes.alloy(i), 48));
                s.getPlayerList().getPlayers().getFirst().openMenu(forge);
            });
            context.waitTicks(15);
            context.clickScreenButton("Split");
            context.waitTicks(75);
            context.runOnClient(mc -> {
                var menu = ((ForgeScreen)mc.gui.screen()).getMenu();
                if (menu.draw() != 900 || !menu.distributing() || menu.progress(8) == 0 || menu.working() != 9)
                    throw new AssertionError("Missing circuit lines or JE/t");
            });
            context.takeScreenshot("circuit_factory");
            context.waitTicks(140);
            context.takeScreenshot("ultimate_circuits");
            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
