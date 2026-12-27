package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MinerEdit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/** Per menu, in small slices while Search is visible. No registry walks during rendering or on the server. */
final class ClientMinerSearch {
    record Match(BlockItem item, String id, String group, String title, String search) {
        String identity() { return group.isEmpty() ? id : title; }
    }

    private final Iterator<Item> source = BuiltInRegistries.ITEM.iterator();
    private final List<Match> blocks = new ArrayList<>(), tags = new ArrayList<>(), mods = new ArrayList<>();
    private final HashSet<String> seen = new HashSet<>();
    private final List<Match> hits = new ArrayList<>(), prefixes = new ArrayList<>(), other = new ArrayList<>();
    private String query = "";
    private boolean ready;
    private int page;

    boolean ready() { return ready; }
    int page() { return page; }
    int pages() { return Math.ceilDiv(hits.size(), 4); }
    int count() { return hits.size(); }
    void turn(int delta) { page = Math.clamp(page + delta, 0, Math.max(0, pages() - 1)); }
    Match row(int i) { return i < 0 || i + page * 4 >= hits.size() ? null : hits.get(i + page * 4); }

    void tick() {
        if (ready) return;
        for (int n = 0; n < 768 && source.hasNext(); n++) {
            if (!(source.next() instanceof BlockItem item) || !MinerEdit.selectable(item)) continue;
            var key = BuiltInRegistries.ITEM.getKey(item);
            String id = key.toString();
            if (id.length() > 256) continue;
            String name = item.getDefaultInstance().getHoverName().getString();
            blocks.add(new Match(item, id, "", name, (name.toLowerCase(Locale.ROOT) + " " + id).replace('_', ' ')));
            String mod = "@" + key.getNamespace();
            if (seen.add(mod)) mods.add(new Match(item, id, "*", mod, mod.replace('_', ' ')));
            item.builtInRegistryHolder().tags().map(t -> t.location().toString()).sorted().limit(128).forEach(tag -> {
                if (tag.length() <= 256 && seen.add("#" + tag))
                    tags.add(new Match(item, id, tag, "#" + tag, "#" + tag.replace('_', ' ')));
            });
        }
        if (!source.hasNext()) {
            ready = true;
            tags.sort(Comparator.comparing(Match::title));
            mods.sort(Comparator.comparing(Match::title));
            search(query);
        }
    }

    void search(String text) {
        query = text;
        page = 0;
        hits.clear();
        if (!ready) return;
        String find = text.toLowerCase(Locale.ROOT).strip().replace('_', ' ');
        var pool = find.startsWith("#") ? tags : find.startsWith("@") ? mods : blocks;
        String needle = pool == blocks ? find : find.substring(1);
        if (find.isEmpty()) {
            hits.addAll(pool);
            return;
        }
        prefixes.clear();
        other.clear();
        for (var match : pool) {
            if (!match.search.contains(needle)) continue;
            if (!needle.isEmpty() && (match.title.equalsIgnoreCase(find)
                    || match.identity().replace('_', ' ').equals(find))) {
                hits.add(match);
            } else if (pool == blocks && match.search.startsWith(needle)) prefixes.add(match);
            else other.add(match);
        }
        hits.addAll(prefixes);
        hits.addAll(other);
    }
}
