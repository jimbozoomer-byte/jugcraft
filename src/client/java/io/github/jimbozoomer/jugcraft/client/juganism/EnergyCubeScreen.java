package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.EnergyCubeMenu;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.EnergyCubeMenu.*;

/** Reserve, measured port activity and item transfer in one panel. */
public final class EnergyCubeScreen extends AbstractContainerScreen<EnergyCubeMenu> {
    private static final int INK = 0xff34393b, GREEN = 0xff80f0be, GOLD = 0xffffce68;
    private static final String[] FACES = {"North", "South", "West", "East", "Up", "Down"};
    private final Button[] buttons = new Button[6];

    public EnergyCubeScreen(EnergyCubeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 208, 224);
    }

    @Override protected void init() {
        super.init();
        for (int i = 0; i < buttons.length; i++) {
            int side = i;
            var button = Button.builder(Component.literal(FACES[i]), b -> {
                if (minecraft.gameMode != null)
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, side);
            }).bounds(leftPos + 8 + i * 32, topPos + 108, 32, 17).build();
            button.setTooltip(Tooltip.create(Component.literal("Send power " + FACES[i].toLowerCase(Locale.ROOT)
                    + ". All other faces accept power.")));
            buttons[i] = addRenderableWidget(button);
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        for (int i = 0; i < buttons.length; i++) buttons[i].active = menu.output() != i;
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (x < 9 || x >= 199) return;
        String tip = null;
        if (y >= 4 && y < 20 && x >= 136) {
            tip = "Maximum input and output each tick  " + fmt(menu.block.rate) + " JE";
        } else if (y >= 22 && y < 69) {
            tip = y < 48 ? fmt(menu.block.capacity - menu.stored()) + " JE free"
                    : "Port and slot transfers last tick. Hand transfers are separate.";
        } else if (y >= 73 && y < 91) {
            int index = x < 104 ? CHARGE : DRAIN;
            if (menu.getSlot(index).getItem().isEmpty() || !isHovering(menu.getSlot(index).x, TRAY_Y, 16, 16, mx, my)) {
                tip = index == CHARGE ? "Shift-click a tool to charge. Both items return on close."
                        : "Place a charged item here to supply the cube.";
            }
        }
        if (tip != null) g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 9, y + 21, 190, 47);
        g.item(menu.block.asItem().getDefaultInstance(), x + 9, y + 3);
        int amount = (int)(176L * menu.stored() / menu.block.capacity);
        g.fill(x + 15, y + 39, x + 193, y + 45, 0xff121e22);
        for (int i = 0; i < amount; i += 79)
            g.blit(RenderPipelines.GUI_TEXTURED, texture("bar/horizontal_power_long"), x + 16 + i, y + 40,
                    0, 0, Math.min(79, amount - i), 4, 79, 4);
        for (int i = 1; i < 8; i++) g.fill(x + 16 + i * 22, y + 40, x + 17 + i * 22, y + 44, 0xaa121e22);
        for (int i = 0; i < menu.slots.size(); i++) {
            var cell = menu.getSlot(i);
            slot(g, i < 2 ? i == CHARGE ? "power" : "extra" : "normal", x + cell.x, y + cell.y);
            if (i < 2 && !cell.hasItem()) slot(g, i == CHARGE ? "overlay_plus" : "overlay_minus", x + cell.x, y + cell.y);
        }
        int output = x + 8 + menu.output() * 32;
        g.fill(output, y + 106, output + 32, y + 108, 0xffa76219);
        g.fill(output, y + 125, output + 32, y + 127, 0xffa76219);
    }

    private static String fmt(long value) { return String.format(Locale.ROOT, "%,d", value); }
    private void right(GuiGraphicsExtractor g, int x, int y, String label, int color) {
        g.text(font, label, x - font.width(label), y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 29, 8, INK, false);
        right(g, 198, 8, (menu.block.rate / 1000) + "k JE/t", INK);
        g.text(font, fmt(menu.stored()) + " / " + fmt(menu.block.capacity) + " JE", 16, 27, 0xfff4f8f9, false);
        right(g, 192, 27, 100L * menu.stored() / menu.block.capacity + "%", GREEN);
        g.text(font, "In " + fmt(menu.received()) + " JE/t", 16, 51, GREEN, false);
        right(g, 192, 51, "Out " + fmt(menu.delivered()) + " JE/t", GOLD);
        for (int i = 0; i < 2; i++) {
            var stack = menu.getSlot(i).getItem();
            String label = i == CHARGE ? "Charge item" : "Drain item";
            int x = i == CHARGE ? 36 : 135;
            g.text(font, label, x, TRAY_Y + (stack.isEmpty() ? 4 : 0), INK, false);
            if (!stack.isEmpty()) {
                long capacity = Math.max(1, Chargeable.capacity(stack));
                int length = Math.clamp(60L * Chargeable.energy(stack) / capacity, 0, 60);
                g.fill(x, TRAY_Y + 11, x + 60, TRAY_Y + 14, 0xff606465);
                g.fill(x, TRAY_Y + 11, x + length, TRAY_Y + 14, i == CHARGE ? 0xff12755c : 0xffac5b12);
            }
        }
        g.text(font, "Output face", 10, 96, INK, false);
        right(g, 198, 96, FACES[menu.output()], 0xff83441a);
        g.text(font, playerInventoryTitle, 23, 130, INK, false);
    }
}
