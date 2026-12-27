package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.SlurryEntity;
import io.github.jimbozoomer.jugcraft.juganism.SlurryMenu;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock.Step;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopUpgrades;
import io.github.jimbozoomer.jugcraft.juganism.SeparatorEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.SlurryMenu.WIDTH;

/** The gauges match the pipes when looking at the front of the block. */
public final class SlurryScreen extends GaugeScreen<SlurryMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef;
    private final Step step;
    private final int[] ports;

    @Override int firstGauge() { return step.hasGasInput() ? 0 : 1; }
    @Override int[] gaugeCenters() { return ports; }

    public SlurryScreen(SlurryMenu menu, Inventory player, Component title) {
        super(menu, player, title, WIDTH + 58, SlurryMenu.HEIGHT);
        step = menu.machine.step;
        ports = switch (step) {
            case EXTRACTING, OXIDIZING, DISSOLVING -> new int[]{32, 150};
            case WASHING, REACTING, REPLICATE_LIQUID, REPLICATE_GAS -> new int[]{32, 150, 91};
            case PAINTING, NUCLEOSYNTHESIZING, CRYSTALLIZING -> new int[]{32};
        };
    }

    private String label(int i) {
        if (step.replicating()) return i == 0 ? "UU" : i == 1 ? "Copy" : "Sample";
        if (step == Step.NUCLEOSYNTHESIZING) return "Gas in";
        if (step == Step.EXTRACTING || step == Step.PAINTING) {
            var name = GasProcessScreen.label(menu.fluid(i));
            return name.isEmpty() ? "Pigment" : name;
        }
        if (step == Step.OXIDIZING) return "Gas out";
        if (step == Step.CRYSTALLIZING) return "Gas in";
        if (step == Step.REACTING) return i == 2 ? "Liquid" : i == 0 ? "Gas in" : "Gas out";
        if (i == 2) return "Water";
        if (i == 0 && step == Step.DISSOLVING) return "Acid gas";
        return step == Step.WASHING && i == 0 || step == Step.DISSOLVING ? "Dirty" : "Clean";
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

    private String tip(int i) {
        var fluid = menu.fluid(i);
        String name = fluid == Fluids.EMPTY ? "" :
                Component.translatable(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid)
                        .toLanguageKey("block")).getString() + "\n";
        if (step.replicating()) return name + switch (i) {
            case 0 -> "Pipe UU-Matter gas into the left side with a Pressurized Tube.";
            case 1 -> step == Step.REPLICATE_LIQUID ? "Pull copies from the right with a Mechanical Pipe."
                    : "Pull copies from the right with a Pressurized Tube.";
            default -> step == Step.REPLICATE_LIQUID ? "Keep a bucket of water or lava at the back. The sample stays here."
                    : "Keep 1 mB of fissile fuel or antimatter at the back. The sample stays here.";
        };
        return name + switch (i) {
            case 0 -> step == Step.DISSOLVING && io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("sulfur")
                    ? "Tube in or click with Sulfur Dust. Right-click for one."
                    : "Left input via Pressurized Tube";
            case 1 -> "Pull from the right via Pressurized Tube";
            default -> step == Step.REACTING ? "Feed water, liquid ethene or liquid D-T fuel through a Mechanical Pipe at the back."
                    : "Water from above or behind via Mechanical Pipe";
        };
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String text = "";
        if (x >= WIDTH && x < imageWidth && y >= 18 && y < 105 && !menu.getSlot(y < 60 ? 0 : 1).hasItem())
            text = step != Step.WASHING ? (y < 60 ? "Shorter cycles at a higher JE cost" : "Reduce JE use and increase storage")
                    : y < 60 ? "Each Speed Upgrade doubles the maximum batches per tick"
                    : "Energy Upgrades expand storage. Each batch costs " + step.cost + " JE.";
        if (y >= 17 && y <= 97) for (int i = step.hasGasInput() ? 0 : 1; i < ports.length; i++) {
            if (Math.abs(x - ports[i]) <= (step == Step.REACTING ? 17 : 24)) text = tip(i);
        }
        if (y >= 101 && y <= 114 && x >= 12 && x < WIDTH - 12)
            text = String.format(java.util.Locale.ROOT, "%,d / %,d JE", menu.stored(), menu.storageLimit());
        if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, WIDTH, imageHeight);
        panel(g, "inner_screen", x + 7, y + 116, WIDTH - 14, 16);
        panel(g, "base", x + WIDTH, y, 58, 158);
        panel(g, "inner_screen", x + WIDTH + 5, y + 105, 48, 46);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            slot(g, "normal", x + s.x, y + s.y);
            if (i < 2 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        for (int i = step.hasGasInput() ? 0 : 1; i < ports.length; i++) {
            GasProcessScreen.gauge(g, x + ports[i], y, menu.amount(i), step.tankSize(i), menu.fluid(i));
        }
        int power = Math.clamp(menu.stored() * 152L / menu.storageLimit(), 0, 152);
        g.fill(x + 14, y + 105, x + 168, y + 111, 0xff212727);
        if (power > 0) g.fill(x + 15, y + 106, x + 15 + power, y + 110, MINT);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 91, 6, switch (step) {
            case OXIDIZING -> "Chemical Oxidizer";
            case EXTRACTING -> "Pigment Extractor";
            case PAINTING -> "Painting Machine";
            case NUCLEOSYNTHESIZING -> menu.machine.bulkSynthesis() ? "Large Nucleosynthesizer" : "Antiprotonic Nucleosynthesizer";
            case DISSOLVING -> "Chemical Dissolution Chamber";
            case REPLICATE_LIQUID -> "Fluid Replicator";
            case REPLICATE_GAS -> "Chemical Replicator";
            case WASHING -> "Chemical Washer";
            case CRYSTALLIZING -> "Chemical Crystallizer";
            case REACTING -> "Pressurized Reaction Chamber";
        }, INK);
        for (int i = step.hasGasInput() ? 0 : 1; i < ports.length; i++) {
            center(g, ports[i], 17, label(i), INK);
            center(g, ports[i], 89, menu.amount(i) + " mB", INK);
        }
        boolean running = menu.status() == SlurryEntity.Status.RUNNING;
        int tint = running ? 0xff187458 : 0xff65676a;
        if (step == Step.DISSOLVING || step == Step.WASHING || step.replicating() || step.itemConversion()) SeparatorScreen.arrow(g, 61, 56, 1, tint);
        if (menu.machine.bulkSynthesis())
            center(g, 91, 91, menu.batch() > 0 ? "Batch of " + menu.batch() : "Up to 64", INK);
        if (step == Step.REACTING) {
            center(g, 61, 31, "In", INK);
            center(g, 120, 31, "Out", INK);
            center(g, 120, 74, menu.progress() / 10 + "%", INK);
            g.fill(50, 75, 72, 80, 0xff212727);
            g.fill(51, 76, 51 + 20 * menu.progress() / 1000, 79, MINT);
        } else {
            SeparatorScreen.arrow(g, !step.hasGasInput() || step == Step.CRYSTALLIZING ? 91 : 121, 56, 1, tint);
        }
        if (step.replicating()) {
            center(g, 121, 73, menu.progress() / 10 + "%", INK);
        } else if (step != Step.WASHING && step != Step.REACTING) {
            int slot = menu.getSlot(2).x + 8;
            center(g, slot, 31, !step.hasGasInput() || step.itemConversion() ? "Input" : step == Step.DISSOLVING ? "Ore" : "Output", INK);
            if (step.itemConversion()) center(g, 150, 31, "Output", INK);
            center(g, 91, 76, menu.progress() / 10 + "%", INK);
            g.fill(69, 68, 113, 73, 0xff212727);
            g.fill(70, 69, 70 + 42 * menu.progress() / 1000, 72, MINT);
        }
        String status = switch (menu.status()) {
            case EMPTY -> step == Step.DISSOLVING ? "Add ore" : "Add material";
            case FEED -> step.replicating() ? "Needs UU gas" : step == Step.NUCLEOSYNTHESIZING ? "Needs antimatter" : step == Step.PAINTING ? "Needs pigment" : step == Step.REACTING ? "Needs gas" : step == Step.DISSOLVING ? "Needs acid gas" : "Needs slurry";
            case MORE -> step == Step.REACTING || menu.machine.bulkSynthesis() ? "Add more items" : "Needs 3 raw ore";
            case WATER -> step.replicating() ? "Add sample" : step == Step.REACTING ? "Check liquid" : "Needs water";
            case DRAIN -> step == Step.CRYSTALLIZING || step.hasResultSlot() ? "Clear output" : "Drain outlet";
            case NO_POWER -> "Needs power";
            case RUNNING -> switch (step) {
                case DISSOLVING -> "Dissolving";
                case OXIDIZING -> "Oxidizing";
                case REPLICATE_GAS, REPLICATE_LIQUID -> "Replicating";
                case WASHING -> "Washing";
                case CRYSTALLIZING -> "Crystallizing";
                case REACTING -> "Reacting";
                case EXTRACTING -> "Extracting";
                case PAINTING -> "Painting";
                case NUCLEOSYNTHESIZING -> "Synthesizing";
            };
            case INVALID -> "Check input";
            case DISABLED -> "Disabled";
        };
        var rates = WorkshopUpgrades.rates(menu.getSlot(0).getItem(), menu.getSlot(1).getItem());
        boolean wash = step == Step.WASHING;
        int cost = wash ? step.cost : rates.usage(menu.baseCost());
        int total = running ? cost * (wash ? menu.cycles() : menu.batch()) : 0;
        String draw = total >= 1_000_000 ? String.format(java.util.Locale.ROOT, "%.1fM JE/t", total / 1_000_000.0)
                : total + " JE/t";
        g.text(font, status, 12, 120, running ? MINT : 0xffffce6e, false);
        g.text(font, draw, WIDTH - 12 - font.width(draw), 120, BRIGHT, false);
        g.text(font, playerInventoryTitle, 10, 134, INK, false);
        int x = WIDTH + 29;
        center(g, x, 7, "Upgrades", INK);
        center(g, x, 24, "Speed", INK);
        center(g, x, 68, "Energy", INK);
        center(g, x, 111, wash ? SeparatorEntity.speed(menu.getSlot(0).getItem()) + "x" : rates.ticks(menu.ticks()) + " t", MINT);
        center(g, x, 125, cost >= 1_000_000 ? cost / 1000 + "k" : Integer.toString(cost), BRIGHT);
        center(g, x, 137, wash ? "JE/op" : menu.machine.bulkSynthesis() ? "JE/ea/t" : "JE/t", 0xffb4c8d2);
    }
}
