package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ModificationScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

public final class JuganismToolAreaReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("fill 1 79 2 12 79 14 minecraft:stone_bricks");
            server.runCommand("tp @p 6.5 80 11 180 20");
            server.runCommand("gamemode survival @p");
            context.waitTicks(15);
            var pos = new BlockPos(6, 80, 8);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlockAndUpdate(pos, Juganism.modificationStation.defaultBlockState());
                var bench = (ModificationStation.Bench)level.getBlockEntity(pos);
                var tool = new ItemStack(MekaEquipment.tool);
                for (int i = 0; i < 4; i++) {
                    BLASTING.change(level, tool, true);
                    FARMING.change(level, tool, true);
                }
                bench.setItem(0, tool);
                bench.setItem(1, new ItemStack(BLASTING.item()));
                s.getPlayerList().getPlayers().getFirst().openMenu(bench);
            });
            context.waitTicks(15);
            context.clickScreenButton("Blast 9x9");
            context.waitTicks(6);
            context.clickScreenButton("Farm 9x9");
            context.waitTicks(6);
            context.clickScreenButton("Farm Off");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((ModificationScreen)mc.gui.screen()).getMenu();
                if (BLASTING.radius(menu.equipment()) != 0 || FARMING.radius(menu.equipment()) != 1
                        || menu.busy() || menu.energy() != 0) throw new AssertionError("Tool areas did not sync");
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            context.waitTicks(2);
            context.takeScreenshot("meka_tool_areas");
            context.clickScreenButton("Blast Off");
            context.waitTicks(8);
            server.runOnServer(s -> {
                var bench = (ModificationStation.Bench)s.overworld().getBlockEntity(pos);
                if (BLASTING.radius(bench.getItem(0)) != 1 || FARMING.radius(bench.getItem(0)) != 1
                        || bench.running()) throw new AssertionError("Area controls did not commit to the tool");
            });
            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
