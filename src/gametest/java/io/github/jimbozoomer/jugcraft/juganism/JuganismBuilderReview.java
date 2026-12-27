package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.BlueprintBuilderScreen;
import io.github.jimbozoomer.jugcraft.blueprint.Blueprint;
import io.github.jimbozoomer.jugcraft.blueprint.BlueprintLibrary;
import io.github.jimbozoomer.jugcraft.blueprint.JugcraftBlueprints;
import io.github.jimbozoomer.jugcraft.blueprint.SurveyStakeBlockEntity;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Rotation;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismBuilderReview implements FabricClientGameTest {
    private static final BlockPos START = new BlockPos(8, 80, 12);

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
            server.runCommand("fill -4 80 1 24 86 1 minecraft:stone_bricks");
            server.runCommand("fill -4 82 1 24 82 1 minecraft:cut_copper");
            server.runCommand("fill -4 80 2 -4 86 19 minecraft:stone_bricks");
            server.runCommand("fill 6 79 9 10 79 14 minecraft:smooth_stone");
            server.runCommand("tp @p 10.4 80 10.3 41 16");
            server.runOnServer(s -> {
                var level = s.overworld();
                var actor = s.getPlayerList().getPlayers().getFirst();
                var state = Juganism.blueprintBuilder.defaultBlockState();
                level.setBlockAndUpdate(START, state);
                Juganism.blueprintBuilder.setPlacedBy(level, START, state, actor, new ItemStack(Juganism.blueprintBuilder));
                var unit = (BlueprintBuilderEntity) level.getBlockEntity(START);
                var origin = START.north(4);
                level.setBlockAndUpdate(origin, JugcraftBlueprints.STAKE.defaultBlockState());
                var stake = (SurveyStakeBlockEntity) level.getBlockEntity(origin);
                String json = """
                        {"format":1, "name":"Workshop shelter", "palette":{"P":"minecraft:spruce_planks",
                        "B":"minecraft:stone_bricks","G":"minecraft:glass","L":"minecraft:spruce_log"},
                        "layers":[["BBBBB"],["LPPPL"],["LGGGL"],["LPPPL"],["PPPPP"]], "anchor":[2,0,2]}
                        """;
                try {
                    stake.setup(BlueprintLibrary.importText(s, json).id, Rotation.NONE, actor.getUUID());
                } catch (Blueprint.Invalid bad) {
                    throw new AssertionError(bad.getMessage());
                }
                unit.energy.setAmount(6_144_000);
                unit.setItem(0, new ItemStack(Items.SPRUCE_PLANKS, 32));
                unit.setItem(1, new ItemStack(Items.STONE_BRICKS, 24));
                unit.setItem(2, new ItemStack(Items.SPRUCE_LOG, 12));
                var tablet = new ItemStack(Juganism.energyTablet);
                Chargeable.setEnergy(tablet, 400_000);
                unit.setItem(BlueprintBuilderEntity.BATTERY, tablet);
                unit.setChanged();
            });
            context.waitTicks(28);
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var variant : Juganism.blueprintBuilder.getStateDefinition().getPossibleStates())
                    if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("builder_machine");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .openMenu((BlueprintBuilderEntity) s.overworld().getBlockEntity(START)));
            context.waitTicks(12);
            context.takeScreenshot("builder_ready");
            context.clickScreenButton("Speed 3");
            context.waitTicks(6);
            context.clickScreenButton("Speed 1");
            context.waitTicks(6);
            context.clickScreenButton("Build");
            context.waitTicks(35);
            context.takeScreenshot("builder_active");
            context.waitTicks(100);
            context.takeScreenshot("builder_missing");
            context.runOnClient(mc -> {
                var menu = ((BlueprintBuilderScreen) mc.gui.screen()).getMenu();
                if (!menu.requested().is(Items.GLASS) || menu.progress() != 11 || menu.total() != 25)
                    throw new AssertionError("Expected glass at 11 / 25, got " + menu.status() + " at " + menu.progress());
            });
            server.runOnServer(s -> ((BlueprintBuilderEntity) s.overworld().getBlockEntity(START))
                    .setItem(3, new ItemStack(Items.GLASS, 8)));
            context.waitTicks(6);
            context.clickScreenButton("Retry");
            context.waitTicks(12);
            context.runOnClient(mc -> ((BlueprintBuilderScreen) mc.gui.screen()).onClose());
            server.runCommand("tp @p 11.4 80 14 155 2");
            context.waitTicks(35);
            context.takeScreenshot("builder_survey");
            context.waitTicks(113);
            server.runOnServer(s -> {
                var unit = (BlueprintBuilderEntity) s.overworld().getBlockEntity(START);
                if (unit.status() != BlueprintBuilderEntity.Status.COMPLETE || unit.energy.getAmount() != 6_019_000)
                    throw new AssertionError("Incomplete build " + unit.status() + " at " + unit.progress());
            });
            context.takeScreenshot("builder_result");
        }
    }
}
