package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan;
import io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan.Kind;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Derive the illustrations and lists together, directly from the workshop's initial plans. */
final class ConstructorGuides {
    private static final String TOOL="precision_multiblock_constructor";
    static void add(GuideAtlas atlas) {
        if(Juganism.constructor==null) return;
        var g=new PictureGuide(atlas,"tech_sections","Technology","Inside multiblocks",TOOL);
        g.step("start",TOOL,"Behind the Constructor",
                "Place the Constructor on solid ground. The plan starts behind it, level with the base. Choose a machine here to look inside its default layout.")
                .at(0,0).scene("One-block gap  ·  Tank footprint",".ttt.",".ttt.",".ttt.",".....","..c..")
                .key('c',TOOL+"|Constructor").key('t',"dynamic_tank|Tank floor")
                .flow(TOOL+"|Plan","minecraft:spyglass|Preview","minecraft:comparator|Check","basic_energy_cube|Build");
        g.step("preview","minecraft:spyglass","Read the preview","Choose Preview and close the menu. Look for obstructions. Check counts the existing parts for free.","start")
                .at(-76,0).display("One minute in the world",List.of("minecraft:blue_stained_glass|Missing",
                        "minecraft:yellow_stained_glass|Last part","minecraft:red_stained_glass|Blocked"));
        g.step("supply","basic_energy_cube","Stock the base",
                "Shift-click plain parts or feed either side. Connect power to the base. At base cost each new block takes 5,000 JE.","preview")
                .at(-154,0).scene("Load either side","hch",".e.")
                .key('c',TOOL+"|Base").key('h',"minecraft:hopper|Feed parts").key('e',"basic_energy_cube|Power")
                .jump("juganism_advanced","");
        for(Kind kind:Kind.values()) {
            var plan=new ConstructorPlan(ConstructorPlan.Config.initial(kind),Direction.SOUTH);
            int n=kind.ordinal(), lane=n%3, row=n/3;
            int x=(lane-1)*164+84, y=(row+1)*64;
            String name=kind.name().toLowerCase(Locale.ROOT);
            String via=row==0?"start":Kind.values()[n-3].name().toLowerCase(Locale.ROOT);
            String icon=switch(kind){
                case TANK -> "dynamic_tank";
                case MATRIX -> "induction_casing";
                case EVAPORATION -> "thermal_evaporation_controller";
                case BOILER -> "boiler_casing";
                case TURBINE -> "turbine_rotor";
                case FISSION -> "fission_reactor_port";
                case SPS -> "sps_casing";
                case FUSION -> "fusion_reactor_controller";
                case REFINERY -> "ore_refinery_controller";
            };
            String hint=switch(kind) {
                case TANK -> "Keep the middle empty. Turn the tank to find its valves. Use a layer view to see where the openings go.";
                case MATRIX -> "The provider sits above the storage cell. Find the two ports in the walls. Use the full shell to check the outside.";
                case EVAPORATION -> "Leave the top open. Put the controller above the base. Feed the liquid through a valve.";
                case BOILER -> "The superheating element goes below the pressure disperser. Keep the steam space above it clear.";
                case TURBINE -> "Fit two blades on each rotor. Trace the shaft up through the rotational complex to the coil and roof vents.";
                case FISSION -> "The control rod sits above the fuel assembly. Check the four port modes in the Constructor before supplying the plant.";
                case SPS -> "Look inside each port. The coils point inwards. Use the layer view to follow the ring around the open centre.";
                case FUSION -> "The controller sits at the top. Rotate the closed shell to find the focus matrix on one side.";
                case REFINERY -> "Turn to follow the refining stages along the conveyor. Check each layer for the module positions.";
            };
            var section=g.step(name,icon,kind.label,hint,via).at(x,y);
            assemble(section,plan);
            List<String> contents=new ArrayList<>();
            plan.bill.forEach((item,count)->contents.add(key(item)+"|"+count+" × "+shortName(item)));
            g.step(name+"_parts","minecraft:bundle",kind.label+" parts",
                    "This is the default plan. Select a part to find its source. Check at the machine for your settings and any blocks already in place.",name)
                    .at(x+62,y).display("Full build  ·  "+plan.bill.values().stream().mapToInt(v->v).sum()+" parts",contents);
        }
    }

    private static String key(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
    private static String shortName(Item item) {
        String title=item.getDefaultInstance().getHoverName().getString();
        String label=title.replaceFirst("^(Quantum Ore Refinery |Ore Refinery |Thermal Evaporation |Industrial Turbine |Fission Reactor |Fusion Reactor |Induction |Ultimate Induction |Turbine |Dynamic |SPS |Boiler )","");
        return label.isBlank()?title:label;
    }
    private static void assemble(PictureGuide.Step step,ConstructorPlan plan){
        int minX=Integer.MAX_VALUE,minY=minX,minZ=minX,maxX=Integer.MIN_VALUE,maxY=maxX,maxZ=maxX;
        for(var site:plan.sites) {
            var p=site.offset();
            minX=Math.min(minX,p.getX()); maxX=Math.max(maxX,p.getX());
            minY=Math.min(minY,p.getY()); maxY=Math.max(maxY,p.getY());
            minZ=Math.min(minZ,p.getZ()); maxZ=Math.max(maxZ,p.getZ());
        }
        int h=maxY-minY+1,d=maxZ-minZ+1,w=maxX-minX+1;
        char[][][] volume=new char[h][d][w];
        for(var layer:volume) for(var row:layer)Arrays.fill(row,'.');
        Map<Item,Character> symbols=new LinkedHashMap<>();
        for(var site:plan.sites){
            var p=site.offset();
            if(site.state().isAir())continue;
            Item item=site.state().getBlock().asItem();
            if(item==Items.AIR) continue;
            char code=symbols.computeIfAbsent(item,k->(char)('A'+symbols.size()));
            volume[p.getY()-minY][p.getZ()-minZ][p.getX()-minX]=code;
        }
        step.cutaway=true;
        step.caption=w+" × "+d+"  ·  "+h+" layers";
        for(var layer:volume)step.tier(Arrays.stream(layer).map(String::new).toArray(String[]::new));
        symbols.forEach((item,letter)->step.key(letter,key(item)+"|"+shortName(item)));
    }
}
