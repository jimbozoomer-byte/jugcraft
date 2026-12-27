package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.juganism.WorkshopAliases;
import io.github.jimbozoomer.jugcraft.machine.FactoryNetwork;
import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import java.util.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A display index, rebuilt only on a new snapshot or language change. Stack icons are never mutated. */
final class FactoryBook {
    record Key(boolean fluid,Identifier id) {}
    record Entry(String name,ItemStack icon) {}
    record Row(Job job,String search) {}
    record Filter(Identifier station,Part material,boolean sources,String query) {
        Filter query(String text) { return new Filter(station,material,sources,text); }
    }
    final boolean partial;
    final List<Row> rows;
    private final Map<Key,Entry> names=new HashMap<>();
    private final Map<Key,Set<Job>> sources=new HashMap<>(),uses=new HashMap<>();

    FactoryBook(FactoryNetwork.Index index) {
        partial=index.partial();
        var list=new ArrayList<Row>();
        for(var j:index.jobs()) {
            var text=new StringBuilder(machine(j.station()).name()).append(' ').append(j.station()).append(' ').append(j.recipe());
            for (String alias : WorkshopAliases.of(j.station())) text.append(' ').append(alias);
            for(var p:j.in())index(uses,j,p,text);
            for(var p:j.out())index(sources,j,p,text);
            list.add(new Row(j,normalize(text.toString())));
        }
        list.sort(Comparator.comparing((Row r)->machine(r.job().station()).name(),String.CASE_INSENSITIVE_ORDER)
                .thenComparing(r->first(r.job().out().getFirst()).name(),String.CASE_INSENSITIVE_ORDER));
        rows=List.copyOf(list);
    }

    private void index(Map<Key,Set<Job>> map,Job job,Part p,StringBuilder text) {
        for(var id:p.choices()) {
            var key=new Key(p.fluid(),id);
            map.computeIfAbsent(key,k->Collections.newSetFromMap(new IdentityHashMap<>())).add(job);
            text.append(' ').append(entry(key).name()).append(' ').append(id);
        }
    }

    private Entry entry(Key k) {
        return names.computeIfAbsent(k,key->{
            if(key.fluid()) {
                var f=BuiltInRegistries.FLUID.getValue(key.id());
                var bucket=f.getBucket();
                return new Entry(FluidVariantAttributes.getName(FluidVariant.of(f)).getString(),
                        bucket==null?ItemStack.EMPTY:new ItemStack(bucket));
            }
            var stack=new ItemStack(BuiltInRegistries.ITEM.getValue(key.id()));
            return new Entry(stack.isEmpty()?key.id().getPath():stack.getHoverName().getString(),stack);
        });
    }

    Entry machine(Identifier station) { return entry(new Key(false,station)); }
    Entry first(Part p) { return entry(new Key(p.fluid(),p.choices().getFirst())); }

    private static String normalize(String s) { return s.toLowerCase(Locale.ROOT).replace('_',' '); }

    private Set<Job> linked(Part p,boolean producing) {
        var matches=Collections.newSetFromMap(new IdentityHashMap<Job,Boolean>());
        var map=producing?sources:uses;
        for(var id:p.choices())matches.addAll(map.getOrDefault(new Key(p.fluid(),id),Set.of()));
        return matches;
    }

    int count(Part p,boolean producing) { return linked(p,producing).size(); }

    List<Job> search(Filter f) {
        Set<Job> matches=f.material()==null?null:linked(f.material(),f.sources());
        String[] words=normalize(f.query()).trim().split("\\s+");
        return rows.stream().filter(r->f.station()==null || f.station().equals(r.job().station()))
                .filter(r->matches==null || matches.contains(r.job()))
                .filter(r->{for(var word:words)if(!r.search().contains(word))return false;return true;})
                .map(Row::job).toList();
    }

    // A workshop recipe can appear twice, once with a solid feed and once with a pipe.
    // Make the difference visible even on narrow rows where the second item is clipped.
    String feedLabel(Job j, boolean quantity) {
        if (j.in().isEmpty()) return "";
        Part first = j.in().getFirst();
        if (j.in().size() == 2 && switch (j.station().getPath()) {
            case "metallurgic_infuser", "purification_chamber", "chemical_injection_chamber", "osmium_compressor" -> true;
            default -> false;
        }) {
            Part feed = j.in().getLast();
            return (feed.fluid() ? "Pipe " : "Feed ") + label(feed) + " + " + label(first);
        }
        if (quantity) return label(first);
        return first(first).name() + (j.in().size() > 1 ? " +" + (j.in().size() - 1) : "");
    }

    static String amount(Part p,int batches) {
        long count=(long)p.amount()*(p.role()==Role.TOOL || p.role()==Role.RETAINED?1:batches);
        return count+(p.fluid()?" mB":" ×");
    }
    static String chance(Part p) {
        if(p.chance()>=1)return "";
        return new java.math.BigDecimal(Float.toString(p.chance())).movePointRight(2).stripTrailingZeros().toPlainString()+"%";
    }
    String label(Part p) { return label(p,1); }
    String label(Part p,int batches) {
        return amount(p,batches)+" "+first(p).name()+(p.choices().size()>1?" +"+(p.choices().size()-1):"");
    }
    String names(Part p) {
        var join=new StringJoiner(", ");
        for(var id:p.choices().stream().limit(10).toList())join.add(entry(new Key(p.fluid(),id)).name());
        return join+(p.more() || p.choices().size()>10?", …":"");
    }
}
