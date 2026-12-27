package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.HeaterMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

/** The readout separates the current draw, configured ceiling and heat reaching the plant. */
public final class HeaterScreen extends AbstractContainerScreen<HeaterMenu> {
    private static final int INK = 0xff37393b, TEXT = 0xffedf3f3, AMBER = 0xffffba55, GREEN = 0xff7bedba;
    public HeaterScreen(HeaterMenu menu, Inventory player, Component title) {
        super(menu, player, title, 218, 224);
    }

    @Override protected void init() {
        super.init();
        if (!menu.electric()) return;
        for (int i = 0; i < HeaterMenu.ADJUSTMENTS.length; i++) {
            int id = i;
            int change = HeaterMenu.ADJUSTMENTS[i];
            String label = (change > 0 ? "+" : "") + (Math.abs(change) >= 1000 ? change / 1000 + "k" : change);
            var button = addRenderableWidget(Button.builder(Component.literal(label), b -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }).bounds(leftPos + 9 + 40 * (i % 5), topPos + 84 + 17 * (i / 5), 39, 16).build());
            button.setTooltip(Tooltip.create(Component.literal("Change limit by " + label + " JE/t")));
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (x >= 9 && x < 209 && y >= 18 && y <= 81) {
            if (x < 43 && menu.getSlot(0).hasItem()) return;
            if (x < 43 && !menu.electric() && menu.getSlot(1).hasItem()) return;
            String tip = x < 43 ? (menu.electric() ? "Charged Energy Tablet" : y < 60 ? "Furnace fuel" : "Empty container")
                    : (menu.electric() ? String.format(Locale.ROOT, "%,d / %,d JE stored", menu.energy(),
                            Math.max(menu.energy(), menu.setting() * 400)) : "Each fuel tick supplies 400 heat units.");
            g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 45, y + 19, 164, 59);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        int capacity = menu.electric() ? Math.max(menu.energy(), menu.setting() * 400) : menu.duration();
        int amount = menu.electric() ? menu.energy() : menu.burn();
        int width = (int)(146L * amount / Math.max(1, capacity));
        g.fill(x + 53, y + 68, x + 201, y + 73, 0xff26353a);
        if (width > 0) g.fill(x + 54, y + 69, x + 54 + width, y + 72, menu.electric() ? GREEN : AMBER);
        if (!menu.electric()) panel(g, "inner_screen", x + 9, y + 88, 200, 27);
    }

    private void center(GuiGraphicsExtractor g, int y, String text, int color) {
        g.text(font, text, 109 - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 7, title.getString(), INK);
        String kelvin = String.format(Locale.ROOT, "%.1f K", menu.temperature());
        g.text(font, kelvin, 54, 26, AMBER, false);
        String output = menu.delivered() + " HU/t";
        g.text(font, output, 200 - font.width(output), 26, GREEN, false);
        String line = menu.electric() ? menu.used() + " / " + menu.setting() + " JE/t"
                : (menu.burn() + 19L) / 20 + "s of fuel left";
        g.text(font, line, 54, 40, TEXT, false);
        String status = menu.targets() < 0 ? "Redstone or disabled"
                : menu.targets() == 0 ? "Check valve and fluid"
                : menu.electric() && menu.setting() == 0 ? "Power limit is zero"
                : menu.electric() && menu.energy() == 0 && menu.used() == 0 ? "Supply power"
                : !menu.electric() && menu.used() == 0 && menu.burn() == 0 ? "Check fuel and output"
                : menu.delivered() == 0 && menu.used() > 0 ? "Warming heater"
                : menu.targets() == 1 ? "1 plant connected" : menu.targets() + " plants connected";
        g.text(font, status, 54, 54, TEXT, false);
        if (!menu.electric()) {
            center(g, 93, "Use a Thermodynamic Conductor", TEXT);
            center(g, 104, "to reach an Evaporation Valve.", TEXT);
        }
        center(g, 123, "Inventory", INK);
    }
}
