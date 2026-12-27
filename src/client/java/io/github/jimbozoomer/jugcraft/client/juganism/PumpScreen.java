package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.PumpEntity;
import io.github.jimbozoomer.jugcraft.juganism.PumpMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.FluidWorkshopMenu.WIDTH;

/** The gauges match the pipes when looking at the front of the block. */
public final class PumpScreen extends GaugeScreen<PumpMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef;

    private static final int[] CENTERS = {24};
    @Override int gaugeTop() { return 26; }
    @Override int[] gaugeCenters() { return CENTERS; }

    public PumpScreen(PumpMenu menu, Inventory player, Component title) {
        super(menu, player, title, WIDTH + 58, PumpMenu.HEIGHT);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String text = "";
        if (x >= 12 && x <= 39 && y >= 23 && y <= 96) text = menu.collector()
                ? "Unstable Dimensional Gas. Attach a Pressurized Tube underneath."
                : menu.amount() + " / 10000 mB. Connect a tank or pipe on top.";
        if (x >= 10 && x <= 172 && y >= 100 && y <= 115)
            text = String.format(java.util.Locale.ROOT, "%,d / %,d JE", menu.energy(), menu.rates().capacity(PumpEntity.CAPACITY));
        if (x >= 47 && x < 170 && y >= 22 && y < 97)
            text = menu.collector() ? "Leave the block above empty. Each cycle collects 1 mB of gas."
                    : "Place over a water or lava source. Water stays in place. A bucket of lava consumes one source.";
        if (x >= WIDTH && x < imageWidth && y >= 18 && y < 105 && !menu.getSlot(y < 60 ? 0 : 1).hasItem())
            text = y < 60 ? "Speed shortens each cycle and increases demand" : "Energy lowers the cost and increases storage";
        if (x >= WIDTH && x < imageWidth && y >= 153 && y <= 190 && !menu.filter() && !menu.collector())
            text = "Add a Filter Upgrade for 10 mB of Heavy Water per cycle. Drain ordinary water first.";
        if (menu.kind() == 3 && x >= 12 && x < 40 && y > 23 && y < 96) text = "Heavy Water   " + text;
        if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, WIDTH, imageHeight);
        panel(g, "inner_screen", x + 7, y + 116, WIDTH - 14, 16);
        panel(g, "base", x + WIDTH, y, 58, 194);
        panel(g, "inner_screen", x + WIDTH + 5, y + 105, 48, 46);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            if (!s.isActive()) continue;
            slot(g, "normal", x + s.x, y + s.y);
            if (i < 3 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        panel(g, "inner_screen", x + 14, y + 24, 20, 62);
        panel(g, "inner_screen", x + 44, y + 23, 126, 74);
        if (menu.amount() > 0) {
            int height = Math.clamp(58 * menu.amount() / PumpEntity.TANK_MB, 1, 58);
            g.fill(x + 16, y + 84 - height, x + 32, y + 84, menu.kind() == 4 ? 0xff9d6cdf : menu.kind() == 2 ? 0xffee7b19 : menu.kind() == 3 ? 0xff4d92bc : 0xff3985dc);
            g.fill(x + 17, y + 84 - height, x + 19, y + 84, 0x55ffffff);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, texture("gauge/standard"), x + 16, y + 26, 0, 0, 16, 58, 16, 58);
        int power = Math.clamp(menu.energy() * 152 / menu.rates().capacity(PumpEntity.CAPACITY), 0, 152);
        g.fill(x + 14, y + 105, x + 168, y + 111, 0xff212727);
        if (power > 0) g.fill(x + 15, y + 106, x + 15 + power, y + 110, MINT);
        int progress = Math.clamp(menu.progress() * 108 / menu.rates().ticks(PumpEntity.TICKS), 0, 108);
        g.fill(x + 53, y + 62, x + 161, y + 66, 0xff344547);
        if (progress > 0) g.fill(x + 53, y + 62, x + 53 + progress, y + 66, 0xff6ec6ee);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 91, 8, menu.collector() ? "Ambient Gas Collector" : "Electric Pump", INK);
        center(g, 24, 89, switch (menu.kind()) { case 1 -> "Water"; case 2 -> "Lava"; case 3 -> "Heavy"; case 4 -> "Gas"; default -> "Empty"; }, INK);
        var rates = menu.rates();
        int cost = rates.usage(PumpEntity.POWER);
        int time = rates.ticks(PumpEntity.TICKS);
        String state = switch (menu.status()) {
            case NO_SOURCE -> menu.collector() ? "Clear space above" : "Check source below";
            case NO_POWER -> "Needs power";
            case MISMATCH -> "Drain tank first";
            case FULL -> "Tank full";
            case PROTECTED -> "Source protected";
            case DISABLED -> "Disabled";
            case PAUSED -> "Redstone pause";
            case RUNNING -> menu.collector() ? "Collecting gas" : menu.lava() ? "Drawing lava" : menu.filter() ? "Filtering water" : "Drawing water";
        };
        boolean running = menu.status() == PumpEntity.Status.RUNNING;
        g.text(font, menu.collector() ? "Outlet below" : "Outlet above", 53, 30, MINT, false);
        g.text(font, menu.amount() + " / 10000 mB", 53, 44, BRIGHT, false);
        g.text(font, "Cycle", 53, 76, 0xffb4c8d2, false);
        var cycle = menu.progress() + " / " + time + " t";
        g.text(font, cycle, 161 - font.width(cycle), 76, BRIGHT, false);
        g.text(font, state, 12, 120, running ? MINT : 0xffffce6e, false);
        var power = (running ? cost : 0) + " JE/t";
        g.text(font, power, WIDTH - 12 - font.width(power), 120, BRIGHT, false);
        g.text(font, playerInventoryTitle, 10, 134, INK, false);
        int x = WIDTH + 29;
        center(g, x, 7, "Upgrades", INK);
        center(g, x, 24, "Speed", INK);
        center(g, x, 68, "Energy", INK);
        center(g, x, 111, time + " t", MINT);
        center(g, x, 125, Integer.toString(cost), BRIGHT);
        center(g, x, 137, "JE/t", 0xffb4c8d2);
        if (menu.collector()) {
            center(g, x, 158, "Output", INK);
            center(g, x, 172, "1 mB", INK);
        } else center(g, x, 156, "Filter", INK);
    }
}
