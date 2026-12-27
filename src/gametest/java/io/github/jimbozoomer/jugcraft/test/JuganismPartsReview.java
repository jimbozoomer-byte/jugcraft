package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.HandbookScreen;
import java.io.IOException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Check the packaged grids in both books and follow the material links on the real screens. */
public final class JuganismPartsReview implements FabricClientGameTest {
    private static Set<String> destinations(JsonArray chapters) {
        var ids = new HashSet<String>();
        for (var entry : chapters) {
            var chapter = entry.getAsJsonObject();
            String title = chapter.get("title").getAsString();
            if (!chapter.has("group") && !title.equals("Getting Started") && !title.equals("JUGANISM")) continue;
            for (var raw : chapter.getAsJsonArray("pages")) {
                var page = raw.getAsJsonObject();
                if (page.has("craft")) ids.add(page.getAsJsonObject("craft").get("result").getAsString());
                if (page.has("products")) for (var item : page.getAsJsonArray("products")) ids.add(item.getAsString());
            }
        }
        return ids;
    }

    private static void checkBooks(ClientGameTestContext test) {
        test.runOnClient(mc -> {
            var file = mc.getResourceManager().getResource(Jugcraft.id("handbook/en_us.json")).orElseThrow();
            try (var reader = file.openAsReader()) {
                var book = JsonParser.parseReader(reader).getAsJsonObject();
                var guide = book.getAsJsonArray("engineering");
                var linked = destinations(guide);
                linked.retainAll(destinations(book.getAsJsonArray("chapters")));
                var missing = new HashSet<String>();
                for (var chapter : guide) {
                    for (var raw : chapter.getAsJsonObject().getAsJsonArray("pages")) {
                        var page = raw.getAsJsonObject();
                        if (page.has("craft")) {
                            for (var item : page.getAsJsonObject("craft").getAsJsonArray("grid"))
                                if (!item.isJsonNull()) missing.add(item.getAsString());
                        }
                        for (var key : new String[]{"column", "layout"}) {
                            if (!page.has(key)) continue;
                            for (var row : page.getAsJsonArray(key))
                                missing.add(row.getAsJsonObject().get("item").getAsString());
                        }
                    }
                }
                missing.removeIf(id -> !id.startsWith("jugcraft:") || linked.contains(id));
                if (!missing.isEmpty()) throw new AssertionError("Parts missing from one or both guides " + missing);
            } catch (IOException error) {
                throw new AssertionError(error);
            }
        });
    }

    private static void page(ClientGameTestContext test, String expected) {
        test.waitTicks(4);
        test.runOnClient(mc -> {
            var actual = mc.gui.screen().getNarrationMessage().getString();
            if (!actual.endsWith(". " + expected)) throw new AssertionError("Expected " + expected + ", saw " + actual);
        });
    }

    private static void search(ClientGameTestContext test, String title) {
        search(test, title, title);
    }

    private static void search(ClientGameTestContext test, String title, String expected) {
        test.runOnClient(mc -> {
            var guide = (HandbookScreen)mc.gui.screen();
            guide.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
            for (char ch : title.toLowerCase(Locale.ROOT).toCharArray()) guide.charTyped(new CharacterEvent(ch));
            guide.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
        });
        page(test, expected);
    }

    private static void follow(ClientGameTestContext test, String title) {
        // Only fully visible ingredient buttons are active. Smaller windows can need scrolling.
        for (int attempt = 0; attempt < 20; attempt++) {
            boolean found = test.computeOnClient(mc -> {
                var screen = (HandbookScreen)mc.gui.screen();
                for (var child : screen.children()) {
                    if (child instanceof Button button && button.visible && button.getMessage().getString().equals("Read " + title)) {
                        button.onPress(new MouseButtonInfo(0, 0));
                        return true;
                    }
                }
                screen.keyPressed(new KeyEvent(InputConstants.KEY_DOWN, 0, 0));
                return false;
            });
            if (found) {
                page(test, title);
                return;
            }
            test.waitTicks(2);
        }
        throw new AssertionError("Missing ingredient link to " + title);
    }

    private static void packing(ClientGameTestContext test, boolean engineering) {
        search(test, "Four more circuits");
        if (engineering) {
            test.clickScreenButton("Pin list");
            test.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("3 of 7 supplies packed. Supplies pinned"));
            test.takeScreenshot("square_supplies");
        }
        search(test, "Stock the glass line");
        test.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("4 of 9 supplies packed"));
        if (engineering) {
            test.clickScreenButton("Pin list");
            test.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned"));
            test.takeScreenshot("glass_supplies");
            search(test, "Four more circuits");
            test.runOnClient(mc -> {
                if (mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned"))
                    throw new AssertionError("Two supply lists were pinned");
            });
        } else {
            test.clickScreenButton("Unpin");
            test.waitFor(mc -> !mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned"));
        }
    }

    @Override public void runTest(ClientGameTestContext test) {
        try (var world = test.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            world.getServer().runCommand("time set day");
            checkBooks(test);
            var host = world.getServer();
            host.runCommand("give @p jugcraft:basic_circuit 4");
            host.runCommand("give @p minecraft:iron_ingot 11");
            host.runCommand("give @p minecraft:birch_planks 5");
            host.runCommand("give @p minecraft:mangrove_planks 3");
            host.runCommand("item replace entity @p weapon.offhand with minecraft:redstone 8");
            test.waitTicks(20);
            test.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            for (boolean engineering : new boolean[]{true, false}) {
                test.runOnClient(mc -> mc.gui.setScreen(engineering ? HandbookScreen.engineering() : new HandbookScreen()));
                test.waitTicks(6);
                packing(test, engineering);
                search(test, "Power the glass line");
                if (engineering) test.takeScreenshot("glass_wiring");
                search(test, "QIO Auto Crafter", "QIO Autocrafter");
                search(test, "Blueprint Builder");
                follow(test, "Blueprint Table");
                if (engineering) test.takeScreenshot("builder_table");
                search(test, "Electric Furnace", "Energized Smelter");
                search(test, "Circuit Assembler", "Your First Circuit");
                search(test, "Crusher", "JUGANISM Crusher");
                if (!engineering) {
                    search(test, "Acid Concentrator", "Concentrator");
                    search(test, "Biogas Cleaner", "Gas Scrubber");
                    search(test, "Digestate Separator", "Filter Press");
                    search(test, "Chloride Drying Oven", "Industrial Oven");
                    search(test, "PTFE Sintering Oven", "Industrial Oven");
                    test.runOnClient(mc -> mc.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_RIGHT, 0, 0)));
                    page(test, "PTFE Sintering Oven");
                }
                search(test, "Basic Control Circuit", "Your First Circuit");
                search(test, "QIO Crafting Terminal", "QIO Dashboard");
                search(test, "Crafting Pattern", "Repeating a formula");
                search(test, "Triple ore");
                follow(test, "Advanced Circuit");
                if (engineering) test.takeScreenshot("advanced_circuit");
                follow(test, "Infused Alloy");
                test.clickScreenButton("Back");
                page(test, "Advanced Circuit");
                follow(test, "Your First Circuit");
                search(test, "Ultimate Circuit");
                follow(test, "Atomic Alloy");
                if (engineering) test.takeScreenshot("atomic_alloy");
                follow(test, "Refined Obsidian Dust");
                follow(test, "JUGANISM Crusher");
                for (var upgrade : new String[]{"Speed Upgrade", "Energy Upgrade", "Chemical Upgrade"}) {
                    search(test, upgrade);
                    follow(test, "Dust for upgrades");
                    follow(test, "Enrichment Chamber");
                }
                search(test, "Colored HDPE");
                follow(test, "HDPE Sheet");
                if (engineering) test.takeScreenshot("hdpe_sheet");
                follow(test, "HDPE Pellets");
                follow(test, "Pressurized Reaction Chamber");
                search(test, "Ultimate Induction Cell");
                follow(test, "Ultimate Energy Cube");
                follow(test, "Elite Energy Cube");
                follow(test, "Advanced Energy Cube");
                follow(test, "Energy Cube");
                test.runOnClient(mc -> mc.gui.screen().onClose());
            }
        }
    }
}
