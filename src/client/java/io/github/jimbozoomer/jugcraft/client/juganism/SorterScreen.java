package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.SorterEntity;
import io.github.jimbozoomer.jugcraft.juganism.SorterMenu;
import io.github.jimbozoomer.jugcraft.juganism.SorterMenu.Edit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class SorterScreen extends AbstractContainerScreen<SorterMenu> {
    private static final int INK = 0xff37393b;
    private static final String[] COLORS = {"None", "White", "Orange", "Magenta", "Lt Blue", "Yellow",
            "Lime", "Pink", "Gray", "Lt Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"};
    private final Button[] controls = new Button[13];
    private final Button[] ranges = new Button[SorterEntity.SIZE];
    private Button scope, prevTag, nextTag, minDown, minUp, maxDown, maxUp, reset;
    private int selected;
    private String scopeTip, selectedTag = "";

    public SorterScreen(SorterMenu menu, Inventory player, Component title) {
        super(menu, player, title, 316, 232);
    }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < SorterEntity.SIZE; i++) {
            var slot = menu.getSlot(i);
            int index = i;
            control(i, slot.x + 19, slot.y, 44, "Cycle the route color for this filter.");
            ranges[i] = button(slot.x + 64, slot.y, 34, "",
                    "Edit this filter's limits and matching. The first matching filter wins.", () -> selected = index);
        }
        scopeTip = null;
        scope = button(9, 96, 76, "", "", () -> send(Edit.SCOPE.button(selected)));
        prevTag = button(9, 14, 16, "<", "Previous item tag", () -> send(Edit.PREVIOUS_TAG.button(selected)));
        nextTag = button(291, 14, 16, ">", "Next item tag", () -> send(Edit.NEXT_TAG.button(selected)));
        String minTip = "Wait until at least this many matching items can be delivered together. Shift changes by 8.";
        String maxTip = "Send at most this many items per pulse. A slower pipe can limit the batch. Shift changes by 8.";
        minDown = step(115, "-", minTip, Edit.MIN_DOWN, Edit.MIN_DOWN_8);
        minUp = step(153, "+", minTip, Edit.MIN_UP, Edit.MIN_UP_8);
        maxDown = step(200, "-", maxTip, Edit.MAX_DOWN, Edit.MAX_DOWN_8);
        maxUp = step(238, "+", maxTip, Edit.MAX_UP, Edit.MAX_UP_8);
        reset = button(262, 96, 45, "Reset", "Restore this filter's limits to 1-64.",
                () -> send(Edit.RESET.button(selected)));
        control(SorterMenu.EJECT, 9, 117, 80, "Auto-eject lets unlisted items use the fallback route.");
        control(SorterEntity.SIZE, 91, 117, 70, "Fallback color for unlisted items when Auto-eject is on.");
        control(SorterMenu.SINGLE, 163, 117, 56, "Single item sends one per pulse and ignores saved limits.");
        control(SorterMenu.ROUND, 221, 117, 86, "Take turns between ordinary destinations after priority inventories.");
        refresh();
    }
    private void send(int key) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, key);
    }
    private Button button(int x, int y, int width, String text, String tip, Runnable click) {
        Button b = Button.builder(Component.literal(text), ignored -> click.run())
                .bounds(leftPos + x, topPos + y, width, 16).build();
        if (!tip.isEmpty()) b.setTooltip(Tooltip.create(Component.literal(tip)));
        return addRenderableWidget(b);
    }
    private Button step(int x, String text, String tip, Edit normal, Edit fast) {
        return button(x, 96, 16, text, tip, () -> send((minecraft.hasShiftDown() ? fast : normal).button(selected)));
    }
    private void control(int key, int x, int y, int width, String tip) {
        controls[key] = button(x, y, width, "", tip, () -> {
            if (key < SorterEntity.SIZE) selected = key;
            send(key);
        });
    }
    private static void label(Button b, String name) {
        if (!b.getMessage().getString().equals(name)) b.setMessage(Component.literal(name));
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == 0 && menu.getCarried().isEmpty() && hoveredSlot != null
                && hoveredSlot.index < SorterEntity.SIZE && hoveredSlot.hasItem()) {
            selected = hoveredSlot.index;
            return true;
        }
        return super.mouseClicked(event, twice);
    }
    private void refresh() {
        for (int i = 0; i < SorterEntity.SIZE; i++) {
            boolean used = menu.getSlot(i).hasItem();
            if (used && !menu.getSlot(selected).hasItem()) selected = i;
            ranges[i].visible = controls[i].visible = used;
            label(controls[i], used ? COLORS[menu.color(i) + 1] : "");
            label(ranges[i], used ? menu.minimum(i) + "-" + menu.maximum(i) : "");
        }
        var fallback = controls[SorterEntity.SIZE];
        fallback.active = menu.eject();
        label(fallback, "Else " + COLORS[menu.color(SorterEntity.SIZE) + 1]);
        label(controls[SorterMenu.SINGLE], menu.single() ? "Single item" : "Use limits");
        label(controls[SorterMenu.EJECT], menu.eject() ? "Auto-eject on" : "Auto-eject off");
        label(controls[SorterMenu.ROUND], menu.roundRobin() ? "Round robin on" : "Round robin off");
        var sample = menu.getSlot(selected).getItem();
        scope.active = !sample.isEmpty();
        boolean tagged = scope.active && menu.byTag(selected);
        selectedTag = tagged ? menu.tagName(selected) : "";
        prevTag.visible = nextTag.visible = tagged;
        String mode = tagged ? " Item tag" : menu.sameMod(selected) ? " Same mod" : " Item type";
        label(scope, scope.active ? "#" + (selected + 1) + mode : "No filter");
        String tip;
        if (!scope.active) tip = "Copy an item to a filter to start.";
        else if (tagged) tip = (menu.unavailableTag() == selected ? "Unavailable " : "Matches ") + selectedTag
                + ". Use the arrows to choose a tag. Click here to return to item type.";
        else if (menu.sameMod(selected))
            tip = "Matches all items from " + BuiltInRegistries.ITEM.getKey(sample.getItem()).getNamespace()
                    + ". Click for item tags, or item type if the sample has no tags.";
        else tip = "Click to cycle through item type, same mod and item tag. Blue marks mods and gold marks tags.";
        if (!tip.equals(scopeTip)) {
            scopeTip = tip;
            scope.setTooltip(Tooltip.create(Component.literal(tip)));
        }
        int min = menu.minimum(selected), max = menu.maximum(selected);
        minDown.active = scope.active && min > 1;
        minUp.active = maxDown.active = scope.active && min < max;
        maxUp.active = scope.active && max < 64;
        reset.active = scope.active && (min > 1 || max < 64);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        refresh();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        if (hoveredSlot != null && hoveredSlot.index < SorterEntity.SIZE && !hoveredSlot.hasItem())
            g.setTooltipForNextFrame(font, Component.literal("Click with an item to copy its type. Right-click to clear."), mx, my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 9, y + 16, imageWidth - 18, 13);
        if (scope.active) {
            var current = menu.getSlot(selected);
            g.fill(x + current.x - 2, y + current.y - 2, x + current.x + 98, y + current.y + 18, 0xff268675);
        }
        for (var s : menu.slots) slot(g, s.index < SorterEntity.SIZE ? "input" : "normal", x + s.x, y + s.y);
        for (int i = 0; i < ranges.length; i++) if (menu.sameMod(i) || menu.byTag(i)) {
            var b = ranges[i];
            int color = i == menu.unavailableTag() ? 0xffb82324 : menu.byTag(i) ? 0xffffbd44 : 0xff3763df;
            g.fill(b.getX(), b.getY() + 16, b.getX() + b.getWidth(), b.getY() + 18, color);
        }
        for (int i = 0; i <= SorterEntity.SIZE; i++) if (menu.color(i) >= 0) {
            int left = controls[i].getX(), top = controls[i].getY() + 16;
            g.fill(left, top, left + controls[i].getWidth(), top + 2, DyeColor.byId(menu.color(i)).getTextureDiffuseColor() | 0xff000000);
        }
    }
    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        int missing = menu.unavailableTag();
        if (missing >= 0) center(g, 158, 6, "Paused. Change or clear filter " + (missing + 1) + ".", 0xff931b19);
        else center(g, 158, 6, title.getString(), INK);
        if (!selectedTag.isEmpty()) {
            String text = (missing == selected ? "Unavailable " : menu.single() ? "Single item  " : "") + selectedTag;
            if (font.width(text) > 258) text = font.plainSubstrByWidth(text, 246) + "...";
            center(g, 158, 19, text, missing == selected ? 0xffffafa1 : 0xffffdf8e);
        } else center(g, 158, 19, menu.single() ? "Single item mode ignores all saved limits."
                : "Shift-click copies. Right-click clears. Select a range.", 0xffc8faeb);
        for (int i = 0; i < ranges.length; i++) if (!ranges[i].visible) {
            var sample = menu.getSlot(i);
            g.text(font, "Filter " + (i + 1), sample.x + 24, sample.y + 4, 0xff5a6062, false);
        }
        center(g, 101, 100, "Min", INK);
        center(g, 142, 100, scope.active ? Integer.toString(menu.minimum(selected)) : "-", INK);
        center(g, 186, 100, "Max", INK);
        center(g, 227, 100, scope.active ? Integer.toString(menu.maximum(selected)) : "-", INK);
        center(g, 158, 139, "Inventory", INK);
    }
}
