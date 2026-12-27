package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.OredictionificatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import static io.github.jimbozoomer.jugcraft.juganism.OredictionificatorMenu.*;

public final class OredictionificatorScreen extends AbstractContainerScreen<OredictionificatorMenu> {
    private static final int INK = 0xff343639, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private Button back, next, save;
    private final Button[] clear = new Button[4];

    public OredictionificatorScreen(OredictionificatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 230, 210);
    }
    private Button button(String label, int command, int x, int y, int width, String hint) {
        var button = Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, width, 18).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }
    @Override protected void init() {
        super.init();
        back = button("<", BACK, 53, 35, 18, "Previous version");
        next = button(">", NEXT, 96, 35, 18, "Next version");
        save = button("Save", SAVE, 120, 35, 47, "Use this version for every matching input.");
        for (int row = 0; row < clear.length; row++)
            clear[row] = button("x", DELETE + row, 36 + row * 54, 87, 17, "Remove this filter.");
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        back.active = next.active = menu.options() > 1;
        save.active = menu.options() > 0;
        for (int i = 0; i < clear.length; i++) clear[i].active = !menu.filter(i).isEmpty();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (x >= 74 && x < 92 && y >= 35 && y < 53 && !menu.preview().isEmpty())
            g.setTooltipForNextFrame(font, menu.preview().getHoverName(), mx, my);
        for (int i = 0; i < clear.length; i++)
            if (x >= 13 + i * 54 && x < 31 + i * 54 && y >= 87 && y < 105 && !menu.filter(i).isEmpty())
                g.setTooltipForNextFrame(font, menu.filter(i).getHoverName(), mx, my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        panel(g, "inner_screen", x + 8, y + 57, 214, 27);
        slot(g, "normal", x + 75, y + 36);
        if (!menu.preview().isEmpty()) g.item(menu.preview(), x + 75, y + 36);
        for (int i = 0; i < clear.length; i++) {
            slot(g, "normal", x + 14 + i * 54, y + 88);
            if (!menu.filter(i).isEmpty()) g.item(menu.filter(i), x + 14 + i * 54, y + 88);
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 8, INK, false);
        g.text(font, "Input", 13, 23, INK, false);
        g.text(font, "Preferred", 61, 23, INK, false);
        g.text(font, "Output", 185, 23, INK, false);
        String status = menu.paused() ? "Paused by redstone" : menu.options() == 0
                ? "Insert a material to choose a filter" : menu.options() == 1
                ? "One version in this pack" : menu.options() + " versions available";
        g.text(font, status, 14, 61, menu.paused() ? GOLD : AQUA, false);
        var name = menu.preview().isEmpty() ? "Saved filters" : menu.preview().getHoverName().getString();
        g.text(font, font.plainSubstrByWidth(name, 199), 14, 72, WHITE, false);
        g.text(font, playerInventoryTitle, 34, 112, INK, false);
    }
}
