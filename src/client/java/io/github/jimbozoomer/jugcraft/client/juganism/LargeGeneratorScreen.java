package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorBlock.Kind;
import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorEntity;
import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class LargeGeneratorScreen extends AbstractContainerScreen<LargeGeneratorMenu> {
    private static final int INK = 0xff323538, WHITE = 0xffedf8f9, GREEN = 0xff8ef4cd, GOLD = 0xffffd085;
    private static final int SOFT = 0xffb6c6ca, TRACK = 0xff303e43, BLUE = 0xff83ccff;

    public LargeGeneratorScreen(LargeGeneratorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 222, 198);
    }

    private String status() {
        return switch (menu.status()) {
            case WAITING -> switch (menu.kind()) {
                case GAS -> "Needs fuel";
                case HEAT -> "Needs heat";
                case WIND -> switch (menu.wind()) {
                    case CLEAR -> "Checking wind";
                    case STILL -> "No atmosphere";
                    case ROOF -> "Sky obstructed";
                    case BLOCKED -> "Rotor blocked";
                    case CROWDED -> "Tower too close";
                    case UNLOADED -> "Rotor area unloaded";
                };
            };
            case GENERATING -> "Generating";
            case FULL -> "Buffer full";
            case PAUSED -> "Redstone pause";
            case BLOCKED -> "Check fuel slots";
            case PARTIAL -> "Needs 1 mB";
            case DISABLED -> "Disabled";
        };
    }
    private String fuelHint() {
        return menu.kind() == Kind.HEAT ? "Lava, buckets or furnace fuel" : "Hydrogen, ethylene or methane";
    }
    private String ports() {
        if (menu.kind() == Kind.WIND) return "Connect JE at the base sockets";
        return menu.kind() == Kind.HEAT ? "Rear panel   •   JE between lava ports" : "Gas at sides or back   •   JE on roof";
    }
    private static String number(int n) { return String.format(Locale.ROOT, "%,d", n); }
    private void center(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    private void line(GuiGraphicsExtractor g, String label, String amount, int y, int tint) {
        g.text(font, label, 46, y, SOFT, false);
        g.text(font, amount, 176 - font.width(amount), y, tint, false);
    }
    private void meter(GuiGraphicsExtractor g, int y, int value, int total, int color) {
        int x = leftPos + 46;
        y += topPos;
        g.fill(x, y, x + 130, y + 3, TRACK);
        if (value > 0 && total > 0) g.fill(x, y, x + Math.max(1, (int)(130L * value / total)), y + 3, color);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 38, topPos + 21, 146, 74);
        for (var s : menu.slots) if (s.isActive()) {
            slot(g, switch (s.index) { case 0 -> "input"; case 1 -> "output"; case 2 -> "power"; default -> "normal"; },
                    leftPos + s.x, topPos + s.y);
        }
        if (menu.kind() == Kind.WIND) meter(g, 47, menu.ambient(), menu.kind().rate, BLUE);
        else meter(g, 47, menu.amount(), menu.kind().volume, menu.kind() == Kind.HEAT ? GOLD : BLUE);
        meter(g, 87, menu.stored(), LargeGeneratorEntity.BUFFER, GREEN);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, title.getString().replace(" (JUGANISM)", ""), 111, 9, INK);
        if (menu.kind() != Kind.WIND) {
            center(g, "Fuel", 22, 22, INK);
            center(g, "Out", 22, 57, INK);
        }
        center(g, "Dock", 200, 22, INK);
        center(g, status(), 111, 26, menu.generated() > 0 ? GREEN : GOLD);
        if (menu.kind() == Kind.WIND) line(g, "Wind", number(menu.ambient()) + " JE/t", 37, BLUE);
        else if (menu.amount() > 0) line(g, menu.fuel(), number(menu.amount()) + " mB", 37, WHITE);
        else if (menu.credit() != 0) line(g, "Burning", number(menu.credit()) + " JE", 37, GOLD);
        else center(g, "Empty tank", 111, 37, SOFT);
        line(g, "Made", number(menu.generated()) + " JE/t", 54, GREEN);
        line(g, "Sent", number(menu.sent()) + " JE/t", 65, WHITE);
        line(g, "Stored", number(menu.stored()) + " JE", 76, WHITE);
        center(g, ports(), 111, 100, INK);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        int x = mx - leftPos, y = my - topPos;
        String hint = null;
        if (x >= 39 && x < 184 && y >= 22 && y < 95) {
            if (y < 35) hint = "Power the centre block from below to pause";
            else if (y < 53 && menu.kind() == Kind.WIND) hint = "One large tower per two-chunk radius";
            else if (y < 53) hint = number(menu.amount()) + " / " + number(menu.kind().volume) + " mB";
            else if (y < 64 && menu.kind() == Kind.HEAT) hint = "Surroundings supply " + number(menu.ambient()) + " JE/t";
            else if (y < 64) hint = "Power produced this tick";
            else if (y < 75) hint = "Includes the charging slot and connected cables";
            else hint = number(menu.stored()) + " / " + number(LargeGeneratorEntity.BUFFER) + " JE";
        }
        if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            hint = switch (hoveredSlot.index) {
                case 0 -> fuelHint();
                case 1 -> "Returned fuel container";
                case 2 -> "Charge an item before exporting power";
                default -> hint;
            };
        }
        if (hint != null) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }
}
