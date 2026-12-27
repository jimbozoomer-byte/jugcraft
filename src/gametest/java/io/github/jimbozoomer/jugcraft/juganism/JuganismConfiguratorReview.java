package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ConfiguratorScreen;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Face;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Role;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class JuganismConfiguratorReview implements FabricClientGameTest {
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
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("tp @p 6.5 80 11 180 20");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            var pos = new BlockPos(6, 80, 8);
            for (var station : new Station[]{Station.INFUSER, Station.PRESSER, Station.SAWMILL, Station.BIO}) {
                server.runOnServer(s -> {
                    var level = s.overworld();
                    var block = station.tier(station == Station.PRESSER || station == Station.SAWMILL ? 4 : 0);
                    level.setBlockAndUpdate(pos, block.defaultBlockState());
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var hand = InteractionHand.MAIN_HAND;
                    player.setItemInHand(hand, JuganismGearGameTests.item("configurator"));
                    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
                    if (UseBlockCallback.EVENT.invoker().interact(player, level, hand, hit) != InteractionResult.SUCCESS)
                        throw new AssertionError("Use configurator on " + station);
                });
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof ConfiguratorScreen screen)
                            || screen.getMenu().block.station != station || screen.getMenu().front() != Direction.NORTH)
                        throw new AssertionError("Wrong machine");
                });
                if (station == Station.INFUSER) {
                    context.takeScreenshot("infuser_defaults");
                    context.clickScreenButton("Left items Extra");
                    context.clickScreenButton("Front pipe On");
                    context.clickScreenButton("Top power On");
                    context.clickScreenButton("Rotate");
                    context.clickScreenButton("Auto-eject off");
                    context.clickScreenButton("Run always");
                    context.waitTicks(9);
                    context.runOnClient(mc -> {
                        var menu = (ConfiguratorMenu)mc.player.containerMenu;
                        if (!menu.ejecting() || menu.signal() != 1 || menu.front() != Direction.EAST || menu.power(Face.TOP) || menu.pipe(Face.FRONT)
                                || menu.role(Face.LEFT) != Role.CLOSED) throw new AssertionError("Side control");
                    });
                    context.takeScreenshot("infuser_rotated");
                    context.runOnClient(mc -> mc.gui.screen().onClose());
                    context.waitTicks(5);
                    server.runOnServer(s -> {
                        var player = s.getPlayerList().getPlayers().getFirst();
                        player.openMenu((WorkshopEntity)s.overworld().getBlockEntity(pos));
                    });
                    context.waitTicks(7);
                    context.runOnClient(mc -> {
                        if (((WorkshopMenu)mc.player.containerMenu).status() != WorkshopEntity.Status.PAUSED)
                            throw new AssertionError("Redstone status");
                    });
                    context.takeScreenshot("infuser_paused");
                    context.runOnClient(mc -> mc.gui.screen().onClose());
                    context.waitTicks(5);
                    server.runOnServer(s -> ConfiguratorMenu.open(s.getPlayerList().getPlayers().getFirst(),
                            InteractionHand.MAIN_HAND, (WorkshopEntity)s.overworld().getBlockEntity(pos), Direction.SOUTH));
                    context.waitTicks(7);
                    context.clickScreenButton("Run on high");
                    context.waitTicks(5);
                    context.clickScreenButton("Run on low");
                    context.waitTicks(6);
                    context.runOnClient(mc -> {
                        var menu = (ConfiguratorMenu)mc.player.containerMenu;
                        if (menu.signal() != 3 || !menu.ejecting()) throw new AssertionError("Pulse with output");
                    });
                    context.takeScreenshot("infuser_pulse");
                    context.clickScreenButton("Defaults");
                    context.waitTicks(6);
                    context.runOnClient(mc -> {
                        var menu = (ConfiguratorMenu)mc.player.containerMenu;
                        if (menu.ejecting() || menu.signal() != 0 || !menu.pipe(Face.FRONT) || !menu.power(Face.TOP) || menu.role(Face.LEFT) != Role.FEED)
                            throw new AssertionError("Default ports");
                    });
                } else if (station == Station.PRESSER) {
                    context.clickScreenButton("Left items Extra");
                    context.clickScreenButton("Right items Extra");
                    context.waitTicks(5);
                    context.clickScreenButton("Right items Second");
                    context.waitTicks(7);
                    context.takeScreenshot("three_ingredients");
                } else if (station == Station.SAWMILL) {
                    context.clickScreenButton("Left items Input");
                    context.clickScreenButton("Bottom items Output");
                    context.waitTicks(6);
                    context.clickScreenButton("Left items Output");
                    context.clickScreenButton("Bottom items Main out");
                    context.clickScreenButton("Auto-eject off");
                    context.waitTicks(7);
                    context.runOnClient(mc -> {
                        var menu = (ConfiguratorMenu)mc.player.containerMenu;
                        if (!menu.ejecting() || menu.role(Face.LEFT) != Role.PRIMARY || menu.role(Face.BOTTOM) != Role.BYPRODUCT)
                            throw new AssertionError("Independent sawmill outputs");
                    });
                    context.takeScreenshot("sawmill_outputs");
                } else {
                    context.clickScreenButton("Back power On");
                    context.clickScreenButton("Bottom pipe On");
                    context.waitTicks(6);
                    context.takeScreenshot("generator_sides");
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(5);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
