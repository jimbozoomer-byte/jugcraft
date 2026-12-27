package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.ReactorLogic.Mode;
import io.github.jimbozoomer.jugcraft.juganism.ReactorLogicMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

/** The strip is the signal at this adapter. Other adapters may also pause the reactor. */
public final class ReactorLogicScreen extends AbstractContainerScreen<ReactorLogicMenu> {
    private static final int INK = 0xff34393b, GREEN = 0xff87f6bf, AMBER = 0xffffcc66, LIGHT = 0xffcee0ee;
    private static final Mode[] OPTIONS = Mode.values();
    private final Button[] choices = new Button[OPTIONS.length];

    public ReactorLogicScreen(ReactorLogicMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 224, 202);
    }

    private String label(Mode mode) {
        return switch (mode) {
            case STOP -> "Stop when powered";
            case ACTIVATION -> "Activation";
            case DISABLED -> "Disabled";
            case DEPLETED -> "Insufficient fuel";
            case THRESHOLD -> menu.fusion ? "Ready for ignition" : "Critical waste";
        };
    }

    private String detail(Mode mode) {
        return switch (mode) {
            case STOP -> "A signal pauses fuel use. Turn it off to allow operation.";
            case ACTIVATION -> "Requires both a signal and a manual start at the reactor.";
            case DISABLED -> "Ignore redstone at this adapter. Other adapters still apply.";
            case DEPLETED -> "Send strength 15 outward when fuel is too low for the next cycle.";
            case THRESHOLD -> menu.fusion
                    ? "Signal when the starter, laser charge, fuel and output space are ready."
                    : "Send strength 15 outward when the waste tank reaches 90% capacity.";
        };
    }

    private static int row(Mode mode) { return 85 + mode.ordinal() * 20 + (mode.output() ? 8 : 0); }

    @Override protected void init() {
        super.init();
        for (var mode : OPTIONS) {
            var button = Button.builder(Component.literal(label(mode)), b -> {
                if (minecraft.gameMode != null)
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode.ordinal());
            }).bounds(leftPos + 70, topPos + row(mode), 144, 19).build();
            button.setTooltip(Tooltip.create(Component.literal(detail(mode))));
            choices[mode.ordinal()] = addRenderableWidget(button);
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        for (var mode : OPTIONS) choices[mode.ordinal()].active = menu.mode() != mode;
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 23, 208, 56);
        g.item((menu.fusion ? Juganism.fusionLogic : Juganism.fissionLogic).asItem().getDefaultInstance(), x + 10, y + 4);
        for (int i = 0; i < 15; i++) {
            int start = x + 15 + i * 13;
            g.fill(start, y + 48, start + 11, y + 54, i < menu.signal() ? 0xffec5252 : 0xff29343f);
        }
        g.fill(x + 10, y + 148, x + 214, y + 149, 0xff787979);
        int selected = y + row(menu.mode());
        g.fill(x + 62, selected + 2, x + 66, selected + 17, 0xff147054);
    }

    private String status(Mode mode, int signal) {
        if (mode == Mode.DISABLED) return "This adapter ignores redstone";
        if (signal < 0) return mode.output() ? "Waiting for reactor reading" : "Waiting for nearby chunks";
        if (mode.output()) return signal == 0 ? "Signal off" : "Sending signal outside";
        if ((signal > 0) == (mode == Mode.STOP)) return "This adapter blocks operation";
        return "Clear here. Start at reactor";
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 31, 8, INK, false);
        var mode = menu.mode();
        int signal = menu.signal();
        g.text(font, label(mode), 15, 31, LIGHT, false);
        String value = signal < 0 ? "--" : Integer.toString(signal);
        g.text(font, value, 208 - font.width(value), 31, signal > 0 ? AMBER : LIGHT, false);
        g.text(font, status(mode, signal), 15, 62, signal < 0 || mode.output() ? LIGHT :
                ((signal > 0) == (mode == Mode.STOP) ? AMBER : GREEN), false);
        g.text(font, "Control", 12, 91, INK, false);
        g.text(font, "Monitor", 12, 159, INK, false);
    }
}
