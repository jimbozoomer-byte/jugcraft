package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ConstructorScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismConstructorReview implements FabricClientGameTest {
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
            server.runCommand("fill -4 80 1 24 87 1 minecraft:stone_bricks");
            server.runCommand("fill -4 83 1 24 83 1 minecraft:cut_copper");
            server.runCommand("fill 5 79 7 11 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 6 82 15 201 20");



            server.runOnServer(s -> {
                var level = s.overworld();
                var actor = s.getPlayerList().getPlayers().getFirst();
                var state = Juganism.constructor.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlockAndUpdate(START, state);
                Juganism.constructor.setPlacedBy(level, START, state, actor, new ItemStack(Juganism.constructor));
                var unit = (ConstructorEntity)level.getBlockEntity(START);
                var c = ConstructorPlan.Config.initial(ConstructorPlan.Kind.BOILER);
                unit.replan(new ConstructorPlan.Config(c.kind(), 5, 7, 5, 1, 4, ConstructorPlan.GLASS, 2, 0xe4));
                unit.energy.setAmount(3050000);
                unit.gear.setItem(2, new ItemStack(Juganism.energyUpgrade, 3));
                for (var e : unit.plan.bill.entrySet()) unit.deposit(new ItemStack(e.getKey(), e.getValue()), false);
                unit.setChanged();
            });
            context.waitTicks(26);
            server.runCommand("tp @p 7.25 80 15 210 14");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var variant : Juganism.constructor.getStateDefinition().getPossibleStates())
                    if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("constructor_machine");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((ConstructorEntity)s.overworld().getBlockEntity(START)));
            context.waitTicks(14);
            context.takeScreenshot("constructor_ready");
            context.clickScreenButton("Plan");
            context.waitTicks(4);
            context.takeScreenshot("constructor_plan");
            context.clickScreenButton("Back");
            context.waitTicks(4);
            context.clickScreenButton("Preview");
            context.waitTicks(5);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof ConstructorScreen screen) || screen.getMenu().missing() > 0)
                    throw new AssertionError("Supply missing");
                screen.onClose();
            });
            server.runCommand("tp @p 3 80 16 215 -8");
            context.waitTicks(12);
            context.takeScreenshot("constructor_survey");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((ConstructorEntity)s.overworld().getBlockEntity(START)));
            context.waitTicks(12);
            context.clickScreenButton("Build");
            context.waitTicks(6);
            context.runOnClient(mc -> ((ConstructorScreen)mc.gui.screen()).onClose());
            context.waitTicks(59);
            context.takeScreenshot("constructor_work");
            context.waitTicks(100);
            context.runOnClient(mc -> {
                if (io.github.jimbozoomer.jugcraft.client.juganism.ConstructorRenderer.active(START))
                    io.github.jimbozoomer.jugcraft.client.juganism.ConstructorRenderer.toggle(START);
            });
            context.waitTicks(5);
            context.takeScreenshot("constructor_built");
            server.runOnServer(s -> {
                var unit = (ConstructorEntity)s.overworld().getBlockEntity(START);
                if (unit.status != ConstructorEntity.Status.DONE) throw new AssertionError("Incomplete " + unit.status);
                s.getPlayerList().getPlayers().getFirst().openMenu(unit);
            });
            context.waitTicks(10);
            context.clickScreenButton("Dismantle");
            context.waitTicks(4);
            context.clickScreenButton("Confirm removal");
            context.waitTicks(105);
            server.runOnServer(s -> {
                var unit = (ConstructorEntity)s.overworld().getBlockEntity(START);
                if (unit.status != ConstructorEntity.Status.IDLE || unit.missing() != 0 || unit.fitted != 0)
                    throw new AssertionError("Incomplete removal " + unit.status + " " + unit.fitted);
            });
        }
    }
}
