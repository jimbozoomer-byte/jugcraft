package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ModificationScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

public final class JuganismMekaReview implements FabricClientGameTest {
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
            server.runCommand("fill -4 80 18 24 87 18 minecraft:stone_bricks");
            server.runCommand("fill -4 82 18 24 82 18 minecraft:cut_copper");
            server.runCommand("setblock 8 80 10 jugcraft:modification_station[facing=south]");
            server.runCommand("setblock 9 80 10 jugcraft:ultimate_energy_cube");
            server.runCommand("tp @p 6.5 80 12.4 162 -8");
            server.runCommand("clear @p");
            context.waitTicks(20);
            var original = context.computeOnClient(mc -> mc.options.getCameraType());
            int originalFov = context.computeOnClient(mc -> mc.options.fov().get());
            boolean hud = context.computeOnClient(mc -> mc.gui.hud.isHidden());
            try {
                var pos = new BlockPos(8, 80, 10);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var station = (ModificationStation.Bench)s.overworld().getBlockEntity(pos);
                    station.energy().setAmount(40_000);
                    for (var part : new MekaEquipment.Gear[]{MekaEquipment.helmet, MekaEquipment.chest,
                            MekaEquipment.pants, MekaEquipment.boots, MekaEquipment.tool}) {
                        var stack = new ItemStack(part);
                        Chargeable.charge(stack, 12_345_678);
                        player.setItemSlot(part.slot, stack);
                    }
                    player.getInventory().setItem(1, new ItemStack(ENERGY.item(), 3));
                    player.getInventory().setItem(2, new ItemStack(FORTUNE.item()));
                    player.getInventory().setItem(3, new ItemStack(EXCAVATE.item()));
                    player.getInventory().setItem(9, new ItemStack(MekaEquipment.pants));
                    player.getInventory().setItem(10, new ItemStack(SPRINT.item()));
                    player.getInventory().setItem(11, new ItemStack(MekaEquipment.boots));
                    player.getInventory().setItem(12, new ItemStack(HYDRAULIC.item()));
                    player.getInventory().setItem(13, new ItemStack(MekaEquipment.tool));
                    player.getInventory().setItem(14, new ItemStack(VEIN.item()));
                });
                context.runOnClient(mc -> {
                    if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    mc.options.fov().set(48);
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                });
                context.waitTicks(23);
                context.takeScreenshot("meka_front");
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(6));
                context.waitTicks(12);
                context.takeScreenshot("meka_suit");
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    for (var piece : new MekaEquipment.Gear[]{MekaEquipment.helmet, MekaEquipment.chest,
                            MekaEquipment.pants, MekaEquipment.boots}) {
                        var stack = player.getItemBySlot(piece.slot);
                        if (!COLOR.change(s.overworld(), stack, true)) throw new AssertionError("Cannot fit color");
                        stack.set(net.minecraft.core.component.DataComponents.DYED_COLOR,
                                new net.minecraft.world.item.component.DyedItemColor(piece == MekaEquipment.chest
                                        || piece == MekaEquipment.helmet ? 0x139ED2 : 0x384684));
                    }
                    DOSIMETER.change(s.overworld(), player.getItemBySlot(EquipmentSlot.CHEST), true);
                });
                context.runOnClient(mc -> mc.gui.hud.toggle());
                context.waitTicks(14);
                context.runOnClient(mc -> {
                    if (!WorkshopProtection.doseDisplay(mc.player)
                            || MekaEquipment.plateTint(mc.player.getItemBySlot(EquipmentSlot.HEAD)) == 0xFFFFFFFF)
                        throw new AssertionError("Missing dose display or tint");
                });
                context.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(false);
                    mc.gui.toastManager().clear();
                });
                context.waitTicks(4);
                context.takeScreenshot("meka_color");
                server.runCommand("item replace entity @p armor.head with jugcraft:juganism_hazmat_mask");
                server.runCommand("item replace entity @p armor.chest with jugcraft:juganism_hazmat_gown");
                server.runCommand("item replace entity @p armor.legs with jugcraft:juganism_hazmat_pants");
                server.runCommand("item replace entity @p armor.feet with jugcraft:juganism_hazmat_boots");
                server.runCommand("item replace entity @p weapon.offhand with jugcraft:dosimeter");
                context.waitTicks(15);
                context.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(false);
                    mc.gui.toastManager().clear();
                });
                context.waitTicks(4);
                context.takeScreenshot("lead_suit");
                server.runCommand("item replace entity @p weapon.offhand with air");
                context.runOnClient(mc -> mc.gui.hud.toggle());
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    for (var piece : new MekaEquipment.Gear[]{MekaEquipment.helmet, MekaEquipment.chest,
                            MekaEquipment.pants, MekaEquipment.boots}) {
                        var stack = new ItemStack(piece);
                        Chargeable.charge(stack, 12_345_678);
                        player.setItemSlot(piece.slot, stack);
                    }
                });
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
                server.runCommand("tp @p 6.5 80 12.4 146 11");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                context.waitTicks(18);
                context.takeScreenshot("meka_back");
                for (var unit : new MekaEquipment.Upgrade[]{JETPACK, ELYTRA, GRAVITY}) {
                    server.runOnServer(s -> {
                        var player = s.getPlayerList().getPlayers().getFirst();
                        var armor = new ItemStack(MekaEquipment.chest);
                        Chargeable.charge(armor, 1_000_000);
                        if (!unit.change(s.overworld(), armor, true)) throw new AssertionError("Cannot fit " + unit);
                        player.setItemSlot(EquipmentSlot.CHEST, armor);
                    });
                    context.waitTicks(12);
                    context.runOnClient(mc -> {
                        var stack = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                        int bones = io.github.jimbozoomer.jugcraft.client.WornModelLayer.bones(unit.item());
                        if (unit.count(stack) != 1 || bones != (unit == ELYTRA ? 3 : 1))
                            throw new AssertionError(unit + " has " + bones + " fitted parts");
                    });
                    context.takeScreenshot(unit == JETPACK ? "meka_jetpack" : unit == ELYTRA ? "meka_folded" : "meka_gravity");
                    if (unit != ELYTRA) continue;
                    context.runOnClient(mc -> mc.options.fov().set(60));
                    server.runCommand("tp @p 6.5 158 12.4 -20 15");
                    context.waitTicks(6);
                    server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().startFallFlying());
                    context.waitTicks(12);
                    context.runOnClient(mc -> {
                        if (!mc.player.isFallFlying()) throw new AssertionError("Wings did not open");
                    });
                    context.takeScreenshot("meka_glide");
                    context.waitTicks(12);
                    server.runOnServer(s -> {
                        var player = s.getPlayerList().getPlayers().getFirst();
                        long left = Chargeable.energy(player.getItemBySlot(EquipmentSlot.CHEST));
                        if (left != 968_000) throw new AssertionError("Glide energy " + left);
                        player.stopFallFlying();
                        player.resetFallDistance();
                    });
                    context.runOnClient(mc -> mc.options.fov().set(48));
                    server.runCommand("tp @p 6.5 80 12.4 146 11");
                    context.waitTicks(10);
                }
                server.runCommand("tp @p 7.3 80 12.7 -155 21");
                context.runOnClient(mc -> {
                    mc.options.fov().set(65);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                });
                context.waitTicks(18);
                context.takeScreenshot("modification_station");
                context.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(false);
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                });
                context.waitTicks(51);
                context.takeScreenshot("meka_tool");
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                        .openMenu((ModificationStation.Bench)s.overworld().getBlockEntity(pos)));
                context.waitTicks(15);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof ModificationScreen screen)) throw new AssertionError("No fitting panel");
                    var menu = screen.getMenu();
                    for (int index : new int[]{29, 30})
                        mc.gameMode.handleContainerInput(menu.containerId, index, 0, ContainerInput.QUICK_MOVE, mc.player);
                });
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    var menu = (ModificationMenu)mc.player.containerMenu;
                    if (!menu.status(ENERGY, true).isEmpty()) throw new AssertionError(menu.status(ENERGY, true));
                    mc.gameMode.handleInventoryButtonClick(menu.containerId, ModificationMenu.action(ENERGY, true));
                });
                context.waitTicks(24);
                context.runOnClient(mc -> {
                    var menu = (ModificationMenu)mc.player.containerMenu;
                    if (menu.busy() || menu.unit().getCount() != 2 || ENERGY.count(menu.equipment()) != 1
                            || Chargeable.capacity(menu.equipment()) != 32_000_000
                            || Chargeable.energy(menu.equipment()) != 12_345_678 || menu.energy() != 36_000)
                        throw new AssertionError("Fitting sync " + menu.energy() + " " + menu.equipment());
                });
                context.takeScreenshot("modification_panel");
                context.runOnClient(mc -> {
                    var menu = (ModificationMenu)mc.player.containerMenu;
                    mc.gameMode.handleInventoryButtonClick(menu.containerId, ModificationMenu.action(ENERGY, false));
                });
                context.waitTicks(24);
                context.runOnClient(mc -> {
                    var menu = (ModificationMenu)mc.player.containerMenu;
                    if (menu.busy() || menu.unit().getCount() != 3 || ENERGY.count(menu.equipment()) != 0
                            || menu.energy() != 32_000) throw new AssertionError("Module did not return");
                });
                // Exercise the high module bits through real menu packets, including the fourth row.
                fitMovement(context, SPRINT, 2, 28_000, "sprint_panel");
                fitMovement(context, HYDRAULIC, 4, 24_000, "hydraulic_panel");
                fitMovement(context, VEIN, 6, 20_000, "vein_panel");
                context.runOnClient(mc -> mc.gui.screen().onClose());
            } finally {
                context.runOnClient(mc -> {
                    if (mc.gui.hud.isHidden() != hud) mc.gui.hud.toggle();
                    mc.options.setCameraType(original);
                    mc.options.fov().set(originalFov);
                });
            }
        }
    }

    private static void fitMovement(ClientGameTestContext context, MekaEquipment.Upgrade type, int first,
                                    int remaining, String screenshot) {
        context.runOnClient(mc -> {
            var menu = (ModificationMenu)mc.player.containerMenu;
            for (int i : new int[]{0, 1, first, first + 1})
                if (menu.getSlot(i).hasItem()) mc.gameMode.handleContainerInput(menu.containerId, i, 0,
                        ContainerInput.QUICK_MOVE, mc.player);
        });
        context.waitTicks(10);
        context.runOnClient(mc -> {
            var menu = (ModificationMenu)mc.player.containerMenu;
            if (!menu.status(type, true).isEmpty()) throw new AssertionError(menu.status(type, true));
            mc.gameMode.handleInventoryButtonClick(menu.containerId, ModificationMenu.action(type, true));
        });
        context.waitTicks(24);
        context.runOnClient(mc -> {
            var menu = (ModificationMenu)mc.player.containerMenu;
            if (menu.busy() || !menu.unit().isEmpty() || type.count(menu.equipment()) != 1 || menu.energy() != remaining)
                throw new AssertionError("Movement unit sync " + type + " " + menu.energy() + " " + menu.equipment());
        });
        context.takeScreenshot(screenshot);
    }
}
