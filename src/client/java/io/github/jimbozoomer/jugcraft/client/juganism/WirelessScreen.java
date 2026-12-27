package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.WirelessEntity;
import io.github.jimbozoomer.jugcraft.juganism.WirelessMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class WirelessScreen extends AbstractContainerScreen<WirelessMenu> {
    private static final int INK = 0xff34373b, WHITE = 0xffeff8f9, MINT = 0xff8ef4cd, GOLD = 0xffffda89;
    private static final String[] GROUPS = {"Armor", "Inventory", "Trinkets"};
    private final Button[] toggles = new Button[3];

    public WirelessScreen(WirelessMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 202, 198);
    }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < toggles.length; i++) {
            int index = i;
            toggles[i] = addRenderableWidget(Button.builder(Component.empty(), b -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
            }).bounds(leftPos + 9 + i * 62, topPos + 78, 60, 18).build());
        }
    }

    private String status() {
        return switch (menu.status()) {
            case OFF -> "Wireless off";
            case PAUSED -> "Paused by redstone";
            case OFFLINE -> "Owner offline";
            case PROTECTED -> "Protected area";
            case EMPTY -> "Needs power";
            case READY -> "Ready to charge";
            case DOCKED -> "Charging dock";
            case CHARGING -> "Charging gear";
        };
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        for (int i = 0; i < toggles.length; i++) {
            boolean on = menu.enabled(1 << i);
            toggles[i].setMessage(Component.literal(GROUPS[i]).withColor(on ? 0x9bffca : 0xe3e5ea));
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        for (int i = 0; i < toggles.length; i++) {
            if (toggles[i].isHoveredOrFocused())
                g.setTooltipForNextFrame(font, Component.literal((menu.enabled(1 << i) ? "Disable " : "Enable ")
                        + GROUPS[i].toLowerCase(Locale.ROOT) + " charging"), mx, my);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 36, topPos + 22, 130, 50);
        for (var s : menu.slots) slot(g, s.index == 0 ? "power" : s.index == 1 ? "output" : "normal",
                leftPos + s.x, topPos + s.y);
        int x = leftPos + 42, y = topPos + 65;
        g.fill(x, y, x + 118, y + 2, 0xff303f41);
        g.fill(x, y, x + (int)(118L * menu.stored() / WirelessEntity.CAPACITY), y + 2, MINT);
    }
    private void center(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, title.getString(), 101, 9, INK);
        center(g, "Feed", 21, 25, INK);
        center(g, "Dock", 181, 25, INK);
        center(g, status(), 101, 28, menu.sent() > 0 ? MINT : GOLD);
        center(g, String.format(Locale.ROOT, "%,d JE", menu.stored()), 101, 41, WHITE);
        center(g, String.format(Locale.ROOT, "%,d JE/t", menu.sent()), 101, 53, MINT);
        for (int i = 0; i < toggles.length; i++) {
            boolean active = menu.enabled(1 << i);
            center(g, active ? "ON" : "OFF", 39 + 62 * i, 100, active ? 0xff095e47 : 0xff595b5f);
        }
    }
}
