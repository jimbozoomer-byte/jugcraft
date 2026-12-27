package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import io.github.jimbozoomer.jugcraft.juganism.QuantumMenu;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class QuantumScreen extends AbstractContainerScreen<QuantumMenu> {
    private static final int INK = 0xff333638, WHITE = 0xfff0f8fc;
    private static final Line[] LINES = Line.values();
    private static final String[] MODES = {"Receive", "Down", "Up", "North", "South", "West", "East", "Off"};
    private static final int[] COLORS = {0xff8ef4cd, 0xffffde9e, 0xff92cffa, 0xffd3afff, 0xffff9984};

    public QuantumScreen(QuantumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 226, 209);
    }

    @Override protected void init() {
        super.init();
        arrow(9, 24, 0);
        arrow(199, 24, 1);
        for (var line : LINES) {
            int y = 51 + line.ordinal() * 28;
            arrow(129, y, 2 + line.ordinal() * 2);
            arrow(199, y, 3 + line.ordinal() * 2);
        }
    }

    private void arrow(int x, int y, int id) {
        addRenderableWidget(Button.builder(Component.literal((id & 1) == 0 ? "<" : ">"), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + y, 18, 18).build());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 46, 116, 140);
        for (var line : LINES) {
            int y = topPos + 51 + line.ordinal() * 28;
            g.fill(leftPos + 13, y, leftPos + 15, y + 18, COLORS[line.ordinal()]);
        }
    }

    private String label(Line line) {
        return switch (line) {
            case ENERGY -> "Energy";
            case HEAT -> "Temperature";
            case ITEMS -> menu.item() == 0 ? "Items" : BuiltInRegistries.ITEM.byId(menu.item()).getDefaultInstance().getHoverName().getString();
            case LIQUID -> menu.liquid() == 0 ? "Liquid" : fluid(menu.liquid());
            case CHEMICAL -> menu.chemical() == 0 ? "Chemical" : fluid(menu.chemical());
        };
    }

    private static String fluid(int id) {
        return FluidVariantAttributes.getName(FluidVariant.of(BuiltInRegistries.FLUID.byId(id))).getString();
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String value) {
        g.text(font, value, x - font.width(value) / 2, y, INK, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 10, INK, false);
        center(g, 113, 29, "Private frequency " + (menu.frequency() + 1));
        for (var line : LINES) {
            int row = line.ordinal(), y = 51 + row * 28;
            String unit = switch (line) {
                case ENERGY -> " JE";
                case ITEMS -> menu.amount(line) == 1 ? " item" : " items";
                case HEAT -> " K";
                default -> " mB";
            };
            g.text(font, font.plainSubstrByWidth(label(line), 99), 19, y, COLORS[row], false);
            g.text(font, String.format(Locale.ROOT, "%,d", menu.amount(line)) + unit, 19, y + 10, WHITE, false);
            center(g, 173, y + 5, MODES[menu.mode(line)]);
        }
        center(g, 113, 191, "Receive on all sides or send to one.");
    }
}
