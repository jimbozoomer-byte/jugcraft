package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock.Step;
import io.github.jimbozoomer.jugcraft.juganism.SlurryEntity.Status;
import io.github.jimbozoomer.jugcraft.juganism.SlurryMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;
import static io.github.jimbozoomer.jugcraft.juganism.SlurryMenu.FACTORY_WIDTH;

public final class ProcessFactoryScreen extends GaugeScreen<SlurryMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef, GOLD = 0xffffda89;
    private static final int W = FACTORY_WIDTH;
    private final Step step;
    private final int[] ports;
    private Button sort;

    public ProcessFactoryScreen(SlurryMenu menu, Inventory player, Component title) {
        super(menu, player, title, W + 58, SlurryMenu.HEIGHT);
        step = menu.machine.step;
        ports = switch (step) {
            case REACTING, WASHING -> new int[]{18, 240, 40};
            default -> step.hasGasOutput() ? new int[]{18, 240} : new int[]{18};
        };
    }
    @Override int firstGauge() { return step.hasGasInput() ? 0 : 1; }
    @Override int[] gaugeCenters() { return ports; }
    @Override protected void init() {
        super.init();
        if (step.takesItems())
            sort = addRenderableWidget(Button.builder(Component.empty(), b -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SlurryMenu.SORT);
            }).bounds(leftPos + W + 4, topPos + 111, 50, 18).build());
    }

    @Override public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        if (step == Step.DISSOLVING && (click.button() == 0 || click.button() == 1)
                && Math.abs(click.x() - leftPos - ports[0]) < 9 && click.y() - topPos >= gaugeTop()
                && click.y() - topPos < gaugeTop() + 58 && Infusion.acidValue(menu.getCarried()) > 0
                && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    click.button() == 0 ? SlurryMenu.ADD_SULFUR : SlurryMenu.ADD_ONE_SULFUR);
            return true;
        }
        return super.mouseClicked(click, twice);
    }

    private static String fmt(int value) { return String.format(Locale.ROOT, "%,d", value); }
    private String describe(Status status) {
        return switch (status) {
            case EMPTY -> "Add material";
            case FEED -> switch (step) {
                case PAINTING -> "Needs pigment";
                case DISSOLVING -> "Needs acid gas";
                case REACTING -> "Needs gas";
                default -> "Needs slurry";
            };
            case MORE -> "Add more items";
            case WATER -> step == Step.REACTING ? "Check liquid" : "Needs water";
            case DRAIN -> step == Step.CRYSTALLIZING || step.hasResultSlot() ? "Check outputs" : "Drain outlet";
            case NO_POWER -> "Needs power";
            case RUNNING -> "Running";
            case DISABLED -> "Disabled";
            case INVALID -> "Check inputs";
        };
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (sort != null) sort.setMessage(Component.literal(menu.autoSort() ? "Split on" : "Split off"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String tip = "";
        if (y >= 23 && y < 92) for (int i = firstGauge(); i < ports.length; i++) {
            if (Math.abs(x - ports[i]) > 9) continue;
            var fluid = menu.fluid(i);
            String face = i == 0 ? "Left input" : i == 1 ? "Right output" : "Rear input";
            String label = fluid == Fluids.EMPTY ? "Empty" :
                    Component.translatable(BuiltInRegistries.FLUID.getKey(fluid).toLanguageKey("block")).getString();
            tip = face + "   " + label + "\n" + fmt(menu.amount(i)) + " / " + fmt(menu.machine.tankSize(i)) + " mB";
            if (i == 0 && step == Step.DISSOLVING) tip += "\nClick with sulfur to add acid.";
        }
        if (y >= 42 && y < 69) for (int i = 0; i < menu.machine.lanes; i++)
            if (Math.abs(x - menu.laneCenter(i)) < 9) {
                tip = "Lane " + (i + 1) + "   " + describe(menu.status(i));
                if (step != Step.WASHING) tip += "   " + menu.progress(i) / 10 + "%";
            }
        if (y >= 101 && y <= 114 && x >= 12 && x < W - 12)
            tip = fmt(menu.energy()) + " / " + fmt(menu.capacity()) + " JE";
        if (sort != null && sort.isHovered()) tip = "Divide full recipe batches across empty lanes.";
        if (!tip.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, W, imageHeight);
        panel(g, "base", x + W, y, 58, step.takesItems() ? 137 : 108);
        panel(g, "inner_screen", x + 8, y + 116, W - 16, 17);
        for (var s : menu.slots) {
            slot(g, s.index >= 2 && s.index < menu.machine.slots() ? (s.y == 25 ? "input" : "output") : "normal",
                    x + s.x, y + s.y);
            if (s.index < 2 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        for (int i = firstGauge(); i < ports.length; i++)
            GasProcessScreen.gauge(g, x + ports[i], y, menu.amount(i), menu.machine.tankSize(i), menu.fluid(i));
        for (int i = 0; i < menu.machine.lanes; i++) {
            int cx = x + menu.laneCenter(i);
            int progress = step == Step.WASHING && menu.status(i) == Status.RUNNING ? 1000 : menu.progress(i);
            arrow(g, cx, y, progress, menu.status(i) == Status.RUNNING);
        }
        power(g, x, y, W, menu.energy(), menu.capacity());
    }

    static void arrow(GuiGraphicsExtractor g, int cx, int y, int progress, boolean running) {
        int color = running ? MINT : GOLD;
        g.fill(cx - 3, y + 44, cx + 3, y + 61, 0xff31383c);
        g.fill(cx - 2, y + 45, cx + 2, y + 45 + progress * 15 / 1000, color);
        for (int j = 0; j < 4; j++)
            g.fill(cx - 4 + j, y + 61 + j, cx + 4 - j, y + 62 + j, progress > 900 ? color : 0xff31383c);
    }

    static void power(GuiGraphicsExtractor g, int x, int y, int width, int stored, int capacity) {
        g.fill(x + 11, y + 105, x + width - 11, y + 111, 0xff212727);
        g.fill(x + 12, y + 106, x + 12 + Math.clamp(stored * (width - 24L) / capacity, 0, width - 24), y + 110, MINT);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String label) {
        g.text(font, label, x - font.width(label) / 2, y, INK, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, W / 2, 8, title.getString());
        center(g, W + 29, 8, "Upgrades");
        center(g, W + 29, 24, "Speed");
        center(g, W + 29, 68, "Energy");
        for (int i = firstGauge(); i < ports.length; i++)
            center(g, ports[i], 91, i == 0 ? "In" : i == 1 ? "Out" : "Liq");
        if (!step.takesItems()) center(g, W / 2, 29, step == Step.WASHING ? "Dirty slurry + water" : "Clean slurry");
        if (!step.hasResultSlot() && step != Step.CRYSTALLIZING)
            center(g, W / 2, 74, step == Step.WASHING ? "Clean slurry" : "Collect from right outlet");
        String line = menu.running() + "/" + menu.machine.lanes + " lanes   " + describe(menu.status());
        g.text(font, line, 14, 121, menu.running() > 0 ? MINT : GOLD, false);
        String draw = fmt(menu.draw()) + " JE/t";
        g.text(font, draw, W - 14 - font.width(draw), 121, BRIGHT, false);
        g.text(font, playerInventoryTitle, 49, 135, INK, false);
    }
}
