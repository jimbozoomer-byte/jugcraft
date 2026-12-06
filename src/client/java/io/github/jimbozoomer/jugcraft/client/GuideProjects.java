package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Editorial suggestions. Resolve readings against this edition, never store a page offset or a recipe copy. */
final class GuideProjects {
    record Project(String id, String route, String title, String shortTitle, String goal, String next, String intro, List<Step> steps) {
        String icon() { return steps.getFirst().item(); }
    }
    record Step(String title, String item, String read, String text) {}
    record Reading(String label, String title, Runnable open) {}

    static List<Project> load() {
        var file = Jugcraft.id("encyclopedia/projects.json");
        var found = new ArrayList<Project>();
        var gson = new Gson();
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (var row : JsonParser.parseReader(reader).getAsJsonArray()) {
                try {
                    Project p = gson.fromJson(row, Project.class);
                    if (!List.of("technology","magic").contains(p.route()) || p.steps().size()!=4
                            || p.shortTitle().isBlank() || p.steps().stream().anyMatch(s -> Identifier.tryParse(s.item())==null)
                            || found.stream().anyMatch(existing -> existing.id().equals(p.id())))
                        throw new IllegalArgumentException("Invalid project " + p.id());
                    found.add(new Project(p.id(),p.route(),p.title(),p.shortTitle(),p.goal(),p.next(),p.intro(),List.copyOf(p.steps())));
                } catch (RuntimeException e) {
                    Jugcraft.LOGGER.warn("Skipping malformed Field Guide project", e);
                }
            }
        } catch (Exception e) {
            Jugcraft.LOGGER.warn("Could not read {}", file, e);
        }
        return List.copyOf(found);
    }

    private record Location(int chapter,int page,String title) {}
    private final Map<String,Location> handbook = new HashMap<>();
    private final Screen parent;

    GuideProjects(Screen parent) {
        this.parent=parent;
        int c=0;
        for (var chapter : HandbookScreen.readChapters()) {
            int p=0;
            for (var element : chapter.getAsJsonArray("pages")) {
                String title=element.getAsJsonObject().get("title").getAsString();
                handbook.put("book/"+chapter.get("title").getAsString()+"/"+title,new Location(c,p++,title));
            }
            c++;
        }
    }

    Reading resolve(Project project, Step step) {
        var mc=Minecraft.getInstance();
        String target=step.read();
        if (target.startsWith("book/")) {
            var loc=handbook.get(target);
            if (loc==null) return null;
            return new Reading("Guide",loc.title(),()->mc.gui.setScreen(new HandbookScreen(loc.chapter(),loc.page(),parent)));
        }
        if (target.startsWith("map/")) {
            var route=ProgressionRoutes.byId(project.route());
            if (route==null) return null;
            var node=route.step(target.substring(4));
            if (node==null) return null;
            return new Reading("Open map",EncyclopediaRouteMap.name(node).getString(),()->{
                var map=new EncyclopediaRoutesScreen(parent);
                mc.gui.setScreen(map);
                map.openStep(project.route(),node.id());
            });
        }
        if (!target.startsWith("page/")) return null;
        var pages=EncyclopediaClient.navigator().pages();
        boolean intro=pages.stream().noneMatch(page->page.id().equals(target.substring(5)));
        String id=intro?"magic_start":target.substring(5);
        for (var page : pages) {
            if (!page.id().equals(id)) continue;
            // Prefer the actual result, then an illustrated reference. A page may have no matching subsection.
            var sections=EncyclopediaScreen.topics(page);
            int best=0,score=0;
            var item=BuiltInRegistries.ITEM.getValue(Identifier.parse(step.item()));
            for (int i=0;i<sections.size();i++) {
                for (var row : sections.get(i).rows()) {
                    int match=row.grid().filter(g->g.result()==item).isPresent()?2:row.icons().contains(item)?1:0;
                    if (match>score) { best=i; score=match; }
                }
            }
            int section=best;
            String title=sections.isEmpty()?page.title().getString():sections.get(best).title().getString();
            return new Reading(intro?"Start here":"Read",intro?"This lesson is not in your current discoveries. Open the introductory guide.":title,()->{
                var book=new EncyclopediaScreen(EncyclopediaScreen.Back.GAME);
                book.showTopic(page.id(),section);
                book.returnTo(parent);
                mc.gui.setScreen(book);
            });
        }
        return null;
    }
}
