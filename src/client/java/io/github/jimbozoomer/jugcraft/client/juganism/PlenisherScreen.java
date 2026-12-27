package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.PlenisherEntity;
import io.github.jimbozoomer.jugcraft.juganism.PlenisherMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.FluidWorkshopMenu.WIDTH;

/** The gauges match the pipes when looking at the front of the block. */
public final class PlenisherScreen extends GaugeScreen<PlenisherMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef;

    private static final int[] CENTERS = {24};
    @Override int gaugeTop() { return 26; }
    @Override int[] gaugeCenters() { return CENTERS; }

    public PlenisherScreen(PlenisherMenu menu, Inventory player, Component title) {
        super(menu, player, title, WIDTH + 58, PlenisherMenu.HEIGHT);
    }

    @Override protected void init() {
        super.init();
        var button = addRenderableWidget(net.minecraft.client.gui.components.Button.builder(
                Component.literal("Rescan"), b -> {
                    if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                }).bounds(leftPos + WIDTH + 4, topPos + 156, 50, 19).build());
        button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.literal("Start again below this machine. This resets progress and the source count.")));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String text = "";
        if (x >= 12 && x <= 39 && y >= 23 && y <= 96) text = menu.amount() + " / 10000 mB. Feed water or lava from above or behind.";
        if (x >= 10 && x <= 172 && y >= 100 && y <= 115)
            text = String.format(java.util.Locale.ROOT, "%,d / %,d JE", menu.energy(), menu.rates().capacity(PlenisherEntity.CAPACITY));
        if (x >= 47 && x < 170 && y >= 22 && y < 97)
            text = "Place above a sealed basin. One bucket creates one source. Work spreads down and sideways.";
        if (x >= WIDTH && x < imageWidth && y >= 18 && y < 105 && !menu.getSlot(y < 60 ? 0 : 1).hasItem())
            text = y < 60 ? "Speed shortens each cycle and increases demand" : "Energy lowers the cost and increases storage";
        if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, WIDTH, imageHeight);
        panel(g, "inner_screen", x + 7, y + 116, WIDTH - 14, 16);
        panel(g, "base", x + WIDTH, y, 58, 180);
        panel(g, "inner_screen", x + WIDTH + 5, y + 105, 48, 46);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            slot(g, "normal", x + s.x, y + s.y);
            if (i < 2 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        panel(g, "inner_screen", x + 14, y + 24, 20, 62);
        panel(g, "inner_screen", x + 44, y + 23, 126, 74);
        if (menu.amount() > 0) {
            int height = Math.clamp(58 * menu.amount() / PlenisherEntity.TANK_MB, 1, 58);
            g.fill(x + 16, y + 84 - height, x + 32, y + 84, menu.kind() == 2 ? 0xffee7b19 : 0xff3985dc);
            g.fill(x + 17, y + 84 - height, x + 19, y + 84, 0x55ffffff);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, texture("gauge/standard"), x + 16, y + 26, 0, 0, 16, 58, 16, 58);
        int power = Math.clamp(menu.energy() * 152 / menu.rates().capacity(PlenisherEntity.CAPACITY), 0, 152);
        g.fill(x + 14, y + 105, x + 168, y + 111, 0xff212727);
        if (power > 0) g.fill(x + 15, y + 106, x + 15 + power, y + 110, MINT);
        int progress = Math.clamp(menu.progress() * 108 / 1000, 0, 108);
        g.fill(x + 53, y + 62, x + 161, y + 66, 0xff344547);
        if (progress > 0) g.fill(x + 53, y + 62, x + 53 + progress, y + 66, 0xff6ec6ee);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 91, 8, "Fluidic Plenisher", INK);
        center(g, 24, 89, switch (menu.kind()) { case 1 -> "Water"; case 2 -> "Lava"; default -> "Empty"; }, INK);
        var rates = menu.rates();
        int cost = rates.usage(PlenisherEntity.POWER);
        int time = rates.ticks(PlenisherEntity.TICKS);
        String state = switch (menu.status()) {
            case EMPTY -> "Add a bucket";
            case POWER -> "Needs power";
            case PROTECTED -> "Area protected";
            case DISABLED -> "Disabled";
            case PAUSED -> "Redstone pause";
            case RUNNING -> "Filling basin";
            case SEARCHING -> "Scanning";
            case LIMIT -> "Scan limit";
            case EVAPORATES -> "Water evaporates";
            case UNLOADED -> "Chunk unloaded";
            case DONE -> "Scan complete";
        };
        boolean running = menu.status() == PlenisherEntity.Status.RUNNING;
        g.text(font, "Intake above or rear", 53, 30, MINT, false);
        g.text(font, menu.amount() + " / 10000 mB", 53, 44, BRIGHT, false);
        g.text(font, "Sources", 53, 76, 0xffb4c8d2, false);
        var cycle = Integer.toString(menu.filled());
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
    }
}
