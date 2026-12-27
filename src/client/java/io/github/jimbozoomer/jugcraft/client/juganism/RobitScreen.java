package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.RobitSkin;
import io.github.jimbozoomer.jugcraft.juganism.RobitEntity;
import io.github.jimbozoomer.jugcraft.juganism.RobitMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class RobitScreen extends AbstractContainerScreen<RobitMenu> {
    private static final int INK = 0xff383a3b, AQUA = 0xff86e9d6, AMBER = 0xffffcc79;
    private final Swatch[] swatches = new Swatch[RobitSkin.STYLES.size()];
    private final ItemStack[] icons = new ItemStack[swatches.length];
    private Button follow, pickup;

    public RobitScreen(RobitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 249, 204);
    }

    private Button action(String caption, int y, int command, String hint) {
        var button = Button.builder(Component.literal(caption), ignored -> command(command))
                .bounds(leftPos + (menu.painting() ? 174 : 179), topPos + y, 61, 18).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }

    private void command(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override protected void init() {
        super.init();
        if (menu.painting()) {
            action("Back", 33, RobitMenu.BACK, "Return to Robit's cargo.");
            for (var skin : RobitSkin.STYLES) {
                int i = skin.ordinal();
                int x = leftPos + (i < 7 ? 14 : 30) + (i % 7) * 32;
                swatches[i] = addRenderableWidget(new Swatch(skin, x, topPos + 90 + (i / 7) * 34));
            }
            return;
        }
        action("Paint", 16, RobitMenu.PAINT, "Choose a new finish for Robit.");
        follow = action("Follow", 51, RobitMenu.FOLLOW, "Travel with you or wait here.");
        pickup = action("Collect", 71, RobitMenu.COLLECT, "Toggle nearby item pickup. Each transfer uses 10 JE.");
        action("Home", 91, RobitMenu.HOME, "Return to your loaded home Chargepad.");
        action("Craft", 156, RobitMenu.CRAFT, "Open the portable crafting grid.");
        action("Repair", 176, RobitMenu.REPAIR, "Repair and rename items with experience.");
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (menu.painting()) {
            for (var swatch : swatches) swatch.active = menu.unlocked(swatch.skin);
            extractBackground(g, mx, my, delta);
            super.extractRenderState(g, mx, my, delta);
            return;
        }
        follow.setMessage(Component.literal(menu.following() ? "Stay" : "Follow"));
        pickup.setMessage(Component.literal(menu.collecting() ? "Pause" : "Collect"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        if (mx >= leftPos + 179 && mx < leftPos + 241 && my >= topPos + 111 && my < topPos + 148
                && (hoveredSlot == null || !hoveredSlot.hasItem()))
            g.setTooltipForNextFrame(font, Component.literal("Place a furnace input on the left. 10,000 JE per item."), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        if (menu.painting()) {
            paintPanel(g, x, y, mx, my);
            return;
        }
        panel(g, "inner_screen", x + 8, y + 8, 165, 36);
        int index = menu.skin().ordinal();
        if (icons[index] == null) icons[index] = menu.skin().preview(0);
        drawBot(g, icons[index], x + 11, y + 13, 26);
        g.fill(x + 38, y + 31, x + 166, y + 35, 0xff46565c);
        int width = (int)(Math.min(menu.energy(), RobitEntity.CAPACITY) * 128 / RobitEntity.CAPACITY);
        if (width > 0) g.fill(x + 38, y + 31, x + 38 + width, y + 35, width < 20 ? AMBER : 0xff41cdb5);
        for (var s : menu.slots)
            slot(g, s.index == RobitMenu.INPUT ? "input" : s.index == RobitMenu.OUTPUT ? "output" : "normal",
                    x + s.x, y + s.y);
        int w = 16 * menu.progress() / RobitMenu.SMELT_TICKS;
        g.fill(x + 202, y + 136, x + 218, y + 140, 0xff606768);
        if (w > 0) g.fill(x + 202, y + 136, x + 202 + w, y + 140, 0xffffac49);
        for (int i = 0; i < 4; i++)
            g.fill(x + 215 + i, y + 134 + i, x + 216 + i, y + 142 - i, 0xff606768);
    }

    private static void drawBot(GuiGraphicsExtractor g, ItemStack stack, int x, int y, float size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 16, size / 16);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    private final class Swatch extends Button {
        private final RobitSkin skin;
        private final ItemStack model;

        Swatch(RobitSkin skin, int x, int y) {
            super(x, y, 30, 30, skin.label(), ignored -> command(RobitMenu.SELECT + skin.ordinal()), DEFAULT_NARRATION);
            this.skin = skin;
            model = skin.preview(0);
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int x = getX(), y = getY();
            boolean selected = menu.skin() == skin;
            boolean hover = isHoveredOrFocused();
            int border = hover ? 0xfff7fbfa : selected ? 0xff218574 : 0xff686d73;
            g.fill(x, y, x + 30, y + 30, border);
            g.fill(x + 1, y + 1, x + 29, y + 29, selected ? 0xff21534d : hover ? 0xff4b5a63 : 0xff303841);
            drawBot(g, model, x + 2, y + 2, 26);
            if (selected) g.fill(x + 6, y + 27, x + 24, y + 29, AQUA);
            if (!active) {
                g.fill(x + 20, y + 21, x + 28, y + 27, AMBER);
                g.fill(x + 21, y + 17, x + 27, y + 22, AMBER);
                g.fill(x + 22, y + 18, x + 26, y + 21, 0xff303841);
                g.fill(x + 23, y + 23, x + 25, y + 25, 0xff664824);
            }
        }
    }

    private void paintPanel(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        panel(g, "inner_screen", x + 8, y + 8, 233, 72);
        var preview = swatches[menu.skin().ordinal()];
        for (var swatch : swatches) {
            if (swatch.isFocused()) preview = swatch;
        }
        for (var swatch : swatches) {
            if (mx >= swatch.getX() && my >= swatch.getY() && mx < swatch.getX() + 30 && my < swatch.getY() + 30)
                preview = swatch;
        }
        drawBot(g, preview.model, x + 14, y + 13, 62);
        g.text(font, "Robit paint", x + 82, y + 20, AQUA, false);
        g.text(font, preview.getMessage(), x + 82, y + 37, 0xffffffff, false);
        boolean selected = preview.skin == menu.skin();
        g.text(font, !preview.active ? "Locked" : selected ? "Equipped" : "Select to equip",
                x + 82, y + 54, !preview.active ? AMBER : 0xffb1c6ca, false);
        if (!menu.unlocked(RobitSkin.ALLAY)) {
            caption(g, x + 124, y + 169, "To unlock the Allay Costume,");
            caption(g, x + 124, y + 181, "have an Allay bring you an item.");
        } else {
            caption(g, x + 124, y + 175, "Robit keeps its paint when packed.");
        }
    }

    private void caption(GuiGraphicsExtractor g, int center, int y, String text) {
        g.text(font, text, center - font.width(text) / 2, y, INK, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        if (menu.painting()) return;
        String power = String.format(Locale.ROOT, "%,d JE", menu.energy());
        int px = 166 - font.width(power);
        g.text(font, font.plainSubstrByWidth(title.getString(), px - 44), 38, 16, AQUA, false);
        g.text(font, power, px, 16, menu.energy() == 0 ? AMBER : 0xfff1f9fa, false);
        g.text(font, Component.translatable("container.inventory"), 10, 107, INK, false);
        String status = menu.docked() ? "Docked" : menu.following() ? "Following" : "Waiting";
        if (menu.collecting()) status += " + pickup";
        g.text(font, status, 171 - font.width(status), 107, INK, false);
        String caption = menu.progress() == 0 ? "Smelt" : "Smelt " + menu.progress() * 100 / RobitMenu.SMELT_TICKS + "%";
        g.text(font, caption, 210 - font.width(caption) / 2, 115, INK, false);
    }
}
