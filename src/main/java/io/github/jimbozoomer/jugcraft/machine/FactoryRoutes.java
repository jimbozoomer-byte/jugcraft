package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.FluidRecipe;
import io.github.jimbozoomer.jugcraft.juganism.CombiningRecipe;
import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import io.github.jimbozoomer.jugcraft.workshop.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Read-only projection of this server's recipe manager. No process simulation or inventory access.
 * Keep item and fluid keys distinct, including fluids with an item of the same name.
 * Display base costs per lane. Installed cards and optional boosts belong to the live machine panel.
 */
public final class FactoryRoutes {
    private FactoryRoutes() {}
    public enum Role { ITEM, FLUID, TOOL, RETAINED }
    public record Part(Role role, List<Identifier> choices, int amount, float chance, int tank, boolean more) {
        public boolean fluid() { return role==Role.FLUID || role==Role.RETAINED; }
    }
    // Ordinals travel in the factory index. Append new work modes.
    public enum Work {
        MACHINE, HAND, FUEL, BELLOWS, PASSIVE, SHAFT, HEATED_HAND;

        public boolean burnsFuel(){return this==FUEL || this==BELLOWS || this==HEATED_HAND;}
        public boolean needsHands(){return this==HAND || this==HEATED_HAND;}
        public int shaftRate(){return this==SHAFT?BatchPressEntity.COST:0;}
        public int optionalAirRate(){return this==BELLOWS?BellowsBlockEntity.COST:0;}
    }
    public record Job(Identifier station, Identifier recipe, List<Part> in, List<Part> out,
                      int ticks, long draw, int lanes, int heat, int blade, Work work) {
        public Job(Identifier station, Identifier recipe, List<Part> in, List<Part> out,
                   int ticks, long draw, int lanes, int heat, int blade) {
            this(station,recipe,in,out,ticks,draw,lanes,heat,blade,Work.MACHINE);
        }
    }
    public static final int MAX_ALTERNATIVES=128;

    private static Part ingredient(Ingredient i, int count, Role role) {
        var choices=i.items().limit(MAX_ALTERNATIVES+1L).map(h->BuiltInRegistries.ITEM.getKey(h.value())).toList();
        boolean more=choices.size()>MAX_ALTERNATIVES;
        return new Part(role,more?choices.subList(0,MAX_ALTERNATIVES):choices,count,1,-1,more);
    }

    private static Part product(ItemStack stack, float chance) {
        return new Part(Role.ITEM,List.of(BuiltInRegistries.ITEM.getKey(stack.getItem())),stack.getCount(),chance,-1,false);
    }

    private static Part fluid(Fluid fluid,int amount,int tank,boolean retained) {
        return new Part(retained?Role.RETAINED:Role.FLUID,List.of(BuiltInRegistries.FLUID.getKey(fluid)),amount,1,tank,false);
    }

    public static Identifier station(MachineKind kind) {
        return BuiltInRegistries.BLOCK.getKey(JugcraftMachines.MACHINES.get(kind));
    }

    public static Identifier station(MachineForm form) {
        for(var b:BuiltInRegistries.BLOCK)
            if(b instanceof FormMachineBlock f && f.form()==form)return BuiltInRegistries.BLOCK.getKey(b);
        return form.id();
    }

    private static void liquid(List<Job> rows,Identifier id,FluidRecipe r,Map<MachineForm,Identifier> forms) {
        var in=new ArrayList<Part>();
        for(var i:r.items())in.add(ingredient(i.ingredient(),i.count(),Role.ITEM));
        for(int i=0;i<r.fluids().size();i++) {
            var f=r.fluids().get(i);
            in.add(fluid(f.fluid(),f.amount(),i,f.retained()));
        }
        r.tool().ifPresent(tool->in.add(ingredient(tool,1,Role.TOOL)));
        var out=new ArrayList<Part>();
        for(int i=0;i<r.results().size();i++)out.add(product(r.results().get(i).create(),r.resultChance(i)));
        for(int i=0;i<r.fluidResults().size();i++) {
            var f=r.fluidResults().get(i);
            out.add(fluid(f.fluid(),f.amount(),r.resultTank(i),false));
        }
        if(r.legacy()) rows.add(new Job(station(r.machine()),id,in,out,r.time(),r.machine().usePerTick,1,0,0));
        for(var e:forms.entrySet()) {
            var form=e.getKey();
            if(!form.offers(r))continue;
            var profile=form.profile();
            long rate=profile.lanePerTick(r.energyPerTick()>0?r.energyPerTick():r.machine().usePerTick);
            rows.add(new Job(e.getValue(),id,in,out,r.time(),rate,profile.lanes(),0,0));
        }
    }

    private static Job workshop(Station station, Identifier id, List<Part> in, List<Part> out, int ticks) {
        return new Job(Jugcraft.id(station.id), id, List.copyOf(in), List.copyOf(out), ticks, station.usage(), 1, 0, 0);
    }

    private static void workshop(List<Job> rows, Identifier id,
                                 io.github.jimbozoomer.jugcraft.juganism.WorkshopRecipe r) {
        var station = r.station();
        var input = ingredient(r.input(), r.count, Role.ITEM);
        var out = new ArrayList<Part>();
        out.add(product(r.output().create(), r.chance));
        r.secondary.filter(b -> b.enabled() && b.chance() > 0)
                .ifPresent(b -> out.add(product(b.result().create(), b.chance())));
        if (r.material == Infusion.NONE) {
            rows.add(workshop(station, id, List.of(input), out, r.ticks));
            return;
        }
        // Each row pays for the whole batch by one route. Do not charge both dust and gas,
        // round a stored balance per operation, or suggest a pipe for solid-only osmium.
        if (!r.material.fuels.isEmpty() && station.acceptsFeed(new ItemStack(r.material.fuels.getFirst().item()))
                && (r.units % r.material.fuels.getFirst().units() == 0 || r.material == Infusion.OSMIUM)) {
            var feed = ingredient(r.feedExample(), r.feedCount(), Role.ITEM);
            rows.add(workshop(station, id, List.of(input, feed), out, r.ticks));
        }
        if (r.material != Infusion.OSMIUM) {
            var gas = fluid(r.material.pipeFluid(), r.units, -1, false);
            rows.add(workshop(station, id, List.of(input, gas), out, r.ticks));
        }
    }

    public static List<Job> collect(MinecraftServer server) {
        var multi=new IdentityHashMap<RecipeType<?>,MachineKind>();
        for(var k:MachineKind.values())if(MachineRecipeTypes.multi(k)!=null)multi.put(MachineRecipeTypes.multi(k),k);
        var forms=new IdentityHashMap<MachineForm,Identifier>();
        for(var b:BuiltInRegistries.BLOCK)
            if(b instanceof FormMachineBlock f)forms.put(f.form(),BuiltInRegistries.BLOCK.getKey(b));
        var rows=new ArrayList<Job>();
        for(var holder:server.getRecipeManager().getRecipes()) {
            var id=holder.id().identifier();
            var recipe=holder.value();
            if (recipe instanceof io.github.jimbozoomer.jugcraft.juganism.WorkshopRecipe r) {
                workshop(rows, id, r);
            } else if (recipe instanceof CombiningRecipe r) {
                var in = new ArrayList<Part>();
                in.add(ingredient(r.main(), r.count(), Role.ITEM));
                in.add(ingredient(r.extra().ingredient(), r.extra().count(),
                        r.station() == Station.STAMPER ? Role.TOOL : Role.ITEM));
                r.third().ifPresent(p -> in.add(ingredient(p.ingredient(), p.count(), Role.ITEM)));
                rows.add(workshop(r.station(), id, in, List.of(product(r.result().create(), 1)), r.ticks()));
            } else if(recipe instanceof WorkshopRecipe r) {
                var in=new ArrayList<Part>();
                for(var part:r.parts())in.add(ingredient(part.ingredient(),part.count(),Role.ITEM));
                if(!r.toolStack().isEmpty())in.add(ingredient(Ingredient.of(r.toolStack().getItem()),1,Role.TOOL));
                var fittings=new ArrayList<String>();
                if(r.station()==CastingBasin.STATION)fittings.addAll(List.of("fired_fireclay_lining","bulk_steel_foundry"));
                if(r.station()==2){
                    fittings.addAll(List.of("basic_ceramic_lining","ceramic_crucible"));
                    if(r.highHeat())fittings.add("crucible_heat_insert");
                }
                if(r.highHeat())fittings.add("crucible_bellows");
                for(String fitting:fittings)
                    in.add(new Part(Role.TOOL,List.of(io.github.jimbozoomer.jugcraft.Jugcraft.id(fitting)),1,1f,-1,false));
                Work work;
                if(r.station()==BatchPress.STATION)work=Work.SHAFT;
                else if(r.highHeat())work=Work.BELLOWS;
                else if(r.station()==0)work=r.heated()?Work.HEATED_HAND:Work.HAND;
                else work=r.heated()?Work.FUEL:Work.PASSIVE;
                rows.add(new Job(BuiltInRegistries.BLOCK.getKey(JugcraftWorkshop.BLOCKS[r.station()]),id,in,
                        List.of(product(r.result().create(),1)),r.time(),0,1,0,0,work));
            } else if(recipe instanceof MachineRecipe r) {
                var k=r.machine();
                var in=new ArrayList<Part>();
                in.add(ingredient(r.input(),r.inputCount(),Role.ITEM));
                if(k==MachineKind.HYDROPONIC_BAY)in.add(fluid(k.tankFluid(),MachineKind.HYDROPONIC_SOLUTION_PER_HARVEST,0,false));
                if(k==MachineKind.ORE_WASHER)in.add(fluid(Fluids.WATER,MachineKind.WASHER_WATER_PER_OPERATION,0,false));
                var out=new ArrayList<Part>();
                out.add(product(r.output().create(),1));
                for(var extra:r.byproducts())if(extra.enabled())out.add(product(extra.result().create(),extra.chance()));
                rows.add(new Job(station(k),id,in,out,r.time(),k.usePerTick,1,r.minimumHeat(),r.bladeHardness()));
            } else if(recipe instanceof MultiMachineRecipe r && multi.get(r.getType()) instanceof MachineKind k) {
                var in=new ArrayList<>(r.parts().stream().map(i->ingredient(i.ingredient(),i.count(),Role.ITEM)).toList());
                if(k==MachineKind.HYDROPONIC_BAY)in.add(fluid(k.tankFluid(),MachineKind.HYDROPONIC_SOLUTION_PER_HARVEST,0,false));
                rows.add(new Job(station(k),id,in,List.of(product(r.output().create(),1)),r.time(),k.usePerTick,1,0,0));
            } else if(recipe instanceof FluidRecipe r) {
                liquid(rows,id,r,forms);
            } else if(recipe instanceof SmeltingRecipe r) {
                var first = r.input().items().findFirst();
                if (first.isEmpty() || Station.SMELTER.block == null) continue;
                var stack = r.assemble(new SingleRecipeInput(new ItemStack(first.get().value())));
                if (!stack.isEmpty()) rows.add(workshop(Station.SMELTER, id,
                        List.of(ingredient(r.input(), 1, Role.ITEM)), List.of(product(stack, 1)),
                        WorkshopEntity.SMELTING_TICKS));
            }
        }
        rows.removeIf(j->j.in().stream().anyMatch(p->p.choices().isEmpty()) || j.out().isEmpty());
        rows.sort(Comparator.comparing(Job::station).thenComparing(Job::recipe));
        return List.copyOf(rows);
    }
}
