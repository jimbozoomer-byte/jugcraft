package io.github.jimbozoomer.jugcraft.client.juganism;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.OverclockMenu;
import io.github.jimbozoomer.jugcraft.juganism.OverclockTarget.Reason;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.Direction;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockMenu.*;

public final class OverclockScreen extends AbstractContainerScreen<OverclockMenu> {
    private static final int INK = 0xff35383d, WHITE = 0xffe1f3f5, GREEN = 0xff7cf2c4, AMBER = 0xffffd677,
            RED = 0xffff8a81, MUTED = 0xffa0b1b8;
    private static final Direction[] FACES = Direction.values();
    private static final int[] X = {147, 98, 98, 98, 49, 147}, Y = {110, 78, 46, 110, 78, 78};
    private static final String[] SIGNALS = {"Always", "High", "Low"};
    private final EditBox[] fields = new EditBox[4];
    private final Button[] apply = new Button[4];
    private Button faster, slower, signal, tab, start, reset, back, next, mode, link, left, right, remove;
    private boolean config;

    public OverclockScreen(OverclockMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 286, 235);
    }

    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private Button button(int x, int y, int w, String name, int action, String hint) {
        var b = Button.builder(Component.literal(name), ignore -> {
            if (action == -1) { config = !config; setFocused(null); }
            else if (action < -1) submit(-action - 2);
            else send(action);
        }).bounds(leftPos + x, topPos + y, w, 15).build();
        if (!hint.isEmpty()) b.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(b);
    }

    private void input(int key, int x, int y, int w, String hint) {
        var box = new EditBox(font, leftPos + x, topPos + y, w, 15, Component.literal(hint));
        box.setMaxLength(key == RULE ? 100 : 7);
        box.setTooltip(Tooltip.create(Component.literal(hint)));
        fields[key] = addRenderableWidget(box);
        apply[key] = button(x + w + 2, y, key == RULE ? 28 : 18, key == RULE ? "Add" : "OK", -2 - key, hint);
    }

    @Override protected void init() {
        super.init();
        signal = button(210, 5, 68, "", SIGNAL, "Redstone control");
        if (!menu.tier.zone()) {
            faster = button(205, 48, 68, "Faster", FASTER, "Increase the multiplier by one step");
            slower = button(205, 92, 68, "Slower", SLOWER, "Decrease the multiplier by one step");
            return;
        }
        tab = button(218, 23, 60, "Config", -1, "Stop before changing settings");
        start = button(215, 49, 61, "Start", START, "Enable or pause work in the selected area");
        reset = button(215, 68, 61, "Rescan", RESET, "Forget old targets and rescan loaded blocks");
        back = button(215, 88, 29, "<", BACK, "Previous groups");
        next = button(247, 88, 29, ">", FORWARD, "Next groups");
        mode = button(42, 130, 77, "", MODE, "Whitelist runs matching blocks. Blacklist skips matching blocks.");
        link = button(121, 130, 94, "", LINK, "Draw JE from a private Quantum frequency or use cables");
        left = button(217, 130, 28, "<", PREV, "Previous filter");
        right = button(248, 130, 28, ">", NEXT, "Next filter");
        remove = button(228, 108, 48, "Delete", REMOVE, "Remove the selected filter");
        input(RULE, 44, 87, 202, "Block ID, #block_tag or @mod. Try jugcraft:enrichment_chamber");
        input(RADIUS, 44, 57, 48, "Radius from 1 to 18");
        input(BOTTOM, 123, 57, 48, "Lowest world Y inside the cube");
        input(TOP, 202, 57, 48, "Highest world Y inside the cube");
    }

    private void submit(int key) {
        var field = fields[key];
        if (menu.running() || field.getValue().isBlank()) return;
        ClientPlayNetworking.send(new Edit(menu.containerId, key, field.getValue()));
        field.setValue("");
        setFocused(null);
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (config && event.input() != InputConstants.KEY_ESCAPE) {
            for (int i = 0; i < fields.length; i++) if (fields[i].isFocused()) {
                if (event.input() == InputConstants.KEY_RETURN) submit(i);
                else fields[i].keyPressed(event);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private int face(double x, double y) {
        if (!menu.tier.zone()) for (int i = 0; i < FACES.length; i++)
            if (x >= X[i] && x < X[i] + 44 && y >= Y[i] && y < Y[i] + 28) return i;
        return -1;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int face = face(event.x() - leftPos, event.y() - topPos);
        if (face >= 0 && event.button() == 0) {
            if (menu.off(face) || menu.face(face) != Reason.SKIP) send(FACE + face);
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    private static void label(Button b, String value) {
        if (!b.getMessage().getString().equals(value)) b.setMessage(Component.literal(value));
    }
    private void controls() {
        label(signal, SIGNALS[menu.signal()]);
        if (!menu.tier.zone()) {
            faster.active = menu.speed() < menu.maximum();
            slower.active = menu.speed() > 16;
            return;
        }
        label(tab, config ? "Monitor" : "Config");
        label(start, menu.running() ? "Stop" : "Start");
        label(mode, menu.blacklist() ? "Blacklist" : "Whitelist");
        label(link, menu.channel() < 0 ? "Cable only" : "Quantum F" + (menu.channel() + 1));
        start.visible = reset.visible = next.visible = back.visible = !config;
        start.active = menu.running() || menu.rules() > 0 || menu.blacklist();
        next.active = menu.start() + 4 < menu.groups();
        back.active = menu.start() > 0;
        left.visible = right.visible = mode.visible = link.visible = remove.visible = config;
        left.active = menu.which() > 0;
        right.active = menu.which() + 1 < menu.rules();
        mode.active = link.active = !menu.running();
        remove.active = !menu.running() && menu.rules() > 0;
        for (int i = 0; i < fields.length; i++) {
            var field = fields[i];
            field.visible = apply[i].visible = config;
            field.active = !menu.running();
            apply[i].active = !menu.running() && !field.getValue().isBlank();
            if (config) field.setHint(Component.literal(switch (i) {
                case RADIUS -> Integer.toString(menu.radius());
                case BOTTOM -> Integer.toString(menu.low());
                case TOP -> Integer.toString(menu.high());
                default -> "block ID, #tag or @mod";
            }));
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        controls();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos, face = face(x, y);
        String hint = "";
        if (face >= 0) {
            var state = minecraft.level.getBlockState(menu.pos.relative(FACES[face]));
            hint = FACES[face].getName() + "   " + state.getBlock().getName().getString() + "   "
                    + (menu.off(face) ? "Switched off" : menu.face(face).label);
        } else if (x >= 8 && x < 38 && y >= 24 && y < 108)
            hint = String.format(Locale.ROOT, "%,d / %,d JE", menu.energy(), menu.tier.capacity);
        else if (menu.tier.zone() && config && x >= 42 && x < 226 && y >= 106 && y < 126)
            hint = menu.rule();
        else if (menu.tier.zone() && !config && x >= 46 && x < 208 && y >= 50 && y < 134) {
            int row = (y - 50) / 21;
            if (menu.count(row) > 0) hint = menu.icon(row).getHoverName().getString() + "   "
                    + (menu.rate(row) < 0 ? "Fully grown" : menu.rate(row) + "% of requested work");
        }
        if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        for (var slot : menu.slots) slot(g, "normal", x + slot.x, y + slot.y);
        panel(g, "inner_screen", x + 9, y + 23, 29, 81);
        int fill = (int)(75L * menu.energy() / menu.tier.capacity);
        g.fill(x + 12, y + 101 - fill, x + 35, y + 101, 0xff36ba8b);
        g.fill(x + 12, y + 101 - fill, x + 15, y + 101, 0xff78edbf);
        for (int t = 1; t < 5; t++) g.fill(x + 29, y + 26 + t * 15, x + 35, y + 27 + t * 15, 0xff163e3e);
        panel(g, "inner_screen", x + 42, y + 22, menu.tier.zone() ? 173 : 236, 17);
        if (config) {
            panel(g, "inner_screen", x + 42, y + 106, 184, 19);
        } else if (menu.tier.zone()) {
            panel(g, "inner_screen", x + 42, y + 43, 167, 100);
            for (int i = 0; i < 4; i++) if (menu.count(i) > 0) {
                int top = y + 50 + i * 21;
                var item = menu.icon(i);
                if (!item.isEmpty()) g.item(item, x + 47, top);
                g.fill(x + 68, top + 12, x + 202, top + 15, 0xff36444b);
                g.fill(x + 68, top + 12, x + 68 + 134 * Math.clamp(menu.rate(i), 0, 100) / 100,
                        top + 15, 0xff5ce1be);
            }
        } else {
            panel(g, "inner_screen", x + 42, y + 41, 156, 103);
            panel(g, "inner_screen", x + 201, y + 41, 77, 103);
            for (int i = 0; i < 6; i++) {
                int a = x + X[i], b = y + Y[i];
                int color = menu.off(i) ? RED : switch (menu.face(i)) {
                    case ACTIVE -> GREEN;
                    case WAIT, LOW, LIMIT -> AMBER;
                    default -> MUTED;
                };
                boolean hover = face(mx - x, my - y) == i;
                g.fill(a, b, a + 44, b + 28, hover ? WHITE : 0xff495661);
                g.fill(a + 1, b + 1, a + 43, b + 27, menu.off(i) ? 0xff502933 :
                        menu.face(i) == Reason.ACTIVE ? 0xff124738 : 0xff25313d);
                g.fill(a + 2, b + 3, a + 4, b + 25, color);
                var block = minecraft.level.getBlockState(menu.pos.relative(FACES[i])).getBlock();
                var stack = new ItemStack(block.asItem());
                if (!stack.isEmpty()) g.item(stack, a + 9, b + 6);
            }
        }
    }

    private String clip(String label, int width) {
        return font.width(label) > width ? font.plainSubstrByWidth(label, width - font.width("..")) + ".." : label;
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, clip(title.getString(), 198), 9, 8, INK, false);
        g.text(font, "JE", 18, 132, INK, false);
        String status = menu.active() > 0 ? "Boosting " + menu.active() + "   " + menu.cost() + " JE/t" : menu.reason().label;
        g.text(font, clip(status, menu.tier.zone() ? 163 : 226), 47, 27, menu.active() > 0 ? GREEN : WHITE, false);
        if (config) {
            g.text(font, "Radius", 45, 46, INK, false);
            g.text(font, "Min Y", 124, 46, INK, false);
            g.text(font, "Max Y", 203, 46, INK, false);
            g.text(font, menu.running() ? "Stop to change these settings" : "New filter", 45, 76, INK, false);
            String rule = menu.rules() == 0 ? "No filters" : (menu.which() + 1) + "/" + menu.rules() + "   " + menu.rule();
            g.text(font, clip(rule, 174), 47, 112, WHITE, false);
        } else if (menu.tier.zone()) {
            if (menu.groups() == 0) {
                g.text(font, menu.rules() == 0 && !menu.blacklist() ? "Choose Config and add" : "No targets found yet",
                        53, 69, WHITE, false);
                if (menu.rules() == 0 && !menu.blacklist()) g.text(font, "a block, tag or mod.", 53, 82, GREEN, false);
            }
            for (int i = 0; i < 4; i++) if (menu.count(i) > 0) {
                String label = menu.count(i) + "x " + menu.icon(i).getHoverName().getString();
                g.text(font, clip(label, menu.rate(i) < 0 ? 96 : 134), 68, 51 + i * 21, WHITE, false);
                if (menu.rate(i) < 0) g.text(font, "Grown", 174, 51 + i * 21, AMBER, false);
            }
            g.text(font, "x" + menu.speed(), 216, 108, INK, false);
            g.text(font, "Scan " + menu.progress() + "%", 216, 120, INK, false);
            g.text(font, menu.targets() + " found", 216, 132, INK, false);
        } else {
            for (int i = 0; i < 6; i++) g.text(font, FACES[i].name().substring(0, 1), X[i] + 30, Y[i] + 10,
                    menu.off(i) ? RED : WHITE, false);
            String rate = "x" + menu.speed();
            g.text(font, rate, 239 - font.width(rate) / 2, 74, GREEN, false);
            g.text(font, "Per block", 213, 115, MUTED, false);
            String cost = Math.max(0, menu.speed() - 1) * 100 + " JE/t";
            g.text(font, cost, 239 - font.width(cost) / 2, 128, AMBER, false);
        }
    }
}
