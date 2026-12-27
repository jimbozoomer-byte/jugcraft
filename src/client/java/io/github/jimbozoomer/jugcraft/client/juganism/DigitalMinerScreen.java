package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity;
import io.github.jimbozoomer.jugcraft.juganism.DigitalMinerMenu;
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
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import static io.github.jimbozoomer.jugcraft.juganism.DigitalMinerMenu.*;

public final class DigitalMinerScreen extends AbstractContainerScreen<DigitalMinerMenu> {
    private static final int INK = 0xff343639, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private static final String[] LABELS = {"Radius", "Min Y", "Max Y"};
    private final List<Button> settings = new ArrayList<>();
    private Button start, silk, fill, reset;

    public DigitalMinerScreen(DigitalMinerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 290, menu.quantum ? 229 : 221);
    }

    private Button action(String label, int x, int y, int w, int command, String hint) {
        var button = Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, w, 17).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        if (command != START && command != CONFIG) settings.add(button);
        return addRenderableWidget(button);
    }

    @Override protected void init() {
        super.init();
        settings.clear();
        for (int i = 0; i < 3; i++) {
            int y = 20 + i * 32, base = ADJUST + i * 4;
            action("<<", 180, y, 18, base, LABELS[i] + " -10");
            action("-", 198, y, 16, base + 1, LABELS[i] + " -1");
            action("+", 246, y, 16, base + 2, LABELS[i] + " +1");
            action(">>", 262, y, 18, base + 3, LABELS[i] + " +10");
        }
        if (menu.quantum) action("Ores / item", 202, 107, 78, SAMPLE, "Empty cursor for all ores, held block for one type. Replaces all filters.");
        else action("Set filter", 202, 107, 78, SAMPLE, "Click with an ore block to copy its type. Click empty to clear.");
        fill = menu.quantum ? action("Configure", 31, 112, 74, CONFIG, "Edit filters, replacement, power and transport.") : action("Natural", 31, 112, 74, FILL, "Fit a Stone Generator Upgrade to choose the replacement block.");
        silk = action("Silk Touch", 180, 127, 100, SILK, "Collect ore blocks at 12 times the JE cost.");
        start = action("Start", 180, menu.quantum ? 204 : 185, 51, START, "Pause preserves progress. Changing settings starts a new search.");
        reset = action("Reset", 232, menu.quantum ? 204 : 185, 48, RESET, "Restart the survey and discard partial progress.");
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        start.setMessage(Component.literal(menu.running() ? "Pause" : "Start"));
        silk.setMessage(Component.literal("Silk Touch " + (menu.silk() ? "ON" : "OFF")));
        for (var button : settings) button.active = !menu.running() && (!menu.quantum || button == reset || menu.ready());
        if (!menu.quantum) fill.active = !menu.running() && menu.hasStone();
        if (!menu.quantum) fill.setMessage(Component.literal(!menu.hasStone() ? "Natural" : menu.cobble() ? "Cobblestone" : "Stone"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (menu.quantum && x >= 178 && x < 286 && y >= 181 && y < 199) {
            int i = (x - 178) / 18 + 1;
            var expected = menu.supply(i);
            String text = expected.isEmpty() ? "No dedicated fill" : expected.getHoverName().getString();
            g.setTooltipForNextFrame(font, Component.literal("Rule " + i + "  " + text), mx, my);
        } else if (y >= 111 && y <= 130 && x >= 8 && x <= 28 && !menu.hasStone()) {
            g.setTooltipForNextFrame(font, Component.literal("Stone Generator Upgrade"), mx, my);
        } else if (y >= 111 && y <= 130 && x >= 108 && x <= 153) {
            g.setTooltipForNextFrame(font, Component.literal(menu.quantum
                    ? "Anchor Upgrade keeps the miner active and requests one missing chunk at a time while you are in this dimension. Shared limits apply."
                    : menu.anchored() ? "Miner chunk active"
                    : "Anchor Upgrade keeps this chunk active during work."), mx, my);
        } else if (x >= 179 && x < 199 && y >= 106 && y < 125) {
            var filter = menu.sample();
            g.setTooltipForNextFrame(font, menu.quantum
                    ? Component.literal(menu.filters() + " filters. Open Configure for details.")
                    : filter.isEmpty() ? Component.literal("All ores and mineral sands") : filter.getHoverName(), mx, my);
        } else if (x >= 180 && x < 280 && y >= 148 && y < 182) {
            if (menu.quantum) {
                if (y < 161) g.setTooltipForNextFrame(font, Component.literal(x < 212 ? "Speed Upgrades" :
                        x < 247 ? "Energy Upgrades" : "Replacement blocks"), mx, my);
                return;
            }
            String text = menu.missed() + " unloaded columns, " + menu.denied() + " skipped targets. Reset to retry.";
            g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
        } else if (x >= 9 && x < 149 && y >= 22 && y < 50) {
            int rate = menu.cost();
            String text = rate + " JE/t   •   " + menu.paid() + " / " + menu.duration() + " ticks paid";
            g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 21, 143, 29);
        int power = menu.power() * 131 / menu.capacity();
        g.fill(x + 14, y + 39, x + 145, y + 42, 0xff45585d);
        if (power > 0) g.fill(x + 14, y + 39, x + 14 + power, y + 42, 0xff40c6b1);
        if (menu.paid() > 0) g.fill(x + 14, y + 44, x + 14 + menu.paid() * 131 / menu.duration(), y + 46, GOLD);
        if (!menu.quantum) panel(g, "inner_screen", x + 179, y + 148, 102, 34);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        if (menu.quantum) {
            for (int i = 0; i <= 6; i++) {
                int left = x + (i == 0 ? 257 : 179 + (i - 1) * 18), top = y + (i == 0 ? 162 : 182);
                if (menu.status() == DigitalMinerEntity.Status.NEED_FILL && menu.needed() == i)
                    g.fill(left - 1, top - 1, left + 17, top + 17, 0xaaff9733);
                else if (i > 0 && menu.supply(i).isEmpty()) g.fill(left, top, left + 16, top + 16, 0x663a4145);
            }
        }
        slot(g, "normal", x + 181, y + 108);
        var filter = menu.sample();
        if (!filter.isEmpty()) g.item(filter, x + 181, y + 108);
        for (int i = 0; i < 3; i++) panel(g, "inner_screen", x + 214, y + 20 + i * 32, 32, 17);
    }

    private String status() {
        return switch (menu.status()) {
            case IDLE -> "Ready";
            case SURVEY -> "Scanning";
            case DIGGING -> "Mining";
            case FULL -> "Output full";
            case NO_POWER -> "Low power";
            case PAUSED -> "Paused";
            case OWNER -> "Owner away";
            case MISSING -> "Unloaded";
            case LOADING -> "Loading";
            case SIGNAL -> "Redstone";
            case NO_FILTER -> "Set filter";
            case STORAGE -> "Buffer small";
            case NEED_FILL -> "Need filler";
            case COMPLETE -> "Complete";
        };
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        if (menu.quantum) g.text(font, "Quantum Miner", 10, 9, INK, false);
        else g.text(font, title, 10, 9, INK, false);
        String charge = String.format(Locale.ROOT, "%,d JE", menu.power());
        g.text(font, charge, 171 - font.width(charge), 9, INK, false);
        g.text(font, status(), 14, 28, AQUA, false);
        String pc = String.format(Locale.ROOT, "%.1f%%", menu.progress() / 10.0);
        g.text(font, pc, 145 - font.width(pc), 28, WHITE, false);
        g.text(font, menu.anchored() ? "Active" : "Anchor", 111, 117, menu.anchored() ? 0xff11624d : INK, false);
        for (int i = 0; i < 3; i++) {
            int y = 9 + i * 32;
            String value = Integer.toString(i == 0 ? menu.radius() : i == 1 ? menu.low() : menu.high());
            g.text(font, LABELS[i], 230 - font.width(LABELS[i]) / 2, y, INK, false);
            g.text(font, value, 230 - font.width(value) / 2, y + 16, WHITE, false);
        }
        if (menu.quantum) {
            g.text(font, "Spd", 186, 150, INK, false);
            g.text(font, "JE", 224, 150, INK, false);
            g.text(font, "Fill", 256, 150, INK, false);
            String note = menu.status() == DigitalMinerEntity.Status.NEED_FILL
                    ? "Need " + menu.supply(menu.needed()).getHoverName().getString() : "Mined " + menu.mined();
            g.text(font, font.plainSubstrByWidth(note, 161), 10, 214, INK, false);
            return;
        }
        g.text(font, "Mined", 185, 155, WHITE, false);
        g.text(font, "Skipped", 185, 168, WHITE, false);
        String mined = Integer.toString(menu.mined()), skipped = Integer.toString(menu.missed() + menu.denied());
        g.text(font, mined, 275 - font.width(mined), 155, AQUA, false);
        g.text(font, skipped, 275 - font.width(skipped), 168, menu.missed() + menu.denied() > 0 ? GOLD : AQUA, false);
    }
}
