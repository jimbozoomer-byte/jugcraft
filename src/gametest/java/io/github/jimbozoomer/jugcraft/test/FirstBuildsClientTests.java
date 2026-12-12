package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class FirstBuildsClientTests implements FabricClientGameTest {
    private void press(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.visible && b.active && (text.endsWith(" ") ? b.getMessage().getString().startsWith(text) : b.getMessage().getString().equals(text))).findFirst()
                .orElseThrow(() -> new AssertionError("Missing button " + text + " on " + mc.gui.screen()))
                .onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)));
    }
    private void await(ClientGameTestContext c, String text) {
        c.waitFor(mc -> mc.gui.screen().children().stream().anyMatch(w -> w instanceof Button b
                && b.visible && b.active && b.getMessage().getString().equals(text)));
    }
    private void shot(ClientGameTestContext c, String name) { c.waitTicks(4); c.takeScreenshot("starter_" + name); }
    private void close(ClientGameTestContext c) { c.runOnClient(mc -> mc.gui.screen().onClose()); }

    private void open(ClientGameTestContext c) {
        c.runOnClient(mc->EncyclopediaClient.open(mc,EncyclopediaScreen.Back.GAME));
        c.waitFor(mc->EncyclopediaClient.navigator().received());
        c.runOnClient(mc->((EncyclopediaScreen)mc.gui.screen()).showContents());
        press(c,"Build list");
    }
    @Override public void runTest(ClientGameTestContext c) {
        try (var session = c.worldBuilder().adjustSettings(s -> {
            for (var p : s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            session.getConnection().waitForChunksRender();
            var host = session.getServer();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            open(c);
            press(c,"First builds");
            await(c,"Power");
            shot(c,"power");
            press(c,"Build the generator");
            shot(c,"generator");
            press(c,"Count one in use");
            await(c,"Counted   /   Undo");
            press(c,"Packing list");
            host.runCommand("give @p jugcraft:electric_furnace");
            host.runCommand("give @p jugcraft:copper_cable");
            c.waitTicks(20);
            shot(c,"traded");
            press(c,"Steel");
            press(c,"Full kit");
            shot(c,"steel");
            press(c,"Raise the foundry");
            shot(c,"foundry");
            press(c,"Next step");
            press(c,"Packing list");
            press(c,"Cable");
            press(c,"Build a small kiln");
            shot(c,"kiln");
            press(c,"Circuits");
            press(c,"Jobs");
            shot(c,"jobs");
            press(c,"Placed");
            shot(c,"placed");
            press(c,"Stock");
            press(c,"1 × Charcoal");
            shot(c,"charcoal");
            close(c);
            press(c,"Pump for silicon");
            shot(c,"silicon");
            press(c,"Casting");
            press(c,"Attach a basin");
            shot(c,"basin");
            press(c,"Press");
            press(c,"Install the press");
            shot(c,"press");
            press(c,"Packing list");
            press(c,"Full kit");
            shot(c,"press_kit");
            press(c,"Back");
            close(c);
            c.runOnClient(mc->{
                var screen=new EncyclopediaRoutesScreen(mc.gui.screen());
                mc.gui.setScreen(screen);
                screen.showRoute(0);
            });
            shot(c,"entry");
            boolean compact=c.computeOnClient(mc->mc.gui.screen().children().stream()
                    .anyMatch(w->w instanceof Button b && b.getMessage().getString().equals("Builds")));
            press(c,compact?"Builds":"First builds");
            press(c,"Power");
            press(c,"Light the line");
            shot(c,"wiring");
            close(c);
            close(c);
        }
    }
}
