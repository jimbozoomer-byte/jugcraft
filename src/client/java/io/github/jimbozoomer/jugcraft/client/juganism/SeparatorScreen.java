package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.SeparatorEntity;
import io.github.jimbozoomer.jugcraft.juganism.SeparatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.SeparatorMenu.WIDTH;

/** The gauges match the pipes when looking at the front of the block. */
public final class SeparatorScreen extends GaugeScreen<SeparatorMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef;
    private static final int[] CENTERS = {91, 32, 150};
    private static final String[][] NAMES = {{"Inlet", "Water", "Brine", "Heavy"},
            {"Left out", "Hydrogen", "Sodium", "Deuterium"}, {"Right out", "Oxygen", "Chlorine", "Oxygen"}};
    private static final int[][] COLORS = {{0, 0xff3985dc, 0xff92a7db, 0xff4d92bc}, {0, 0xffcadbe6, 0xffa9b6b9, 0xff9edaf6},
            {0, 0xff68b8eb, 0xffccd85f, 0xff68b8eb}};
    private final Button[] modes = new Button[2];
    private final SeparatorEntity.Mode[] previous = new SeparatorEntity.Mode[2];

    @Override int[] gaugeCenters() { return CENTERS; }

    public SeparatorScreen(SeparatorMenu menu, Inventory player, Component title) {
        super(menu, player, title, WIDTH + 58, SeparatorMenu.HEIGHT);
    }

    @Override protected void init() {
        super.init();
        for (int i = 0; i < 2; i++) {
            int output = i;
            modes[i] = addRenderableWidget(Button.builder(Component.empty(), b -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, output);
            }).bounds(leftPos + CENTERS[i+1] - 24, topPos + 99, 48, 15).build());
            previous[i] = null;
        }
        updateModes();
    }

    private void updateModes() {
        for (int i = 0; i < 2; i++) {
            var mode = menu.mode(i);
            if (mode == previous[i]) continue;
            previous[i] = mode;
            modes[i].setMessage(Component.literal(switch (mode) {
                case KEEP -> "Keep";
                case EXCESS -> "Excess";
                case VENT -> "Vent";
            }));
            modes[i].setTooltip(Tooltip.create(Component.literal(switch (mode) {
                case KEEP -> "Stop when full. Click to vent excess above 90%.";
                case EXCESS -> "Venting above 90%. Click to discard all gas on this side.";
                case VENT -> "Discarding all gas. Click to keep it.";
            })));
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        updateModes();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String tip = "";
        if (x >= WIDTH && x < imageWidth && y >= 18 && y < 105 && !menu.getSlot(y < 60 ? 0 : 1).hasItem())
            tip = y < 60 ? (menu.large() ? "Four splits per tick. Each upgrade doubles speed and each additional module adds a parallel line."
                    : "Each Speed Upgrade doubles the maximum splits per tick")
                    : "Energy Upgrades expand storage. Heavy Water costs 800 JE per split. Water and brine cost 400.";
        if (y >= 17 && y <= 97) for (int i = 0; i < 3; i++) {
            if (Math.abs(x - CENTERS[i]) <= 24) tip = GasProcessScreen.exact(menu.amount(i), menu.tankSize(i)) + switch (i) {
                case 0 -> "Water, Heavy Water or brine by bucket or Mechanical Pipe on the front, back, top or bottom";
                case 1 -> "Left outlet. Pull hydrogen, deuterium or sodium with a Pressurized Tube.";
                default -> "Right outlet. Pull oxygen or chlorine with a Pressurized Tube.";
            };
        }
        if (y >= 101 && y <= 113 && x >= 66 && x < 116)
            tip = String.format(java.util.Locale.ROOT, "%,d / %,d JE", menu.energy(), menu.capacity());
        if (!tip.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(tip), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, WIDTH, imageHeight);
        panel(g, "inner_screen", x + 7, y + 116, WIDTH - 14, 16);
        panel(g, "base", x + WIDTH, y, 58, 158);
        panel(g, "inner_screen", x + WIDTH + 5, y + 105, 48, 46);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            slot(g, "normal", x + s.x, y + s.y);
            if (i < 2 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        for (int i = 0; i < 3; i++) {
            int ax = x + CENTERS[i] - 8;
            int volume = menu.amount(i), capacity = menu.tankSize(i);
            panel(g, "inner_screen", ax - 2, y + 26, 20, 62);
            if (volume > 0) {
                int height = Math.clamp(58L * volume / capacity, 1, 58);
                g.fill(ax, y + 86 - height, ax + 16, y + 86, COLORS[i][menu.kind(i)]);
                g.fill(ax + 1, y + 86 - height, ax + 3, y + 86, 0x55ffffff);
            }
            g.blit(RenderPipelines.GUI_TEXTURED, texture("gauge/standard"), ax, y + 28, 0, 0, 16, 58, 16, 58);
        }
        int power = Math.clamp(menu.energy() * 44L / menu.capacity(), 0, 44);
        g.fill(x + 68, y + 104, x + 114, y + 110, 0xff212727);
        if (power > 0) g.fill(x + 69, y + 105, x + 69 + power, y + 109, MINT);
    }

    public static String gaugeName(int index, net.minecraft.world.level.material.Fluid input) {
        return NAMES[index][input == net.minecraft.world.level.material.Fluids.WATER ? 1 :
                input == io.github.jimbozoomer.jugcraft.chemistry.PetroFluids.HEAVY_WATER.source() ? 3 : 2];
    }

    public static void arrow(GuiGraphicsExtractor g, int x, int y, int direction, int tint) {
        g.fill(x - 6, y - 1, x + 7, y + 2, tint);
        for (int i = 0; i < 5; i++) {
            int tip = x + direction * (8 - i);
            g.fill(tip, y - i, tip + 1, y + i + 1, tint);
        }
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 91, 6, menu.large() ? title.getString() : "Electrolytic Separator", INK);
        for (int i = 0; i < 3; i++) {
            int kind = menu.kind(i);
            if (kind == 0 && i > 0) kind = menu.kind(0);
            center(g, CENTERS[i], 17, NAMES[i][kind], INK);
            center(g, CENTERS[i], 89, GasProcessScreen.volume(menu.amount(i)), INK);
        }
        int tint = menu.cycles() > 0 ? 0xff187458 : 0xff65676a;
        arrow(g, 61, 56, -1, tint);
        arrow(g, 121, 56, 1, tint);
        String status = switch (menu.status()) {
            case EMPTY -> "Add liquid";
            case PARTIAL -> "Refill inlet";
            case LEFT_FULL -> "Drain left outlet";
            case RIGHT_FULL -> "Drain right outlet";
            case NO_POWER -> "Needs " + menu.cost() + " JE";
            case RUNNING -> "Separating";
            case DISABLED -> "Disabled";
        };
        g.text(font, status, 12, 120, menu.cycles() == 0 ? 0xffffce6e : MINT, false);
        String draw = (menu.cycles() * menu.cost()) + " JE/t";
        g.text(font, draw, WIDTH - 12 - font.width(draw), 120, BRIGHT, false);
        g.text(font, playerInventoryTitle, 10, 134, INK, false);
        int x = WIDTH + 29;
        center(g, x, 7, "Upgrades", INK);
        center(g, x, 24, "Speed", INK);
        center(g, x, 68, "Energy", INK);
        center(g, x, 111, menu.batches() + "x", MINT);
        center(g, x, 125, menu.cost() + " JE", BRIGHT);
        center(g, x, 137, "/ split", 0xffb4c8d2);
    }
}
