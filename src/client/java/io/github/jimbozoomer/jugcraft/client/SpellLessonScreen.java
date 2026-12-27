package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A short field guide. An example goes through the same undo, preview and inscription path as hand-picked stars. */
public final class SpellLessonScreen extends Screen {
    private static final List<String> EXAMPLE = List.of("nouveau_self", "nouveau_burst", "nouveau_light");
    private static final int GOLD = 0xFFE6C586, INK = 0xFFE2E7F1;
    private final GuideAtlas atlas;
    private int page, x, y, w, h;
    private Button example;

    private static Component label(String id) { return ComposerScreen.ui("lesson." + id); }

    static void addTree(GuideAtlas atlas) {
        var tree=atlas.tree("spells","Magic","Spell composition",FieldTrees.icon("nouveau_glyph_light"));
        String[] items={"nouveau_novice_spell_book","minecraft:nether_star","nouveau_glyph_self","nouveau_glyph_burst",
                "nouveau_glyph_light","minecraft:spyglass","minecraft:feather","nouveau_source_gem","nouveau_source_jar"};
        String[] lines={"0.b","0.d","1.b","1.d","1.f","2.b","2.d","3.b","3.d"};
        int[] x={-125,-67,-10,43,96,43,96,-67,-10},y={0,0,0,0,0,58,58,-58,-58};
        int[] from={-1,0,1,2,3,4,5,0,7};
        for(int i=0;i<items.length;i++){
            String key=lines[i];
            int lesson=key.charAt(0)-'0';
            String headline=label(lesson+"."+(char)(key.charAt(2)-1)).getString();
            tree.node(key,FieldTrees.icon(items[i]),headline,label(key).getString(),null,
                    ()->net.minecraft.client.Minecraft.getInstance().gui.setScreen(new SpellLessonScreen(atlas,lesson)),
                    i==0?new String[0]:new String[]{lines[from[i]]});
            tree.place(key,x[i],y[i]);
        }
        tree.node("composer",FieldTrees.icon("minecraft:enchanted_book"),label("return").getString(),
                "Arrange your stars. Check the preview before writing to the held book.",null,
                ()->atlas.compose(), "1.f","2.d").place("composer",151,28);
    }

    private SpellLessonScreen(GuideAtlas atlas,int page) {
        super(label("title"));
        this.atlas=atlas;
        this.page=page;
    }

    private String status() {
        if (ComposerClient.writing()) return "busy";
        if (!ComposerClient.draft().isEmpty()) return "draft";
        if (!ComposerClient.ready() || EXAMPLE.stream().anyMatch(id -> ComposerClient.word("jugcraft:" + id) == null)) return "book";
        return "ready";
    }

    private void tryExample() {
        if (!status().equals("ready")) return;
        ComposerClient.draft().read(String.join(" ", EXAMPLE), true);
        ComposerClient.edited();
        atlas.compose();
    }

    private Button tab(int left, int top, int width, String key, Runnable action) {
        return addRenderableWidget(new BookArt.Tab(left, top, width, 19, label(key), Component.empty(),
            "", false, true, ignored -> action.run()));
    }

    @Override protected void init() {
        w = Math.min(380, width - 12);
        h = Math.min(250, height - 10);
        x = (width - w) / 2;
        y = (height - h) / 2;
        int bottom = y + h - 29;
        tab(x + 12, bottom, 74, "return", atlas::compose);
        tab(x + w - 154, bottom, 69, "prev", () -> turn(-1)).active = page > 0;
        tab(x + w - 81, bottom, 69, "next", () -> turn(1)).active = page < 3;
        example = page == 1 ? tab(x + 12, bottom - 31, 88, "try", this::tryExample) : null;
        tickAvailability();
    }

    private void tickAvailability() {
        if (example != null) example.active = status().equals("ready");
    }

    @Override public void tick() { tickAvailability(); }
    @Override public void onClose() { minecraft.gui.setScreen(atlas); }
    @Override public boolean isPauseScreen() { return false; }

    private void turn(int step) {
        int next = Math.clamp(page + step, 0, 3);
        if (next != page) {
            page = next;
            rebuildWidgets();
            setInitialFocus();
        }
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.input() == InputConstants.KEY_LEFT) { turn(-1); return true; }
        if (e.input() == InputConstants.KEY_RIGHT) { turn(1); return true; }
        return super.keyPressed(e);
    }

    private int rows() { return page == 1 ? 3 : 2; }
    private Component line(int i) { return label(page + "." + (char)('a' + i)); }

    @Override public Component getNarrationMessage() {
        var text = title.copy().append(". ").append(label(Integer.toString(page)));
        for (int i = 0; i < 2 * rows(); i++) text.append(". ").append(line(i));
        if (page == 1) text.append(" ").append(label(status()));
        return text;
    }

    private int paragraph(GuiGraphicsExtractor g, Component text, int left, int top, int width, int color) {
        for (var part : font.split(text, width)) {
            g.text(font, part, left, top, color, false);
            top += font.lineHeight + 1;
        }
        return top;
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        atlas.backdrop(g);
        g.fill(x, y, x + w, y + h, 0xFF1D2532);
        g.outline(x, y, w, h, 0xff758596);
        g.outline(x + 3, y + 3, w - 6, h - 6, 0xFF243148);
        g.text(font, title, x + 15, y + 13, GOLD, false);
        g.text(font, (page + 1) + " / 4", x + w - 45, y + 13, INK, false);
        for (int i = 0; i < 4; i++)
            g.fill(x + 15 + i * (w - 30) / 4, y + 28, x + 12 + (i + 1) * (w - 30) / 4,
                y + 30, i <= page ? GOLD : 0xFF314259);
        g.text(font, label(Integer.toString(page)), x + 15, y + 40, INK, false);
        int top = y + 62;
        for (int i = 0; i < rows(); i++) {
            g.fill(x + 17, top + 2, x + 22, top + 7, GOLD);
            g.fill(x + 18, top + 3, x + 21, top + 6, 0xFF1D2532);
            g.text(font, line(i * 2), x + 31, top, 0xFF9FDCCD, false);
            top = paragraph(g, line(i * 2 + 1), x + 31, top + 12, w - 46, INK) + (page == 1 ? 8 : 14);
        }
        if (page == 1) paragraph(g, label(status()), x + 108, y + h - 60, w - 122, GOLD);
    }
}
