package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.WorkshopPlan.*;
import java.util.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.*;

/** Synthetic overlapping tags and reversible crafts that a particular server pack might not include. */
public final class BuildListAllocationChecks {
    private static Choice choice(Item... items) { return new Choice(List.of(items)); }
    private static Recipe recipe(Item item,int yield,Choice... slots) {
        Map<Choice,Integer> counts=new LinkedHashMap<>();
        for(var c:slots)counts.merge(c,1,Integer::sum);
        return new Recipe(new ItemStack(item,yield),Items.CRAFTING_TABLE,"Test",Map.of(),counts,false);
    }
    private static void expect(boolean condition,String message) {
        if(!condition)throw new AssertionError(message);
    }
    public static void verifyStations(LocalPlayer player) {
        var catalog=new Catalog(player);
        var smelters=catalog.search("electric furnace",false,null,null,null);
        expect(!smelters.isEmpty() && WorkshopPlan.key(smelters.getFirst().item()).equals("jugcraft:energized_smelter"),
                "Prefer a learned, craftable smelter over an exact-title appearance swap");
        expect(smelters.stream().anyMatch(r->r.needsLegacy() && WorkshopPlan.key(r.item()).equals("jugcraft:electric_furnace")),
                "Keep the original furnace housing recipe for saved machines");
        var uses=catalog.search("electric furnace",true,null,null,null);
        expect(uses.stream().anyMatch(r->WorkshopPlan.key(r.item()).equals("jugcraft:jimta_electric_furnace"))
                && uses.stream().noneMatch(r->r.needs(smelters.getFirst().item()))
                && catalog.search("energized smelter",true,null,null,null).stream()
                .anyMatch(r->WorkshopPlan.key(r.item()).equals("jugcraft:basic_smelting_factory")),
                "An output alias must not make an unrelated ingredient match");
        var tables=catalog.search("circuit assembler",false,null,null,null);
        var table=tables.stream().filter(r->WorkshopPlan.key(r.item()).equals("jugcraft:jimta_integration_table"))
                .findFirst().orElseThrow();
        expect(!table.needsLegacy() && table.counts().keySet().stream().anyMatch(choice->
                WorkshopPlan.key(choice.icon()).equals("jugcraft:jimta_assembly_table") &&
                choice.items().stream().anyMatch(i->WorkshopPlan.key(i).equals("jugcraft:circuit_assembler"))),
                "Show the Assembly Table first and retain the old alternative");
    }

    public static void verify() {
        var a=Items.OAK_PLANKS;
        var b=Items.BIRCH_PLANKS;
        var c=Items.SPRUCE_PLANKS;
        var mixed=new Node(recipe(Items.CRAFTING_TABLE,1,choice(a,b),choice(a,c)),null);
        var pack=Map.of(a,1L,b,1L);
        var plan=WorkshopPlan.plan(mixed,1,pack);
        expect(plan.shopping().stream().allMatch(l->l.missing()==0),"Reassign oak to the only remaining slot");
        expect(WorkshopPlan.plan(mixed,2,pack).shopping().stream().mapToLong(Line::missing).sum()==2,"Never count stock twice");

        var either=choice(a,b);
        var oak=choice(a);
        var log=choice(Items.OAK_LOG);
        var cut=recipe(a,4,log);
        var root=new Node(recipe(Items.STICK,1,either,oak),null);
        var branch=root.add(either,cut);
        root.add(oak,cut);
        var result=WorkshopPlan.plan(root,3,Map.of(Items.STICK,1L));
        expect(result.root().batches()==2 && result.shopping().getFirst().missing()==1,"Share a four-plank batch across two branches");
        expect(!branch.canAdd(root.recipe),"Reject a reversible cycle");
        expect(WorkshopPlan.plan(root,4096,Map.of()).shopping().getFirst().required()==2048,"Bulk quantity");
        expect(WorkshopPlan.plan(root,1,Map.of(Items.STICK,1L)).shopping().isEmpty(),"Target already met");

        // A spare plank promised by the left branch must never become free stock for a deeper right branch.
        var paper=choice(Items.PAPER);
        var other=new Node(recipe(Items.BOOK,1,oak,paper),null);
        other.add(oak,cut);
        other.add(paper,recipe(Items.PAPER,1,oak));
        expect(WorkshopPlan.plan(other,1,Map.of()).shopping().size()==2,"No phantom stock");
    }
}
