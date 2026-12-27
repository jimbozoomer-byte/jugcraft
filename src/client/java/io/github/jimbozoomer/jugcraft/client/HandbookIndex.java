package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopAliases;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Built on the first query in the current edition. No registry scans or network traffic. */
final class HandbookIndex {
	record Link(int chapter, int page, String title) {}

	/** Only point at pages that explain a product. An icon alone can be just an illustration. */
	static Map<String, Link> recipes(List<JsonObject> chapters) {
		Map<String, Link> links = new HashMap<>();
		for (int chapter = 0; chapter < chapters.size(); chapter++) {
			var section = chapters.get(chapter);
			String title = section.get("title").getAsString();
			if (!section.has("group") && !title.equals("JUGANISM") && !title.equals("Getting Started")) continue;
			int number = 0;
			for (var raw : section.getAsJsonArray("pages")) {
				var page = raw.getAsJsonObject();
				var link = new Link(chapter, number++, page.get("title").getAsString());
				if (page.has("craft")) links.putIfAbsent(page.getAsJsonObject("craft").get("result").getAsString(), link);
				if (page.has("products")) {
					for (var product : page.getAsJsonArray("products")) links.putIfAbsent(product.getAsString(), link);
				}
			}
		}
		return links;
	}

	record Entry(int chapter, int page, int content, String title, String product, String body, List<String> outputs, boolean retired) {}
	private final List<Entry> pages = new ArrayList<>();

	HandbookIndex(List<JsonObject> chapters) {
		Map<String, String> names = new HashMap<>();
		// Workshop chapters share some pages. Keep the topic words on each copy so a search
		// for a group can still jump there, but show only one result for identical content.
		Map<JsonObject, Integer> shared = new HashMap<>();
		for (int chapter = 0; chapter < chapters.size(); chapter++) {
			var section = chapters.get(chapter);
			int number = 0;
			for (var raw : section.getAsJsonArray("pages")) {
				var page = raw.getAsJsonObject();
				String title = normalize(page.get("title").getAsString());
				String icon = page.get("icon").getAsString();
				String product = item(icon, names);
				boolean retired = !page.has("craft") && WorkshopAliases.retiredStation(Identifier.tryParse(icon));
				var body = new StringBuilder(section.get("title").getAsString());
				if (section.has("group")) body.append(' ').append(section.get("group").getAsString());
				if (section.has("hint")) body.append(' ').append(section.get("hint").getAsString());
				append(body, page, names);
				int content = section.has("group") ? shared.computeIfAbsent(page, ignored -> pages.size()) : pages.size();
				// A recipe for the requested part should precede pages which merely use it.
				var outputs = new ArrayList<String>();
				if (page.has("craft")) outputs.addAll(aliases(page.getAsJsonObject("craft").get("result")));
				if (page.has("products")) for (var result : page.getAsJsonArray("products")) outputs.addAll(aliases(result));
				pages.add(new Entry(chapter, number++, content, title, product, normalize(body.toString()), List.copyOf(outputs), retired));
			}
		}
	}

	private static List<String> aliases(JsonElement result) {
		var id = Identifier.tryParse(result.getAsString());
		return id != null && BuiltInRegistries.ITEM.containsKey(id) ? WorkshopAliases.of(id) : List.of();
	}

	// Page text, steps, crafting ingredients and processing recipes share the same index.
	private static void append(StringBuilder text, JsonElement value, Map<String, String> names) {
		if (value.isJsonObject()) {
			for (var field : value.getAsJsonObject().entrySet()) append(text, field.getValue(), names);
		} else if (value.isJsonArray()) {
			for (var node : value.getAsJsonArray()) append(text, node, names);
		} else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
			String word = value.getAsString();
			text.append(' ').append(word.indexOf(':') > 0 && word.indexOf(' ') < 0 ? item(word, names) : word);
		}
	}

	private static String item(String id, Map<String, String> names) {
		return names.computeIfAbsent(id, key -> {
			var ref = Identifier.tryParse(key);
			if (ref != null && BuiltInRegistries.ITEM.containsKey(ref)) {
				var stack = BuiltInRegistries.ITEM.getValue(ref).getDefaultInstance();
				return normalize(stack.getHoverName().getString() + " " + key + " " + String.join(" ", WorkshopAliases.of(ref)));
			}
			return normalize(key);
		});
	}

	static String normalize(String text) {
		return text.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ').strip();
	}

	List<Entry> find(String query) {
		String[] words = query.split("\\s+");
		var exact = new ArrayList<Entry>();
		var products = new ArrayList<Entry>();
		var retired = new ArrayList<Entry>();
		var titles = new ArrayList<Entry>();
		var items = new ArrayList<Entry>();
		var rest = new ArrayList<Entry>();
		var found = new BitSet(pages.size());
		for (var entry : pages) {
			if (found.get(entry.content)) continue;
			if (entry.title.equals(query)) {
				// Keep the old operating instructions directly after any available replacements.
				if (entry.retired) retired.add(entry);
				else exact.add(entry);
			} else if (entry.outputs.contains(query)) products.add(entry);
			else if (contains(entry.title, words)) titles.add(entry);
			else if (contains(entry.product, words)) items.add(entry);
			else if (contains(entry.body, words)) rest.add(entry);
			else continue;
			found.set(entry.content);
		}
		exact.addAll(products);
		exact.addAll(retired);
		exact.addAll(titles);
		exact.addAll(items);
		exact.addAll(rest);
		return exact;
	}

	private static boolean contains(String value, String[] words) {
		for (String word : words) if (!value.contains(word)) return false;
		return true;
	}
}
