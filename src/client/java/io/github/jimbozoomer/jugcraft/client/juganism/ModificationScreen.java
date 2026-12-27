package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import io.github.jimbozoomer.jugcraft.juganism.ModificationMenu;
import io.github.jimbozoomer.jugcraft.juganism.ModificationStation;
import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class ModificationScreen extends AbstractContainerScreen<ModificationMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffeff3f3, AMBER = 0xffffc676;
    private static final Upgrade[] TYPES = Upgrade.values();
    private final EnumMap<Upgrade, ItemStack> icons = new EnumMap<>(Upgrade.class);
    private final Upgrade[] rows = new Upgrade[4];
    private final Button[] plus = new Button[rows.length], minus = new Button[rows.length];
    private final Upgrade[] choices = new Upgrade[TYPES.length];
    private Button previous, next, blast, farm;
    private int page, pages;
    private net.minecraft.world.item.Item lastGear, lastUnit;

    public ModificationScreen(ModificationMenu menu, Inventory player, Component title) {
        super(menu, player, title, 264, 222);
        for (var type : TYPES) icons.put(type, new ItemStack(type.item()));
    }

    @Override protected void init() {
        super.init();
        blast = areaButton(10, ModificationMenu.BLAST_AREA);
        farm = areaButton(78, ModificationMenu.FARM_AREA);
        previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1))
                .bounds(leftPos + 151, topPos + 111, 18, 15).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> page = Math.min(pages - 1, page + 1))
                .bounds(leftPos + 232, topPos + 111, 18, 15).build());
        for (int i = 0; i < rows.length; i++) {
            minus[i] = button(i, false);
            plus[i] = button(i, true);
        }
    }

    private Button areaButton(int x, int id) {
        return addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + 111, 66, 15).build());
    }

    private void updateArea(Button button, Upgrade type, String name, int units) {
        button.active = units > 0 && !menu.busy() && menu.getCarried().isEmpty();
        String label = name + " " + (units == 0 ? "--" : type.area(menu.equipment()));
        if (!label.equals(button.getMessage().getString())) {
            button.setMessage(Component.literal(label));
            String hint = units == 0 ? "Fit a " + type.label + " Unit first."
                    : type.label + " area. Click to cycle through Off and the available sizes for free.";
            button.setTooltip(Tooltip.create(Component.literal(hint)));
        }
    }

    private Button button(int i, boolean add) {
        return addRenderableWidget(Button.builder(Component.literal(add ? "+" : "-"), b -> {
            var type = rows[i];
            if (type != null && menu.status(type, add).isEmpty() && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ModificationMenu.action(type, add));
        }).bounds(leftPos + (add ? 236 : 217), topPos + 24 + 21 * i, 17, 17).build());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        var gear = menu.equipment();
        var unit = menu.unit();
        boolean gearChanged = lastGear != gear.getItem();
        boolean follow = gearChanged || lastUnit != unit.getItem();
        lastGear = gear.getItem();
        lastUnit = unit.getItem();
        if (gearChanged) page = 0;
        int count = 0;
        for (var type : TYPES) {
            if (!type.fits(gear)) continue;
            if (follow && unit.is(type.item())) page = count / rows.length;
            choices[count++] = type;
        }
        pages = Math.max(1, (count + rows.length - 1) / rows.length);
        page = Math.clamp(page, 0, pages - 1);
        int blasting = Upgrade.BLASTING.count(gear), farming = Upgrade.FARMING.count(gear);
        blast.visible = farm.visible = blasting + farming > 0;
        if (blast.visible) {
            updateArea(blast, Upgrade.BLASTING, "Blast", blasting);
            updateArea(farm, Upgrade.FARMING, "Farm", farming);
        }
        previous.visible = next.visible = pages > 1;
        previous.active = page > 0;
        next.active = page + 1 < pages;
        for (int i = 0; i < rows.length; i++) {
            int index = page * rows.length + i;
            rows[i] = index < count ? choices[index] : null;
            minus[i].visible = plus[i].visible = rows[i] != null;
            minus[i].active = rows[i] != null && menu.status(rows[i], false).isEmpty();
            plus[i].active = rows[i] != null && menu.status(rows[i], true).isEmpty();
        }
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        int x = mx - leftPos, y = my - topPos;
        if (x < 108 || x > 253 || y < 23 || y >= 107) return;
        var type = rows[(y - 23) / 21];
        if (type == null) return;
        String text = type.hint;
        if (x >= 216) {
            boolean add = x >= 235;
            text = menu.status(type, add);
            if (text.isEmpty()) text = (add ? "Install " : "Recover ") + type.label + " for 4,000 JE";
        }
        g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 105, y + 19, 152, 90);
        panel(g, "inner_screen", x + 8, y + 66, 93, 43);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        g.fill(x + 15, y + 84, x + 94, y + 88, 0xff415158);
        g.fill(x + 15, y + 84, x + 15 + menu.energy() * 79 / ModificationStation.CAPACITY, y + 88, MINT);
        if (menu.busy()) g.fill(x + 15, y + 103, x + 15 + menu.elapsed() * 79 / ModificationStation.DURATION,
                y + 105, AMBER);
        for (int i = 0; i < rows.length && rows[i] != null; i++) {
            int line = y + 24 + 21 * i;
            if ((i & 1) == 0) g.fill(x + 109, line - 1, x + 254, line + 18, 0x45436167);
            g.item(icons.get(rows[i]), x + 110, line);
        }
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        center(g, 132, 6, title.getString(), INK);
        center(g, 33, 25, "Gear", INK);
        center(g, 81, 25, "Unit", INK);
        center(g, 55, 73, String.format(Locale.ROOT, "%,d JE", menu.energy()), BRIGHT);
        center(g, 55, 93, menu.busy() ? menu.status(Upgrade.ENERGY, true) : "4,000 JE / fit", AMBER);
        if (rows[0] == null) {
            center(g, 181, 44, "Insert modular", MINT);
            center(g, 181, 57, "Meka equipment", BRIGHT);
            center(g, 181, 70, "to see its units.", BRIGHT);
        }
        for (int i = 0; i < rows.length && rows[i] != null; i++) {
            var type = rows[i];
            int count = type.count(menu.equipment());
            int line = 28 + i * 21;
            g.text(font, type.label, 129, line, count > 0 ? MINT : BRIGHT, false);
            String amount = count + "/" + type.limit;
            g.text(font, amount, 214 - font.width(amount), line, count > 0 ? MINT : 0xffa7b4bd, false);
        }
        if (pages > 1) {
            if (!blast.visible) center(g, 73, 114, "Install +    Recover -", INK);
            center(g, 200, 114, (page + 1) + " / " + pages, INK);
        } else center(g, 132, 114, "Add (+) or recover (-) one unit at a time", INK);
        g.text(font, playerInventoryTitle, 51, 129, INK, false);
    }
}
