package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import io.github.jimbozoomer.jugcraft.client.FactoryBook.Key;
import java.util.*;
import net.minecraft.resources.Identifier;

/** Sequential worksheet. Reserve an input before descending into its producer. Only after
 * that step runs can another branch spend its guaranteed excess and co-products. Tools and
 * retained tank contents remain committed. Manual stores are separate from the guide's pack. */
final class FactoryPlan {
    record Source(Job job,Identifier product,long yield) {}
    record Stock(Role role,List<Identifier> choices,boolean more) {}
    record Goal(Part part,long amount) {
        Goal { if(amount<=0 || part.choices().isEmpty())throw new IllegalArgumentException("Empty material"); }
    }
    record Order(String title,List<Goal> goals) {
        Order { goals=List.copyOf(goals); }
    }
    record Allocation(Key key,long count) {}
    record Request(String path,Part part,long amount,Source source,long runs,long spare,
                   Key material,long stored,long reused,Map<Key,Long> earlier) {
        long remaining(){return amount-stored-reused;}
        Part exact(){return material==null?part:one(material,part.role());}
    }
    record Step(Job job,long runs) {}
    // Base work on one lane. Heat stays in the station between jobs. A manual
    // bellows stroke replaces its entire shaft cost, so never charge it as mandatory.
    record Load(long ticks,long je,long peakJe,long shaft,long air,long heat,long hand) {
        static final Load ZERO=new Load(0,0,0,0,0,0,0);
        Load plus(Load a){
            return new Load(Math.addExact(ticks,a.ticks),Math.addExact(je,a.je),Math.max(peakJe,a.peakJe),
                    Math.addExact(shaft,a.shaft),Math.addExact(air,a.air),Math.addExact(heat,a.heat),Math.addExact(hand,a.hand));
        }
        static Load of(Job j,long runs){
            long t=Math.multiplyExact(runs,j.ticks());
            return new Load(t,Math.multiplyExact(t,j.draw()),j.draw(),Math.multiplyExact(t,j.work().shaftRate()),
                    Math.multiplyExact(t,j.work().optionalAirRate()),j.work().burnsFuel()?t:0,j.work().needsHands()?t:0);
        }
        long coal(){return Math.ceilDiv(heat,1600L);}
    }
    record Utilities(Map<Identifier,Load> stations,Load total,long coal) {
        static Utilities count(List<Step> steps){
            var map=new LinkedHashMap<Identifier,Load>();
            for(var step:steps)map.merge(step.job.station(),Load.of(step.job,step.runs),Load::plus);
            Load total=Load.ZERO;
            long coal=0;
            for(var load:map.values()){
                total=total.plus(load);
                coal=Math.addExact(coal,load.coal());
            }
            return new Utilities(Collections.unmodifiableMap(map),total,coal);
        }
    }
    record Bill(List<Request> rows,Map<Stock,Long> supplies,List<Step> order,Utilities utilities,
                Map<Key,Long> surplus,Map<Key,Long> used) {
        long energy(){return utilities.total.je;}
        long ticks(){return utilities.total.ticks;}
    }

    final FactoryBook book;
    final Job job;
    final int batches;
    final Order order;
    private final Map<String,Source> branches=new HashMap<>();
    private final Map<Key,Long> stores=new LinkedHashMap<>();
    private final Map<String,Allocation> assignments=new HashMap<>();
    private final Map<String,List<Integer>> positions=new HashMap<>();
    private Bill bill;

    FactoryPlan(FactoryBook book,Job job,int batches) {
        this.book=book;
        this.job=Objects.requireNonNull(job);
        this.order=null;
        if(batches<1 || batches>64)throw new IllegalArgumentException("Choose 1 to 64 batches");
        this.batches=batches;
        bill=calculate();
    }
    FactoryPlan(FactoryBook book,Order order) {
        this.book=book; this.job=null; this.batches=0; this.order=order;
        bill=calculate();
    }
    static Part one(Key key,Role role) {return new Part(role,List.of(key.id()),1,1,-1,false);}
    Bill bill(){return bill;}
    long available(Key key){return stores.getOrDefault(key,0L);}
    long usedElsewhere(Request row,Key key) {
        return bill.used().getOrDefault(key,0L)-(key.equals(row.material())?row.stored():0);
    }
    Map<Key,Long> stores(){return Collections.unmodifiableMap(stores);}
    private static boolean inside(String path,String prefix) {
        return path.equals(prefix) || path.startsWith(prefix+"/");
    }
    private static String parent(String path) {return path.substring(0,path.lastIndexOf('/'));}
    private void current(Request r) {
        if(!bill.rows().contains(r))throw new IllegalArgumentException("That input changed. Select it again.");
    }

    List<Source> sources(Request row) {
        if(row.path().chars().filter(c->c=='/').count()>=12)return List.of();
        Part need=assignments.containsKey(row.path())?row.exact():row.part();
        var found=new ArrayList<Source>();
        for(Job other:book.search(new FactoryBook.Filter(null,need,true,""))) {
            if(other.equals(job) || branches.entrySet().stream().anyMatch(e->
                    !row.path().equals(e.getKey()) && inside(row.path(),e.getKey()) && other.equals(e.getValue().job())))continue;
            var totals=new LinkedHashMap<Identifier,Long>();
            for(Part out:other.out()) {
                if(!certain(out) || out.fluid()!=need.fluid())continue;
                var id=out.choices().getFirst();
                if(need.choices().contains(id))totals.merge(id,(long)out.amount(),Math::addExact);
            }
            totals.forEach((id,n)->{if(n>0)found.add(new Source(other,id,n));});
        }
        return List.copyOf(found);
    }
    long previewNeed(Request r,Source source) {
        return Math.max(0,r.amount()-r.stored()-r.earlier().getOrDefault(new Key(r.part().fluid(),source.product()),0L));
    }
    private static boolean certain(Part p) {
        return p.chance()==1 && !p.more() && p.choices().size()==1 && p.role()!=Role.TOOL && p.role()!=Role.RETAINED;
    }

    /** All edits are atomic, including overflow, a reactivated branch needing more stock
     * than declared, and a tree growing past the UI bound. */
    private void edit(Runnable change) {
        var b=new HashMap<>(branches);
        var a=new HashMap<>(assignments);
        var s=new LinkedHashMap<>(stores);
        var p=new HashMap<>(positions);
        try {
            change.run();
            bill=calculate();
        } catch(RuntimeException ex) {
            branches.clear();branches.putAll(b);
            assignments.clear();assignments.putAll(a);
            stores.clear();stores.putAll(s);
            positions.clear();positions.putAll(p);
            throw ex;
        }
    }
    void choose(Request row,Source source) {
        current(row);
        if(source!=null && !sources(row).contains(source))throw new IllegalArgumentException("That route is no longer available");
        if(Objects.equals(row.source(),source))return;
        edit(()->{
            branches.keySet().removeIf(k->inside(k,row.path()));
            assignments.keySet().removeIf(k->k.startsWith(row.path()+"/"));
            positions.keySet().removeIf(k->inside(k,row.path()));
            if(source!=null)branches.put(row.path(),source);
        });
    }
    boolean fixed(Request row){return assignments.containsKey(row.path());}
    void assign(Request row,Identifier id,long total,long count) {
        assign(row,id,total,count,false);
    }
    void assign(Request row,Identifier id,long total,long count,boolean exact) {
        current(row);
        if(!row.part().choices().contains(id) || count<0 || total<0 || count>total || count>row.amount())
            throw new IllegalArgumentException("Use at most the amount needed and the amount stored.");
        if((count>0 || exact) && row.source()!=null && !row.source().product().equals(id))
            throw new IllegalArgumentException("Choose Gather this before changing the material.");
        var key=new Key(row.part().fluid(),id);
        edit(()->{
            if(total==0)stores.remove(key);else stores.put(key,total);
            if(count==0 && !exact)assignments.remove(row.path());else assignments.put(row.path(),new Allocation(key,count));
        });
    }
    private List<Integer> sequence(String path,int size) {
        var known=positions.get(path);
        if(known!=null)return known;
        return java.util.stream.IntStream.range(0,size).boxed().toList();
    }
    boolean canAdvance(Request row) {
        return bill.rows().stream().takeWhile(r->!r.path().equals(row.path()))
                .anyMatch(r->parent(r.path()).equals(parent(row.path())));
    }
    void earlier(Request row) {
        current(row);
        String path=parent(row.path());
        int count=(int)bill.rows().stream().filter(r->parent(r.path()).equals(path)).count();
        var seq=new ArrayList<>(sequence(path,count));
        int i=seq.indexOf(Integer.parseInt(row.path().substring(path.length()+1)));
        if(i<1)return;
        Collections.swap(seq,i,i-1);
        edit(()->positions.put(path,List.copyOf(seq)));
    }

    private static <K> Map<K,Long> frozen(Map<K,Long> map) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }
    private Bill calculate() {
        var b=new Builder();
        if(order==null)b.visit("",job,batches);
        else b.inputs("",order.goals());
        return new Bill(List.copyOf(b.rows),frozen(b.supplies),List.copyOf(b.steps),Utilities.count(b.steps),
                frozen(b.extra),frozen(b.used));
    }
    private final class Builder {
        final List<Request> rows=new ArrayList<>();
        final Map<Stock,Long> supplies=new LinkedHashMap<>();
        final Map<Key,Long> extra=new LinkedHashMap<>(),used=new LinkedHashMap<>();
        final List<Step> steps=new ArrayList<>();

        void visit(String path,Job operation,long runs) {
            var needs=new ArrayList<Goal>();
            for(var p:operation.in()) {
                boolean held=p.role()==Role.TOOL || p.role()==Role.RETAINED;
                needs.add(new Goal(p,Math.multiplyExact(held?1:runs,p.amount())));
            }
            inputs(path,needs);
            steps.add(new Step(operation,runs));
        }
        private long take(Key key,long need) {
            long have=extra.getOrDefault(key,0L);
            long n=Math.min(have,need);
            if(n>0) {
                if(n==have)extra.remove(key);else extra.put(key,have-n);
            }
            return n;
        }
        void inputs(String path,List<Goal> needs) {
            for(int i:sequence(path,needs.size())) {
                if(rows.size()>=192)throw new IllegalArgumentException("Split this plan after 192 inputs");
                var goal=needs.get(i);
                var p=goal.part();
                long amount=goal.amount();
                String key=path+"/"+i;
                Source make=branches.get(key);
                var a=assignments.get(key);
                // Only credit an exact choice. Never mix incompatible variants in one stack.
                Key material=a!=null?a.key():make!=null?new Key(p.fluid(),make.product()):
                        p.choices().size()==1 && !p.more()?new Key(p.fluid(),p.choices().getFirst()):null;
                long stored=a==null?0:Math.min(amount,a.count());
                if(stored>0 && used.merge(material,stored,Math::addExact)>available(material))
                    throw new IllegalArgumentException("Stock already assigned. Reduce another allocation first.");
                var earlier=new LinkedHashMap<Key,Long>();
                for(var id:p.choices()) {
                    var candidate=new Key(p.fluid(),id);
                    if(extra.containsKey(candidate))earlier.put(candidate,extra.get(candidate));
                }
                long reused=material==null?0:take(material,amount-stored);
                long left=amount-stored-reused;
                long runs=make==null?0:Math.ceilDiv(left,make.yield());
                long spare=runs==0?0:Math.subtractExact(Math.multiplyExact(runs,make.yield()),left);
                var request=new Request(key,p,amount,make,runs,spare,material,stored,reused,frozen(earlier));
                rows.add(request);
                if(left==0)continue;
                if(make==null) {
                    var exact=request.exact();
                    var stock=new Stock(p.role(),exact.choices().stream().sorted().toList(),exact.more());
                    supplies.merge(stock,left,Math::addExact);
                    continue;
                }
                visit(key,make.job(),runs);
                // Never borrow from the future. Only the uncommitted part of this step's
                // guaranteed output can enter the pool, even when a recipe repeats a product.
                long reserved=left;
                for(var out:make.job().out())if(certain(out)) {
                    var id=new Key(out.fluid(),out.choices().getFirst());
                    long made=Math.multiplyExact(runs,out.amount());
                    long keep=id.equals(material)?Math.min(reserved,made):0;
                    reserved-=keep;
                    if(made>keep)extra.merge(id,made-keep,Math::addExact);
                }
                if(reserved!=0)throw new IllegalStateException("Missing guaranteed product");
            }
        }
    }
}
