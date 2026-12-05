package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import io.github.jimbozoomer.jugcraft.client.FieldIndex.*;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Goal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Path;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A searchable two-page insert. The original book, query and exact selection survive a trip into another guide. */
public final class FieldIndexScreen extends Screen {
    private static final int NIGHT = 0xff20283b, GOLD = 0xffefc369, MINT = 0xff97dbbb, IVORY = 0xffffefd0;
    private final EncyclopediaScreen parent;
    private final String origin;
    private final int originalSection;
    private final Runnable changed = () -> stale = true;
    private final List<Key> rows = new ArrayList<>(), stars = new ArrayList<>(), tabs = new ArrayList<>();
    private FieldIndex index;
    private FieldJournal.Snapshot notes;
    private boolean stale;
    private List<Entry> matches = List.of();
    private List<FormattedCharSequence> lines = List.of();
    private Entry selected, destination;
    private Goal goal;
    private EditBox search;
    private Key save, read, quest, pin, more, less, prev, next;
    private int mode, first, paragraph, capacity, lineCount, x, y, w, h, left, right, span, rowHeight, banner, foot;
    private String query = "";
    private boolean firstVisit = true;

    FieldIndexScreen(EncyclopediaScreen parent, int mode) {
        super(Component.literal("Field index"));
        this.parent = parent;
        this.mode = mode;
        origin = parent.isHome() ? "" : parent.page();
        originalSection = parent.section();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { EncyclopediaClient.unlisten(changed); }
    @Override public void onClose() {
        if (!origin.isEmpty()) parent.showTopic(origin, originalSection);
        minecraft.gui.setScreen(parent);
    }

    private Key key(int a, int b, int width, int height, String label, Runnable action) {
        return addRenderableWidget(new Key(a, b, width, height, label, action));
    }

    @Override protected void init() {
        EncyclopediaClient.unlisten(changed);
        EncyclopediaClient.listen(changed);
        notes = FieldJournalClient.notes();
        FieldJournalClient.send("read", "");
        if (index == null || stale || edition != EncyclopediaClient.navigator().applied()) refreshIndex();
        w = Math.min(700, width - 8); h = Math.min(410, height - 8);
        x = (width - w) / 2; y = (height - h) / 2;
        left = x + 18; right = x + w / 2 + 14; span = w / 2 - 33; foot = y + h - 37;
        banner = Math.clamp((h - 175) / 2, 32, 82);
        search = addRenderableWidget(new EditBox(font, left, y + 37, span, 18, Component.literal("Search guides")));
        search.setMaxLength(80);
        search.setHint(Component.literal(span < 170 ? "Find a page" : "Item, recipe, place or goal"));
        search.setValue(query);
        search.setResponder(s -> { query = s; filter(false); });
        tabs.clear();
        String[] labels = {"All", "Goals", "Saved"};
        for (int i = 0; i < 3; i++) {
            int tab = i;
            tabs.add(key(left + i * span / 3, y + 58, (i + 1) * span / 3 - i * span / 3 - 1, 17, labels[i], () -> {
                mode = tab; search.setValue(""); filter(false);
            }));
        }
        rows.clear();
        int available = foot - 22 - (y + 79);
        capacity = Math.max(3, available / (h >= 295 ? 31 : 23));
        rowHeight = available / capacity;
        for (int i = 0; i < capacity; i++) {
            int slot = i;
            rows.add(key(left, y + 79 + i * rowHeight, span, rowHeight - 1, "", () -> choose(matches.get(first + slot), null)));
        }
        prev = key(left, foot - 20, 22, 17, "<", () -> turn(-1));
        next = key(left + span - 22, foot - 20, 22, 17, ">", () -> turn(1));
        key(left, foot, span, 18, "Back to book", this::onClose);
        stars.clear();
        int max = FieldJournal.paths().stream().mapToInt(p -> p.goals().size()).max().orElse(1);
        for (int i = 0; i < max; i++) {
            int n = i;
            stars.add(key(right, y + 50, 18, 19, "", () -> choose(selected, path().goals().get(n))));
        }
        less = key(right, foot - 42, 21, 17, "<", () -> advance(-1));
        more = key(right + span - 21, foot - 42, 21, 17, ">", () -> advance(1));
        save = key(right, foot - 21, span, 18, "Save", () ->
                FieldJournalClient.send(saved() ? "forget" : "save", selected.key()));
        pin = key(right, foot - 21, 50, 18, "Pin", () ->
                FieldJournalClient.send("pin", pinned() ? "" : goal.id()));
        read = key(right, foot, span, 18, "Read", this::open);
        quest = key(right + span / 2 + 1, foot, span - span / 2 - 1, 18, "Quest", () ->
                minecraft.gui.setScreen(new QuestScreen(this, goal.id())));
        filter(true);
        if (firstVisit && mode == 1 && !notes.pin().isEmpty()) resume();
        firstVisit = false;
        if (mode == 0) setInitialFocus(search);
    }

    private int edition = -1;

    private void refreshIndex() {
        index = new FieldIndex();
        edition = EncyclopediaClient.navigator().applied();
        stale = false;
    }

    private void resume() {
        var tracked = FieldJournal.goal(notes.pin());
        if (tracked == null) return;
        for (var entry : matches) if (entry.target() instanceof Journey j && j.path().goals().contains(tracked)) {
            choose(entry, tracked); break;
        }
    }

    @Override public void tick() {
        var fresh = FieldJournalClient.notes();
        if (stale || fresh != notes) {
            if (stale) refreshIndex();
            boolean arriving = notes.counts().isEmpty() && !fresh.counts().isEmpty();
            notes = fresh;
            filter(true);
            if (arriving && mode == 1 && query.isBlank()) resume();
        }
    }

    private Path path() {
        return selected != null && selected.target() instanceof Journey j ? j.path() : null;
    }
    private boolean saved() { return selected != null && notes.marks().contains(selected.key()); }
    private boolean pinned() { return goal != null && notes.pin().equals(goal.id()); }
    private boolean done(Goal g) { return notes.count(g) >= g.total(); }
    private String status(Goal g) {
        int count = notes.count(g);
        if (notes.counts().isEmpty()) return "Reading…";
        return count < 0 ? "Unavailable" : done(g) ? "Complete" : count + " / " + g.total();
    }

    private void filter(boolean preserve) {
        matches = index.search(mode, query, notes);
        if (preserve && selected != null) for (var entry : matches) if (entry.key().equals(selected.key())) {
            int old = paragraph;
            choose(entry, goal);
            paragraph = Math.min(old, (Math.max(0, lines.size() - 1) / lineCount) * lineCount);
            update();
            return;
        }
        choose(matches.isEmpty() ? null : matches.getFirst(), null);
    }

    private void choose(Entry entry, Goal step) {
        selected = entry;
        first = entry == null ? 0 : matches.indexOf(entry) / capacity * capacity;
        paragraph = 0;
        goal = step;
        String body = entry == null ? mode == 2 && query.isBlank()
                ? "Choose a page or a path and press Save. Return here to open it again."
                : "Try a shorter name, an ingredient or a different tab." : entry.preview();
        if (path() != null) {
            var goals = path().goals();
            if (step == null || !goals.contains(step)) {
                String needle = FieldIndex.clean(query);
                goal = goals.stream().filter(g -> !needle.isEmpty() && FieldIndex.words(g).contains(needle)).findFirst()
                        .or(() -> goals.stream().filter(g -> g.id().equals(notes.pin())).findFirst())
                        .or(() -> goals.stream().filter(g -> !done(g)).findFirst()).orElse(goals.getFirst());
            }
            destination = index.reading(path(), goal);
            body = FieldIndex.name(goal) + "   /   " + status(goal) + "\n" + FieldIndex.hint(goal) + "\n\n" + body;
        } else {
            goal = null;
            destination = entry != null && !(entry.target() instanceof Missing) ? entry : null;
        }
        lines = font.split(Component.literal(body), span - 4);
        lineCount = Math.max(1, (foot - 44 - textY()) / (font.lineHeight + 1));
        update();
    }

    private int textY() { return y + 53 + banner; }
    private void turn(int sign) {
        int offset = first + sign * capacity;
        if (offset >= 0 && offset < matches.size()) choose(matches.get(offset), null);
    }
    private void advance(int sign) {
        int offset = paragraph + sign * lineCount;
        if (offset >= 0 && offset < lines.size()) { paragraph = offset; update(); }
    }

    private void update() {
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).chosen = mode == i;
        for (int i = 0; i < rows.size(); i++) {
            Key key = rows.get(i);
            key.show(first + i < matches.size());
            if (!key.visible) continue;
            Entry e = matches.get(first + i);
            key.chosen = e == selected;
            key.icon = e.icon();
            String group = e.group();
            if (e.target() instanceof Journey j) {
                var tasks = j.path().goals();
                group += "    " + tasks.stream().filter(this::done).count() + "/" + tasks.size();
                if (tasks.stream().anyMatch(g -> g.id().equals(notes.pin()))) group += "   Pinned";
            }
            key.label(e.title(), group);
        }
        prev.active = first > 0;
        next.active = first + capacity < matches.size();
        for (int i = 0; i < stars.size(); i++) {
            Key key = stars.get(i);
            key.show(path() != null && i < path().goals().size());
            if (!key.visible) continue;
            var g = path().goals().get(i);
            int n = path().goals().size();
            key.setX(right + span * (2 * i + 1) / (2 * n) - 9);
            key.setY(y + 46 + banner / 2 - 9 + (banner < 44 ? 0 : i % 2 == 0 ? 6 : -6));
            key.medallion = true;
            key.icon = g.icon();
            key.chosen = g == goal;
            key.complete = done(g);
            key.label(FieldIndex.name(g), status(g) + "\n" + FieldIndex.hint(g));
        }
        less.show(lines.size() > lineCount); more.show(less.visible);
        less.active = paragraph > 0;
        more.active = paragraph + lineCount < lines.size();
        save.show(selected != null);
        boolean full = !saved() && notes.marks().size() >= FieldJournal.LIMIT;
        save.active = selected != null && !full;
        save.setWidth(goal == null ? span : span / 2 - 1);
        save.label(saved() ? "Remove" : full ? "List full" : "Save",
                saved() ? "Remove this bookmark" : full ? "Remove a saved page to make room" : "Add to saved pages");
        pin.show(goal != null);
        pin.setX(right + span / 2 + 1);
        pin.setWidth(span - span / 2 - 1);
        pin.active = goal != null && (pinned() || notes.count(goal) >= 0);
        pin.label(pinned() ? "Unpin" : "Pin goal", "Show one goal while you play");
        quest.show(goal != null);
        quest.label(span < 165 ? "Quest" : "Quest details", "See each objective and the items you still need");
        read.setWidth(goal == null ? span : span / 2 - 1);
        read.show(destination != null);
        if (destination != null) read.label(goal == null ? "Open page" : "Read   " + destination.title(), destination.group());
    }

    private void open() {
        openReading(this, parent.back(), destination);
    }

    static void openAtlas(Screen caller, BlackpineAtlas.Page page) {
        var counts = BlackpineAtlas.contents().goals().stream().map(p -> {
            Goal g = FieldJournal.goal("long_night/" + p.goal());
            return g == null ? -1 : FieldJournalClient.notes().count(g);
        }).toList();
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(BlackpineAtlasScreen.fromIndex(caller, page, counts));
    }

    static void openReading(Screen caller, EncyclopediaScreen.Back back, Entry destination) {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (destination == null) return;
        switch (destination.target()) {
            case Topic t -> {
                var reader = new EncyclopediaScreen(back);
                reader.showTopic(t.page(), t.section());
                reader.returnTo(caller);
                minecraft.gui.setScreen(reader);
            }
            case Handbook b -> minecraft.gui.setScreen(new HandbookScreen(b.chapter(), b.page(), caller));
            case ProjectPage p -> minecraft.gui.setScreen(new ProjectScreen(caller,p.route(),p.id()));
            case MapPage m -> {
                var reader = new EncyclopediaRoutesScreen(caller);
                minecraft.gui.setScreen(reader);
                reader.showMap(m.route());
            }
            case Atlas a -> openAtlas(caller, a.page());
            default -> { }
        }
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy == 0) return super.mouseScrolled(mx, my, dx, dy);
        if (mx >= right) advance(dy < 0 ? 1 : -1);
        else turn(dy < 0 ? 1 : -1);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.input();
        if (key == InputConstants.KEY_F && event.hasControlDown() && search.visible) {
            setFocused(search);
            search.moveCursorToEnd(false);
            search.setHighlightPos(0);
            return true;
        }
        if (key == InputConstants.KEY_F6) {
            if (getFocused() == read && search.visible) setFocused(search);
            else if (read.visible && read.active) setFocused(read);
            else if (search.visible) setFocused(search);
            return true;
        }
        if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
            int sign = key == InputConstants.KEY_PAGEUP ? -1 : 1;
            if (getFocused() instanceof Key b && b.getX() >= right) advance(sign);
            else {
                turn(sign);
                if (rows.contains(getFocused()) && !matches.isEmpty()) setFocused(rows.get(0));
            }
            return true;
        }
        if (!search.isFocused() && key == InputConstants.KEY_BACKSPACE) { onClose(); return true; }
        if (event.input() == InputConstants.KEY_ESCAPE && !query.isEmpty()) { search.setValue(""); return true; }
        if (search.isFocused()) {
            int move = switch (event.input()) {
                case InputConstants.KEY_DOWN -> 1;
                case InputConstants.KEY_UP -> -1;
                default -> 0;
            };
            if (move != 0) {
                int i = matches.indexOf(selected) + move;
                if (i >= 0 && i < matches.size()) choose(matches.get(i), null);
                return true;
            }
            if (event.input() == InputConstants.KEY_RETURN) { open(); return true; }
        } else if (EncyclopediaClient.key().matches(event)) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xb20c1118);
        BookArt.book(g, x, y, w, h);
    }

    private void text(GuiGraphicsExtractor g, String text, int a, int b, int limit, int color) {
        g.text(font, BookArt.fit(font, text, limit), a, b, color, false);
    }
    private void center(GuiGraphicsExtractor g, String label, int a, int b, int limit, int color) {
        String fit = BookArt.fit(font, label, limit);
        g.text(font, fit, a - font.width(fit) / 2, b, color, false);
    }

    private void sky(GuiGraphicsExtractor g) {
        int top = y + 46, mid = top + banner / 2;
        g.fill(right, top, right + span, top + banner, NIGHT);
        g.outline(right, top, span, banner, BookArt.GOLD);
        for (int i = 0; i < span / 5; i++) {
            int a = right + 4 + (i * 83 % (span - 8));
            int b = top + 4 + ((i * i * 17 + i * 7) % (banner - 8));
            BookArt.star(g, a, b, i % 8 == 0 ? 1 : 0, i % 5 == 0 ? 0xffb9ac8a : 0xff68768a);
        }
        if (goal != null) {
            if (banner >= 68) {
                center(g, "Choose a goal", right + span / 2, top + 6, span - 12, IVORY);
                long complete = path().goals().stream().filter(this::done).count();
                center(g, complete + " of " + path().goals().size() + " complete", right + span / 2,
                        top + banner - 13, span - 12, MINT);
            }
            for (int i = 1; i < path().goals().size(); i++) {
                Key a = stars.get(i - 1), b = stars.get(i);
                BookArt.line(g, a.getX() + 9, a.getY() + 9, b.getX() + 9, b.getY() + 9,
                        a.complete ? MINT : 0xffad9464);
            }
        } else {
            int cx = right + span / 2;
            BookArt.line(g, right + 10, mid, right + span - 10, mid, 0xff786448);
            BookArt.star(g, cx - span / 3, mid, 3, GOLD);
            BookArt.star(g, cx + span / 3, mid, 3, GOLD);
            int radius = Math.min(25, banner / 2 - 3);
            g.fill(cx - radius, mid - 4, cx + radius + 1, mid + 5, NIGHT);
            BookArt.circle(g, cx, mid, radius, GOLD);
            int scale = radius > 21 ? 2 : 1;
            g.pose().pushMatrix();
            g.pose().translate(cx - 8 * scale, mid - 8 * scale);
            g.pose().scale(scale, scale);
            BookArt.icon(g, selected == null ? "minecraft:book" : selected.icon(), 0, 0);
            g.pose().popMatrix();
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        text(g, mode == 1 ? "Goal paths" : mode == 2 ? "Saved pages" : "Field index", left, y + 20, span, BookArt.INK);
        String range = matches.isEmpty() ? "0" : (first + 1) + "–" + Math.min(matches.size(), first + capacity) + " / " + matches.size();
        center(g, range, left + span / 2, foot - 15, span - 46, BookArt.MUTED);
        text(g, selected == null ? "No pages" : selected.title(), right, y + 20, span, BookArt.INK);
        if (selected != null) {
            String sub = selected.group();
            if (path() != null) sub += "   /   " + (path().goals().indexOf(goal) + 1) + " of " + path().goals().size();
            text(g, sub, right, y + 32, span, BookArt.MUTED);
        }
        sky(g);
        for (int i = 0; i < lineCount && paragraph + i < lines.size(); i++)
            g.text(font, lines.get(paragraph + i), right + 2, textY() + i * (font.lineHeight + 1),
                    i + paragraph == 0 && goal != null ? BookArt.GREEN : BookArt.INK, false);
        if (more.visible) center(g, (paragraph / lineCount + 1) + " / " + ((lines.size() - 1) / lineCount + 1),
                right + span / 2, foot - 37, span - 48, BookArt.MUTED);
        else BookArt.rule(g, right + 3, foot - 31, span - 6);
        super.extractRenderState(g, mx, my, delta);
    }

    private final class Key extends Button {
        String icon = "", detail = "";
        boolean chosen, medallion, complete;
        Key(int x, int y, int w, int h, String label, Runnable action) {
            super(x, y, w, h, Component.literal(label), ignored -> action.run(), DEFAULT_NARRATION);
        }
        void show(boolean on) { visible = active = on; }
        void label(String name, String detail) {
            this.detail = detail;
            setMessage(Component.literal(name));
            setTooltip(Tooltip.create(Component.literal(name + "\n" + detail)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int a = getX(), b = getY();
            boolean lit = isHovered() || isFocused();
            if (medallion) {
                int accent = complete ? MINT : chosen || lit ? GOLD : 0xff928a78;
                g.fill(a, b, a + width, b + height, chosen ? 0xff51422e : NIGHT);
                g.outline(a, b, width, height, accent);
                if (chosen || lit) g.outline(a - 1, b - 1, width + 2, height + 2, GOLD);
                BookArt.icon(g, icon, a + 1, b + 1);
                if (complete) BookArt.star(g, a + width - 1, b + height - 2, 2, MINT);
                if (chosen) BookArt.star(g, a + 9, b + height + 3, 2, GOLD);
                return;
            }
            int ink = !active ? BookArt.MUTED : chosen ? IVORY : BookArt.INK;
            g.fill(a, b, a + width, b + height, chosen ? NIGHT : lit ? 0xffdfc699 : 0x45c09e60);
            g.fill(a, b + height - 1, a + width, b + height, chosen ? GOLD : 0x64876842);
            if (lit) g.outline(a, b, width, height, isFocused() && !chosen ? 0xff125c59 : BookArt.GOLD);
            if (icon.isEmpty()) {
                center(g, getMessage().getString(), a + width / 2, b + (height - 8) / 2, width - 4, ink);
            } else {
                BookArt.icon(g, icon, a + 4, b + (height - 16) / 2);
                text(g, getMessage().getString(), a + 24, b + (height >= 29 ? 5 : (height - 8) / 2), width - 27, ink);
                if (height >= 29) text(g, detail, a + 24, b + 17, width - 27, chosen ? GOLD : BookArt.MUTED);
            }
        }
    }
}
