package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.JumpMenu;
import io.github.jimbozoomer.jugcraft.juganism.TeleporterMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import static io.github.jimbozoomer.jugcraft.juganism.JumpMenu.*;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;



public final class JumpScreen extends AbstractContainerScreen<JumpMenu> {
    private static final int INK = 0xff343a3c, AQUA = 0xff76ebcd, GOLD = 0xffffca75,
            WHITE = 0xfff1f9fa, MUTED = 0xffa9b9be;
    private final Button[] tabs = new Button[3], gates = new Button[16];
    private final EditBox[] coords = new EditBox[3];
    private final String[] input = {"0", "0", "0"};
    private Button check, jump, here, last, surface, prev, next;
    private List<ResourceKey<Level>> worlds = List.of();
    private int tab, chosen = -1, dimension = -1;
    private boolean highest, dirty = true, initialized;
    private int stale;

    public JumpScreen(JumpMenu menu, Inventory inv, Component title) { super(menu, inv, title, 276, 198); }

    @Override protected void init() {
        super.init();
        if (minecraft.getConnection() != null) worlds = TeleporterMenu.ordered(minecraft.getConnection().levels());
        if (!initialized && minecraft.player != null) {
            var pos = minecraft.player.blockPosition();
            input[0] = "" + pos.getX();
            input[1] = "" + pos.getY();
            input[2] = "" + pos.getZ();
            dimension = worlds.indexOf(minecraft.player.level().dimension());
            initialized = true;
        }
        tabs[0] = button(8, 23, 80, "Gate", "Nearest clear personal gate on this frequency.", () -> select(GATE));
        tabs[1] = button(90, 23, 97, "Coordinates", "Check a destination before paying.", () -> select(COORDS));
        tabs[2] = button(189, 23, 79, "Random", "Search in this world. Only the jump costs JE.", () -> select(RANDOM));
        for (int i = 0; i < gates.length; i++) {
            int n = i;
            gates[i] = button(10 + 32 * (i % 8), 54 + 18 * (i / 8), 30, "F" + (i + 1),
                    "Select a personal frequency. A light indicates a loaded gate.", () -> { invalidate(); chosen = n; });
        }
        for (int i = 0; i < 3; i++) {
            int axis = i;
            var field = new EditBox(font, leftPos + 23 + 85 * i, topPos + 72, 70, 15,
                    Component.literal("XYZ".substring(i, i + 1)));
            field.setMaxLength(9);
            field.setValue(input[i]);
            field.setResponder(value -> { input[axis] = value; invalidate(); });
            coords[i] = addRenderableWidget(field);
        }
        prev = button(10, 47, 16, "<", "Previous allowed dimension", () -> cycle(-1));
        next = button(134, 47, 16, ">", "Next allowed dimension", () -> cycle(1));
        here = button(152, 47, 42, "Here", "Use current position and dimension.", () -> {
            var p = minecraft.player.blockPosition();
            dimension = worlds.indexOf(minecraft.player.level().dimension());
            coords[0].setValue("" + p.getX());
            coords[1].setValue("" + p.getY());
            coords[2].setValue("" + p.getZ());
            invalidate();
        });
        surface = button(196, 47, 70, "Surface", "Use the highest ground instead of a fixed Y.", () -> {
            invalidate();
            highest = !highest;
            setFocused(null);
        });
        check = button(8, 94, 79, "Check", "Check the destination for free. A check lasts ten seconds.", this::check);
        last = button(89, 94, 68, "Last", "Check the last gate or coordinates again.", this::recall);
        jump = button(159, 94, 109, "Jump", "Travel to the checked position.", () -> {
            if (menu.token() != 0 && !dirty) send(JUMP, menu.token(), BlockPos.ZERO);
        });
        sync();
    }

    private Button button(int x, int y, int w, String name, String hint, Runnable action) {
        var b = Button.builder(Component.literal(name), ignored -> action.run())
                .bounds(leftPos + x, topPos + y, w, 16).build();
        b.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(b);
    }
    private void send(int op, int value, BlockPos pos) {
        ClientPlayNetworking.send(new Action(menu.containerId, op, value, pos.getX(), pos.getY(), pos.getZ(), highest));
    }
    private void invalidate() {
        if (!dirty) {
            stale = menu.token();
            send(CANCEL, 0, BlockPos.ZERO);
        }
        dirty = true;
    }
    private void select(int which) {
        invalidate();
        tab = which;
        setFocused(null);
        sync();
    }
    private void cycle(int delta) {
        invalidate();
        for (int i = 0; i < worlds.size(); i++) {
            dimension = Math.floorMod(dimension + delta, worlds.size());
            if (menu.selectable(dimension)) return;
        }
    }
    private BlockPos requested() {
        try {
            return new BlockPos(Integer.parseInt(input[0]), highest ? 0 : Integer.parseInt(input[1]), Integer.parseInt(input[2]));
        } catch (NumberFormatException e) { return null; }
    }
    private void check() {
        var at = tab == COORDS ? requested() : BlockPos.ZERO;
        if (at == null) return;
        dirty = false;
        stale = menu.token();
        send(tab, tab == GATE ? chosen : dimension, at);
    }
    private void recall() {
        if (menu.lastDimension() < 0) return;
        var at = menu.lastPosition();
        select(menu.lastChannel() < 0 ? COORDS : GATE);
        if (tab == GATE) chosen = menu.lastChannel();
        else {
            highest = false;
            dimension = menu.lastDimension();
            coords[0].setValue("" + at.getX());
            coords[1].setValue("" + at.getY());
            coords[2].setValue("" + at.getZ());
        }
        dirty = false;
        stale = menu.token();
        send(LAST, 0, BlockPos.ZERO);
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (tab == COORDS && event.input() != InputConstants.KEY_ESCAPE) {
            for (var field : coords) if (field.isFocused()) {
                if (event.input() == InputConstants.KEY_RETURN) { setFocused(null); if (check.active) check(); }
                else field.keyPressed(event);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private static void label(Button button, String text) {
        if (!button.getMessage().getString().equals(text)) button.setMessage(Component.literal(text));
    }

    private boolean quoted() { return !dirty && menu.token() != 0 && menu.token() != stale && menu.mode() == tab; }

    private void sync() {
        if (menu.synced() && chosen < 0) chosen = menu.channel();
        boolean waiting = !dirty && (menu.state() == State.LOADING || menu.state() == State.SCAN);
        for (int i = 0; i < 3; i++) {
            tabs[i].active = i != tab;
            coords[i].visible = tab == COORDS;
            coords[i].setEditable(i != 1 || !highest);
        }
        for (int i = 0; i < gates.length; i++) {
            gates[i].visible = tab == GATE;
            gates[i].active = chosen != i;
        }
        prev.visible = next.visible = surface.visible = here.visible = tab == COORDS;
        label(surface, highest ? "Surface on" : "Surface");
        check.active = menu.synced() && !waiting && (tab != COORDS || requested() != null && menu.selectable(dimension));
        label(check, tab == RANDOM ? "Search" : "Check");
        last.active = menu.synced() && menu.lastDimension() >= 0 && !waiting;
        jump.active = quoted() && menu.state() == State.READY;

    }

    private String world(int i) {
        if (i < 0 || i >= worlds.size()) return "Unknown";
        String s = worlds.get(i).identifier().getPath().replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String amount(int je) {
        if (je == 0) return "0 JE";
        if (je % 1_000_000 == 0) return je / 1_000_000 + "M JE";
        return String.format(Locale.ROOT, "%,d JE", je);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        sync();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        if (my >= topPos && my - topPos <= 21 && mx - leftPos > 164)
            g.setTooltipForNextFrame(font, Component.literal(String.format(Locale.ROOT, "%,d / 1,000,000,000 JE", menu.charge())), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 7, y + 41, 262, 50);
        panel(g, "inner_screen", x + 7, y + 114, 262, 60);
        g.fill(x + 178, y + 8, x + 266, y + 17, 0xff303238);
        int energy = (int)(86L * menu.charge() / 1_000_000_000);
        int left = (int)(86L * Math.max(0, menu.charge() - menu.cost(tab)) / 1_000_000_000);
        g.fill(x + 179, y + 9, x + 179 + energy, y + 16, GOLD);
        g.fill(x + 179, y + 9, x + 179 + left, y + 16, 0xff49b998);
        if (tab == GATE) for (int i = 0; i < gates.length; i++) {
            int a = x + 10 + 32 * (i % 8), b = y + 54 + 18 * (i / 8);
            if (i == chosen) g.fill(a - 1, b - 1, a + 31, b + 17, AQUA);
            if (menu.listed(i)) g.fill(a + 10, b + 16, a + 20, b + 17, GOLD);
        }
    }

    private void text(GuiGraphicsExtractor g, String value, int x, int y, int color, int max) {
        g.text(font, font.plainSubstrByWidth(value, max), x, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        text(g, title.getString(), 10, 9, INK, 165);
        if (tab == GATE) {
            text(g, "Personal frequencies", 13, 44, MUTED, 140);
            text(g, "Gold = loaded", 191, 44, GOLD, 75);
        } else if (tab == COORDS) {
            String name = world(dimension);
            text(g, name, 80 - Math.min(50, font.width(name) / 2), 51, menu.selectable(dimension) ? WHITE : GOLD, 100);
            for (int i = 0; i < 3; i++)
                text(g, "XYZ".substring(i, i + 1), 12 + i * 85, 76, i == 1 && highest ? MUTED : WHITE, 9);
        } else {
            text(g, "Random landing in this dimension", 15, 48, AQUA, 249);
            text(g, "1,000 to 8,000 blocks from here", 15, 62, WHITE, 249);
            text(g, "Up to eight attempts per search", 15, 76, MUTED, 249);
        }
        boolean ready = quoted();
        String state = dirty ? tab == COORDS && !menu.selectable(dimension) ? "Coordinates disabled here"
                : tab == RANDOM ? "Search for safe ground" : "Check before jumping" : menu.state().label;
        text(g, state, 14, 121, ready && menu.state() == State.READY ? AQUA : dirty ? WHITE : GOLD, ready ? 207 : 248);
        if (ready) text(g, menu.seconds() + "s", 240, 121, menu.seconds() <= 3 ? GOLD : MUTED, 22);
        String arrival = ready ? world(menu.dim()) + "   " + menu.at().toShortString()
                : !dirty && menu.mode() == RANDOM && (menu.state() == State.LOADING || menu.state() == State.SCAN)
                        ? "Attempt " + menu.attempt() + " of 8" : "Checking costs nothing";
        text(g, arrival, 14, 134, ready ? WHITE : MUTED, 248);
        text(g, "Battery   " + amount(menu.charge()), 14, 147, WHITE, 248);
        int fee = menu.cost(tab), left = menu.charge() - fee;
        text(g, fee == 0 ? "Free in creative" : "Jump   " + amount(fee) + "    "
                + (left < 0 ? "Need " + amount(-left) : "Left " + amount(left)), 14, 160, left < 0 ? GOLD : AQUA, 248);
        String saved = !menu.synced() || menu.lastDimension() < 0 ? "No previous destination" : menu.lastChannel() >= 0
                ? "Frequency F" + (menu.lastChannel() + 1) : world(menu.lastDimension()) + "   " + menu.lastPosition().toShortString();
        text(g, "Last   " + saved, 11, 181, INK, 254);
    }
}
