package io.github.jimbozoomer.jugcraft.guide;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A fixed, reproducible choice of routes for the stock pack. Read the shipped recipes once.
 * Live jobs and tag alternatives remain available in the regular recipe browser. */
final class StockRecipes {
    private StockRecipes() {}
    record Job(String product,int yield,Map<String,Integer> inputs,List<String> equipment,int ticks) {}
    private static final String WORK="starter_workshop/";
    private static final Map<String,String> TAGS=Map.of(
            "#minecraft:planks","minecraft:oak_planks","#c:ingots/iron","minecraft:iron_ingot",
            "#c:ingots/steel","steel_ingot","#c:plates/steel","steel_plate");
    private static String id(String name) {
        if(name.startsWith("#"))return Objects.requireNonNull(TAGS.get(name),name);
        return name.startsWith("jugcraft:")?name.substring(9):name;
    }
    private static Job load(String file) {
        String path="/data/jugcraft/recipe/"+file+".json";
        try(var in=new InputStreamReader(Objects.requireNonNull(StockRecipes.class.getResourceAsStream(path),path),StandardCharsets.UTF_8)) {
            var r=JsonParser.parseReader(in).getAsJsonObject();
            var result=r.getAsJsonObject("result");
            var parts=new LinkedHashMap<String,Integer>();
            var gear=new ArrayList<String>();
            if(r.has("pattern")){
                var keys=r.getAsJsonObject("key");
                for(JsonElement row:r.getAsJsonArray("pattern"))for(char ch:row.getAsString().toCharArray())
                    if(ch!=' ')parts.merge(id(keys.get(String.valueOf(ch)).getAsString()),1,Integer::sum);
            } else {
                for(JsonElement entry:r.getAsJsonArray("ingredients")) {
                    if(entry.isJsonPrimitive())parts.merge(id(entry.getAsString()),1,Integer::sum);
                    else {
                        var part=entry.getAsJsonObject();
                        parts.merge(id(part.get("ingredient").getAsString()),part.get("count").getAsInt(),Integer::sum);
                    }
                }
            }
            if(r.has("station")) {
                switch(r.get("station").getAsInt()) {
                    case 0 -> gear.add("workshop_bench");
                    case 1 -> gear.add("small_ceramic_kiln");
                    case 2 -> {
                        gear.addAll(List.of("small_crucible_furnace","basic_ceramic_lining","ceramic_crucible"));
                        if(r.has("high_heat") && r.get("high_heat").getAsBoolean())
                            gear.addAll(List.of("crucible_heat_insert","crucible_bellows"));
                    }
                    case 3 -> gear.addAll(List.of("casting_basin","fired_fireclay_lining","crucible_bellows","bulk_steel_foundry"));
                    case 4 -> gear.addAll(List.of("batch_metal_press","iron_shaft","hand_crank"));
                    default -> throw new IllegalArgumentException(path);
                }
                if(r.has("tool"))gear.add(id(r.getAsJsonObject("tool").get("id").getAsString()));
            }
            return new Job(id(result.get("id").getAsString()),result.has("count")?result.get("count").getAsInt():1,
                    Collections.unmodifiableMap(parts),List.copyOf(gear),
                    r.has("heated") && r.get("heated").getAsBoolean()?r.get("time").getAsInt():0);
        } catch(IOException e) {
            throw new IllegalStateException("Cannot read "+path,e);
        }
    }
    static final Job CABLE=load(WORK+"insulated_copper_cable");
    static final Job BOARD=load(WORK+"basic_circuit");
    static final Job GEAR=load(WORK+"casting_steel_gear");
    static final Job PLATE=load(WORK+"die_steel_plate");

    static Map<String,Job> parts() {
        var out=new LinkedHashMap<String,Job>();
        for(String name:List.of("iron_shaft","hand_crank","steel_block","steel_gear","casting_basin","bulk_steel_foundry","batch_metal_press"))
            put(out,load(name));
        for(String name:List.of("small_ceramic_kiln","unfired_insulator","fire_insulators","wire_cutters","copper_wire",
                "unfired_ceramic_lining","unfired_ceramic_crucible","fire_crucible","fire_lining","small_crucible_furnace",
                "crucible_heat_insert","crucible_bellows","silicon","solder_ingot","soldering_tool","steel_plate",
                "casting_green_fireclay_lining","casting_green_gear_mould","casting_fired_fireclay_lining",
                "casting_steel_gear_mould","die_green_plate_die","die_plate_die"))put(out,load(WORK+name));
        return Map.copyOf(out);
    }
    private static void put(Map<String,Job> out,Job job) {
        if(out.put(job.product,job)!=null)throw new IllegalStateException("Duplicate first-build choice for "+job.product);
    }
}
