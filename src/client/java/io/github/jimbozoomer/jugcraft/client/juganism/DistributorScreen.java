package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.DistributorMenu;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import static io.github.jimbozoomer.jugcraft.juganism.DistributorMenu.*;

public final class DistributorScreen extends AbstractContainerScreen<DistributorMenu> {
    private static final String[] FACE = {"Front", "Right", "Left", "Back", "Top", "Base"};
    private static final String[] PORTS = {"Closed", "Input", "Output", "Two-way"};
    private static final String[] POWER_NAMES = {"Always", "High", "Low", "Pulse"};
    private static final String[] COLORS = {"No color", "White", "Orange", "Magenta", "Lt blue", "Yellow",
            "Lime", "Pink", "Gray", "Lt gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"};
    private static final int[] TINT = {0xff919698, 0xffe5776e, 0xff77c6ff, 0xffde97ff};
    private static final int INK = 0xff343639, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;
    private final Button[] faces = new Button[6];
    private Button mode, wait, power, port, color, minus, plus;
    private int selected, batch = 64;
    private EditBox preview;

    public DistributorScreen(DistributorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 260, 232);
    }

    private Button button(int x, int y, int width, String name, String hint, IntSupplier code) {
        var button = Button.builder(Component.literal(name), b -> {
            int command = code.getAsInt();
            if (command >= 0 && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
        }).bounds(leftPos + x, topPos + y, width, 16).build();
        if (!hint.isBlank()) button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }

    @Override protected void init() {
        super.init();
        mode = button(9, 20, 75, "", "Switch between even shares and your saved weights.", () -> MODE);
        wait = button(86, 20, 94, "", "Wait for every output to fit its share or send refused shares elsewhere.", () -> WAIT);
        power = button(182, 20, 69, "", "Redstone control. Pulse sends one batch on the rising edge.", () -> POWER);
        for (int i = 0; i < 6; i++) {
            int f = i;
            faces[f] = button(31 + f % 2 * 67, 44 + f / 2 * 19, 43, FACE[f], "", () -> { selected = f; return -1; });
        }
        port = button(148, 43, 54, "", "Switch this face between closed, input, output and two-way.", () -> PORT + selected);
        color = button(204, 43, 47, "", "Route color for outgoing transporters.", () -> COLOR + selected);
        String hint = "Change this share of 64. Shift adjusts by 10. Ctrl chooses the limit.";
        minus = button(148, 64, 18, "-", hint, () -> selected + (minecraft.hasControlDown() ? MIN
                : minecraft.hasShiftDown() ? LESS_TEN : LESS));
        plus = button(233, 64, 18, "+", hint, () -> selected + (minecraft.hasControlDown() ? MAX
                : minecraft.hasShiftDown() ? MORE_TEN : MORE));
        preview = addRenderableWidget(new EditBox(font, leftPos + 201, topPos + 86, 49, 14,
                Component.literal("Preview batch size")));
        preview.setMaxLength(5);
        preview.setValue(Integer.toString(batch));
        preview.setTooltip(Tooltip.create(Component.literal("Enter 1 to 99999 items to preview the split. This does not change the buffer.")));
        preview.setResponder(v -> {
            if (!v.matches("[0-9]*")) preview.setValue(v.replaceAll("[^0-9]", ""));
            else batch = v.isEmpty() ? 1 : Math.max(1, Integer.parseInt(v));
        });
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (preview.isFocused() && e.input() != InputConstants.KEY_ESCAPE) {
            if (e.input() == InputConstants.KEY_RETURN) {
                preview.setValue(Integer.toString(batch));
                setFocused(null);
            } else preview.keyPressed(e);
            return true;
        }
        return super.keyPressed(e);
    }

    private static void label(Button b, String text) {
        if (!b.getMessage().getString().equals(text)) b.setMessage(Component.literal(text));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        label(mode, menu.weighted() ? "Weighted" : "Balanced");
        label(wait, menu.waitForAll() ? "Wait for all" : "Redistribute");
        label(power, POWER_NAMES[menu.power()]);
        label(port, PORTS[menu.port(selected)]);
        label(color, COLORS[menu.color(selected) + 1]);
        int outputs = 0;
        for (int f = 0; f < 6; f++) {
            faces[f].active = f != selected;
            if (menu.port(f) >= 2) outputs++;
        }
        color.active = menu.port(selected) >= 2;
        minus.active = color.active && outputs > 1 && menu.weight(selected) > 1;
        plus.active = color.active && outputs > 1 && menu.weight(selected) < 65 - outputs;
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int[] counts = menu.preview(batch);
        for (int f = 0; f < 6; f++) {
            int x = leftPos + 11 + f % 2 * 67, y = topPos + 44 + f / 2 * 19;
            if (mx < x || mx >= x + 64 || my < y || my >= y + 16) continue;
            var block = minecraft.level.getBlockState(menu.pos.relative(menu.side(f))).getBlock();
            String text = block.getName().getString() + " (" + menu.side(f).getName() + ") / " + PORTS[menu.port(f)];
            if (menu.port(f) >= 2) text += " / " + counts[f] + " of " + batch;
            g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        panel(g, "inner_screen", x + 8, y + 39, 136, 63);
        panel(g, "inner_screen", x + 167, y + 64, 65, 16);
        panel(g, "inner_screen", x + 8, y + 104, 244, 16);
        for (int f = 0; f < 6; f++) {
            int left = x + 12 + f % 2 * 67, top = y + 44 + f / 2 * 19;
            var state = minecraft.level.getBlockState(menu.pos.relative(menu.side(f)));
            if (!state.isAir()) g.item(new ItemStack(state.getBlock()), left, top);
            g.fill(left - 1, top + 16, left + 62, top + 17, TINT[menu.port(f)]);
            if (f == selected) g.fill(left - 1, top, left + 1, top + 16, GOLD);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 7, INK, false);
        String speed = menu.interval() / 20.0 + " s";
        g.text(font, speed, 250 - font.width(speed), 7, INK, false);
        String share = menu.port(selected) < 2 ? "No share" : menu.weighted() ? menu.weight(selected) + " / 64" : "Equal";
        g.text(font, share, 200 - font.width(share) / 2, 68, AQUA, false);
        g.text(font, "Preview", 150, 89, INK, false);
        int amount = menu.preview(batch)[selected];
        String split = FACE[selected] + "  " + amount + " / " + batch;
        g.text(font, split, 13, 108, WHITE, false);
        String status = menu.status();
        g.text(font, status, 246 - font.width(status), 108, status.equals("Sending") ? AQUA : GOLD, false);
        g.text(font, "Speed", 193, 128, INK, false);
    }
}
