package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.juganism.QioDrive;
import io.github.jimbozoomer.jugcraft.juganism.QioMenu;
import io.github.jimbozoomer.jugcraft.juganism.QioFrequencies;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class QioScreen extends AbstractContainerScreen<QioMenu> {
    private static final int INK = 0xff333638, LIGHT = 0xffe6f5f4, MINT = 0xff89efc9, AMBER = 0xfffed089;
    private static boolean autoFocus; // Client session preference shared by placed and portable dashboards.
    private EditBox search;
    private Button previous, next, toggle, direction, focus, rotation;
    private final Button[] tabs = new Button[3];
    private Button refill, frequency, previousBand, nextBand;
    private String lastHint;
    private boolean lastDescending;
    private String query = "";
    private int debounce;

    public QioScreen(QioMenu menu, Inventory player, Component title) {
        super(menu, player, title, menu.width(), 226);
    }

    private Button button(int id, int x, int y, int width, String label, String help) {
        var button = addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + y, width, 16).build());
        button.setTooltip(Tooltip.create(Component.literal(help)));
        return button;
    }

    @Override protected void init() {
        super.init();
        lastHint = null;
        frequency = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft.gameMode == null || !menu.getCarried().isEmpty()) return;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, QioMenu.DIRECTORY);
            minecraft.gui.setScreen(new QioFrequencyScreen(this));
        }).bounds(leftPos + menu.storageWidth() - 62, topPos + 4, 36, 16).build());
        previousBand = button(QioMenu.PREVIOUS_CHANNEL, menu.storageWidth() - 79, 4, 16, "<", "Previous private frequency");
        nextBand = button(QioMenu.NEXT_CHANNEL, menu.storageWidth() - 25, 4, 16, ">", "Next private frequency");
        if (menu.kind == Kind.DASHBOARD) {
            search = addRenderableWidget(new EditBox(font, leftPos + 9, topPos + 23, 110, 16, Component.literal("Search QIO")));
            search.setMaxLength(48);
            search.setHint(Component.literal("Find item"));
            search.setTooltip(Tooltip.create(Component.literal("Search by name or item ID. Try @JugFactory, @minecraft iron or #minecraft:logs.")));
            search.setValue(query);
            search.setResponder(text -> { query = text; debounce = 4; });
            focus = addRenderableWidget(Button.builder(Component.empty(), b -> {
                autoFocus = !autoFocus;
                focusHint();
                if (autoFocus) setFocused(search);
            }).bounds(leftPos + 121, topPos + 23, 18, 16).build());
            focusHint();
            toggle = button(QioMenu.TOGGLE, 141, 23, 40, "Name", "Sort by name, count, item ID or mod. Jugcraft items group by Field Guide family.");
            direction = button(QioMenu.REVERSE, 183, 23, 18, "", "");
            directionHint();
            previous = button(QioMenu.BACK, 202, 23, 16, "<", "Previous page");
            next = button(QioMenu.NEXT, 219, 23, 16, ">", "Next page");
            for (int i = 0; i < tabs.length; i++) {
                tabs[i] = button(QioMenu.TAB + i, 253 + i * 20, 23, 18, Integer.toString(i + 1),
                        "Keep separate ingredients in each grid. Closing returns all three to you.");
            }
            refill = button(QioMenu.REFILL, 252, 143, 60, "Refill off",
                    "Replace consumed ingredients from this frequency. Returned containers stay in the grid.");
            button(QioMenu.SEND_GRID, 252, 163, 60, "To QIO",
                    "Store this grid on the current frequency. Anything that does not fit stays here.");
            button(QioMenu.RETURN_GRID, 252, 183, 60, "Take back",
                    "Return this grid to your inventory. Anything that does not fit stays here.");
            if (autoFocus) setInitialFocus(search);
        } else if (menu.kind == Kind.SENSOR) {
            toggle = button(QioMenu.TOGGLE, 10, 85, 94, "", "Reverse the threshold test");
            button(QioMenu.DIVIDE, 107, 85, 25, "/10", "Divide threshold by ten");
            button(QioMenu.LESS, 133, 85, 20, "-", "Lower threshold by one");
            button(QioMenu.MORE, 154, 85, 20, "+", "Raise threshold by one");
            button(QioMenu.MULTIPLY, 175, 85, 25, "x10", "Multiply threshold by ten");
        } else if (menu.kind == Kind.EXPORT) {
            toggle = button(QioMenu.TOGGLE, 10, 87, 94, "", "Export the exact sample to a container or transporter.");
            rotation = button(QioMenu.ROUND_ROBIN, 106, 87, 94, "",
                    "Take turns between ordinary inventories on the transporter line. Priority routes still go first.");
        } else if (menu.kind != Kind.ARRAY) {
            toggle = button(QioMenu.TOGGLE, 10, 87, 190, "", "Redstone power pauses transfers.");
        }
    }

    private void focusHint() {
        focus.setTooltip(Tooltip.create(Component.literal("Auto-focus search on open: " + (autoFocus ? "On" : "Off")
                + ". Applies to both dashboards this session.")));
    }

    private void directionHint() {
        lastDescending = menu.descending();
        direction.setTooltip(Tooltip.create(Component.literal(lastDescending
                ? "Descending. Click to sort ascending." : "Ascending. Click to sort descending.")));
    }

    @Override protected void containerTick() {
        super.containerTick();
        if (debounce > 0 && --debounce == 0) ClientPlayNetworking.send(new QioMenu.Search(menu.containerId, query));
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (search != null && search.isFocused() && event.input() != InputConstants.KEY_ESCAPE) {
            if (event.input() == InputConstants.KEY_RETURN || event.input() == InputConstants.KEY_NUMPADENTER) setFocused(null);
            else search.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    static String compact(long n) {
        if (n < 1000) return Long.toString(n);
        long unit = 1000;
        String suffix = "k";
        if (n >= 1_000_000_000_000L) { unit = 1_000_000_000_000L; suffix = "T"; }
        else if (n >= 1_000_000_000L) { unit = 1_000_000_000L; suffix = "B"; }
        else if (n >= 1_000_000) { unit = 1_000_000; suffix = "M"; }
        long tenth = n % unit * 10 / unit;
        return n / unit + (n / unit < 10 && tenth != 0 ? "." + tenth : "") + suffix;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        String labelText = QioFrequencies.label(minecraft.player, menu.frequency());
        String channel = "F" + (menu.frequency() + 1);
        boolean ready = menu.getCarried().isEmpty();
        String channelHint = ready ? channel + (labelText.isBlank() ? "" : "   " + labelText)
                + "\nChoose or name a private frequency" : "Put down the item before switching frequencies.";
        if (!channelHint.equals(lastHint)) {
            lastHint = channelHint;
            frequency.setTooltip(Tooltip.create(Component.literal(channelHint)));
        }
        if (!channel.equals(frequency.getMessage().getString())) frequency.setMessage(Component.literal(channel));
        frequency.active = previousBand.active = nextBand.active = ready;
        if (menu.kind == Kind.DASHBOARD) {
            for (int i = 0; i < tabs.length; i++)
                tabs[i].active = i != menu.tab() && menu.getCarried().isEmpty();
            String state = menu.refill() ? "Refill on" : "Refill off";
            if (!state.equals(refill.getMessage().getString())) refill.setMessage(Component.literal(state));
            previous.active = menu.page() > 0;
            next.active = menu.page() + 1 < menu.pages();
            if (lastDescending != menu.descending()) directionHint();
        }
        if (rotation != null) {
            String label = menu.roundRobin() ? "Round robin on" : "Round robin off";
            if (!label.equals(rotation.getMessage().getString())) rotation.setMessage(Component.literal(label));
        }
        if (toggle != null) {
            String label = switch (menu.kind) {
                case DASHBOARD -> switch (menu.sort()) {
                    case NAME -> "Name";
                    case COUNT -> "Count";
                    case ID -> "Item ID";
                    case MOD -> "Mod";
                };
                case SENSOR -> menu.toggled() ? "Below" : "At least";
                default -> menu.toggled() ? "Pause transfers" : "Start transfers";
            };
            toggle.active = menu.kind != Kind.EXPORT || menu.getSlot(0).hasItem() || menu.toggled();
            if (!label.equals(toggle.getMessage().getString())) toggle.setMessage(Component.literal(label));
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        if (menu.kind == Kind.DASHBOARD) {
            g.blit(RenderPipelines.GUI_TEXTURED, WorkshopScreen.texture(autoFocus
                    ? "button/searchbar_autofocus_on" : "button/searchbar_autofocus_off"),
                    focus.getX(), focus.getY() - 1, 0, 0, 18, 18, 18, 18);
            g.blit(RenderPipelines.GUI_TEXTURED, WorkshopScreen.texture(menu.descending() ? "arrow_down" : "arrow_up"),
                    direction.getX() + 6, direction.getY() + 5, 0, 0, 6, 6, 6, 6);
        }
        extractTooltip(g, mx, my);
        if (hoveredSlot != null && hoveredSlot.index < menu.icons && menu.getCarried().isEmpty()) {
            var stack = hoveredSlot.getItem();
            String hint = stack.isEmpty() ? switch (menu.kind) {
                case ARRAY -> "Insert a QIO Drive here.";
                case DASHBOARD -> "Shift-click inventory to store.";
                default -> "Click with an item to copy its type.";
            } : stack.getHoverName().getString() + String.format(Locale.ROOT, "  •  %,d", menu.amount(hoveredSlot.index));
            if (stack.getItem() instanceof QioDrive drive) hint += String.format(Locale.ROOT, " / %,d", drive.tier.capacity);
            g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, menu.storageWidth(), imageHeight);
        if (menu.kind == Kind.DASHBOARD) {
            panel(g, "base", x + 245, y, 73, imageHeight);
            panel(g, "inner_screen", x + 251, y + 43, 61, 96);
            int active = x + 253 + menu.tab() * 20;
            g.fill(active, y + 39, active + 18, y + 41, 0xff18705c);
            g.blit(RenderPipelines.GUI_TEXTURED, WorkshopScreen.texture("arrow_down"),
                    x + 278, y + 106, 0, 0, 6, 6, 6, 6);
        }
        panel(g, "inner_screen", x + 8, y + (menu.kind == Kind.DASHBOARD ? 40 : 22), menu.storageWidth() - 16,
                menu.kind == Kind.DASHBOARD ? 99 : menu.kind == Kind.ARRAY ? 99 : 59);
        for (var s : menu.slots) slot(g, s.index < menu.icons ? "output" : "normal", x + s.x, y + s.y);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 10, 8, INK, false);
        String status = menu.drives() == 0 ? "No drives on this frequency" :
                compact(menu.used()) + " / " + compact(menu.capacity()) + " items";
        if (menu.kind == Kind.DASHBOARD) {
            center(g, 281, 8, "Crafting", INK);
            String name = QioFrequencies.label(minecraft.player, menu.frequency());
            center(g, 281, 205, name.isEmpty() ? "F" + (menu.frequency() + 1) : font.plainSubstrByWidth(name, 60), INK);
            boolean noResults = menu.drives() > 0 && debounce == 0 && !query.isBlank() && !menu.getSlot(0).hasItem();
            g.text(font, noResults ? "No matching items" : status, 14, 44, menu.drives() > 0 && !noResults ? MINT : AMBER, false);
            String page = (menu.page() + 1) + "/" + menu.pages();
            g.text(font, page, menu.storageWidth() - 14 - font.width(page), 44, LIGHT, false);
        } else {
            center(g, 105, 28, status, menu.drives() > 0 ? MINT : AMBER);
            if (menu.kind == Kind.ARRAY) {
                center(g, 105, 41, "Drive bays", LIGHT);
                center(g, 105, 127, "Shift-click a drive to move it", INK);
            } else {
                boolean blank = !menu.getSlot(0).hasItem();
                String name = blank ? (menu.kind == Kind.EXPORT ? "Choose an item" : "All items")
                        : menu.getSlot(0).getItem().getHoverName().getString();
                g.text(font, font.plainSubstrByWidth(name, 140), 49, 54, LIGHT, false);
                g.text(font, String.format(Locale.ROOT, "%,d stored", menu.amount(0)), 49, 66, MINT, false);
                center(g, 105, 41, menu.kind == Kind.SENSOR ? (menu.emitting() ? "Signal on" : "Signal off") :
                        (menu.toggled() ? "Enabled" : "Paused"), AMBER);
                center(g, 105, 108, menu.kind == Kind.SENSOR
                        ? String.format(Locale.ROOT, "Threshold  %,d", menu.threshold()) : "Power with redstone to pause", INK);
                center(g, 105, 125, "Shift-click to set. Right-click clears.", INK);
            }
        }
        if (menu.kind == Kind.DASHBOARD || menu.kind == Kind.ARRAY) {
            for (int i = 0; i < menu.icons; i++) {
                var entry = menu.getSlot(i);
                if (entry.hasItem()) center(g, entry.x + 8, entry.y + 18, compact(menu.amount(i)), LIGHT);
            }
        }
    }
}
