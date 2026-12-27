package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static net.minecraft.core.component.DataComponents.BASE_COLOR;

public final class JuganismToolsReview implements FabricClientGameTest {
    private static void stand(ServerLevel level, int column, String tier) {
        var stand = new ArmorStand(level, 2.5 + column * 2, 80, 8.5);
        stand.setShowArms(true);
        stand.setNoBasePlate(true);
        stand.setItemSlot(EquipmentSlot.HEAD, item(tier + "_helmet"));
        stand.setItemSlot(EquipmentSlot.CHEST, item(tier + "_chestplate"));
        stand.setItemSlot(EquipmentSlot.LEGS, item(tier + "_leggings"));
        stand.setItemSlot(EquipmentSlot.FEET, item(tier + "_boots"));
        stand.setItemSlot(EquipmentSlot.MAINHAND, item(tier + "_paxel"));
        stand.setItemSlot(EquipmentSlot.OFFHAND, item(tier + "_shield"));
        level.addFreshEntity(stand);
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
            server.runCommand("fill -6 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -6 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -6 80 4 24 80 4 minecraft:chiseled_stone_bricks");
            server.runCommand("fill -6 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 1 79 7 10 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 5.5 80 15.6 180 5");
            server.runCommand("clear @p");
            context.waitTicks(17);
            var original = context.computeOnClient(mc -> mc.options.getCameraType());
            int fov = context.computeOnClient(mc -> mc.options.fov().get());
            try {
                context.runOnClient(mc -> {
                    if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    mc.options.fov().set(47);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                });
                server.runOnServer(s -> {
                    stand(s.overworld(), 0, "lapis_lazuli");
                    stand(s.overworld(), 1, "osmium");
                    stand(s.overworld(), 2, "refined_glowstone");
                    stand(s.overworld(), 3, "refined_obsidian");
                });
                context.waitTicks(19);
                context.takeScreenshot("tools_lineup");
                server.runCommand("tp @p 5.5 80 12.4 160 7");
                server.runCommand("item replace entity @p armor.head with jugcraft:osmium_helmet");
                server.runCommand("item replace entity @p armor.chest with jugcraft:osmium_chestplate");
                server.runCommand("item replace entity @p armor.legs with jugcraft:osmium_leggings");
                server.runCommand("item replace entity @p armor.feet with jugcraft:osmium_boots");
                server.runCommand("item replace entity @p weapon.mainhand with jugcraft:osmium_paxel");
                server.runCommand("item replace entity @p weapon.offhand with jugcraft:osmium_shield");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                context.waitTicks(14);
                context.takeScreenshot("tools_osmium");
                server.runOnServer(s -> {
                    var shield = item("refined_glowstone_shield");
                    shield.set(BASE_COLOR, DyeColor.RED);
                    s.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.OFFHAND, shield);
                });
                context.waitTicks(14);
                context.takeScreenshot("tools_banner");
            } finally {
                context.runOnClient(mc -> {
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    mc.options.setCameraType(original);
                    mc.options.fov().set(fov);
                });
            }
        }
    }
}
