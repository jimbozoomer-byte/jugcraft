package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.ForgeMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

/** Show one complete bill alongside all lines. Hover a line to see what it is actually making. */
public final class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
    private static final int INK = 0xff363838, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private static final int[] COLORS = {0xffed5d4c, 0xff68d8ed, 0xffcc97f9};
    private Button distribute;

    public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 252, 226);
    }
    private int choiceX(int tier) { return 105 + (4 - menu.forge.tiers) * 11 + (tier - 1) * 22; }
    private Button button(String label, int command, int x, int y, int width, String hint) {
        var control = Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, width, 20).build();
        control.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(control);
    }
    @Override protected void init() {
        super.init();
        for (int tier = 1; tier <= menu.forge.tiers; tier++) {
            String name = menu.forge.product(tier).getHoverName().getString();
            button("", tier, choiceX(tier), 56, 20, name + " for new jobs. Paid work keeps its target.");
        }
        if (menu.forge.lines > 1)
            distribute = button("Split", 0, 196, 56, 46, "Spread inputs over empty lines. Paid jobs stay in place.");
    }

    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value); }
    private String hint(int x, int y) {
        if (y >= 20 && y <= 43)
            return number(menu.stored()) + " / " + number(menu.capacity()) + " JE. Rear beam boost +" + menu.bonus() + "%.";
        for (int c = 0; c < menu.forge.cells; c++) {
            if ((Math.abs(x - menu.cellX(c) - 8) <= 9 && y >= 56 && y <= 81
                    && (y > 74 || !menu.getSlot(c).hasItem())) || (x >= 184 && x < 242 && y >= 152 + c * 15 && y < 167 + c * 15))
                return menu.cellName(c) + "   " + menu.balance(c) + " / " + menu.forge.reservoir(c)
                        + " stored. Next batch needs " + menu.cost(c) + (menu.forge.circuit && c > 0 ? " alloys." : " units. Dust gives 10, enriched gives 80.");
        }
        if (x >= 196 && x <= 239 && y >= 85 && y <= 134) {
            int which = (x > 218 ? 1 : 0) + (y > 109 ? 2 : 0);
            if (!menu.getSlot(menu.forge.cells + which).hasItem())
                return switch (which) {
                    case 0 -> "Charged Energy Tablet or Energy Cube";
                    case 1 -> "Speed Upgrades   0 / 8";
                    case 2 -> "Energy Upgrades   0 / 8";
                    default -> "Muffling Upgrades   0 / 4";
                };
        }
        if (y >= 104 && y < 115) for (int i = 0; i < menu.forge.lines; i++) {
            if (Math.abs(x - menu.lineX(i) - 8) > 8) continue;
            int tier = menu.runningTarget(i);
            return tier == 0 ? "Line " + (i + 1) + " is idle" :
                    menu.forge.product(tier).getHoverName().getString() + "   " + menu.progress(i) / 10 + "%";
        }
        return "";
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (distribute != null) distribute.setMessage(Component.literal(menu.distributing() ? "Shared" : "Split"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        for (int tier = 1; tier <= menu.forge.tiers; tier++) {
            int x = leftPos + choiceX(tier), y = topPos + 56;
            if (tier == menu.target()) {
                g.fill(x + 1, y + 1, x + 19, y + 19, 0xff265951);
                g.fill(x, y + 20, x + 20, y + 22, 0xff207468);
            }
            g.item(menu.forge.product(tier), x + 2, y + 2);
        }
        extractTooltip(g, mx, my);
        var text = hint(mx - leftPos, my - topPos);
        if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 19, 236, 23);
        g.fill(x + 13, y + 34, x + 239, y + 37, 0xff151c20);
        int width = (int)Math.min(226, 226L * menu.stored() / menu.capacity());
        g.fill(x + 13, y + 34, x + 13 + width, y + 37, AQUA);
        panel(g, "inner_screen", x + 184, y + 139, 60, 80);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            slot(g, menu.slotStyle(i), x + s.x, y + s.y);
            if (i >= menu.forge.cells && i < menu.forge.cells + 4 && !s.hasItem()) {
                g.item(menu.equipment(i - menu.forge.cells), x + s.x, y + s.y);
                g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0x98575a61);
            }
        }
        for (int c = 0; c < menu.forge.cells; c++) {
            int sx = x + menu.cellX(c);
            int color = menu.forge.circuit && c > 0 ? COLORS[c - 1] : COLORS[c];
            if (!menu.getSlot(c).hasItem()) {
                g.item(menu.example(c), sx, y + 58);
                g.fill(sx, y + 58, sx + 16, y + 74, 0x90575a61);
            }
            g.fill(sx, y + 76, sx + 16, y + 80, 0xff242829);
            int w = Math.ceilDiv(16 * menu.balance(c), menu.forge.reservoir(c));
            g.fill(sx, y + 76, sx + w, y + 80, color);
            g.item(menu.example(c), x + 188, y + 152 + 15 * c);
        }
        for (int line = 0; line < menu.forge.lines; line++) {
            int sx = x + menu.lineX(line);
            g.fill(sx, y + 107, sx + 16, y + 112, 0xff22282b);
            g.fill(sx, y + 108, sx + 16 * menu.progress(line) / 1000, y + 111, AQUA);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        String stored = number(menu.stored()) + " JE";
        g.text(font, font.plainSubstrByWidth(title.getString(), 227 - font.width(stored)), 10, 7, INK, false);
        g.text(font, stored, 241 - font.width(stored), 7, INK, false);
        g.text(font, menu.status(), 14, 24, menu.working() > 0 ? AQUA : GOLD, false);
        String draw = number(menu.draw()) + " JE/t";
        g.text(font, draw, 238 - font.width(draw), 24, WHITE, false);
        g.text(font, "Supplies", 13, 45, INK, false);
        g.text(font, "Desired", 108, 45, INK, false);
        if (menu.forge.lines == 1) {
            g.text(font, menu.forge.circuit ? "Osmium" : "Iron / alloy", 15, 92, INK, false);
            g.text(font, "Output", 15, 119, INK, false);
            g.text(font, String.format(Locale.ROOT, "%.1f s", menu.ticks() / 20F), 119, 92, INK, false);
            g.text(font, "Beam +" + menu.bonus() + "%", 112, 119, INK, false);
        }
        g.text(font, "Cost x" + menu.yieldCount(), 190, 144, WHITE, false);
        for (int c = 0; c < menu.forge.cells; c++) {
            int cost = menu.cost(c);
            g.text(font, cost == 0 ? "-" : String.valueOf(cost), 210, 156 + c * 15,
                    cost > menu.balance(c) ? GOLD : AQUA, false);
        }
    }
}
