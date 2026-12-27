package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.RefineryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismRefineryReview implements FabricClientGameTest {
    private static final BlockPos START = new BlockPos(5, 80, 10);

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
            server.runCommand("tp @p 5 80 14 181 24");
            server.runCommand("fill 3 79 7 14 79 11 minecraft:smooth_stone");
            server.runCommand("setblock 14 80 9 minecraft:barrel");
            server.runCommand("item replace entity @p weapon.mainhand with jugcraft:ore_refinery_controller");
            context.waitTicks(16);
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(6);
            context.takeScreenshot("refinery_preview");
            server.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
            context.waitTicks(5);
            server.runOnServer(s -> {
                var worldLevel = s.overworld();
                for (var site : RefineryLayout.plan(Direction.SOUTH, 0, true)) {
                    if (!site.state().isAir()) worldLevel.setBlockAndUpdate(START.offset(site.offset()), site.state());
                }
                var actor = s.getPlayerList().getPlayers().getFirst();
                var unit = (RefineryEntity)worldLevel.getBlockEntity(START);
                unit.initialize(actor, 5);
                if (!unit.form(worldLevel)) throw new AssertionError("Assembly " + unit.layout.fault + " " + unit.layout.problem);
                unit.energy.setAmount(11_700_000);
                for (int i = 0; i < 4; i++) unit.tanks[i] = RefineryEntity.MB * RefineryEntity.capacity(i) * (i + 3) / 7;
            });
            context.waitTicks(26);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var part : RefineryBlock.Part.values()) for (var state : part.block().getStateDefinition().getPossibleStates())
                    if (models.get(state) == models.missingModel()) throw new AssertionError("Missing " + state);
            });
            server.runCommand("tp @p 15 83 19 148 15");
            context.waitTicks(12);
            context.takeScreenshot("refinery_front");
            server.runCommand("tp @p 4 83 2.5 -36 17");
            context.waitTicks(12);
            context.takeScreenshot("refinery_back");
            server.runCommand("tp @p 5 80 14 171 6");
            context.waitTicks(6);
            server.runOnServer(s -> {
                var actor = s.getPlayerList().getPlayers().getFirst();
                var unit = (RefineryEntity)s.overworld().getBlockEntity(START);
                unit.ore.setItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_ORE, 48));
                unit.ore.setItem(1, new ItemStack(net.minecraft.world.item.Items.RAW_GOLD, 21));
                unit.ore.setItem(2, new ItemStack(net.minecraft.world.item.Items.DIAMOND_ORE, 6));
                unit.ore.setItem(3, new ItemStack(net.minecraft.world.item.Items.DEEPSLATE_COPPER_ORE, 18));
                if (!unit.open(actor, START)) throw new AssertionError("Cannot open refinery");
            });
            context.waitTicks(54);
            // Running amount and client view must agree through the normal menu sync.
            server.runOnServer(s -> {
                var u = (RefineryEntity)s.overworld().getBlockEntity(START);
                if (u.job == null || u.job.quantity() != 240) throw new AssertionError("Server refinery " + u.status
                        + " " + u.formed + " " + u.job + " " + u.layout.fault + " " + u.layout.problem + " "
                        + u.energy.getAmount() + " " + java.util.Arrays.toString(u.tanks) + " " + u.ore);
            });
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof RefineryScreen screen) || !screen.getMenu().formed()
                        || screen.getMenu().quantity() != 240) throw new AssertionError("No ore processing");
            });
            context.takeScreenshot("refinery_home");
            context.clickScreenButton("Always off");
            context.waitTicks(5);
            context.clickScreenButton("x3");
            context.waitTicks(5);
            context.clickScreenButton("Tanks");
            context.waitTicks(4);
            context.takeScreenshot("refinery_tanks");
            context.clickScreenButton("Link");
            context.waitTicks(4);
            context.clickScreenButton("Local port");
            context.waitTicks(4);
            context.clickScreenButton(">");
            context.waitTicks(6);
            context.takeScreenshot("refinery_network");
            context.clickScreenButton("Stats");
            context.waitTicks(140);
            context.takeScreenshot("refinery_stats");
            server.runOnServer(s -> {
                var unit = (RefineryEntity)s.overworld().getBlockEntity(START);
                if (!unit.fallback || unit.maximum != 3 || unit.frequency != 1 || unit.route != RefineryEntity.Route.QIO
                        || unit.produced < 240) throw new AssertionError("Screen controls or delivery " + unit.status + " " + unit.produced);
            });
        }
    }
}
