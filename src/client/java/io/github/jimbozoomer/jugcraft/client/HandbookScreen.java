package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A selected workshop node, also used by direct recipe links. The atlas still owns the
 * camera and selected chapter. Ingredient navigation keeps its own short return trail.
 */
public class HandbookScreen extends Screen {
	private static final Identifier CONTENT = Jugcraft.id("handbook/en_us.json");
	private static final int FOOTER = 24;
	private static final int SCROLL_STEP = 12;
	/**
	 * Progression steps: a card's narrowest and widest width (cards share out the page width between them), its height
	 * and the gap (with an arrow) between cards.
	 */
	private static final int STEP_MIN_WIDTH = 56;
	private static final int STEP_MAX_WIDTH = 72;
	private static final int STEP_HEIGHT = 50;
	private static final int STEP_GAP = 8;

	private static final int WASH = 0xff354254;
	private static final int INK = 0xffebedf2;
	private static final int INK_LIGHT = 0xffb7c6d8;
	private static final int SLOT = 0xff445162;
	private static final int GOLD = 0xffffd884;
	private static final int CYAN = 0xff80e5ec;
	private static final int GREEN = 0xffaff478;

	private final List<JsonObject> chapters = new ArrayList<>();
	private int chapter;
	private int page;
	private int left;
	private int top;
	private int bookWidth;
	private int bookHeight;
	private int pageScroll;
	/** Height of the open page's scrolling body, measured as it is drawn. */
	private int pageHeight;
	private EditBox search;
	private Button clear;
	private HandbookIndex index;
	private String query = "";
	private List<HandbookIndex.Entry> results = List.of();
	private int selected;
	private Button topics;
	private Button pin;
	private @Nullable JsonObject listedPage;
	private @Nullable WorkshopKit kit;
	private Map<Item, Long> bag = Map.of();
	private Button back;
	private final ArrayDeque<Bookmark> history = new ArrayDeque<>();
	private final RecipeButton[] ingredients = new RecipeButton[13];
	private Map<String, HandbookIndex.Link> recipes = Map.of();
	private int ingredientCount;
	private record Bookmark(int chapter, int page, int body, String search, int selection) {}
	private Button previous;
	private Button next;
	/** The screen to go back to on close (the Encyclopedia), or null to close to the game. */
	private final @Nullable Screen parent;

	public HandbookScreen() {
		this(0, 0);
	}

	public HandbookScreen(int chapter, int page) {
		this(chapter, page, null);
	}

	public HandbookScreen(int chapter, int page, @Nullable Screen parent) {
		this(chapter, page, parent, false);
	}

	public static HandbookScreen engineering() {
		return new HandbookScreen(0, 0, null, true);
	}

	static HandbookScreen followFirstCircuit(Screen parent) {
		var guide = new HandbookScreen(0, 0, parent, true);
		for (int c = 0; c < guide.chapters.size(); c++) {
			var pages = guide.chapters.get(c).getAsJsonArray("pages");
			for (int p = 0; p < pages.size(); p++) {
				if (!pages.get(p).getAsJsonObject().get("title").getAsString().equals("Four more circuits")) continue;
				guide.chapter = c;
				guide.openPage(p);
				return guide;
			}
		}
		return guide;
	}

	private HandbookScreen(int chapter, int page, @Nullable Screen parent, boolean engineering) {
		this(chapter, page, parent, engineering, edition(readBook(), engineering));
	}

	HandbookScreen(int chapter, int page, @Nullable Screen parent, boolean engineering, List<JsonObject> source) {
		super(Component.translatable(engineering ? "item.jugcraft.juganism_engineering_guide"
				: "item.jugcraft.engineers_handbook"));
		this.page = page;
		this.parent = parent;
		chapters.addAll(source);
		recipes = HandbookIndex.recipes(chapters);
		this.chapter = Math.max(0, Math.min(chapter, chapters.size() - 1));
	}

	@Override
	public void onClose() {
		if (parent != null) {
			minecraft.gui.setScreen(parent);
		} else {
			super.onClose();
		}
	}

	static List<JsonObject> readChapters() {
		return edition(readBook(), false);
	}

	static JsonObject readBook() {
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(CONTENT);
		if (resource.isPresent()) {
			try (Reader reader = resource.get().openAsReader()) {
				return JsonParser.parseReader(reader).getAsJsonObject();
			} catch (Exception e) {
				Jugcraft.LOGGER.warn("Could not read the Engineer's Handbook", e);
			}
		}
		return new JsonObject();
	}

	static List<JsonObject> edition(JsonObject book, boolean engineering) {
		String key = engineering && book.has("engineering") ? "engineering" : "chapters";
		List<JsonObject> chapters = new ArrayList<>();
		if (book.has(key)) {
			for (JsonElement element : book.getAsJsonArray(key)) chapters.add(element.getAsJsonObject());
		}
		return chapters;
	}

	@Override
	protected void init() {
		AtlasArt.prepare();
		bookWidth = Math.min(322, width - 14);
		bookHeight = Math.min(220, height - 16);
		left = (width - bookWidth) / 2;
		top = (height - bookHeight) / 2;
		int footer = top + bookHeight - FOOTER + 3;
		String saved = search == null ? "" : search.getValue();
		search = addRenderableWidget(new EditBox(font, left + 9, footer, bookWidth - 213, 16, Component.literal("Search pages")));
		search.setMaxLength(80);
		search.setHint(Component.literal("Find  Ctrl+F").withColor(0xffd884));
		search.setValue(saved);
		search.setResponder(this::filter);
		clear = addRenderableWidget(Button.builder(Component.literal("×"), button -> {
			search.setValue("");
			setFocused(search);
		}).bounds(left + bookWidth - 201, footer, 15, 16).build());
		topics = addRenderableWidget(Button.builder(Component.literal("Topics"), button -> openTopics())
				.bounds(left + bookWidth - 182, footer, 43, 16).build());
		topics.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(parent instanceof GuideAtlas ? "Back to the tree" : "Browse the workshop trees")));
		back = addRenderableWidget(Button.builder(Component.literal("Back"), button -> goBack())
				.bounds(left + bookWidth - 136, footer, 34, 16).build());
		back.visible = !history.isEmpty();
		pin = addRenderableWidget(Button.builder(Component.literal("Pin list"), button -> {
			if (kit == null || minecraft.player == null) return;
			BuildListScreen.pinKit(BuildListScreen.showingKit(kit) ? null : kit);
			refreshPin();
		}).bounds(pageX() + textWidth() - 46, top + 8, 46, 16).build());
		pin.visible = false;
		listedPage = null;
		for (int i = 0; i < ingredients.length; i++) ingredients[i] = addRenderableWidget(new RecipeButton());
		previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1))
				.bounds(left + bookWidth - 97, footer, 16, 16).build());
		next = addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1))
				.bounds(left + bookWidth - 24, footer, 16, 16).build());
	}

	private void follow(HandbookIndex.Link link) {
		if (history.size() == 32) history.removeFirst();
		history.addLast(new Bookmark(chapter, page, pageScroll, search.getValue(), selected));
		search.setValue("");
		setFocused(null);
		chapter = link.chapter();
		openPage(link.page());
	}

	private void goBack() {
		var saved = history.pollLast();
		if (saved == null) return;
		setFocused(null);
		search.setValue(saved.search());
		selected = saved.selection();
		chapter = saved.chapter();
		page = saved.page();
		pageScroll = saved.body();
	}

	private void openTopics() {
		if (parent instanceof GuideAtlas atlas) {
			minecraft.gui.setScreen(atlas);
			return;
		}
		var chapterTitle = chapters.get(chapter).get("title").getAsString();
		boolean workshop = chapters.get(chapter).has("group") || chapterTitle.equals("JUGANISM") || chapterTitle.equals("Getting Started");
		GuideAtlas.show(this, workshop ? "juganism" : "engineering");
	}

	private void openPage(int index) {
		page = index;
		pageScroll = 0;
	}

	private void filter(String input) {
		query = HandbookIndex.normalize(input);
		if (query.isEmpty()) {
			results = List.of();
			return;
		}
		if (index == null) index = new HandbookIndex(chapters);
		results = index.find(query);
		if (!results.isEmpty()) openResult(0);
	}

	private void openResult(int position) {
		selected = Math.floorMod(position, results.size());
		var row = results.get(selected);
		chapter = row.chapter();
		openPage(row.page());
	}

	private void turn(int delta) {
		if (!query.isEmpty()) {
			if (!results.isEmpty()) openResult(selected + delta);
			return;
		}
		int count = pages().size();
		if (count > 0) {
			openPage(Math.floorMod(page + delta, count));
		}
	}

	@Override
	public Component getNarrationMessage() {
		if (!query.isEmpty() && results.isEmpty()) return title.copy().append(". No matches");
		JsonArray entries = pages();
		if (page < 0 || page >= entries.size()) return title;
		var message = title.copy();
		if (kit != null && listedPage == entries.get(page)) {
			long ready = kit.parts().stream().filter(p -> p.have(bag) == p.need()).count();
			message.append(". " + ready + " of " + kit.parts().size() + " supplies packed");
			if (BuildListScreen.showingKit(kit)) message.append(". Supplies pinned");
		}
		return message.append(". ").append(chapters.get(chapter).get("title").getAsString())
				.append(". ").append(entries.get(page).getAsJsonObject().get("title").getAsString());
	}

	private JsonArray pages() {
		return chapters.isEmpty() ? new JsonArray() : chapters.get(chapter).getAsJsonArray("pages");
	}

	/** The text cut to fit the width, with an ellipsis if anything was cut. */
	private String fit(String text, int maxWidth) {
		if (font.width(text) <= maxWidth) {
			return text;
		}
		return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("…"))) + "…";
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && parent instanceof GuideAtlas
				&& (event.x() < left || event.x() >= left + bookWidth || event.y() < top || event.y() >= top + bookHeight)) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int step = (int) Math.round(-scrollY * SCROLL_STEP);
		scrollPage(step);
		return true;
	}

	private void scrollPage(int step) {
		pageScroll = Math.max(0, Math.min(pageScroll + step, Math.max(0, pageHeight - (bodyBottom() - bodyTop()))));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.input();
		if (event.hasControlDown() && key == InputConstants.KEY_F) {
			setFocused(search);
			search.setCursorPosition(search.getValue().length());
			search.setHighlightPos(0);
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE && (search.isFocused() || !search.getValue().isEmpty())) {
			search.setValue("");
			setFocused(null);
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE && !history.isEmpty()) {
			goBack();
			return true;
		}
		if (search.isFocused()) {
			if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) setFocused(null);
			else if (key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN) turn(key == InputConstants.KEY_DOWN ? 1 : -1);
			else search.keyPressed(event);
			return true;
		}
		if (key == InputConstants.KEY_LEFT) turn(-1);
		else if (key == InputConstants.KEY_RIGHT) turn(1);
		else if (key == InputConstants.KEY_UP) scrollPage(-SCROLL_STEP);
		else if (key == InputConstants.KEY_DOWN) scrollPage(SCROLL_STEP);
		else if (key == InputConstants.KEY_PAGEUP) scrollPage(-(bodyBottom() - bodyTop() - SCROLL_STEP));
		else if (key == InputConstants.KEY_PAGEDOWN) scrollPage(bodyBottom() - bodyTop() - SCROLL_STEP);
		else return super.keyPressed(event);
		return true;
	}

	// ------------------------------------------------------------------ drawing

	@Override public boolean isPauseScreen() { return false; }
	@Override public boolean isInGameUi() { return true; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (parent instanceof GuideAtlas atlas) atlas.backdrop(g);
		else AtlasArt.grid(g, width / 2, height / 2, width, height);
		int right = left + bookWidth;
		int bottom = top + bookHeight;
		g.fill(0, 0, width, height, 0x49101823);
		g.fill(left - 2, top - 2, right + 2, bottom + 2, 0xb4080f1c);
		g.fill(left, top, right, bottom, 0xf4252c39);
		g.outline(left - 1, top - 1, bookWidth + 2, bookHeight + 2, 0xff718197);
		g.fill(left, top, right, top + 32, 0xff1b222d);
		g.fill(left, bottom - FOOTER - 1, right, bottom, 0xff1b222d);
	}

	private int pageX() {
		return left + 10;
	}

	private int textWidth() {
		return bookWidth - 24;
	}

	/** The scrolling part of the page: below its title, above the page buttons. */
	private int bodyTop() {
		return top + 38;
	}

	private int bodyBottom() {
		return top + bookHeight - FOOTER - 2;
	}

	private void refreshPin() {
		pin.visible = kit != null && minecraft.player != null;
		if (!pin.visible) return;
		boolean pinned = BuildListScreen.showingKit(kit);
		pin.setMessage(Component.literal(pinned ? "Unpin" : "Pin list"));
		pin.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(pinned
				? "Hide the list once you have the supplies. Using them opens gaps again."
				: "Show missing supplies while playing. Replaces any existing supply pin.")));
		bag = WorkshopPlan.inventory(minecraft.player);
	}

	@Override public void tick() {
		super.tick();
		if (kit != null && minecraft.player != null && minecraft.player.tickCount % 10 == 0)
			bag = WorkshopPlan.inventory(minecraft.player);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		JsonObject open = page < 0 || page >= pages().size() || (!query.isEmpty() && results.isEmpty())
				? null : pages().get(page).getAsJsonObject();
		if (listedPage != open) {
			listedPage = open;
			kit = open == null ? null : supplies(open);
			refreshPin();
		}
		boolean pageable = query.isEmpty() ? pages().size() > 1 : results.size() > 1;
		clear.active = !search.getValue().isEmpty();
		topics.visible = !chapters.isEmpty();
		back.visible = !history.isEmpty();
		previous.visible = pageable;
		next.visible = pageable;
		// Draws the background (above) and the buttons; the contents and page go on top.
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		for (int i = 0; i < ingredientCount; i++) ingredients[i].visible = false;
		ingredientCount = 0;

		if (chapters.isEmpty()) {
			graphics.text(font, "Handbook content missing", pageX(), top + 12, INK, false);
			return;
		}
		if (open == null) {
			graphics.text(font, "No matches", pageX(), top + 12, GOLD, false);
			graphics.text(font, "Press Esc to clear your search.", pageX(), bodyTop(), INK_LIGHT, false);
			return;
		}
		JsonObject data = open;
		int x = pageX();
		int room = textWidth() - 32 - (pin.visible ? pin.getWidth() + 4 : 0);
		var icon = BuiltInRegistries.ITEM.getValue(Identifier.parse(data.get("icon").getAsString())).getDefaultInstance();
		AtlasArt.node(graphics, icon, x + 11, top + 16, 12, 0, AtlasArt.FOCUS, false);
		graphics.text(font, fit(chapters.get(chapter).get("title").getAsString(), room), x + 29, top + 6, INK_LIGHT, false);
		graphics.text(font, fit(data.get("title").getAsString(), room), x + 29, top + 17, 0xfffff5dc, true);
		if (mouseX >= x && mouseX < x + 23 && mouseY >= top + 4 && mouseY < top + 28)
			graphics.setTooltipForNextFrame(font, icon, mouseX, mouseY);

		int bodyTop = bodyTop();
		int bodyBottom = bodyBottom();
		int visible = bodyBottom - bodyTop;
		graphics.enableScissor(x - 2, bodyTop, x + textWidth() + 2, bodyBottom);
		boolean inBody = mouseY >= bodyTop && mouseY < bodyBottom;
		int start = bodyTop - pageScroll;
		pageHeight = extractBody(graphics, data, x, start, mouseX, mouseY, inBody) - start;
		graphics.disableScissor();
		pageScroll = Math.max(0, Math.min(pageScroll, Math.max(0, pageHeight - visible)));
		// A scroll bar when the page is longer than the book.
		if (pageHeight > visible) {
			int barX = left + bookWidth - 10;
			int barHeight = Math.max(12, visible * visible / pageHeight);
			int barY = bodyTop + (visible - barHeight) * pageScroll / Math.max(1, pageHeight - visible);
			graphics.fill(barX, bodyTop, barX + 2, bodyBottom, WASH);
			graphics.fill(barX, barY, barX + 2, barY + barHeight, INK_LIGHT);
		}

		if (pageable) {
			String counter = query.isEmpty() ? (page + 1) + "/" + pages().size() : (selected + 1) + "/" + results.size();
			int middle = (previous.getX() + previous.getWidth() + next.getX()) / 2;
			graphics.text(font, counter, middle - font.width(counter) / 2, top + bookHeight - FOOTER + 7,
					query.isEmpty() ? INK_LIGHT : GOLD, false);
		}
	}

	/** Reuse the HUD's supply pin. One example grid is one batch, not a recipe unlock. */
	private static @Nullable WorkshopKit supplies(JsonObject page) {
		if (page.has("packing") || !page.has("craft")) return WorkshopKit.read(page);
		var craft = page.getAsJsonObject("craft");
		var counts = new java.util.LinkedHashMap<String, Integer>();
		for (var cell : craft.getAsJsonArray("grid")) {
			if (!cell.isJsonNull()) counts.merge(cell.getAsString(), 1, Integer::sum);
		}
		var parts = new ArrayList<WorkshopKit.Part>();
		counts.forEach((id, need) -> parts.add(new WorkshopKit.Part(id, BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), need)));
		var output = BuiltInRegistries.ITEM.getValue(Identifier.parse(craft.get("result").getAsString()));
		return new WorkshopKit(output.getDefaultInstance().getHoverName().getString(), output, List.copyOf(parts));
	}

	/** Show the same quantities as the pin, including the previous build's circuits. */
	private int extractPacking(GuiGraphicsExtractor g, int x, int y, int mx, int my, boolean tips) {
		boolean stacked = textWidth() < 268;
		int width = textWidth() / 2;
		int height = stacked ? 22 : 19;
		int i = 0;
		for (var part : kit.parts()) {
			int sx = x + (i % 2) * width;
			int sy = y + (i / 2) * height;
			int have = part.have(bag);
			boolean packed = have == part.need();
			g.fill(sx, sy, sx + width - 2, sy + height - 1, packed ? 0xff314b42 : WASH);
			ingredient(g, part.id(), sx + 1, sy + (height - 17) / 2, mx, my, tips);
			String count = have + "/" + part.need();
			int tx = stacked ? sx + 20 : sx + width - 6 - font.width(count);
			String label = stacked ? part.shortLabel() : part.label();
			g.text(font, fit(label, stacked ? width - 24 : tx - sx - 24), sx + 20, sy + (stacked ? 2 : 5), INK, false);
			g.text(font, count, tx, sy + (stacked ? 11 : 5), packed ? GREEN : GOLD, false);
			i++;
		}
		return y + Math.ceilDiv(i, 2) * height + 5;
	}

	/** Draws the page's body from {@code y} down; returns where it ends. */
	private int extractBody(GuiGraphicsExtractor graphics, JsonObject data, int x, int y, int mouseX, int mouseY, boolean tooltips) {
		int textWidth = textWidth();
		boolean packing = data.has("packing") && kit != null;
		boolean craftFirst = !packing && data.has("craft") && !data.has("recipes");
		if (craftFirst) {
			int px = x + 4;
			drawCraft(graphics, data.getAsJsonObject("craft"), px, y, mouseX, mouseY, tooltips);
			if (kit != null) {
				int gx = x + 106;
				graphics.text(font, "Supplies", gx, y + 1, GOLD, false);
				int cols = Math.max(1, (textWidth - 106) / 40);
				int number = 0;
				for (var part : kit.parts()) {
					int sx = gx + (number % cols) * 40;
					int sy = y + 14 + (number / cols) * 20;
					int have = part.have(bag);
					item(graphics, part.id(), sx, sy, mouseX, mouseY, tooltips);
					graphics.text(font, have + "/" + part.need(), sx + 18, sy + 4, have == part.need() ? GREEN : INK_LIGHT, false);
					number++;
				}
				y += Math.max(54, 14 + Math.ceilDiv(number, cols) * 20) + 9;
			} else y += 63;
		}
		boolean rear = data.has("rear");
		for (JsonElement paragraph : data.getAsJsonArray("text")) {
			String lineText = paragraph.getAsString();
			if (data.get("title").getAsString().equals("The Road Ahead"))
				lineText = "Start with JUGANISM for power, circuits and steel. Use Topics to visit other projects.";
			if (lineText.startsWith("Click Topics, then First steps. "))
				lineText = lineText.substring("Click Topics, then First steps. ".length());
			for (FormattedCharSequence line : font.split(Component.literal(lineText), textWidth)) {
				graphics.text(font, line, x, y, INK, false);
				y += font.lineHeight;
			}
			y += 3;
			if (packing) {
				y = extractPacking(graphics, x, y, mouseX, mouseY, tooltips);
				packing = false;
			}
			if (rear) {
				y = extractRear(graphics, data.getAsJsonObject("rear"), x, y, mouseX, mouseY, tooltips);
				rear = false;
			}
		}
		y += 2;
		if (data.has("column")) {
			y = extractColumn(graphics, data.getAsJsonArray("column"), x, y, mouseX, mouseY, tooltips);
		}
		if (data.has("layout")) {
			y = extractLayout(graphics, data.getAsJsonArray("layout"), x, y, mouseX, mouseY, tooltips);
		}
		if (data.has("steps")) {
			y = extractSteps(graphics, data.getAsJsonArray("steps"), x, y, mouseX, mouseY, tooltips);
		}
		int bottom = y;
		int recipesX = x;
		if (!craftFirst && data.has("craft")) {
			drawCraft(graphics, data.getAsJsonObject("craft"), x, y, mouseX, mouseY, tooltips);
			bottom = y + 54;
			recipesX = x + 92;
			// Recipes go beside the grid when there is room, else under it.
			if (textWidth - 92 < 100) {
				recipesX = x;
				y = bottom + 4;
			}
		}
		if (data.has("recipes")) {
			int ry = y;
			for (JsonElement element : data.getAsJsonArray("recipes")) {
				JsonObject row = element.getAsJsonObject();
				int rx = recipesX;
				for (JsonElement input : row.getAsJsonArray("in")) {
					JsonArray pair = input.getAsJsonArray();
					itemWithCount(graphics, pair.get(0).getAsString(), pair.get(1).getAsInt(), rx, ry, mouseX, mouseY, tooltips);
					rx += 17;
				}
				graphics.text(font, "→", rx + 1, ry + 5, INK_LIGHT, false);
				rx += 10;
				JsonArray out = row.getAsJsonArray("out");
				itemWithCount(graphics, out.get(0).getAsString(), out.get(1).getAsInt(), rx, ry, mouseX, mouseY, tooltips);
				rx += 18;
				if (row.has("extra")) {
					for (JsonElement extra : row.getAsJsonArray("extra")) {
						JsonArray pair = extra.getAsJsonArray();
						item(graphics, pair.get(0).getAsString(), rx, ry, mouseX, mouseY, tooltips);
						String chance = Math.round(pair.get(1).getAsDouble() * 100) + "%";
						graphics.text(font, chance, rx + 16, ry + 5, INK_LIGHT, false);
						rx += 18 + font.width(chance);
					}
				}
				ry += 18;
			}
			bottom = Math.max(bottom, ry);
		}
		return bottom + 4;
	}

	private void drawCraft(GuiGraphicsExtractor graphics, JsonObject craft, int x, int y, int mouseX, int mouseY, boolean tooltips) {
		JsonArray grid = craft.getAsJsonArray("grid");
		for (int i = 0; i < 9; i++) {
			int sx = x + (i % 3) * 18;
			int sy = y + (i / 3) * 18;
			graphics.fill(sx, sy, sx + 17, sy + 17, SLOT);
			if (i < grid.size() && !grid.get(i).isJsonNull()) {
				ingredient(graphics, grid.get(i).getAsString(), sx, sy, mouseX, mouseY, tooltips);
			}
		}
		graphics.text(font, "→", x + 57, y + 22, INK_LIGHT, false);
		graphics.fill(x + 66, y + 17, x + 83, y + 34, SLOT);
		itemWithCount(graphics, craft.get("result").getAsString(), craft.get("count").getAsInt(), x + 66, y + 17,
				mouseX, mouseY, tooltips);
	}

	/** A rear elevation of the six-block cable run. Each numbered point is one placed cable. */
	private int extractRear(GuiGraphicsExtractor g, JsonObject run, int x, int y, int mx, int my, boolean tips) {
		int width = Math.min(220, textWidth());
		x += (textWidth() - width) / 2;
		int pitch = Math.min(26, (width - 72) / 4);
		int first = x + width - pitch / 2;
		int last = first - pitch * 3;
		int accent = 0xff116354;
		g.fill(x, y, x + width, y + 60, WASH);
		for (int row = 0; row < 3; row++) {
			String key = row == 0 ? "target" : row == 1 ? "cable" : "source";
			String label = row == 0 ? "Smelter" : row == 1 ? "Cable" : "Generator";
			ingredient(g, run.get(key).getAsString(), x + 2, y + row * 20 + 2, mx, my, tips);
			g.text(font, fit(label, last - x - 30), x + 21, y + 6 + row * 20, INK, false);
		}
		g.fill(last, y + 8, first, y + 12, accent);
		g.fill(first - 2, y + 10, first + 2, y + 50, accent);
		for (int step = 0; step < 6; step++) {
			int cx = first - pitch * Math.max(0, step - 2), cy = y + 50 - Math.min(2, step) * 20;
			g.fill(cx - 7, cy - 7, cx + 7, cy + 7, accent);
			g.text(font, String.valueOf(step + 1), cx - 3, cy - 4, 0xfffff9db, false);
			if (tips && mx >= cx - 7 && mx < cx + 7 && my >= cy - 7 && my < cy + 7) {
				String hint = step == 0 ? "On the back of the Heat Generator" : step == 5 ? "On the back of the Smelter"
						: step < 3 ? "One block up" : "One block left";
				g.setTooltipForNextFrame(font, Component.literal(hint), mx, my);
			}
		}
		return y + 65;
	}

	/** A vertical line of placed blocks with recipe links and a direction of travel. */
	private int extractColumn(GuiGraphicsExtractor g, JsonArray column, int x, int y, int mx, int my, boolean tips) {
		int width = Math.min(228, textWidth());
		int hint = Math.min(113, width / 2 + 5);
		x += (textWidth() - width) / 2;
		for (int i = 0; i < column.size(); i++) {
			var level = column.get(i).getAsJsonObject();
			int ink = (i & 1) == 0 ? INK : GOLD;
			var lines = font.split(Component.literal(level.get("hint").getAsString()), width - hint);
			int height = Math.max(20, 4 + lines.size() * font.lineHeight);
			g.fill(x, y, x + hint - 6, y + height, WASH);
			g.fill(x, y, x + 2, y + height, (i & 1) == 0 ? CYAN : ink);
			ingredient(g, level.get("item").getAsString(), x + 4, y + (height - 16) / 2, mx, my, tips);
			int mid = y + (height - font.lineHeight) / 2;
			g.text(font, font.plainSubstrByWidth(level.get("label").getAsString(), hint - 42), x + 23, mid, ink, false);
			if (i + 1 < column.size()) g.text(font, "↓", x + hint - 16, mid, ink, false);
			int top = y + (height - lines.size() * font.lineHeight) / 2;
			for (var line : lines) {
				g.text(font, line, x + hint, top, ink, false);
				top += font.lineHeight;
			}
			y += height + 1;
		}
		return y + 4;
	}

	/** Top-down, two-by-two build. Keep the transfer arrows and labels separate from crafting grids. */
	private int extractLayout(GuiGraphicsExtractor g, JsonArray layout, int x, int y, int mx, int my, boolean tips) {
		if (layout.size() != 4) return y;
		int width = Math.min(90, (textWidth() - 24) / 2);
		x += (textWidth() - 2 * width - 24) / 2;
		for (int i = 0; i < 4; i++) {
			var cell = layout.get(i).getAsJsonObject();
			int left = x + i % 2 * (width + 24), top = y + i / 2 * 40;
			g.fill(left, top, left + width, top + 22, WASH);
			g.outline(left, top, width, 22, SLOT);
			ingredient(g, cell.get("item").getAsString(), left + 3, top + 3, mx, my, tips);
			g.text(font, font.plainSubstrByWidth(cell.get("label").getAsString(), width - 23), left + 21, top + 7, INK, false);
			if (cell.has("right")) {
				g.text(font, cell.get("right").getAsString(), left + width + 6, top + 2, CYAN, false);
				g.text(font, "→", left + width + 8, top + 11, CYAN, false);
			}
			boolean up = cell.has("up");
			if (up || cell.has("down")) {
				String label = cell.get(up ? "up" : "down").getAsString();
				int color = up ? GOLD : CYAN;
				int arrow = left + (width - font.width(label) - 10) / 2;
				g.text(font, up ? "↑" : "↓", arrow, y + 27, color, false);
				g.text(font, label, arrow + 10, y + 27, color, false);
			}
		}
		return y + 64;
	}

	/**
	 * Progression steps: numbered cards in reading order, each an item and its label, with an arrow to the next,
	 * as many to a row as fit.
	 */
	private int extractSteps(GuiGraphicsExtractor graphics, JsonArray steps, int x, int y, int mouseX, int mouseY, boolean tooltips) {
		int columns = Math.max(1, (textWidth() + STEP_GAP) / (STEP_MIN_WIDTH + STEP_GAP));
		int cardWidth = Math.min(STEP_MAX_WIDTH, (textWidth() - (columns - 1) * STEP_GAP) / columns);
		for (int i = 0; i < steps.size(); i++) {
			JsonObject step = steps.get(i).getAsJsonObject();
			int cx = x + (i % columns) * (cardWidth + STEP_GAP);
			int cy = y + (i / columns) * (STEP_HEIGHT + 6);
			graphics.fill(cx, cy, cx + cardWidth, cy + STEP_HEIGHT, WASH);
			graphics.outline(cx, cy, cardWidth, STEP_HEIGHT, SLOT);
			graphics.text(font, String.valueOf(i + 1), cx + 3, cy + 3, INK_LIGHT, false);
			item(graphics, step.get("item").getAsString(), cx + (cardWidth - 16) / 2, cy + 3, mouseX, mouseY, tooltips);
			int ly = cy + 21;
			for (FormattedCharSequence line : font.split(Component.literal(step.get("label").getAsString()), cardWidth - 2)) {
				if (ly + font.lineHeight > cy + STEP_HEIGHT) {
					break;
				}
				graphics.text(font, line, cx + (cardWidth - font.width(line)) / 2, ly, INK, false);
				ly += font.lineHeight;
			}
			if (i + 1 < steps.size() && i % columns != columns - 1) {
				graphics.text(font, "→", cx + cardWidth + 1, cy + STEP_HEIGHT / 2 - 4, INK_LIGHT, false);
			}
		}
		int rows = (steps.size() + columns - 1) / columns;
		return y + rows * (STEP_HEIGHT + 6) + 2;
	}

	/** Slot content is drawn in the scrolled page. The buttons provide focus, activation and narration. */
	private final class RecipeButton extends Button {
		private HandbookIndex.Link target;

		RecipeButton() {
			super(0, 0, 16, 16, Component.empty(), b -> follow(((RecipeButton)b).target), DEFAULT_NARRATION);
			visible = false;
		}

		@Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {}

		void show(HandbookIndex.Link link, int x, int y) {
			if (target != link) {
				target = link;
				setMessage(Component.literal("Read " + link.title()));
			}
			setX(x);
			setY(y);
			visible = true;
		}
	}

	private void ingredient(GuiGraphicsExtractor g, String id, int x, int y, int mx, int my, boolean tips) {
		var link = recipes.get(id);
		if (link == null || y < bodyTop() || y + 16 > bodyBottom() || ingredientCount == ingredients.length
				|| (chapter == link.chapter() && page == link.page())) {
			item(g, id, x, y, mx, my, tips);
			return;
		}
		var button = ingredients[ingredientCount++];
		button.show(link, x, y);
		boolean hover = tips && mx >= x && mx < x + 16 && my >= y && my < y + 16;
		item(g, id, x, y, mx, my, false);
		g.fill(x + 12, y, x + 16, y + 2, CYAN);
		g.fill(x + 14, y + 2, x + 16, y + 4, CYAN);
		if (hover || button.isFocused()) {
			g.outline(x, y, 16, 16, CYAN);
			var name = BuiltInRegistries.ITEM.getValue(Identifier.parse(id)).getDefaultInstance().getHoverName();
			g.setTooltipForNextFrame(font, List.of(name, Component.literal("Open " + link.title()).withColor(0x70edcd)),
					Optional.empty(), hover ? mx : x, hover ? my : y);
		}
	}

	private void item(GuiGraphicsExtractor graphics, String id, int x, int y, int mouseX, int mouseY, boolean tooltips) {
		itemWithCount(graphics, id, 1, x, y, mouseX, mouseY, tooltips);
	}

	private void itemWithCount(GuiGraphicsExtractor graphics, String id, int count, int x, int y, int mouseX, int mouseY,
			boolean tooltips) {
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), count);
		graphics.item(stack, x, y);
		graphics.itemDecorations(font, stack, x, y);
		if (tooltips && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
			graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
		}
	}
}
