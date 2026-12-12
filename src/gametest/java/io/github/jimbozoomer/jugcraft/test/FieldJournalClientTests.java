package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class FieldJournalClientTests implements FabricClientGameTest {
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
    private void find(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
    }
    private void shot(ClientGameTestContext c, String name) { c.waitTicks(4); c.takeScreenshot("journal_" + name); }
    private void close(ClientGameTestContext c) { c.runOnClient(mc -> mc.gui.screen().onClose()); }

    @Override public void runTest(ClientGameTestContext c) {
        try (var session = c.worldBuilder().adjustSettings(s -> {
            for (var p : s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            session.getConnection().waitForChunksRender();
            var host = session.getServer();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("advancement grant @p only jugcraft:long_night/houses theatre");
            c.runOnClient(mc -> EncyclopediaClient.open(mc, EncyclopediaScreen.Back.GAME));
            c.waitFor(mc -> EncyclopediaClient.navigator().received());
            c.runOnClient(mc -> ((EncyclopediaScreen) mc.gui.screen()).showContents());
            await(c, "Goals");
            shot(c, "contents");
            press(c, "Goals");
            await(c, "Pin goal");
            shot(c, "workshop");
            find(c, "four houses");
            press(c, "The four houses");
            press(c, "Save");
            await(c, "Remove");
            press(c, "Pin goal");
            await(c, "Unpin");
            shot(c, "hollow");
            press(c, "Read   ");
            c.waitFor(mc -> mc.gui.screen() instanceof BlackpineAtlasScreen);
            close(c);
            press(c, "All");
            find(c, "plan a night outside");
            press(c, "Open page");
            c.waitFor(mc -> mc.gui.screen() instanceof EncyclopediaScreen book
                    && book.page().equals("night_garden") && book.section() == 2);
            shot(c, "linked_topic");
            press(c, "Back to index");
            await(c, "3. Plan a night outside");
            find(c, "technology map");
            press(c, "Open page");
            c.waitFor(mc -> mc.gui.screen() instanceof EncyclopediaRoutesScreen map && map.mapShown());
            close(c);
            find(c, "the road ahead");
            press(c, "Open page");
            c.waitFor(mc -> mc.gui.screen() instanceof HandbookScreen);
            close(c);
            find(c, "aurora concert globe");
            shot(c, "search");
            press(c, "Open page");
            c.waitFor(mc -> mc.gui.screen() instanceof BlackpineAtlasScreen);
            close(c);
            press(c, "Saved");
            await(c, "Remove");
            shot(c, "saved");
            int scale = c.computeOnClient(mc -> mc.options.guiScale().get());
            c.runOnClient(mc -> { mc.options.guiScale().set(2); mc.resizeGui(); });
            shot(c, "large");
            c.runOnClient(mc -> { mc.options.guiScale().set(scale); mc.resizeGui(); });
            press(c, "Back to book");
            close(c);
            shot(c, "tracked");
            c.runOnClient(mc -> EncyclopediaClient.open(mc, EncyclopediaScreen.Back.GAME));
            c.runOnClient(mc -> ((EncyclopediaScreen) mc.gui.screen()).showContents());
            await(c, "Goals");
            press(c, "Goals");
            await(c, "Unpin");
            press(c, "Unpin");
            await(c, "Pin goal");
            press(c, "Remove");
            await(c, "Save");
            close(c);
            close(c);
        }
    }
}
