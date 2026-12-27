package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.SolarHeatEntity;
import io.github.jimbozoomer.jugcraft.juganism.SolarHeatMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class SolarHeatScreen extends AbstractContainerScreen<SolarHeatMenu> {
    private static final int INK = 0xff323538, WHITE = 0xffedf8f9, GREEN = 0xff8ef4cd, GOLD = 0xffffd085;
    private static final int SOFT = 0xffb6c6ca, TRACK = 0xff303e43, BLUE = 0xff83ccff;

    public SolarHeatScreen(SolarHeatMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 230, 216);
    }

    private String status() {
        return switch (menu.status()) {
            case SHADE -> "Clear the sky above the collector";
            case NIGHT -> "Waiting for daylight";
            case PANELS -> "Fit up to four Reflectors";
            case PAUSED -> "Paused by redstone";
            case ADD_WATER -> "Supply water to lower rear ports";
            case ADD_SODIUM -> "Supply sodium to upper rear port";
            case DRAIN -> "Drain superheated sodium";
            case FULL -> "Power storage full";
            case DISABLED -> "Disabled";
            case GENERATING -> "Generating   " + number(menu.generated()) + " JE/t";
            case HEATING -> "Heating toward 1,400 K";
        };
    }
    private static String number(int n) { return String.format(Locale.ROOT, "%,d", n); }
    private void center(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    private void line(GuiGraphicsExtractor g, String label, int amount, int y, int color) {
        String text = number(amount);
        g.text(font, label, 15, y, color, false);
        g.text(font, text, 107 - font.width(text), y, WHITE, false);
    }

    private void meter(GuiGraphicsExtractor g, int y, int value, int total, int color) {
        int x = leftPos + 15;
        y += topPos;
        g.fill(x, y, x + 92, y + 2, TRACK);
        if (value > 0) g.fill(x, y, x + Math.max(1, (int)(92L * value / total)), y + 2, color);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 98, topPos + 23, 94, 33);
        panel(g, "inner_screen", leftPos + 9, topPos + 59, 105, 55);
        panel(g, "inner_screen", leftPos + 116, topPos + 59, 105, 55);
        for (var s : menu.slots) slot(g, s.index == 4 ? "power" : s.index < 4 ? "extra" : "normal",
                leftPos + s.x, topPos + s.y);
        meter(g, 75, menu.water(), SolarHeatEntity.TANK, BLUE);
        meter(g, 91, menu.cold(), SolarHeatEntity.TANK, WHITE);
        meter(g, 107, menu.hot(), SolarHeatEntity.TANK, GOLD);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, title.getString(), 115, 9, INK);
        center(g, "Reflectors", 53, 23, INK);
        center(g, "Dock", 207, 23, INK);
        center(g, "Sun   " + menu.intensity() + "%", 145, 29, SOFT);
        boolean danger = menu.temperature() > SolarHeatEntity.WEAR;
        center(g, number(menu.temperature()) + " K", 145, 42, danger ? 0xffff8f67 : GOLD);
        line(g, "Water", menu.water(), 65, BLUE);
        line(g, "Sodium", menu.cold(), 81, WHITE);
        line(g, "Hot", menu.hot(), 97, GOLD);
        center(g, "Stored energy", 168, 65, SOFT);
        center(g, number(menu.stored()) + " JE", 168, 76, GREEN);
        center(g, danger ? "Mirror wear!" : "Output", 168, 90, danger ? 0xffff8f67 : SOFT);
        center(g, number(menu.sent()) + " JE/t", 168, 101, WHITE);
        center(g, status(), 115, 119, INK);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        int x = mx - leftPos, y = my - topPos;
        String hint = null;
        if (y >= 59 && y < 114 && x >= 9 && x < 114) {
            if (y < 79) hint = "Water   100 mB per generating tick";
            else if (y < 95) hint = "Sodium in   Upper right when facing the rear";
            else hint = "Hot sodium out   Upper left to a boiler";
        } else if (x >= 116 && x < 221 && y >= 59 && y < 114) {
            hint = y < 87 ? number(SolarHeatEntity.BUFFER) + " JE capacity" :
                    "Converted " + number(menu.converted()) + " mB of sodium this tick";
        } else if (x >= 98 && x < 192 && y >= 23 && y < 56) {
            hint = y >= 39 ? "Reflectors wear above 50,000 K" : menu.exposure() + " of 25 sky checks clear. "
                    + (menu.tracksSun() ? "Tracking the sun" : "Face east or west for full output");
        } else if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            if (hoveredSlot.index < 4) hint = "Install a Reflector from the Presser";
            else if (hoveredSlot.index == 4) hint = "Charge an item before exporting power";
        }
        if (hint != null) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }
}
