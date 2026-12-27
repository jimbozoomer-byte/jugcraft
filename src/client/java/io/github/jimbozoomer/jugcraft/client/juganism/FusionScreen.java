package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.juganism.FusionMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class FusionScreen extends GaugeScreen<FusionMenu> {
    private static final int[] CENTERS = {18, 43, 68, 222, 250};
    private static final String[] SHORT = {"D", "T", "D-T", "H2O", "Vap."};
    private static final String[] NAMES = {"Deuterium", "Tritium", "D-T Fuel", "Water", "Steam"};
    private static final int INK = 0xff34383a, MINT = 0xff7ceec4, BRIGHT = 0xffeff5fc, LILAC = 0xffcaafff;
    private final Fluid[] fluids = {PetroFluids.GASES.get("deuterium").fluid(), PetroFluids.GASES.get("tritium").fluid(),
            PetroFluids.GASES.get("fusion_fuel").fluid(), Fluids.WATER, PetroFluids.STEAM.fluid()};
    private Button power, mode, up, down;

    public FusionScreen(FusionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 272, 233);
    }

    @Override int[] gaugeCenters() { return CENTERS; }
    @Override int gaugeTop() { return 31; }
    @Override int fillButton() { return FusionMenu.FILL; }

    private Button control(int id, String label, int x, int width) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + 112, width, 18).build());
    }
    @Override protected void init() {
        super.init();
        power = control(1, "", 8, 55);
        down = control(2, "-", 68, 18);
        up = control(3, "+", 163, 18);
        mode = control(0, "", 186, 78);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        power.setMessage(Component.literal(menu.enabled() ? "Pause" : "Start"));
        mode.setMessage(Component.literal(!menu.isPort() ? "Controller" : menu.output() ? "Output" : "Intake"));
        mode.active = menu.isPort();
        up.active = menu.rate() < 98;
        down.active = menu.rate() > 2;
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        int x = mx - leftPos, y = my - topPos;
        if (x < 7 || x >= 265 || y < 16 || y > 130) return;
        String tip = "";
        for (int i = 0; i < 5; i++) if (Math.abs(x - CENTERS[i]) <= 11 && y < 105)
            tip = String.format(Locale.ROOT, "%s   %,d / %,d mB", NAMES[i], menu.amount(i), menu.capacity(i));
        if (y >= 110 && x >= 186) tip = menu.isPort() ? "Intake for fuel and water. Output for JE and steam."
                : "Open a port to change its direction.";
        else if (y >= 110 && x >= 68) tip = "Maximum fuel used each tick. D and T mix in pairs.";
        else if (x >= 83 && x < 207 && y < 108) {
            if (y < 50) tip = String.format(Locale.ROOT, "Stored   %,d / 1,000,000,000 JE", menu.stored());
            else if (y < 81) tip = menu.primed() ? "Ready. Pausing preserves the start charge."
                    : !menu.fitted() ? "Use a Hohlraum on a port."
                    : String.format(Locale.ROOT, "Laser Focus Matrix   %,d / 1,000,000 JE", menu.charge());
            else tip = String.format(Locale.ROOT, "Generating %,d JE/t using %d mB/t", menu.power(), menu.last());
        }
        if (!tip.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 83, y + 18, 124, 88);
        panel(g, "inner_screen", x + 88, y + 112, 73, 18);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        for (int i = 0; i < 5; i++)
            GasProcessScreen.gauge(g, x + CENTERS[i], y + 3, menu.amount(i), menu.capacity(i), fluids[i]);
        bar(g, x + 93, y + 44, menu.stored(), 1_000_000_000, MINT);
        bar(g, x + 93, y + 71, menu.primed() ? 1_000_000 : menu.charge(), 1_000_000, LILAC);
    }
    private void bar(GuiGraphicsExtractor g, int x, int y, int n, int full, int color) {
        g.fill(x, y, x + 104, y + 4, 0xff404649);
        if (n > 0) g.fill(x, y, x + (int)Math.ceilDiv(n * 104L, full), y + 4, color);
    }
    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 136, 6, title.getString(), INK);
        for (int i = 0; i < 5; i++) {
            center(g, CENTERS[i], 18, SHORT[i], INK);
            center(g, CENTERS[i], 95, menu.amount(i) / (menu.capacity(i) / 100) + "%", INK);
        }
        center(g, 145, 23, menu.status(), menu.last() > 0 ? MINT : 0xffffc973);
        center(g, 145, 34, String.format(Locale.ROOT, "%,d JE", menu.stored()), BRIGHT);
        center(g, 145, 57, menu.primed() ? "Primed" : menu.fitted() ? "Laser " + menu.charge() / 10000 + "%"
                : "No Hohlraum", LILAC);
        center(g, 145, 86, String.format(Locale.ROOT, "+%,d JE/t", menu.power()), MINT);
        center(g, 124, 117, menu.rate() + " mB/t", BRIGHT);
        g.text(font, playerInventoryTitle, 55, 139, INK, false);
    }
}
