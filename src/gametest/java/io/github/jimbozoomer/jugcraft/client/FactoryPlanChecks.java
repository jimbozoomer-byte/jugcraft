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
    public static void verify() {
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
    }
}
