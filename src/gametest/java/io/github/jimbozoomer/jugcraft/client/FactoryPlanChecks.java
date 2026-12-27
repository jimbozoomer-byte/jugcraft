package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.FactoryNetwork;
import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import java.util.List;
import net.minecraft.resources.Identifier;

/** A small synthetic recipe graph. Real recipes and menus run separately in FactoryClientTests. */
public final class FactoryPlanChecks {
    private static Part item(String id,int amount) {
        return new Part(Role.ITEM,List.of(Identifier.withDefaultNamespace(id)),amount,1,-1,false);
    }
    private static Job job(String id,List<Part> inputs,Part out) {
        return new Job(Jugcraft.id("metal_press"),Jugcraft.id(id),inputs,List.of(out),20,5,1,0,0);
    }
    private static FactoryPlan.Step run(String station,Work mode,int ticks,long draw,int runs) {
        return new FactoryPlan.Step(new Job(Jugcraft.id(station),Jugcraft.id("sample"),List.of(),List.of(),
                ticks,draw,1,0,0,mode),runs);
    }

    private static void checkPower(){
        var u=FactoryPlan.Utilities.count(List.of(
                run("workshop_bench",Work.HAND,80,0,1),run("workshop_bench",Work.HEATED_HAND,400,0,2),
                run("workshop_bench",Work.HEATED_HAND,400,0,2),run("casting_basin",Work.BELLOWS,10,0,3),
                run("batch_metal_press",Work.SHAFT,30,0,4),run("electric_furnace",Work.MACHINE,60,40,2),
                run("electric_furnace",Work.MACHINE,20,80,1),run("small_ceramic_kiln",Work.FUEL,1,0,1)));
        var v=u.total();
        if(v.je()!=6400 || v.peakJe()!=80 || v.shaft()!=1920 || v.air()!=240 || v.hand()!=1680 || v.heat()!=1631
                || u.coal()!=3 || v.ticks()!=1971 || u.stations().size()!=5)throw new AssertionError("Mixed power "+u);
        try {
            FactoryPlan.Load.of(run("press",Work.SHAFT,20,0,1).job(),Long.MAX_VALUE/20);
            throw new AssertionError("Shaft overflow accepted");
        } catch(ArithmeticException expected){}
    }

    public static void verify() {
        checkPower();
        Job smelt = new Job(Jugcraft.id("energized_smelter"), Jugcraft.id("iron_from_ore"),
                List.of(item("iron_ore", 1)), List.of(item("iron_ingot", 1)), 200, 50, 1, 0, 0);
        var catalog = new FactoryBook(new FactoryNetwork.Index(List.of(smelt), false));
        if (!catalog.search(new FactoryBook.Filter(null, null, false, "electric furnace")).equals(List.of(smelt)))
            throw new AssertionError("A familiar name should find the active smelter");
        Part stock=item("iron_ingot",1), feed=item("iron_nugget",2);
        Part water=new Part(Role.RETAINED,List.of(Identifier.withDefaultNamespace("water")),250,1,0,false);
        Part tool=new Part(Role.TOOL,List.of(Identifier.withDefaultNamespace("bucket")),1,1,-1,false);
        Job finish=job("finish",List.of(feed,water,tool),item("iron_block",1));
        Job make=job("make",List.of(stock),item("iron_nugget",3));
        Job cycle=job("cycle",List.of(feed),stock);
        Job chance=job("chance",List.of(stock),new Part(Role.ITEM,feed.choices(),5,.5f,-1,false));
        var book=new FactoryBook(new FactoryNetwork.Index(List.of(finish,make,cycle,chance),false));
        var p=new FactoryPlan(book,finish,4);
        var row=p.bill().rows().getFirst();
        var options=p.sources(row);
        if(options.size()!=1 || !options.getFirst().job().equals(make))throw new AssertionError("Budget only certain supply");
        p.choose(row,options.getFirst());
        var b=p.bill();
        if(b.energy()!=700 || b.ticks()!=140 || b.rows().getFirst().spare()!=1 || b.order().getFirst().runs()!=3 ||
                b.rows().get(1).amount()!=3 || b.rows().get(2).amount()!=250 || b.rows().get(3).amount()!=1)
            throw new AssertionError("Batch rounding, travel order, tool or retained stock");
        var child=b.rows().get(1);
        p.choose(child,p.sources(child).getFirst());
        if(!p.sources(p.bill().rows().get(2)).isEmpty())throw new AssertionError("Recurring job");
        p.choose(p.bill().rows().getFirst(),null);
        if(p.bill().order().size()!=1 || p.bill().supplies().size()!=3)throw new AssertionError("Old branch still counted");
        sharedStock();
        alternatives();
    }

    private static void sharedStock() {
        var ore=item("raw_iron",1);
        var plate=item("iron_ingot",3);
        var chip=item("iron_nugget",2);
        var chance=new Part(Role.ITEM,item("gold_ingot",1).choices(),2,.25f,-1,false);
        var press=new Job(Jugcraft.id("metal_press"),Jugcraft.id("salvage"),List.of(ore),List.of(plate,chip,chance),20,5,1,0,0);
        var book=new FactoryBook(new FactoryNetwork.Index(List.of(press),false));
        var p=new FactoryPlan(book,new FactoryPlan.Order("Shed",List.of(new FactoryPlan.Goal(plate,5),
                new FactoryPlan.Goal(chip,3),new FactoryPlan.Goal(plate,2),new FactoryPlan.Goal(chance,1))));
        var r=p.bill().rows().getFirst();
        p.choose(r,p.sources(r).getFirst());
        var b=p.bill();
        if(b.order().size()!=1 || b.rows().get(2).reused()!=3 || b.rows().get(3).reused()!=1 ||
                b.rows().get(4).reused()!=0 || b.surplus().size()!=1)throw new AssertionError("Only earlier certain surplus");
        p.earlier(b.rows().get(2));
        b=p.bill();
        if(b.rows().getFirst().reused()!=0 || !b.surplus().containsValue(4L))throw new AssertionError("No borrowing from the future");
        var either=new Part(Role.ITEM,List.of(chip.choices().getFirst(),plate.choices().getFirst()),1,1,-1,false);
        var alt=new FactoryPlan(book,new FactoryPlan.Order("Choices",List.of(new FactoryPlan.Goal(plate,3),new FactoryPlan.Goal(either,2))));
        var head=alt.bill().rows().getFirst();
        alt.choose(head,alt.sources(head).getFirst());
        if(alt.bill().rows().getLast().reused()!=0)throw new AssertionError("Never assume which variant the builder wants");
        alt.assign(alt.bill().rows().getLast(),chip.choices().getFirst(),0,0,true);
        if(alt.bill().rows().getLast().reused()!=2)throw new AssertionError("Use exact earlier product without stock");
        var last=b.rows().get(3);
        var id=plate.choices().getFirst();
        p.assign(last,id,3,2);
        var prior=p.bill();
        try {
            p.assign(prior.rows().get(1),id,3,2);
            throw new AssertionError("Counted same store twice");
        } catch(IllegalArgumentException expected) {
            if(p.bill()!=prior)throw new AssertionError("Rejected edit changed bill");
        }
        p.assign(prior.rows().get(1),id,4,2);
        b=p.bill();
        if(b.order().getFirst().runs()!=1 || b.energy()!=100 || !b.used().containsValue(4L))throw new AssertionError("Reduce before rounding");
        p.assign(b.rows().get(1),id,7,5);
        if(!p.bill().order().isEmpty() || p.bill().energy()!=0 || !p.bill().surplus().isEmpty())throw new AssertionError("Covered branch still ran");
        p.assign(p.bill().rows().get(1),id,7,0);
        if(p.bill().order().getFirst().runs()!=2)throw new AssertionError("Release restores source");
    }

    private static void alternatives() {
        var iron=item("iron_ingot",1);
        var gold=item("gold_ingot",1);
        var id=gold.choices().getFirst();
        var either=new Part(Role.ITEM,List.of(iron.choices().getFirst(),id),1,1,-1,false);
        var fluid=new Part(Role.FLUID,List.of(id),1,1,0,false);
        var book=new FactoryBook(new FactoryNetwork.Index(List.of(),false));
        var p=new FactoryPlan(book,new FactoryPlan.Order("Mix",List.of(new FactoryPlan.Goal(either,8),new FactoryPlan.Goal(fluid,20))));
        p.assign(p.bill().rows().getFirst(),id,10,4);
        p.assign(p.bill().rows().getLast(),id,20,20);
        var b=p.bill();
        if(b.used().size()!=2 || b.supplies().size()!=1 || !b.supplies().keySet().iterator().next().choices().equals(List.of(id)))
            throw new AssertionError("Keep item and fluid separate. Finish a partly covered stack with the selected material.");
    }
}
