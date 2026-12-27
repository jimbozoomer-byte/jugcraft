package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.PetrogenicMenu;
import io.github.jimbozoomer.jugcraft.juganism.PetrogenicRecipes;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

/** The selector and the 36-slot buffer occupy the same panel. Hidden slots cannot intercept a click. */
public final class PetrogenicScreen extends AbstractContainerScreen<PetrogenicMenu> {
    private static final int INK = 0xff363838, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private static final int WATER = 0xff389cf6, LAVA = 0xfffa7628;
    private final boolean plant;
    private final ItemStack[] products = PetrogenicRecipes.ALL.stream().map(r -> new ItemStack(r.item())).toArray(ItemStack[]::new);
    private final Button[] lines = new Button[8], choices = new Button[14];
    private Button storage, signal;
    private int selected = -1, page;

    public PetrogenicScreen(PetrogenicMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 256, 226);
        plant = menu.machine.plant;
    }

    private static String number(int n) { return String.format(Locale.ROOT, "%,d", n); }
    private static String speed(int n) { return String.format(Locale.ROOT, "%.2f/s", n / 100.0); }
    private void send(int command) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
    }
    private Button button(String text, int x, int y, int width, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(leftPos + x, topPos + y, width, 20).build());
    }
    private void choose(int product) {
        if (product >= products.length) product = -1;
        int line = plant ? minecraft.hasShiftDown() && product >= 0 ? -1 : selected : 0;
        send(PetrogenicMenu.command(line, product));
        selected = -1;
    }

    @Override protected void init() {
        super.init();
        if (plant) {
            for (int i = 0; i < lines.length; i++) {
                int line = i;
                lines[i] = button("", 48 + i * 20, 51, 20, () -> selected = selected == line ? -1 : line);
            }
            storage = button("Buffer", 185, 134, 60, () -> { menu.buffer = !menu.buffer; selected = -1; });
            storage.setTooltip(Tooltip.create(Component.literal("View or take finished blocks. Production continues.")));
        } else {
            button("<", 47, 50, 19, () -> page = 1 - page);
            button(">", 190, 50, 19, () -> page = 1 - page);
        }
        for (int i = 0; i < choices.length; i++) {
            int product = i;
            choices[i] = button(i == 13 ? "x" : "", 52 + i % 7 * 22, plant ? 84 + i / 7 * 22 : 73, 20,
                    () -> choose(product));
        }
        signal = button("Low", 185, 199, 60, () -> send(PetrogenicMenu.REDSTONE));
        signal.setTooltip(Tooltip.create(Component.literal("Redstone control. Low runs without a signal. High requires a signal.")));
        updateControls();
    }

    private void updateControls() {
        if (plant) {
            storage.setMessage(Component.literal(menu.buffer ? "Lines" : "Buffer"));
            for (var line : lines) line.visible = !menu.buffer;
        }
        for (int i = 0; i < choices.length; i++)
            choices[i].visible = plant ? selected >= 0 && !menu.buffer : page == i / 7;
        signal.setMessage(Component.literal(menu.high() ? "High" : "Low"));
    }

    private String hint(int x, int y) {
        if (y >= 19 && y <= 41) return number(menu.stored()) + " / " + number(menu.capacity()) + " JE   •   "
                + number(menu.draw()) + " JE/t including modules";
        for (int i = 0; i < 2; i++) {
            int left = i == 0 ? 11 : 212;
            if (x < left || x > left + 33 || y < 47 || y > 127) continue;
            if (plant && y >= 79 && y <= 99 && !menu.getSlot(6 + i).hasItem())
                return (i == 0 ? "Hydro Condenser   5" : "Magma Synthesizer   1,000")
                        + " JE/mB. Up to four modules. Each supplies 1,000 mB/t even when idle.";
            if (y >= 51 && y <= 70 && menu.getSlot(i).hasItem()) return "";
            return (i == 0 ? "Water   " : "Lava   ") + number(menu.tank(i)) + " / " + number(menu.machine.tank)
                    + " mB. " + (plant ? "Pipe into the rear of this tower. Remove its modules to use buckets."
                    : "Pipe into either side or load a bucket.");
        }
        for (int i = 2; i < menu.inventoryStart; i++) {
            var slot = menu.getSlot(i);
            if (slot.isActive() && slot.x >= 186 && slot.y > 155 && !slot.hasItem()
                    && Math.abs(x - slot.x - 8) < 10 && Math.abs(y - slot.y - 8) < 10) {
                if (i == 8) return "Anchor   Keeps the plant loaded while it works and its owner is in this dimension.";
                return menu.example(i).getHoverName().getString();
            }
        }
        return "";
    }
    private String cost(int id) {
        return products[id].getHoverName().getString() + "   •   " + number(menu.cost(id, 0)) + " mB water   •   "
                + number(menu.cost(id, 1)) + " mB lava   •   " + number(menu.cost(id, 2)) + " JE per block."
                + (plant ? " Shift-click to set all eight lines." : "");
    }
    private String lineHint(int line) {
        int id = menu.target(line);
        String prefix = "Line " + (line + 1) + "   ";
        return prefix + (id < 0 ? "Select a product" : products[id].getHoverName().getString() + "   "
                + menu.reason(line) + "   " + menu.progress(line) / 10 + "%   " + speed(menu.rate(line)));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        updateControls();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        String tooltip = hint(mx - leftPos, my - topPos);
        if (plant && !menu.buffer) for (int line = 0; line < 8; line++) {
            var b = lines[line];
            int x = b.getX(), y = b.getY();
            int id = menu.target(line);
            if (line == selected) g.fill(x + 1, y + 1, x + 19, y + 19, 0xff207468);
            if (id >= 0) g.item(products[id], x + 2, y + 2);
            else g.centeredText(font, "+", x + 10, y + 6, WHITE);
            if (menu.warning(line)) g.text(font, "!", x + 14, y + 1, GOLD, true);
            g.fill(x + 1, y + 20, x + 19, y + 23, 0xff263334);
            g.fill(x + 1, y + 20, x + 1 + menu.progress(line) * 18 / 1000, y + 23, AQUA);
            if (b.isHovered()) tooltip = lineHint(line);
        }
        for (int i = 0; i < choices.length; i++) {
            var b = choices[i];
            if (!b.visible) continue;
            int x = b.getX(), y = b.getY();
            if (i == menu.target(plant ? selected : 0)) {
                g.fill(x + 1, y + 1, x + 19, y + 19, 0xff215952);
                g.fill(x, y + 20, x + 20, y + 22, 0xff197468);
            }
            if (i < products.length) g.item(products[i], x + 2, y + 2);
            if (b.isHovered()) tooltip = i < products.length ? cost(i) : "Clear this line. Finished blocks stay in the buffer.";
        }
        extractTooltip(g, mx, my);
        if (!tooltip.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(tooltip), mx, my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 19, 240, 23);
        g.fill(x + 13, y + 34, x + 243, y + 37, 0xff151c20);
        g.fill(x + 13, y + 34, x + 13 + (int)Math.min(230, 230L * menu.stored() / menu.capacity()), y + 37, AQUA);
        if (plant) panel(g, "inner_screen", x + 44, y + 47, 168, 82);
        if (!plant) {
            panel(g, "inner_screen", x + 48, y + 98, 130, 30);
            g.fill(x + 53, y + 117, x + 172, y + 121, 0xff161f20);
            g.fill(x + 53, y + 117, x + 53 + menu.progress(0) * 119 / 1000, y + 121, AQUA);
        }
        for (int i = 0; i < 2; i++) {
            int sx = x + (i == 0 ? 34 : 213);
            int filled = Math.ceilDiv(menu.tank(i) * 76, menu.machine.tank);
            g.fill(sx, y + 48, sx + 9, y + 126, 0xff162126);
            g.fill(sx + 1, y + 125 - filled, sx + 8, y + 125, i == 0 ? WATER : LAVA);
            for (int h = 1; h <= 4; h++)
                g.fill(sx + 1, y + 125 - h * 15, sx + 4, y + 126 - h * 15, 0xbaffffff);
        }
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            if (!s.isActive()) continue;
            slot(g, menu.style(i), x + s.x, y + s.y);
            if (i < menu.inventoryStart && !s.hasItem() && !menu.example(i).isEmpty()) {
                g.item(menu.example(i), x + s.x, y + s.y);
                g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0x98575a61);
            }
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        String stored = number(menu.stored()) + " JE";
        g.text(font, font.plainSubstrByWidth(title.getString(), 231 - font.width(stored)), 10, 7, INK, false);
        g.text(font, stored, 245 - font.width(stored), 7, INK, false);
        String draw = number(menu.draw()) + " JE/t";
        String state = menu.status() + (menu.rate() > 0 ? "   " + speed(menu.rate()) : "");
        g.text(font, font.plainSubstrByWidth(state, 221 - font.width(draw)), 14, 24, menu.rate() > 0 ? AQUA : GOLD, false);
        g.text(font, draw, 242 - font.width(draw), 24, WHITE, false);
        if (!plant) {
            g.text(font, "Product    " + (page + 1) + " / 2", 89, 56, INK, false);
            int id = menu.target(0);
            g.text(font, id < 0 ? "Select a rock" : products[id].getHoverName().getString(), 54, 104, WHITE, false);
            g.text(font, "Upgrades", 186, 141, INK, false);
        } else if (!menu.buffer) {
            if (selected >= 0) {
                g.text(font, "Line " + (selected + 1) + "   Choose product", 54, 75, AQUA, false);
            } else {
                g.text(font, "Select a line to set its rock", 54, 82, WHITE, false);
                g.text(font, "Buffer   " + number(menu.count()) + " / 2,304", 54, 99, AQUA, false);
                g.text(font, "Shift-click sets all lines", 54, 113, 0xffb5c1c5, false);
            }
        }
        for (int i = 0; i < 2; i++) {
            String percent = (100L * menu.tank(i) / menu.machine.tank) + "%";
            g.text(font, percent, (i == 0 ? 21 : 235) - font.width(percent) / 2, 110, INK, false);
        }
        if (menu.anchored()) g.text(font, "+", 232, 182, 0xff246157, false);
    }
}
