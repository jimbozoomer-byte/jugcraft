package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.SecurityMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class SecurityScreen extends AbstractContainerScreen<SecurityMenu> {
    private static final int INK = 0xff343639, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private static final int SIZE = 6;
    private final Button[] entries = new Button[SIZE];
    private Button toggle, back, next;
    private int page;

    public SecurityScreen(SecurityMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 259, 198);
    }

    private int pages() { return Math.max(1, (menu.names.size() + SIZE - 1) / SIZE); }
    private void send(int command) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
    }
    private void change(int row) {
        int index = page * SIZE + row;
        if (index < menu.names.size()) send((menu.trusted(index) ? SecurityMenu.REMOVE : 0) + index);
    }
    private Button button(int x, int y, int width, String label, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(leftPos + x, topPos + y, width, 18).build());
    }
    @Override protected void init() {
        super.init();
        toggle = button(142, 7, 108, "", () -> send(menu.sharing() ? SecurityMenu.PAUSE : SecurityMenu.ENABLE));
        toggle.setTooltip(Tooltip.create(Component.literal("Share placed Personal Chests and Barrels with trusted players who have land access.")));
        for (int i = 0; i < SIZE; i++) {
            int row = i;
            entries[i] = button(188, 48 + 20 * i, 57, "", () -> change(row));
        }
        back = button(183, 172, 19, "<", () -> page = Math.max(0, page - 1));
        next = button(231, 172, 19, ">", () -> page = Math.min(pages() - 1, page + 1));
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        toggle.active = menu.count() > 0;
        toggle.setMessage(Component.literal(menu.sharing() ? "Pause sharing" : "Enable sharing"));
        back.active = page > 0;
        next.active = page + 1 < pages();
        for (int row = 0; row < SIZE; row++) {
            int index = page * SIZE + row;
            Button b = entries[row];
            b.visible = index < menu.names.size();
            if (!b.visible) continue;
            b.active = menu.trusted(index) || menu.count() < SecurityMenu.LIMIT;
            b.setMessage(Component.literal(menu.trusted(index) ? "Remove" : "Trust"));
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 29, 243, 141);
        g.fill(leftPos + 14, topPos + 44, leftPos + 245, topPos + 45, 0xff45585d);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 12, INK, false);
        g.text(font, "Placed storage", 15, 34, WHITE, false);
        String state = menu.sharing() ? "Sharing enabled" : "Private";
        g.text(font, state, 244 - font.width(state), 34, menu.sharing() ? AQUA : GOLD, false);
        if (menu.names.isEmpty()) {
            g.text(font, "No guests yet", 18, 67, WHITE, false);
            g.text(font, "Open this desk with a friend within", 18, 84, AQUA, false);
            g.text(font, "16 blocks to add them here.", 18, 96, AQUA, false);
            g.text(font, "Only placed Personal Chests and", 18, 122, WHITE, false);
            g.text(font, "Barrels can be shared.", 18, 134, WHITE, false);
        }
        for (int row = 0; row < SIZE; row++) {
            int index = page * SIZE + row;
            if (index >= menu.names.size()) break;
            int y = 53 + 20 * row;
            g.text(font, font.plainSubstrByWidth(menu.names.get(index), 116), 15, y, WHITE, false);
            g.text(font, menu.trusted(index) ? "Trusted" : "Nearby", 138, y, menu.trusted(index) ? AQUA : GOLD, false);
        }
        g.text(font, "Trusted players   " + menu.count() + " / " + SecurityMenu.LIMIT, 11, 177, INK, false);
        String number = (page + 1) + "/" + pages();
        g.text(font, number, 216 - font.width(number)/2, 177, INK, false);
    }
}
