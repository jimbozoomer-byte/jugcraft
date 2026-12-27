package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.StabilizerBlock;
import io.github.jimbozoomer.jugcraft.juganism.StabilizerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class StabilizerScreen extends AbstractContainerScreen<StabilizerMenu> {
    private static final int INK = 0xff343639, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private final Button[] cells = new Button[25];
    private Button toggle, reset;

    public StabilizerScreen(StabilizerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 240, 149);
    }
    private Button action(int command, int x, int y, int w, String name, String hint) {
        var button = Button.builder(Component.literal(name), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, w, 19).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < cells.length; i++) {
            int col = i % 5, row = i / 5;
            String coords = (menu.center.x() + col - 2) + ", " + (menu.center.z() + row - 2);
            cells[i] = action(i, 12 + col * 20, 26 + row * 20, 19, "", (i == 12 ? "Home chunk " : "Chunk ") + coords);
        }
        toggle = action(StabilizerMenu.TOGGLE, 121, 106, 57, "Start", "Keep selected chunks active while online in this dimension.");
        reset = action(StabilizerMenu.RESET, 180, 106, 49, "Reset", "Keep only the home chunk selected.");
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        toggle.setMessage(Component.literal(menu.enabled() ? "Stop" : "Start"));
        reset.active = !menu.enabled() && menu.count() > 1;
        for (int i = 0; i < cells.length; i++) {
            var b = cells[i];
            b.active = i != 12 && !menu.enabled() && (menu.selected(i) || menu.count() < StabilizerMenu.MAX);
            b.setMessage(Component.literal(i == 12 ? "H" : menu.selected(i) ? "X" : ""));
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 22, 107, 107);
        panel(g, "inner_screen", x + 121, y + 22, 108, 79);
        g.fill(x + 128, y + 88, x + 222, y + 92, 0xff45585d);
        int power = menu.power() * 94 / StabilizerBlock.CAPACITY;
        if (power > 0) g.fill(x + 128, y + 88, x + 128 + power, y + 92, AQUA);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        String state = switch (menu.status()) {
            case OFF -> menu.enabled() ? "Starting..." : "Stopped";
            case POWER -> "Needs power";
            case REDSTONE -> "Redstone pause";
            case OWNER -> "Owner away";
            case UNAVAILABLE -> "Area unavailable";
            case LIMIT -> "Limit reached";
            case ACTIVE -> "Stabilizing";
        };
        g.text(font, title, 10, 9, INK, false);
        g.text(font, state, 128, 30, menu.status() == StabilizerBlock.State.ACTIVE ? AQUA : GOLD, false);
        g.text(font, menu.count() + " / " + StabilizerMenu.MAX + " chunks", 128, 45, WHITE, false);
        g.text(font, menu.count() * StabilizerBlock.COST + " JE/t", 128, 58, WHITE, false);
        g.text(font, menu.power() + " JE stored", 128, 76, AQUA, false);
        g.text(font, "H = home   X = selected", 11, 132, INK, false);
        g.text(font, "North is up", 170, 132, INK, false);
    }
}
