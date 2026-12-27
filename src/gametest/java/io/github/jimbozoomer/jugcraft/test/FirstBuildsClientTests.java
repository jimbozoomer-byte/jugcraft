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
        QuestReview.open(c);
        QuestReview.node(c,"build");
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
            QuestReview.chart(c,"first_builds");shot(c,"tree");QuestReview.node(c,"POWER/0");
            await(c,"Power");
            shot(c,"power");
            press(c,"Pin supplies");
            await(c,"Unpin supplies");
            c.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned. Still need. 7 supplies"));
            shot(c,"pin");
            c.runOnClient(mc -> mc.gui.setScreen(null));
            host.runCommand("give @p minecraft:coal 3");
            host.runCommand("give @p minecraft:spruce_planks");
            host.runCommand("give @p minecraft:mangrove_planks");
            host.runCommand("give @p minecraft:cobblestone 17");
            c.waitTicks(24);
            c.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            shot(c,"shopping");
            open(c);
            press(c,"First builds");QuestReview.node(c,"POWER/0");
            await(c,"7 × Cobblestone");
            c.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned. Still need. 5 supplies"));
            press(c,"Steel");
            await(c,"Pin supplies");
            press(c,"Power");
            await(c,"Unpin supplies");
            host.runCommand("give @p minecraft:cobblestone 7");
            host.runCommand("give @p minecraft:raw_iron 7");
            host.runCommand("give @p minecraft:raw_copper 2");
            host.runCommand("give @p jugcraft:raw_osmium 3");
            host.runCommand("give @p minecraft:redstone 4");
            c.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("Supplies covered"));
            c.runOnClient(mc -> {
                mc.gui.setScreen(null);
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            c.waitTicks(15);
            shot(c,"packed");
            open(c);
            press(c,"First builds");QuestReview.node(c,"POWER/0");
            press(c,"Unpin supplies");
            await(c,"Pin supplies");
            host.runCommand("clear @p");
            press(c,"Full kit");
            press(c,"Look for osmium");
            press(c,"Check for osmium");
            c.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("No trace in this sample"));
            shot(c,"old_ground");
            press(c,"Make a circuit");
            press(c,"Four more circuits");
            c.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("0 of 7 supplies packed"));
            press(c,"Pin list");
            c.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned"));
            close(c);
            await(c,"Four more circuits");
            press(c,"Four more circuits");
            await(c,"Unpin");
            press(c,"Unpin");
            close(c);
            press(c,"Build the generator");
            shot(c,"generator");
            press(c,"Count one in use");
            await(c,"Counted   /   Undo");
            press(c,"Packing list");
            host.runCommand("give @p jugcraft:metallurgic_infuser");
            host.runCommand("give @p jugcraft:osmium_ingot");
            c.waitTicks(20);
            shot(c,"traded");
            press(c,"Steel");
            press(c,"Full kit");
            shot(c,"steel");
            press(c,"Infuse twice");
            shot(c,"carbon");
            press(c,"Unpowered");
            press(c,"Pin supplies");
            await(c,"Unpin supplies");
            c.runOnClient(mc -> mc.gui.setScreen(null));
            open(c);
            press(c,"First builds");QuestReview.node(c,"alternative");
            QuestReview.chart(c,"hand_workshop");QuestReview.node(c,"STEEL/0");
            await(c,"JUGANISM");
            press(c,"Unpin supplies");
            press(c,"Raise the foundry");
            shot(c,"foundry");
            press(c,"Next step");
            press(c,"Packing list");
            press(c,"Cable");
            press(c,"Connect machines");
            shot(c,"universal_cable");
            press(c,"Unpowered");
            press(c,"Build a small kiln");
            shot(c,"kiln");
            press(c,"Circuits");
            press(c,"Make a circuit");
            shot(c,"basic_circuit");
            press(c,"Unpowered");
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
            c.runOnClient(mc->GuideAtlas.show(mc.gui.screen(),"technology","metallurgic_infuser"));
            QuestReview.node(c,"metallurgic_infuser");
            shot(c,"entry");
            boolean compact=c.computeOnClient(mc->mc.gui.screen().children().stream()
                    .anyMatch(w->w instanceof Button b && b.getMessage().getString().equals("Builds")));
            press(c,compact?"Builds":"First builds");QuestReview.node(c,"POWER/0");
            press(c,"Power");
            press(c,"Add the infuser");
            shot(c,"wiring");
            close(c);
            close(c);
        }
    }
}
