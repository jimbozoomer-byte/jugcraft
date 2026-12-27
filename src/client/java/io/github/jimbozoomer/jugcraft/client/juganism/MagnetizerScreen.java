package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MagnetizerMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class MagnetizerScreen extends AbstractContainerScreen<MagnetizerMenu> {
    private static final int INK = 0xff333638, WHITE = 0xfff0f8fc, MINT = 0xff8ef4cd, GOLD = 0xffffde9e;
    private final Button[] frequency = new Button[16];
    private Button power;

    public MagnetizerScreen(MagnetizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 228, 182);
    }

    private Button button(int x, int y, int width, int action, String label, String hint) {
        var button = Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
        }).bounds(leftPos + x, topPos + y, width, 18).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }

    @Override protected void init() {
        super.init();
        power = button(149, 7, 70, MagnetizerMenu.SWITCH, "Switch on",
                "Supply your gear, inventory and accessories with up to 2,500,000 JE per tick.");
        for (int i = 0; i < 16; i++)
            frequency[i] = button(11 + i % 8 * 26, 106 + i / 8 * 26, 24, i, Integer.toString(i + 1),
                    "Tune to your private Entangloporter frequency " + (i + 1) + ".");
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        String text = menu.enabled() ? "Switch off" : "Switch on";
        if (!text.equals(power.getMessage().getString())) power.setMessage(Component.literal(text));
        for (int i = 0; i < 16; i++) frequency[i].active = i != menu.frequency();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 29, imageWidth - 16, 57);
        for (int i = 0; i < 16; i++) {
            int x = leftPos + 12 + i % 8 * 26, y = topPos + 124 + i / 8 * 26;
            int color = i == menu.frequency() ? 0xffae6d15 : menu.online(i) ? 0xff228867 : 0xff7d878a;
            g.fill(x, y, x + 22, y + 2, color);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 12, INK, false);
        String state = !menu.enabled() ? "Off" : menu.energy() == 0 ? "No power" : menu.rate() > 0 ? "Charging" : "Standby";
        g.text(font, "Frequency " + (menu.frequency() + 1), 15, 37, MINT, false);
        g.text(font, state, 212 - font.width(state), 37, menu.enabled() && menu.energy() > 0 ? MINT : GOLD, false);
        line(g, "Stored", menu.energy(), " JE", 53);
        line(g, "Transfer", menu.rate(), " JE/t", 68);
        g.text(font, "Private Entangloporter frequency", 11, 93, INK, false);
        g.text(font, "Gold = selected     Green = active", 11, 162, INK, false);
    }

    private void line(GuiGraphicsExtractor g, String label, long amount, String unit, int y) {
        String text = String.format(Locale.ROOT, "%,d", amount) + unit;
        g.text(font, label, 15, y, WHITE, false);
        g.text(font, text, 212 - font.width(text), y, WHITE, false);
    }
}
