package io.github.jimbozoomer.jugcraft.client;

/** One path through the first JE line. All examples use unupgraded machines and plain feed. */
final class WorkshopGuides {
    static void add(GuideAtlas atlas){
        var g=new PictureGuide(atlas,"tech_first","Technology","Your first circuit","basic_circuit");
        g.step("start","metallurgic_infuser","Touching faces",
                "Put the Heat Generator against the Infuser. Start with one coal in the generator. No cable needed. Choose a branch to try a job.")
                .at(0,0).scene("Share a face",".gi.").key('g',"heat_generator|Generator")
                .key('i',"metallurgic_infuser|Infuser")
                .flow("minecraft:coal|One coal","heat_generator|16,000 JE","metallurgic_infuser|Uses 10,000","basic_circuit|One circuit");
        g.step("mine","raw_osmium","Fill the basket",
                "Smelt all twelve metals before using your furnaces in the machines. Save a third coal to power the first job.","start")
                .at(-70,0).flow("minecraft:raw_iron|7 raw iron","minecraft:raw_copper|2 copper","raw_osmium|3 osmium",
                        "minecraft:furnace|Smelt all 12")
                .flow("minecraft:cobblestone|24 cobble","minecraft:furnace|3 furnaces","minecraft:oak_planks|2 planks",
                        "minecraft:redstone|4 redstone","minecraft:coal|3 coal").jump("dig_depth","start");
        g.step("generator","heat_generator","Make the generator","Iron on top, planks either side of osmium. The furnace sits between two copper ingots.","mine")
                .at(-131,-50).grid("Heat Generator","iii","wow","cfc").key('i',"minecraft:iron_ingot|Iron")
                .key('w',"minecraft:oak_planks|Planks").key('o',"osmium_ingot|Osmium")
                .key('c',"minecraft:copper_ingot|Copper").key('f',"minecraft:furnace|Furnace");
        g.step("infuser","metallurgic_infuser","Make the Infuser","Use the two remaining furnaces. Keep two redstone dust and one osmium ingot for the first circuit.","mine")
                .at(-131,50).grid("Metallurgic Infuser","ifi","ror","ifi").key('i',"minecraft:iron_ingot|Iron")
                .key('f',"minecraft:furnace|Furnace").key('o',"osmium_ingot|Osmium").key('r',"minecraft:redstone|Redstone");
        g.step("circuit","basic_circuit","Follow a circuit",
                "Use Feed for dust and Input for the ingot. The job leaves 6,000 JE from one coal. Click the bar or use ↑ ↓ to step through the example.","start")
                .at(72,0).infuse("minecraft:redstone|2 dust","osmium_ingot|Osmium","basic_circuit|Basic circuit").jump("juganism_start","");
        g.step("alloy","infused_alloy","Change the metal",
                "Switch to copper and halve the redstone. Leave room in Output before switching jobs.","circuit")
                .at(132,-43).infuse("minecraft:redstone|1 dust","minecraft:copper_ingot|Copper","infused_alloy|Infused alloy");
        g.step("iron","enriched_iron","Steel  ·  First pass",
                "Start with an empty infusion tank. Send coal to Feed for carbon. The coal in the generator is separate.","start")
                .at(0,65).infuse("minecraft:coal|1 coal","minecraft:iron_ingot|Iron","enriched_iron|Enriched iron");
        g.step("steel","steel_dust","Steel  ·  Second pass",
                "Move enriched iron back to Input and add another coal to Feed. Smelt the dust in a furnace for a steel ingot.","iron")
                .at(72,65).infuse("minecraft:coal|1 coal","enriched_iron|Enriched","steel_dust|Steel dust");
        g.step("wire","basic_universal_cable","Power at a distance","Sandwich redstone dust between steel ingots. Use the eight cables to move power away from the generator.","steel")
                .at(142,65).grid("Universal Cable × 8","...","srs","...").key('s',"steel_ingot|Steel")
                .key('r',"minecraft:redstone|Dust");
        g.step("shell","steel_casing","More machines",
                "Put the four steel ingots in the corners and glass on the edges. Use regular glass for this casing.","steel")
                .at(72,123).grid("Steel Casing","sgs","gog","sgs").key('s',"steel_ingot|Steel")
                .key('o',"osmium_ingot|Osmium").key('g',"minecraft:glass|Glass");
        g.step("chamber","enrichment_chamber","Stretch your supply",
                "Enrich one dust into enough feed for four basic circuits. The Infuser still needs four osmium ingots and power for all four jobs.","shell")
                .at(142,123).grid("Enrichment Chamber","rcr","isi","rcr")
                .key('r',"minecraft:redstone|Dust").key('c',"basic_circuit|Circuit").key('s',"steel_casing|Casing").key('i',"minecraft:iron_ingot|Iron")
                .flow("minecraft:redstone|1 dust","enrichment_chamber|Enrich","enriched_redstone|Feed","basic_circuit|4 jobs");
        g.step("sides","minecraft:hopper","Where the hoppers go",
                "With default sides, send work in above and infusion material in from the side. Point the lower hopper into storage.","start")
                .at(0,-71).scene("Default Infuser connections","...",".hd","...").tier("...", "sim","...").tier("...",".u.","...")
                .key('i',"metallurgic_infuser|Infuser").key('u',"minecraft:hopper|Work")
                .key('s',"minecraft:hopper|Feed").key('h',"minecraft:hopper|Collect")
                .key('d',"minecraft:chest|Storage").key('m',"heat_generator|Power")
                .jump("juganism_automation","");
        g.step("stop","minecraft:redstone_lamp","When a job stops",
                "Read the energy bar first. A redstone dust on the meter adds 10,000 JE if there is room. Dust in Feed fills a different tank.","sides")
                .at(-73,-102).flow("basic_energy_cube|No power","minecraft:redstone|Click JE bar","metallurgic_infuser|Resume")
                .flow("osmium_ingot|Input waits","minecraft:redstone|Check Feed","basic_circuit|Clear Output");
    }
}
