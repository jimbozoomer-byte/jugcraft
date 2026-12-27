package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.ItemSources.Note;
import io.github.jimbozoomer.jugcraft.concordance.sky.FallingStars.Shower;
import java.util.*;
import net.minecraft.world.item.Items;

/** Field observations share the same pack data as the source finder. No client-side scans. */
final class WildernessGuides {
    private static final String[] MOONS={"Full moon","Waning gibbous","Last quarter","Waning crescent",
            "New moon","Waxing crescent","First quarter","Waxing gibbous"};
    static void add(GuideAtlas atlas) {
        var notes=ItemSources.fieldNotes().stream().filter(n->ItemSources.item(n.icon())!=Items.AIR).toList();
        prospect(atlas);
        depths(atlas,notes);
        plants(atlas,notes);
        waters(atlas,notes);
        chests(atlas,notes);
        stars(atlas);
    }

    private static void prospect(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"dig_deposits","Mining","Prospecting","prospector");
        g.step("start","prospector","Listen for a seam",
                "Use the Prospector, then move and compare strength and depth. Each reading covers nine chunks.")
                .at(0,0).scene("Overhead  ·  One tile per chunk","sss","sps","sss")
                .key('s',"minecraft:grass_block|Survey area").key('p',"prospector|You")
                .flow("prospector|Read","minecraft:leather_boots|Move","prospector|Compare").jump("dig_depth","start");
        g.step("make","prospector","Make a Prospector","Place the copper wire above the glass. The circuit sits between the bottom two plates.","start")
                .at(-70,-63).grid("Prospector",".w.","pgp","pcp").key('w',"copper_wire|Wire")
                .key('p',"brass_plate|Brass plate").key('c',"basic_circuit|Circuit").key('g',"minecraft:glass_pane|Pane");
        g.step("quick","jimta_ore_scanner","Survey with power","Use a charged scanner to sample loaded terrain. Wide scans cover more chunks. Sneak and use the advanced model to change modes.","start")
                .at(-85,0).flow("basic_energy_cube|500 JE","jimta_ore_scanner|Quick","minecraft:map|3 × 3 chunks")
                .flow("basic_energy_cube|1,000 JE","jimta_advanced_ore_scanner|Detailed","minecraft:map|3 × 3 chunks")
                .flow("basic_energy_cube|4,000 JE","jimta_advanced_ore_scanner|Wide","minecraft:map|5 × 5 chunks");
        g.step("outcrop","iron_deposit","Recognise a deposit",
                "Use a deposit to read its remaining supply. Fresh deposits hold 1,000 units. Breaking one by hand wastes it.","start")
                .at(75,0).display("Drill these deposits",List.of("iron_deposit|Iron","copper_deposit|Copper","tin_deposit|Tin","coal_deposit|Coal"));
        g.step("drill","deposit_drill","Run the drill","Leave a 3 × 3 footprint and two blocks of height over the deposit. Feed power and put a chest beside the rig.","outcrop")
                .at(150,0).scene("Side connections  ·  Footprint",".....",".sss.",".sds.",".sss.",".....")
                .tier(".....",".....","erc.h",".....",".....")
                .key('s',"minecraft:stone|Ground").key('d',"iron_deposit|Deposit").key('r',"basic_universal_cable|Power")
                .key('e',"basic_energy_cube|Battery").key('c',"deposit_drill|Drill").key('h',"minecraft:chest|Output")
                .flow("basic_energy_cube|16 JE/t","deposit_drill|15 seconds","minecraft:chest|Base output");
        g.step("mast","deep_drilling_assembly","Reach buried deposits",
                "Leave two clear blocks over the roof centre for the mast. The upgraded drill searches a 9 × 9 column up to 128 blocks down.","drill")
                .at(225,-55).flow("deposit_drill|Roof centre","deep_drilling_assembly|Fit mast","basic_energy_cube|32 JE/t","deepslate_iron_deposit|Deep seam");
        g.step("build_mast","deep_drilling_assembly","Make the assembly","Put steel gears around the circuit and a steel pickaxe below it.","mast")
                .at(300,-55).grid("Deep Drilling Assembly","pgp","gcg","pdp").key('p',"steel_plate|Steel plate")
                .key('g',"steel_gear|Gear").key('c',"basic_circuit|Circuit").key('d',"steel_pickaxe|Pickaxe");
    }

    private static void depths(GuideAtlas atlas,List<Note> notes) {
        var ores=notes.stream().filter(n->n.category().equals("Mining") && n.depth()!=null)
                .filter(n->n.depth().low()>=-64 && n.depth().high()<=512)
                .sorted(Comparator.<Note>comparingInt(n->n.title().startsWith("Osmium")?999:n.depth().low()+n.depth().high()).reversed())
                .toList();
        var g=new PictureGuide(atlas,"dig_depth","Mining","Ore depths","osmium_ore");
        g.step("start","minecraft:iron_pickaxe","Choose a height",
                "Pick an ore on the map. Gold marks its placement range. The blue line follows your height in the Overworld. Check the biome too.")
                .at(0,0).flow("minecraft:spyglass|High country","bauxite|Bauxite","tin_ore|Tin","tungsten_ore|Deep rock")
                .jump("dig_deposits","start");
        for(int i=0;i<ores.size();i++) {
            var note=ores.get(i);
            int row=i/5, col=i%5;
            int first=row*5;
            String from=i==0?"start":"seam_"+(i-(col==0?5:1));
            var step=g.step("seam_"+i,note.icon(),note.title(),brief(note),from)
                    .at(70+col*64,60*row);
            for(int k=first;k<Math.min(ores.size(),first+5);k++) step.seam("seam_"+k,ores.get(k));
        }
        int sand=0;
        for(var note:notes) if(note.category().equals("Mining") && note.depth()==null) {
            String place=switch(note.title()) {
                case "Rare Earth Sand"->"minecraft:water_bucket|River";
                case "Titanium Sand"->"minecraft:sand|Beach";
                case "Zircon Sand"->"minecraft:red_sand|Dry land";
                default->"minecraft:gravel|Gravel shore";
            };
            g.step("sand_"+sand,note.icon(),note.title(),brief(note),sand==0?"start":"sand_"+(sand-1))
                    .at(-68,60*sand++).flow(place,"minecraft:iron_shovel|Dig shallow",note.icon());
        }
    }
    private static String brief(Note note) {
        return note.note().replaceFirst("^Start near Y [^.]++\\. ","").replace("Check the surface biome first. ","")
                .replace("Search underground in the Overworld. ","").replace("Bring a ","Use a ")
                .replace("Use Silk Touch for the intact block. Leave it off to gather the material.","Silk Touch keeps the ore intact.");
    }

    private static List<String> present(Note n) {
        return n.items().stream().filter(id->ItemSources.item(id)!=Items.AIR).distinct().toList();
    }
    private static void plants(GuideAtlas atlas,List<Note> notes) {
        var g=new PictureGuide(atlas,"wild_food","Farming","Wild food","wild_corn");
        g.step("start","minecraft:bundle","Bring a field home",
                "Break a wild plant without shears to gather planting stock. Follow a landscape to its crops. Check marks mean you have the item.")
                .at(0,0).flow("wild_corn|Find corn","corn_kernels|Break by hand","minecraft:farmland|Plant","corn|Harvest")
                .stock().jump("farm_crops","start");
        String[] habitats={"plains","savanna","forest","jungle","hill","taiga","swamp","windswept"};
        String[] terrain={"minecraft:grass_block","minecraft:acacia_sapling","minecraft:oak_sapling","minecraft:jungle_sapling",
                "minecraft:stone","minecraft:spruce_sapling","minecraft:lily_pad","minecraft:gravel"};
        var regions=new LinkedHashMap<String,List<Note>>();
        for(String h:habitats)regions.put(h,new ArrayList<>());
        for(var n:notes) if(n.category().equals("Foraging")) {
            var home=n.note().replaceFirst("^Look in Overworld ","").split(" ",2)[0];
            regions.computeIfAbsent(home,k->new ArrayList<>()).add(n);
        }
        var occupied=regions.entrySet().stream().filter(e->!e.getValue().isEmpty())
                .sorted(Comparator.comparingInt(e->-e.getValue().size())).toList();
        int y=0;
        for(int i=0;i<occupied.size();i++) {
            var region=occupied.get(i);
            List<Note> crops=region.getValue();
            String id="land_"+i;
            String label=region.getKey();
            int ix=Arrays.asList(habitats).indexOf(label);
            String location=ix<0?"minecraft:grass_block":terrain[ix];
            String title=ix<0?"Other habitats":label.equals("windswept")?"Windswept hills":Character.toUpperCase(label.charAt(0))+label.substring(1);
            int side=i%2==0?1:-1;
            if(i>0 && i%2==0)y+=65;
            g.step(id,location,title,"Look for these wild plants here. Follow their seeds on the map to see what to plant and where.",
                    i<2?"start":"land_"+(i-2)).at(side*70,y)
                    .display("Planting stock  ·  "+title,crops.stream().map(Note::icon).toList()).stock();
            int k=0;
            for(var n:crops) {
                var items=present(n);
                String wild=items.stream().filter(s->s.contains(":wild_")).findFirst().orElse(n.icon());
                String result=items.stream().filter(s->!s.equals(wild) && !s.equals(n.icon()) && !s.endsWith("rotten_tomato"))
                        .findFirst().orElse(n.icon());
                String bed=n.note().contains("trellis")?"trellis|Trellis":n.icon().equals("jugcraft:rice")?"minecraft:water_bucket|Shallows":"minecraft:farmland|Farmland";
                String tip=n.note().replace("Look in Overworld ","Look in ").replace(" biomes.","." )
                        .replaceFirst(" Break the wild plant without shears for [^.]+\\.","");
                g.step(id+"_"+k,wild,n.title(),tip,k==0?id:id+"_"+(k-1)).at(side*(130+k*52),y)
                        .flow(location+"|"+title,wild+"|Find",n.icon()+"|Plant",bed,result+"|Harvest").stock().jump("farm_crops","start");
                k++;
            }
        }
    }

    private static void waters(GuideAtlas atlas,List<Note> notes) {
        var g=new PictureGuide(atlas,"wild_waters","Farming","Fishing waters","minecraft:fishing_rod");
        g.step("start","minecraft:fishing_rod","Where should I cast?",
                "The float decides the biome. Follow a fish to see its waters, or a sealed box to browse possible contents. Checks mean carried now.")
                .at(0,0).flow("minecraft:fishing_rod|Cast","minecraft:water_bucket|Float biome","aquatic_atlantic_cod|Local fish")
                .flow("minecraft:fishing_rod|Cast","minecraft:heart_of_the_sea|Open water","aquatic_neptunes_bounty|Rare treasure");
        int fish=0,loot=0;
        for(var n:notes) if(n.category().equals("Fishing") && !present(n).isEmpty()) {
            boolean catchList=n.title().equals("Regional rod catch") || n.title().equals("Common rod catch");
            String id="catch_"+(catchList?"fish"+fish:"box"+loot);
            int row=catchList?fish/4:loot, col=catchList?fish%4:0;
            String from=catchList?(fish==0?"start":"catch_fish"+(fish-(col==0?4:1))):loot==0?"start":"catch_box"+(loot-1);
            String title=catchList && n.title().startsWith("Regional")?ItemSources.item(n.icon()).getDefaultInstance().getHoverName().getString():n.title();
            String caption=catchList?"Possible catches  ·  Same waters":"Possible finds  ·  "+title;
            String tip=n.note().replace(" The float decides the biome.","")
                    .replace(" Open Angler’s log for named waters and your personal catch record.","")
                    .replace("waters outside the following biome groups — ","water away from ");
            g.step(id,n.icon(),title,tip,from).at(catchList?70+col*64:-72,52*row)
                    .display(caption,present(n)).stock();
            if(catchList)fish++;else loot++;
        }
    }

    private static void chests(GuideAtlas atlas,List<Note> notes) {
        var g=new PictureGuide(atlas,"wild_caches","Exploration","Treasure sites","minecraft:ender_chest");
        g.step("start","minecraft:chest","Read a treasure trail",
                "Follow a landmark to browse its possible loot. The chest rolls vary. A check only means you carry that item.")
                .at(0,0).flow("minecraft:filled_map|Find a site","minecraft:chest|Look inside","minecraft:bundle|Take a find");
        int i=0;
        for(var n:notes) if(n.category().equals("Treasure") && !present(n).isEmpty()){
            var items=present(n);
            String icon=items.stream().filter(s->s.startsWith("jugcraft:") && !s.endsWith("black_mark") && !s.endsWith("cave_tablet"))
                    .findFirst().orElse(n.icon());
            String from=i==0?"start":"cache_"+(i-(i%5==0?5:1));
            g.step("cache_"+i,icon,n.title(),n.note(),from).at(68+i%5*58,i/5*59)
                    .display("Possible loot  ·  "+items.size()+" items",items).stock();
            i++;
        }
    }

    private static void stars(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"wild_sky","Exploration","Starfall nights","starfall_basin");
        g.step("start","starfall_basin","Catch a falling star",
                "Set the basin under open Overworld sky. Choose Watch the fall after 18:00. Stay within nine blocks for five seconds.")
                .at(0,0).flow("minecraft:cauldron|Cauldron","minecraft:amethyst_shard|Amethyst","minecraft:copper_ingot|Copper","minecraft:spyglass|Spyglass","starfall_basin|Combine")
                .flow("starfall_basin|Watch","minecraft:clock|5 seconds","starfall_sample_crown|One per night");
        var samples=Arrays.stream(Shower.values()).map(s->"starfall_sample_"+s.id+"|"+s.title).toList();
        for(var s:Shower.values()) {
            int p=s.ordinal();
            double theta=Math.PI*(p-2)/4;
            g.step("phase_"+p,"starfall_sample_"+s.id,MOONS[p],s.description+" Gold marks tonight. Select another specimen to change the forecast.",
                    "start").at((int)(125*Math.cos(theta)),(int)(125*Math.sin(theta))).calendar(p,samples);
        }
        g.step("album","starfall_orrery","Complete your album","Catch all eight showers personally. Traded specimens work in recipes. Echo Comets double the iron and glass.","phase_2")
                .at(202,0).flow("starfall_basin|One watch","starfall_iron|Star iron","starfall_glass|Sky glass")
                .flow("starfall_sample_crown|First catch","starfall_sample_twin|All eight","starfall_orrery|Orrery");
        g.step("dial","starfall_dial","Call the right night",
                "Use the dial to move one night forward. Sneak and use to go back. It sends a redstone signal on the chosen night, even indoors.","phase_6")
                .at(-202,0).flow("starfall_dial|Choose shower","minecraft:redstone|Matching night","minecraft:redstone_lamp|Light a lamp");
    }
}
