package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.ConstructorMenu;
import io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan;
import io.github.jimbozoomer.jugcraft.juganism.ConstructorEntity.Status;
import java.util.ArrayList;
import java.util.List;
import static io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan.Kind;
import static io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan.*;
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
import static io.github.jimbozoomer.jugcraft.juganism.ConstructorMenu.*;


public final class ConstructorScreen extends AbstractContainerScreen<ConstructorMenu> {
    private static final int INK = 0xff32383b, AQUA = 0xff84efda, WHITE = 0xffedf7f7, GOLD = 0xffffcc74,
            RED = 0xffff8980, MUTED = 0xff9aaaae;
    private static final String[] TIERS = {"Basic", "Advanced", "Elite", "Ultimate"};
    private final List<Button> main = new ArrayList<>(), edit = new ArrayList<>();
    private final Button[] minus = new Button[7], plus = new Button[7], flags = new Button[4], ports = new Button[5];
    private Button preview, settings, start, verify, remove, prev, next, before, after;
    private boolean editing;
    private int portPage, lastTake = -1;
    private long confirmUntil;
    private Config selected;

    public ConstructorScreen(ConstructorMenu menu, Inventory inv, Component title) { super(menu, inv, title, 294, 235); }

    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private Button button(List<Button> page, int x, int y, int w, String name, String hint, Runnable click) {
        var b = Button.builder(Component.literal(name), ignored -> click.run())
                .bounds(leftPos + x, topPos + y, w, 15).build();
        if (!hint.isEmpty()) b.setTooltip(Tooltip.create(Component.literal(hint)));
        page.add(b);
        return addRenderableWidget(b);
    }

    private void switchPage() {
        editing = !editing;
        confirmUntil = portPage = 0;
        setFocused(null);
        sync();
    }

    @Override protected void init() {
        super.init();
        main.clear();
        edit.clear();
        settings = button(main, 7, 91, 58, "Plan", "Choose a structure, size, ports and internal parts.", this::switchPage);
        preview = button(main, 67, 91, 62, "Preview", "Show the footprint and missing blocks for one minute. Red marks obstructions.",
                () -> ConstructorRenderer.toggle(menu.pos));
        start = button(main, 7, 109, 58, "Build", "Check the site and place missing blocks. Stop keeps completed work.",
                () -> send(menu.busy() ? STOP : START));
        verify = button(main, 67, 109, 62, "Check", "Count blocks already in place without spending JE.", () -> send(VERIFY));
        remove = button(main, 7, 127, 122, "Dismantle", "Return the finished structure to supply. Empty all machines first.", () -> {
            long now = net.minecraft.util.Util.getMillis();
            if (confirmUntil > now) { confirmUntil = 0; send(REMOVE); }
            else confirmUntil = now + 3000;
        });
        prev = button(main, 245, 22, 19, "<", "Previous supplies", () -> send(PREV));
        next = button(main, 266, 22, 19, ">", "Next supplies", () -> send(NEXT));
        int[] codes = {TYPE, WIDTH, HEIGHT, DEPTH, GAP, PORTS, TIER};
        String[] hints = {"structure", "width", "height", "depth", "gap behind the constructor", "ports or refinery accelerators", "equipment tier or refinery level"};
        for (int i = 0; i < codes.length; i++) {
            int action = codes[i];
            int y = 23 + 17 * i;
            minus[i] = button(edit, 9, y, 16, "<", "Decrease or change " + hints[i], () -> send(action));
            plus[i] = button(edit, 126, y, 16, ">", "Increase or change " + hints[i], () -> send(action + 1));
        }
        String[] options = {"Alternate glass panels with casing.", "Install cells and providers.", "Fit a reactor logic adapter or refinery Quantum Module.", "Install saturating condensers."};
        for (int i = 0; i < flags.length; i++) {
            int n = i;
            flags[i] = button(edit, 148 + (i == 0 ? 0 : 69), 22, 67, "", options[i], () -> send(FLAGS + n));
        }
        for (int i = 0; i < ports.length; i++) {
            int n = i;
            ports[i] = button(edit, 148, 39 + i * 17, 136, "", "Cycle this port's mode.", () -> send(MODE + portPage * 5 + n));
        }
        before = button(edit, 148, 126, 20, "<", "Previous ports", () -> portPage--);
        after = button(edit, 170, 126, 20, ">", "Next ports", () -> portPage++);
        button(edit, 193, 126, 91, "Back", "Return to the supply list.", this::switchPage);
        sync();
    }

    private int row(double x, double y) {
        if (editing || x < 135 || x >= 285 || y < 41 || y >= 131) return -1;
        int i = (int)(y - 41) / 18;
        return i + menu.offset() < menu.rows() ? i : -1;
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx - leftPos >= 135 && my - topPos >= 20 && my - topPos < 144) {
            if (editing) portPage = Math.clamp(portPage + (dy > 0 ? -1 : 1), 0, (menu.config().ports() - 1) / 5);
            else send(dy > 0 ? PREV : NEXT);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int i = row(event.x() - leftPos, event.y() - topPos);
        if (i >= 0 && (event.button() == 0 || event.button() == 1)) {
            boolean right = event.button() == 1;
            if (!menu.getCarried().isEmpty()) send((right ? SINGLE : INTO) + i);
            else if (minecraft.hasShiftDown()) {
                int index = i + menu.offset();
                send((twice && lastTake == index ? ALL : SHIFT) + i);
                lastTake = index;
            } else send((right ? HALF : TAKE) + i);
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    private static void label(Button b, String value) {
        if (!b.getMessage().getString().equals(value)) b.setMessage(Component.literal(value));
    }

    private void sync() {
        var c = menu.config();
        var k = c.kind();
        if (selected != c || menu.busy()) { confirmUntil = 0; selected = c; }
        if (menu.busy()) editing = false;
        for (var b : main) b.visible = !editing;
        for (var b : edit) b.visible = editing;
        if (!editing) {
            settings.active = !menu.busy();
            verify.active = menu.enabled() && !menu.busy();
            start.active = menu.busy() || menu.enabled() && (menu.missing() == 0 || menu.status() == Status.PAUSED || menu.status() == Status.DONE);
            remove.active = menu.enabled() && menu.status() == Status.DONE;
            prev.active = menu.offset() > 0;
            next.active = menu.offset() + 5 < menu.rows();
            label(remove, confirmUntil > net.minecraft.util.Util.getMillis() ? "Confirm removal" : "Dismantle");
            label(start, menu.busy() ? "Stop" : menu.status() == Status.PAUSED ? "Resume" : "Build");
            label(preview, ConstructorRenderer.active(menu.pos) ? "Hide" : "Preview");
            return;
        }
        portPage = Math.clamp(portPage, 0, (c.ports() - 1) / 5);
        boolean refinery = k == Kind.REFINERY;
        before.visible = after.visible = !refinery;
        before.active = portPage > 0;
        after.active = (portPage + 1) * 5 < c.ports();
        for (int i = 0; i < ports.length; i++) {
            int n = portPage * 5 + i;
            ports[i].visible = !refinery && n < c.ports();
            ports[i].active = k.modeCount() > 1;
            if (n < c.ports()) label(ports[i], "Port " + (n + 1) + "   " + k.modeName(c.mode(n)));
        }
        for (int i = 1; i < minus.length; i++) {
            minus[i].active = plus[i].active = switch (i) {
                case 1 -> !k.fixed() && k != Kind.EVAPORATION;
                case 2 -> !k.fixed();
                case 3 -> !k.square();
                case 6 -> refinery || k == Kind.MATRIX && c.has(FILL);
                default -> true;
            };
        }
        flags[0].visible = !refinery;
        flags[1].visible = k == Kind.MATRIX;
        flags[2].visible = refinery || k == Kind.FISSION || k == Kind.FUSION;
        flags[3].visible = k == Kind.TURBINE;
        label(flags[0], c.has(GLASS) ? "Glass" : "Solid");
        label(flags[1], c.has(FILL) ? "Filled" : "Empty");
        label(flags[2], refinery ? c.has(LOGIC) ? "Quantum" : "Port only" : c.has(LOGIC) ? "Logic on" : "Logic off");
        label(flags[3], c.has(CONDENSE) ? "Condense" : "Dry");
    }

    private String summary() {
        if (!menu.enabled()) return "Feature disabled";
        if (menu.obstructions() > 0 && menu.status() == Status.BLOCKED) return menu.obstructions() + " blocked";
        if (menu.status() == Status.IDLE && menu.missing() > 0) return "Need " + menu.missing() + " items";
        return menu.status().label;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        sync();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos, i = row(x, y);
        String hint = "";
        if (i >= 0) {
            hint = new ItemStack(menu.item(i)).getHoverName().getString() + ". " + menu.built(i) + " in place, "
                    + menu.stock(i) + " stored, " + menu.goal(i) + " total required. Click to transfer. Right-click deposits one or takes half. Shift-double-click retrieves all that fits.";
        } else if (x > 185 && y < 20) hint = menu.energy() + " / 4000000 JE. " + menu.cost() + " JE per new block.";
        else if (!editing && x < 129 && y >= 20 && y <= 90) {
            var p = menu.problem();
            hint = summary() + ". " + (p == null ? "" : "Check " + p.toShortString() + ". ")
                    + menu.missing() + " items missing. Check counts existing blocks for free.";
        }
        if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        g.fill(x + 200, y + 7, x + 285, y + 16, 0xff303238);
        g.fill(x + 201, y + 8, x + 201 + 83 * menu.energy() / 4000000, y + 15, 0xff51c392);
        if (editing) {
            panel(g, "inner_screen", x + 6, y + 20, 139, 124);
            panel(g, "inner_screen", x + 146, y + 37, 141, 86);
            return;
        }
        panel(g, "inner_screen", x + 6, y + 20, 124, 69);
        panel(g, "inner_screen", x + 133, y + 39, 154, 105);
        g.fill(x + 12, y + 66, x + 124, y + 69, 0xff3a4446);
        g.fill(x + 12, y + 66, x + 12 + (112 * menu.progress() / Math.max(1, menu.total())), y + 69, AQUA);
        for (int i = 0; i < 5 && menu.offset() + i < menu.rows(); i++) {
            int top = y + 41 + i * 18;
            g.fill(x + 135, top, x + 285, top + 17, row(mx - x, my - y) == i ? 0xff235055 : 0xff242c30);
            g.item(new ItemStack(menu.item(i)), x + 137, top);
        }
    }

    private void text(GuiGraphicsExtractor g, String label, int x, int y, int color, int max) {
        if (font.width(label) > max) label = font.plainSubstrByWidth(label, max - font.width("..")) + "..";
        g.text(font, label, x, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        text(g, title.getString(), 9, 8, INK, 188);
        g.text(font, "Charge", 10, 156, INK, false);
        g.text(font, menu.cost() + " JE", 8, 195, INK, false);
        g.text(font, "per block", 8, 206, INK, false);
        g.text(font, menu.speed() + " / tick", 8, 219, INK, false);
        g.text(font, "Speed", 251, 167, INK, false);
        g.text(font, "Energy", 248, 194, INK, false);
        g.text(font, "Muffle", 250, 221, INK, false);
        var c = menu.config();
        if (editing) {
            String[] labels = {c.kind().label, "Width   " + c.width(), "Height   " + c.height(), "Depth   " + c.depth(),
                    "Gap   " + c.gap(), "Ports   " + c.ports(), c.kind() == Kind.MATRIX && c.has(FILL) ? TIERS[c.tier()] : "Tier   -"};
            if (c.kind() == Kind.REFINERY) {
                labels[5] = "Boosters   " + c.ports();
                labels[6] = "Level   x" + (c.tier() + 1);
                text(g, "Five inputs", 154, 47, AQUA, 126);
                text(g, "Ore on the left", 154, 60, WHITE, 126);
                text(g, "Gas, water, JE at back", 154, 73, WHITE, 126);
                text(g, "Output on the right", 154, 86, WHITE, 126);
            }
            for (int i = 0; i < labels.length; i++) {
                int w = Math.min(96, font.width(labels[i]));
                text(g, labels[i], 75 - w / 2, 27 + i * 17, i == 0 ? AQUA : minus[i].active ? WHITE : MUTED, 96);
            }
            if (c.ports() - portPage * 5 <= 3) {
                text(g, "Builds " + menu.facing().getOpposite().getName() + " of unit", 154, 98, MUTED, 126);
                text(g, "Changes save as you go", 154, 110, MUTED, 126);
            }
            return;
        }
        text(g, c.kind().label, 12, 26, AQUA, 112);
        text(g, c.width() + " x " + c.height() + " x " + c.depth() + "   " + menu.facing().getOpposite().getName(), 12, 40, WHITE, 112);
        text(g, menu.progress() + " / " + menu.total() + " blocks", 12, 54, WHITE, 112);
        text(g, summary(), 12, 74, menu.problem() != null || !menu.enabled() ? RED
                : menu.missing() > 0 || menu.status() == Status.POWER ? GOLD : AQUA, 112);
        text(g, "Supply  " + (menu.offset() / 5 + 1) + " / " + Math.max(1, (menu.rows() + 4) / 5), 136, 26, INK, 107);
        for (int i = 0; i < 5 && menu.offset() + i < menu.rows(); i++) {
            String name = new ItemStack(menu.item(i)).getHoverName().getString()
                    .replace("Superheating Element", "Superheater")
                    .replace("Thermal Evaporation ", "Evap. ").replace("Induction ", "Ind. ");
            int need = Math.max(0, menu.goal(i) - menu.built(i));
            String amount = menu.stock(i) + "/" + need;
            int left = 282 - font.width(amount), y = 46 + 18 * i;
            text(g, name, 155, y, WHITE, left - 158);
            g.text(font, amount, left, y, menu.stock(i) < need ? GOLD : AQUA, false);
        }
        text(g, "Shift-click to supply blocks", 139, 133, MUTED, 144);
    }
}
