package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.RefineryEntity;
import io.github.jimbozoomer.jugcraft.juganism.RefineryMenu;
import io.github.jimbozoomer.jugcraft.juganism.RefineryRecipes;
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
import static io.github.jimbozoomer.jugcraft.juganism.RefineryMenu.*;

public final class RefineryScreen extends AbstractContainerScreen<RefineryMenu> {
    private static final int INK = 0xff303939, TEXT = 0xffe9efea, FAINT = 0xffa7babe, TEAL = 0xff72ecd3,
            AMBER = 0xffffc973, BAD = 0xffff8b78;
    private static final String[] TABS = {"Run", "Tanks", "Link", "Stats"};
    private static final String[] MATERIAL = {"Oxygen", "Hydrogen chloride", "Sulfuric acid", "Water"};
    private static final int[] COLOR = {0xff8ad7f4, 0xffcef289, 0xffffbf51, 0xff598dec};
    private final Button[] tabs = new Button[4], levels = new Button[5];
    private Button always, power, route, prev, next, check;
    private int page;

    public RefineryScreen(RefineryMenu menu, Inventory inv, Component title) { super(menu, inv, title, 270, 235); }

    private Button button(int x, int y, int w, String label, String tip, Runnable run) {
        var b = Button.builder(Component.literal(label), ignored -> run.run()).bounds(leftPos + x, topPos + y, w, 16).build();
        if (!tip.isEmpty()) b.setTooltip(Tooltip.create(Component.literal(tip)));
        return addRenderableWidget(b);
    }
    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < 4; i++) {
            int n = i;
            tabs[i] = button(119 + i * 37, 4, 36, TABS[i], "", () -> { page = n; setFocused(null); sync(); });
        }
        for (int i = 0; i < levels.length; i++) {
            int tier = i + 1;
            levels[i] = button(15 + i * 32, 66, 29, "", "", () -> send(tier));
        }
        always = button(182, 40, 75, "", "Allow lower tiers if supplies run short. Never falls below x2 unless you choose x1.", () -> send(FALLBACK));
        power = button(182, 59, 75, "", "Redstone at the Controller. Ignore, require power or require no power.", () -> send(SIGNAL));
        check = button(182, 78, 75, "Check", "Inspect every position without loading chunks.", () -> send(CHECK));
        route = button(14, 49, 113, "", "Choose the owner's private network. The physical port takes any overflow.", () -> send(ROUTE));
        prev = button(141, 49, 20, "<", "Previous frequency", () -> send(PREV));
        next = button(236, 49, 20, ">", "Next frequency", () -> send(NEXT));
        sync();
    }
    private static void label(Button b, String text) {
        if (!b.getMessage().getString().equals(text)) b.setMessage(Component.literal(text));
    }
    private void sync() {
        for (int i = 0; i < tabs.length; i++) tabs[i].active = page != i;
        for (int i = 0; i < levels.length; i++) {
            levels[i].visible = page == 0;
            label(levels[i], (i + 1 == menu.level() ? "*" : "") + "x" + (i + 1));
        }
        always.visible = power.visible = check.visible = page == 0;
        label(always, menu.fallback() ? "Always on" : "Always off");
        label(power, switch (menu.signal()) { case 1 -> "Signal high"; case 2 -> "Signal low"; default -> "Ignore wire"; });
        route.visible = prev.visible = next.visible = page == 2;
        route.active = menu.module();
        prev.active = next.active = menu.module() && menu.route() != RefineryEntity.Route.OFF;
        label(route, switch (menu.route()) { case QUANTUM -> "Entangloporter"; case QIO -> "QIO"; default -> "Local port"; });
    }

    private static String number(long n) { return String.format(Locale.ROOT, "%,d", n); }
    private void text(GuiGraphicsExtractor g, String label, int x, int y, int color, int max) {
        if (font.width(label) > max) label = font.plainSubstrByWidth(label, max - font.width("..")) + "..";
        g.text(font, label, x, y, color, false);
    }
    private void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, int amount, int limit, int color) {
        g.fill(x, y, x + w, y + h, 0xff132124);
        int n = (int)((long)w * amount / Math.max(1, limit));
        if (n > 0) g.fill(x, y, x + n, y + h, color);
    }
    private String missing(int tier) {
        if (tier == 1) return menu.canSmelt() ? "" : "No smelting recipe";
        var recipe = RefineryRecipes.recipe(null, menu.sample(), tier);
        if (recipe == null) return "No recipe";
        if (menu.sample().getCount() < recipe.input()) return "Needs " + recipe.input() + " ore";
        for (int i = 0; i < 4; i++) if (recipe.dose(i) > menu.mb(i))
            return "Add " + number(recipe.dose(i) - menu.mb(i)) + " mB " + MATERIAL[i].toLowerCase(Locale.ROOT);
        return "";
    }

    private String detail(int tier) {
        var sample = menu.sample();
        String prefix = menu.selected() < 0 ? "Example   " : "";
        var recipe = RefineryRecipes.recipe(null, sample, tier);
        String result = recipe == null ? "Smelt one " + sample.getHoverName().getString()
                : recipe.input() + " " + sample.getHoverName().getString() + " to " + recipe.amount() + " "
                    + new ItemStack(recipe.output()).getHoverName().getString();
        StringBuilder b = new StringBuilder(prefix + result + ". " + RefineryRecipes.ticks(tier, menu.speed()) + " ticks.");
        if (recipe != null) for (int i = 0; i < 4; i++) if (recipe.dose(i) > 0)
            b.append(" ").append(MATERIAL[i]).append(" ").append(number(recipe.dose(i))).append(" mB.");
        var need = missing(tier);
        if (!need.isEmpty()) b.append(" ").append(need).append(".");
        return b.toString();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        sync();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String tip = "";
        if (page == 0 && y >= 65 && y < 88 && x >= 15 && x < 175) tip = detail((x - 15) / 32 + 1);
        if (page == 1 && y >= 42 && y < 102 && x > 7 && x < 261) {
            int i = (y - 42) / 15;
            tip = MATERIAL[i] + "   " + number(menu.mb(i)) + " / " + number(RefineryEntity.capacity(i))
                    + " mB. " + (i == 3 ? "Mechanical Pipe to Fluids." : "Pressurized Tube to Gases.");
        }
        if (x > 7 && x < 263 && y >= 101 && y < 118) tip = number(menu.energy()) + " / "
                + number(RefineryEntity.ENERGY) + " JE. Each input costs 10,000 JE at any speed.";
        if (menu.quantity() > 0 && x >= 216 && x < 264 && y >= 122 && y < 143)
            tip = number(menu.quantity()) + " " + menu.result().getHoverName().getString() + " in this batch.";
        if (!tip.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        panel(g, "inner_screen", x + 6, y + 22, 258, 96);
        g.fill(x + 12, y + 37, x + 258, y + 38, 0xff364448);
        bar(g, x + 14, y + 106, 146, 5, menu.energy(), RefineryEntity.ENERGY, TEAL);
        if (menu.quantity() > 0) g.item(menu.result(), x + 219, y + 124);
        if (menu.selected() >= 0) g.fill(x + 54 + 18 * menu.selected(), y + 141, x + 70 + 18 * menu.selected(), y + 143, 0xff1c796e);
        if (page == 0) {
            bar(g, x + 15, y + 54, 157, 4, menu.progress(), menu.duration(), AMBER);
            for (int i = 0; i < 5; i++) {
                int left = x + 15 + i * 32;
                int color = menu.running() == i + 1 ? AMBER : !missing(i + 1).isEmpty() ? 0xffa44640 : 0xff339d7b;
                g.fill(left, y + 83, left + 29, y + 86, color);
            }
        } else if (page == 1) {
            for (int i = 0; i < 4; i++)
                bar(g, x + 114, y + 44 + i * 15, 64, 7, menu.mb(i), RefineryEntity.capacity(i), COLOR[i]);
        }
    }

    private void home(GuiGraphicsExtractor g) {
        var state = menu.status();
        String message = switch (state) {
            case WAIT -> "Waiting for x" + menu.level();
            case RUNNING -> "Running at x" + menu.running();
            case OFFLINE -> menu.fault();
            default -> state.label;
        };
        int tint = state == RefineryEntity.Status.RUNNING ? TEAL : state == RefineryEntity.Status.IDLE ? TEXT : AMBER;
        text(g, message, 14, 42, tint, 119);
        if (menu.duration() > 0)
            text(g, 100 * menu.progress() / menu.duration() + "%", 139, 42, TEXT, 33);
        String detail;
        if (!menu.formed()) detail = menu.problem() == null ? "Check the frame" : menu.problem().toShortString();
        else if (state == RefineryEntity.Status.WAIT) detail = missing(menu.level());
        else if (state == RefineryEntity.Status.OUTPUT) detail = "Add output or choose Link";
        else if (menu.draw() > 0) detail = number(menu.draw()) + " JE/t";
        else detail = menu.speed() + " / 8 Accelerators";
        text(g, detail, 15, 91, FAINT, 160);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        text(g, "Ore Refinery", 9, 8, INK, 104);
        text(g, "Ore", 25, 128, INK, 26);
        if (menu.quantity() > 0) text(g, String.valueOf(menu.quantity()), 237, 128, INK, 29);
        text(g, number(menu.energy()) + " JE", 167, 104, TEAL, 92);
        String heading = switch (page) {
            case 0 -> "Maximum x" + menu.level();
            case 1 -> "Supply tanks";
            case 2 -> "Quantum Module";
            default -> "Production totals";
        };
        text(g, heading, 14, 28, TEXT, 132);
        String tag = menu.formed() ? "Online" : "Not formed";
        text(g, tag, 255 - font.width(tag), 28, menu.formed() ? TEAL : BAD, 110);
        switch (page) {
            case 0 -> home(g);
            case 1 -> {
                for (int i = 0; i < 4; i++) {
                    text(g, MATERIAL[i], 14, 43 + i * 15, COLOR[i], 98);
                    var amount = number(menu.mb(i)) + " mB";
                    text(g, amount, 255 - font.width(amount), 43 + i * 15, TEXT, 76);
                }
            }
            case 2 -> {
                text(g, "F" + (menu.frequency() + 1), 189, 53, TEAL, 38);
                text(g, !menu.module() ? "Fit a module above the Output Port" : !prev.active ? "Private link off"
                        : menu.linked() ? "Private link ready" : "No destination online", 15, 73, menu.linked() ? TEAL : AMBER, 242);
                text(g, menu.output() ? "Overflow goes to the Output Port" : "No local output", 15, 88, FAINT, 242);
            }
            default -> {
                long[] values = {menu.processed(), menu.produced(), menu.spent(), menu.speed()};
                String[] captions = {"Ore processed", "Items delivered", "JE spent", "Accelerators"};
                for (int i = 0; i < 4; i++) {
                    text(g, captions[i], 15, 43 + i * 15, FAINT, 108);
                    String value = number(values[i]);
                    text(g, value, 255 - font.width(value), 43 + i * 15, TEXT, 130);
                }
            }
        }
    }
}
