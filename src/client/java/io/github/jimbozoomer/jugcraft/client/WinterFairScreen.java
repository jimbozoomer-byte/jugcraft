package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.WinterFair;
import io.github.jimbozoomer.jugcraft.lineage.Trait;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** One card per visit. The desk rechecks the displayed animal before accepting an entry. */
public final class WinterFairScreen extends Screen {
    private static final int NAVY = 0xff172c36, PAPER = 0xffffeed1, INK = 0xff402c24, GOLD = 0xffefbe69;
    private static final int[] RIBBON = {0xff2b654d, 0xff883953, 0xff256078, 0xff554781};
    private final WinterFair.Card card;
    private int x, y, w, h, cell, row, selected;

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(WinterFair.Card.TYPE, (card, ctx) -> {
            var mc = ctx.client();
            if (mc.player == null || mc.level == null || !mc.level.dimension().identifier().toString().equals(card.world())) return;
            var screen = new WinterFairScreen(card);
            if (mc.gui.screen() instanceof WinterFairScreen old) screen.selected = old.selected;
            mc.gui.setScreen(screen);
        });
    }

    private WinterFairScreen(WinterFair.Card card) {
        super(Component.literal("Winter County Fair"));
        this.card = card;
    }
    @Override public boolean isPauseScreen() { return false; }

    private String name(int n) { return Component.translatable(Trait.values()[n].key()).getString(); }
    private String grade(int n) { return card.grades().isEmpty() ? "—" : card.grades().get(n) + " / 10"; }
    private boolean earned(int n) { return (card.earned() & 1 << n) != 0; }

    @Override protected void init() {
        w = Math.min(width - 12, 404); h = Math.min(height - 12, 288);
        x = (width - w) / 2; y = (height - h) / 2;
        cell = (w - 20) / 4; row = (h - 169) / 3;
        for (int i = 0; i < 4; i++) addRenderableWidget(new Ribbon(i));
        var enter = addRenderableWidget(new BookArt.Tab(x + 10, y + h - 29, w - 109, 20,
                Component.literal("Enter all four classes"), Component.empty(), "jugcraft:fair_desk", false, true,
                button -> ClientPlayNetworking.send(new WinterFair.Enter(card.world(), card.desk(), card.animal()))));
        enter.active = !card.grades().isEmpty();
        enter.setTooltip(Tooltip.create(Component.literal("Each class keeps your best entry at this desk. The first entry wins a tie.")));
        addRenderableWidget(new BookArt.Tab(x + w - 95, y + h - 29, 85, 20, Component.literal("Close"),
                Component.empty(), "", false, true, b -> onClose()));
    }

    private void text(GuiGraphicsExtractor g, String value, int a, int b, int color, int limit) {
        g.text(font, BookArt.fit(font, value, limit), a, b, color, false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xa7191522);
        g.fill(x, y, x + w, y + h, NAVY);
        g.outline(x + 3, y + 3, w - 6, h - 6, 0xff98734c);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        BookArt.icon(g, "jugcraft:fair_champion", x + 11, y + 10);
        text(g, title.getString(), x + 33, y + 10, GOLD, w - 45);
        text(g, card.name(), x + 33, y + 22, PAPER, w - 45);
        int top = y + 80;
        g.fill(x + 10, top, x + w - 10, top + 18 + 3 * row, PAPER);
        text(g, name(selected) + "    /    Best at this desk", x + 17, top + 6, INK, w - 60);
        var scores = card.scores().stream().filter(s -> s.category() == selected).toList();
        for (int i = 0; i < 3; i++) {
            int b = top + 18 + i * row;
            if (i % 2 == 0) g.fill(x + 10, b, x + w - 10, b + row, 0x15784629);
            BookArt.icon(g, "jugcraft:fair_podium" + (i + 1), x + 15, b + row / 2 - 8);
            if (scores.size() > i) {
                var score = scores.get(i);
                text(g, score.exhibitor(), x + 37, b + row / 2 - 4, INK, w / 3 - 6);
                text(g, score.animal(), x + 37 + w / 3, b + row / 2 - 4, INK, w * 2 / 3 - 98);
                text(g, score.value() + " / 10", x + w - 54, b + row / 2 - 4, RIBBON[selected], 43);
            } else text(g, "Open place", x + 37, b + row / 2 - 4, BookArt.MUTED, w - 65);
        }
        text(g, "6 earns a ribbon. Four 8s on one animal earn the cup.", x + 12, y + h - 60, PAPER, w - 24);
        String note = earned(4) ? "Grand champion   /   Use gold at the desk for copies."
                : card.earned() != 0 ? "Use a gold ingot at the desk for replacement awards." : "Choose a ribbon to see its class.";
        text(g, card.note().isBlank() ? note : card.note(), x + 12, y + h - 46, GOLD, w - 24);
        super.extractRenderState(g, mx, my, delta);
    }

    private final class Ribbon extends Button {
        final int number;
        Ribbon(int n) {
            super(WinterFairScreen.this.x + 10 + n * cell, WinterFairScreen.this.y + 38, cell - 1, 38,
                    Component.literal(name(n) + "  " + grade(n)), b -> selected = n, DEFAULT_NARRATION);
            number = n;
            setTooltip(Tooltip.create(getMessage().copy().append(earned(n) ? "   /   Award earned" : "   /   Six wins a ribbon")));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int a = getX(), b = getY();
            g.fill(a, b, a + width, b + height, RIBBON[number]);
            if (isHovered() || isFocused() || selected == number)
                g.outline(a, b, width, height, selected == number ? GOLD : PAPER);
            BookArt.icon(g, "jugcraft:" + WinterFair.prize(number), a + 3, b + 4);
            text(g, name(number), a + 21, b + 8, PAPER, width - 23);
            text(g, grade(number), a + 8, b + 23, PAPER, width - 20);
            if (earned(number)) BookArt.star(g, a + width - 9, b + 26, 3, GOLD);
        }
    }
}
