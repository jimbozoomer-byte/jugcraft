package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import io.github.jimbozoomer.jugcraft.juganism.TransmissionEntity;
import io.github.jimbozoomer.jugcraft.juganism.TransmissionMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class TransmissionScreen extends AbstractContainerScreen<TransmissionMenu> {
    private static final int INK = 0xff34373b, WHITE = 0xffeff8f9, MINT = 0xff8ef4cd, GOLD = 0xffffda89;
    private static final Line[] LINES = Line.values();
    private final Button[] tabs = new Button[LINES.length];
    private Button previous, next, unlink, apply;
    private EditBox amount;
    private int previousRate = -1;
    private Line selected;

    public TransmissionScreen(TransmissionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 270, 233);
    }
    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }
    private Button button(String label, int x, int y, int width, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(leftPos + x, topPos + y, width, 17).build());
    }
    @Override protected void init() {
        super.init();
        for (var line : LINES)
            tabs[line.ordinal()] = button(TransmissionMenu.name(line), 9 + 51 * line.ordinal(), 21, 49, () -> send(line.ordinal()));
        previousRate = -1;
        amount = addRenderableWidget(new EditBox(font, leftPos + 68, topPos + 93, 66, 17, Component.literal("Rate per tick")));
        amount.setMaxLength(8);
        apply = button("Set", 137, 93, 40, () -> changeRate(requested()));
        button("Max", 179, 93, 40, () -> changeRate(TransmissionEntity.max(menu.line())));
        button("Off", 221, 93, 40, () -> changeRate(0));
        previous = button("<", 171, 120, 18, () -> send(TransmissionMenu.PREVIOUS));
        next = button(">", 190, 120, 18, () -> send(TransmissionMenu.NEXT));
        unlink = button("Unlink", 210, 120, 48, () -> send(TransmissionMenu.REMOVE));
    }
    private int requested() {
        String value = amount.getValue();
        if (value.isEmpty() || value.length() > 8) return -1;
        for (int i = 0; i < value.length(); i++)
            if (value.charAt(i) < '0' || value.charAt(i) > '9') return -1;
        return Integer.parseInt(value);
    }
    private void changeRate(int value) {
        if (value < 0 || value > TransmissionEntity.max(menu.line())) return;
        send(TransmissionMenu.rateCommand(menu.line(), value));
        amount.setValue(Integer.toString(value));
        setFocused(null);
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if (amount.isFocused() && event.input() != InputConstants.KEY_ESCAPE) {
            if (event.input() == InputConstants.KEY_RETURN) changeRate(requested());
            else amount.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (selected != menu.line() || previousRate != menu.rate()) {
            selected = menu.line();
            previousRate = menu.rate();
            amount.setValue(Integer.toString(previousRate));
            for (var line : LINES) {
                tabs[line.ordinal()].setMessage(Component.literal(TransmissionMenu.name(line))
                        .withColor(line == selected ? 0x9bffca : 0xffffff));
            }
        }
        previous.visible = next.visible = menu.count() > 1;
        unlink.visible = menu.count() > 0;
        apply.active = requested() >= 0 && requested() <= TransmissionEntity.max(selected);
        amount.setTextColor(apply.active ? 0xffe0e0e0 : 0xffff8a89);
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        if (mx >= leftPos + 68 && mx < leftPos + 134 && my >= topPos + 93 && my < topPos + 110)
            g.setTooltipForNextFrame(font, Component.literal("0 to " + fmt(TransmissionEntity.max(selected)) + unit() + "/t"), mx, my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 9, y + 42, 190, 47);
        panel(g, "inner_screen", x + 9, y + 113, 252, 31);
        g.fill(x + 12 + menu.line().ordinal() * 51, y + 38, x + 55 + menu.line().ordinal() * 51, y + 40, 0xff237665);
        for (var s : menu.slots)
            slot(g, s.index == 0 ? "power" : s.index == 1 ? "input" : "normal", x + s.x, y + s.y);
    }
    private String unit() {
        return switch (menu.line()) {
            case ENERGY -> " JE";
            case ITEMS -> "";
            case LIQUID, CHEMICAL -> " mB";
            case HEAT -> " HU";
        };
    }
    private static String fmt(int n) { return String.format(Locale.ROOT, "%,d", n); }
    private String status() {
        return switch (menu.state()) {
            case OFF -> "Off";
            case NO_LINK -> "No links";
            case EMPTY -> "Empty";
            case PAUSED -> "Paused";
            case PROTECTED -> "Protected";
            case WAITING -> "Waiting";
            case SENDING -> "Sending";
        };
    }
    private void row(GuiGraphicsExtractor g, String name, String value, int y, int color) {
        int x = 192 - font.width(value);
        g.text(font, font.plainSubstrByWidth(name, x - 20), 15, y, WHITE, false);
        g.text(font, value, x, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 8, INK, false);
        String counter = menu.count() + (menu.count() == 1 ? " link" : " links");
        g.text(font, counter, 260 - font.width(counter), 8, INK, false);
        row(g, menu.line() == Line.HEAT ? fmt(menu.temperature()) + " K" : menu.material(),
                fmt(menu.amount()) + unit(), 48, GOLD);
        row(g, "Rate limit", fmt(menu.rate()) + unit() + "/t", 61, WHITE);
        row(g, status(), fmt(menu.sent()) + unit() + "/t", 74, MINT);
        g.text(font, "Feed", 205, 48, INK, false);
        g.text(font, "Load", 236, 48, INK, false);
        g.text(font, "Per tick", 12, 98, INK, false);
        if (menu.count() == 0) {
            g.text(font, "Use a Connector on this station.", 15, 118, WHITE, false);
            g.text(font, "Then click the target input face.", 15, 131, GOLD, false);
        } else {
            String target = menu.number() + "/" + menu.count() + "  " + menu.block();
            g.text(font, font.plainSubstrByWidth(target, 151), 15, 118, menu.online() ? MINT : GOLD, false);
            String pos = menu.pos().toShortString() + "  " + menu.face().getName();
            g.text(font, font.plainSubstrByWidth(pos, 151), 15, 131, WHITE, false);
        }
    }
}
