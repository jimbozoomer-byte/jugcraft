package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.juganism.SpsMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;

public final class SpsScreen extends GaugeScreen<SpsMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffeff3f3, VIOLET = 0xffe79bff;
    private static final int[] CENTERS = {35, 219};
    private static final String[] LABELS = {"Polonium", "Antimatter"};
    private Button cycle;

    public SpsScreen(SpsMenu menu, Inventory player, Component title) {
        super(menu, player, title, 254, 229);
    }
    @Override int[] gaugeCenters() { return CENTERS; }
    @Override int gaugeTop() { return 30; }

    @Override protected void init() {
        super.init();
        cycle = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }).bounds(leftPos + 147, topPos + 108, 99, 18).build());
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        cycle.setMessage(Component.literal(menu.output() ? "Port   Output" : "Port   Input"));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (x < 4 || y < 16 || x > 250 || y > 126) return;
        String tip;
        if (y >= 106) {
            tip = x > 146 ? "Switch the gas direction of this port."
                    : "Feed JE through a port with a coil on the inside.";
        } else if (x < 65 || x > 189) {
            int i = x < 65 ? 0 : 1;
            tip = String.format(Locale.ROOT, "%s   %,d / %,d mB", LABELS[i], menu.amount(i), menu.capacity(i));
        } else if (y < 60) {
            tip = String.format(Locale.ROOT, "%,d JE stored   %,d JE/t used", menu.energy(), menu.rate() * 1_000_000L);
        } else tip = "1,000 paid inputs make 1 mB of antimatter.";
        g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 65, y + 19, 124, 81);
        panel(g, "inner_screen", x + 8, y + 108, 136, 18);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        for (int i = 0; i < 2; i++) {
            var gas = PetroFluids.GASES.get(i == 0 ? "polonium" : "antimatter");
            GasProcessScreen.gauge(g, x + CENTERS[i], y + 2, menu.amount(i), menu.capacity(i), gas.fluid());
        }
        bar(g, x + 75, y + 55, menu.energy(), 1_000_000_000, MINT);
        bar(g, x + 75, y + 87, menu.progress(), 1000, VIOLET);
    }
    private void bar(GuiGraphicsExtractor g, int x, int y, int amount, int full, int color) {
        g.fill(x, y, x + 104, y + 4, 0xff414649);
        if (amount > 0) g.fill(x, y, x + (int)Math.ceilDiv(amount * 104L, full), y + 4, color);
    }
    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 127, 6, title.getString(), INK);
        for (int i = 0; i < 2; i++) {
            center(g, CENTERS[i], 17, LABELS[i], INK);
            center(g, CENTERS[i], 93, menu.amount(i) + " mB", INK);
        }
        center(g, 127, 26, menu.status(), menu.rate() > 0 ? MINT : 0xffffca7a);
        center(g, 127, 41, String.format(Locale.ROOT, "%,d JE", menu.energy()), BRIGHT);
        center(g, 127, 69, menu.progress() + " / 1,000", VIOLET);
        center(g, 76, 113, "Coils  " + menu.coils() + (menu.poweredPort() ? "   JE linked" : "   Gas only"), BRIGHT);
        g.text(font, playerInventoryTitle, 47, 133, INK, false);
    }
}
