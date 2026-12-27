package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.modonomicon.client.gui.BookGuiManager;
import com.klikli_dev.modonomicon.client.gui.book.BookAddress;
import com.klikli_dev.modonomicon.data.BookDataManager;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.EncyclopediaPayload;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Illustrated chapter directory over the existing generated handbook/codex routes; no duplicate progression data. Each
 * route has three tabs: its chapters, its milestones and its Map ({@link EncyclopediaRouteMap}): the route's items,
 * machines and milestones from {@link ProgressionRoutes}, with lines to what each needs. A map step shows its machine,
 * inputs, outputs and how each input is had, and this server's live recipe from the route page; it opens its existing
 * entry (a handbook page, a codex category or an Encyclopedia page) or that live page, each with a way back here.
 */
public class EncyclopediaRoutesScreen extends Screen {
    private static final Identifier CONTENT = Jugcraft.id("encyclopedia/en_us.json");
    private static final Identifier CODEX = Jugcraft.id("arcane_concordance");
    record Link(String type, int chapter, int page, @Nullable Identifier category, String target) {
        Component describe() { return Component.translatable("screen.jugcraft.routes.opens." + type); }
    }
    record Entry(String title, String text, String icon, Link link) { }
    record Route(String id, String title, String icon, int accent, List<String> summary, List<Entry> milestones, List<Entry> chapters) { }
    private final @Nullable Screen parent;
    private final List<Route> routes;
    private int route = -1, cursor = -1, left, top, panelWidth, panelHeight, pageWidth;
    private boolean codexLoaded, milestones, map;
    private @Nullable ComposerScroll directory;
    private @Nullable ComposerScroll details;
    private List<Entry> entries = List.of();
    private List<Button> entryButtons = new ArrayList<>();
    /** The Map tab's route, its steps in order and their tiles. */
    private ProgressionRoutes.@Nullable Route mapped;
    private List<ProgressionRoutes.Step> steps = List.of();
    private final List<EncyclopediaRouteMap.Node> nodes = new ArrayList<>();

    public EncyclopediaRoutesScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.jugcraft.routes.title")); this.parent = parent; routes = readRoutes();
    }

    void fromAtlas(String routeId, String node) {
        for (int i=0; i<routes.size(); i++) if (routes.get(i).id().equals(routeId)) {
            var path = ProgressionRoutes.byId(routeId);
            if (path == null) return;
            var routeSteps = path.steps();
            for (int at=0;at<routeSteps.size();at++) if (routeSteps.get(at).id().equals(node)) {
                route = i;
                map = trace = true;
                cursor = at;
                Minecraft.getInstance().gui.setScreen(this);
                return;
            }
        }
    }

    static List<Route> readRoutes() {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(CONTENT);
        if (resource.isEmpty()) return List.of();
        try (Reader reader = resource.get().openAsReader()) {
            List<Route> result = new ArrayList<>();
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (JsonElement element : root.getAsJsonArray("routes")) result.add(parseRoute(element.getAsJsonObject()));
            return List.copyOf(result);
        } catch (Exception e) {
            Jugcraft.LOGGER.warn("Could not read the Jugcraft Encyclopedia", e);
            return List.of();
        }
    }

	private static Route parseRoute(JsonObject data) {
		List<String> summary = new ArrayList<>();
		for (JsonElement paragraph : data.getAsJsonArray("summary")) {
			summary.add(paragraph.getAsString());
		}
		int accent = 0xFF000000 | Integer.parseInt(data.get("accent").getAsString(), 16);
		return new Route(data.has("id") ? data.get("id").getAsString() : "", data.get("title").getAsString(), data.get("icon").getAsString(), accent, summary,
				parseEntries(data.getAsJsonArray("milestones")), parseEntries(data.getAsJsonArray("chapters")));
	}

	private static List<Entry> parseEntries(JsonArray array) {
		List<Entry> entries = new ArrayList<>();
		for (JsonElement element : array) {
			JsonObject data = element.getAsJsonObject();
			JsonObject link = data.getAsJsonObject("link");
			String type = link.get("type").getAsString();
			Link target = new Link(type, link.has("chapter") ? link.get("chapter").getAsInt() : 0,
					link.has("page") ? link.get("page").getAsInt() : 0,
					link.has("category") ? Identifier.parse(link.get("category").getAsString()) : null,
                        link.has("target") ? link.get("target").getAsString() : "");
			entries.add(new Entry(data.get("title").getAsString(), data.has("text") ? data.get("text").getAsString() : "",
					data.get("icon").getAsString(), target));
		}
		return entries;
	}

    private static Component ui(String key, Object... args) { return ComposerScreen.ui(key, args); }
    public int route() { return route; }
    @Nullable Screen origin() { return parent; }
    public void showRoute(int index) { clearTrail(); route = index; cursor = 0; milestones = true; map = false; directory = null; rebuildWidgets(); }
    /** Shows the route's Map tab (tests and the keyboard use it too). */
    public void showMap(int index) { clearTrail(); route = index; cursor = -1; map = true; directory = null; rebuildWidgets(); }
    void openStep(String id,String node) {
        for (int i=0;i<routes.size();i++) if (routes.get(i).id().equals(id)) {
            showMap(i);
            for (int j=0;j<steps.size();j++) if (steps.get(j).id().equals(node)) {
                selectStep(j);
                return;
            }
        }
    }
    public boolean mapShown() { return route >= 0 && map; }
    /** The Map tab's tiles, in the route's order (tests read their bounds). */
    public List<? extends Button> mapNodes() { return List.copyOf(nodes); }
    /** The selected step's id on the Map tab, or "". */
    public String selectedStep() { return map && cursor >= 0 && cursor < steps.size() ? steps.get(cursor).id() : ""; }
    /** Selects the Map tab's {@code index}-th step. */
    private record Visit(int cursor,boolean trace,double left,double right) {}
    private final java.util.Deque<Visit> previous=new java.util.ArrayDeque<>(), forward=new java.util.ArrayDeque<>();
    private boolean trace;
    private Visit restore;
    private int detailStep=-2;
    private @Nullable List<EncyclopediaPayload.Row> displayedRows;

    @Override public void tick() {
        super.tick();
        if (map && mapped != null && displayedRows != pageRows(mapped.page())) rebuildWidgets();
    }
    private final List<GuideProjects.Project> projects=GuideProjects.load();
    private void clearTrail(){
        previous.clear();forward.clear();trace=false;restore=null;detailStep=-2;
    }
    private Visit position(){
        return new Visit(cursor,trace,directory==null?0:directory.scrollAmount(),details==null?0:details.scrollAmount());
    }
    private void travel(java.util.Deque<Visit> from,java.util.Deque<Visit> to){
        if(from.isEmpty())return;
        to.push(position());
        restore=from.pop();
        cursor=restore.cursor();trace=restore.trace();
        rebuildWidgets();
        restore=null;
    }
    public void selectStep(int index) { visit(index,parent instanceof GuideAtlas,true); }
    private void visit(int index,boolean branch,boolean center){
        if(index<0 || index>=steps.size())return;
        if(cursor!=index || trace!=branch){
            previous.push(position());
            if(previous.size()>64)previous.removeLast();
            forward.clear();
        }
        boolean changedMode=trace!=branch;
        cursor=index;trace=branch;detailStep=-2;
        if(changedMode)directory=null;
        rebuildWidgets();
        if(!trace && (center || changedMode)) {
            var node=nodes.get(index);
            directory.setScrollAmount(directory.scrollAmount()+node.getY()-directory.getY()-directory.getHeight()/2.0+12);
            directory.setFocused(node);setFocused(directory);
        }
    }
    private int detailLink(int y,String name,String hint,String icon,Runnable action){
        details.add(new BookArt.Tab(left+panelWidth/2+16,0,pageWidth-8,21,Component.literal(name),
                Component.literal(hint),icon,false,true,unused->action.run()),y);
        return y+24;
    }
    private void showHome() { if (parent instanceof GuideAtlas) {onClose(); return;} route = -1; directory = null; rebuildWidgets(); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }
    @Override protected void init() {
        AtlasArt.prepare();
        panelWidth = Math.min(700, width - 20); panelHeight = Math.min(410, height - 18);
        left = (width - panelWidth) / 2; top = (height - panelHeight) / 2; pageWidth = panelWidth / 2 - 34;
        codexLoaded = BookDataManager.get().getBook(CODEX) != null;
        boolean fromProject=parent instanceof ProjectScreen;
        int backWidth=Math.min(100,(pageWidth-3)/2);
        tab(left + 18, top + panelHeight - 39, backWidth, 18, fromProject?Component.literal("Back"):ui("contents"), "", false, this::onClose);
        if (route < 0 || route >= routes.size()) {
            route = -1;
            for (int i = 0; i < routes.size(); i++) {
                int at = i;
                Route r = routes.get(i);
                tab(left + (i % 2) * panelWidth / 2 + 20, top + 58, pageWidth, 56,
                    Component.literal(r.title()), r.icon(), false, () -> showRoute(at));
            }
            return;
        }
        Route shown = routes.get(route);
        if (!fromProject) tab(left+21+backWidth,top+panelHeight-39,pageWidth-backWidth-3,18,
                Component.literal("Projects"),"",false,()->GuideAtlas.show(this,"projects_"+shown.id()));
        if (shown.id().equals("technology")) {
            int ax = left + panelWidth / 2 + 15;
            int half = (pageWidth - 3) / 2;
            tab(ax + half + 3, top + panelHeight - 39, half, 18, Component.literal(pageWidth<200?"Lines":"Factory lines"),
                    pageWidth<200?"":"jugcraft:metal_press", false, () -> minecraft.gui.setScreen(new FactoryScreen(null, null, () -> minecraft.gui.setScreen(this))));
            tab(ax, top + panelHeight - 39, half, 18, Component.literal(pageWidth<200?"Builds":"First builds"),
                    pageWidth<200?"":"jugcraft:heat_generator", false, () -> GuideAtlas.show(this,"first_builds"));
        }
        if (parent instanceof GuideAtlas && map && trace) {
            initMap(shown);
            return;
        }
        // Three tabs sharing the page's width, each as wide as its label where they fit.
        Component[] labels = {ui("book.chapters"), ui("book.progression"), ui("book.route_map")};
        int[] widths = new int[labels.length];
        int wanted = 0;
        for (int i = 0; i < labels.length; i++) { widths[i] = font.width(labels[i]) + 14; wanted += widths[i]; }
        int room = pageWidth - 2 * (labels.length - 1);
        int tx = left + 18;
        for (int i = 0; i < labels.length; i++) {
            int w = wanted <= room ? widths[i] + (room - wanted) / labels.length : Math.max(16, widths[i] * room / wanted);
            int mode = i;
            boolean selected = i == 2 ? map : !map && milestones == (i == 1);
            Component hint = i == 2 ? ui("book.route_map.hint") : Component.empty();
            addRenderableWidget(new BookArt.Tab(tx, top + 42, w, 20, labels[i], hint, "", selected, true, unused -> {
                if (mode == 2) { showTree(); return; }
                clearTrail(); map = mode == 2; milestones = mode == 1; cursor = -1; directory = null; rebuildWidgets();
            }).narrow(i==1?"Steps":labels[i].getString()));
            tx += w + 2;
        }
        if (map) { initMap(shown); return; }
        mapped = null; steps = List.of(); nodes.clear();
        double scroll = directory == null ? 0 : directory.scrollAmount();
        directory = addRenderableWidget(new ComposerScroll(minecraft, left + 18, top + 68, pageWidth + 4, panelHeight - 114, unused -> {}));
        entries = milestones ? shown.milestones() : shown.chapters();
        entryButtons.clear();
        int cy = 0;
        for (int i = 0; i < entries.size(); i++) {
            int at = i; Entry entry = entries.get(i);
            BookArt.Tab button = new BookArt.Tab(left + 18, 0, pageWidth - 6, 27, Component.literal(entry.title()), Component.literal(entry.text()),
                entry.icon(), cursor == i, true, unused -> { cursor = at; rebuildWidgets(); });
            directory.add(button, cy); entryButtons.add(button); cy += 29;
        }
        directory.arrange(scroll);
        int rx = left + panelWidth / 2 + 15;
        details = addRenderableWidget(new ComposerScroll(minecraft, rx, top + 82, pageWidth + 3, panelHeight - 148, unused -> {}));
        int dy = 0;
        if (cursor < 0 || cursor >= entries.size()) {
            dy = paragraph(dy, ui("book.choose_topic"));
            for (String text : shown.summary()) dy = paragraph(dy + 5, Component.literal(text));
        } else {
            Entry entry = entries.get(cursor);
            dy = paragraph(dy, Component.literal(entry.title()).withColor(EncyclopediaScreen.INK & 0xFFFFFF));
            if (!entry.text().isBlank()) dy = paragraph(dy + 7, Component.literal(entry.text()));
            dy = paragraph(dy + 10, entry.link().describe());
            Button read = tab(rx, top + panelHeight - 61, pageWidth, 20, ui("book.read"), "", true, () -> follow(entry.link()));
            read.active = available(entry.link());
            if (!read.active) paragraph(dy + 6, Component.translatable("screen.jugcraft.routes.unavailable"));
        }
        details.arrange(0);
    }
    private void showTree() {
        String id = routes.get(route).id();
        if (parent instanceof GuideAtlas atlas && atlas.open(id, selectedStep())) onClose();
        else GuideAtlas.show(this, id, selectedStep());
    }

    /** The Map tab: the route's tiles and lines on the left page; the selected step's details and links on the right. */
    private void initMap(Route shown) {
        mapped = ProgressionRoutes.byId(shown.id());
        steps = mapped == null ? List.of() : mapped.steps();
        displayedRows = mapped == null ? null : pageRows(mapped.page());
        entries = List.of(); entryButtons.clear(); nodes.clear();
        if (cursor >= steps.size()) cursor = -1;
        double scroll = restore!=null?restore.left():directory==null?0:directory.scrollAmount();
        boolean keepScroll=detailStep==cursor && details!=null;
        double rightScroll = restore!=null?restore.right():detailStep==cursor && details!=null?details.scrollAmount():0;
        detailStep=cursor;
        int mapX = left + 22, mapWidth = pageWidth - 14;
        int offset = parent instanceof GuideAtlas && trace ? 45 : 68;
        directory = addRenderableWidget(new ComposerScroll(minecraft, left + 18, top + offset, pageWidth + 4, panelHeight - offset - 46, unused -> {}));
        int rx = left + panelWidth / 2 + 15;
        details = addRenderableWidget(new ComposerScroll(minecraft, rx, top + 82, pageWidth + 3, panelHeight - 148, unused -> {}));
        if (mapped == null) {
            paragraph(0, Component.translatable("screen.jugcraft.routes.missing"));
            directory.arrange(0); details.arrange(0);
            return;
        }
        EncyclopediaRouteMap.Layout layout = EncyclopediaRouteMap.layout(mapped, mapWidth);
        for (int i = 0; i < steps.size(); i++) {
            int at = i;
            ProgressionRoutes.Step step = steps.get(i);
            EncyclopediaRouteMap.Place place = layout.places().get(i);
            nodes.add(new EncyclopediaRouteMap.Node(mapX + place.dx(), step, cursor == i, mapped.accent(), role(step),
                unused -> visit(at,false,false)));
        }
        // The headings and lines first, so the tiles are drawn over them.
        String toggle=trace?"Full map":"Trace";
        tab(rx,top+45,23,21,Component.literal("<"),"",false,()->travel(previous,forward)).active=!previous.isEmpty();
        tab(rx+pageWidth-23,top+45,23,21,Component.literal(">"),"",false,()->travel(forward,previous)).active=!forward.isEmpty();
        var focus=tab(rx+26,top+45,pageWidth-52,21,Component.literal(toggle),"",trace,()->{ if (trace) showTree(); else visit(cursor,true,true); });
        focus.active=cursor>=0;
        focus.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(cursor<0?"Choose a step first":
                trace?"Return to this step on the full map":"Follow inputs, other routes and later uses")));
        if(trace && cursor>=0){
            new RouteTrace(directory, pageWidth - 8, chosen -> {
                if (chosen == steps.get(cursor) && parent instanceof GuideAtlas) showTree();
                else visit(steps.indexOf(chosen), chosen != steps.get(cursor), true);
            }).draw(mapped, steps.get(cursor));
            if(restore!=null || keepScroll)directory.setScrollAmount(scroll);
        }else{
            directory.add(new EncyclopediaRouteMap.Canvas(mapX, mapWidth, font, mapped, layout, List.copyOf(nodes), cursor), 0);
            for (int i = 0; i < nodes.size(); i++) directory.add(nodes.get(i), layout.places().get(i).dy());
            directory.arrange(scroll);
        }
        int dy = 0;
        if (cursor < 0) {
            dy = paragraph(dy, ui("book.map.choose"));
            dy = paragraph(dy + 2, Component.literal("Choose a step and press Trace to follow its sources and uses. Jump to a chapter below."));
            for(var group:mapped.groups()) if(!group.steps().isEmpty()){
                var start=group.steps().getFirst();
                dy=detailLink(dy,group.title(),group.text(),start.item().toString(),()->selectStep(steps.indexOf(start)));
            }
            dy = paragraph(dy + 5, ui("book.map.legend"));
            for (String text : mapped.summary()) dy = paragraph(dy + 5, Component.literal(text));
            details.arrange(rightScroll);
            return;
        }
        ProgressionRoutes.Step step = steps.get(cursor);
        dy = paragraph(dy, EncyclopediaRouteMap.name(step).copy().withColor(EncyclopediaScreen.INK & 0xFFFFFF));
        dy = paragraph(dy + 2, role(step).copy().append(step.milestone()?"":" in this example"));
        var availableRows=pageRows(mapped.page());
        if(availableRows!=null){
            var here=stepRows(availableRows,cursor);
            if(!here.isEmpty() && here.getFirst().stateOf()==EncyclopediaPayload.StepState.BLOCKED)
                dy=paragraph(dy+2,ui("book.map.not_here"));
        }
        if (!step.milestone()) {
            Station station = station(step);
            if (station != null) dy = paragraph(dy + 4, ui("book.map.method." + step.method()).copy().append(" ").append(station.name()));
        }
        if (!step.inputs().isEmpty()) {
            dy = paragraph(dy + 4, ui("book.map.needs"));
            for (var part : step.inputs()) {
                var prior=part.fromRoute()?mapped.step(part.fromStep()):null;
                String label=part.count()+" × "+itemName(part.item()).getString();
                if(prior!=null)dy=detailLink(dy,label,"Trace "+EncyclopediaRouteMap.name(prior).getString(),part.item().toString(),
                        ()->visit(steps.indexOf(prior),true,true));
                else dy=detailLink(dy,label,source(part).getString()+"\nLook up learned recipes",part.item().toString(),
                        ()->minecraft.gui.setScreen(new BuildListScreen(this,ProgressionRoutes.item(part.item()),part.count())));
            }
        }
        if (!step.outputs().isEmpty()) {
            dy = paragraph(dy + 4, ui("book.map.makes"));
            dy = stacks(dy, step.outputs());
        }
        List<String> after = new ArrayList<>(step.needs());
        if (!after.isEmpty()) {
            net.minecraft.network.chat.MutableComponent names = Component.empty();
            for (int i = 0; i < after.size(); i++) {
                ProgressionRoutes.Step need = mapped.step(after.get(i));
                if (need != null) names.append(i == 0 ? Component.empty() : Component.literal(", ")).append(EncyclopediaRouteMap.name(need));
            }
            dy = paragraph(dy + 4, ui("book.map.after", names));
        }
        if (!step.alternatives().isEmpty()) {
            net.minecraft.network.chat.MutableComponent ways = Component.empty();
            for (int i = 0; i < step.alternatives().size(); i++) {
                ProgressionRoutes.Alternative way = step.alternatives().get(i);
                Component name = way.machine() == null ? Component.literal(way.recipe().getPath()) : itemName(way.machine());
                ways.append(i == 0 ? Component.empty() : Component.literal(", ")).append(name);
            }
            dy = paragraph(dy + 4, ui("book.map.alternatives", ways));
        }
        if (!step.advice().isBlank()) dy = paragraph(dy + 4, Component.literal(step.advice()));
        if(!step.milestone()){
            dy=detailLink(dy+3,"Plan supplies","Look up learned recipes for "+itemName(step.item()).getString(),step.item().toString(),
                    ()->minecraft.gui.setScreen(new BuildListScreen(this,ProgressionRoutes.item(step.item()),1)));
            for(var p:projects)if(p.route().equals(mapped.id()) && p.steps().stream().anyMatch(s->s.item().equals(step.item().toString())))
                dy=detailLink(dy,p.title(),"Open the project",p.icon(),()->minecraft.gui.setScreen(
                        parent instanceof ProjectScreen old && old.showing(p.id())?old:new ProjectScreen(this,p.route(),p.id())));
        }
        for(var group:mapped.groups())if(group.steps().contains(step) && !group.text().isBlank()){
            dy=paragraph(dy+4,Component.literal(group.title()));
            dy=paragraph(dy,Component.literal(group.text()));
        }
        dy = live(dy + 6, cursor);
        details.arrange(rightScroll);
        int half = (pageWidth - 3) / 2;
        Link link = link(step.entry());
        boolean canOpen = available(link);
        boolean canRead = !step.milestone() && pageRows(mapped.page()) != null;
        if (canOpen) tab(rx, top + panelHeight - 61, canRead ? half : pageWidth, 20,
                ui("book.open_entry"), "", true, () -> follow(link));
        int at = cursor;
        int inset = canOpen ? half + 3 : 0;
        if (canRead) tab(rx + inset, top + panelHeight - 61, pageWidth - inset, 20,
                ui("book.recipe_page"), "", false, () -> openLiveRecipe(at));
    }

    /** Where a step is made or found, with its name: a machine, a station, or the block it is gathered from. */
    private record Station(net.minecraft.resources.Identifier id, Component name) { }

    private static @Nullable Station station(ProgressionRoutes.Step step) {
        var id = step.machine() != null ? step.machine() : step.from();
        return id == null ? null : new Station(id, itemName(id));
    }

    private static Component itemName(net.minecraft.resources.Identifier id) {
        return ProgressionRoutes.item(id).getDefaultInstance().getHoverName();
    }

    private static Component role(ProgressionRoutes.Step step) {
        return ui("book.map.role." + (step.milestone() ? "milestone" : step.role()));
    }

    /** Where an input comes from: an earlier step, a vanilla item, or its own recipe's machine. */
    private Component source(ProgressionRoutes.Part part) {
        Component name = itemName(part.item());
        if (part.fromRoute()) return ui("book.map.from_step", part.count(), name);
        if (part.howMachine() == null) return ui("book.map.vanilla", part.count(), name);
        return ui("book.map.made", part.count(), name, itemName(part.howMachine()));
    }

    /** A row of item slots, each with its count. */
    private int stacks(int y, List<ProgressionRoutes.Part> parts) {
        List<ItemStack> shown = new ArrayList<>();
        for (ProgressionRoutes.Part part : parts) shown.add(new ItemStack(ProgressionRoutes.item(part.item()), Math.max(1, part.count())));
        var widget = new EncyclopediaWidgets.Items(left + panelWidth / 2 + 18, font, pageWidth - 12, shown);
        details.add(widget, y);
        return y + widget.getHeight() + 3;
    }

    /** The server's live rows for the {@code step}-th step of the map's page: its first grid, or that it is not available. */
    private int live(int y, int step) {
        List<EncyclopediaPayload.Row> rows = mapped == null ? null : pageRows(mapped.page());
        if (rows == null) return paragraph(y, ui("book.map.waiting"));
        List<EncyclopediaPayload.Row> own = stepRows(rows, step);
        if (own.isEmpty()) return y;
        if (own.getFirst().stateOf() == EncyclopediaPayload.StepState.BLOCKED) return y;
        for (EncyclopediaPayload.Row row : own) {
            if (row.grid().isPresent()) {
                y = paragraph(y, ui("book.map.live"));
                var grid = new EncyclopediaWidgets.Grid(left + panelWidth / 2 + 18, font, row.grid().get());
                details.add(grid, y);
                return y + grid.getHeight() + 3;
            }
            if (row.kindOf() == EncyclopediaPayload.Kind.EDGE && !row.icons().isEmpty()) {
                y = paragraph(y, ui("book.map.live"));
                y = paragraph(y, row.text());
                var icons = new EncyclopediaWidgets.Items(left + panelWidth / 2 + 18, font, row.icons(), pageWidth - 12);
                details.add(icons, y);
                return y + icons.getHeight() + 3;
            }
        }
        return y;
    }

    /** The server's last rows for {@code page}, or null if it has not sent that page. */
    private static @Nullable List<EncyclopediaPayload.Row> pageRows(String page) {
        for (EncyclopediaPayload.Page found : EncyclopediaClient.navigator().pages()) {
            if (found.id().equals(page)) return found.rows();
        }
        return null;
    }

    /** The rows of the {@code step}-th step: its step row and every row up to the next step or heading. */
    static List<EncyclopediaPayload.Row> stepRows(List<EncyclopediaPayload.Row> rows, int step) {
        int seen = -1;
        List<EncyclopediaPayload.Row> out = new ArrayList<>();
        for (EncyclopediaPayload.Row row : rows) {
            EncyclopediaPayload.Kind kind = row.kindOf();
            if (kind == EncyclopediaPayload.Kind.STEP) seen++;
            if (seen == step) {
                if (!out.isEmpty() && (kind == EncyclopediaPayload.Kind.STEP || kind == EncyclopediaPayload.Kind.HEADING)) break;
                out.add(row);
            }
        }
        return out;
    }

    /** A step's existing entry as this screen's link. */
    private static Link link(ProgressionRoutes.Entry entry) {
        Identifier category = entry.type().equals("codex") ? Identifier.tryParse(entry.target()) : null;
        return new Link(entry.type(), entry.chapter(), entry.page(), category, entry.target());
    }

    /** Opens the map's live route page at the {@code step}-th step, with a button back to this map. */
    private void openLiveRecipe(int step) {
        if (mapped == null) return;
        EncyclopediaScreen book = parent instanceof EncyclopediaScreen existing ? existing : new EncyclopediaScreen(EncyclopediaScreen.Back.GAME);
        book.returnTo(this);
        minecraft.gui.setScreen(book);
        book.showStep(mapped.page(), step);
    }

    private int paragraph(int y, Component text) {
        var widget = new BookArt.Paragraph(text.copy().withColor(EncyclopediaScreen.INK & 0xFFFFFF), font, pageWidth - 9, EncyclopediaScreen.INK);
        widget.setX(left + panelWidth / 2 + 17); details.add(widget, y);
        return y + widget.getHeight() + 3;
    }
    private Button tab(int x, int y, int w, int h, Component label, String icon, boolean selected, Runnable action) {
        String brief=label.equals(ui("book.open_entry"))?"Entry":label.equals(ui("book.recipe_page"))?"Recipe":
                label.equals(ui("contents"))?"Book":label.getString().equals("Projects")?"Plans":label.getString();
        return addRenderableWidget(new BookArt.Tab(x, y, w, h, label, Component.empty(), icon, selected, true, unused -> action.run()).narrow(brief));
    }
	private boolean available(Link link) {
		return !link.type().equals("codex") || codexLoaded;
	}

	/** Opens where a link leads. The handbook closes back here; the codex and the journal close to the game. */
	private void follow(Link link) {
		if (!available(link)) {
			return;
		}
		switch (link.type()) {
			case "handbook" -> minecraft.gui.setScreen(new HandbookScreen(link.chapter(), link.page(), this));
			case "codex" -> BookGuiManager.get().openBook(BookAddress.of(CODEX, link.category(), null, -1));
			case "journal" -> JournalClient.open(minecraft);
            case "page" -> {
                EncyclopediaScreen book = parent instanceof EncyclopediaScreen existing ? existing : new EncyclopediaScreen(EncyclopediaScreen.Back.GAME);
                book.returnTo(this);
                minecraft.gui.setScreen(book); book.showPage(link.target());
            }
			default -> Jugcraft.LOGGER.warn("Encyclopedia link of unknown type {}", link.type());
		}
	}

    @Override public boolean keyPressed(KeyEvent event) {
        // The encyclopedia's key closes the guides as it closes the encyclopedia (to the game, or the inventory it came from).
        if (EncyclopediaClient.key().matches(event)) {
            if (parent instanceof EncyclopediaScreen book) book.onClose(); else onClose();
            return true;
        }
        if (route < 0) return super.keyPressed(event);
        if (map && (event.input()==InputConstants.KEY_LEFT || trace && event.input()==InputConstants.KEY_BACKSPACE) && !previous.isEmpty()){travel(previous,forward);return true;}
        if (map && event.input()==InputConstants.KEY_RIGHT && !forward.isEmpty()){travel(forward,previous);return true;}
        if (event.input() == InputConstants.KEY_BACKSPACE) { showHome(); return true; }
        if (map) {
            if (trace) return super.keyPressed(event);
            if (event.input() == InputConstants.KEY_DOWN || event.input() == InputConstants.KEY_UP) {
                if (!steps.isEmpty()) {
                    int step = event.input() == InputConstants.KEY_DOWN ? 1 : -1;
                    selectStep(cursor < 0 ? (step > 0 ? 0 : steps.size() - 1) : Math.floorMod(cursor + step, steps.size()));
                }
                return true;
            }
            if (event.input() == InputConstants.KEY_RETURN && getFocused() == directory && cursor >= 0 && cursor < steps.size()) {
                follow(link(steps.get(cursor).entry())); return true;
            }
            return super.keyPressed(event);
        }
        if (event.input() == InputConstants.KEY_DOWN || event.input() == InputConstants.KEY_UP) {
            if (!entries.isEmpty()) {
                int step = event.input() == InputConstants.KEY_DOWN ? 1 : -1;
                cursor = cursor < 0 ? (step > 0 ? 0 : entries.size() - 1) : Math.floorMod(cursor + step, entries.size());
                rebuildWidgets(); directory.setFocused(entryButtons.get(cursor)); setFocused(directory);
            }
            return true;
        }
        if (event.input() == InputConstants.KEY_RETURN && getFocused() == directory && cursor >= 0 && cursor < entries.size()) { follow(entries.get(cursor).link()); return true; }
        return super.keyPressed(event);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        FieldTrees.panel(parent, g, width, height, left, top, panelWidth, panelHeight, 35, 44);
        int split = left + panelWidth / 2;
        g.fill(split, top + 35, split + 1, top + panelHeight - 44, 0xff445267);
        String title = route < 0 ? ui("book.guides").getString() : routes.get(route).title();
        if(route>=0 && pageWidth<150)title=routes.get(route).id().equals("technology")?"Technology":"Magic";
        String icon = route < 0 ? "minecraft:book" : routes.get(route).icon();
        if (map && cursor >= 0 && cursor < steps.size()) {
            var step = steps.get(cursor);
            title = EncyclopediaRouteMap.name(step).getString();
            icon = step.item().toString();
        }
        AtlasArt.node(g, FieldTrees.icon(icon), left + 20, top + 17, 12, 0, AtlasArt.FOCUS, false);
        g.text(font, BookArt.fit(font, title, pageWidth - 17), left + 37, top + 13, EncyclopediaScreen.INK, false);
        int rx = left + panelWidth / 2 + 15;
        g.text(font, ui("book.field_notes"), rx, top + 13, EncyclopediaScreen.CYAN, false);
        if (route >= 0 && !map) {
            if (cursor >= 0 && cursor < entries.size()) icon = entries.get(cursor).icon();
            AtlasArt.node(g, FieldTrees.icon(icon), rx + pageWidth / 2, top + 59, 16, 0, AtlasArt.NORMAL, false);
        }
    }
}
