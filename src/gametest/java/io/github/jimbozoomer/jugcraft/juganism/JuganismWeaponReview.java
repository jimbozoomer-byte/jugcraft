package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.juganism.MagnetizerScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.ModificationScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

public final class JuganismWeaponReview implements FabricClientGameTest {
    private static final KeyEvent ENTER = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);
    private static Button button(MagnetizerScreen screen, String label) {
        return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
    }

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -9 78 -10 9 79 14 minecraft:polished_deepslate");
            server.runCommand("fill -9 80 -4 9 87 -4 jugcraft:blue_hdpe_block");
            server.runCommand("fill -9 80 -4 9 80 -4 minecraft:polished_deepslate");
            server.runCommand("fill -9 83 -4 9 83 -4 jugcraft:aqua_glowing_hdpe_block");
            server.runCommand("fill -9 80 12 9 87 12 minecraft:stone_bricks");
            server.runCommand("fill -9 82 12 9 82 12 minecraft:cut_copper");
            server.runCommand("fill -1 80 -3 1 82 -3 minecraft:polished_diorite");
            server.runCommand("setblock 0 81 -2 minecraft:target");
            server.runCommand("setblock 3 80 4 jugcraft:modification_station[facing=south]");
            server.runCommand("setblock 4 80 4 jugcraft:ultimate_energy_cube");
            server.runCommand("tp @p 0.5 80 6.5 180 1");
            context.waitTicks(30);
            var original = context.computeOnClient(mc -> mc.options.getCameraType());
            int fov = context.computeOnClient(mc -> mc.options.fov().get());
            var pos = new BlockPos(3, 80, 4);
            try {
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var level = s.overworld();
                    var station = (ModificationStation.Bench)level.getBlockEntity(pos);
                    station.energy().setAmount(40_000);
                    for (var part : new MekaEquipment.Gear[]{MekaEquipment.helmet, MekaEquipment.chest,
                            MekaEquipment.pants, MekaEquipment.boots}) {
                        var stack = new ItemStack(part);
                        Chargeable.setEnergy(stack, 12_345_678);
                        player.setItemSlot(part.slot, stack);
                    }
                    var inv = player.getInventory();
                    var bow = new ItemStack(MekaWeapons.bow);
                    ENERGY_ARROWS.change(level, bow, true);
                    Chargeable.setEnergy(bow, 12_000_000);
                    inv.setItem(0, bow);
                    var gun = new ItemStack(MekaWeapons.gun);
                    Chargeable.setEnergy(gun, 15_000_000);
                    inv.setItem(1, gun);
                    var sword = new ItemStack(MekaWeapons.tana);
                    Chargeable.setEnergy(sword, 9_000_000);
                    inv.setItem(2, sword);
                    inv.setItem(3, new ItemStack(MekaWeapons.magnetizer));
                    int slot = 9;
                    for (var unit : MekaEquipment.Upgrade.values()) {
                        if (unit.isWeaponUnit()) inv.setItem(slot++, new ItemStack(unit.item()));
                    }
                    var link = QuantumStore.get(level).link(new QuantumStore.Key(player.getUUID(), 11));
                    link.power.setAmount(125_000_000);
                    QuantumStore.get(level).link(new QuantumStore.Key(player.getUUID(), 3)).power.setAmount(200_000);
                });
                context.waitTicks(22);
                context.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(false);
                    mc.gui.toastManager().clear();
                });
                context.getInput().pressKey(o -> o.keyInventory);
                context.waitTicks(9);
                context.takeScreenshot("weapon_items");
                context.runOnClient(mc -> mc.player.closeContainer());
                context.waitTicks(6);
                context.takeScreenshot("meka_bow");
                context.getInput().holdKey(o -> o.keyUse);
                context.waitTicks(23);
                context.runOnClient(mc -> {
                    if (!mc.player.isUsingItem()) throw new AssertionError("Bow did not draw");
                });
                context.takeScreenshot("full_draw");
                context.getInput().releaseKey(o -> o.keyUse);
                context.waitTicks(12);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    if (Chargeable.energy(player.getMainHandItem()) != 10_750_000) throw new AssertionError("Shot not paid");
                });
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
                context.waitTicks(16);
                context.takeScreenshot("meka_gun");
                context.getInput().holdKey(o -> o.keyUse);
                context.waitTicks(26);
                context.takeScreenshot("meka_beam");
                context.getInput().releaseKey(o -> o.keyUse);
                context.waitTicks(8);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    if (Chargeable.energy(player.getMainHandItem()) >= 15_000_000) throw new AssertionError("Beam not paid");
                });
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(2));
                context.waitTicks(48);
                context.takeScreenshot("meka_tana");
                context.runOnClient(mc -> {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    mc.options.fov().set(44);
                    mc.gui.hud.toggle();
                });
                context.waitTicks(17);
                context.takeScreenshot("tana_armor");
                context.runOnClient(mc -> {
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    mc.options.fov().set(65);
                    mc.gui.hud.toggle();
                });
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(3));
                context.waitTicks(12);
                context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
                context.waitTicks(10);
                context.runOnClient(mc -> button((MagnetizerScreen)mc.gui.screen(), "12").onPress(ENTER));
                context.waitTicks(10);
                context.takeScreenshot("magnetizer_off");
                context.runOnClient(mc -> button((MagnetizerScreen)mc.gui.screen(), "Switch on").onPress(ENTER));
                context.waitTicks(10);
                context.takeScreenshot("magnetizer_charging");
                context.runOnClient(mc -> {
                    var screen = (MagnetizerScreen)mc.gui.screen();
                    var menu = screen.getMenu();
                    if (menu.frequency() != 11 || !menu.enabled() || menu.energy() >= 125_000_000)
                        throw new AssertionError("Wrong live tuning or debit");
                    mc.player.closeContainer();
                });
                context.waitTicks(7);
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                        .openMenu((ModificationStation.Bench)s.overworld().getBlockEntity(pos)));
                context.waitTicks(14);
                context.runOnClient(mc -> {
                    var menu = ((ModificationScreen)mc.gui.screen()).getMenu();
                    for (int i : new int[]{29, 6})
                        mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
                });
                context.waitTicks(10);
                context.takeScreenshot("bow_units");
                context.runOnClient(mc -> mc.player.closeContainer());
            } finally {
                context.getInput().releaseKey(o -> o.keyUse);
                context.runOnClient(mc -> {
                    mc.options.setCameraType(original);
                    mc.options.fov().set(fov);
                });
            }
        }
    }
}
