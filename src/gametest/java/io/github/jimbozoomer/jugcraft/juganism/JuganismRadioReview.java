package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.juganism.WalkieTalkieScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Native client commands go only to the temporary test world's integrated server. */
public final class JuganismRadioReview implements FabricClientGameTest {
    private static final KeyEvent ENTER = new KeyEvent(InputConstants.KEY_RETURN, 0, 0);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -10 78 -8 10 79 18 minecraft:stone_bricks");
            server.runCommand("fill -8 80 0 8 84 0 jugcraft:blue_hdpe_block");
            server.runCommand("fill -8 83 0 8 83 0 jugcraft:aqua_glowing_hdpe_block");
            server.runCommand("tp @p 0.5 80 6.5 180 4");
            server.runCommand("item replace entity @p weapon.mainhand with jugcraft:walkie_talkie");
            context.waitTicks(36);
            context.runOnClient(mc -> {
                mc.gui.hud.getChat().clearMessages(false);
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(12);
            context.takeScreenshot("radio_off");
            context.runOnClient(mc -> {
                var screen = (WalkieTalkieScreen) mc.gui.screen();
                if (button(screen, "Send").active) throw new AssertionError("Off should disable Send");
                button(screen, "Channel 6").onPress(ENTER);
            });
            context.waitTicks(16);
            context.runOnClient(mc -> {
                var screen = (WalkieTalkieScreen) mc.gui.screen();
                var stack = mc.player.getMainHandItem();
                if (!WalkieTalkie.powered(stack) || WalkieTalkie.channel(stack) != 6)
                    throw new AssertionError("Server did not confirm tuning");
                var box = screen.children().stream().filter(EditBox.class::isInstance)
                        .map(EditBox.class::cast).findFirst().orElseThrow();
                box.setValue("Meet at the solar tower.");
                screen.setFocused(box);
            });
            context.waitTicks(5);
            context.takeScreenshot("radio_tuned");
            context.runOnClient(mc -> {
                var screen = (WalkieTalkieScreen) mc.gui.screen();
                if (!button(screen, "Send").active) throw new AssertionError("Ready radio");
                screen.keyPressed(ENTER);
                if (mc.gui.screen() != null) throw new AssertionError("Return to play");
            });
            context.waitTicks(18);
            context.takeScreenshot("radio_receive");
            context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
            context.waitTicks(5);
            context.runOnClient(mc -> button((WalkieTalkieScreen) mc.gui.screen(), "Turn off").onPress(ENTER));
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (WalkieTalkie.powered(mc.player.getMainHandItem()) || WalkieTalkie.channel(mc.player.getMainHandItem()) != 6)
                    throw new AssertionError("Retain last channel when powered off");
            });
            server.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (mc.gui.screen() != null) throw new AssertionError("Close when put away");
            });
        }
    }

    private static Button button(WalkieTalkieScreen screen, String name) {
        return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().getString().equals(name)).findFirst().orElseThrow();
    }
}
