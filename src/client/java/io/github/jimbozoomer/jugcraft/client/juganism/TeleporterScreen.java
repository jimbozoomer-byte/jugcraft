package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.TeleporterMenu;
import io.github.jimbozoomer.jugcraft.juganism.TeleporterMenu.Status;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

public final class TeleporterScreen extends AbstractContainerScreen<TeleporterMenu> {
    private static final int INK = 0xff333638, WHITE = 0xffe6f5f4, MINT = 0xff89efc9, AMBER = 0xfffed089;
    private final ItemStack frame = new ItemStack(Juganism.teleporterFrame);
    private final ItemStack gate = new ItemStack(Juganism.teleporter);
    private List<ResourceKey<Level>> worlds = List.of();
    private Button travel;

    public TeleporterScreen(TeleporterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 222, 154);
    }

    @Override protected void init() {
        super.init();
        if (minecraft.getConnection() != null) worlds = TeleporterMenu.ordered(minecraft.getConnection().levels());
        action(9, 26, 22, "<", TeleporterMenu.PREVIOUS);
        action(191, 26, 22, ">", TeleporterMenu.NEXT);
        if (menu.portable()) travel = action(9, 127, 204, "Travel", TeleporterMenu.TRAVEL);
    }

    private Button action(int x, int y, int width, String name, int id) {
        return addRenderableWidget(Button.builder(Component.literal(name), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + y, width, 18).build());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (travel != null) travel.active = menu.status() == Status.READY;
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        panel(g, "base", leftPos, topPos, imageWidth, imageHeight);
        panel(g, "inner_screen", leftPos + 8, topPos + 49, 206, 73);
        var ready = menu.status() == Status.READY;
        if (ready) g.fill(leftPos + 33, topPos + 69, leftPos + 47, topPos + 102, 0xff288472);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 3; x++) {
                if (x == 1 && (y == 1 || y == 2)) continue;
                g.item(y == 3 && x == 1 ? gate : frame, leftPos + 16 + x * 16, topPos + 53 + y * 16);
            }
        }
    }

    private void center(GuiGraphicsExtractor g, int y, String text) {
        g.text(font, text, (imageWidth - font.width(text)) / 2, y, INK, false);
    }

    private String world() {
        int index = menu.dimension();
        if (index < 0 || index >= worlds.size()) return "Destination";
        String name = worlds.get(index).identifier().getPath().replace('_', ' ');
        return font.plainSubstrByWidth(Character.toUpperCase(name.charAt(0)) + name.substring(1), 131);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 10, INK, false);
        String amount = String.format(Locale.ROOT, "%,d JE", menu.energy());
        g.text(font, amount, imageWidth - 10 - font.width(amount), 10, INK, false);
        center(g, 31, "Private frequency " + (menu.frequency() + 1));
        var status = menu.status();
        if (status == Status.FRAME || status == Status.WAITING) {
            boolean build = status == Status.FRAME;
            g.text(font, build ? "Build the frame" : "No linked gate", 73, 61, AMBER, false);
            g.text(font, build ? "Use 9 frame blocks." : "Match the frequency", 73, 78, WHITE, false);
            g.text(font, build ? "Keep the middle clear." : "on a loaded gate.", 73, 91, WHITE, false);
        } else {
            var pos = menu.destination();
            g.text(font, world(), 73, 58, MINT, false);
            String xyz = pos.getX() + "   " + pos.getY() + "   " + pos.getZ();
            g.text(font, xyz, 73, 72, WHITE, false);
            g.text(font, String.format(Locale.ROOT, "Trip   %,d JE", menu.fare()), 73, 89, WHITE, false);
            g.text(font, status == Status.READY ? "Ready" : "Needs more power", 73, 103,
                    status == Status.READY ? MINT : AMBER, false);
        }
        if (!menu.portable()) {
            center(g, 127, status == Status.READY ? "Walk through to travel" : "Place the gate at bottom center");
            center(g, 139, "Sneak to stand inside safely");
        }
    }
}
