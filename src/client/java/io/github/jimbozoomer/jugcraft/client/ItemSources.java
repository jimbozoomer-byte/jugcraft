package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** A reading aid for the stock pack. Never infer a discovery, a learned recipe or a chest's contents. */
final class ItemSources {
    record Band(int low, int high) {}
    record Note(String category, String title, String note, List<String> items, String icon, List<Integer> band) {
        Band depth() { return band == null ? null : new Band(band.getFirst(), band.getLast()); }
    }
    record Hit(Item item, String name, String key, String words, String kind) {}
    final Map<Item,List<Note>> notes = new LinkedHashMap<>();
    final Map<Item,BlackpineAtlas.Page> hollow = new HashMap<>();
    final Map<Item,List<GuideProjects.Project>> projects = new HashMap<>();
    private final Map<Item,Hit> rows = new HashMap<>();
    private final List<Item> alternatives;
    private List<Hit> all;

    static List<Note> fieldNotes() {
        List<Note> out=new ArrayList<>();
        var gson = new Gson();
        var file = Jugcraft.id("encyclopedia/sources.json");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (var row : JsonParser.parseReader(reader).getAsJsonArray()) {
                try {
                    Note n = gson.fromJson(row, Note.class);
                    if (n.title().isBlank() || n.category().isBlank() || n.note().isBlank()
                            || Identifier.tryParse(n.icon()) == null || n.band()!=null &&
                            (n.band().size()!=2 || n.depth().low()>n.depth().high()))
                        throw new IllegalArgumentException("Bad source note");
                    out.add(new Note(n.category(), n.title(), n.note(), List.copyOf(n.items()), n.icon(), n.band()));
                } catch (RuntimeException e) {
                    LogUtils.getLogger().warn("Skipping invalid field note in {}", file, e);
                }
            }
        } catch (Exception e) {
            LogUtils.getLogger().warn("Could not open {}", file, e);
        }
        return out;
    }

    ItemSources(List<Item> alternatives) {
        this.alternatives = List.copyOf(alternatives);
        for(Note n:fieldNotes()) for(String key:n.items()) {
            Item item=item(key);
            if(item!=Items.AIR) notes.computeIfAbsent(item, ignored->new ArrayList<>()).add(n);
        }
        for (var page : BlackpineAtlas.contents().goods()) {
            Item item = item(page.icon());
            if (item != Items.AIR) hollow.put(item,page);
        }
        for (var project : GuideProjects.load()) for (var step : project.steps()) {
            Item item = item(step.item());
            if (item == Items.AIR) continue;
            var list = projects.computeIfAbsent(item, ignored -> new ArrayList<>());
            if (!list.contains(project)) list.add(project);
        }
    }

    static Item item(String key) {
        var id = Identifier.tryParse(key);
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
    }
    Hit hit(Item item) {
        return rows.computeIfAbsent(item, i -> {
            String name = WorkshopPlan.name(i), key = WorkshopPlan.key(i);
            var words = new StringJoiner(" ").add(name).add(key);
            String kind = "Item";
            if (projects.containsKey(i)) {
                kind = "Workshop guide";
                projects.get(i).forEach(p -> words.add(p.title()));
            }
            if (hollow.containsKey(i)) {
                kind = "Blackpine Atlas";
                var page = hollow.get(i);
                words.add("Krampus Hollow").add(page.note()).add(page.trail());
            }
            if (notes.containsKey(i)) {
                kind = notes.get(i).getFirst().category();
                for (var n : notes.get(i)) words.add(n.category()).add(n.title()).add(n.note());
            }
            return new Hit(i,name,key,FieldIndex.clean(words.toString()),kind);
        });
    }

    // Delay the large registry walk until the reader explicitly asks for every item.
    List<Hit> search(String input, boolean everything) {
        Collection<Item> pool = new LinkedHashSet<>();
        if (!alternatives.isEmpty()) pool.addAll(alternatives);
        else if (!everything) {
            pool.addAll(notes.keySet());
            pool.addAll(hollow.keySet());
            pool.addAll(projects.keySet());
        } else if (all == null) {
            var flags = Minecraft.getInstance().player.level().enabledFeatures();
            all = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR && i.isEnabled(flags)).map(this::hit)
                    .sorted(order()).toList();
        }
        List<Hit> candidates = everything && alternatives.isEmpty() ? all : pool.stream().map(this::hit).sorted(order()).toList();
        String q = FieldIndex.clean(input);
        if (q.isEmpty()) return candidates;
        String[] terms = q.split(" ");
        List<Hit> exact = new ArrayList<>(), names = new ArrayList<>(), related = new ArrayList<>();
        outer: for (var h : candidates) {
            for (String term : terms) if (!h.words().contains(term)) continue outer;
            if (h.name().equalsIgnoreCase(q) || FieldIndex.clean(h.key()).equals(q)) exact.add(h);
            else if (FieldIndex.clean(h.name()+" "+h.key()).contains(q)) names.add(h);
            else related.add(h);
        }
        exact.addAll(names);
        exact.addAll(related);
        return exact;
    }
    private static Comparator<Hit> order() {
        return Comparator.comparing(Hit::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Hit::key);
    }
}
