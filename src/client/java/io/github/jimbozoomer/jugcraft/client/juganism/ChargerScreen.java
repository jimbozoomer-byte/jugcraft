package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.ChargerMenu;
import static io.github.jimbozoomer.jugcraft.juganism.ChargerMenu.*;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ChargerScreen extends AbstractContainerScreen<ChargerMenu> {
    private static final int INK = 0xff34373b, WHITE = 0xffeff8f9, MINT = 0xff8ef4cd, GOLD = 0xffffda89;
    private static final String[] SIDES_TEXT = {"North", "South", "West", "East", "Up", "Down"};
    private static final String[] SIGNALS = {"Ignore signal", "High signal", "Low signal"};
    private Button back, next, unlink, signal, mode;

    public ChargerScreen(ChargerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 248, menu.machine.pad() ? 177 : 198);
    }
    private Button button(String label, int x, int y, int width, int command) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, width, 18).build());
    }
    @Override protected void init() {
        super.init();
        back = button("<", 10, 23, 20, 0);
        next = button(">", 158, 23, 20, 1);
        unlink = button("Unlink", 181, 23, 57, DISCONNECT);
        signal = button("", 144, imageHeight - 28, 94, SIGNAL);
        if (menu.machine.pad()) mode = button("", 10, imageHeight - 28, 101, MODE);
        else for (int i = 0; i < SIDES.length; i++)
            button(SIDES_TEXT[i], 10 + i * 38, 146, 37, SIDE + i);
    }

    private static String fmt(long n) { return String.format(Locale.ROOT, "%,d", n); }
    private String status() {
        return switch (menu.status()) {
            case UNLINKED -> "Choose a private frequency";
            case STOPPED -> "Stopped by redstone";
            case NO_TARGET -> "No energy input on this side";
            case EMPTY -> menu.wireless() ? "Frequency has no energy" : "Reserve empty";
            case READY -> menu.machine.pad() ? "Ready to charge" : "Waiting for demand";
            case FEEDING -> "Feeding " + menu.neighbor(menu.side()).getHoverName().getString();
            case CHARGING -> "Charging";
            case PROTECTED -> "Protected area";
        };
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        back.visible = next.visible = unlink.visible = menu.wireless();
        unlink.active = menu.frequency() >= 0;
        signal.setMessage(Component.literal(SIGNALS[menu.control()]));
        if (mode != null) mode.setMessage(Component.literal(menu.wireless() ? "Use local JE" : "Use quantum"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        if (!menu.machine.pad()) for (int i = 0; i < SIDES.length; i++) {
            var stack = menu.neighbor(i);
            if (mx >= leftPos + 10 + i * 38 && mx < leftPos + 47 + i * 38 && my >= topPos + 121 && my < topPos + 164)
                g.setTooltipForNextFrame(font, stack.isEmpty() ? Component.literal("No block") : stack.getHoverName(), mx, my);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 9, topPos + 45, 230, 57);
        if (!menu.machine.pad()) for (int i = 0; i < SIDES.length; i++) {
            int x = leftPos + 18 + i * 38, y = topPos + 122;
            if (i == menu.side()) g.fill(x - 2, y - 2, x + 23, y + 23, 0xff207360);
            panel(g, "inner_screen", x, y, 21, 21);
            var stack = menu.neighbor(i);
            if (!stack.isEmpty()) g.item(stack, x + 3, y + 3);
        }
    }
    private void right(GuiGraphicsExtractor g, int y, String line, int color) {
        g.text(font, line, 231 - font.width(line), y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 11, 10, INK, false);
        String channel = menu.frequency() == -1 ? "No link" : "Private " + (menu.frequency() + 1) + " / 16";
        if (menu.wireless()) g.text(font, channel, 94 - font.width(channel) / 2, 28, INK, false);
        else g.text(font, "Local power from behind or below", 12, 28, INK, false);
        g.text(font, font.plainSubstrByWidth(status(), 212), 17, 52, menu.rate() > 0 ? MINT : GOLD, false);
        g.text(font, menu.machine.pad() ? "Delivered" : "Output", 17, 68, WHITE, false);
        right(g, 68, fmt(menu.rate()) + " JE/t", MINT);
        g.text(font, menu.wireless() ? "Network" : "Reserve", 17, 83, WHITE, false);
        right(g, 83, fmt(menu.available()) + " JE", GOLD);
        if (menu.machine.pad()) {
            g.text(font, "Stored locally", 12, 110, INK, false);
            right(g, 110, fmt(menu.reserve()) + " JE", INK);
            g.text(font, "Stand on the plate to charge gear", 12, 128, INK, false);
        } else {
            g.text(font, "Output to " + SIDES_TEXT[menu.side()], 12, 108, INK, false);
            right(g, 108, fmt(menu.machine.rate()) + " JE/t max", INK);
            g.text(font, "Held  " + fmt(menu.reserve()) + " JE", 12, 175, INK, false);
        }
    }
}
