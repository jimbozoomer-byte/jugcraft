package io.github.jimbozoomer.jugcraft.guide;

import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Reproducible stock-pack starts. Recipe-derived technology steps and shipped workshop jobs
 * share a short vanilla tail. There is no discovery or reward state. */
public final class FirstBuilds {
    private FirstBuilds() {}
    public enum Path {
        POWER("Power","Your first circuit"), STEEL("Steel","First steel"),
        CABLE("Cable","Eight universal cables"), CIRCUIT("Circuits","Four basic circuits"),
        CAST("Casting","Cast a steel gear"), PRESS("Press","Press four plates");
        public final String label,title;
        Path(String label,String title){this.label=label;this.title=title;}
    }
    public record Basket(Map<String,Integer> missing, Map<String,Integer> batches, int smelts,
                         Map<String,Integer> fuel,Set<String> equipment) {}
    private record Operation(int yield,boolean heat,Map<String,Integer> inputs) {}
    private static final String MC="minecraft:";
    private static final Set<String> HOT=Set.of("tin_ingot","zinc_ingot","bronze_ingot","osmium_ingot","infused_steel");
    private static final Set<String> ROUTE=Set.of("tin_ingot","zinc_ingot","bronze_blend","bronze_ingot",
            "machine_casing","heat_generator","metallurgic_infuser","osmium_ingot","basic_circuit",
            "enriched_iron","steel_dust","infused_steel","basic_universal_cable","copper_cable","workshop_bench","workshop_hammer",
            "iron_plate","coke_oven","coke","steel_foundry","steel_ingot");
    public static final Set<String> CREDIT=Set.of("heat_generator","metallurgic_infuser","workshop_bench",
            "workshop_hammer","steel_foundry","coke_oven","small_ceramic_kiln","wire_cutters","small_crucible_furnace",
            "basic_ceramic_lining","ceramic_crucible","crucible_heat_insert","crucible_bellows","soldering_tool",
            "casting_basin","fired_fireclay_lining","steel_gear_mould","bulk_steel_foundry","batch_metal_press",
            "iron_shaft","hand_crank","plate_die","minecraft:furnace");
    public static String key(String id) { return id.contains(":")?id:"jugcraft:"+id; }
    public static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(key(id))); }
    private static String shortId(Identifier id) { return id.getNamespace().equals("jugcraft")?id.getPath():id.toString(); }

    private static Map<String,Operation> recipes() {
        var out=new LinkedHashMap<String,Operation>();
        var route=Objects.requireNonNull(ProgressionRoutes.byId("technology"));
        for(var s:route.steps())if(ROUTE.contains(s.id())) {
            Map<String,Integer> inputs=new LinkedHashMap<>();
            for(var p:s.inputs())inputs.merge(shortId(p.item()),p.count(),Integer::sum);
            // Both routes produce steel. Keep the foundry operation for the unpowered paths.
            out.put(s.id(),new Operation(s.outputs().getFirst().count(),HOT.contains(s.id()),inputs));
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
        out.put("lead_ingot",new Operation(1,true,Map.of("raw_lead",1)));
        out.put(MC+"piston",new Operation(1,false,Map.of(MC+"oak_planks",3,MC+"cobblestone",4,MC+"iron_ingot",1,MC+"redstone",1)));
        return Map.copyOf(out);
    }
    private static final class Data { static final Map<String,Operation> OPS=recipes();
        static final Map<String,StockRecipes.Job> PARTS=StockRecipes.parts();
    }
    public static Set<String> tracked() {
        Set<String> ids=new HashSet<>(Data.OPS.keySet());
        ids.remove("infused_steel");
        for(var op:Data.OPS.values())ids.addAll(op.inputs.keySet());
        ids.addAll(CREDIT);
        ids.addAll(Data.PARTS.keySet());
        for(var job:Data.PARTS.values())ids.addAll(job.inputs().keySet());
        for(var job:List.of(StockRecipes.CABLE,StockRecipes.BOARD,StockRecipes.GEAR,StockRecipes.PLATE))
            ids.addAll(job.inputs().keySet());
        ids.add(MC+"coal");
        return ids;
    }

    private static final class Order {
        final Map<String,Integer> stock,missing=new TreeMap<>(),batches=new LinkedHashMap<>(),heat=new TreeMap<>();
        final Set<String> equipment=new LinkedHashSet<>();
        final boolean bulk,compact;
        boolean furnace;
        int smelts,finalSmelts,infusions;

        Order(Map<String,Integer> stock,Set<String> installed,boolean compact) {
            this.compact=compact;
            this.stock=new HashMap<>(stock);
            for(String id:installed)if(CREDIT.contains(id))this.stock.merge(id,1,Integer::sum);
            bulk=this.stock.getOrDefault("bulk_steel_foundry",0)>0;
            furnace=this.stock.getOrDefault(MC+"furnace",0)>0;
        }

        // Reserve reusable tools once. The ordinary foundry can finish every heat before
        // being picked up and incorporated into the bulk upgrade.
        void use(String id) { if(equipment.add(id))need(id,1); }
        void steel(int heats) {
            use(bulk?"bulk_steel_foundry":"steel_foundry");
            for(var input:Data.OPS.get("steel_ingot").inputs.entrySet())need(input.getKey(),heats*input.getValue());
        }
        void run(StockRecipes.Job job,int n) {
            for(String id:job.equipment())use(id);
            if(job.ticks()>0)heat.merge(job.equipment().getFirst(),n*job.ticks(),Integer::sum);
            for(var input:job.inputs().entrySet()) {
                if(input.getKey().equals("steel_foundry") && job.product().equals("bulk_steel_foundry"))use("steel_foundry");
                else need(input.getKey(),n*input.getValue());
            }
            batches.merge(job.product(),n,Integer::sum);
        }
        void need(String id,int count) {
            int used=Math.min(stock.getOrDefault(id,0),count);
            stock.merge(id,-used,Integer::sum);
            count-=used;
            if(count==0)return;
            var job=Data.PARTS.get(id);
            if(job!=null) {
                int n=Math.ceilDiv(count,job.yield());
                run(job,n);
                stock.merge(id,n*job.yield()-count,Integer::sum);
                return;
            }
            boolean smeltSteel=compact && id.equals("steel_ingot");
            Operation op=Data.OPS.get(smeltSteel?"infused_steel":id);
            if(op==null) {
                missing.merge(id,count,Integer::sum);
                return;
            }
            int n=Math.ceilDiv(count,op.yield);
            stock.merge(id,n*op.yield-count,Integer::sum);
            if(op.heat)smelts+=n;
            if(smeltSteel)finalSmelts+=n;
            if(compact && (id.equals("basic_circuit") || id.equals("enriched_iron") || id.equals("steel_dust"))) {
                use("heat_generator");
                use("metallurgic_infuser");
                infusions+=n;
            }
            if(id.equals(MC+"furnace"))furnace=true;
            if(id.equals("iron_plate")) {use("workshop_bench");use("workshop_hammer");}
            if(id.equals("coke"))use("coke_oven");
            if(!compact && id.equals("steel_ingot"))steel(n);
            else for(var input:op.inputs.entrySet())need(input.getKey(),n*input.getValue());
            batches.merge(id,n,Integer::sum);
        }
        Basket finish() {
            // Use a furnace before consuming it in a machine. If trades removed all
            // furnace crafts, still budget one when there is raw ore or clay to fire.
            // Smelting steel dust happens after the three furnace ingredients have been consumed.
            if(finalSmelts>0 || (smelts>0 && !furnace))use(MC+"furnace");
            if(smelts>0)heat.put(MC+"furnace",Math.ceilDiv(smelts-finalSmelts,8)*1600 + finalSmelts*200);
            heat.replaceAll((station,ticks)->Math.ceilDiv(ticks,1600));
            // Stock workshop jobs cost 10,000 JE. One ordinary coal supplies 16,000 JE.
            if(infusions>0)heat.put("heat_generator",Math.ceilDiv(infusions*10_000,16_000));
            for(int coal:heat.values())need(MC+"coal",coal);
            return new Basket(Collections.unmodifiableMap(missing),Collections.unmodifiableMap(batches),smelts,
                    Collections.unmodifiableMap(heat),Collections.unmodifiableSet(equipment));
        }
    }

    public static Basket price(Path path,Map<String,Integer> stock,Set<String> installed) {
        return price(path,stock,installed,false);
    }

    public static Basket price(Path path,Map<String,Integer> stock,Set<String> installed,boolean unpowered) {
        boolean compact=path==Path.POWER || (!unpowered && path!=Path.CAST && path!=Path.PRESS);
        Order o=new Order(stock,installed,compact);
        // Demonstrate a fresh batch, crediting components but never the finished product.
        if(compact) {
            String target=switch(path) {
                case POWER,CIRCUIT -> "basic_circuit";
                case STEEL -> "steel_ingot";
                case CABLE -> "basic_universal_cable";
                default -> throw new IllegalArgumentException(path.name());
            };
            o.stock.remove(target);
            o.need(target,path==Path.CIRCUIT?4:1);
        } else switch(path) {
            case STEEL -> {o.steel(1);o.batches.merge("steel_ingot",1,Integer::sum);}
            case CABLE -> o.run(StockRecipes.CABLE,1);
            case CIRCUIT -> o.run(StockRecipes.BOARD,1);
            case CAST -> o.run(StockRecipes.GEAR,1);
            case PRESS -> o.run(StockRecipes.PLATE,1);
            case POWER -> throw new IllegalArgumentException(path.name());
        }
        return o.finish();
    }
}
