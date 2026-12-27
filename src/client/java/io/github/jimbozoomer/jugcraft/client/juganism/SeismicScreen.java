package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.SeismicMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class SeismicScreen extends AbstractContainerScreen<SeismicMenu> {
    private static final int INK = 0xff343739, PAPER = 0xffeaf4ef, AQUA = 0xff83e4d4, GOLD = 0xffffcf71;
    private static final int ROWS = 6;
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.parse("c:ores"));
    private record Layer(int top, int bottom, Component name, ItemStack icon, int color) {
        boolean ore() { return color == GOLD; }
    }
    private final List<Layer> layers = new ArrayList<>();
    private final List<Layer> ores;
    private final int floor;
    private boolean filtered;
    private int scroll;

    public SeismicScreen(SeismicMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 244, 206);
        Level world = inventory.player.level();
        var here = menu.origin;
        floor = world.getMinY();
        // Capture the same single client column exactly once, including across GUI resizes.
        BlockPos.MutableBlockPos cursor = here.mutable();
        for (int top = Math.min(here.getY() - 1, world.getMaxY()); top >= floor;) {
            var state = world.getBlockState(cursor.setY(top));
            Block block = state.getBlock();
            int bottom = top;
            while (bottom > floor && world.getBlockState(cursor.setY(bottom - 1)).is(block)) bottom--;
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            boolean ore = state.is(ORES) || id.endsWith("_ore") || block == Blocks.ANCIENT_DEBRIS;
            boolean water = block == Blocks.WATER, lava = block == Blocks.LAVA;
            ItemStack icon = new ItemStack(water ? Items.WATER_BUCKET : lava ? Items.LAVA_BUCKET : block.asItem());
            int color = ore ? GOLD : state.isAir() ? 0xff84949c : water ? 0xff7fc9ff : lava ? 0xffff9060 : PAPER;
            layers.add(new Layer(top, bottom, state.isAir() ? Component.literal("Open space") : block.getName(), icon, color));
            top = bottom - 1;
        }
        ores = layers.stream().filter(Layer::ore).toList();
    }

    private List<Layer> visible() { return filtered ? ores : layers; }
    private String toggleName() { return filtered ? "All layers" : "Ores (" + ores.size() + ")"; }

    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal(toggleName()), b -> {
            filtered = !filtered;
            scroll = 0;
            b.setMessage(Component.literal(toggleName()));
        }).bounds(leftPos + 9, topPos + 179, 78, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Up"), b -> move(-ROWS))
                .bounds(leftPos + 151, topPos + 179, 40, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Down"), b -> move(ROWS))
                .bounds(leftPos + 193, topPos + 179, 42, 18).build());
    }

    private void move(int distance) {
        scroll = Math.clamp(scroll + distance, 0, Math.max(0, visible().size() - ROWS));
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy != 0) move(dy < 0 ? 1 : -1);
        return true;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        int index = scroll + (my - topPos - 50) / 20;
        if (mx >= leftPos + 26 && mx < leftPos + 235 && my >= topPos + 50 && my < topPos + 170 && index < visible().size()) {
            Layer at = visible().get(index);
            g.setTooltipForNextFrame(font, at.name().copy().append("  •  " + (menu.origin.getY() - at.top) + " below you"), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 27, 228, 147);
        int extent = Math.max(1, menu.origin.getY() - floor);
        for (Layer layer : layers) {
            int start = topPos + 34 + 131 * (menu.origin.getY() - 1 - layer.top) / extent;
            int end = topPos + 34 + 131 * (menu.origin.getY() - layer.bottom) / extent;
            g.fill(leftPos + 14, start, leftPos + (layer.ore() ? 25 : 21), Math.max(start + 1, end),
                    layer.color == PAPER ? 0xff516168 : layer.color);
        }
        for (int i = 0; i < ROWS && i + scroll < visible().size(); i++) {
            Layer layer = visible().get(i + scroll);
            int y = topPos + 50 + 20 * i;
            boolean hover = mx >= leftPos + 26 && mx < leftPos + 235 && my >= y && my < y + 20;
            if (hover || i % 2 == 0) g.fill(leftPos + 26, y, leftPos + 231, y + 19, hover ? 0xff31545a : 0x383f626b);
            if (!layer.icon.isEmpty()) g.item(layer.icon, leftPos + 30, y + 1);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        var pos = menu.origin;
        String site = "X " + pos.getX() + "   Z " + pos.getZ();
        g.text(font, title, 10, 10, INK, false);
        g.text(font, site, imageWidth - 10 - font.width(site), 10, INK, false);
        g.text(font, "Material", 30, 35, AQUA, false);
        g.text(font, "Y level", 189, 35, AQUA, false);
        if (visible().isEmpty()) g.text(font, filtered ? "No ore in this column" : "No layers below", 50, 95, PAPER, false);
        for (int i = 0; i < ROWS && scroll + i < visible().size(); i++) {
            Layer layer = visible().get(scroll + i);
            int y = 56 + i * 20;
            String range = layer.top == layer.bottom ? "" + layer.top : layer.top + "..." + layer.bottom;
            int x = 226 - font.width(range);
            g.text(font, font.plainSubstrByWidth(layer.name.getString(), x - 54), 49, y, layer.color, false);
            g.text(font, range, x, y, layer.ore() ? GOLD : AQUA, false);
        }
        String count = visible().isEmpty() ? "0" : (scroll + 1) + " / " + visible().size();
        g.text(font, count, 119 - font.width(count) / 2, 184, INK, false);
    }
}
