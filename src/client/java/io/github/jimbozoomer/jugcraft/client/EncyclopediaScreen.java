package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.EncyclopediaPayload;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

/** The illustrated field guide: a small contents page, topic index, and a server-authored detail page.
 * Recipes, discovery states and links remain authoritative snapshots. Keyboard, narration, inspection and inventory
 * return use the existing entry points; this screen never grants progress or changes a player's inventory. */
public class EncyclopediaScreen extends Screen {
	private static final int MAX_WIDTH = 700;
    static final int INK = 0xffebedf2, MUTED = 0xffb7c6d8, CYAN = 0xff80e5ec;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int INDENT = 14;
	private static final int SCROLLBAR = 10;

	/** Where Back and Esc lead: the game, or a fresh inventory (the encyclopedia was opened from the inventory's button). */
	public record Back(boolean inventory) {
		public static final Back GAME = new Back(false);
		public static final Back INVENTORY = new Back(true);
	}

	private final Back back;
	private final Runnable listener = () -> dirty = true;
	/** A stable name for each control, so focus comes back to the same one after the screen is laid out again. */
	private final Map<GuiEventListener, String> keys = new IdentityHashMap<>();
	private @Nullable ComposerScroll body;
	private int left;
	private int contentWidth;
	private String laidOut = "";
	private double scroll;
	private String focus = "";
	private boolean dirty;
    private boolean home = true;
    private String emptyPage = "";

    private int bookLeft, bookTop, bookWidth, bookHeight, pageWidth, section;
    private @Nullable ComposerScroll contents;
    private final java.util.ArrayList<Section> sections = new java.util.ArrayList<>();
    private long turnedAt = net.minecraft.util.Util.getMillis();
    record Section(Component title, List<EncyclopediaPayload.Row> rows) { }
    /** The contents' chapters as laid out (tests read them), and how far that list was scrolled. */
    private final java.util.ArrayList<String> chapters = new java.util.ArrayList<>();
    private double chapterScroll;
    private boolean homeLaidOut;

    /** A route screen this page was opened from (its Map tab or a lesson link); a button leads back to it. */
    private @Nullable Screen returnTo;
    /** The route step to show once its page is laid out (a route map's Live recipe), or -1. */
    private int pendingStep = -1;

    public boolean isHome() { return home; }
    public void showPage(String id) { turnTo(id); section = 0; scroll = 0; body = null; pendingStep = -1; dirty = true; }
    public void showContents() {
        rememberPlace();
        if (returnTo instanceof GuideAtlas || returnTo instanceof EncyclopediaRoutesScreen) { backToRoute(); return; }
        GuideAtlas.show(back.inventory() && minecraft.player != null ? new InventoryScreen(minecraft.player) : null, "start");
    }
    /** Opens {@code page} at the topic of its {@code step}-th route step (0 is the first): a route map's live recipe. */
    public void showStep(String page, int step) { showPage(page); pendingStep = step; }
    /** Shows a button back to {@code screen} (cleared by Contents and by using it). */
    public void returnTo(@Nullable Screen screen) { returnTo = screen; dirty = true; }
    public @Nullable Screen returnTo() { return returnTo; }
    /** The topic being read (0 is the first; tests read it). */
    public int section() { return section; }
    public void showTopic(String id, int index) {
        showPage(id);
        laidOut = id;
        body = null;
        section = index;
    }

    private void index(int tab) {
        if (returnTo instanceof FieldIndexScreen || returnTo instanceof ProjectScreen || returnTo instanceof QuestScreen) backToRoute();
        else minecraft.gui.setScreen(new FieldIndexScreen(this, tab));
    }

    private void backToRoute() {
        Screen target = returnTo; returnTo = null;
        if (target != null) minecraft.gui.setScreen(target);
    }
    private static Component ui(String key, Object... args) { return ComposerScreen.ui(key, args); }


	public EncyclopediaScreen(Back back) {
		super(Component.translatable("screen.jugcraft.encyclopedia.title"));
		this.back = back;

	}

	/** The page being read (tests read it). */
	public String page() {
		EncyclopediaPayload.Page page = EncyclopediaClient.navigator().current();
		return page == null ? "" : page.id();
	}

	public Back back() {
		return back;
	}

    @Override
    protected void init() {
        AtlasArt.prepare();
        EncyclopediaClient.unlisten(listener); EncyclopediaClient.listen(listener); keys.clear();
        bookWidth = Math.min(MAX_WIDTH, width - 20); bookHeight = Math.min(410, height - 18);
        bookLeft = (width - bookWidth) / 2; bookTop = (height - bookHeight) / 2;
        pageWidth = bookWidth / 2 - 34;
        left = bookLeft + bookWidth / 2 + 15; contentWidth = pageWidth - 6;
        int footer = bookTop + bookHeight - 29;
        if (homeLaidOut && contents != null) chapterScroll = contents.scrollAmount();
        homeLaidOut = home;
        // A chapter chosen before the server's pages came: open it once they are here.
        if (!home && !emptyPage.isEmpty() && EncyclopediaClient.navigator().pages().stream().anyMatch(p -> p.id().equals(emptyPage))) {
            String id = emptyPage; emptyPage = ""; section = 0; scroll = 0; turnTo(id);
        }
        if (!home) {
            Component backLabel = returnTo instanceof GuideAtlas ? Component.literal("Tree")
                    : returnTo instanceof EncyclopediaRoutesScreen ? ui("book.back_to_route") : ui("contents");
            paperButton("home", bookLeft + 16, footer, contentsWidth(), 18, backLabel, "", this::showContents);
            if (!(returnTo instanceof FieldIndexScreen || returnTo instanceof ProjectScreen || returnTo instanceof QuestScreen))
                paperButton("index", bookLeft + 18 + pageWidth - 39, bookTop + 40, 37, 15, Component.literal("Find"), "", () -> index(0));
        }
        paperButton("done", bookLeft + bookWidth - 37, bookTop + 9, 17, 17, Component.literal("×"), "", () -> onClose());
        if (home) {
            initHome();
            paperButton("home", left, bookTop + 9, pageWidth - 24, 18, ui("contents"), "", () -> {
                contents.arrange(0);
                chapterScroll = 0;
                setFocused(contents);
            });
            body = null;
            return;
        }
        var nav = EncyclopediaClient.navigator();
        int hx = bookLeft + 19 + contentsWidth();
        int space = pageWidth - contentsWidth() - 2;
        if (nav.canGoBack()) paperButton("previous", hx, footer, space - (nav.canGoForward() ? 26 : 0), 18,
                space < 68 && nav.canGoForward() ? Component.literal("<") : Component.translatable("encyclopedia.jugcraft.previous"), "", () -> revisit(false))
                .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Previous reading (Alt + Left)")));
        if (nav.canGoForward()) paperButton("forward", hx + space - 23, footer, 23, 18, Component.literal(">"), "", () -> revisit(true))
                .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Next reading (Alt + Right)")));
        int bodyTop = bookTop + 60;
        if (!emptyPage.isEmpty() && EncyclopediaClient.navigator().pages().stream().anyMatch(p -> p.id().equals(emptyPage))) {
            EncyclopediaClient.navigator().go(emptyPage); emptyPage = "";
        }
        String current = page();
        if (body != null && current.equals(laidOut)) scroll = body.scrollAmount();
        else if (!current.equals(laidOut)) { scroll = 0; section = 0; }
        EncyclopediaPayload.Page page = emptyPage.isEmpty() ? EncyclopediaClient.navigator().current() : null;
        split(page);
        if (pendingStep >= 0 && page != null) {
            int at = stepSection(pendingStep);
            if (at >= 0) { section = at; scroll = 0; }
            pendingStep = -1;
        }
        section = Math.max(0, Math.min(section, sections.size() - 1));
        boolean exact = !sections.isEmpty() && sections.get(section).rows().stream().anyMatch(row -> row.exact().isPresent());
        int half = (pageWidth - 4) / 2;
        paperButton("refresh", left, footer, exact ? half : pageWidth, 18, ui("refresh"), "", EncyclopediaClient::request);
        if (exact) paperButton("exact", left + half + 3, footer, half, 18,
                ui(ConcordanceClientOptions.exactValues() ? "less" : "details"), "", this::toggleExact);
        contents = addRenderableWidget(new ComposerScroll(minecraft, bookLeft + 18, bookTop + 58, pageWidth + 4,
            Math.max(20, footer - bookTop - 66), this::focused));
        int cy = 0;
        for (int i = 0; i < sections.size(); i++) {
            int at = i;
            BookArt.Tab tab = new BookArt.Tab(bookLeft + 18, 0, pageWidth - 7, 27, sections.get(i).title(), Component.empty(),
                sectionIcon(sections.get(i)), section == i, true, unused -> { section = at; scroll = 0; body = null; turnedAt = net.minecraft.util.Util.getMillis(); dirty = true; });
            contents.add(keyed("section:" + i, tab), cy); cy += 29;
        }
        contents.arrange(Math.max(0, (section - 2) * 29));
        int stacked = 0;
        if (page != null && page.rows().stream().anyMatch(row -> row.link().isPresent() && row.link().get().kind() == EncyclopediaPayload.Link.COMPOSER)) {
            contents.setHeight(Math.max(20, contents.getHeight() - 24));
            paperButton("compose", bookLeft + 18, footer - 23, pageWidth - 7, 20,
                Component.translatable("encyclopedia.jugcraft.link.composer"), "", () -> ComposerClient.open(minecraft, this));
            stacked++;
        }
        if (returnTo != null && !(returnTo instanceof GuideAtlas || returnTo instanceof EncyclopediaRoutesScreen)) {
            contents.setHeight(Math.max(20, contents.getHeight() - 24));
            paperButton("route_back", bookLeft + 18, footer - 23 - 24 * stacked, pageWidth - 7, 20, returnTo instanceof QuestScreen ? Component.literal("Back to quests") : returnTo instanceof FieldIndexScreen ? Component.literal("Back to index") : returnTo instanceof ProjectScreen ? Component.literal("Back to project") : ui("book.back_to_route"), "", this::backToRoute);
        }
        body = addRenderableWidget(new ComposerScroll(minecraft, left, bodyTop, contentWidth + SCROLLBAR,
            Math.max(ROW, footer - 7 - bodyTop), this::focused));
        int ly = 0;
        for (Component notice : EncyclopediaClient.notices()) ly = line(ly, notice, 0, "notice:" + ly);
        if (!EncyclopediaClient.available()) ly = line(ly, Component.translatable("screen.jugcraft.encyclopedia.unavailable"), 0, "unavailable");
        if (!sections.isEmpty()) {
            Section shown = sections.get(section);
            ly = rows(ly, new EncyclopediaPayload.Page(current, shown.title(), shown.rows()));
        } else line(ly, ui(EncyclopediaClient.navigator().received() ? "book.empty" : "book.loading"), 0, "empty");
        body.arrange(scroll); laidOut = current;
        for (var control : keys.entrySet()) if (control.getValue().equals(focus)) { refocus(control.getKey()); break; }
    }

    /** The topic that starts with the page's {@code step}-th step row, or -1 (sections must be split already). */
    private int stepSection(int step) {
        int seen = 0;
        for (int i = 0; i < sections.size(); i++) {
            List<EncyclopediaPayload.Row> rows = sections.get(i).rows();
            if (!rows.isEmpty() && rows.getFirst().kindOf() == EncyclopediaPayload.Kind.STEP && seen++ == step) return i;
        }
        return -1;
    }

    /** Opens the topic containing an existing row/link; also used by the keyboard integration test. */
    public void showSectionContaining(Component text) {
        home = false;
        split(EncyclopediaClient.navigator().current());
        for (int i = 0; i < sections.size(); i++) {
            if (sections.get(i).rows().stream().anyMatch(row -> row.text().getString().equals(text.getString()))) {
                section = i; scroll = 0; body = null; dirty = true; return;
            }
        }
    }

    private Button paperButton(String key, int x, int y, int w, int h, Component label, String icon, Runnable action) {
        return addRenderableWidget(keyed(key, new BookArt.Tab(x, y, w, h, label, Component.empty(), icon, false, true, unused -> action.run())));
    }

    /** The chapter ids the contents spread lists: the two guides, then every page the server sent (or the usual four before it answers). */
    private static List<String> chapterIds() {
        java.util.ArrayList<String> ids = new java.util.ArrayList<>(List.of("technology", "magic"));
        var pages = EncyclopediaClient.navigator().pages();
        if (pages.isEmpty()) ids.addAll(List.of("discover", "spellcraft", "expedition", "keys"));
        else for (var page : pages) ids.add(page.id());
        return ids;
    }

    private int shortcutHeight() { return Math.min(37, Math.max(18, (bookHeight - 97) / 6)); }

    private int contentsWidth() {
        return Math.min(94, pageWidth - (EncyclopediaClient.navigator().canGoForward() ? 60 : 40));
    }

    private void rememberPlace() {
        var nav = EncyclopediaClient.navigator();
        if (!home && nav.current() != null && nav.current().id().equals(laidOut))
            nav.remember(section, body == null ? scroll : body.scrollAmount());
    }

    private boolean revisit(boolean forward) {
        rememberPlace();
        var nav = EncyclopediaClient.navigator();
        if (!(forward ? nav.forward() : nav.back())) return false;
        var visit = nav.position();
        home = false;
        emptyPage = "";
        pendingStep = -1;
        laidOut = visit.id();
        section = visit.section();
        scroll = visit.scroll();
        body = null;
        dirty = true;
        return true;
    }

    private void initHome() {
        paperButton("keys", bookLeft + pageWidth - 5, bookTop + 9, 20, 17, Component.literal("?"), "",
                () -> minecraft.gui.setScreen(new GuideControls(this)))
                .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Keyboard controls")));
        int h = shortcutHeight();
        var quests = new BookArt.Tab(bookLeft + 19, bookTop + bookHeight - 27 - 6 * h,
                pageWidth - 4, h - 2, Component.literal("Quests"), Component.literal("Choose a path and see what you still need"),
                "minecraft:map", true, true, unused -> GuideAtlas.show(this, FieldTrees.quests()));
        addRenderableWidget(keyed("quests", quests));
        String[] labels = {pageWidth < 135 ? "Search guides" : "Search all guides", "Goals", "Saved pages", "Build list", "Find items"};
        String[] hints = {"Items, recipes and topics", "Choose a path or pin a goal", "Your reading list", "Recipes and supplies", "Ore depths, rewards and recipes"};
        String[] icons = {"minecraft:spyglass", "minecraft:compass", "minecraft:writable_book", "minecraft:crafting_table", "minecraft:raw_gold"};
        for (int i = 0; i < labels.length; i++) {
            int tab = i;
            var shortcut = new BookArt.Tab(bookLeft + 19, bookTop + bookHeight - 27 - (5 - i) * h,
                    pageWidth - 4, h - 2, Component.literal(labels[i]), Component.literal(hints[i]), icons[i],
                    false, true, unused -> { if (tab == 3) minecraft.gui.setScreen(new BuildListScreen(this)); else if (tab == 4) minecraft.gui.setScreen(new ItemSourcesScreen(this)); else index(tab); });
            addRenderableWidget(keyed("index:" + i, shortcut));
        }
        chapters.clear(); chapters.addAll(chapterIds());
        int row = Math.min(40, (bookHeight - 80) / 6);
        // Every chapter is listed; the list scrolls once there are more than fit.
        contents = addRenderableWidget(new ComposerScroll(minecraft, left, bookTop + 43, pageWidth + 4, row * 6, this::focused));
        for (int i = 0; i < chapters.size(); i++) {
            String id = chapters.get(i);
            int route = i;
            EncyclopediaPayload.@Nullable Page page = EncyclopediaClient.navigator().pages().stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
            Component label = net.minecraft.locale.Language.getInstance().has("ui.jugcraft.book." + id) || page == null ? ui("book." + id) : page.title();
            Component subtitle = net.minecraft.locale.Language.getInstance().has("ui.jugcraft.book." + id + ".hint") ? ui("book." + id + ".hint") : Component.empty();
            BookArt.Tab tab = new BookArt.Tab(left, 0, chapters.size() > 6 ? pageWidth - 7 : pageWidth, row - 2,
                label, subtitle, chapterIcon(id, page), false, true, unused -> {
                    if (route < 2) GuideAtlas.show(this, id);
                    else if (EncyclopediaClient.navigator().pages().stream().anyMatch(p -> p.id().equals(id))) showPage(id);
                    else { emptyPage = id; home = false; body = null; dirty = true; }
                });
            if (i == 2) contents.add(keyed("magic_recipes", new BookArt.Tab(left, 0, pageWidth - 7, row - 2,
                    Component.literal("Magic recipes"), Component.literal("Stations, offerings and layouts"),
                    "minecraft:enchanted_book", false, true, unused -> minecraft.gui.setScreen(new MagicRecipeScreen(this, null)))), i * row);
            if (i == 2) contents.add(keyed("angler_log", new BookArt.Tab(left, 0, pageWidth - 7, row - 2,
                    Component.literal("Angler’s log"), Component.literal("Local waters and personal records"),
                    "minecraft:fishing_rod", false, true, unused -> minecraft.gui.setScreen(new AnglerScreen(this, "")))), (i + 1) * row);
            contents.add(keyed("chapter:" + id, tab), (i < 2 ? i : i + 2) * row);
        }
        contents.arrange(chapterScroll);
    }

    static String chapterIcon(String id, EncyclopediaPayload.@Nullable Page page) {
        String known = switch (id) {
            case "technology" -> "jugcraft:steel_ingot"; case "magic" -> "jugcraft:initiate_wand"; case "discover" -> "minecraft:lantern";
            case "spellcraft" -> "minecraft:amethyst_shard"; case "expedition" -> "minecraft:bone"; case "keys" -> "minecraft:compass";
            case "find_content" -> "minecraft:compass"; case "inspect" -> "minecraft:spyglass"; case "household" -> "jugcraft:household_workbench"; case "habitats" -> "minecraft:oak_sapling";
            case "beasts" -> "jugcraft:beast_animal_dictionary"; case "caverns" -> "jugcraft:cavern_cave_book"; default -> "";
        };
        if (!known.isEmpty()) return known;
        if (page != null) for (var row : page.rows()) if (!row.icons().isEmpty())
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(row.icons().getFirst()).toString();
        return "minecraft:book";
    }

    /**
     * Presses a contents chapter's tab as a click does. Tests use it: the tabs sit in the scrolling chapter list, inside
     * which the test framework's search for a button by name does not look.
     */
    public void pressChapter(String id) {
        for (var control : keys.entrySet()) {
            if (control.getValue().equals("chapter:" + id) && control.getKey() instanceof Button button) {
                button.onPress(null);
                return;
            }
        }
        throw new IllegalArgumentException("No chapter " + id + " on the contents spread");
    }

    /** The chapters the contents spread lists, in order (tests read them). */
    public List<String> chapters() {
        return List.copyOf(chapters);
    }

    /** The current page's topic titles, in order (tests read them). */
    public List<Component> topics() {
        return sections.stream().map(Section::title).toList();
    }

    /** Headings and progression steps become topics; only the selected topic's detail is laid out. */
    private void split(EncyclopediaPayload.@Nullable Page page) {
        sections.clear();
        sections.addAll(topics(page));
    }

    static List<Section> topics(EncyclopediaPayload.@Nullable Page page) {
        if (page == null) return List.of();
        var sections = new java.util.ArrayList<Section>();
        Component title = page.title();
        java.util.ArrayList<EncyclopediaPayload.Row> rows = new java.util.ArrayList<>();
        for (EncyclopediaPayload.Row row : page.rows()) {
            boolean starts = row.kindOf() == EncyclopediaPayload.Kind.HEADING || row.kindOf() == EncyclopediaPayload.Kind.STEP;
            // Headings with nothing under them yet lead the next topic rather than standing alone as an empty one.
            boolean headingsOnly = rows.stream().allMatch(r -> r.kindOf() == EncyclopediaPayload.Kind.HEADING);
            if (starts && !rows.isEmpty() && !headingsOnly) {
                sections.add(new Section(title, List.copyOf(rows))); rows.clear(); headingsOnly = true;
            }
            if (starts && (rows.isEmpty() || row.kindOf() == EncyclopediaPayload.Kind.STEP && headingsOnly)) title = row.text();
            rows.add(row);
        }
        if (!rows.isEmpty()) sections.add(new Section(title, List.copyOf(rows)));
        return List.copyOf(sections);
    }

    private String sectionIcon(Section section) {
        for (var row : section.rows()) if (!row.icons().isEmpty())
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(row.icons().getFirst()).toString();
        return switch (page()) { case "spellcraft" -> "jugcraft:initiate_wand"; case "expedition" -> "minecraft:bone"; case "keys" -> "minecraft:compass"; case "household" -> "jugcraft:household_workbench"; case "habitats" -> "minecraft:oak_sapling"; case "beasts" -> "jugcraft:beast_animal_dictionary"; case "caverns" -> "jugcraft:cavern_cave_book"; default -> "minecraft:book"; };
    }

	/**
	 * Opening and every new layout call this after {@link #init()}, which has already given the keyboard back to the
	 * control that had it; vanilla's default would move it on one control each time.
	 */
	@Override
	protected void setInitialFocus() {
		if (getFocused() == null) {
			super.setInitialFocus();
		}
	}


	/** The page's rows, from {@code y} in the body; returns the y below them. */
	private int rows(int y, EncyclopediaPayload.Page page) {
		boolean showExact = ConcordanceClientOptions.exactValues();
		for (int i = 0; i < page.rows().size(); i++) {
			EncyclopediaPayload.Row row = page.rows().get(i);
			String key = page.id() + ":" + i;
			EncyclopediaPayload.Kind kind = row.kindOf();
			if (kind == EncyclopediaPayload.Kind.HEADING) {
				y = line(y + (i > 0 ? GAP : 0), row.text().copy().withColor(INK & 0xFFFFFF), 0, key);
				continue;
			}
			if (kind == EncyclopediaPayload.Kind.LINK && row.link().isPresent()) {
				EncyclopediaPayload.Link link = row.link().get();
				Button button = new BookArt.Tab(left, 0, contentWidth, ROW, row.text(), Component.empty(), "", false, true, pressed -> EncyclopediaClient.follow(minecraft, link, this));
				body.add(keyed(key, button), y);
				y += ROW + 2;
				continue;
			}
			int indent = kind == EncyclopediaPayload.Kind.EDGE ? INDENT : 0;
			boolean marked = kind == EncyclopediaPayload.Kind.STEP || kind == EncyclopediaPayload.Kind.EDGE;
			MutableComponent text = words(row);
			if (showExact && row.exact().isPresent()) {
				text.append(" ").append(row.exact().get().copy().withStyle(ChatFormatting.GRAY));
			}
			int textX = indent + (marked ? EncyclopediaWidgets.Mark.WIDTH + 2 : 0);
			BookArt.Paragraph words = text(text, textX);
			if (row.grid().isPresent()) {
				words.setUsageNarration(EncyclopediaWidgets.describe(row.grid().get()), null);
			} else if (!row.icons().isEmpty()) {
				words.setUsageNarration(EncyclopediaWidgets.names(row.icons()), null);
			}
			if (marked) {
				body.add(new EncyclopediaWidgets.Mark(left + indent, row), y + 2);
			}
			body.add(keyed(key, words), y);
			y += words.getHeight();
			if (row.grid().isPresent()) {
				EncyclopediaWidgets.Grid grid = new EncyclopediaWidgets.Grid(left + textX + 2, font, row.grid().get());
				body.add(grid, y + 1);
				y += grid.getHeight() + 3;
			} else if (!row.icons().isEmpty()) {
				EncyclopediaWidgets.Items icons = new EncyclopediaWidgets.Items(left + textX + 2, font, row.icons(), contentWidth - textX - 2);
				body.add(icons, y + 1);
				y += icons.getHeight() + 3;
			}
		}
		return y;
	}

	/** A row's words: a step's state and weight, or a way's weight, before its text. Nothing relies on the colour. */
	private static MutableComponent words(EncyclopediaPayload.Row row) {
		return switch (row.kindOf()) {
			case STEP -> Component.translatable("encyclopedia.jugcraft.row.step", state(row.stateOf()),
					row.edgeOf() == EncyclopediaPayload.EdgeKind.OPTIONAL_BOSS
							? Component.translatable("encyclopedia.jugcraft.edge.optional_boss.step").withStyle(ChatFormatting.LIGHT_PURPLE)
							: edge(row.edgeOf()), row.text());
			case EDGE -> Component.translatable("encyclopedia.jugcraft.row.edge", edge(row.edgeOf()), row.text());
			default -> row.text().copy();
		};
	}

	private static Component state(EncyclopediaPayload.StepState state) {
		ChatFormatting colour = switch (state) {
			case DONE -> ChatFormatting.GREEN;
			case NEXT -> ChatFormatting.LIGHT_PURPLE;
			case OPEN -> ChatFormatting.AQUA;
			case BLOCKED -> ChatFormatting.RED;
			default -> ChatFormatting.GRAY;
		};
		return Component.translatable("encyclopedia.jugcraft.state." + state.id()).withStyle(colour);
	}

	private static Component edge(EncyclopediaPayload.EdgeKind edge) {
		ChatFormatting colour = switch (edge) {
			case RECOMMENDED -> ChatFormatting.AQUA;
			case TRADE -> ChatFormatting.GOLD;
			case ALTERNATIVE -> ChatFormatting.YELLOW;
			case OPTIONAL_BOSS -> ChatFormatting.LIGHT_PURPLE;
			default -> ChatFormatting.GRAY;
		};
		return Component.translatable("encyclopedia.jugcraft.edge." + edge.id()).withStyle(colour);
	}

	private int line(int y, Component text, int indent, String key) {
		BookArt.Paragraph widget = text(text, indent);
		body.add(keyed(key, widget), y);
		return y + widget.getHeight();
	}

	private BookArt.Paragraph text(Component text, int indent) {
        BookArt.Paragraph widget = new BookArt.Paragraph(text.copy().withColor(INK & 0xFFFFFF), font, contentWidth - indent, INK);
		widget.setX(left + indent);
		return widget;
	}

	private <T extends GuiEventListener> T keyed(String key, T control) {
		keys.put(control, key);
		return control;
	}

	private void focused(@Nullable GuiEventListener control) {
		String key = control == null ? null : keys.get(control);
		if (key != null) {
			focus = key;
		}
	}

	private void refocus(GuiEventListener control) {
		if (contents != null && contents.children().contains(control)) {
            contents.setFocused(control); setFocused(contents);
        } else if (body != null && body.children().contains(control)) {
			body.setFocused(control);
			setFocused(body);
		} else {
			setFocused(control);
		}
	}

	@Override
	public void setFocused(@Nullable GuiEventListener focused) {
		super.setFocused(focused);
		String key = focused == null ? null : keys.get(focused);
		if (key != null) {
			focus = key;
		}
	}

	private void toggleExact() {
		ConcordanceClientOptions.setExactValues(!ConcordanceClientOptions.exactValues());
		dirty = true;
	}

	private void turnTo(String page) {
		rememberPlace();
		emptyPage = "";
		home = false;
        turnedAt = net.minecraft.util.Util.getMillis();
		if (EncyclopediaClient.navigator().pages().stream().noneMatch(p -> p.id().equals(page))) {
            emptyPage = page; dirty = true; return;
        }
        if (EncyclopediaClient.navigator().go(page)) {
			focus = "tab:" + page;
			dirty = true;
		}
	}

	private void turn(int step) {
		rememberPlace();
        emptyPage = "";
		home = false;
		if (EncyclopediaClient.navigator().turn(step)) {
			dirty = true;
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (dirty) {
			// Laid out again once a tick at most, after whatever changed (an answer, a page, the exact figures).
			dirty = false;
			rebuildWidgets();
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (EncyclopediaClient.key().matches(event)) {
			onClose();
			return true;
		}
		int key = event.input();
		if (event.hasAltDown() && (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT)) {
			revisit(key == InputConstants.KEY_RIGHT);
		} else if (key == InputConstants.KEY_LEFT) {
			turn(-1);
		} else if (key == InputConstants.KEY_RIGHT) {
			turn(1);
		} else if (key == InputConstants.KEY_BACKSPACE) {
			// Back to the page read before (a link or a chapter followed), as the help says; from the first, the contents.
			if (home || !emptyPage.isEmpty() || !revisit(false)) showContents();
		} else if (key == InputConstants.KEY_PAGEUP && body != null) {
			body.setScrollAmount(body.scrollAmount() - body.getHeight() + ROW);
		} else if (key == InputConstants.KEY_PAGEDOWN && body != null) {
			body.setScrollAmount(body.scrollAmount() + body.getHeight() - ROW);
		} else if (key == InputConstants.KEY_F6) {
			EncyclopediaClient.request();
		} else if (event.shortcutKey() == InputConstants.KEYCODE_X) {
			toggleExact();
		} else {
			return super.keyPressed(event);
		}
		return true;
	}

	@Override
	public boolean isInGameUi() { return true; }

    @Override
    public boolean isPauseScreen() {
		return false;
	}

	/** Back to the game, or to a fresh inventory (as the inventory key would open it). */
	@Override
	public void onClose() {
        if (returnTo instanceof GuideAtlas || returnTo instanceof EncyclopediaRoutesScreen) { backToRoute(); return; }
        if (returnTo instanceof FieldIndexScreen || returnTo instanceof ProjectScreen || returnTo instanceof QuestScreen) { backToRoute(); return; }
		if (back.inventory() && minecraft.player != null && minecraft.gameMode != null && !minecraft.player.isSpectator()) {
			if (minecraft.gameMode.isServerControlledInventory()) {
				minecraft.gui.setScreen(null);
				minecraft.player.sendOpenInventory();
			} else {
				minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
			}
			return;
		}
		minecraft.gui.setScreen(null);
	}

	@Override
	public void removed() {
		EncyclopediaClient.unlisten(listener);
		super.removed();
	}

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Screen context = returnTo instanceof EncyclopediaRoutesScreen routes ? routes.origin() : returnTo;
        FieldTrees.panel(context, g, width, height, bookLeft, bookTop, bookWidth, bookHeight, 35, 35);
        int split = bookLeft + bookWidth / 2;
        g.fill(split, bookTop + 35, split + 1, bookTop + bookHeight - 35, 0xff445267);
        Component heading = home ? (pageWidth < 135 ? Component.literal("Field Guide") : ui("book.volume")) : !emptyPage.isEmpty() ? ui("book." + emptyPage) : (EncyclopediaClient.navigator().current() == null ? title : EncyclopediaClient.navigator().current().title());
        String icon = home || sections.isEmpty() ? "minecraft:book" : sectionIcon(sections.get(section));
        AtlasArt.node(g, FieldTrees.icon(icon), bookLeft + 20, bookTop + 17, 12, 0, AtlasArt.FOCUS, false);
        g.text(font, BookArt.fit(font, heading.getString(), pageWidth - (home ? 35 : 17)), bookLeft + 37, bookTop + 13, INK, false);
        if (!home) g.text(font, ui("book.topic", section + 1, Math.max(1, sections.size())), left, bookTop + 13, CYAN, false);
        if (home) {
            int space = bookHeight - 70 - 6 * shortcutHeight();
            int cx = bookLeft + 18 + pageWidth / 2, cy = bookTop + 42 + space / 2;
            int r = Math.min(54, Math.max(16, space / 2 - 9));
            BookArt.circle(g, cx, cy, r, 0x8080e5ec);
            BookArt.circle(g, cx, cy, r - 4, 0x5080e5ec);
            BookArt.line(g, cx - r, cy, cx + r, cy, 0x6080e5ec);
            BookArt.line(g, cx, cy - r, cx, cy + r, 0x6080e5ec);
            BookArt.star(g, cx, cy, r / 2, CYAN);
            BookArt.icon(g, "minecraft:book", cx - 8, cy - 8);
            BookArt.icon(g, "jugcraft:initiate_wand", cx - Math.max(31, r) - 7, cy - 8);
            BookArt.icon(g, "jugcraft:steel_ingot", cx + Math.max(31, r) - 8, cy - 8);
            if (r >= 23) {
                BookArt.icon(g, "minecraft:oak_sapling", cx - 8, cy - r - 7);
                BookArt.icon(g, "minecraft:bone", cx - 8, cy + r - 8);
            }
        } else {
            g.text(font, ui("book.topics"), bookLeft + 20, bookTop + 44, MUTED, false);
            double age = net.minecraft.util.Util.getMillis() - turnedAt;
            if (!ConcordanceClientOptions.reducedMotion() && age < 240) {
                int edge = left + (int) (pageWidth * (1 - age / 240));
                g.fill(edge, bookTop + 43, edge + 2, bookTop + bookHeight - 37, 0x6080e5ec);
            }
        }
    }

	/** Every control in the body (tests find the rows and links through it). */
	public List<? extends GuiEventListener> rows() {
		return body == null ? List.of() : body.children();
	}

	/** The body's widget showing {@code text} exactly, if any (tests use it). */
	public @Nullable AbstractWidget find(Component text) {
        for (GuiEventListener child : children()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(text.getString())) return widget;
        }
        if (body == null) return null;
		for (GuiEventListener child : body.children()) {
			if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(text.getString())) {
				return widget;
			}
		}
		return null;
	}
}
