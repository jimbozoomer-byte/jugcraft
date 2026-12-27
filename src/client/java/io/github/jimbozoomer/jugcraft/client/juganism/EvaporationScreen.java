package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.EvaporationMenu;
import io.github.jimbozoomer.jugcraft.juganism.EvaporationEntity.State;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;

public final class EvaporationScreen extends AbstractContainerScreen<EvaporationMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffeff3f3;
    public EvaporationScreen(EvaporationMenu menu, Inventory player, Component title) {
        super(menu, player, title, 218, 229);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (y < 18 || y > 127 || x < 8 || x > 210) return;
        if (x < 55 || x > 163) {
            int i = x < 55 ? 0 : 1;
            String name = menu.fluid(i) == Fluids.EMPTY ? (i == 0 ? "Water or brine" : "Brine or lithium") :
                    Component.translatable(BuiltInRegistries.FLUID.getKey(menu.fluid(i)).toLanguageKey("block")).getString();
            String text = String.format(Locale.ROOT, "%s%n%,d / %,d mB", name, menu.amount(i), menu.capacity(i));
            g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
        } else {
            String text = y < 75 ? "Replace top corners with Advanced Solar Generators."
                    : "Power the controller with redstone to drain both tanks.";
            g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 56, y + 23, 106, 75);
        panel(g, "inner_screen", x + 7, y + 108, imageWidth - 14, 18);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        for (int i = 0; i < 2; i++)
            GasProcessScreen.gauge(g, x + (i == 0 ? 30 : 188), y + 2, menu.amount(i), menu.capacity(i), menu.fluid(i));
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    private static String amount(int mb) {
        return mb < 10000 ? mb + " mB" : String.format(Locale.ROOT, "%,d B", mb / 1000);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 109, 6, "Thermal Evaporation Plant", INK);
        center(g, 30, 18, "Feed", INK);
        center(g, 188, 18, "Product", INK);
        for (int i = 0; i < 2; i++) center(g, i == 0 ? 30 : 188, 93, amount(menu.amount(i)), INK);
        if (menu.height() == 0) {
            center(g, 109, 30, "4 x 4 tower", BRIGHT);
            center(g, 109, 47, "3 to 18 high", MINT);
            center(g, 109, 64, "Open top", BRIGHT);
            center(g, 109, 81, "1+ valves", BRIGHT);
        } else {
            center(g, 109, 30, "4 x " + menu.height() + " x 4", BRIGHT);
            center(g, 109, 47, String.format(Locale.ROOT, "%.1f K", menu.tenthsKelvin() / 10.0), 0xffffca76);
            center(g, 109, 64, "Solar  " + menu.panels() + " / 4", BRIGHT);
            center(g, 109, 81, String.format(Locale.ROOT, "%.1f mB/t", menu.rate() / 10.0), MINT);
        }
        center(g, 109, 113, menu.status().label, menu.status() == State.RUNNING ? MINT : BRIGHT);
        g.text(font, playerInventoryTitle, 29, 133, INK, false);
    }
}
