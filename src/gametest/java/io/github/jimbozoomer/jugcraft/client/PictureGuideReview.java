package io.github.jimbozoomer.jugcraft.client;

import static com.mojang.blaze3d.platform.InputConstants.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Use real client registry IDs. A fallback book would hide a broken illustration. */
public final class PictureGuideReview implements FabricClientGameTest {
    private record Page(String tree,String id) {}
    private record Example(Page page,ItemStack result,CraftingInput input) {}
    private static List<Example> examples(GuideAtlas atlas) {
        var examples=new ArrayList<Example>();
        for(var tree:atlas.catalog())for(var n:tree.nodes.values()) if(n.action instanceof PictureGuide.Step s && s.crafting) {
            var cells=new ArrayList<ItemStack>();
            for(String line:s.layers.getFirst())for(char key:line.toCharArray())
                cells.add(key=='.'?ItemStack.EMPTY:s.keys.get(key).stack().copy());
            examples.add(new Example(new Page(tree.id,n.id),s.symbol.stack(),CraftingInput.of(s.columns(),s.depth(),cells)));
        }
        return examples;
    }
    private static List<Page> verify(GuideAtlas atlas) {
        var faults=new ArrayList<String>();
        var pages=new ArrayList<Page>();
        int boards=0, scales=0;
        int trees=0, layouts=0, rows=0, grids=0, trays=0, charts=0, moons=0;
        for(var tree:atlas.catalog()) {
            int size=pages.size();
            for(var node:tree.nodes.values()) if(node.action instanceof PictureGuide.Step s) {
                var page=new Page(tree.id,node.id);
                pages.add(page);
                var all=new ArrayList<>(s.keys.values());
                all.add(s.symbol);
                if(!s.seams.isEmpty()) charts++;
                if(s.demo!=null) boards++;
                if(!s.capacities.isEmpty()) scales++;
                else if(s.phase>=0) moons++;
                else if(!s.samples.isEmpty()) trays++;
                if(s.phase>=0 && s.samples.size()!=8)faults.add("Moon cycle "+page);
                all.addAll(s.samples);
                all.addAll(s.batch);
                for(var seam:s.seams) {
                    all.add(seam.ore());
                    if(!tree.nodes.containsKey(seam.node()))faults.add("Seam "+page);
                }
                for(var row:s.rows) {
                    all.addAll(row);
                    rows++;
                    if(row.size()<2 || row.size()>5) faults.add("Flow size "+page);
                }
                for(var part:all) if(!part.resolved() || part.label().isBlank())
                    faults.add("Icon "+part.id()+" in "+page);
                if(!s.destination.isBlank()) {
                    var target=atlas.catalog().stream().filter(t->t.id.equals(s.destination)).findFirst();
                    if(target.isEmpty() || !s.target.isBlank() && !target.get().nodes.containsKey(s.target))
                        faults.add("Destination "+s.destination+"/"+s.target+" in "+page);
                }
                if(s.layers.isEmpty() && s.rows.isEmpty() && s.seams.isEmpty() && s.samples.isEmpty() && s.demo==null && s.batch.isEmpty()) faults.add("No picture "+page);
                if(s.layers.isEmpty()) continue;
                if(s.crafting) {
                    grids++;
                    if(s.columns()!=3 || s.depth()!=3 || s.layers.size()!=1)faults.add("Crafting grid "+page);
                } else layouts++;
                for(String[] layer:s.layers) {
                    if(layer.length!=s.depth())faults.add("Layer depth "+page);
                    for(String row:layer) {
                        if(row.length()!=s.columns())faults.add("Row width "+page);
                        for(char c:row.toCharArray())if(c!='.' && !s.keys.containsKey(c))faults.add("Missing "+c+" in "+page);
                    }
                }
                for(char c:s.keys.keySet()) if(s.amount(c)==0)faults.add("Unused "+c+" in "+page);
            }
            if(size!=pages.size())trees++;
        }
        System.out.println("PICTURES "+trees+" chapters, "+pages.size()+" lessons, "+rows+" flows, "+layouts+" layouts, "+grids+" crafting patterns, "+trays+" trays, "+charts+" charts, "+moons+" phases, "+boards+" practice boards, "+scales+" size guides");
        faults.forEach(s->System.out.println("GUIDE ISSUE "+s));
        if(!faults.isEmpty()) throw new AssertionError(faults.toString());
        AtlasChecks.verify(atlas);
        return pages;
    }
    private void shot(ClientGameTestContext c,String name) { c.waitTicks(3); c.takeScreenshot(name); }
    private void key(ClientGameTestContext c,int key) {c.runOnClient(mc->mc.gui.screen().keyPressed(new KeyEvent(key,0,0)));}
    @Override public void runTest(ClientGameTestContext c) {
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList()) if(p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            session.getConnection().waitForChunksRender();
            var server=session.getServer();
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("execute at @p run fill ~-8 ~-1 ~-7 ~8 ~-1 ~7 minecraft:oak_planks");
            server.runCommand("execute at @p run fill ~-8 ~ ~5 ~8 ~4 ~5 minecraft:bookshelf");
            server.runCommand("execute at @p run fill ~-2 ~1 ~5 ~2 ~3 ~5 minecraft:glass");
            server.runCommand("execute at @p run setblock ~2 ~ ~3 minecraft:lantern");
            server.runCommand("execute at @p run tp @p ~ ~ ~ 0 2");
            server.runCommand("item replace entity @p weapon.mainhand with jugcraft:sensor");
            server.runCommand("give @p minecraft:copper_ingot 7");
            server.runCommand("give @p minecraft:iron_ingot 3");
            server.runCommand("give @p minecraft:furnace 1");
            c.waitTicks(12);
            c.runOnClient(mc->{
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
                EncyclopediaClient.open(mc,EncyclopediaScreen.Back.GAME);
            });
            c.waitFor(mc->mc.gui.screen() instanceof GuideAtlas && EncyclopediaClient.navigator().received());
            c.waitTicks(40);
            var atlas=c.computeOnClient(mc->(GuideAtlas)mc.gui.screen());
            var pages=c.computeOnClient(mc->verify(atlas));
            var craft=c.computeOnClient(mc->examples(atlas));
            server.runOnServer(s->{
                var level=s.overworld();
                int wrong=0;
                for(var example:craft) {
                    var in=example.input;
                    var output=level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,in,level)
                            .map(r->r.value().assemble(in)).orElse(ItemStack.EMPTY);
                    if(!output.is(example.result.getItem())) {
                        System.out.println("GUIDE ISSUE "+example.page+" expected "+example.result+" but crafted "+output);
                        wrong++;
                    }
                }
                if(wrong>0)throw new AssertionError(wrong+" incorrect crafting examples");
                System.out.println("GUIDE WORKBENCH verified "+craft.size()+" results");
            });
            key(c,KEY_C);
            c.runOnClient(mc->{if(!atlas.currentTree().equals("activities"))throw new AssertionError("Missing compass");});
            shot(c,"activity_map");
            key(c,KEY_I);
            shot(c,"in_hand");
            key(c,KEY_RETURN);
            c.runOnClient(mc->{if(!atlas.currentTree().equals("tech_signals"))throw new AssertionError("Wrong held tree "+atlas.currentTree());});
            var seen=new HashSet<String>();
            for(var page:pages) {
                boolean first=seen.add(page.tree);
                if(first) {
                    c.runOnClient(mc->{if(!atlas.open(page.tree,""))throw new AssertionError(page);});
                    if(Set.of("tech_signals","town_neighbors","ride_aircraft","farm_bees","trip_bells","farm_jobs","dig_depth","trip_calendar","ride_airships","wild_sky").contains(page.tree))
                        shot(c,page.tree+"_map");
                }
                c.runOnClient(mc->{
                    if(!atlas.activate(page.id) || !(mc.gui.screen() instanceof PictureLesson)) throw new AssertionError(page);
                });
                c.waitTick();
                if(page.tree.equals("tech_first") && page.id.equals("circuit")){
                    for(int i=0;i<6;i++)key(c,KEY_UP);
                    shot(c,"first_circuit_demo");
                }
                if(page.tree.equals("play_tables") && page.id.equals("jump")){
                    key(c,KEY_RIGHT); key(c,KEY_RIGHT); key(c,KEY_UP); key(c,KEY_UP); key(c,KEY_RETURN);
                    if(!c.computeOnClient(mc->mc.gui.screen().getNarrationMessage().getString().contains("Jump again")))
                        throw new AssertionError("First jump not followed by a second");
                    shot(c,"second_jump");
                    key(c,KEY_U); key(c,KEY_R);
                }
                if(first || Set.of("price","cable","water","read","low","office","cache_4","phase_1","phase_4","drill","seam_1","seam_10","land_0","land_0_0","catch_box2","catch_fish0","trellis","placer","cooking","regatta","garden","boiler","frame","signal","feed","runner","launch","hive","jump","knight","castle","filters","room","shaft","column","base","kit_3","turbine","refinery","matrix","fission","sps","turbine_parts","sow","knife").contains(page.id))
                    shot(c,page.tree+"_"+page.id);
                if(page.tree.equals("tech_sections") && page.id.equals("turbine")){
                    key(c,KEY_C); shot(c,"turbine_shell");
                    key(c,KEY_L); key(c,KEY_L); key(c,KEY_T); shot(c,"turbine_floor");
                }
                if(page.tree.equals("tech_signals") && page.id.equals("read")){
                    key(c,KEY_R); key(c,KEY_L); key(c,KEY_T); shot(c,"turned_top");
                    key(c,KEY_RIGHT);key(c,KEY_RETURN);
                    c.waitForScreen(ItemSourcesScreen.class);
                    key(c,KEY_ESCAPE);
                    c.waitForScreen(PictureLesson.class);
                }
                key(c,KEY_BACKSPACE);
                c.runOnClient(mc->{if(mc.gui.screen()!=atlas || !atlas.currentTree().equals(page.tree))
                    throw new AssertionError("Lost parent for "+page);});
            }
            c.runOnClient(mc->atlas.onClose());
        }
    }
}
