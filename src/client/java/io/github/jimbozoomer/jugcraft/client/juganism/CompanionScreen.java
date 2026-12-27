package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.CompanionMenu;
import io.github.jimbozoomer.jugcraft.juganism.MinerEdit;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.juganism.CompanionMenu.*;

public final class CompanionScreen extends AbstractContainerScreen<CompanionMenu> {
    private static final int INK = 0xff30383e, MINT = 0xff90efce, SKY = 0xffa7d9ff, GOLD = 0xffffce78, WHITE = 0xffedf7f7;
    private static final String[] TABS = {"Survey", "Filters", "Search", "Library", "Links", "Relocate"};
    private static final int[] PAGES = {0, 1, 4, 5, 2, 3};
    private static final int RESULT = -12, BEFORE = -16, AFTER = -17, FILE = -18;
    private static final String[] ZONE_FIELDS = {"Radius", "Min Y", "Max Y"};
    private static final String[] ROUTES = {"Power", "Import", "Export"};
    private static final String[] HINTS = {
        "Edit a draft, then Push to a stopped and reset miner.",
        "Draft only. Push to apply.",
        "Pause the miner and reset before pushing.",
        "Add a valid filter. Standard miners take one ore rule.",
        "Miner changed. Push again within 5s to overwrite.",
        "Settings applied. Start when ready.",
        "Copied current miner settings.",
        "Remove a rule first. Six filters per draft.",
        "Select a block. Fill requires plain stone or similar.",
        "Saved one preset on this Companion.",
        "Confirm within 5s. One jump costs 80 million JE.",
        "Finish the zone and check the whole machine.",
        "Charge the Companion to 80 million JE.",
        "No clear, loaded site. Check floor and permissions.",
        "Travel log full. Choose a manual destination.",
        "Filter list saved. Open Library on any Quantum Miner.",
        "Use 1 to 24 letters, digits, spaces, dots, - or _.",
        "Save again within 5s to replace this list.",
        "Library full. Delete a list or replace one.",
        "Delete again within 5s to confirm.",
        "Removed from your library.",
        "Filters loaded. Check the draft before Push.",
        "That filter is already in the draft.",
        "Unavailable block or tag. Try another sample.",
        "Outside the allowed range. Check both heights."
    };
    private record Control(int page, int id, Button widget) {}
    private final List<Control> controls = new ArrayList<>();
    private int page;
    private final EditBox[] values = new EditBox[3];
    private EditBox query, file;
    private ClientMinerSearch index;

    public CompanionScreen(CompanionMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 308, 222);
    }
    private Button button(int tab, String text, int x, int y, int w, int id, String help) {
        var b = Button.builder(Component.literal(text), unused -> {
            if (id <= BEFORE && id >= FILE) {
                if (id == FILE) sendName();
                else index.turn(id == BEFORE ? -1 : 1);
            } else if (id <= RESULT) addResult(RESULT - id);
            else if (id < 0) {
                page = -id - 1;
                setFocused(null);
                if (page == 4) {
                    if (index == null) index = new ClientMinerSearch();
                    setFocused(query);
                } else if (page == 5) setFocused(file);
            } else send(id);
        }).bounds(leftPos + x, topPos + y, w, 17).build();
        if (help != null) b.setTooltip(Tooltip.create(Component.literal(help)));
        controls.add(new Control(tab, id, b));
        return addRenderableWidget(b);
    }

    private void send(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }
    private void sendName() {
        if (!file.getValue().isBlank()) ClientPlayNetworking.send(
                new MinerEdit(menu.containerId, MinerEdit.FILE, file.getValue(), ""));
    }
    private void addResult(int i) {
        var result = index == null ? null : index.row(i);
        if (result != null && menu.size() < 6) ClientPlayNetworking.send(
                new MinerEdit(menu.containerId, MinerEdit.FILTER, result.id(), result.group()));
    }
    private EditBox field(int x, int y, int width, int length, String hint) {
        var box = new EditBox(font, leftPos + x, topPos + y, width, 17, Component.literal(hint));
        box.setHint(Component.literal(hint).withColor(0x99babe));
        box.setMaxLength(length);
        return addRenderableWidget(box);
    }
    @Override protected void containerTick() {
        super.containerTick();
        if (page == 4 && index != null) index.tick();
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (event.input() != InputConstants.KEY_ESCAPE && getFocused() instanceof EditBox box && box.visible) {
            if (event.input() == InputConstants.KEY_RETURN || event.input() == InputConstants.KEY_NUMPADENTER) {
                if (box == query) addResult(0);
                else if (box == file) sendName();
                else for (int i = 0; i < 3; i++) if (box == values[i] && !box.getValue().isBlank()) {
                    ClientPlayNetworking.send(new MinerEdit(menu.containerId, i, box.getValue(), ""));
                    box.setValue("");
                    setFocused(null);
                }
            } else box.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    private int ruleAt(double x, double y) {
        if (page != 1 || y < 118 || y >= 172 || x < 8 || x >= 300 || (x - 8) % 146 >= 104) return -1;
        int i = (int)(y - 118) / 18 * 2 + (x >= 154 ? 1 : 0);
        return i < menu.size() ? i : -1;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int rule = ruleAt(event.x() - leftPos, event.y() - topPos);
        if (event.button() == 0 && rule > 0 && menu.quantum()) {
            send(FIRST + rule);
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override protected void init() {
        super.init();
        controls.clear();
        for (int i = 0; i < TABS.length; i++) button(-1, TABS[i], 8 + i * 49, 49, 47, -1 - PAGES[i], null);
        String search = query == null ? "" : query.getValue();
        String name = file == null ? "" : file.getValue();
        query = field(9, 70, 189, 120, "Block name, ID, #tag or @mod");
        query.setValue(search);
        query.setResponder(text -> { if (index != null) index.search(text); });
        file = field(9, 70, 165, 24, "Name this filter list");
        file.setValue(name);
        button(4, "<", 202, 70, 19, BEFORE, "Previous results");
        button(4, ">", 280, 70, 19, AFTER, "Next results");
        button(5, "Save list", 175, 70, 60, FILE, "Save filters and fills to your private library. Type an existing name to replace it.");
        button(5, "<", 238, 70, 18, PREVIOUS, "Previous saved lists");
        button(5, ">", 281, 70, 18, NEXT, "Next saved lists");
        for (int i = 0; i < 4; i++) {
            button(4, "+", 270, 92 + i * 20, 26, RESULT - i, "Add this rule to the draft.");
            button(5, "Use", 197, 92 + i * 20, 36, RESTORE + i, "Load just the filter rules and fills into this draft.");
            button(5, "Delete", 234, 92 + i * 20, 62, ERASE + i, "Click twice to erase this saved list.");
        }
        button(-1, "Pull", 8, 197, 48, PULL, "Copy the live settings into this draft.");
        button(-1, "Push", 57, 197, 48, PUSH, "Apply only while stopped and reset.");
        button(-1, "Start", 111, 197, 59, START, "Pause retains paid work.");
        button(-1, "Reset", 171, 197, 52, RESET, "Discard the paused search and paid progress.");
        button(-1, "Inventory", 226, 197, 74, BACK, "Return to the machine inventory.");
        button(-1, "Save", 225, 197, 37, SAVE, "Save this draft to the Companion.");
        button(-1, "Load", 263, 197, 37, LOAD, "Restore this Companion's saved preset.");
        for (int i = 0; i < 3; i++) {
            int y = 81 + i * 32;
            values[i] = field(55, y, 38, 6, ZONE_FIELDS[i]);
            values[i].setCentered(true);
            values[i].setHint(Component.empty());
            String bounds = i == 0 ? "0 to 128" : menu.lowest() + " to " + menu.highest();
            values[i].setTooltip(Tooltip.create(Component.literal(ZONE_FIELDS[i] + "  " + bounds + ". Press Enter to apply.")));
            button(0, "<<", 9, y, 23, ZONE + 4 * i, "Reduce by 10");
            button(0, "-", 33, y, 21, ZONE + 4 * i + 1, "Reduce by 1");
            button(0, "+", 94, y, 21, ZONE + 4 * i + 2, "Increase by 1");
            button(0, ">>", 116, y, 23, ZONE + 4 * i + 3, "Increase by 10");
            button(2, "<", 76, y, 22, LINK + 2 * i, "Previous route");
            button(2, ">", 205, y, 22, LINK + 2 * i + 1, "Next route");
        }
        button(0, "Scan", 146, 147, 68, SCAN, "Count accessible matches in loaded chunks without mining.");
        button(0, "Silk", 215, 147, 84, SILKY, "Use Silk Touch for twelve times the JE.");
        for (int i = 0; i < 9; i++) button(1, "", 9 + 20 * i, 76, 19, SELECT + i, null);
        button(1, "Exact", 190, 76, 109, MODE, "Cycle exact block, namespace and item tags.");
        button(1, "Add", 9, 98, 32, ADD, "Copy the selected hotbar block into the filter list.");
        button(1, "Ores", 42, 98, 34, ORE, "Include every ore and mineral sand.");
        button(1, "Refinery", 77, 98, 61, REFINERY, "Add ores the refinery can process. Use Silk Touch to bring home ore blocks.");
        button(1, "Clear", 139, 98, 37, CLEAR, "Clear all filters. An empty list never mines.");
        button(1, "Fill", 177, 98, 32, FILL, "Select a plain replacement block. Click it again to leave air.");
        button(1, "Include", 210, 98, 89, INVERT, "Inverse excludes the listed blocks.");
        for (int i = 0; i < 6; i++) {
            int x = 113 + i % 2 * 146, y = 118 + i / 2 * 18;
            button(1, "F", x, y, 19, BACKFILL + i, "Set this rule's fill from the hotbar. Select an empty slot for air. Repeat to use the default.");
            button(1, "x", x + 21, y, 18, REMOVE + i, "Remove this rule.");
        }
        button(2, "Signal", 231, 81, 68, SIGNAL, "Run with low signal, high signal or ignore redstone.");
        button(2, "Import", 231, 113, 68, AUTO_IN, "Draw replacement blocks from the selected inventory.");
        button(2, "Export", 231, 145, 68, AUTO_OUT, "Send one stack every half second.");
        button(3, "Next zone", 10, 146, 139, MOVE, "Jump to a clear, unvisited neighbouring zone.");
        button(3, "In front of me", 154, 146, 144, NEAR, "Move four blocks ahead at your feet in this dimension.");
    }

    private String fit(String text, int w) {
        return font.width(text) <= w ? text : font.plainSubstrByWidth(text, w - 10) + "...";
    }
    private static String unit(long amount) {
        if (amount < 1000) return amount + " JE";
        if (amount < 1_000_000) return String.format(Locale.ROOT, "%.1f kJE", amount / 1000.0);
        if (amount < 1_000_000_000) return String.format(Locale.ROOT, "%.1f MJE", amount / 1e6);
        return String.format(Locale.ROOT, "%.1f GJE", amount / 1e9);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        query.visible = page == 4;
        file.visible = page == 5;
        for (int i = 0; i < 3; i++) {
            var field = values[i];
            field.visible = page == 0 && menu.quantum();
        }
        for (var c : controls) {
            var b = c.widget();
            int id = c.id();
            b.visible = (c.page() < 0 || page == c.page()) && (id != BACK || !menu.remote())
                    && (id != SAVE && id != LOAD || menu.remote()) && (id < REMOVE || id >= REMOVE + 6 || id - REMOVE < menu.size());
            b.active = id != -1 - page && (menu.quantum() || id != -3 && id != REFINERY && id != INVERT && id != FILL && id != MODE)
                    && (id != -4 || menu.quantum() && menu.remote()) && (id != RESET || !menu.running())
                    && (id != MOVE && id != NEAR || menu.complete() && menu.jumps() > 0 && !menu.running());
            if (id == -5 || id == -6) b.active &= menu.quantum();
            if (id >= BACKFILL && id < BACKFILL + 6) {
                b.visible &= menu.quantum() && id - BACKFILL < menu.size();
                b.active &= !menu.inverse();
            }
            if (id >= RESTORE && id < ERASE + 4)
                b.visible &= menu.entrySize(id >= ERASE ? id - ERASE : id - RESTORE) != 0;
            if (id == PREVIOUS) b.active &= menu.page() > 0;
            if (id == NEXT) b.active &= (menu.page() + 1) * 4 < menu.lists();
            if (id == FILE) b.active &= !file.getValue().isBlank() && menu.size() > 0;
            if (id <= RESULT && id > BEFORE) {
                b.visible &= index != null && index.row(RESULT - id) != null;
                b.active &= menu.size() < 6;
            }
            if (id == BEFORE) b.active &= index != null && index.page() > 0;
            if (id == AFTER) b.active &= index != null && index.page() + 1 < index.pages();
            if (!b.visible) continue;
            String label = switch (id) {
                case START -> menu.running() ? "Pause" : "Start";
                case AUTO_IN -> menu.importing() ? "On" : "Off";
                case AUTO_OUT -> menu.exporting() ? "On" : "Off";
                case SIGNAL -> menu.signal();
                case SILKY -> menu.silk() ? "Silk on" : "Silk off";
                case INVERT -> menu.inverse() ? "Exclude" : "Include";
                case MODE -> fit(menu.mode(-1), 102);
                default -> null;
            };
            if (label != null) b.setMessage(Component.literal(label));
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        if (page == 1) {
            int x = mx - leftPos, y = my - topPos;
            if (x >= 9 && x < 189 && y >= 75 && y < 94 && !menu.hotbar((x - 9) / 20).isEmpty())
                g.setTooltipForNextFrame(font, menu.hotbar((x - 9) / 20).getHoverName(), mx, my);
            int i = ruleAt(x, y);
            if (i >= 0) {
                String summary = rule(i);
                if (menu.quantum() && !menu.inverse()) {
                    var fill = menu.custom(i) ? menu.override(i) : menu.filler();
                    summary += "  /  " + (fill.isEmpty() ? "Air" : fill.getHoverName().getString());
                    if (!menu.custom(i)) summary += " (default)";
                }
                if (i > 0 && menu.quantum()) summary += "  /  Click to move first";
                g.setTooltipForNextFrame(font, Component.literal(summary), mx, my);
            }
        } else if ((page == 4 || page == 5) && my >= topPos + 91 && my < topPos + 171
                && mx >= leftPos + 10 && mx < leftPos + (page == 4 ? 269 : 196)) {
            int i = (my - topPos - 91) / 20;
            String text = page == 4 ? index.row(i) == null ? "" : index.row(i).identity() : menu.entryName(i);
            if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 20, 292, 26);
        panel(g, "inner_screen", leftPos + 8, topPos + 174, 292, 19);
        if (page == 0) {
            panel(g, "inner_screen", leftPos + 145, topPos + 71, 155, 72);
            for (int i = 0; i < 3; i++) panel(g, "inner_screen", leftPos + 54, topPos + 81 + 32 * i, 40, 17);
        }
        if (page == 1) panel(g, "inner_screen", leftPos + 8, topPos + 116, 292, 57);
        if (page == 2) for (int i = 0; i < 3; i++) panel(g, "inner_screen", leftPos + 98, topPos + 81 + 32 * i, 107, 17);
        if (page == 3) panel(g, "inner_screen", leftPos + 8, topPos + 72, 292, 69);
        if (page == 4 || page == 5) {
            panel(g, "inner_screen", leftPos + 8, topPos + 89, 292, 84);
            for (int i = 0; i < 4; i += 2)
                g.fill(leftPos + 11, topPos + 91 + i * 20, leftPos + 297, topPos + 111 + i * 20, 0x201e6580);
        }
    }
    private void center(GuiGraphicsExtractor g, int x, int y, String s, int color) {
        g.text(font, s, x - font.width(s) / 2, y, color, false);
    }
    private void right(GuiGraphicsExtractor g, int x, int y, String s, int color) {
        g.text(font, s, x - font.width(s), y, color, false);
    }
    private String rule(int i) {
        var item = menu.filter(i);
        String type = menu.mode(i);
        return item.isEmpty() ? "All ores" : type.equals("Exact") ? item.getHoverName().getString() : type;
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 8, INK, false);
        right(g, 297, 8, menu.quantum() ? "Quantum" : "Standard", INK);
        g.text(font, menu.status(), 15, 27, MINT, false);
        center(g, 150, 27, unit(menu.charge()), WHITE);
        right(g, 293, 27, menu.mined() + " mined", SKY);
        g.fill(15, 38, 293, 41, 0xff47595a);
        g.fill(15, 38, 15 + 278 * menu.progress() / 1000, 41, 0xff52d0ae);
        String note = HINTS[menu.message()];
        if (page == 0) {
            for (int i = 0; i < 3; i++) {
                center(g, 74, 70 + 32 * i, ZONE_FIELDS[i], INK);
                if (!menu.quantum() || values[i].getValue().isEmpty() && !values[i].isFocused())
                    center(g, 74, 86 + 32 * i, "" + menu.field(i), WHITE);
            }
            g.text(font, "DRAFT", 152, 78, SKY, false);
            right(g, 292, 78, menu.size() + (menu.size() == 1 ? " filter" : " filters"), WHITE);
            String scan = menu.waiting() ? "Chunk unloaded" : menu.scan() < 0 ? "Not scanned" : menu.scan() == 1000 ? "Complete" : menu.scan() / 10 + "%";
            g.text(font, scan, 152, 91, menu.waiting() ? GOLD : MINT, false);
            if (menu.message() == 0 && menu.scan() >= 0) note = "Estimate excludes scanning and supply delays.";
            if (menu.scan() >= 0) {
                g.text(font, menu.found() + " matches", 152, 103, WHITE, false);
                long ticks = (long)menu.found() * menu.ticks();
                g.text(font, (ticks + 19) / 20 + "s mining", 152, 115, WHITE, false);
                g.text(font, unit(ticks * menu.rate()) + " est.", 152, 127, GOLD, false);
            } else {
                g.text(font, unit(menu.rate()) + "/t", 152, 105, WHITE, false);
                g.text(font, menu.ticks() + " ticks per block", 152, 117, WHITE, false);
                g.text(font, "Live filters  " + menu.activeRules(), 152, 129, MINT, false);
            }
        } else if (page == 1) {
            for (int i = 0; i < 9; i++) {
                int x = 10 + i * 20;
                if (menu.selected() == i) g.fill(x - 1, 74, x + 18, 76, 0xff007465);
                g.item(menu.hotbar(i), x, 76);
            }
            for (int i = 0; i < menu.size(); i++) {
                int x = 13 + i % 2 * 146, y = 118 + i / 2 * 18;
                if (!menu.filter(i).isEmpty()) g.item(menu.filter(i), x, y);
                boolean custom = menu.custom(i) && !menu.inverse();
                g.text(font, fit(rule(i), custom ? 60 : 79), x + 18, y + 4, WHITE, false);
                if (custom) {
                    var fill = menu.override(i);
                    if (fill.isEmpty()) right(g, x + 98, y + 4, "Air", SKY);
                    else g.item(fill, x + 81, y);
                }
            }
            if (menu.size() == 0) center(g, 154, 141, "Select a hotbar sample or choose Ores.", WHITE);
            if (menu.message() <= 1) note = menu.quantum()
                    ? "Fill  " + (menu.filler().isEmpty() ? "Air" : menu.filler().getHoverName().getString())
                        + (menu.message() == 1 ? "     Push to apply" : "")
                    : "Standard miners accept one ore rule.";
        } else if (page == 2) {
            for (int i = 0; i < 3; i++) {
                int route = menu.field(4 + i);
                g.text(font, ROUTES[i], 12, 86 + 32 * i, INK, false);
                center(g, 151, 86 + 32 * i, route < 0 ? "Local" : route < 16 ? "Quantum " + (route + 1) : "QIO " + (route - 15), WHITE);
            }
            g.text(font, "Redstone", 237, 70, INK, false);
            if (menu.message() <= 1) note = "Speed " + menu.speed() + "    Energy " + menu.economy()
                    + (menu.stone() ? "    Stone" : "") + (menu.anchor() ? "    Anchor" : "");
        } else if (page == 4) {
            if (!index.ready() || index.count() == 0) center(g, 154, 127, !index.ready()
                    ? "Reading block names..." : "No block matches this search.", WHITE);
            center(g, 250, 75, index.pages() > 0 ? (index.page() + 1) + "/" + index.pages() : "-", INK);
            for (int i = 0; i < 4; i++) {
                var result = index.row(i);
                if (result == null) break;
                int y = 92 + i * 20;
                g.item(result.item().getDefaultInstance(), 15, y);
                g.text(font, fit(result.title(), 230), 35, y + 4, WHITE, false);
            }
            if (menu.message() <= 1 || menu.message() == 21)
                note = "Draft " + menu.size() + "/6    + adds a filter. Enter adds the first.";
        } else if (page == 5) {
            if (menu.lists() == 0) center(g, 154, 127, "Make a draft, name it and save your first list.", WHITE);
            center(g, 268, 75, (menu.page() + 1) + "/" + Math.max(1, Math.ceilDiv(menu.lists(), 4)), INK);
            for (int i = 0; i < 4; i++) {
                int size = menu.entrySize(i);
                if (size == 0) break;
                int y = 96 + i * 20;
                g.text(font, fit(menu.entryName(i), 132), 16, y, WHITE, false);
                right(g, 192, y, Math.abs(size) + (size < 0 ? " out" : " in"), size < 0 ? GOLD : MINT);
            }
            if (menu.message() <= 1) note = menu.lists() + "/12 lists. Keeps area and links when loading.";
        } else {
            if (menu.message() == 0) note = "Requires a clear site in loaded chunks.";
            g.text(font, "COMPANION", 16, 80, SKY, false);
            right(g, 290, 80, menu.jumps() + " / 3 jumps", MINT);
            g.text(font, "Finish a zone to move. Each jump costs 80 MJE.", 16, 95, WHITE, false);
            g.text(font, "Leave a clear 3 x 3 room, two blocks high.", 16, 109, WHITE, false);
            g.text(font, "The miner fills gaps in its 5 x 5 floor.", 16, 123, WHITE, false);
        }
        center(g, 154, 180, fit(note, 280), menu.message() == 0 ? WHITE : GOLD);
    }
}
