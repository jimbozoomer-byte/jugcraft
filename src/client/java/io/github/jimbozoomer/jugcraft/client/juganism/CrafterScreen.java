package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.CrafterMenu;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

import io.github.jimbozoomer.jugcraft.client.ScreenKit;
import io.github.jimbozoomer.jugcraft.juganism.CrafterEntity.Status;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import static io.github.jimbozoomer.jugcraft.juganism.CrafterMenu.*;
import static io.github.jimbozoomer.jugcraft.client.juganism.QioScreen.compact;

public final class CrafterScreen extends AbstractContainerScreen<CrafterMenu> {
    private static final int INK = 0xff2d3739, LIGHT = 0xffe6f5f4, MINT = 0xff89efc9, GOLD = 0xffffcd78,
            GREY = 0xffa5b5bc, SHADOW = 0xff253137, SELECTED = 0xff255d60;
    private static final int PAGE = 24, ROWS = 4;
    private record Entry(ItemStack stack, String name, String id) {}
    private final List<Entry> entries = new ArrayList<>();
    private List<Entry> filtered = List.of();
    private int[] catalog;
    private int indexed, page, offset, selectedJob, previewDelay;
    private Entry chosen;
    private boolean needs, pinned;
    private String query = "", quantity = "1";
    private EditBox search, amount;
    private Button back, next, craft, cancel, clear, tab, up, down;
    private List<Need> pinnedList = List.of();

    public CrafterScreen(CrafterMenu menu, Inventory player, Component title) {
        super(menu, player, title, 292, 230);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Update.TYPE, (packet, context) -> {
            if (context.player().containerMenu instanceof CrafterMenu menu) menu.receive(packet);
        });
    }

    private Button button(int x, int y, int width, String text, String hint, Runnable action) {
        var button = addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(leftPos + x, topPos + y, width, 16).build());
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return button;
    }

    @Override protected void init() {
        super.init();
        search = addRenderableWidget(new EditBox(font, leftPos + 9, topPos + 22, 106, 15, Component.literal("Find recipe")));
        search.setMaxLength(48);
        search.setHint(Component.literal("Find recipe").withColor(0xa3abb1));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            page = 0;
            filter();
        });
        back = button(118, 21, 16, "<", "Previous recipes", () -> changePage(-1));
        next = button(136, 21, 16, ">", "Next recipes", () -> changePage(1));
        amount = addRenderableWidget(new EditBox(font, leftPos + 9, topPos + 115, 37, 15, Component.literal("Quantity")));
        amount.setMaxLength(4);
        amount.setValue(quantity);
        amount.setResponder(text -> {
            quantity = text;
            previewDelay = 5;
        });
        button(49, 114, 18, "-", "One less. Hold Shift for 64.", () -> adjust(-1));
        button(69, 114, 18, "+", "One more. Hold Shift for 64.", () -> adjust(1));
        craft = button(90, 114, 62, "Craft", "Queue this many new items. Full batches and leftovers return to QIO.",
                () -> request(CRAFT, itemId(), count()));
        tab = button(158, 21, 89, "Missing", "Switch between the job queue and missing materials.", this::toggleList);
        up = button(249, 21, 16, "<", "Previous entries", () -> shift(-ROWS));
        down = button(267, 21, 16, ">", "Next entries", () -> shift(ROWS));
        cancel = button(158, 114, 56, "Cancel", "Cancel the selected job. Used JE is spent, ingredients stay in QIO.",
                () -> request(CANCEL, selectedJob, 0));
        clear = button(216, 114, 67, "Clear done", "Remove completed, cancelled and failed jobs.",
                () -> request(CLEAR, 0, 0));
    }

    private void request(int action, int value, int n) {
        ClientPlayNetworking.send(new Request(menu.containerId, action, value, n));
        if (action == CRAFT) {
            needs = false;
            selectedJob = 0;
            previewDelay = 0;
        }
    }

    private void toggleList() {
        needs = !needs;
        offset = 0;
    }

    private void pin() {
        if (pinned) {
            pinned = false;
            pinnedList = List.of();
        } else {
            pinnedList = needsList();
            pinned = !pinnedList.isEmpty();
        }
    }

    private int count() {
        int value = 0;
        for (int i = 0; i < quantity.length(); i++) {
            int digit = quantity.charAt(i) - '0';
            if (digit < 0 || digit > 9) return 0;
            value = value * 10 + digit;
        }
        return value;
    }
    private void adjust(int delta) {
        amount.setValue(Integer.toString(Math.clamp(count() + delta * (minecraft.hasShiftDown() ? 64 : 1), 1, MAX_AMOUNT)));
    }
    private int itemId() { return chosen == null ? 0 : Item.getId(chosen.stack.getItem()); }
    private int pages() { return Math.max(1, (filtered.size() + PAGE - 1) / PAGE); }
    private void changePage(int delta) { page = Math.clamp(page + delta, 0, pages() - 1); }
    private void shift(int delta) {
        int size = needs ? needsList().size() : rows().size();
        offset = Math.clamp(offset + delta, 0, Math.max(0, size - ROWS));
    }

    private void filter() {
        String q = query.strip().toLowerCase(Locale.ROOT);
        filtered = q.isEmpty() ? entries : entries.stream()
                .filter(e -> e.name.contains(q) || e.id.contains(q)).toList();
        if (chosen != null && !filtered.contains(chosen)) {
            chosen = null;
            previewDelay = 0;
        }
        changePage(0);
    }

    private void loadRecipes() {
        if (catalog != menu.catalog()) {
            catalog = menu.catalog();
            entries.clear();
            filtered = List.of();
            chosen = null;
            page = indexed = 0;
        }
        if (indexed == catalog.length) return;
        int end = Math.min(indexed + 512, catalog.length);
        while (indexed < end) {
            Item item = Item.byId(catalog[indexed++]);
            if (item == Items.AIR) continue;
            var stack = new ItemStack(item);
            entries.add(new Entry(stack, stack.getHoverName().getString().toLowerCase(Locale.ROOT),
                    BuiltInRegistries.ITEM.getKey(item).toString()));
        }
        if (indexed == catalog.length) {
            entries.sort(Comparator.comparing(Entry::name).thenComparing(Entry::id));
            filter();
        }
    }

    @Override protected void containerTick() {
        super.containerTick();
        loadRecipes();
        if (previewDelay > 0 && --previewDelay == 0 && chosen != null && count() > 0
                && count() <= MAX_AMOUNT && menu.frequency() >= 0)
            request(PREVIEW, itemId(), count());
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (event.input() != InputConstants.KEY_ESCAPE && (search.isFocused() || amount.isFocused())) {
            if (event.input() == InputConstants.KEY_RETURN) setFocused(null);
            else (search.isFocused() ? search : amount).keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    private boolean preview() {
        var d = menu.details();
        return chosen != null && d != null && itemId() == d.target() && count() == d.requested();
    }

    private List<Need> needsList() {
        if (pinned) return pinnedList;
        if (menu.details() == null) return List.of();
        if (preview() && !menu.details().deficits().isEmpty()) return menu.details().deficits();
        return menu.details().missing();
    }

    private List<Row> rows() { return menu.details() == null ? List.of() : menu.details().orders(); }

    private Row job() {
        Row first = null;
        for (var row : rows()) {
            if (row.id() == selectedJob) return row;
            if (first == null && !row.status().finished()) first = row;
        }
        if (first != null) selectedJob = first.id();
        return first;
    }

    private Entry at(int x, int y) {
        if (x < 9 || x >= 153 || y < 40 || y >= 94 || catalog == null || indexed != catalog.length) return null;
        int idx = page * PAGE + (y - 40) / 18 * 8 + (x - 9) / 18;
        return idx < filtered.size() ? filtered.get(idx) : null;
    }

    private int listIndex(int x, int y) {
        return x >= 160 && x < 281 && y >= 42 && y < 110 ? offset + (y - 42) / 17 : -1;
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        double x = mx - leftPos, y = my - topPos;
        int change = dy > 0 ? -1 : 1;
        if (y >= 39 && y < 112 && x >= 8 && x <= 283) {
            if (x < 155) changePage(change);
            else shift(change);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int x = (int)event.x() - leftPos, y = (int)event.y() - topPos;
        if (event.button() == 0 && tab.isMouseOver(event.x(), event.y())) {
            setFocused(null);
            toggleList();
            return true;
        }
        if (event.button() == 0 && (search.isMouseOver(event.x(), event.y()) || amount.isMouseOver(event.x(), event.y()))) {
            var field = y < 40 ? search : amount;
            setFocused(field);
            field.mouseClicked(event, twice);
            return true;
        }
        var entry = at(x, y);
        if (entry != null && event.button() == 0) {
            setFocused(null);
            chosen = entry;
            if (minecraft.hasShiftDown()) amount.setValue(Integer.toString(entry.stack.getMaxStackSize()));
            previewDelay = 3;
            return true;
        }
        int i = listIndex(x, y);
        if (i >= 0 && !needs && i < rows().size()) {
            setFocused(null);
            selectedJob = rows().get(i).id();
            return true;
        }
        if (needs && y >= 114 && y < 131 && x >= 158 && x < 283) {
            pin();
            return true;
        }
        if (event.button() == 1 && search.isMouseOver(event.x(), event.y())) {
            search.setValue("");
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    private int progress() {
        return menu.total() <= 0 ? 0 : Math.clamp(100L * menu.paid() / menu.total(), 0, 100);
    }

    private String status(Status state) {
        return switch (state) {
            case QUEUED -> "Queued";
            case INDEXING, PLANNING -> "Planning";
            case CRAFTING -> progress() + "%";
            case POWER -> "No JE";
            case SIGNAL -> "Paused";
            case OFFLINE -> "Offline";
            case FULL -> "Full";
            case MISSING -> "Missing";
            case CHANGED -> "Recheck";
            case DENIED -> "Locked";
            case INVALID -> "Invalid";
            case COMPLEX -> "Too big";
            case DONE -> "Done";
            case CANCELLED -> "Stopped";
        };
    }

    private String explain(Row row) {
        return switch (row.status()) {
            case SIGNAL -> "Remove the redstone signal to resume.";
            case POWER -> "Supply " + menu.cost() + " JE/t via cable or an energy item.";
            case MISSING -> "Open Missing. Add the listed materials to QIO to resume.";
            case FULL -> "Make space for all products and returned containers.";
            case OFFLINE -> "Load a drive array on your linked frequency.";
            case COMPLEX -> "Try fewer items or craft a component first.";
            case INVALID -> "No safe recipe is available.";
            case DENIED -> "Check machine access and land permissions.";
            case CRAFTING -> "Making " + name(menu.current()) + "   " + menu.paid() + " / " + menu.total()
                    + " ticks   " + compact((long)menu.cost() * Math.max(0, menu.total() - menu.paid())) + " JE left";
            case DONE -> "All outputs and spare materials are in QIO.";
            case CANCELLED -> "No ingredients consumed.";
            case CHANGED -> "Stored items changed. Checking again.";
            default -> status(row.status());
        };
    }

    private String estimate() {
        if (menu.frequency() < 0) return "Use a Portable Dashboard";
        if (chosen == null) return "Select a recipe";
        if (count() < 1 || count() > MAX_AMOUNT) return "Enter 1 to " + MAX_AMOUNT;
        if (rows().size() >= MAX_QUEUE) return "Queue full. Clear done.";
        if (!preview()) {
            if (previewDelay > 0) return "Checking...";
            for (var row : rows()) if (row.status() == Status.CRAFTING && chosen.stack.is(row.item()))
                return "Finishing in " + seconds(Math.max(0, menu.total() - menu.paid()));
            return "Select to recheck";
        }
        var detail = menu.details();
        return switch (detail.previewState()) {
            case POSSIBLE -> seconds(detail.ticks()) + "   " + compact((long)menu.cost() * detail.ticks()) + " JE";
            case SHORT -> detail.deficits().size() == 1
                    ? "Need " + detail.deficits().getFirst().amount() + "x " + name(detail.deficits().getFirst().item())
                    : "Missing " + detail.deficits().size() + " materials";
            case CALCULATING -> "Checking...";
            case OFFLINE -> "Load a QIO drive";
            case NO_SPACE -> "Make space in QIO";
            case TOO_COMPLEX -> "Try a smaller craft";
            default -> "Click to check again";
        };
    }

    private static String seconds(int ticks) {
        if (ticks >= 1200) return (ticks / 1200) + "m " + (ticks / 20 % 60) + "s";
        return (ticks / 20) + "." + (ticks / 2 % 10) + "s";
    }

    private String name(Item item) {
        return item == Items.AIR ? "" : new ItemStack(item).getHoverName().getString();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        Row selected = job();
        shift(0);
        back.active = page > 0;
        next.active = page + 1 < pages();
        craft.active = chosen != null && menu.frequency() >= 0 && count() > 0 && count() <= MAX_AMOUNT
                && rows().size() < MAX_QUEUE;
        up.active = offset > 0;
        down.active = offset + ROWS < (needs ? needsList().size() : rows().size());
        cancel.visible = clear.visible = !needs;
        cancel.active = selected != null && !selected.status().finished();
        clear.active = rows().stream().anyMatch(r -> r.status().finished());
        String label = needs ? "Queue (" + rows().size() + ")" : "Missing (" + needsList().size() + ")";
        if (!label.equals(tab.getMessage().getString())) tab.setMessage(Component.literal(label));
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos, i = listIndex(x, y);
        var entry = at(x, y);
        String hint = "";
        if (entry != null) hint = entry.stack.getHoverName().getString() + "   Shift-click for a stack";
        else if (i >= 0 && !needs && i < rows().size()) {
            Row row = rows().get(i);
            hint = row.count() + " x " + name(row.item()) + "   " + explain(row);
        } else if (i >= 0 && needs && i < needsList().size()) {
            Need n = needsList().get(i);
            hint = "Add " + n.amount() + " x " + name(n.item()) + " to QIO for " + name(n.parent());
        } else if (needs && x >= 158 && y >= 114 && y < 131 && x < 283)
            hint = pinned ? "Return to the live list." : "Keep this shopping list while checking other recipes.";
        else if (y < 20 && x >= 167 && y >= 4 && x < 284)
            hint = menu.energy() + " / " + menu.capacity() + " JE   " + menu.cost() + " JE/t";
        else if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            if (hoveredSlot.index == 0) hint = "Discharge a stored energy item.";
            if (hoveredSlot.index == 1) hint = "Up to eight Energy Upgrades.";
        } else if (x >= 8 && x < 153 && y >= 95 && y < 113 && chosen != null)
            hint = chosen.stack.getHoverName().getString() + "   Extra output stays in QIO.";
        if (!hint.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 8, y + 39, 146, 74);
        panel(g, "inner_screen", x + 158, y + 39, 125, 74);
        panel(g, "inner_screen", x + 8, y + 190, 45, 30);
        panel(g, "inner_screen", x + 239, y + 190, 45, 30);
        g.fill(x + 167, y + 8, x + 215, y + 16, SHADOW);
        int power = Math.clamp(46L * menu.energy() / Math.max(1, menu.capacity()), 0, 46);
        g.fill(x + 168, y + 9, x + 168 + power, y + 15, 0xff63bb63);
        for (var s : menu.slots) slot(g, s.index < 2 ? "power" : "normal", x + s.x, y + s.y);
        if (catalog != null && indexed == catalog.length) {
            int start = page * PAGE;
            var hover = at(mx - x, my - y);
            for (int i = 0; i < PAGE && start + i < filtered.size(); i++) {
                int left = x + 9 + i % 8 * 18, top = y + 40 + i / 8 * 18;
                var entry = filtered.get(start + i);
                int color = entry == chosen ? MINT : entry == hover ? LIGHT : 0xff536165;
                g.fill(left, top, left + 18, top + 18, color);
                g.fill(left + 1, top + 1, left + 17, top + 17, entry == chosen ? SELECTED : SHADOW);
                g.item(entry.stack, left + 1, top + 1);
            }
        }
        if (chosen != null) g.item(chosen.stack, x + 11, y + 95);
        for (int i = 0; i < ROWS; i++) {
            int j = i + offset;
            if (j >= (needs ? needsList().size() : rows().size())) break;
            int top = y + 42 + i * 17;
            if (!needs && rows().get(j).id() == selectedJob)
                g.fill(x + 160, top, x + 281, top + 17, SELECTED);
            else if (i % 2 == 0) g.fill(x + 160, top, x + 281, top + 17, SHADOW);
            g.item(new ItemStack(needs ? needsList().get(j).item() : rows().get(j).item()), x + 161, top);
        }
        if (needs) {
            g.blit(RenderPipelines.GUI_TEXTURED, WorkshopScreen.texture("button/" + (pinned ? "pinned" : "unpinned")),
                    x + 159, y + 116, 0, 0, 24, 12, 24, 12);
        }
        if (menu.total() > 0) {
            g.fill(x + 158, y + 132, x + 283, y + 135, SHADOW);
            g.fill(x + 158, y + 132, x + 158 + 125 * progress() / 100, y + 135, 0xff2c9777);
        }
    }

    private void center(GuiGraphicsExtractor g, String label, int x, int y, int color) {
        g.text(font, label, x - font.width(label) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, "QIO Autocrafter", 9, 8, INK, false);
        String frequency = menu.frequency() < 0 ? "Unlinked" : "Freq. " + (menu.frequency() + 1);
        g.text(font, frequency, 157 - font.width(frequency), 8, INK, false);
        String je = compact(menu.energy()) + "/" + compact(menu.capacity()) + " JE";
        g.text(font, je, 284 - font.width(je), 8, INK, false);
        if (catalog == null || catalog.length == 0 || indexed < catalog.length)
            center(g, "Loading recipes...", 81, 64, LIGHT);
        else if (filtered.isEmpty()) center(g, "No matching recipes", 81, 64, GREY);
        if (chosen != null) g.text(font, ScreenKit.fit(font, chosen.stack.getHoverName().getString(), 118),
                30, 100, MINT, false);
        else if (catalog != null && indexed == catalog.length && indexed > 0)
            center(g, filtered.size() + " recipes    " + (page + 1) + "/" + pages(), 81, 100, GREY);
        String hint = estimate();
        g.text(font, ScreenKit.fit(font, hint, 145), 9, 134, INK, false);
        if (needs) {
            g.text(font, pinned ? "Unpin list" : "Pin this list", 186, 118, INK, false);
            if (needsList().isEmpty()) center(g, "Nothing missing", 220, 69, MINT);
        } else if (rows().isEmpty()) {
            if (menu.frequency() < 0) {
                center(g, "Link this machine", 220, 50, GOLD);
                center(g, "Right-click with a", 220, 68, LIGHT);
                center(g, "Portable Dashboard", 220, 80, LIGHT);
            } else {
                center(g, "Queue empty", 220, 52, MINT);
                center(g, "Choose a recipe", 220, 69, LIGHT);
                center(g, "to check materials", 220, 81, GREY);
            }
        }
        for (int i = 0; i < ROWS; i++) {
            int j = i + offset, top = 46 + i * 17;
            if (j >= (needs ? needsList().size() : rows().size())) break;
            if (needs) {
                Need n = needsList().get(j);
                g.text(font, ScreenKit.fit(font, n.amount() + "x " + name(n.item()), 100), 179, top, GOLD, false);
            } else {
                Row r = rows().get(j);
                String state = status(r.status());
                int sx = 279 - font.width(state);
                int color = switch (r.status()) {
                    case CRAFTING, DONE -> MINT;
                    case CANCELLED, QUEUED, PLANNING, INDEXING -> GREY;
                    default -> GOLD;
                };
                g.text(font, ScreenKit.fit(font, r.count() + "x " + name(r.item()), sx - 183), 179, top, LIGHT, false);
                g.text(font, state, sx, top, color, false);
            }
        }
        center(g, "Power", 30, 149, INK);
        center(g, "Energy", 262, 149, INK);
        center(g, compact(menu.cost()), 30, 196, MINT);
        center(g, "JE/t", 30, 207, GREY);
        center(g, menu.getSlot(1).getItem().getCount() + " / 8", 262, 196, MINT);
        center(g, "Fitted", 262, 207, GREY);
    }
}
