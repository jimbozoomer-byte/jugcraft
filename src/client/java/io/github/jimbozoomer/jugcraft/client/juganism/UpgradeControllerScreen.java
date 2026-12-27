package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerMenu;
import io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import static io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerMenu.*;

public final class UpgradeControllerScreen extends AbstractContainerScreen<UpgradeControllerMenu> {
    private static final UpgradeControllerModule[] MODULES = UpgradeControllerModule.values();
    private static final String[] SIGNAL = {"Always", "High", "Low"};
    private static final int INK = 0xff32383b, AQUA = 0xff84efda, WHITE = 0xffedf7f7, GOLD = 0xffffcc74,
            RED = 0xffff8980, MUTED = 0xff9aaaae;
    private final Button[] toggle = new Button[3], minus = new Button[3], plus = new Button[3], cap = new Button[3];
    private Button range, scan, stop, prev, next, maximum, apply, signal;
    private int page, lastGather = -1, lastTake = -1;

    public UpgradeControllerScreen(UpgradeControllerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 288, 235);
        page = menu.selected() / 5;
    }

    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private Button button(int x, int y, int w, String name, String hint, int action) {
        var b = Button.builder(Component.literal(name), ignored -> {
            if (action == -1) page = 1 - page;
            else if (action == -2) ClientEngineeringPreview.toggle(menu.pos);
            else send(action);
        }).bounds(leftPos + x, topPos + y, w, 15).build();
        if (!hint.isEmpty()) b.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(b);
    }

    @Override protected void init() {
        super.init();
        button(68, 21, 35, "More", "Switch vault pages. You can also scroll over the vault.", -1);
        prev = button(110, 21, 15, "<", "Previous machine types", PREV);
        next = button(164, 21, 15, ">", "Next machine types", NEXT);
        scan = button(184, 21, 46, "Scan", "Look eight blocks each way. Unloaded chunks stay asleep.", SCAN);
        stop = button(232, 21, 47, "Stop", "Keep completed moves. An unfinished scan is discarded.", CANCEL);
        for (int i = 0; i < 3; i++) {
            int y = 47 + i * 29;
            toggle[i] = button(112, y, 16, "", "Manage this kind of machine or leave it alone.", TOGGLE + i);
            minus[i] = button(209, y, 14, "-", "Reduce the target by one per machine.", LESS + i);
            plus[i] = button(236, y, 14, "+", "Add one per machine.", MORE + i);
            cap[i] = button(252, y, 25, "Max", "Set the maximum per machine for this row.", LIMIT + i);
        }
        maximum = button(164, 130, 60, "Max all", "Raise the target for managed rows of this upgrade only.", MAX);
        apply = button(227, 130, 52, "Apply", "", APPLY);
        range = button(235, 213, 47, "Range", "Show the scan boundary in your world for one minute. Close this menu to look around.", -2);
        signal = button(6, 213, 47, "", "Redstone control. A stop pauses the current operation.", REDSTONE);
    }

    private int vaultRow(double x, double y) {
        if (x < 9 || x >= 104 || y < 40 || y >= 125) return -1;
        return page * 5 + (int)(y - 40) / 17;
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        double x = mx - leftPos, y = my - topPos;
        if (vaultRow(x, y) >= 0) { page = dy > 0 ? 0 : 1; return true; }
        if (x >= 109 && x < 280 && y >= 39 && y < 126) { send(dy > 0 ? PREV : NEXT); return true; }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int row = vaultRow(event.x() - leftPos, event.y() - topPos);
        if (row >= 0 && (event.button() == 0 || event.button() == 1)) {
            if (!menu.getCarried().isEmpty()) send(event.button() == 0 ? DEPOSIT : ONE);
            else if (minecraft.hasShiftDown()) {
                send((twice && lastTake == row ? TAKE_ALL : TAKE) + row);
                lastTake = row;
            } else send(SELECT + row);
            return true;
        }
        if (minecraft.hasShiftDown() && event.button() == 0 && hoveredSlot != null && hoveredSlot.index >= 2) {
            if (twice && lastGather >= 0) {
                send(GATHER + lastGather);
                lastGather = -1;
                return true;
            }
            lastGather = -1;
            for (var mod : MODULES) if (hoveredSlot.getItem().is(mod.item())) lastGather = mod.ordinal();
        } else lastGather = -1;
        return super.mouseClicked(event, twice);
    }

    private static void label(Button button, String text) {
        if (!button.getMessage().getString().equals(text)) button.setMessage(Component.literal(text));
    }

    private String summary() {
        if (menu.busy()) return menu.status();
        if (menu.skipped() > 0) return "Scan again";
        if (menu.returning() > 0 && menu.stock(menu.selected()) == 1024 && menu.demand() == 0) return "Vault full";
        if (menu.returning() > 0) return "Take back " + menu.returning();
        if (menu.shortfall() > 0) return menu.shortfall() + " missing";
        if (menu.demand() > 0) return "Install " + menu.demand();
        return menu.status();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        boolean ready = !menu.busy();
        scan.active = ready;
        stop.active = !ready;
        prev.active = menu.offset() > 0;
        next.active = menu.offset() + 3 < menu.rows();
        apply.active = ready && menu.managed() > 0 && menu.skipped() == 0 && (menu.demand() + menu.returning() > 0);
        maximum.active = ready && menu.managed() > 0;
        label(range, ClientEngineeringPreview.active(menu.pos) ? "Hide" : "Range");
        label(signal, SIGNAL[menu.signal()]);
        for (int i = 0; i < 3; i++) {
            boolean present = menu.count(i) > 0;
            toggle[i].visible = minus[i].visible = plus[i].visible = cap[i].visible = present;
            toggle[i].active = ready;
            minus[i].active = ready && menu.desired(i) > 0;
            plus[i].active = cap[i].active = ready && menu.desired(i) < MODULES[menu.selected()].limit;
            label(toggle[i], menu.enabled(i) ? "x" : "o");
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos, row = vaultRow(x, y);
        String hint = "";
        if (row >= 0) {
            hint = new ItemStack(MODULES[row].item()).getHoverName().getString() + "   " + menu.stock(row) + " / 1024";
            if (row == menu.selected()) hint += menu.shortfall() > 0 ? ". Missing " + menu.shortfall() : ". Enough in stock";
            hint += ". Click to select. Shift-click takes a stack. Shift-double-click takes all that fits.";
        } else if (x >= 129 && x < 209 && y >= 39 && y < 126) {
            int i = (y - 39) / 29;
            if (menu.count(i) > 0) hint = menu.block(i).getName().getString() + " x " + menu.count(i) + " in last scan. "
                    + menu.installed(i) + " installed. " + (menu.enabled(i) ? "Target " + menu.desired(i) + " each." : "Excluded.");
        } else if (y >= 128 && y <= 146 && (x <= 162 || x >= 226)) {
            hint = menu.status() + ". " + MODULES[menu.selected()].label + " only. "
                    + menu.returning() + " to collect, " + menu.demand() + " to install. "
                    + (menu.skipped() > 0 ? "Changed machines. Scan again. " : "")
                    + (menu.partial() ? "Unloaded chunks were skipped." : "");
        } else if (x > 176 && y < 20) hint = menu.energy() + " / " + menu.capacity() + " JE, " + menu.cost() + " JE per working tick";
        if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        panel(g, "inner_screen", x + 7, y + 38, 98, 89);
        panel(g, "inner_screen", x + 108, y + 38, 173, 89);
        panel(g, "inner_screen", x + 7, y + 129, 154, 17);
        g.fill(x + 196, y + 8, x + 279, y + 16, 0xff303238);
        g.fill(x + 197, y + 9, x + 197 + 81 * menu.energy() / menu.capacity(), y + 15, 0xff51c392);
        if (menu.returning() > 0) g.fill(x + 226, y + 129, x + 280, y + 146, 0xffd52921);
        for (int i = 0; i < 5; i++) {
            int idx = i + page * 5, top = y + 40 + i * 17;
            if (idx == menu.selected()) g.fill(x + 9, top, x + 103, top + 17, 0xff185049);
            else if (vaultRow(mx - x, my - y) == idx) g.fill(x + 9, top, x + 103, top + 17, 0xff29363b);
            g.item(new ItemStack(MODULES[idx].item()), x + 10, top);
        }
        for (int i = 0; i < 3; i++) {
            if (menu.count(i) <= 0) continue;
            int top = y + 40 + i * 29;
            boolean red = menu.enabled(i) && menu.returns(i) > 0;
            g.fill(x + 110, top, x + 279, top + 27, red ? 0xff431f25 : menu.enabled(i) ? 0xff143632 : 0xff222627);
            g.item(new ItemStack(menu.block(i)), x + 130, top + 10);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 9, 8, INK, false);
        g.text(font, "JE", 181, 8, INK, false);
        g.text(font, "Vault " + (page + 1) + "/2", 10, 25, INK, false);
        String pages = menu.rows() == 0 ? "-" : (menu.offset() / 3 + 1) + "/" + ((menu.rows() + 2) / 3);
        g.text(font, pages, 144 - font.width(pages) / 2, 25, INK, false);
        for (int i = 0; i < 5; i++) {
            int idx = i + page * 5;
            int y = 45 + i * 17;
            String count = Integer.toString(menu.stock(idx));
            g.text(font, MODULES[idx].label, 27, y, idx == menu.selected() ? AQUA : WHITE, false);
            g.text(font, count, 101 - font.width(count), y, menu.stock(idx) == 0 ? MUTED : GOLD, false);
        }
        if (menu.rows() == 0) {
            g.text(font, MODULES[menu.selected()].label + " Upgrades", 118, 53, AQUA, false);
            g.text(font, menu.scanned() ? "No compatible machines" : "Scan your factory first", 118, 70, WHITE, false);
            g.text(font, "Range 8 in every direction", 118, 86, MUTED, false);
            g.text(font, "Shift-click to stock the vault", 118, 106, GOLD, false);
        }
        for (int i = 0; i < 3; i++) {
            if (menu.count(i) == 0) continue;
            int top = 42 + i * 29;
            int tint = !menu.enabled(i) ? MUTED : menu.returns(i) > 0 ? RED : AQUA;
            String name = menu.block(i).getName().getString().replace(" (JUGANISM)", "")
                    .replace(" (Jugcraft)", "").replace("Energized Smelter", "Smelter")
                    .replace("Enrichment Chamber", "Enricher").replace("Metallurgic Infuser", "Infuser")
                    .replace("Precision Logistical Distributor", "Distributor").replace(" (Juganism)", "");
            String text = menu.count(i) + "x " + name;
            if (font.width(text) > 77) text = font.plainSubstrByWidth(text, 70) + "..";
            g.text(font, text, 130, top, tint, false);
            g.text(font, font.plainSubstrByWidth(menu.installed(i) + " fitted", 60), 148, top + 13, WHITE, false);
            g.text(font, Integer.toString(menu.desired(i)), 227, top + 9, tint, false);
        }
        String selected = MODULES[menu.selected()].label;
        String summary = summary();
        g.text(font, font.plainSubstrByWidth(selected, 138 - font.width(summary)), 12, 134, AQUA, false);
        g.text(font, summary, 155 - font.width(summary), 134, menu.returning() > 0 ? RED : GOLD, false);
        g.text(font, "Power", 12, 155, INK, false);
        g.text(font, "Signal", 12, 201, INK, false);
        g.text(font, "Speed", 245, 155, INK, false);
        String speed = (1 + menu.getSlot(1).getItem().getCount()) + " / tick";
        g.text(font, speed, 259 - font.width(speed) / 2, 197, INK, false);

    }
}
