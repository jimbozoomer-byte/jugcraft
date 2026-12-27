package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.io.IOException;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.HandbookScreen;
import io.github.jimbozoomer.jugcraft.client.GuideAtlas;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Check the links through the actual book rather than assuming stable chapter offsets. */
public final class JuganismTopicsReview implements FabricClientGameTest {
    private static void check(ClientGameTestContext test, String expected) {
        test.waitTicks(4);
        test.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof HandbookScreen screen)
                    || !screen.getNarrationMessage().getString().contains(expected))
                throw new AssertionError("Missing page " + expected + " in " + mc.gui.screen().getNarrationMessage().getString());
        });
    }

    private static void click(ClientGameTestContext test, String button) {
        test.clickScreenButton(button);
        test.waitTicks(4);
    }

    private static void visit(ClientGameTestContext test, String topic, String tree) {
        test.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof GuideAtlas atlas)
                    || !atlas.open("juganism", "") || atlas.nodeCount() != 36
                    || !atlas.activate(topic) || !atlas.currentTree().equals(tree))
                throw new AssertionError("Broken topic link " + topic);
        });
        test.waitTicks(4);
    }

    private static void read(ClientGameTestContext test, String page) {
        test.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof GuideAtlas atlas) || !atlas.activate(page))
                throw new AssertionError("Missing engineering tree node " + page);
        });
    }

    @Override public void runTest(ClientGameTestContext test) {
        try (var world = test.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            world.getServer().runCommand("time set day");
            test.runOnClient(mc -> mc.gui.setScreen(new HandbookScreen()));
            test.waitTicks(6);
            click(test, "Topics");
            test.takeScreenshot("engineering_map");
            test.runOnClient(mc -> {
                var atlas = (GuideAtlas)mc.gui.screen();
                if (!atlas.currentTree().equals("engineering") || atlas.nodeCount() != 41)
                    throw new AssertionError("Expected Engineering overview");
                var resource = mc.getResourceManager().getResource(Jugcraft.id("handbook/en_us.json")).orElseThrow();
                try (var reader = resource.openAsReader()) {
                    var chapters = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("engineering");
                    int expected = 0, actual = 0;
                    var visited = new java.util.HashSet<String>();
                    for (var el : chapters) {
                        var topic = el.getAsJsonObject();
                        String title = topic.get("title").getAsString();
                        expected += topic.getAsJsonArray("pages").size();
                        if (!atlas.open("juganism", "") || !atlas.activate(title)
                                || !atlas.currentTree().startsWith("juganism_"))
                            throw new AssertionError("Broken workshop topic " + title);
                        if (!visited.add(atlas.currentTree())) continue;
                        actual += atlas.nodeCount();
                        if (atlas.currentTree().equals("juganism_start")) {
                            // The circuit diagram is a live link in addition to the handbook pages.
                            if (!atlas.activate("diagram") || !atlas.currentTree().equals("tech_first"))
                                throw new AssertionError("Missing first circuit diagram");
                            actual--;
                        }
                    }
                    if (visited.size() != 6 || actual != expected)
                        throw new AssertionError("Expected " + expected + " workshop pages, got " + actual);
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            });
            visit(test, "First steps", "juganism_start");
            read(test, "First steps/Your First Circuit");
            check(test, "of 4 supplies packed");
            click(test, "Pin list");
            check(test, "Supplies pinned");
            click(test, "Unpin");
            click(test, "Topics");
            test.runOnClient(mc -> {
                var atlas = (GuideAtlas)mc.gui.screen();
                if (!atlas.open("engineering_metals", "") || !atlas.activate("Steel/Arms: Blades of Skill"))
                    throw new AssertionError("Missing short grid");
            });
            check(test, "Arms: Blades of Skill");
            click(test, "Topics");
            visit(test, "Machine sides", "juganism_automation");
            test.takeScreenshot("automation_topics");
            read(test, "Machine sides");
            check(test, "Machine sides");
            test.takeScreenshot("machine_sides");
            click(test, ">");
            check(test, "Automatic output");
            click(test, "Topics");
            test.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof GuideAtlas atlas) || !atlas.currentTree().equals("juganism_automation"))
                    throw new AssertionError("Lost the workshop tree on return");
                atlas.onClose();
            });
            check(test, "Progression");
            test.runOnClient(mc -> {
                var guide = (HandbookScreen)mc.gui.screen();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
                for (char ch : "wire the square".toCharArray()) guide.charTyped(new CharacterEvent(ch));
            });
            check(test, "Wire the square");
            click(test, "Read Enrichment Chamber");
            check(test, "Getting Started");
            click(test, "Back");
            check(test, "Wire the square");

            test.runOnClient(mc -> mc.gui.setScreen(HandbookScreen.engineering()));
            check(test, "Engineering Guide");
            for (var pair : new String[][]{{"power", "Fusion reactor"}, {"materials", "Machining"},
                    {"advanced", "Overclockers"}, {"gear", "Weapons"}}) {
                click(test, "Topics");
                visit(test, pair[1], "juganism_" + pair[0]);
                if ("gear".equals(pair[0])) test.takeScreenshot("gear_topics");
                read(test, pair[1]);
                check(test, pair[1]);
            }
            test.runOnClient(mc -> {
                var guide = (HandbookScreen)mc.gui.screen();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
                for (char ch : "meka-bow".toCharArray()) guide.charTyped(new CharacterEvent(ch));
            });
            check(test, "Meka-Bow");
            test.takeScreenshot("bow_search");
            click(test, "Topics");
            visit(test, "First steps", "juganism_start");
            read(test, "First steps");
            check(test, "Engineering Guide");
            click(test, ">");
            check(test, "Which machine first?");
            test.runOnClient(mc -> {
                var guide = (HandbookScreen)mc.gui.screen();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
                for (char ch : "wire the square".toCharArray()) {
                    if (ch == 'e' && !guide.keyPressed(new KeyEvent(InputConstants.KEY_E, 0, 0)))
                        throw new AssertionError("Typing E must stay in search");
                    guide.charTyped(new CharacterEvent(ch));
                }
                String first = guide.getNarrationMessage().getString();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_DOWN, 0, 0));
                if (!first.equals(guide.getNarrationMessage().getString())) throw new AssertionError("Duplicate wiring results");
                guide.keyPressed(new KeyEvent(InputConstants.KEY_HOME, 0, 0));
            });
            check(test, "Wire the square");
            test.takeScreenshot("wiring_plan");
            click(test, "Read Enrichment Chamber");
            check(test, "Enrichment Chamber");
            test.takeScreenshot("linked_chamber");
            click(test, "Read Infusing Steel");
            check(test, "Infusing Steel");
            test.takeScreenshot("linked_casing");
            click(test, "Back");
            check(test, "Enrichment Chamber");
            test.runOnClient(mc -> mc.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
            check(test, "Wire the square");
            test.runOnClient(mc -> {
                var screen = (HandbookScreen)mc.gui.screen();
                screen.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
                if (!(screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox search)
                        || !search.getValue().equals("wire the square")) throw new AssertionError("Lost search on return");
                screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0));
            });
            test.runOnClient(mc -> {
                var guide = (HandbookScreen)mc.gui.screen();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
                for (char ch : "stack the glass line".toCharArray()) guide.charTyped(new CharacterEvent(ch));
            });
            check(test, "Stack the glass line");
            test.takeScreenshot("glass_plan");
            click(test, "Read Energized Smelter");
            check(test, "Energized Smelter");
            click(test, "Back");
            check(test, "Stack the glass line");
            test.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
