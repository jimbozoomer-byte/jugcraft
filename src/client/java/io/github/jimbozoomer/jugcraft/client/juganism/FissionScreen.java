package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.juganism.FissionMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;

public final class FissionScreen extends GaugeScreen<FissionMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffeff3f3, GOLD = 0xffffcb79;
    private static final int[] CENTERS = {25, 67, 217, 259};
    private static final String[] LABELS = {"Fuel", "Water", "Steam", "Waste"};
    private final Fluid[] fluids = {PetroFluids.GASES.get("fissile_fuel").fluid(), Fluids.WATER,
            PetroFluids.STEAM.fluid(), PetroFluids.GASES.get("nuclear_waste").fluid()};
    private Button power, lower, higher, cycle, coolant;

    public FissionScreen(FissionMenu menu, Inventory player, Component title) {
        super(menu, player, title, 284, 229);
    }
    @Override int fillButton() { return FissionMenu.FILL; }
    @Override int[] gaugeCenters() { return CENTERS; }
    @Override int gaugeTop() { return 30; }

    private Button control(String label, int x, int w, int id) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + 108, w, 18).build());
    }
    @Override protected void init() {
        super.init();
        coolant = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 4);
        }).bounds(leftPos + 95, topPos + 77, 94, 18).build());
        power = control("Start", 8, 67, 0);
        lower = control("-", 90, 19, 1);
        higher = control("+", 175, 19, 2);
        cycle = control("", 204, 72, 3);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        power.setMessage(Component.literal(menu.enabled() ? "Stop" : "Start"));
        cycle.setMessage(Component.literal("Port  " + menu.mode().title(menu.sodium())));
        coolant.setMessage(Component.literal(menu.sodium() ? "Coolant  Sodium" : "Coolant  Water"));
        coolant.active = menu.canSwitchCoolant();
        fluids[1] = menu.sodium() ? PetroFluids.GASES.get("sodium").fluid() : Fluids.WATER;
        fluids[2] = menu.sodium() ? PetroFluids.GASES.get("superheated_sodium").fluid() : PetroFluids.STEAM.fluid();
        lower.active = menu.rate() > 1;
        higher.active = menu.rate() < menu.limit();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (x < 4 || y < 16 || x > 280 || y > 126) return;
        String tip;
        if (y >= 106) {
            tip = x > 195 ? "Cycle the connection on this port only."
                    : x < 84 ? "Read the wall adapter. Sneak-use it to change its signal mode."
                    : "Limit in mB of fuel per tick. Each assembly adds one.";
        } else if (x < 89 || x > 194) {
            int i = x < 46 ? 0 : x < 89 ? 1 : x < 238 ? 2 : 3;
            tip = String.format(Locale.ROOT, "%s   %,d / %,d mB", net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.getName(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(fluids[i])).getString(), menu.amount(i), menu.capacity(i));
        } else if (y >= 75) tip = menu.canSwitchCoolant() ? "Switch between water and sodium cooling."
                : "Stop and empty both coolant tanks to switch. Sodium needs salt enabled.";
        else tip = menu.sodium() ? "Send hot sodium to a boiler and return cooled sodium."
                : "Send steam to turbine valves and return water from vents.";
        g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 90, y + 19, 104, 81);
        panel(g, "inner_screen", x + 111, y + 108, 62, 18);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        for (int i = 0; i < 4; i++) {
            GasProcessScreen.gauge(g, x + CENTERS[i], y + 2, menu.amount(i), menu.capacity(i), fluids[i]);
            if (menu.mode().ordinal() == i)
                g.fill(x + CENTERS[i] - 9, y + 27, x + CENTERS[i] + 9, y + 29, 0xff299778);
        }
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    private static String compact(int mb) {
        if (mb < 10_000) return mb + "mB";
        if (mb < 10_000_000) return (mb / 1000) + "B";
        return (mb / 1_000_000) + "kB";
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 142, 6, title.getString(), INK);
        for (int i = 0; i < 4; i++) {
            String name = menu.sodium() && i == 1 ? "Sodium" : menu.sodium() && i == 2 ? "Hot Na" : LABELS[i];
            center(g, CENTERS[i], 17, name, INK);
            center(g, CENTERS[i], 93, compact(menu.amount(i)), INK);
        }
        center(g, 142, 27, menu.status().title, menu.flow() > 0 ? MINT : GOLD);
        center(g, 142, 44, "Columns   " + menu.columns(), BRIGHT);
        center(g, 142, 60, String.format(Locale.ROOT, "%,d mB/t", menu.flow()), MINT);
        center(g, 142, 113, menu.rate() + " / " + menu.limit(), BRIGHT);
        g.text(font, playerInventoryTitle, 62, 133, INK, false);
    }
}
