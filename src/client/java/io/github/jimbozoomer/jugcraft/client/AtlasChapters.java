package io.github.jimbozoomer.jugcraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The common starting point. Branches end at actual tools and at the other maps. */
final class AtlasChapters {
    static void add(GuideAtlas atlas) {
        new AtlasChapters(atlas).start();
        alchemy(atlas);
        SpellLessonScreen.addTree(atlas);
        GuideBookScreen.addTrees(atlas);
        ExchangeGuideScreen.addTrees(atlas);
        FlightGuide.addTrees(atlas);
        EverydayGuides.add(atlas);
        WildernessGuides.add(atlas);
        HomesteadGuides.add(atlas);
        TravelGuides.add(atlas);
        AdventureGuides.add(atlas);
        LeisureGuides.add(atlas);
        StorageGuides.add(atlas);
        CuriosGuides.add(atlas);
        OutfitterGuides.add(atlas);
        TownGuides.add(atlas);
        ConstructorGuides.add(atlas);
        WorkshopGuides.add(atlas);
        CampusGuides.add(atlas);
        RaceGuides.add(atlas);
        FrontierGuides.add(atlas);
        activities(atlas);
    }

    private final GuideAtlas atlas;
    private final GuideAtlas.Tree tree;

    private AtlasChapters(GuideAtlas atlas) {
        this.atlas=atlas;
        tree=atlas.tree("start","Getting started","First steps",item("minecraft:grass_block"));
    }
    private static ItemStack item(String id) { return FieldTrees.icon(id); }
    private void show(Screen s) { Minecraft.getInstance().gui.setScreen(s); }
    private void link(int x,int y,String from,String id,String icon,String name,String tip,Runnable action) {
        tree.node(id,item(icon),name,tip,null,action,from.isEmpty()?new String[0]:new String[]{from});
        tree.place(id,x,y);
    }
    private void branch(int x,int y,String from,String id,String icon,String name,String tip) {
        link(x,y,from,id,icon,name,tip,()->atlas.open(id,""));
    }

    private void start() {
        link(0,0,"","quests","minecraft:grass_block","Choose a quest",
                "Follow a trail through the workshop, magic or the Hollow. Pin a goal to track it while you play.",
                ()->atlas.open(FieldTrees.quests(),FieldJournalClient.notes().pin()));
        branch(50,0,"quests","first_builds","minecraft:crafting_table","First builds","Pick a project and check which supplies you already have.");
        branch(95,0,"first_builds","juganism","metallurgic_infuser","JUGANISM","Power an Infuser and turn osmium and redstone into a circuit.");
        branch(143,-39,"juganism","juganism_power","heat_generator","Generators","Choose a power source for your machines.");
        branch(144,9,"juganism","technology","osmium_ingot","Power & metallurgy","Trace the materials for your first production line.");
        branch(100,52,"juganism","juganism_automation","minecraft:hopper","Automation","Move materials between machines and storage.");
        branch(56,83,"juganism_automation","drone_tower_manual","drone_t1","Drone tower","Feed a tower power and blocks so drones can add new floors.");
        branch(45,-50,"first_builds","engineering","workshop_hammer","Engineering","Follow mechanical power through gears, belts and working machines.");
        branch(85,-90,"engineering","engineering_rail","minecraft:powered_rail","Freight","Move cargo by rail and through ports.");
        link(0,-57,"quests","items","minecraft:spyglass","Find an item","Look up ore depths, workshop jobs and recipe ingredients.",()->show(new ItemSourcesScreen(atlas)));
        branch(0,-149,"build","activities","minecraft:compass","Activity map","Choose a landscape, a workshop or an outing. Press C anywhere on a tree.");
        link(0,-99,"items","build","minecraft:chest","Build list","Check your pinned recipes and count the supplies still missing.",()->show(new BuildListScreen(atlas)));
        link(-45,-91,"items","search","minecraft:book","Search all guides","Search the full text of recipes and notes.",()->show(new FieldIndexScreen(atlas,0)));
        link(-93,-91,"search","saved","minecraft:writable_book","Saved pages","Revisit the pages you marked.",()->show(new FieldIndexScreen(atlas,2)));
        link(-47,-44,"quests","goals","minecraft:compass","Goals","Check progress on personal goals.",()->show(new FieldIndexScreen(atlas,1)));
        branch(-55,0,"quests","magic","initiate_wand","First magic","Gather glowstone and amethyst to make a wand.");
        branch(-104,0,"magic","concordance","kindled_lantern","Arcane Concordance","Follow the lantern through the first magical studies.");
        branch(-146,-46,"concordance","concordance_journal","minecraft:enchanted_book","Journal","Check your research and open the spell composer.");
        link(-148,32,"concordance","rites","minecraft:brewing_stand","Magic recipes","See what to place at each magical station.",()->show(new MagicRecipeScreen(atlas,null)));
        branch(-70,52,"magic","alchemy","philosophers_stone","Transmutation","Learn materials, store essence and withdraw building supplies.");
        branch(-115,88,"alchemy","projects_magic","minecraft:amethyst_cluster","Magic projects","Follow a recipe through its materials and stations.");
        branch(0,54,"quests","exchange","minecraft:emerald","Town life","Bank your Jugs, trade with neighbours or claim land.");
        link(-39,96,"exchange","fishing","minecraft:fishing_rod","Angler’s log","See the fish in each waterway and your own best catches.",()->show(new AnglerScreen(atlas,"")));
        branch(10,105,"exchange","space","orbital_fuel","Spaceflight","Pack a suit, build a launch pad and fly to the Moon.");
        link(140,87,"juganism_automation","keys","minecraft:lever","Keyboard controls","Find the controls for tools, machines and vehicles.",()->show(new GuideControls(atlas)));
    }

    /** Gather every picture chapter automatically. The two rails keep the clusters clear of each other. */
    private static void activities(GuideAtlas atlas) {
        var groups=new java.util.LinkedHashMap<String,java.util.List<GuideAtlas.Tree>>();
        for(var t:atlas.catalog()) if(t.nodes.values().stream().anyMatch(n->n.action instanceof PictureGuide.Step))
            groups.computeIfAbsent(t.group,k->new java.util.ArrayList<>()).add(t);
        var tree=atlas.tree("activities","Reference","Activity map",item("minecraft:compass"));
        tree.node("start",item("minecraft:compass"),"What shall we do?",
                "Each branch opens a picture guide. Press I to look up the item in your hand, or click the compass to return to First steps.",
                null,()->atlas.open("start","")).place("start",0,0);
        int i=0;
        for(var entry:groups.entrySet()) {
            var chapters=entry.getValue();
            int side=i%2==0?-1:1;
            int column=i/2;
            int x=column==0?0:((column+1)/2)*(column%2==0?1:-1)*170;
            int y=side*96;
            String parent=column==0?"start":column==1?"s"+(i-2):"s"+(i-4);
            String key="s"+i++;
            var first=chapters.getFirst();
            tree.node(key,first.icon,entry.getKey()+"  ·  "+first.title,first.nodes.values().iterator().next().hint,
                    null,()->atlas.open(first.id,""),parent).place(key,x,y);
            for(int k=1;k<chapters.size();k++) {
                var chapter=chapters.get(k);
                int offset=(k-1)%3, tier=(k-1)/3;
                int dx=offset==0?0:offset==1?-50:50;
                tree.node(chapter.id,chapter.icon,chapter.group+"  ·  "+chapter.title,
                        chapter.nodes.values().iterator().next().hint,null,()->atlas.open(chapter.id,""),
                        tier==0?key:chapters.get(k-3).id).place(chapter.id,x+dx,y+side*(tier+1)*52);
            }
        }
    }

    private static void alchemy(GuideAtlas atlas) {
        var t=atlas.tree("alchemy","Magic","Transmutation",item("philosophers_stone"));
        String[] icons={"philosophers_stone","transmutation_tablet","klein_star_1","purple_alchemical_bag","void_ring","dark_matter_pedestal"};
        int[] parents={-1,0,1,1,3,2};
        for(int i=0;i<icons.length;i++) {
            String key="screen.jugcraft.alchemy_storage.manual.";
            int index=i;
            t.node(""+i,item(icons[i]),Component.translatable(key+"title_"+i).getString(),
                    Component.translatable(key+"body_"+i).getString(),null,
                    ()->Minecraft.getInstance().gui.setScreen(new AtlasLesson(atlas,""+index,java.util.List.of(Component.translatable(key+"body_"+index).getString()),null)),
                    i==0?new String[0]:new String[]{""+parents[i]});
        }
    }
}
