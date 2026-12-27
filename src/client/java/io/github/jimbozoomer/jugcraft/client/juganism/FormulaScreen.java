package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.CraftingFormula;
import io.github.jimbozoomer.jugcraft.juganism.FormulaMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import static io.github.jimbozoomer.jugcraft.juganism.FormulaEntity.*;

public final class FormulaScreen extends AbstractContainerScreen<FormulaMenu> {
    private static final int INK = 0xff37393b, TEXT = 0xffedf3f3, AMBER = 0xffffbc62, GREEN = 0xff7bedba;
    private final Button[] controls = new Button[5];
    private CraftingFormula last;
    private final ItemStack[] ghosts = new ItemStack[9];

    public FormulaScreen(FormulaMenu menu, Inventory player, Component title) {
        super(menu, player, title, 246, 238);
    }

    @Override protected void init() {
        super.init();
        control(FormulaMenu.RECORD, 11, 44, "Record", "Save the 3x3 recipe on a blank Crafting Formula. Use ordinary items.");
        control(FormulaMenu.ONCE, 57, 38, "Once", "Make one batch using the grid first, then the two supply rows.");
        control(FormulaMenu.AUTO, 97, 38, "Auto", "Repeat while stocked and powered. A redstone signal pauses work.");
        control(FormulaMenu.STOCK_CONTROL, 137, 55, "Stock off",
                "Stock control reserves space for each ingredient, including repeats. Pipes and shift-click follow the faded items. Remove stacks marked in orange.");
        control(FormulaMenu.ERASE, 194, 41, "Erase", "Clear the card and reset progress. Items stay in the machine.");
        refresh();
    }

    private void control(int key, int x, int width, String name, String hint) {
        controls[key] = addRenderableWidget(Button.builder(Component.literal(name), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, key);
        }).bounds(leftPos + x, topPos + 85, width, 16).build());
        controls[key].setTooltip(Tooltip.create(Component.literal(hint)));
    }

    private void refresh() {
        var pattern = menu.pattern();
        if (last != pattern) {
            last = pattern;
            if (last != null) for (int i = 0; i < 9; i++) ghosts[i] = last.sample(i);
        }
        controls[FormulaMenu.RECORD].active = pattern == null && menu.getSlot(CARD).hasItem();
        controls[FormulaMenu.ERASE].active = pattern != null;
        controls[FormulaMenu.ONCE].active = pattern != null && menu.mode() != 2;
        controls[FormulaMenu.AUTO].active = pattern != null;
        controls[FormulaMenu.STOCK_CONTROL].setMessage(Component.literal(menu.stockControl() ? "Stock on" : "Stock off"));
        controls[FormulaMenu.ONCE].setMessage(Component.literal(menu.mode() == 1 ? "Pause" : "Once"));
        controls[FormulaMenu.AUTO].setMessage(Component.literal(menu.mode() == 2 ? "Pause" : "Auto"));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        refresh();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String tip = null;
        if (x >= 101 && x < 175 && y >= 25 && y <= 80)
            tip = String.format(Locale.ROOT, "%,d / %,d JE, %,d JE/t for %d ticks", menu.energy(),
                    Math.max(menu.energy(), menu.rates().capacity(40000)), menu.rates().usage(POWER), menu.rates().ticks(DURATION));
        if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            int i = hoveredSlot.index;
            if (i == 0) tip = "Speed Upgrades";
            else if (i == 1) tip = "Energy Upgrades";
            else if (i == CARD) tip = "Insert a Crafting Formula";
            else if (i >= GRID && i < STOCK) {
                if (last == null) tip = "Lay out a crafting recipe";
                else if (!ghosts[i - GRID].isEmpty()) tip = "Supply " + ghosts[i - GRID].getHoverName().getString();
            } else if (i >= STOCK && i < OUT) {
                if (!menu.stockControl()) tip = "Supply items here or pipe them in";
                else if (!menu.stockReady()) tip = "Record or insert a valid formula to open the supply slots";
                else if (menu.reservation(i).isEmpty()) tip = "Reserved for complete sets only";
                else tip = "Reserved for " + menu.reservation(i).getHoverName().getString();
            } else if (i >= OUT && i < END) tip = "Collect results and containers below";
        }
        if (tip != null) g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 101, y + 26, 73, 54);
        for (var s : menu.slots) {
            int i = s.index;
            String sprite = i < GRID ? "extra" : i < STOCK ? "input" : i >= OUT && i < END ? "output" : "normal";
            slot(g, sprite, x + s.x, y + s.y);
            if (last != null && i >= GRID && i < STOCK && !s.hasItem() && !ghosts[i - GRID].isEmpty()) {
                ghost(g, ghosts[i - GRID], x + s.x, y + s.y);
            } else if (i >= STOCK && i < OUT && menu.stockControl()) {
                var sample = menu.reservation(i);
                int sx = x + s.x, sy = y + s.y;
                if (s.hasItem()) {
                    if (!s.mayPlace(s.getItem())) g.fill(sx, sy - 1, sx + 16, sy + 1, 0xffff943d);
                } else if (!sample.isEmpty()) {
                    ghost(g, sample, sx, sy);
                } else {
                    g.fill(sx, sy, sx + 16, sy + 16, 0x8043494b);
                    g.fill(sx + 5, sy + 7, sx + 11, sy + 9, 0xff464c50);
                }
            }
        }
        g.fill(x + 107, y + 68, x + 168, y + 74, 0xff243336);
        int width = 59 * menu.progress() / 10000;
        if (width > 0) g.fill(x + 108, y + 69, x + 108 + width, y + 73, GREEN);
    }

    private void ghost(GuiGraphicsExtractor g, ItemStack sample, int x, int y) {
        g.fakeItem(sample, x, y);
        g.fill(x, y, x + 16, y + 16, 0x99617e84);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 123, 6, title.getString(), INK);
        center(g, 38, 17, "Recipe", INK);
        center(g, 86, 33, "Card", INK);
        center(g, 208, 23, "Results", INK);
        String state = switch (menu.status()) {
            case NO_CARD -> "Insert card";
            case BLANK -> "Set recipe";
            case BAD_RECIPE -> "No recipe";
            case READY -> "Ready";
            case RUNNING -> "Crafting";
            case NO_POWER -> "Need JE";
            case MISSING -> "Restock";
            case WRONG_GRID -> "Check grid";
            case FULL_OUTPUT -> "Output full";
            case PAUSED -> "Redstone";
            case DISABLED -> "Disabled";
        };
        center(g, 137, 32, state, menu.status() == Status.RUNNING || menu.status() == Status.READY ? GREEN : AMBER);
        center(g, 137, 44, menu.energy() + " JE", TEXT);
        center(g, 137, 56, menu.mode() == 2 ? "Auto" : menu.mode() == 1 ? "Single" : "Idle", TEXT);
        center(g, 22, 107, "Speed", INK);
        center(g, 224, 107, "Energy", INK);
        center(g, 123, 102, !menu.stockControl() ? "Supplies"
                : menu.stockReady() ? "Reserved supplies" : "Needs a valid formula", INK);
        center(g, 123, 147, "Inventory", INK);
    }
}
