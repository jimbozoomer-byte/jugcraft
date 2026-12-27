package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.EnergyCubeScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.EnergyCubeMenu.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismCubeReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 1 79 1 19 79 19 minecraft:polished_deepslate");
            server.runCommand("fill 1 80 5 19 84 5 minecraft:stone_bricks");
            server.runCommand("tp @p 10.5 80 12.5 180 12");
            context.waitTicks(12);
            var pos = new BlockPos(10, 80, 10);
            for (int tier : new int[]{3, 0}) {
                var block = Juganism.CUBES.get(tier);
                server.runOnServer(s -> {
                    var level = s.overworld();
                    var user = s.getPlayerList().getPlayers().getFirst();
                    var inv = user.getInventory();
                    inv.clearContent();
                    inv.setItem(9, item("energy_tablet"));
                    var battery = item("energy_tablet");
                    Chargeable.setEnergy(battery, 1_000_000);
                    inv.setItem(10, battery);
                    level.setBlockAndUpdate(pos, block.defaultBlockState());
                    var cube = (EnergyCubeEntity)level.getBlockEntity(pos);
                    cube.energy().setAmount(block.capacity * 3 / 4);
                    block.useWithoutItem(cube.getBlockState(), level, pos, user,
                            new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
                });
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(false);
                    mc.gui.toastManager().clear();
                    if (!(mc.gui.screen() instanceof EnergyCubeScreen screen) || screen.getMenu().block != block
                            || screen.getMenu().stored() != block.capacity * 3 / 4) throw new AssertionError("Cube tier or reserve");
                });
                if (tier == 3) {
                    context.waitTicks(2);
                    context.takeScreenshot("ultimate_cube");
                } else {
                    context.runOnClient(mc -> {
                        var menu = mc.player.containerMenu;
                        mc.gameMode.handleContainerInput(menu.containerId, 2, 0, ContainerInput.QUICK_MOVE, mc.player);
                        mc.gameMode.handleContainerInput(menu.containerId, 3, 0, ContainerInput.PICKUP, mc.player);
                        mc.gameMode.handleContainerInput(menu.containerId, DRAIN, 0, ContainerInput.PICKUP, mc.player);
                    });
                    context.waitTicks(45);
                    context.clickScreenButton("Up");
                    context.waitTicks(14);
                    context.runOnClient(mc -> {
                        var menu = (EnergyCubeMenu)mc.player.containerMenu;
                        if (menu.received() != 4000 || menu.delivered() != 4000 || menu.output() != SIDES.indexOf(Direction.UP)
                                || Chargeable.energy(menu.getSlot(CHARGE).getItem()) == 0
                                || Chargeable.energy(menu.getSlot(DRAIN).getItem()) >= 1_000_000)
                            throw new AssertionError("Port meters " + menu.received() + " / " + menu.delivered()
                                    + ", output " + menu.output());
                    });
                    context.runOnClient(mc -> mc.gui.toastManager().clear());
                    context.waitTicks(2);
                    context.takeScreenshot("running_cube");
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(6);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var inv = player.getInventory();
                    long total = ((EnergyCubeEntity)s.overworld().getBlockEntity(pos)).energy().getAmount();
                    int tablets = 0;
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        var stack = inv.getItem(i);
                        if (stack.is(item("energy_tablet").getItem())) tablets += stack.getCount();
                        total += Chargeable.energy(stack);
                    }
                    if (tablets != 2 || total != 1_000_000 + block.capacity * 3 / 4)
                        throw new AssertionError("Return tablets and charge, got " + tablets + " and " + total);
                });
            }
        }
    }
}
