package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.LiquifierEntity;
import io.github.jimbozoomer.jugcraft.juganism.LiquifierMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import static io.github.jimbozoomer.jugcraft.juganism.SlurryMenu.FACTORY_WIDTH;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.FluidWorkshopMenu.WIDTH;

/** The gauges match the pipes when looking at the front of the block. */
public final class LiquifierScreen extends GaugeScreen<LiquifierMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef;

    private static final int[] CENTERS = {24};
    private final boolean factory;
    private final int w;
    private Button sort;
    @Override int gaugeTop() { return 26; }
    @Override int[] gaugeCenters() { return CENTERS; }

    public LiquifierScreen(LiquifierMenu menu, Inventory player, Component title) {
        super(menu, player, title, (menu.machine.tier > 0 ? FACTORY_WIDTH : WIDTH) + 58, LiquifierMenu.HEIGHT);
        factory = menu.machine.tier > 0;
        w = imageWidth - 58;
    }

    @Override protected void init() {
        super.init();
        if (factory) {
            sort = addRenderableWidget(Button.builder(Component.empty(), b -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, LiquifierMenu.SORT);
            }).bounds(leftPos + w + 4, topPos + 111, 50, 18).build());
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (factory) sort.setMessage(Component.literal(menu.autoSort() ? "Split on" : "Split off"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String text = "";
        if (x >= 12 && x <= 39 && y >= 23 && y <= 96)
            text = menu.amount() + " / " + menu.machine.tankSize() + " mB of paste. Connect a pipe at the back.";
        if (x >= 10 && x <= w - 10 && y >= 100 && y <= 115)
            text = String.format(java.util.Locale.ROOT, "%,d / %,d JE", menu.energy(), menu.rates().capacity(menu.machine.capacity()));
        if (!factory && x >= 47 && x < 170 && y >= 22 && y < 39)
            text = x < 87 ? "Feed ordinary food from above" : x < 132 ? "Collect bowls and bottles below" : "Fill a Canteen or a helmet fitted with Nutritional Injection";
        if (!factory && x >= 47 && x < 170 && y >= 70 && y <= 94)
            text = "Each hunger point gives 50 mB. Food effects do not carry over.";
        if (factory && x >= 221 && x < 253 && y >= 22 && y < 45)
            text = "Fill a Canteen or a helmet fitted with Nutritional Injection";
        if (factory && y >= 43 && y < 68)
            for (int i = 0; i < menu.machine.lanes; i++) if (Math.abs(x - menu.laneCenter(i)) < 9)
                text = "Lane " + (i + 1) + "   " + describe(menu.status(i)) + "   " + menu.progress(i) / 10 + "%";
        if (factory && sort.isHovered()) text = "Divide food stacks across empty lanes.";
        if (x >= w && x < imageWidth && y >= 18 && y < 105 && !menu.getSlot(y < 60 ? 0 : 1).hasItem())
            text = y < 60 ? "Speed shortens each cycle and increases demand" : "Energy lowers the cost and increases storage";
        if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, w, imageHeight);
        panel(g, "inner_screen", x + 7, y + 116, w - 14, 16);
        panel(g, "base", x + w, y, 58, factory ? 137 : 156);
        if (!factory) {
            panel(g, "inner_screen", x + w + 5, y + 105, 48, 46);
            panel(g, "inner_screen", x + 44, y + 23, 126, 74);
        }
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            String kind = factory && i >= 2 && i < menu.machine.slots() && i != 4
                    ? (s.y == 25 ? "input" : "output") : "normal";
            slot(g, kind, x + s.x, y + s.y);
            if (i < 2 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        panel(g, "inner_screen", x + 14, y + 24, 20, 62);
        if (menu.amount() > 0) {
            int height = Math.clamp(58 * menu.amount() / menu.machine.tankSize(), 1, 58);
            g.fill(x + 16, y + 84 - height, x + 32, y + 84, 0xffe8ac6e);
            g.fill(x + 17, y + 84 - height, x + 19, y + 84, 0x55ffffff);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, texture("gauge/standard"), x + 16, y + 26, 0, 0, 16, 58, 16, 58);
        ProcessFactoryScreen.power(g, x, y, w, menu.energy(), menu.rates().capacity(menu.machine.capacity()));
        if (factory) {
            for (int i = 0; i < menu.machine.lanes; i++)
                ProcessFactoryScreen.arrow(g, x + menu.laneCenter(i), y, menu.progress(i),
                        menu.status(i) == LiquifierEntity.Status.RUNNING);
            return;
        }
        int progress = Math.clamp(menu.progress() * 108 / 1000, 0, 108);
        g.fill(x + 53, y + 62, x + 161, y + 66, 0xff344547);
        if (progress > 0) g.fill(x + 53, y + 62, x + 53 + progress, y + 66, 0xff6ec6ee);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    private static String describe(LiquifierEntity.Status status) {
        return switch (status) {
            case FOOD -> "Insert food";
            case POWER -> "Needs power";
            case RETURN_FULL -> "Clear returns";
            case TANK_FULL -> "Drain paste";
            case DISABLED -> "Disabled";
            case PAUSED -> "Redstone pause";
            case RUNNING -> "Blending";
        };
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, w / 2, 8, title.getString(), INK);
        center(g, 24, 89, "Paste", INK);
        var rates = menu.rates();
        int cost = rates.usage(LiquifierEntity.POWER);
        int time = rates.ticks(LiquifierEntity.TICKS);
        boolean running = menu.status() == LiquifierEntity.Status.RUNNING;
        String state = describe(menu.status());
        if (factory) {
            state = menu.running() + "/" + menu.machine.lanes + " lanes   " + state;
            center(g, 238, 31, "Fill", INK);
            center(g, w / 2, 91, "Returns below     Paste at back", INK);
        } else {
            center(g, 61, 28, "Food", BRIGHT);
            center(g, 108, 28, "Return", BRIGHT);
            center(g, 152, 28, "Fill", BRIGHT);
            int amount = LiquifierEntity.yieldMb(menu.getSlot(2).getItem());
            center(g, 107, 70, amount == 0 ? "50 mB per point" : "+" + amount + " mB per item", MINT);
            center(g, 107, 83, menu.amount() + " / 10000 mB", BRIGHT);
        }
        g.text(font, state, 12, 120, running ? MINT : 0xffffce6e, false);
        var power = (menu.running() * cost) + " JE/t";
        g.text(font, power, w - 12 - font.width(power), 120, BRIGHT, false);
        g.text(font, playerInventoryTitle, (w - 160) / 2, 134, INK, false);
        int x = w + 29;
        center(g, x, 7, "Upgrades", INK);
        center(g, x, 24, "Speed", INK);
        center(g, x, 68, "Energy", INK);
        if (factory) return;
        center(g, x, 111, time + " t", MINT);
        center(g, x, 125, Integer.toString(cost), BRIGHT);
        center(g, x, 137, "JE/t", 0xffb4c8d2);
    }
}
