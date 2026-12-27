package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.QioFrequencies;
import io.github.jimbozoomer.jugcraft.juganism.QioMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

/** Keep the dashboard menu and all three crafting grids open while choosing a channel. */
public final class QioFrequencyScreen extends Screen {
    private static final int WIDTH = 292, HEIGHT = 228, INK = 0xff34393b;
    private final QioScreen parent;
    private final QioMenu menu;
    private final int selected;
    private int left, top;
    private EditBox label;
    private Button save;

    QioFrequencyScreen(QioScreen parent) {
        super(Component.literal("Private QIO frequencies"));
        this.parent = parent;
        menu = parent.getMenu();
        selected = menu.frequency();
    }

    @Override protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (int i = 0; i < QioFrequencies.SIZE; i++) {
            int band = i;
            String name = QioFrequencies.label(minecraft.player, i);
            String text = "F" + (i + 1) + (name.isEmpty() ? "" : "   " + name);
            String shown = font.width(text) > 99 ? font.plainSubstrByWidth(text, 91) + "..." : text;
            var button = Button.builder(Component.literal(shown), b -> {
                if (minecraft.gameMode == null || !open()) return;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, QioMenu.TUNE + band);
                onClose();
            }).bounds(column(i), row(i), 106, 18).build();
            button.setTooltip(Tooltip.create(Component.literal(text + (i == selected
                    ? "\nRename this frequency below." : "\nSwitch to this frequency."))));
            addRenderableWidget(button).active = i != selected;
        }
        String previous = label == null ? QioFrequencies.label(minecraft.player, selected) : label.getValue();
        label = new EditBox(font, left + 37, top + 200, 135, 17, Component.literal("Frequency name"));
        label.setMaxLength(QioFrequencies.LIMIT);
        label.setHint(Component.literal("Frequency name"));
        label.setValue(previous);
        label.setTooltip(Tooltip.create(Component.literal("Clear the name and save to remove it.")));
        addRenderableWidget(label);
        save = addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
                .bounds(left + 176, top + 199, 50, 19).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
                .bounds(left + 228, top + 199, 54, 19).build());
    }

    private int column(int i) { return left + 10 + i / 8 * 139; }
    private int row(int i) { return top + 29 + i % 8 * 20; }
    private boolean open() { return minecraft.player != null && minecraft.player.containerMenu == menu; }
    private boolean changed() {
        return QioFrequencies.allowed(label.getValue()) && !label.getValue().strip().equals(QioFrequencies.label(minecraft.player, selected));
    }
    private void save() {
        if (!open() || !changed() || menu.frequency() != selected) return;
        ClientPlayNetworking.send(new QioFrequencies.Rename(menu.containerId, selected, label.getValue()));
        onClose();
    }

    @Override public void tick() {
        if (!open()) minecraft.gui.setScreen(null);
        else if (menu.frequency() != selected) onClose();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(open() ? parent : null); }
    @Override public boolean keyPressed(KeyEvent key) {
        if (label.isFocused() && (key.input() == InputConstants.KEY_RETURN
                || key.input() == InputConstants.KEY_NUMPADENTER)) {
            save();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        panel(g, "base", left, top, WIDTH, HEIGHT);
        panel(g, "inner_screen", left + 117, top + 28, 29, 160);
        panel(g, "inner_screen", left + 256, top + 28, 29, 160);
        g.fill(left + 10, top + 192, left + WIDTH - 10, top + 193, 0xff7d7e80);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (!open()) return;
        save.active = changed();
        super.extractRenderState(g, mx, my, delta);
        g.text(font, title, left + 10, top + 10, INK, false);
        String legend = QioFrequencies.allowed(label.getValue()) ? "Used   /   -- offline" : "Use letters or digits";
        g.text(font, legend, left + WIDTH - 10 - font.width(legend), top + 10,
                QioFrequencies.allowed(label.getValue()) ? INK : 0xff893125, false);
        for (int i = 0; i < QioFrequencies.SIZE; i++) {
            int usage = menu.usage(i);
            String used = usage < 0 ? "--" : usage + "%";
            g.text(font, used, column(i) + 121 - font.width(used) / 2, row(i) + 5,
                    usage < 0 ? 0xff899cad : usage >= 90 ? 0xffffcc66 : 0xff8befc5, false);
        }
        g.text(font, "F" + (selected + 1), left + 12, top + 205, INK, false);
    }
}
