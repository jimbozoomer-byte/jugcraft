package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.TeleporterScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Real, windowed client review of both frame orientations, a walk-through and a charged return. */
public final class JuganismTeleporterReview implements FabricClientGameTest {
    private static final BlockPos WEST = new BlockPos(6, 79, 8);
    private static final BlockPos EAST = WEST.east(8);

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
            server.runCommand("fill -4 80 4 24 80 4 minecraft:chiseled_stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 6 79 9 6 79 18 minecraft:smooth_stone");
            server.runCommand("fill 7 79 8 13 79 8 minecraft:smooth_stone");
            server.runCommand("tp @p 6.5 80 13.0 180 7");
            context.waitTicks(15);
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var gate = JuganismTeleporterGameTests.build(level, WEST, Direction.EAST, player);
                gate.energy().setAmount(50_000);
                var returnGate = JuganismTeleporterGameTests.build(level, EAST, Direction.SOUTH, player);
                returnGate.energy().setAmount(50_000);
                returnGate.tune(1);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(23);
            context.takeScreenshot("gate_empty");
            server.runOnServer(s -> ((TeleporterEntity)s.overworld().getBlockEntity(EAST)).tune(0));
            context.waitTicks(30);
            context.takeScreenshot("gate_linked");
            server.runCommand("tp @p 8.7 80 11.9 149 10");
            context.waitTicks(10);
            context.takeScreenshot("gate_side");
            server.runCommand("tp @p 6.5 80 10.5 180 8");
            context.waitTicks(8);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .openMenu((TeleporterEntity)s.overworld().getBlockEntity(WEST)));
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof TeleporterScreen screen) || screen.getMenu().fare() != 1080
                        || !screen.getMenu().destination().equals(EAST)) throw new AssertionError("Wrong destination");
            });
            context.takeScreenshot("gate_controls");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            server.runCommand("tp @p 6.5 80 8.5 90 3");
            context.waitTicks(34);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var source = (TeleporterEntity)s.overworld().getBlockEntity(WEST);
                if (!player.blockPosition().equals(EAST.above()) || source.energy().getAmount() != 48_920)
                    throw new AssertionError("Walk failed or double travel at " + player.blockPosition()
                            + " with " + source.energy().getAmount() + " JE");
            });
            server.runCommand("tp @p 10.5 80 8.5 -90 7");
            context.waitTicks(12);
            context.takeScreenshot("gate_across");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var stack = new ItemStack(Juganism.portableTeleporter);
                Chargeable.charge(stack, 12_000);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                Juganism.portableTeleporter.use(s.overworld(), player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(12);
            context.takeScreenshot("gate_remote");
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof TeleporterScreen screen) || screen.getMenu().fare() != 1041
                        || !screen.getMenu().portable()) throw new AssertionError("Portable quote");
                mc.gameMode.handleInventoryButtonClick(screen.getMenu().containerId, TeleporterMenu.TRAVEL);
            });
            context.waitTicks(30);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                if (!player.blockPosition().equals(WEST.above()) || Chargeable.energy(player.getMainHandItem()) != 10_959)
                    throw new AssertionError("Portable trip from " + player.blockPosition());
            });
            // The isolated test world keeps both ends loaded. Gameplay code never issues chunk tickets.
            server.runCommand("execute in minecraft:the_nether run forceload add 0 0");
            context.waitTicks(20);
            var netherFoot = new BlockPos(2, 79, 2);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var nether = s.getLevel(net.minecraft.world.level.Level.NETHER);
                nether.getChunkAt(netherFoot);
                var netherGate = JuganismTeleporterGameTests.build(nether, netherFoot, Direction.EAST, player);
                netherGate.tune(1);
                netherGate.energy().setAmount(50_000);
                var departure = (TeleporterEntity)s.overworld().getBlockEntity(WEST);
                departure.tune(1);
                var next = departure.route();
                if (next == null || next.cost() != 11_016 || next.gate() != netherGate)
                    throw new AssertionError("Dimension scale or destination " + next);
                if (!TeleporterEntity.travel(player, departure, ItemStack.EMPTY, next))
                    throw new AssertionError("Dimension crossing did not complete");
            });
            context.waitTicks(35);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var origin = (TeleporterEntity)s.overworld().getBlockEntity(WEST);
                if (player.level() != s.getLevel(net.minecraft.world.level.Level.NETHER)
                        || !player.blockPosition().equals(netherFoot.above()) || origin.energy().getAmount() != 37_904)
                    throw new AssertionError("Wrong arrival or JE balance after dimension change");
            });
            server.runCommand("execute in minecraft:the_nether run forceload remove 0 0");
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
