package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.juganism.SteamMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;

public final class SteamScreen extends GaugeScreen<SteamMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffeff3f3, GOLD = 0xffffcb79;
    private static final int[] TURBINE = {30, 208}, BOILER = {21, 217, 55, 183};

    public SteamScreen(SteamMenu menu, Inventory player, Component title) {
        super(menu, player, title, 238, 229);
    }
    @Override int[] gaugeCenters() { return menu.turbine() ? TURBINE : BOILER; }
    @Override int fillButton() { return SteamMenu.FILL; }
    @Override int gaugeTop() { return 30; }
    private boolean steam(int tank) { return menu.turbine() == (tank == 0); }
    private String label(int tank) {
        return switch (tank) {
            case 2 -> "Hot Na";
            case 3 -> "Na";
            default -> steam(tank) ? "Steam" : "Water";
        };
    }
    private net.minecraft.world.level.material.Fluid fluid(int tank) {
        return switch (tank) {
            case 2 -> PetroFluids.GASES.get("superheated_sodium").fluid();
            case 3 -> PetroFluids.GASES.get("sodium").fluid();
            default -> steam(tank) ? PetroFluids.STEAM.fluid() : Fluids.WATER;
        };
    }
    private int tankAt(int x) {
        for (int i = 0; i < gaugeCenters().length; i++)
            if (Math.abs(x - gaugeCenters()[i]) <= 16) return i;
        return -1;
    }

    private static String millibuckets(int mb) {
        if (mb < 10_000) return Integer.toString(mb);
        int divisor = mb < 1_000_000 ? 1_000 : 1_000_000;
        String suffix = divisor == 1_000 ? "k" : "M";
        int whole = mb / divisor;
        if (whole >= 100 || mb % divisor == 0) return whole + suffix;
        int places = whole >= 10 ? 10 : 100;
        int tail = (int)((long)(mb % divisor) * places / divisor);
        return whole + "." + (tail < 10 && places == 100 ? "0" : "") + tail + suffix;
    }
    private static String compact(long value, String unit) {
        if (value < 10_000) return value + " " + unit;
        if (value < 1_000_000) return value / 1000 + " k" + unit;
        if (value < 1_000_000_000) return value / 1_000_000 + " M" + unit;
        return value / 1_000_000_000 + " G" + unit;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (y < 16 || y > 128 || x < 7 || x > 231) return;
        String tip;
        if (y >= 108) {
            tip = menu.turbine() ? "Steam enters through valves. Vents return condensed water."
                    : "Configurator cycles water, steam, hot sodium in and sodium out.";
        } else if (tankAt(x) >= 0) {
            int tank = tankAt(x);
            String name = tank == 2 ? "Superheated Sodium" : tank == 3 ? "Sodium return" : label(tank);
            if (menu.selectedGauge() == tank) name += " (this valve)";
            tip = String.format(Locale.ROOT, "%s   %,d / %,d mB", name, menu.amount(tank), menu.capacity(tank));
        } else if (menu.turbine()) {
            tip = y < 55 ? menu.coils() + " coils   " + menu.vents() + " vents   " + menu.condensers() + " condensers"
                    : String.format(Locale.ROOT, "%,d / %,d JE    %,d JE/t", menu.energy(), menu.maxEnergy(), menu.generated());
        } else {
            tip = String.format(Locale.ROOT, "Boils above 373.15 K   Element limit %,d mB/t", menu.limit());
        }
        g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        int margin = menu.turbine() ? 57 : 71;
        panel(g, "inner_screen", x + margin, y + 21, imageWidth - margin * 2, 79);
        panel(g, "inner_screen", x + 7, y + 108, imageWidth - 14, 18);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        for (int i = 0; i < gaugeCenters().length; i++) {
            int cx = x + gaugeCenters()[i];
            GasProcessScreen.gauge(g, cx, y + 2, menu.amount(i), menu.capacity(i), fluid(i));
            if (menu.selectedGauge() == i)
                g.fill(cx - 9, y + 27, cx + 9, y + 29, 0xff299778);
        }
        if (menu.turbine() && menu.maxEnergy() > 0) {
            g.fill(x + 65, y + 89, x + 173, y + 93, 0xff37474a);
            int width = Math.clamp(menu.energy() * 108 / menu.maxEnergy(), 0, 108);
            g.fill(x + 65, y + 89, x + 65 + width, y + 93, MINT);
        }
    }

    private String status() {
        if (menu.amount(0) == 0) return menu.turbine() ? "Supply steam" : "Supply water";
        if (menu.turbine()) {
            if (menu.energy() >= menu.maxEnergy()) return "Connect an energy sink";
            if (menu.condensers() == 0) return "Fit a condenser to reclaim water";
            if (menu.amount(1) >= menu.capacity(1)) return "Losing water - pipe the vent";
            if (menu.blades() > menu.coils() * 4) return "Fit more coils above the shaft";
            return menu.flow() == 0 ? "Waiting for steam" : "Generating power";
        }
        if (menu.amount(1) >= menu.capacity(1)) return "Drain steam";
        if (menu.amount(2) > 0 && menu.amount(3) >= menu.capacity(3)) return "Drain the sodium return";
        if (menu.temperature() < 373.2) return "Heat past 373.15 K";
        return menu.flow() == 0 ? "Warming" : "Boiling water";
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 119, 6, title.getString(), INK);
        for (int i = 0; i < gaugeCenters().length; i++) {
            center(g, gaugeCenters()[i], 17, label(i), INK);
            center(g, gaugeCenters()[i], 93, millibuckets(menu.amount(i)), INK);
        }
        center(g, 119, 28, menu.size(), BRIGHT);
        center(g, 119, 44, menu.turbine() ? "Blades   " + menu.blades() + " / " + Math.min(menu.coils() * 4, 28)
                : "Elements   " + menu.parts(), BRIGHT);
        center(g, 119, 60, menu.turbine() ? compact(menu.generated(), "JE/t")
                : String.format(Locale.ROOT, "%.1f K", menu.temperature()), GOLD);
        center(g, 119, 76, menu.flow() + " mB/t", MINT);
        boolean recovering = !menu.turbine() || (menu.condensers() > 0 && menu.amount(1) < menu.capacity(1)
                && menu.blades() <= menu.coils() * 4);
        center(g, 119, 113, status(), menu.flow() > 0 && recovering ? MINT : GOLD);
        g.text(font, playerInventoryTitle, 39, 133, INK, false);
    }
}
