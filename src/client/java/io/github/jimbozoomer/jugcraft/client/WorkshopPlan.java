package io.github.jimbozoomer.jugcraft.client;

import java.util.*;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopAliases;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.*;

/** Read-only planning from a player's synchronized recipe book. Quantities are counts of items, never stacks. */
public final class WorkshopPlan {
    private WorkshopPlan() {}
    static final int MAX_DEPTH=6, MAX_NODES=48, MAX_GOAL=4096;
    static String name(Item item) { return item.getDefaultInstance().getHoverName().getString(); }
    static String key(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    static String clean(String text) { return text.toLowerCase(Locale.ROOT).replace('_',' ').trim(); }

    // Existing machines and their reversible housing variants can still appear in learned recipes.
    private static boolean legacy(Item item) {
        var id=BuiltInRegistries.ITEM.getKey(item);
        if(id==null || !id.getNamespace().equals(Jugcraft.MOD_ID))return false;
        return switch(id.getPath()) {
            case "coal_generator", "electric_furnace", "crusher", "circuit_assembler", "bio_generator",
                 "gas_burning_generator", "chemical_infuser", "chemical_oxidizer", "jimta_generator",
                 "jimta_macerator", "jimta_electric_furnace", "jimta_induction_furnace" -> true;
            default -> false;
        };
    }
    private static final Comparator<Item> CHOICE_ORDER=Comparator.comparing(WorkshopPlan::legacy).thenComparing(WorkshopPlan::key);

    record Choice(List<Item> items) {
        boolean accepts(Item i) { return items.contains(i); }
        Item icon() { return items.getFirst(); }
        String label() { return name(icon())+(items.size()>1?" or "+(items.size()-1)+" more":""); }
        String detail() {
            String names=String.join(", ",items.stream().limit(9).map(WorkshopPlan::name).toList());
            return items.size()>9?names+" and "+(items.size()-9)+" more":names;
        }
    }
    record Recipe(ItemStack result,Item station,String method,Map<Integer,Choice> grid,Map<Choice,Integer> counts,
                  boolean needsLegacy) {
        Item item() { return result.getItem(); }
        String title() { return result.getHoverName().getString(); }
        String label() { return result.getCount()+" × "+title(); }
        boolean needs(Item item) { return counts.keySet().stream().anyMatch(c->c.accepts(item)); }
    }

    static final class Catalog {
        final List<Recipe> recipes=new ArrayList<>();
        final Map<Item,List<Recipe>> outputs=new HashMap<>();
        private final Map<Item,String> words=new HashMap<>();
        private final Map<SlotDisplay,Choice> slots=new HashMap<>();
        private String terms(Item i) { return words.computeIfAbsent(i,k->clean(name(k)+" "+key(k))); }

        Catalog(LocalPlayer p) {
            var context=SlotDisplayContext.fromLevel(p.level());
            var seen=new HashSet<RecipeDisplayId>();
            for(var group:p.getRecipeBook().getCollections())for(var entry:group.getRecipes()) {
                if(!seen.add(entry.id()))continue;
                var recipe=read(entry.display(),context);
                if(recipe==null)continue;
                recipes.add(recipe);
                outputs.computeIfAbsent(recipe.item(),k->new ArrayList<>()).add(recipe);
            }
            recipes.sort(Comparator.comparing(Recipe::title,String.CASE_INSENSITIVE_ORDER).thenComparing(Recipe::method));
        }
        private Recipe read(RecipeDisplay d,ContextMap context) {
            List<SlotDisplay> slotsInGrid;
            String method;
            int width;
            if(d instanceof ShapedCraftingRecipeDisplay shaped) {
                width=shaped.width();
                slotsInGrid=shaped.ingredients();
                if(width<1||width>3||shaped.height()>3)return null;
                method="Shaped";
            } else if(d instanceof ShapelessCraftingRecipeDisplay loose) {
                width=3;
                slotsInGrid=loose.ingredients();
                method="Any order";
            } else if(d instanceof FurnaceRecipeDisplay heat) {
                width=1;
                slotsInGrid=List.of(heat.ingredient());
                method="Allow fuel";
            } else if(d instanceof StonecutterRecipeDisplay cut) {
                width=1;
                slotsInGrid=List.of(cut.input());
                method="Cut";
            } else return null;
            var result=d.result().resolveForFirstStack(context);
            var station=d.craftingStation().resolveForFirstStack(context);
            if(result.isEmpty() || station.isEmpty() || slotsInGrid.size()>9)return null;
            var grid=new LinkedHashMap<Integer,Choice>();
            var counts=new LinkedHashMap<Choice,Integer>();
            boolean needsLegacy=false;
            for(int i=0;i<slotsInGrid.size();i++) {
                var slot=slotsInGrid.get(i);
                if(slot instanceof SlotDisplay.Empty)continue;
                var choice=slots.computeIfAbsent(slot,s->new Choice(s.resolveForStacks(context).stream()
                        .filter(v->!v.isEmpty()).map(ItemStack::getItem).distinct().sorted(CHOICE_ORDER).toList()));
                if(choice.items.isEmpty())return null;
                // A mixed slot lists current alternatives first. Only a wholly retired slot needs a saved unit.
                if(legacy(choice.icon()))needsLegacy=true;
                grid.put(i/width*3+i%width,choice);
                counts.merge(choice,1,Integer::sum);
            }
            return grid.isEmpty()?null:new Recipe(result.copy(),station.getItem(),needsLegacy?"Legacy swap":method,grid,counts,needsLegacy);
        }
        List<Recipe> search(String raw,boolean uses,Item held,Choice only,Node parent) {
            String q=clean(raw);
            var tokens=q.isEmpty()?List.<String>of():Arrays.asList(q.split("\\s+"));
            boolean all=held==null && tokens.isEmpty();
            var result=new ArrayList<Recipe>();
            var exact=new ArrayList<Recipe>();
            var swaps=new ArrayList<Recipe>();
            for(var r:recipes) {
                if(only!=null && (!only.accepts(r.item()) || !parent.canAdd(r)))continue;
                if(!all) {
                    if(uses) {
                        if(held!=null?!r.needs(held):r.counts.keySet().stream().noneMatch(c->c.items.stream().anyMatch(i->matches(i,tokens,false))))continue;
                    } else if(held!=null?r.item()!=held:!matches(r.item(),tokens,true))continue;
                }
                if(r.needsLegacy())swaps.add(r);
                else if(!uses&&!q.isEmpty()&&clean(r.title()).equals(q))exact.add(r);
                else result.add(r);
            }
            exact.addAll(result);
            exact.addAll(swaps);
            return exact;
        }
        boolean canMake(Node n,Choice c) {
            for(var item:c.items)for(var r:outputs.getOrDefault(item,List.of()))if(n.canAdd(r))return true;
            return false;
        }
        private boolean matches(Item i,List<String> tokens,boolean output) {
            String s=terms(i);
            var aliases=output ? WorkshopAliases.of(BuiltInRegistries.ITEM.getKey(i)) : List.<String>of();
            for(String t:tokens) {
                if(s.contains(t))continue;
                boolean found=false;
                for(String alias:aliases)if(alias.contains(t)){found=true;break;}
                if(!found)return false;
            }
            return true;
        }
    }

    static final class Node {
        final Recipe recipe;
        final Node parent;
        final Map<Choice,Node> parts=new LinkedHashMap<>();
        Node(Recipe recipe,Node parent) { this.recipe=recipe; this.parent=parent; }
        int size() { return 1+parts.values().stream().mapToInt(Node::size).sum(); }
        boolean canAdd(Recipe r) {
            int depth=0;
            for(Node n=this;n!=null;n=n.parent) {
                if(++depth>=MAX_DEPTH || n.recipe.item()==r.item())return false;
                if(n.parent==null && n.size()>=MAX_NODES)return false;
            }
            return true;
        }
        Node add(Choice c,Recipe r) {
            if(!recipe.counts.containsKey(c)||!c.accepts(r.item())||!canAdd(r))throw new IllegalArgumentException("Invalid ingredient path");
            var child=new Node(r,this);
            parts.put(c,child);
            return child;
        }
    }

    record Line(Choice choice,long required,long covered) {
        long missing() { return required-covered; }
    }
    record Step(Node node,long target,long owned,long batches,List<Line> ingredients) {}
    record Result(Map<Node,Step> steps,List<Line> shopping) {
        Step root() { return steps.values().iterator().next(); }
    }
    private record Job(Node node,long target,long covered,long batches) {}
    private record Demand(Job job,Choice choice,long amount) {}

    // Starter lists display oak as the example for recipes accepting mixed planks.
    static long countForKit(Map<Item,Long> bag, Item item) {
        if (item != net.minecraft.world.item.Items.OAK_PLANKS) return bag.getOrDefault(item, 0L);
        return bag.entrySet().stream()
                .filter(e -> e.getKey().getDefaultInstance().is(net.minecraft.tags.ItemTags.PLANKS))
                .mapToLong(Map.Entry::getValue).sum();
    }

    static Map<Item,Long> inventory(LocalPlayer p) {
        Map<Item,Long> stock=new HashMap<>();
        for(var s:p.getInventory().getNonEquipmentItems())if(!s.isEmpty())stock.merge(s.getItem(),(long)s.getCount(),Long::sum);
        var hand=p.getOffhandItem();
        if(!hand.isEmpty())stock.merge(hand.getItem(),(long)hand.getCount(),Long::sum);
        return stock;
    }
    private static Job order(Node n,long target,long have,Map<Recipe,Long> surplus) {
        long size=n.recipe.result.getCount(),need=target-have;
        long batches=(need+size-1)/size;
        // Share a batch only with sibling orders that use this same recipe at this depth.
        // Promised output is never pack stock. Counting it deeper could feed a dependency cycle.
        if(batches*size>need)surplus.merge(n.recipe,batches*size-need,Long::sum);
        return new Job(n,target,have,batches);
    }
    static Result plan(Node root,int target,Map<Item,Long> inventory) {
        if(target<1||target>MAX_GOAL)throw new IllegalArgumentException("Quantity");
        var stock=new HashMap<>(inventory);
        long have=Math.min(target,stock.getOrDefault(root.recipe.item(),0L));
        stock.merge(root.recipe.item(),-have,Long::sum);
        var current=List.of(order(root,target,have,new HashMap<>()));
        var steps=new LinkedHashMap<Node,Step>();
        var totals=new LinkedHashMap<Choice,long[]>();
        while(!current.isEmpty()) {
            var demands=new ArrayList<Demand>();
            for(var job:current)for(var entry:job.node.recipe.counts.entrySet())
                demands.add(new Demand(job,entry.getKey(),job.batches*entry.getValue()));
            var coverage=allocate(demands,stock);
            var next=new ArrayList<Job>();
            var surplus=new HashMap<Recipe,Long>();
            for(var job:current) {
                var lines=new ArrayList<Line>();
                steps.put(job.node,new Step(job.node,job.target,job.covered,job.batches,lines));
                for(var request:demands)if(request.job==job) {
                    var c=request.choice;
                    long owned=coverage.get(request);
                    var child=job.node.parts.get(c);
                    if(child!=null) {
                        long extra=Math.min(request.amount-owned,surplus.getOrDefault(child.recipe,0L));
                        if(extra>0)surplus.merge(child.recipe,-extra,Long::sum);
                        owned+=extra;
                        next.add(order(child,request.amount,owned,surplus));
                    } else if(request.amount>0) {
                        long[] pair=totals.computeIfAbsent(c,k->new long[2]);
                        pair[0]+=request.amount;
                        pair[1]+=owned;
                    }
                    lines.add(new Line(c,request.amount,owned));
                }
            }
            current=next;
        }
        var shopping=new ArrayList<Line>();
        totals.forEach((c,pair)->shopping.add(new Line(c,pair[0],pair[1])));
        shopping.sort(Comparator.comparing((Line l)->l.missing()==0).thenComparing(l->l.choice.label()));
        return new Result(steps,shopping);
    }

    // A broad planks tag must not take the only oak plank when another slot specifically needs oak.
    // Augment paths in bulk, so a 4,096-item order costs no more iterations than a single craft.
    private static Map<Demand,Long> allocate(List<Demand> demands,Map<Item,Long> stock) {
        return allocate(demands,stock,d->d.choice.items,Demand::amount);
    }
    /** Distinct row keys let two identical offerings compete for a single stack. Consumes the
     * working copy of stock, reassigning earlier choices if a later row needs the same item. */
    static <T> Map<T,Long> allocate(List<T> demands,Map<Item,Long> stock,Function<T,List<Item>> options,ToLongFunction<T> amount) {
        var ordered=new ArrayList<>(demands);
        ordered.sort(Comparator.comparingInt(d->options.apply(d).size()));
        var assigned=new HashMap<T,Long>();
        var held=new HashMap<Item,Map<T,Long>>();
        for(var d:ordered) {
            long got=0;
            while(got<amount.applyAsLong(d)) {
                long n=reserve(d,amount.applyAsLong(d)-got,stock,held,new HashSet<>(),options);
                if(n==0)break;
                got+=n;
            }
            assigned.put(d,got);
        }
        return assigned;
    }
    private static <T> long reserve(T d,long want,Map<Item,Long> stock,Map<Item,Map<T,Long>> held,Set<Item> seen,Function<T,List<Item>> options) {
        for(var i:options.apply(d)) {
            if(!seen.add(i))continue;
            long free=stock.getOrDefault(i,0L);
            var owners=held.computeIfAbsent(i,k->new LinkedHashMap<>());
            long n=Math.min(free,want);
            if(n>0)stock.put(i,free-n);
            else for(var e:owners.entrySet()) {
                if(e.getValue()==0)continue;
                n=reserve(e.getKey(),Math.min(want,e.getValue()),stock,held,seen,options);
                if(n>0) { e.setValue(e.getValue()-n); break; }
            }
            if(n>0) { owners.merge(d,n,Long::sum); return n; }
        }
        return 0;
    }
}
