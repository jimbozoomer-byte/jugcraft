package io.github.jimbozoomer.jugcraft.guide;

import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * Two reproducible stock-pack starts. Read Jugcraft quantities from the same recipe-derived
 * steps as the technology map. The small vanilla tail chooses a single path through alternatives.
 * Server tests check both baskets against loaded recipes. There is no discovery or reward state.
 */
public final class FirstBuilds {
    private FirstBuilds() {}
    public enum Path { POWER, STEEL }
    public record Basket(Map<String,Integer> missing, Map<String,Integer> batches, int smelts) {}
    private record Operation(int yield,boolean heat,Map<String,Integer> inputs) {}
    private static final String MC="minecraft:";
    private static final Set<String> HOT=Set.of("tin_ingot","zinc_ingot","bronze_ingot");
    private static final Set<String> ROUTE=Set.of("tin_ingot","zinc_ingot","bronze_blend","bronze_ingot",
            "machine_casing","coal_generator","electric_furnace","copper_cable","workshop_bench","workshop_hammer",
            "iron_plate","coke_oven","coke","steel_foundry","steel_ingot");
    public static final Set<String> CREDIT=Set.of("coal_generator","electric_furnace","copper_cable","workshop_bench",
            "workshop_hammer","steel_foundry","coke_oven");
    public static String key(String id) { return id.contains(":")?id:"jugcraft:"+id; }
    public static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(key(id))); }
    private static String shortId(Identifier id) { return id.getNamespace().equals("jugcraft")?id.getPath():id.toString(); }

    private static Map<String,Operation> recipes() {
        var out=new LinkedHashMap<String,Operation>();
        var route=Objects.requireNonNull(ProgressionRoutes.byId("technology"));
        for(var s:route.steps())if(ROUTE.contains(s.id())) {
            Map<String,Integer> inputs=new LinkedHashMap<>();
            for(var p:s.inputs())inputs.merge(shortId(p.item()),p.count(),Integer::sum);
            out.put(shortId(s.item()),new Operation(s.outputs().getFirst().count(),HOT.contains(s.id()),inputs));
        }
        if(!out.keySet().containsAll(ROUTE))throw new IllegalStateException("First builds need the early technology steps");
        // Match the ordinary furnace route, including both firings for smooth stone.
        for(String pair:List.of("iron_ingot raw_iron","copper_ingot raw_copper","brick clay_ball","stone cobblestone","smooth_stone stone")) {
            var ids=pair.split(" ");
            out.put(MC+ids[0],new Operation(1,true,Map.of(MC+ids[1],1)));
        }
        out.put(MC+"furnace",new Operation(1,false,Map.of(MC+"cobblestone",8)));
        out.put(MC+"blast_furnace",new Operation(1,false,Map.of(MC+"furnace",1,MC+"smooth_stone",3,MC+"iron_ingot",5)));
        out.put(MC+"hopper",new Operation(1,false,Map.of(MC+"chest",1,MC+"iron_ingot",5)));
        out.put(MC+"chest",new Operation(1,false,Map.of(MC+"oak_planks",8)));
        out.put(MC+"crafting_table",new Operation(1,false,Map.of(MC+"oak_planks",4)));
        out.put(MC+"stick",new Operation(4,false,Map.of(MC+"oak_planks",2)));
        out.put(MC+"bricks",new Operation(1,false,Map.of(MC+"brick",4)));
        return Map.copyOf(out);
    }
    private static final class Data { static final Map<String,Operation> OPS=recipes(); }
    public static Set<String> tracked() {
        Set<String> ids=new HashSet<>(Data.OPS.keySet());
        for(var op:Data.OPS.values())ids.addAll(op.inputs.keySet());
        ids.add(MC+"coal");
        return ids;
    }

    private static final class Order {
        final Map<String,Integer> stock,missing=new TreeMap<>(),batches=new LinkedHashMap<>();
        int smelts;
        Order(Map<String,Integer> stock,Set<String> installed) {
            this.stock=new HashMap<>(stock);
            for(String id:installed)if(CREDIT.contains(id))this.stock.merge(id,1,Integer::sum);
        }
        void need(String id,int count) {
            int used=Math.min(stock.getOrDefault(id,0),count);
            stock.merge(id,-used,Integer::sum);
            count-=used;
            if(count==0)return;
            Operation op=Data.OPS.get(id);
            if(op==null) {
                missing.merge(id,count,Integer::sum);
                return;
            }
            int n=Math.ceilDiv(count,op.yield);
            stock.merge(id,n*op.yield-count,Integer::sum);
            batches.merge(id,n,Integer::sum);
            if(op.heat)smelts+=n;
            for(var input:op.inputs.entrySet())need(input.getKey(),n*input.getValue());
        }
    }

    public static Basket price(Path path,Map<String,Integer> stock,Set<String> installed) {
        Order o=new Order(stock,installed);
        if(path==Path.POWER) {
            o.need("coal_generator",1);
            o.need("electric_furnace",1);
            o.need("copper_cable",1);
            o.need(MC+"coal",1); // generator fuel
            o.need(MC+"raw_iron",1); // visible proof of power
        } else {
            o.need("steel_foundry",1);
            if(o.batches.containsKey("iron_plate")) {
                o.need("workshop_bench",1);
                o.need("workshop_hammer",1);
            }
            // A new demonstration heat, even if the player owns steel.
            for(var input:Data.OPS.get("steel_ingot").inputs.entrySet())o.need(input.getKey(),input.getValue());
            if(o.batches.containsKey("coke"))o.need("coke_oven",1);
        }
        // Pool fuel assuming consecutive vanilla furnace loads. Extra idle time can waste a burn.
        if(o.smelts>0)o.need(MC+"coal",Math.ceilDiv(o.smelts,8));
        return new Basket(Collections.unmodifiableMap(o.missing),Collections.unmodifiableMap(o.batches),o.smelts);
    }
}
