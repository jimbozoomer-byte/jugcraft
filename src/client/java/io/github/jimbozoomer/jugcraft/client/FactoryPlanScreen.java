package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.FactoryPlan.*;
import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Session-local worksheet. Choosing a source edits a single branch and never sends a machine command. */
public final class FactoryPlanScreen extends FactoryPage {
    private enum Tab { ROUTE, STOCK, ORDER, BALANCE }
    private final FactoryScreen parent;
    private final FactoryPlan plan;
    private final FactoryBook book;
    private Tab tab=Tab.ROUTE;
    private int split,capacity,first,choices,selected;
    private int leftSize,rightSize;
    private String note="";
    private boolean removing;
    private List<FactoryBook.Key> balance=List.of();

    FactoryPlanScreen(FactoryScreen parent,FactoryPlan plan) {
        super(Component.literal("Supply plan"));
        this.parent=parent;
        this.plan=plan;
        this.book=plan.book;
    }

    @Override public void onClose() { if(plan.order!=null)parent.onClose();else minecraft.gui.setScreen(parent); }
    @Override public void tick() { parent.tick(); }

    private static String n(long v) { return String.format(Locale.ROOT,"%,d",v); }
    private String station(Job job) { return book.machine(job.station()).name(); }
    private static String amount(long n,Role role) {
        return n(n)+(role==Role.FLUID || role==Role.RETAINED?" mB ":" × ");
    }
    private static String held(Role role) {
        return switch(role) {
            case TOOL -> "Tool per step, check wear";
            case RETAINED -> "Reserve in tank";
            case FLUID -> "Feed fluid";
            case ITEM -> "Supply items";
        };
    }
    private String requested(Request r) {
        return amount(r.amount(),r.part().role())+book.names(r.exact());
    }
    private String supply(Stock s,long count) {
        return amount(count,s.role())+book.names(new Part(s.role(),s.choices(),1,1,-1,s.more()));
    }
    private String step(Step step) {
        Job job=step.job();
        return n(step.runs())+" × "+station(job)+"   ·   "+FactoryScreen.requirement(job);
    }
    private String description(Job job) {
        var line=new StringJoiner(" + ");
        for(var p:job.in())line.add(book.label(p));
        var out=new StringJoiner(" + ");
        for(var p:job.out())out.add(book.label(p)+(p.chance()<1?" ("+FactoryBook.chance(p)+")":""));
        return line+" → "+out;
    }
    private String time() {
        long t=plan.bill().ticks();
        return n(t/1200)+"m "+(t/20%60)+"s"+(t%20==0?"":" "+(t%20)+"t");
    }
    private String totals() { return n(plan.bill().energy())+" JE   ·   "+time()+" in sequence"; }
    private String heading() {
        return plan.order!=null?plan.order.title()+"   /   Missing supplies":
                n(plan.batches)+" × "+station(plan.job)+"   /   "+book.label(plan.job.out().getFirst())+" per batch";
    }
    private Part unit(FactoryBook.Key key) {return FactoryPlan.one(key,key.fluid()?Role.FLUID:Role.ITEM);}
    private String balance(FactoryBook.Key key) {
        return n(plan.bill().used().getOrDefault(key,0L))+" / "+n(plan.available(key))+ " from stores   ·   "
                +n(plan.bill().surplus().getOrDefault(key,0L))+" extra left"+(key.fluid()?"   (mB)":"");
    }
    private String credit(Request r) {
        StringJoiner parts=new StringJoiner("   ·   ");
        if(r.stored()>0)parts.add(n(r.stored())+" stored");
        if(r.reused()>0)parts.add(n(r.reused())+" reused");
        if(r.remaining()>0)parts.add(r.source()==null?"Gather "+n(r.remaining()):n(r.runs())+" × "+station(r.source().job()));
        if(r.spare()>0)parts.add("+"+n(r.spare())+" spare");
        return parts.toString();
    }
    private String copy() {
        var s=new StringBuilder("Jugcraft supply plan\n").append(heading()).append("\n").append(totals())
                .append(" at base rates. Allow extra fuel and tool wear.\n\nGather\n");
        plan.bill().supplies().forEach((k,v)->s.append(supply(k,v)).append(" (").append(held(k.role())).append(")\n"));
        s.append("\nAllocation by input\n");
        for(var r:plan.bill().rows())s.append("  ".repeat(r.path().split("/").length-2)).append(requested(r))
                .append("   ").append(credit(r)).append('\n');
        s.append("\nStores and remaining surplus\n");
        for(var key:balance)s.append(book.names(unit(key))).append("   ").append(balance(key)).append('\n');
        s.append("\nRun in order, quantities shown per batch\n");
        for(var step:plan.bill().order())s.append(step(step)).append("\n  ").append(description(step.job())).append('\n');
        return s.append("\nOnly earlier guaranteed surplus counts. Stock is a manual estimate. Nothing is reserved.").toString();
    }
    private void change(Tab to) { tab=to; first=choices=0; removing=false; note=""; rebuildWidgets(); }
    private void set(Request r,Source make) {
        if(!Objects.equals(r.source(),make) && r.source()!=null && !removing &&
                plan.bill().rows().stream().anyMatch(p->p.source()!=null && p.path().startsWith(r.path()+"/"))) {
            note="This replaces nested steps. Choose again to confirm.";
            removing=true;
            return;
        }
        try {
            plan.choose(r,make);
            note=make==null?"Gather this material.":"Added "+station(make.job())+". Choose its inputs on the left.";
            choices=0;
        } catch(ArithmeticException e) {
            note="Quantities too large. Split the line into smaller plans.";
        } catch(IllegalArgumentException e) {
            note=e.getMessage();
        }
        removing=false;
        rebuildWidgets();
    }

    @Override protected void init() {
        w=Math.min(550,width-8); h=Math.min(338,height-8);
        x=(width-w)/2; y=(height-h)/2; split=w/2;
        capacity=Math.max(1,(h-113)/28);
        var bill=plan.bill();
        var keys=new LinkedHashSet<>(plan.stores().keySet());
        keys.addAll(bill.surplus().keySet());
        balance=List.copyOf(keys);
        selected=Math.clamp(selected,0,Math.max(0,bill.rows().size()-1));
        key(7,6,42,17,"Back",this::onClose);
        key(w-65,6,58,17,"Copy list",()->{
            minecraft.keyboardHandler.setClipboard(copy());
            note="Supply list and work order copied.";
        }).tip("Copy the supplies, energy and ordered steps to your clipboard");
        for(var t:Tab.values())key(7+t.ordinal()*65,29,63,17,switch(t) {
            case ROUTE -> "Sources"; case STOCK -> "Gather"; case ORDER -> "Run order"; case BALANCE -> "Balance";
        },()->change(t)).chosen=tab==t;
        leftSize=switch(tab) {
            case ROUTE -> bill.rows().size();
            case STOCK -> bill.supplies().size();
            case ORDER -> bill.order().size();
            case BALANCE -> balance.size();
        };
        first=Math.clamp(first,0,Math.max(0,leftSize-capacity));
        rightSize=0;
        if(tab==Tab.ROUTE)routes();
        else summary();
        paging(7,tab==Tab.ROUTE?split-11:w-14,first,leftSize,false);
        if(rightSize>0)paging(split+4,w-split-11,choices,rightSize,true);
    }
    private void paging(int x,int width,int start,int size,boolean right) {
        if(size<=capacity)return;
        key(x,h-39,28,16,"<",()->scroll(right,-capacity)).active=start>0;
        key(x+width-28,h-39,28,16,">",()->scroll(right,capacity)).active=start+capacity<size;
    }
    private void scroll(boolean right,int delta) {
        if(right)choices=Math.clamp(choices+delta,0,Math.max(0,rightSize-capacity));
        else first=Math.clamp(first+delta,0,Math.max(0,leftSize-capacity));
        rebuildWidgets();
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return false;
        scroll(tab==Tab.ROUTE && mx>=x+split,dy>0?-1:1);
        return true;
    }

    void edited(Request row,String message) {
        var rows=plan.bill().rows();
        for(int i=0;i<rows.size();i++) if(rows.get(i).path().equals(row.path())) {selected=i;break;}
        if(selected<first || selected>=first+capacity)first=selected;
        note=message;
        removing=false;
        choices=0;
        rebuildWidgets();
    }
    private void routes() {
        var rows=plan.bill().rows();
        if(rows.isEmpty())return;
        for(int i=first;i<Math.min(rows.size(),first+capacity);i++) {
            var r=rows.get(i);
            int index=i;
            int inset=Math.min(30,6*(int)(r.path().chars().filter(c->c=='/').count()-1));
            String how=credit(r);
            var button=key(7+inset,68+28*(i-first),split-11-inset,27,"",()->{
                selected=index; choices=0; removing=false; note=""; rebuildWidgets();
            });
            button.label(requested(r),how,requested(r)+"\n"+how+"\n"+held(r.part().role()),book.first(r.exact()).icon(),r.source()==null?WHITE:MINT);
            button.chosen=i==selected;
        }
        Request r=rows.get(selected);
        key(split-138,49,59,16,"Earlier",()->{
            try {plan.earlier(r);edited(r,"Moved this branch before its previous neighbor.");}
            catch(IllegalArgumentException|ArithmeticException ex){note=ex.getMessage();}
        }).active=plan.canAdvance(r);
        key(split-76,49,72,16,"Use stock",()->minecraft.gui.setScreen(new FactoryStockScreen(this,plan,r)))
                .tip("Assign material you already have to the selected input. Counts stay on this worksheet.");
        var options=plan.sources(r);
        rightSize=1+options.size();
        choices=Math.clamp(choices,0,Math.max(0,rightSize-capacity));
        for(int i=choices;i<Math.min(rightSize,choices+capacity);i++) {
            var option=i==0?null:options.get(i-1);
            var button=key(split+4,68+28*(i-choices),w-split-11,27,"",()->set(r,option));
            button.chosen=Objects.equals(r.source(),option);
            if(option==null) {
                button.label("Gather this",options.isEmpty()?"No guaranteed route here":"Supply it yourself",
                        "Count this input on the supply list. Only guaranteed outputs can feed a step. Repeated jobs on a path and paths over 12 inputs deep are excluded.",
                        book.first(r.part()).icon(),SKY);
                continue;
            }
            var j=option.job();
            long runs=Math.ceilDiv(plan.previewNeed(r,option),option.yield());
            String name=runs==0?"Covered   ·   "+station(j):n(runs)+" × "+station(j);
            String feed=j.in().isEmpty()?FactoryScreen.requirement(j):book.label(j.in().getFirst());
            String tip=name+"\nUse "+book.names(FactoryPlan.one(new FactoryBook.Key(r.part().fluid(),option.product()),r.part().role()))+"\nPer batch   "+description(j)+"\n"+FactoryScreen.requirement(j)+"   ·   "+j.draw()+" JE/t\n"+j.recipe();
            button.label(name,feed,tip,book.machine(j.station()).icon(),GOLD);
        }
    }
    private void summary() {
        var entries=List.copyOf(plan.bill().supplies().entrySet());
        for(int i=first;i<Math.min(leftSize,first+capacity);i++) {
            var row=key(7,68+28*(i-first),w-14,27,"",()->{});
            if(tab==Tab.BALANCE) {
                var k=balance.get(i);
                var p=unit(k);
                String name=book.names(p),detail=balance(k);
                row.label(name,detail,name+"\n"+detail,book.first(p).icon(),MINT);
            } else if(tab==Tab.STOCK) {
                var entry=entries.get(i);
                var s=entry.getKey();
                var part=new Part(s.role(),s.choices(),1,1,-1,s.more());
                String name=supply(s,entry.getValue());
                String detail=held(s.role())+(s.choices().size()>1?"   ·   Choose among listed alternatives":"");
                row.label(name,detail,name+"\n"+detail,book.first(part).icon(),SKY);
            } else {
                var step=plan.bill().order().get(i);
                var j=step.job();
                String label=(i+1)+".   "+step(step);
                String desc=description(j);
                row.label(label,desc,label+"\nPer batch   "+desc+"\n"+FactoryScreen.hint(j),book.machine(j.station()).icon(),GOLD);
            }
            row.active=false;
        }
    }

    private void range(GuiGraphicsExtractor g,int mid,int start,int size) {
        if(size<=capacity)return;
        String line=(start+1)+"–"+Math.min(size,start+capacity)+" / "+size;
        text(g,line,x+mid-font.width(line)/2,y+h-35,DIM,100);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG); g.fill(x,y,x+w,y+2,GOLD);
        text(g,heading(),
                x+55,y+11,GOLD,w-125);
        if(w>=470)text(g,totals(),x+273,y+34,MINT,w-282);
        String tip;
        if(tab==Tab.ROUTE) {
            if(split>=220)text(g,"Inputs",x+8,y+53,SKY,split-150);
            text(g,"Source for selected input",x+split+5,y+53,GOLD,w-split-12);
            range(g,split/2,first,leftSize); range(g,split+w/4,choices,rightSize);
            tip=plan.order==null?"Earlier surplus counts automatically. Use stock assigns your own supplies.":"Snapshot after pack credit. Assign only extra stock. Reopen from your list to compare.";
        } else {
            text(g,tab==Tab.STOCK?"Still needed after assigned stores and earlier surplus":tab==Tab.BALANCE?"Used / stored and leftover production":"Run these steps in order. Amounts below each step are per batch.",
                    x+8,y+53,SKY,w-16);
            range(g,w/2,first,leftSize);
            if(leftSize==0)text(g,tab==Tab.STOCK?"Nothing left to gather.":tab==Tab.BALANCE?"No assigned stores or extra output yet.":"Choose a machine in Sources to add a step.",x+8,y+80,MINT,w-16);
            tip="One lane at base rates. Allow extra fuel and wear. Chance drops are excluded.";
        }
        text(g,note.isEmpty()?(w<470?totals():tip):note,x+8,y+h-15,note.isEmpty()?DIM:GOLD,w-16);
    }
}
