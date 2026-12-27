package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.EquipmentSettings;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismGearReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -4 80 4 24 80 4 minecraft:chiseled_stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 4 79 8 8 79 15 minecraft:smooth_stone");
            server.runCommand("tp @p 6.5 80 12.4 162 0");
            server.runCommand("clear @p");
            context.waitTicks(20);
            var original = context.computeOnClient(mc -> mc.options.getCameraType());
            int originalFov = context.computeOnClient(mc -> mc.options.fov().get());
            try {
                server.runCommand("item replace entity @p armor.head with jugcraft:scuba_mask");
                server.runCommand("item replace entity @p armor.chest with jugcraft:scuba_tank");
                server.runCommand("item replace entity @p armor.feet with jugcraft:free_runners");
                context.runOnClient(mc -> {
                    if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    mc.options.fov().set(44);
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                });
                context.waitTicks(17);
                context.takeScreenshot("scuba_mask");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                server.runCommand("tp @p 6.5 80 12.4 156 8");
                context.waitTicks(12);
                context.takeScreenshot("scuba_tank");
                server.runCommand("item replace entity @p armor.head with minecraft:air");
                server.runCommand("item replace entity @p armor.chest with jugcraft:jetpack");
                context.waitTicks(12);
                context.takeScreenshot("jetpack");
                server.runCommand("item replace entity @p armor.chest with jugcraft:jetpack_armored");
                server.runCommand("item replace entity @p armor.feet with jugcraft:free_runners_armored");
                context.waitTicks(12);
                context.takeScreenshot("jetpack_armored");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                server.runCommand("tp @p 6.5 80 12.4 153 0");
                context.waitTicks(12);
                context.takeScreenshot("runners_armored");
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var pack = player.getItemBySlot(EquipmentSlot.CHEST);
                    WorkshopGear.Pack.fill(pack, 500);
                    EquipmentSettings.setNumber(pack, "flight_mode", WorkshopGear.Flight.HOVER.ordinal());
                    int slot = 1;
                    for (var name : java.util.List.of("free_runners", "free_runners_armored", "jetpack", "jetpack_armored",
                            "scuba_mask", "scuba_tank", "electric_bow", "flamethrower"))
                        player.getInventory().setItem(slot++, JuganismGearGameTests.item(name));
                    player.getInventory().setSelectedSlot(0);
                });
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                context.waitTicks(8);
                context.getInput().holdKey(o -> o.keyJump);
                context.waitTicks(19);
                context.getInput().releaseKey(o -> o.keyJump);
                context.waitTicks(10);
                double altitude = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getY());
                context.takeScreenshot("jetpack_hover");
                context.waitTicks(24);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var pack = player.getItemBySlot(EquipmentSlot.CHEST);
                    if (altitude < 82 || Math.abs(player.getY() - altitude) > .3 || WorkshopGear.Pack.fuel(pack) >= 480)
                        throw new AssertionError("Hover did not hold altitude or pay for it " + altitude + " -> "
                                + player.getY() + " fuel " + WorkshopGear.Pack.fuel(pack));
                });
                context.getInput().holdKey(o -> o.keyShift);
                context.waitTicks(40);
                context.getInput().releaseKey(o -> o.keyShift);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    if (!player.onGround() || player.getY() != 80) throw new AssertionError("Controlled landing");
                });
                context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
                context.getInput().pressKey(o -> o.keyInventory);
                context.waitTicks(8);
                context.takeScreenshot("field_inventory");
                context.runOnClient(mc -> {
                    mc.gui.screen().onClose();
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    mc.options.fov().set(70);
                });
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var tool = JuganismGearGameTests.item("flamethrower");
                    WorkshopGear.Pack.fill(tool, 100);
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
                });
                context.waitTicks(16);
                context.runOnClient(mc -> {
                    if (!(mc.player.getMainHandItem().getItem() instanceof Flamethrower))
                        throw new AssertionError("Lost Flamethrower hand sync");
                });
                context.waitTicks(23);
                context.takeScreenshot("flamethrower_idle");
                context.getInput().holdKey(o -> o.keyUse);
                context.waitTicks(16);
                context.takeScreenshot("flamethrower");
                context.getInput().releaseKey(o -> o.keyUse);
                context.waitTicks(4);
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                context.waitTicks(32);
                context.takeScreenshot("flamethrower_held");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    int fuel = WorkshopGear.Pack.fuel(player.getMainHandItem());
                    if (fuel > 91 || fuel < 65) throw new AssertionError("Continuous use " + fuel);
                    var bow = JuganismGearGameTests.item("electric_bow");
                    io.github.jimbozoomer.jugcraft.tools.Chargeable.charge(bow, 500);
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow);
                    player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW));
                });
                context.waitTicks(14);
                context.runOnClient(mc -> {
                    if (!(mc.player.getMainHandItem().getItem() instanceof ElectricBow))
                        throw new AssertionError("Lost ElectricBow hand sync");
                });
                context.getInput().holdKey(o -> o.keyUse);
                context.waitTicks(23);
                context.takeScreenshot("electric_bow");
                context.getInput().releaseKey(o -> o.keyUse);
                context.waitTicks(6);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    if (io.github.jimbozoomer.jugcraft.tools.Chargeable.energy(player.getMainHandItem()) != 380)
                        throw new AssertionError("No single shot");
                });
            } finally {
                context.runOnClient(mc -> {
                    mc.options.fov().set(originalFov);
                    mc.options.setCameraType(original);
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                });
            }
        }
    }
}
