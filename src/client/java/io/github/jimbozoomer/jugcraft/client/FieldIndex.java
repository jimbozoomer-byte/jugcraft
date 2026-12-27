package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonElement;
import io.github.jimbozoomer.jugcraft.guide.ContentFamily;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Goal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Built on demand. Only the current reader's server pages can supply live topics and recipes. */
final class FieldIndex {
    sealed interface Target permits Topic, Handbook, Atlas, MapPage, Journey, ProjectPage, Missing {}
    record Topic(String page, int section) implements Target {}
    record Handbook(int chapter, int page, String name) implements Target {}
    record Atlas(BlackpineAtlas.Page page) implements Target {}
    record ProjectPage(String route,String id) implements Target {}
    record MapPage(int route) implements Target {}
    record Journey(FieldJournal.Path path) implements Target {}
    record Missing() implements Target {}

    record Entry(String key, String title, String group, String icon, String preview, String words, Target target) {
        int score(String query, String[] tokens) {
            if (query.isEmpty()) return 0;
            for (String word : tokens) if (!words.contains(word)) return -1;
            String name = clean(title);
            if (name.equals(query)) return 5;
            if (name.startsWith(query)) return 4;
            if (name.contains(query)) return 3;
            if (Arrays.stream(tokens).allMatch(name::contains)) return 2;
            return clean(group).contains(query) ? 1 : 0;
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Map<String, Integer> duplicates = new HashMap<>();
    private final Map<String, String> names = new HashMap<>();

    static String clean(String s) {
        return s.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ').strip().replaceAll("\\s+", " ");
    }
    static String name(Goal goal) { return Component.translatable(goal.title()).getString(); }
    static String hint(Goal goal) { return Component.translatable(goal.hint()).getString(); }
    static String words(Goal goal) { return clean(name(goal) + " " + hint(goal) + " " + goal.icon()); }
    static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    private String item(String id) {
        return names.computeIfAbsent(id, key -> {
            Identifier parsed = Identifier.tryParse(key);
            if (parsed == null || !BuiltInRegistries.ITEM.containsKey(parsed)) return "";
            return BuiltInRegistries.ITEM.getValue(parsed).getDefaultInstance().getHoverName().getString();
        });
    }

    // Index aliases alongside item names. Only index pages the reader can already open.
    private final Map<String, String> keywords = new HashMap<>();
    private String terms(String id) {
        return keywords.computeIfAbsent(id, key -> {
            String name = item(key);
            if (name.isEmpty()) return "";
            var family = ContentFamily.of(BuiltInRegistries.ITEM.getValue(Identifier.parse(key)));
            return family == null ? name : name + " " + family.keywords();
        });
    }

    private void add(String slug, String title, String group, String icon, String preview, String detail, Target target) {
        String stable = slug + "/" + duplicates.merge(slug, 1, Integer::sum);
        String key = UUID.nameUUIDFromBytes(stable.getBytes(StandardCharsets.UTF_8)).toString();
        String words = clean(String.join(" ", title, group, icon, terms(icon), preview, detail));
        entries.put(key, new Entry(key, title, group, icon, preview, words, target));
    }

    FieldIndex() {
        for (var path : FieldJournal.paths()) {
            StringJoiner detail = new StringJoiner(" ");
            for (var goal : path.goals()) detail.add(words(goal)).add(terms(goal.icon()));
            add("path/" + path.goals().getFirst().id(), path.title(), path.group(), path.goals().getFirst().icon(),
                    path.intro(), detail.toString(), new Journey(path));
        }
        add("map/technology", "Technology map", "Progression", "jugcraft:steel_ingot",
                "Follow machinery from bronze to electric power. Open a stop to see its connections and recipes.",
                "technology route workshop", new MapPage(0));
        add("map/magic", "Magic map", "Progression", "jugcraft:initiate_wand",
                "Trace the branches of magic and pick a spellcraft project to work toward.",
                "magic route spellbook", new MapPage(1));
        for (var p : GuideProjects.load()) {
            var detail=new StringJoiner(" ").add(p.shortTitle());
            for (var s : p.steps()) detail.add(s.title()).add(s.text()).add(s.item()).add(terms(s.item()));
            add("project/"+p.id(),p.title(),p.route().equals("magic")?"Magic project":"Workshop project",
                    p.icon(),p.intro(),detail.toString(),new ProjectPage(p.route(),p.id()));
        }
        livePages();
        handbook();
        var atlas = BlackpineAtlas.contents();
        for (var group : List.of(atlas.stops(), atlas.goods(), atlas.goals())) for (var p : group) {
            String name = p.goal() == null ? p.title().isEmpty() ? item(p.icon()) : p.title()
                    : Component.translatable(p.title()).getString();
            String note = p.goal() == null ? p.note() : Component.translatable(p.note()).getString();
            var extra = new StringJoiner(" ").add("krampus blackpine atlas long night").add(p.trail());
            if (p.cells() != null) for (String cell : p.cells()) extra.add(cell).add(terms(cell));
            add("atlas/" + (p.goal() != null ? p.goal() : atlas.goods().contains(p) ? p.icon() : p.title()),
                    name, "Hollow / " + (p.goal() == null ? p.group() : "Collection"), p.icon(), note,
                    extra.toString(), new Atlas(p));
        }
    }

    private void livePages() {
        for (var page : EncyclopediaClient.navigator().pages()) {
            int index = 0;
            for (var section : EncyclopediaScreen.topics(page)) {
                String title = section.title().getString();
                StringJoiner text = new StringJoiner(" "), extra = new StringJoiner(" ");
                String icon = "";
                for (var row : section.rows()) {
                    String line = row.text().getString();
                    if (!line.equals(title) && !line.isBlank()) text.add(line);
                    for (var i : row.icons()) {
                        if (icon.isEmpty()) icon = id(i);
                        extra.add(id(i)).add(terms(id(i)));
                    }
                    row.grid().ifPresent(grid -> {
                        extra.add(id(grid.result())).add(terms(id(grid.result())));
                        for (var slot : grid.slots()) for (var i : slot) extra.add(id(i)).add(terms(id(i)));
                    });
                }
                if (icon.isEmpty()) icon = EncyclopediaScreen.chapterIcon(page.id(), page);
                add("live/" + page.id() + "/" + title, title, page.title().getString(), icon,
                        text.toString(), extra.toString(), new Topic(page.id(), index++));
            }
        }
    }

    private void append(JsonElement part, StringJoiner words) {
        if (part.isJsonObject()) part.getAsJsonObject().entrySet().forEach(k -> append(k.getValue(), words));
        else if (part.isJsonArray()) part.getAsJsonArray().forEach(p -> append(p, words));
        else if (part.isJsonPrimitive() && part.getAsJsonPrimitive().isString()) {
            String value = part.getAsString();
            words.add(value);
            if (value.contains(":")) words.add(terms(value));
        }
    }

    private void handbook() {
        int chapter = 0;
        for (var c : HandbookScreen.readChapters()) {
            String name = c.get("title").getAsString();
            int index = 0;
            for (var element : c.getAsJsonArray("pages")) {
                var p = element.getAsJsonObject();
                var text = new StringJoiner(" ");
                if (p.has("text")) p.getAsJsonArray("text").forEach(line -> text.add(line.getAsString()));
                var extra = new StringJoiner(" ");
                append(p, extra);
                String title = p.get("title").getAsString();
                add("book/" + name + "/" + title, title, "Handbook / " + name,
                        p.has("icon") ? p.get("icon").getAsString() : "minecraft:book",
                        text.toString(), extra.toString(), new Handbook(chapter, index++, name));
            }
            chapter++;
        }
    }

    Entry get(String key) { return entries.get(key); }

    List<Entry> search(int mode, String input, FieldJournal.Snapshot notes) {
        var candidates = new ArrayList<Entry>();
        if (mode == 2) {
            for (String key : notes.marks().reversed()) {
                candidates.add(entries.getOrDefault(key, new Entry(key, "Page unavailable", "Saved",
                        "minecraft:paper", "This page is outside your current edition or discoveries. You can remove the bookmark.",
                        "page unavailable", new Missing())));
            }
        } else {
            for (var e : entries.values()) if (mode == 0 || e.target instanceof Journey) candidates.add(e);
        }
        String query = clean(input);
        if (query.isEmpty()) return candidates;
        String[] tokens = query.split(" ");
        var ranked = new ArrayList<Entry>();
        var scores = new HashMap<String, Integer>();
        for (var e : candidates) {
            int score = e.score(query, tokens);
            if (score >= 0) { ranked.add(e); scores.put(e.key, score); }
        }
        ranked.sort(Comparator.comparingInt(e -> -scores.get(e.key)));
        return ranked;
    }

    /** Prefer an exact illustrated item or a relevant live topic, then the curated chapter. */
    Entry reading(FieldJournal.Path path, Goal goal) {
        Entry best = null;
        int high = 0;
        for (Entry e : entries.values()) {
            boolean match = e.icon.equals(goal.icon());
            int score = switch (e.target) {
                case Atlas a when path.target().equals("atlas") -> match && a.page.goal() == null ? 6
                        : goal.id().equals("long_night/" + a.page.goal()) ? 4 : 0;
                case Handbook b when path.group().equals("Workshop") -> {
                    boolean chapter = path.target().equals("book/" + b.name);
                    yield match && chapter ? 8 : goal.id().equals("root") && chapter && b.page == 0 ? 7
                            : match ? 5 : chapter && b.page == 0 ? 2 : 0;
                }
                case Topic t when !path.target().equals("atlas") -> {
                    boolean chapter = path.target().equals("page/" + t.page);
                    yield match && chapter ? 7 : match && !t.page.equals("inspect") ? 4 : chapter ? 2 : 0;
                }
                case MapPage m -> m.route == (path.group().equals("Magic") ? 1 : 0) ? 1 : 0;
                default -> 0;
            };
            if (score > high) { best = e; high = score; }
        }
        return best;
    }
}
