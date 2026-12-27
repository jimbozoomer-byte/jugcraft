package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.OverclockScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockBlock.Tier;

public final class JuganismOverclockReview implements FabricClientGameTest {
    private static final BlockPos LOCAL = new BlockPos(5, 80, 10), ZONE = new BlockPos(11, 80, 10);

    private void load(ServerLevel world, BlockPos pos, Juganism.Station kind, ItemStack input) {
        world.setBlockAndUpdate(pos, kind.block.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
        var target = (WorkshopEntity)world.getBlockEntity(pos);
        target.setItem(target.workshop.energySlot(), new ItemStack(Juganism.energyUpgrade, 8));
        target.energy().setAmount(150_000);
        target.setItem(0, input);
    }

    private void edit(ClientGameTestContext context, int key, String value) {
        context.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof OverclockScreen screen)) throw new AssertionError("No clock menu");
            ClientPlayNetworking.send(new OverclockMenu.Edit(screen.getMenu().containerId, key, value));
        });
        context.waitTicks(6);
    }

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
            server.runCommand("fill 2 79 8 14 79 11 minecraft:smooth_stone");
            server.runCommand("tp @p 8 83 19 180 17");
            server.runOnServer(s -> {
                var level = s.overworld();
                var actor = s.getPlayerList().getPlayers().getFirst();
                for (var tier : Tier.values()) {
                    var pos = tier.zone() ? ZONE : tier == Tier.SUPRAQUANTUM ? LOCAL : new BlockPos(3 + tier.ordinal(), 82, 6);
                    var state = tier.block().defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
                    level.setBlockAndUpdate(pos, state);
                    if (tier.zone()) EngineeringShell.place(OverclockBlock.Zone.SHELL, level, pos, state);
                    var unit = (OverclockEntity)level.getBlockEntity(pos);
                    unit.assign(actor);
                    unit.energy.setAmount(tier.capacity * 7 / 8);
                }
                load(level, LOCAL.east(), Juganism.Station.SMELTER, new ItemStack(Items.RAW_COPPER, 64));
                load(level, LOCAL.west(), Juganism.Station.CHAMBER, new ItemStack(Items.IRON_ORE, 64));
                load(level, ZONE.east(2), Juganism.Station.SMELTER, new ItemStack(Items.RAW_GOLD, 64));
                load(level, ZONE.west(2), Juganism.Station.CHAMBER, new ItemStack(Items.IRON_ORE, 64));
            });
            context.waitTicks(20);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var tier : Tier.values()) for (var state : tier.block().getStateDefinition().getPossibleStates())
                    if (models.get(state) == models.missingModel()) throw new AssertionError("Missing " + state);
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(4);
            context.takeScreenshot("clock_lineup");
            context.getInput().pressKey(options -> options.keyToggleGui);
            server.runCommand("tp @p 5.5 80 13.5 180 14");
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (OverclockEntity)s.overworld().getBlockEntity(LOCAL)));
            context.waitTicks(9);
            context.clickScreenButton("Faster");
            context.waitTicks(7);
            context.takeScreenshot("clock_faces");
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof OverclockScreen panel) || panel.getMenu().speed() != 32
                        || panel.getMenu().cost() != 6200) throw new AssertionError("Face work or speed");
                panel.onClose();
            });
            // Let the server receive the close before opening the next container.
            context.waitTicks(6);
            server.runCommand("tp @p 11.5 80 13.5 180 14");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (OverclockEntity)s.overworld().getBlockEntity(ZONE)));
            context.waitTicks(9);
            context.clickScreenButton("Config");
            context.waitTicks(4);
            edit(context, OverclockMenu.RADIUS, "3");
            edit(context, OverclockMenu.RULE, "@jugcraft");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var machine = (OverclockEntity)s.overworld().getBlockEntity(ZONE);
                if (!(player.containerMenu instanceof OverclockMenu menu) || !menu.stillValid(player)
                        || machine.zone.radius != 3 || machine.zone.filters.size() != 1)
                    throw new AssertionError("Zone settings " + player.containerMenu + " " + machine.zone.radius + " " + machine.zone.filters);
            });
            context.takeScreenshot("clock_rules");
            context.clickScreenButton("Monitor");
            context.waitTicks(4);
            context.clickScreenButton("Start");
            context.waitTicks(26);
            context.takeScreenshot("clock_zone");
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof OverclockScreen panel) || panel.getMenu().targets() != 2
                        || panel.getMenu().cost() != 3000) throw new AssertionError("Expected two area targets");
                panel.onClose();
            });
        }
    }
}
