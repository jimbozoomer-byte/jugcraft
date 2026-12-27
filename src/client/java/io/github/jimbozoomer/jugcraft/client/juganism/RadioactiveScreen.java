package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.RadioactiveMenu;
import static io.github.jimbozoomer.jugcraft.juganism.RadioactiveMenu.*;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;


public final class RadioactiveScreen extends AbstractContainerScreen<RadioactiveMenu> {
    private static final int INK = 0xff353638, WHITE = 0xffeff4f8, GOLD = 0xffffda83, GREEN = 0xffb9ed71;
    private static final String[] TEXT = {"North", "South", "West", "East", "Up", "Down"};
    private final Button[] faces = new Button[6];
    private Button network, mode, unlink;
    public RadioactiveScreen(RadioactiveMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 266, 215);
    }
    private Button button(String label, int x, int y, int width, int command) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, width, 18).build());
    }
    @Override protected void init() {
        super.init();
        network = button("", 10, 23, 65, NETWORK);
        button("<", 78, 23, 19, 0);
        button(">", 179, 23, 19, NEXT);
        unlink = button("Unlink", 201, 23, 55, DISCONNECT);
        mode = button("", 10, 136, 95, MODE);
        for (int i = 0; i < 6; i++) faces[i] = button(TEXT[i], 10 + i * 41, 159, 40, SIDE + i);
    }
    private static String fmt(long n) { return String.format(Locale.ROOT, "%,d", n); }
    private String status() {
        return switch (menu.status()) {
            case PROTECTED -> "Transfer unavailable";
            case REDSTONE -> "Stopped by redstone";
            case UNLINKED -> "Choose a gas link";
            case NO_POWER -> "Waiting for energy";
            case FULL -> "Tank full";
            case DISCONNECTED -> "No linked partner";
            case RECEIVING -> "Receiving  " + menu.flow() + " mB/t";
            case SENDING -> "Sending  " + menu.flow() + " mB/t";
            case READY -> "Ready";
            case WAITING -> "Waiting for space";
        };
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        network.setMessage(Component.literal(menu.shared() ? "Public" : "Private"));
        mode.setMessage(Component.literal(menu.receiving() ? "Receive" : "Send"));
        unlink.active = menu.frequency() >= 0;
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        int x = mx - leftPos, y = my - topPos;
        String hint = "";
        if (y >= 23 && y < 42 && x >= 10 && x < 75) hint = "Switch access and unlink. Public gas is shared with everyone.";
        if (y >= 136 && y < 155 && x >= 10 && x < 105) hint = "Switch between sending and receiving gas";
        if (y >= 159 && y < 180 && x >= 10 && x < 256)
            hint = menu.face((x - 10) / 41) ? "Click to close this face" : "Click to open this face";
        if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 9, y + 46, 248, 84);
        for (int i = 0; i < 6; i++)
            g.fill(x + 10 + i * 41, y + 177, x + 50 + i * 41, y + 180, !menu.face(i) ? 0xff665d59
                    : menu.receiving() ? 0xff216fba : 0xff397638);
        for (int i = 0; i < 2; i++) {
            int py = y + 83 + 27 * i;
            g.fill(x + 18, py, x + 248, py + 4, 0xff475052);
            int amount = i == 0 ? menu.stock() : menu.charge(), capacity = i == 0 ? 64000 : menu.capacity();
            if (amount > 0 && capacity > 0)
                g.fill(x + 18, py, x + 18 + Math.max(1, (int)(230L * amount / capacity)), py + 4, i == 0 ? GREEN : GOLD);
        }
    }
    private void right(GuiGraphicsExtractor g, int y, String value, int color) {
        g.text(font, value, 248 - font.width(value), y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 11, 10, INK, false);
        String name = menu.frequency() < 0 ? "Not linked" : "Gas " + (menu.frequency() + 1) + " / 64";
        g.text(font, name, 138 - font.width(name) / 2, 28, INK, false);
        g.text(font, status(), 18, 53, menu.flow() > 0 ? GREEN : GOLD, false);
        right(g, 53, menu.peers() + (menu.receiving() ? " sending" : " receiving"), WHITE);
        String gas = menu.stock() == 0 ? "Empty" : net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes
                .getName(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(menu.gas()))).getString();
        g.text(font, font.plainSubstrByWidth(gas, 115), 18, 70, WHITE, false);
        right(g, 70, fmt(menu.stock()) + " / 64,000 mB", GREEN);
        g.text(font, "Energy", 18, 97, WHITE, false);
        right(g, 97, fmt(menu.charge()) + " / " + fmt(menu.capacity()) + " JE", GOLD);
        right(g, 141, menu.receiving() ? "Blue faces export gas" : "Green faces accept gas", INK);
        g.text(font, "Energy upgrades  " + menu.upgrades() + "/8", 12, 187, INK, false);
        right(g, 187, menu.price() + " JE/mB", INK);
        g.text(font, menu.stock() > 0 ? "Drain the tank before breaking" : "A redstone signal pauses transfer", 12, 199, INK, false);
    }
}
