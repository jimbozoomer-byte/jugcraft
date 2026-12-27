package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.ScreenKit;
import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity.Status;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopMenu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Optional;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** CORE's steel frame, color-coded slots, inset display and a separate JE gauge. */
public final class WorkshopScreen extends AbstractContainerScreen<WorkshopMenu> {
    private static final int INK = 0xff303337, LABEL = 0xff414448, BRIGHT = 0xffe7f0ef;
    private static final int MINT = 0xff70edb7, AMBER = 0xffffce6e;
    private static final Map<String, Identifier> SPRITES = new HashMap<>();

    public WorkshopScreen(WorkshopMenu menu, Inventory player, Component name) {
        super(menu, player, name, menu.width(), menu.height());
    }

    private Button sort;
    private boolean lastSort;

    @Override protected void init() {
        super.init();
        if (!menu.factory()) return;
        sort = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }).bounds(leftPos + 168, topPos + 4, 49, 16).build());
        sort.setTooltip(Tooltip.create(Component.literal("Auto splits complete batches across empty lanes. Manual keeps each input in its own lane.")));
        updateSort();
    }

    private void updateSort() {
        lastSort = menu.autoSort();
        sort.setMessage(Component.literal(lastSort ? "Auto" : "Manual"));
    }

    static Identifier texture(String sprite) {
        return SPRITES.computeIfAbsent(sprite, s -> Jugcraft.id("textures/gui/juganism/" + s + ".png"));
    }

    static void panel(GuiGraphicsExtractor g, String sprite, int x, int y, int w, int h) {
        // Preserve the authored pixel corners when fitting a 256px sheet to the current GUI scale.
        int edge = 4;
        int right = 256 - edge, bw = w - edge, bh = h - edge;
        var tex = texture(sprite);
        // Larger panels (e.g. the miner) repeat only the flat interior, never a border.
        for (int dy = 0; dy < bh;) {
            int v = dy == 0 ? 0 : edge;
            int rows = Math.min(right - v, bh - dy);
            for (int dx = 0; dx < bw;) {
                int u = dx == 0 ? 0 : edge;
                int cols = Math.min(right - u, bw - dx);
                g.blit(RenderPipelines.GUI_TEXTURED, tex, x + dx, y + dy, u, v, cols, rows, 256, 256);
                if (dy == 0) g.blit(RenderPipelines.GUI_TEXTURED, tex, x + dx, y + bh, u, right, cols, edge, 256, 256);
                dx += cols;
            }
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x + bw, y + dy, right, v, edge, rows, 256, 256);
            dy += rows;
        }
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x + bw, y + bh, right, right, edge, edge, 256, 256);
    }

    static void slot(GuiGraphicsExtractor g, String name, int x, int y) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture("slot/" + name), x - 1, y - 1, 0, 0, 18, 18, 18, 18);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        if (!menu.station.generator() && mx >= leftPos + menu.panelX() && mx < leftPos + imageWidth) {
            int y = my - topPos;
            String hint = "";
            if (y >= 19 && y < 60 && !menu.getSlot(menu.workshop.speedSlot()).hasItem())
                hint = "Up to 8 Speed Upgrades. Each increases JE use.";
            if (y >= 60 && y < 103 && !menu.getSlot(menu.workshop.energySlot()).hasItem())
                hint = "Up to 8 Energy Upgrades. Save JE and increase storage.";
            if (y >= 105 && y < 151)
                hint = "One lane uses " + menu.usage() + " JE/t while working.";
            if (menu.station.usesChemicalUpgrades() && y >= 154 && y < 195
                    && !menu.getSlot(menu.workshop.chemicalSlot()).hasItem())
                hint = "Chemical use " + menu.chemicalPercent() + "% of base. Fit up to 8 Chemical Upgrades.";
            if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
            return;
        }
        if (overPower(mx - leftPos, my - topPos)) {
            powerHint(g, mx, my);
            return;
        }
        String help = menu.factory() ? factoryHint(mx - leftPos, my - topPos) : hint(mx - leftPos, my - topPos);
        if (!help.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(help), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, menu.panelX(), imageHeight);
        if (!menu.station.generator()) {
            int px = x + menu.panelX();
            panel(g, "base", px, y, WorkshopMenu.UPGRADE_WIDTH, menu.station.usesChemicalUpgrades() ? 200 : 158);
            panel(g, "inner_screen", px + 5, y + 105, 48, 46);
            for (int i = menu.workshop.speedSlot(); i < menu.workshop.slots; i++) {
                var s = menu.getSlot(i);
                slot(g, "normal", x + s.x, y + s.y);
                if (!s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
            }
        }
        if (menu.factory()) {
            factoryBackground(g, x, y);
            return;
        }
        panel(g, "inner_screen", x + 7, y + 19, 162, 17);
        panel(g, "inner_screen", x + 7, y + 79, 162, 26);
        slot(g, menu.station.generator() ? "power" : "input", x + menu.inputX(), y + WorkshopMenu.SLOT_Y);
        slot(g, "output", x + menu.outputX(), y + WorkshopMenu.SLOT_Y);
        if (menu.station.twoOutputs()) slot(g, "output", x + menu.outputX() + 20, y + WorkshopMenu.SLOT_Y);
        if (menu.station.usesFeed()) slot(g, "extra", x + menu.feedX(), y + menu.feedY());
        if (menu.station == Station.PRESSER) slot(g, "extra", x + menu.thirdX(), y + menu.thirdY());
        for (int i = menu.workshop.slots; i < menu.slots.size(); i++) {
            var s = menu.slots.get(i);
            slot(g, "normal", x + s.x, y + s.y);
        }
        int px = x + (menu.station.usesFeed() ? 80 : 69);
        int bar = Math.clamp(menu.station.generator() ? menu.fuelBar() : progress(32, menu.progress(), menu.ticks()), 0, 32);
        g.blit(RenderPipelines.GUI_TEXTURED, texture("progress/right"), px, y + 50, 0, 0, 32, 8, 32, 24);
        if (bar > 0) g.blit(RenderPipelines.GUI_TEXTURED, texture("progress/right"), px, y + 50,
                0, 8, bar, 8, 32, 24);
        g.fill(x + 153, y + 40, x + 161, y + 74, 0xff44484c);
        g.fill(x + 154, y + 41, x + 160, y + 73, 0xff1c2425);
        int power = Math.clamp(32L * menu.energy() / menu.capacity(), 0, 32);
        if (power > 0) g.blit(RenderPipelines.GUI_TEXTURED, texture("bar/vertical_power"), x + 155,
                y + 73 - power, 0, 52 - power, 4, power, 4, 52);
    }

    // The two properties can arrive in separate packets as a recipe changes.
    private static int progress(int scale, int elapsed, int ticks) {
        return ticks <= 0 ? 0 : Math.clamp((long)scale * elapsed / ticks, 0, scale);
    }

    private void center(GuiGraphicsExtractor g, int cx, int y, String text) {
        g.text(font, text, cx - font.width(text) / 2, y, LABEL, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        if (!menu.station.generator()) {
            int cx = menu.panelX() + 29;
            center(g, cx, 7, "Upgrades");
            center(g, cx, 24, "Speed");
            center(g, cx, 68, "Energy");
            if (menu.station.usesChemicalUpgrades()) {
                center(g, cx, 153, "Chemical");
                String percent = menu.chemicalPercent() + "%";
                g.text(font, percent, cx - font.width(percent) / 2, 163, INK, false);
            }
            String rate = menu.usage() + " JE/t";
            boolean split = font.width(rate) > 44;
            if (split) rate = menu.usage() >= 1_000_000 ? menu.usage() / 1000 + "k" : Integer.toString(menu.usage());
            String caption = split ? "JE/t" : "per lane";
            String speed = String.format(Locale.ROOT, "%.1fx", 200.0 / menu.rates().ticks(200));
            g.text(font, speed, cx - font.width(speed) / 2, 111, MINT, false);
            g.text(font, rate, cx - font.width(rate) / 2, 125, BRIGHT, false);
            g.text(font, caption, cx - font.width(caption) / 2, 137, 0xffb4c8d2, false);
        }
        if (menu.factory()) {
            factoryLabels(g);
            return;
        }
        g.text(font, ScreenKit.fit(font, title.getString(), 158), 9, 7, INK, false);
        boolean running = menu.status() == Status.RUNNING;
        int signal = running ? MINT : menu.status() == Status.IDLE ? BRIGHT : AMBER;
        String percent = menu.ticks() > 0 ? progress(100, menu.progress(), menu.ticks()) + "%" : "";
        g.text(font, ScreenKit.fit(font, status(), 148 - font.width(percent)), 12, 24, signal, false);
        g.text(font, percent, 164 - font.width(percent), 24, BRIGHT, false);
        if (menu.station.usesFeed()) {
            center(g, 24, 66, feedName());
            if (menu.station != Station.PRESSER) center(g, 42, 50, "+");
        }
        center(g, menu.inputX() + 8, 66, menu.station.generator() ? "Fuel" : menu.station == Station.REPLICATOR ? "Sample" : "Input");
        if (menu.station.twoOutputs()) center(g, menu.outputX() + 18, 66, "Outputs");
        else center(g, 132, 66, menu.station.generator() ? "Return" : "Output");
        String je = String.format(Locale.ROOT, "%,d JE", menu.energy());
        String rate = menu.station.generator() ? "+" + menu.generation() + " JE/t"
                : (running ? "-" + menu.usage() : "0") + " JE/t";
        g.text(font, ScreenKit.fit(font, je, 148 - font.width(rate)), 12, 83, BRIGHT, false);
        g.text(font, rate, 164 - font.width(rate), 83, MINT, false);
        g.text(font, ScreenKit.fit(font, detail(), 152), 12, 94, 0xffb4c8d2, false);
        g.text(font, playerInventoryTitle, 8, 111, LABEL, false);
    }

    private void factoryBackground(GuiGraphicsExtractor g, int x, int y) {
        if (lastSort != menu.autoSort()) updateSort();
        panel(g, "inner_screen", x + 7, y + 22, 210, 16);
        panel(g, "inner_screen", x + 7, y + 105 + menu.extraHeight(), 210, 20);
        if (menu.station.usesFeed()) slot(g, "extra", x + menu.feedX(), y + menu.feedY());
        if (menu.station == Station.PRESSER) slot(g, "extra", x + menu.thirdX(), y + menu.thirdY());
        for (int i = 0; i < menu.workshop.lanes; i++) {
            int px = x + menu.laneX(i);
            slot(g, "input", px, y + WorkshopMenu.TOP);
            slot(g, "output", px, y + WorkshopMenu.BOTTOM);
            if (menu.station.twoOutputs()) slot(g, "output", px, y + WorkshopMenu.SECONDARY_Y);
            int filled = progress(20, menu.progress(i), menu.ticks(i));
            g.blit(RenderPipelines.GUI_TEXTURED, texture("progress/down"), px + 4, y + 61, 0, 0, 8, 20, 24, 20);
            if (filled > 0) g.blit(RenderPipelines.GUI_TEXTURED, texture("progress/down"),
                    px + 4, y + 61, 8, 0, 8, filled, 24, 20);
            if (menu.status(i) != Status.RUNNING && menu.status(i) != Status.IDLE)
                g.fill(px, y + 61, px + 2, y + 81, AMBER);
        }
        for (int i = menu.workshop.slots; i < menu.slots.size(); i++) {
            var s = menu.slots.get(i);
            slot(g, "normal", x + s.x, y + s.y);
        }
        g.fill(x + 207, y + 43, x + 215, y + 99, 0xff44484c);
        g.fill(x + 208, y + 44, x + 214, y + 98, 0xff1c2425);
        int power = Math.clamp(52L * menu.energy() / menu.capacity(), 0, 52);
        if (power > 0) g.blit(RenderPipelines.GUI_TEXTURED, texture("bar/vertical_power"), x + 209,
                y + 97 - power, 0, 52 - power, 4, power, 4, 52);
    }

    private void factoryLabels(GuiGraphicsExtractor g) {
        g.text(font, ScreenKit.fit(font, title.getString(), 157), 8, 8, INK, false);
        int running = 0;
        int waiting = -1;
        for (int i = 0; i < menu.workshop.lanes; i++) {
            if (menu.status(i) == Status.RUNNING) running++;
            else if (menu.status(i) != Status.IDLE && waiting < 0) waiting = i;
        }
        String line = waiting >= 0 ? "Lane " + (waiting + 1) + "   " + laneStatus(waiting)
                : running == 0 ? "Load the top row" : running + " of " + menu.workshop.lanes + " lanes running";
        String rate = (running * menu.usage()) + " JE/t";
        g.text(font, ScreenKit.fit(font, line, 193 - font.width(rate)), 12, 26, waiting >= 0 ? AMBER : MINT, false);
        g.text(font, rate, 212 - font.width(rate), 26, BRIGHT, false);
        if (menu.station == Station.PRESSER) center(g, 18, 67, "+");
        else if (menu.station.usesFeed()) center(g, 18, 85, feedName());
        String info = String.format(Locale.ROOT, "%,d JE", menu.energy());
        g.text(font, info, 12, 111 + menu.extraHeight(), MINT, false);
        String detail = menu.station == Station.SAWMILL ? "Salvage in last row"
                : menu.station == Station.REPLICATOR ? "UU  " + menu.stored(Infusion.UU) + "/" + menu.storageLimit(Infusion.UU) + " mB"
                : menu.station == Station.RECYCLER ? "Scrap by chance"
                : menu.station.usesFeed() || menu.station == Station.PLANTER ? bank() : "Hover arrows for %";
        detail = ScreenKit.fit(font, detail, 193 - font.width(info));
        g.text(font, detail, 212 - font.width(detail), 111 + menu.extraHeight(), BRIGHT, false);
        g.text(font, playerInventoryTitle, 32, 129 + menu.extraHeight(), LABEL, false);
    }

    private String feedName() {
        return switch (menu.station) {
            case REPLICATOR -> "UU";
            case COMBINER -> "Extra";
            case STAMPER -> "Die";
            case PRESSER -> "Feeds";
            case PURIFIER -> "Flint";
            case INJECTOR -> switch (menu.material()) {
                case OXYGEN -> "Flint";
                case WATER_VAPOR -> "Tube";
                default -> "Salt";
            };
            default -> "Feed";
        };
    }

    private Infusion currentGas() {
        if (menu.station == Station.COMPRESSOR) {
            for (int i = 0; i < menu.workshop.lanes; i++) {
                var gas = menu.workshop.lanes == 1 ? menu.material() : menu.material(i);
                if (gas == Infusion.UU || gas == Infusion.ANTIMATTER) return gas;
            }
        }
        if (menu.station == Station.INJECTOR) {
            for (int i = 0; i < menu.workshop.lanes; i++) {
                var active = menu.workshop.lanes == 1 ? menu.material() : menu.material(i);
                if (active != Infusion.NONE) return active;
            }
            for (var type : Infusion.values()) if (menu.stored(type) > 0) return type;
        }
        return menu.station.gasFeed();
    }

    private String bank() {
        if (menu.station == Station.STAMPER) return "One die for all lanes";
        if (menu.station == Station.PRESSER) return "Both feeds are shared";
        if (menu.station == Station.COMBINER) return "Shared extra on left";
        Infusion gas = currentGas();
        if (gas != Infusion.NONE)
            return gas.title + "  " + menu.stored(gas) + " / " + menu.storageLimit(gas) + " mB";
        StringBuilder line = new StringBuilder();
        for (Infusion material : Infusion.values()) {
            if (menu.stored(material) == 0) continue;
            if (!line.isEmpty()) line.append("  ");
            line.append(material.title).append(" ").append(menu.stored(material));
        }
        return line.isEmpty() ? "Feed materials on left" : line.toString();
    }

    private String laneStatus(int i) {
        return switch (menu.status(i)) {
            case RUNNING -> progress(100, menu.progress(i), menu.ticks(i)) + "% complete";
            case OUTPUT_FULL -> "Clear output";
            case WRONG_ITEM -> "Check input";
            case WRONG_FEED, NEED_CHARGE -> menu.station.sharedItems()
                    ? extraStatus(menu.status(i), menu.required(i)) : "Needs " + menu.required(i) + " " + menu.material(i).title;
            case NEED_ITEM -> "Needs " + menu.inputCount(i) + " input items";
            case NO_POWER -> "Waiting for power";
            case DISABLED -> "Disabled";
            case PAUSED -> "Redstone pause";
            case NEED_PULSE -> "Awaiting pulse";
            default -> "Ready";
        };
    }

    private boolean overPower(double x, double y) {
        return menu.factory() ? x >= 205 && x < 217 && y >= 42 && y < 100
                : x >= 151 && x < 164 && y >= 39 && y < 75;
    }

    @Override public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        if (click.button() == 0 && !menu.station.generator() && minecraft.gameMode != null
                && overPower(click.x() - leftPos, click.y() - topPos) && Infusion.energyValue(menu.getCarried()) > 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WorkshopMenu.ADD_POWER);
            return true;
        }
        return super.mouseClicked(click, twice);
    }

    private void powerHint(GuiGraphicsExtractor g, int x, int y) {
        var lines = new ArrayList<Component>();
        lines.add(Component.literal(String.format(Locale.ROOT, "%,d / %,d JE stored", menu.energy(), menu.capacity())));
        if (!menu.station.generator()) {
            var work = menu.workEstimate();
            if (work.jobs() > 0) {
                String label = work.jobs() == 1 ? "This batch needs" : work.jobs() + " lanes need";
                lines.add(Component.literal(String.format(Locale.ROOT, "%s %,d JE", label, work.remainingJE())));
                if (work.missingJE() > 0) {
                    lines.add(Component.literal(String.format(Locale.ROOT, "Short by %,d JE", work.missingJE())).withColor(AMBER));
                } else {
                    lines.add(Component.literal("Enough JE stored").withColor(MINT));
                }
            }
            int value = Infusion.energyValue(menu.getCarried());
            if (value > 0) {
                boolean fits = value <= menu.capacity() - menu.energy();
                lines.add(Component.literal(String.format(Locale.ROOT, fits ? "Click for +%,d JE" : "Needs room for %,d JE",
                        value)).withColor(fits ? MINT : AMBER));
            } else {
                long dust = work.redstoneDust();
                int charge = Infusion.energyPerDust();
                String hint;
                if (charge <= 0 || charge > menu.capacity()) hint = "Use a generator or Energy Cube";
                else if (charge > menu.capacity() - menu.energy()) hint = "No room for a full dust charge";
                else if (dust > 0 && dust * charge <= menu.capacity() - menu.energy())
                    hint = String.format(Locale.ROOT, "Use %,d redstone dust, one per click", dust);
                else if (dust > 0) hint = "Connect a generator or Energy Cube";
                else hint = String.format(Locale.ROOT, "Click with redstone for +%,d JE", charge);
                lines.add(Component.literal(hint).withColor(0xADBBCE));
            }
        }
        g.setTooltipForNextFrame(font, lines, Optional.empty(), x, y);
    }

    private String factoryHint(int x, int y) {
        if (x >= menu.feedX() && x < menu.feedX() + 16 && y >= menu.feedY() && y < menu.feedY() + 16) {
            if (menu.station == Station.STAMPER) return "Reusable Plate, Rod or Beam Die";
            if (menu.station == Station.PRESSER) return "First shared feed, such as 3 silver per reflector";
        }
        if (menu.station == Station.PRESSER && x >= menu.thirdX() && x < menu.thirdX() + 16
                && y >= menu.thirdY() && y < menu.thirdY() + 16) return "Second shared feed, such as 3 HDPE per reflector";
        if ((menu.station.usesFeed() || menu.station == Station.PLANTER)
                && y >= 105 + menu.extraHeight() && y < 125 + menu.extraHeight() && x >= 7 && x < 217) return bank();
        if (y >= 60 && y < 83) {
            for (int i = 0; i < menu.workshop.lanes; i++) {
                if (x >= menu.laneX(i) && x < menu.laneX(i) + 16) return "Lane " + (i + 1) + "   " + laneStatus(i);
            }
        }
        return "";
    }

    private String extraStatus(Status status, int count) {
        if (menu.station == Station.STAMPER) return status == Status.WRONG_FEED ? "Change the die" : "Insert a die";
        if (menu.station == Station.PRESSER) return status == Status.WRONG_FEED ? "Check both feeds" : "Refill left slots";
        if (status == Status.WRONG_FEED) return "Check extra item";
        return count == 0 ? "Add extra item on left" : "Needs " + count + " extra per batch";
    }

    private boolean readyToCollect() {
        return !menu.factory() && !menu.station.generator() && !menu.station.twoOutputs()
                && menu.status() == Status.IDLE && menu.getSlot(WorkshopEntity.OUTPUT).hasItem();
    }

    private String status() {
        if (readyToCollect()) {
            var stack = menu.getSlot(WorkshopEntity.OUTPUT).getItem();
            return stack.getCount() + " × " + stack.getHoverName().getString();
        }
        if (menu.station.sharedItems() && (menu.status() == Status.WRONG_FEED || menu.status() == Status.NEED_CHARGE))
            return extraStatus(menu.status(), menu.required());
        if (menu.station.twoOutputs() && menu.status() == Status.OUTPUT_FULL) return "Check both outputs";
        return switch (menu.status()) {
            case IDLE -> switch (menu.station) {
                case HEAT -> "Add fuel or nearby lava";
                case BIO -> "Add Bio Fuel or pipe fuel";
                case GAS -> "Pipe fuel gas";
                default -> "Ready for input";
            };
            case NEED_ITEM -> "Needs " + menu.inputCount() + " input items";
            case NEED_CHARGE -> menu.material() == Infusion.HYDROGEN_CHLORIDE
                    ? "Add hydrogen chloride" : "Add " + menu.material().title;
            case WRONG_FEED -> "Switch to " + menu.material().title;
            case OUTPUT_FULL -> "Clear the output slot";
            case NO_POWER -> "Waiting for power";
            case RUNNING -> switch (menu.station) {
                case HEAT, BIO, GAS -> "Generating";
                case COMBINER -> "Combining";
                case LATHE -> "Turning";
                case ROLLING_MILL -> "Rolling wire";
                case STAMPER -> "Stamping";
                case PRESSER -> "Pressing";
                case PLANTER -> "Growing";
                case REPLICATOR -> "Replicating";
                case RECYCLER -> "Recycling";
                case SAWMILL -> "Sawing";
                case INFUSER -> "Infusing";
                case PURIFIER -> "Purifying";
                case INJECTOR -> "Injecting";
                case COMPRESSOR -> "Compressing";
                case CHAMBER -> "Enriching";
                case SMELTER -> "Smelting";
                case CRUSHER -> "Crushing";
            };
            case WRONG_ITEM -> "No matching recipe";
            case FULL -> "Energy buffer full";
            case DISABLED -> "Machines disabled";
            case PAUSED -> "Redstone pause";
            case NEED_PULSE -> "Awaiting pulse";
        };
    }

    private String detail() {
        if (readyToCollect()) return "Shift-click to collect";
        if (menu.status() == Status.PAUSED) return "Check the Configurator";
        if (menu.status() == Status.NEED_PULSE) return "Load and pulse once";
        if (menu.station.fluidFuel()) {
            if (menu.burn() > 0) return "Bio Fuel  " + menu.burn() + " ticks";
            if (!menu.tankLabel().isEmpty()) return menu.tankLabel();
            return menu.station == Station.BIO ? "Crush wheat for Bio Fuel" : "Pipes or filled tanks";
        }
        if (menu.station == Station.HEAT) {
            if (menu.burn() > 0) return "Fuel left  " + menu.burn() + " ticks";
            return menu.generation() > 0 ? "Ambient heat" : "Try coal, charcoal or lava";
        }
        if (menu.station == Station.COMBINER && menu.status() != Status.NO_POWER)
            return menu.required() > 0 ? menu.required() + " extra + " + menu.inputCount() + " input per batch"
                    : "Try cobblestone + 8 raw iron";
        if (menu.status() == Status.NO_POWER) return "Requires " + menu.usage() + " JE per tick";
        if (menu.station == Station.STAMPER) return "Plate, rod or beam die stays";
        if (menu.station == Station.PRESSER) return menu.inputCount() == 3 || menu.getSlot(WorkshopEntity.INPUT).getItem().is(net.minecraft.world.item.Items.GLASS_PANE)
                ? "3 silver + 3 HDPE + 3 panes" : menu.ticks() > 0 ? "Both feeds go on the left" : "Try silver, HDPE and panes";
        Infusion gas = currentGas();
        if (gas != Infusion.NONE) {
            int missing = menu.required() - menu.stored(gas);
            if (menu.station == Station.COMPRESSOR && missing > 0)
                return "Pipe " + missing + " mB " + gas.title;
            if (gas == Infusion.UU && missing > 0) return "Add UU-Matter or pipe " + missing + " mB";
            if (missing > 0 && gas == Infusion.NUTRIENT) return "Pipe " + missing + " mB of nutrients";
            if (missing > 0 && gas == Infusion.WATER_VAPOR) return "Pipe " + missing + " mB of water vapor";
            if (missing > 0) return "Pipe " + missing + " mB or add "
                    + Math.ceilDiv(missing, gas.fuels.getFirst().units()) + (gas == Infusion.OXYGEN ? " flint" : " salt");
            return bank();
        }
        if (menu.station.usesFeed()) {
            Infusion type = menu.material();
            if (type == Infusion.NONE) type = Infusion.of(menu.getSlot(WorkshopEntity.FEED).getItem());
            if (type != Infusion.NONE) {
                if (menu.required() > menu.stored(type)) {
                    int amount = Math.ceilDiv(menu.required() - menu.stored(type), type.fuels.getFirst().units());
                    return "Add " + amount + " " + switch(type) {
                        case REDSTONE -> "redstone dust";
                        case CARBON -> "coal for carbon";
                        case DIAMOND -> "diamond dust";
                        case OSMIUM -> amount == 1 ? "osmium ingot" : "osmium ingots";
                        case TIN -> "tin dust";
                        case GOLD -> "gold dust";
                        case BIO -> "bio fuel";
                        case FUNGI -> "mushroom";
                        default -> "refined obsidian dust";
                    };
                }
                return type.title + "  " + menu.stored(type) + (menu.required() > 0 ? " / " + menu.required() : "") + " units";
            }
            return "2 redstone + 1 osmium ingot";
        }
        if (menu.remainingWorkTicks() > 0) return menu.remainingWorkTicks() + " ticks remaining";
        return switch (menu.station) {
            case REPLICATOR -> "Try an ingot or log";
            case RECYCLER -> "Try stone or substrate";
            case LATHE -> "1 steel makes 2 rebar";
            case ROLLING_MILL -> "Try copper or aluminum";
            case SAWMILL -> "Try a log or a bookshelf";
            case CHAMBER -> "3 raw osmium make 4 dust";
            case CRUSHER -> "1 obsidian makes 4 dust";
            default -> "Insert a smeltable item";
        };
    }

    private String hint(int x, int y) {
        if (menu.station == Station.PLANTER && y >= 79 && y <= 105)
            return "Pipe Nutrient Solution (Gas) from the Chemical Dissolution Chamber";
        if (menu.station == Station.RECYCLER && y >= 79 && y <= 105)
            return "Scrap chance per item    Dirt, grass or stone 17%    Substrate 43%";
        if (menu.station.usesFeed() && x >= 7 && x <= 169 && y >= 79 && y <= 105) {
            if (menu.station == Station.STAMPER) return "Fit a die on the left. Supply material from above.";
            if (menu.station == Station.PRESSER) return "Main input on top, both shared ingredients on the sides";
            if (menu.station == Station.COMBINER) return "Feed the main item from above and the extra item from a side";
            if (menu.station == Station.COMPRESSOR) return "Osmium " + menu.stored(Infusion.OSMIUM)
                    + "   UU " + menu.stored(Infusion.UU) + " mB   Antimatter " + menu.stored(Infusion.ANTIMATTER) + " mB";
            if (menu.station == Station.INJECTOR) return "HCl " + menu.stored(Infusion.HYDROGEN_CHLORIDE)
                    + " mB   Oxygen " + menu.stored(Infusion.OXYGEN) + " mB   Vapor " + menu.stored(Infusion.WATER_VAPOR) + " mB";
            if (menu.station == Station.PURIFIER) return "Supply oxygen with a Pressurized Tube or use flint";
            var text = new StringBuilder("Stored infusion");
            for (Infusion type : Infusion.values()) {
                if (menu.stored(type) > 0) text.append("   ").append(type.title).append(" ").append(menu.stored(type));
            }
            return text.length() == "Stored infusion".length() ? "No infusion stored" : text.toString();
        }
        for (int i = 0; i < menu.station.slots(); i++) {
            var s = menu.getSlot(i);
            if (s.hasItem() || x < s.x || x >= s.x + 16 || y < s.y || y >= s.y + 16) continue;
            if (i == WorkshopEntity.THIRD && menu.station == Station.PRESSER) return "Second feed, such as 3 HDPE Sheets";
            if (i == WorkshopEntity.FEED) {
                if (menu.station == Station.STAMPER) return "Reusable Plate, Rod or Beam Die";
                if (menu.station == Station.PRESSER) return "First feed, such as 3 Silver Ingots";
                if (menu.station == Station.PLANTER) return "Seeds and other crop byproducts";
                if (menu.station == Station.SAWMILL) return "Sawdust and recovered items";
                if (menu.station == Station.COMBINER) return "Extra ingredient, such as cobblestone or cobbled deepslate";
                if (menu.station == Station.REPLICATOR) return "Each UU-Matter supplies 500 mB. The sample stays in place.";
                if (menu.station == Station.COMPRESSOR) return "One osmium ingot per job. A block supplies nine jobs.";
                if (menu.station == Station.INJECTOR) return "Salt supplies HCl, flint supplies oxygen. Pipe water vapor from a Rotary Condensentrator.";
                if (menu.station == Station.PURIFIER) return "Flint supplies 10 mB of oxygen each";
                return switch (menu.material()) {
                    case CARBON -> "Coal gives 10 carbon, charcoal 20, enriched carbon 80";
                    case DIAMOND -> "Diamond dust gives 10 units, enriched diamond 80";
                    case OBSIDIAN -> "Refined obsidian dust gives 10 units, enriched gives 80";
                    case BIO -> "Bio fuel gives 5 units, a block gives 45";
                    case FUNGI -> "Mushrooms and Nether fungi give 10 units";
                    case GOLD -> "Gold dust gives 10 units, enriched gold 80";
                    case TIN -> "Tin dust gives 10 units, enriched tin 80";
                    default -> "Redstone gives 10 units, enriched redstone 80";
                };
            }
            if (i == WorkshopEntity.OUTPUT) return menu.station.generator() ? "Empty fuel containers" : "Take finished items here";
            return switch (menu.station) {
                case HEAT -> "Furnace fuel or a lava bucket";
                case BIO -> "Bio Fuel or a tank of bioethanol, biogas or clean biogas";
                case GAS -> "A tank of hydrogen, ethylene or methane";
                case COMPRESSOR -> "Use glowstone, refined obsidian dust, scrap or 64 UU-Matter";
                case PURIFIER -> "Use ore for 3 clumps, raw metal for 2 or a shard for 1";
                case INJECTOR -> "Use one ore for 4 shards or three raw metal for 8";
                case INFUSER -> "Try osmium for circuits or iron for steel";
                case CHAMBER -> "Try raw ore, redstone, coal or a diamond";
                case CRUSHER -> "Try obsidian or a diamond";
                case COMBINER -> "Main ingredient, such as raw iron or diamond dust";
                case PLANTER -> "Insert seeds or a crop. Pipe Nutrient Solution (Gas) into the base.";
                case REPLICATOR -> "Keep a plain ingot, ore, log, plank or stone here as the sample";
                case RECYCLER -> "Recycle dirt, grass, stone or substrate for a chance of scrap";
                case SAWMILL -> "Insert wood or a crafted item to reclaim materials";
                case SMELTER -> "Accepts regular furnace recipes";
                case STAMPER -> "Insert ingots that match the die";
                case LATHE -> "Use steel ingots, steel plates, HDPE pellets or HDPE rods";
                case ROLLING_MILL -> "Copper, aluminum or silver ingots";
                case PRESSER -> "Insert 3 glass panes for a reflector or microchips for a processor";
            };
        }
        return "";
    }
}
