package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpMenu;
import static io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpMenu.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class IndustrialPumpScreen extends AbstractContainerScreen<IndustrialPumpMenu> {
    private static final int INK = 0xff363838, AQUA = 0xff8cedd9, WHITE = 0xffedf7f7, GOLD = 0xffffce78;

    private static final String[] SIDES = {"Left", "Right", "Rear"};
    private static final int[] COLORS = {0xff80dcd1, 0xffc79efa, 0xfff8cc7b, 0xff9fe484, 0xffd294af, 0xff62d5f0};
    private final boolean digital;
    private final Button[] tanks, filters = new Button[4], limits = new Button[6];
    private Button toggle, export, ports, tab, inverse, supply;
    private boolean zone;

    public IndustrialPumpScreen(IndustrialPumpMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 256, 226);
        digital = menu.machine.digital;
        tanks = new Button[digital ? 8 : 1];
    }

    private static String number(int n) { return String.format(Locale.ROOT, "%,d", n); }
    private static String name(Fluid fluid) {
        return fluid == Fluids.EMPTY ? "Empty" : FluidVariantAttributes.getName(FluidVariant.of(fluid)).getString();
    }
    private static int color(Fluid type, int index) {
        return type == Fluids.WATER ? 0xff4eabff : type == Fluids.LAVA ? 0xffff963f : COLORS[index % COLORS.length];
    }

    private void send(int command) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
    }
    private Button button(String text, int x, int y, int width, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(leftPos + x, topPos + y, width, 20).build());
    }

    @Override protected void init() {
        super.init();
        toggle = button("", 10, 45, 49, () -> { send(BEGIN); zone = false; });
        export = button("", 61, 45, 68, () -> send(EXPORT));
        ports = button("", 131, 45, digital ? 65 : 115, () -> send(digital ? CHANNEL : PORT));
        if (digital) {
            supply = button("", 184, 195, 61, () -> send(POWER_LINK));
            tab = button("", 198, 45, 48, () -> zone = !zone);
            inverse = button("", 162, 106, 77, () -> send(INVERSE));
            for (int i = 0; i < limits.length; i++) {
                int id = i;
                limits[i] = button(i % 2 == 0 ? "-" : "+", 15 + i / 2 * 77 + i % 2 * 52, 83, 19,
                        () -> send(ZONE + id + (minecraft.hasShiftDown() ? 6 : 0)));
            }
            for (int i = 0; i < filters.length; i++) {
                int id = i;
                filters[i] = button("", 72 + 22 * i, 106, 20,
                        () -> send((minecraft.hasShiftDown() ? REMOVE : FILTER_SLOT) + id));
            }
        }
        for (int i = 0; i < tanks.length; i++) {
            int id = i;
            tanks[i] = button("", digital ? 15 + i * 28 : 15, digital ? 83 : 76, 20,
                    () -> send(!menu.getCarried().isEmpty() ? DRAW : SELECT + id));
        }
        update();
    }

    private void update() {
        toggle.setMessage(Component.literal(menu.running() ? "Stop" : "Start"));
        export.setMessage(Component.literal(menu.exporting() ? "Export on" : "Export off"));
        if (digital) {
            supply.setMessage(Component.literal(menu.powerLink() < 0 ? "Local JE" : "JE " + (menu.powerLink() + 1)));
            tab.setMessage(Component.literal(zone ? "Stock" : "Zone"));
            inverse.setMessage(Component.literal(menu.inverse() ? "Exclude" : "Include"));
            inverse.visible = zone;
            inverse.active = !menu.running();
            for (var b : filters) { b.visible = zone; b.active = !menu.running(); }
            for (var b : limits) { b.visible = zone; b.active = !menu.running(); }
            ports.setMessage(Component.literal(menu.channel() < 0 ? "Rear port" : "Link " + (menu.channel() + 1)));
        } else ports.setMessage(Component.literal(SIDES[menu.port(0)] + "  >  " + SIDES[menu.port(1)]));
        for (int i = 0; i < tanks.length; i++) {
            tanks[i].visible = !zone;
            tanks[i].active = menu.type(i) != Fluids.EMPTY && (i == 0 || menu.getCarried().isEmpty());
        }
    }

    private String status() {
        if (!menu.running()) return "Stopped";
        return switch (menu.status()) {
            case STOPPED, READY -> "Ready";
            case DISABLED -> "Machines disabled";
            case PAUSED -> "Redstone signal";
            case OWNER -> "Waiting for owner";
            case DRY -> "No immersed pipe";
            case SHARED -> "Shared pipe network";
            case LIMIT -> "Pipe network too large";
            case LOST -> "Source lost";
            case EXHAUSTED -> "Empty   " + menu.retry() + " s";
            case NO_POWER -> "Insufficient energy";
            case FULL -> "Output blocked";
            case CHANGE -> "Empty tank to switch";
            case PROTECTED -> "Protected area";
            case SCANNING -> digital ? "Scanning   " + menu.progress() / 10 + "%" : "Following intake";
            case MISSED -> "Unloaded chunks";
            case SLOW -> "Pipe limit   " + number(menu.flow()) + " mB/t";
            case RUNNING -> name(menu.pumping()) + "   " + number(menu.flow()) + " mB/t";
            case NO_TIN -> "Filter unavailable";
        };
    }
    private String hint(int x, int y) {
        if (y >= 19 && y <= 42) return switch (menu.status()) {
            case SHARED -> "Keep the intake pipes separate from the output network.";
            case DRY, LOST -> "A Mechanical Pipe must sit inside water or lava. A dry pipe beside it cannot draw.";
            case SLOW -> "The slowest pipe allows " + number(menu.rate()) + " mB/t.";
            case FULL, CHANGE -> "Draw the selected fluid with a Gauge Dropper or connect an output.";
            case OWNER, PROTECTED -> "Check owner presence and permissions at the pump and the source.";
            case MISSED -> "The pump skips unloaded chunks and checks again after 30 seconds.";
            default -> number(menu.stored()) + " / " + number(menu.capacity()) + " JE";
        };
        if (digital && supply.isHovered()) return "Draw JE from a private frequency. The fluid outlet has its own link.";
        if (ports.isHovered()) return digital ? "Cycle between the blue rear port and your 16 private Entangloporter frequencies."
                : "Cycle intake and outlet ports as seen from the front. All three sockets also take JE.";
        if (toggle.isHovered()) return digital ? "Stop before changing the zone or its filters." : "Start or stop the intake.";
        if (export.isHovered()) return "Push the selected fluid automatically. Turning this off still allows extraction.";
        if (digital && zone) {
            if (menu.running()) return y > 67 && y < 130 ? "Stop the pump to edit its drain zone." : "";
            for (var b : limits) if (b.isHovered()) return "Shift-click to change by eight.";
            if (inverse.isHovered()) return "An empty list drains all fluids. Exclude leaves matching sources alone.";
        }
        for (int i = 0; i < menu.inventoryStart; i++) {
            var slot = menu.getSlot(i);
            if (Math.abs(x - slot.x - 8) < 10 && Math.abs(y - slot.y - 8) < 10 && !slot.hasItem())
                return switch (i) {
                    case 4 -> "Anchor keeps the pump loaded while working. Distant pipes and lakes stay unloaded.";
                    case 5 -> "Filter Upgrade turns water into heavy water.";
                    case 6 -> "Source Stabilizer keeps lava and other sources at a higher energy cost.";
                    default -> menu.example(i).getHoverName().getString();
                };
        }
        return "";
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        update();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        String hint = hint(mx - leftPos, my - topPos);
        for (int i = 0; i < (zone ? filters.length : tanks.length); i++) {
            var b = zone ? filters[i] : tanks[i];
            int x = b.getX(), y = b.getY();
            var fluid = zone ? menu.sample(i) : menu.type(i);
            if (!zone && i == 0 && fluid != Fluids.EMPTY)
                g.fill(x + 1, y + 1, x + 19, y + 19, 0xff226b67);
            if (fluid != Fluids.EMPTY) {
                g.item(new ItemStack(fluid.getBucket()), x + 2, y + 2);
                if (digital) g.fill(x + 1, y + 18, x + 19, y + 20, color(fluid, i));
            } else if (zone) g.centeredText(font, "+", x + 10, y + 6, WHITE);
            if (b.isHovered()) {
                if (zone && !menu.running()) hint = fluid == Fluids.EMPTY
                        ? "Click with a full bucket to add a filter. The bucket stays yours."
                        : menu.selection(i) + "   Click to cycle fluid, mod and tags. Shift-click removes.";
                else if (!zone && fluid != Fluids.EMPTY) hint = name(fluid) + "   " + number(menu.amount(i)) + " mB   "
                        + (i == 0 ? "Click with a Gauge Dropper to draw." : "Click to make this the first output.");
            }
        }
        extractTooltip(g, mx, my);
        if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 19, 240, 23);
        g.fill(x + 13, y + 34, x + 243, y + 37, 0xff151c20);
        g.fill(x + 13, y + 34, x + 13 + (int)Math.min(230, 230L * menu.stored() / menu.capacity()), y + 37, AQUA);
        panel(g, "inner_screen", x + 9, y + 68, 238, 63);
        if (!zone) {
            int total = 0;
            int top = y + (digital ? 117 : 100);
            int max = digital ? 1_000_000 : 2_000_000;
            g.fill(x + 15, top, x + 241, top + 8, 0xff10181a);
            for (int i = 0; i < tanks.length; i++) {
                int start = Math.ceilDiv(total * 224, max);
                total += menu.amount(i);
                int end = Math.ceilDiv(total * 224, max);
                if (end > start) g.fill(x + 16 + start, top + 1, x + 16 + end, top + 7, color(menu.type(i), i));
            }
            for (int n = 1; n <= 9; n++) {
                int tick = x + 16 + 224 * n / 10;
                g.fill(tick, top, tick + 1, top + 3, 0x80ffffff);
            }
        }
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.getSlot(i);
            slot(g, i == 0 ? "power" : "normal", x + slot.x, y + slot.y);
            if (i < menu.inventoryStart && !slot.hasItem()) {
                g.item(menu.example(i), x + slot.x, y + slot.y);
                g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0x98575a61);
            }
        }
    }

    private void row(GuiGraphicsExtractor g, int y, String left, String right, int color) {
        g.text(font, font.plainSubstrByWidth(left, 219 - font.width(right)), 15, y, color, false);
        g.text(font, right, 241 - font.width(right), y, WHITE, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        String stored = number(menu.stored()) + " JE";
        g.text(font, font.plainSubstrByWidth(title.getString(), 231 - font.width(stored)), 10, 7, INK, false);
        g.text(font, stored, 245 - font.width(stored), 7, INK, false);
        row(g, 24, status(), number(menu.draw()) + " JE/t", menu.flow() > 0 ? AQUA : GOLD);
        if (zone) {
            String[] labels = {"Radius", "Min Y", "Max Y"};
            int[] values = {menu.radius(), menu.low(), menu.high()};
            for (int i = 0; i < 3; i++) {
                int x = 50 + 77 * i;
                g.centeredText(font, labels[i], x, 73, AQUA);
                g.centeredText(font, String.valueOf(values[i]), x, 89, WHITE);
            }
            g.text(font, "Filters", 18, 112, WHITE, false);
        } else if (digital) {
            row(g, 73, "Output   " + name(menu.type(0)), number(menu.amount(0)) + " mB", AQUA);
            row(g, 106, "R " + menu.radius() + "   Y " + menu.low() + " to " + menu.high(),
                    number(menu.total()) + " / 1,000,000", WHITE);
        } else {
            g.text(font, font.plainSubstrByWidth(name(menu.type(0)), 85), 42, 82, AQUA, false);
            String amount = number(menu.amount(0)) + " / 2,000,000 mB";
            g.text(font, amount, 240 - font.width(amount), 82, WHITE, false);
            row(g, 114, "Intake   " + SIDES[menu.port(0)], "Outlet   " + SIDES[menu.port(1)], AQUA);
        }
        g.text(font, "Upgrades", 186, 141, INK, false);
        if (menu.anchored()) g.text(font, "+", 223, 181, 0xff246157, false);
        if (!digital) g.text(font, "Source", 207, 198, INK, false);
    }
}
