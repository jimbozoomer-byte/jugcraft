package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.NetworkMenu;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class NetworkScreen extends AbstractContainerScreen<NetworkMenu> {
    private static final String[] TABS = {"Energy", "Items", "Fluids", "Chemicals", "Heat"};
    private static final String[] FAMILIES = {"Entangloporter", "Basic receiver", "Advanced receiver", "Elite receiver",
            "Ultimate receiver", "Chargepad", "Digital pump", "Quantum miner"};
    private static final int INK = 0xff31383d, MINT = 0xff8cf0c3, SKY = 0xffa1dcff, GOLD = 0xffffd18a, WHITE = 0xffedf5f7;
    private final Button[] tabs = new Button[TABS.length];
    private final Button[] frequencies = new Button[16];
    private final int[] order = new int[NetworkMenu.FAMILIES];
    private Button pageSwitch;
    private int page, rows;

    public NetworkScreen(NetworkMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 304, 222);
    }
    private Button choose(String label, int x, int y, int width, int command) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (command < 0) page = 1 - page;
            else if (minecraft.gameMode != null) {
                page = 0;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command);
            }
        }).bounds(leftPos + x, topPos + y, width, 16).build());
    }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < frequencies.length; i++) frequencies[i] = choose("" + (i + 1), 8 + 18 * i, 22, 18, i);
        for (int i = 0; i < tabs.length; i++) tabs[i] = choose(TABS[i], 8 + 58 * i, 44, 56, NetworkMenu.TABS + i);
        pageSwitch = choose("More", 254, 123, 41, -1);
    }

    private String label() {
        if (menu.tab() == 0) return "Energy reserve";
        if (menu.tab() == 4) return "Temperature";
        if (menu.stock() == 0) return "Empty";
        return menu.tab() == 1 ? BuiltInRegistries.ITEM.byId(menu.content()).getDefaultInstance().getHoverName().getString()
                : FluidVariantAttributes.getName(FluidVariant.of(BuiltInRegistries.FLUID.byId(menu.content()))).getString();
    }
    private String value(double n) {
        if (menu.tab() == 2 || menu.tab() == 3) n /= NetworkMenu.droplets();
        if (n > 999999999) return String.format(Locale.ROOT, "%.2fG", n / 1e9);
        if (n > 999999) return String.format(Locale.ROOT, "%.2fM", n / 1e6);
        if (n > 0 && n < .01) return "<0.01";
        return String.format(Locale.ROOT, n % 1 == 0 ? "%,.0f" : "%,.2f", n);
    }
    private String rate(long amount) {
        return menu.ticks() == 0 || menu.tab() == 4 ? "-" : value(amount / (double)menu.ticks());
    }
    private String unit() {
        return switch (menu.tab()) { case 0 -> "JE"; case 1 -> "items"; case 4 -> "K"; default -> "mB"; };
    }
    private void update() {
        for (int i = 0; i < tabs.length; i++) tabs[i].active = menu.tab() != i;
        for (int i = 0; i < frequencies.length; i++) frequencies[i].active = menu.frequency() != i;
        rows = 0;
        for (int i = 0; i < order.length; i++) {
            if (menu.tab() != 0 && i != 0 || menu.devices(i) == 0 && menu.amount(i) == 0) continue;
            int j = rows++;
            while (j > 0 && menu.amount(order[j - 1]) < menu.amount(i)) {
                order[j] = order[j - 1];
                j--;
            }
            order[j] = i;
        }
        if (rows <= 4) page = 0;
        pageSwitch.visible = rows > 4;
        pageSwitch.setMessage(Component.literal(page == 0 ? "More" : "Back"));
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        update();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        if (my >= topPos + 65 && my < topPos + 120 && mx >= leftPos + 8 && mx < leftPos + 296) {
            int col = (mx - leftPos - 8) / 96;
            long n = col == 0 ? menu.input() : col == 1 ? menu.stock() : menu.output();
            String hint = menu.tab() == 4 && col != 1 ? "Heat flow is not metered" :
                    String.format(Locale.ROOT, "%,d", n) + ((menu.tab() == 2 || menu.tab() == 3) ? " droplets" : " " + unit())
                            + (col == 1 ? " stored" : " in " + menu.ticks() + " ticks");
            g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 65, 288, 54);
        panel(g, "inner_screen", leftPos + 8, topPos + 142, 288, 71);
        for (int i = 0; i < 16; i++) {
            int x = leftPos + 9 + i * 18;
            if (menu.active(i) || menu.frequency() == i)
                g.fill(x, topPos + 38, x + 16, topPos + 40, menu.frequency() == i ? 0xff0b664d : 0xff598ea6);
        }
        for (int i = 1; i < 3; i++)
            g.fill(leftPos + 8 + 96 * i, topPos + 71, leftPos + 9 + 96 * i, topPos + 97, 0xff455156);
    }
    private void center(GuiGraphicsExtractor g, int x, int y, String value, int color) {
        g.text(font, value, x - font.width(value) / 2, y, color, false);
    }
    private void right(GuiGraphicsExtractor g, int x, int y, String value, int color) {
        g.text(font, value, x - font.width(value), y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 9, INK, false);
        right(g, 293, 9, "Private " + (menu.frequency() + 1), INK);
        boolean heat = menu.tab() == 4;
        String suffix = heat ? "" : "  " + unit() + "/t";
        center(g, 56, 73, "Input" + suffix, MINT);
        center(g, 152, 73, "Buffer  " + unit(), SKY);
        center(g, 248, 73, "Output" + suffix, GOLD);
        center(g, 56, 87, rate(menu.input()), WHITE);
        center(g, 152, 87, value(menu.stock()), WHITE);
        center(g, 248, 87, rate(menu.output()), WHITE);
        g.text(font, font.plainSubstrByWidth(label(), 162), 17, 104, SKY, false);
        long net = menu.input() - menu.output();
        String status = heat ? "Flow unavailable" : menu.ticks() == 0 ? "Measuring..." :
                net == 0 ? "Steady" : (net > 0 ? "Rising  +" : "Falling  -") + rate(Math.abs(net));
        right(g, 286, 104, status, net > 0 ? MINT : net == 0 ? WHITE : GOLD);
        g.text(font, "Loaded devices", 11, 127, INK, false);
        right(g, 247, 127, heat ? "Heat network" : "Share of output", INK);
        if (rows == 0) {
            center(g, 152, 164, "No loaded devices on this channel", WHITE);
            center(g, 152, 181, "Blue marks show other active links", SKY);
        }
        for (int row = 0; row < 4 && page * 4 + row < rows; row++) {
            int y = 150 + row * 16, id = order[page * 4 + row];
            g.text(font, menu.devices(id) + "x  " + FAMILIES[id], 16, y, WHITE, false);
            if (heat) continue;
            double share = menu.output() == 0 ? 0 : menu.amount(id) / (double)menu.output();
            g.fill(137, y + 1, 191, y + 7, 0xff40494d);
            if (share > 0) g.fill(137, y + 1, 137 + Math.clamp(Math.round(54 * share), 1, 54), y + 7, MINT);
            right(g, 220, y, menu.output() == 0 ? "-" : Math.round(share * 100) + "%", MINT);
            right(g, 286, y, rate(menu.amount(id)), GOLD);
        }
    }
}
