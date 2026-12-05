package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import java.util.*;
import net.minecraft.resources.Identifier;

/**
 * A player-selected supply tree. Only guaranteed products can pay an input. Budget each
 * branch independently so a catalyst, bonus roll or surplus on another line is never
 * silently spent. A plan describes one sequential lane per step, at the listed base rate.
 */
final class FactoryPlan {
    record Source(Job job, Identifier product, long yield) {}
    record Stock(Role role, List<Identifier> choices, boolean more) {}
    record Request(String path, Part part, long amount, Source source, long runs, long spare) {}
    record Step(Job job, long runs) {}
    record Bill(List<Request> rows, Map<Stock,Long> supplies, List<Step> order, long energy, long ticks) {}

    final FactoryBook book;
    final Job job;
    final int batches;
    private final Map<String,Source> branches=new HashMap<>();
    private Bill bill;

    FactoryPlan(FactoryBook book, Job job, int batches) {
        this.book=book;
        this.job=job;
        if(batches<1 || batches>64)throw new IllegalArgumentException("Choose 1 to 64 batches");
        this.batches=batches;
        bill=calculate();
    }

    Bill bill() { return bill; }

    private static boolean inside(String path,String prefix) {
        return path.equals(prefix) || path.startsWith(prefix+"/");
    }

    List<Source> sources(Request row) {
        if(row.path().chars().filter(c->c=='/').count()>=12)return List.of();
        Part need=row.part();
        var found=new ArrayList<Source>();
        for(Job other:book.search(new FactoryBook.Filter(null,need,true,""))) {
            if(other.equals(job) || branches.entrySet().stream().anyMatch(e->
                    !row.path().equals(e.getKey()) && inside(row.path(),e.getKey()) && other.equals(e.getValue().job())))continue;
            var totals=new LinkedHashMap<Identifier,Long>();
            for(Part out:other.out()) {
                if(out.chance()!=1 || out.fluid()!=need.fluid() || out.choices().size()!=1)continue;
                var id=out.choices().getFirst();
                if(need.choices().contains(id))totals.merge(id,(long)out.amount(),Math::addExact);
            }
            totals.forEach((id,n)->{if(n>0)found.add(new Source(other,id,n));});
        }
        return List.copyOf(found);
    }

    void choose(Request row,Source source) {
        if(!bill.rows().contains(row) || source!=null && !sources(row).contains(source))
            throw new IllegalArgumentException("That route is no longer available");
        if(Objects.equals(row.source(),source))return;
        var before=new HashMap<>(branches);
        branches.keySet().removeIf(k->inside(k,row.path()));
        if(source!=null)branches.put(row.path(),source);
        try {
            bill=calculate();
        } catch(RuntimeException ex) {
            branches.clear();
            branches.putAll(before);
            throw ex;
        }
    }

    private Bill calculate() {
        var b=new Builder();
        b.visit("",job,batches);
        return new Bill(List.copyOf(b.rows),Collections.unmodifiableMap(b.supplies),List.copyOf(b.order),b.energy,b.ticks);
    }

    private final class Builder {
        final List<Request> rows=new ArrayList<>();
        final Map<Stock,Long> supplies=new LinkedHashMap<>();
        final List<Step> order=new ArrayList<>();
        long energy,ticks;

        void visit(String path,Job operation,long runs) {
            long time=Math.multiplyExact(runs,operation.ticks());
            ticks=Math.addExact(ticks,time);
            energy=Math.addExact(energy,Math.multiplyExact(time,operation.draw()));
            for(int i=0;i<operation.in().size();i++) {
                if(rows.size()>=192)throw new IllegalArgumentException("Split this plan after 192 inputs");
                var p=operation.in().get(i);
                boolean held=p.role()==Role.TOOL || p.role()==Role.RETAINED;
                long amount=Math.multiplyExact(held?1:runs,p.amount());
                String key=path+"/"+i;
                Source make=branches.get(key);
                if(make==null) {
                    rows.add(new Request(key,p,amount,null,0,0));
                    var stock=new Stock(p.role(),p.choices().stream().sorted().toList(),p.more());
                    supplies.merge(stock,amount,Math::addExact);
                } else {
                    long count=Math.ceilDiv(amount,make.yield());
                    long spare=Math.subtractExact(Math.multiplyExact(count,make.yield()),amount);
                    rows.add(new Request(key,p,amount,make,count,spare));
                    visit(key,make.job(),count);
                }
            }
            order.add(new Step(operation,runs));
        }
    }
}
