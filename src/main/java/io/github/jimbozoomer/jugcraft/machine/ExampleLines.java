package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import io.github.jimbozoomer.jugcraft.kinetic.JugcraftKinetics;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import static net.minecraft.core.Direction.*;

/** The diagrams and integration tests use the same parts. Coordinates start at the first numbered
 * position. Each turn rotates offsets and working faces together about the first block. */
public final class ExampleLines {
    private ExampleLines() {}
    public record Part(BlockPos offset,Block block,Direction facing,String setup) {
        public BlockPos at(BlockPos base,Rotation turn) { return base.offset(offset.rotate(turn)); }
        public Direction front(Rotation turn) { return facing==null?null:turn.rotate(facing); }
        public boolean shaft() { return block==JugcraftKinetics.IRON_SHAFT; }
        public BlockState state(Rotation turn) {
            var s=block.defaultBlockState();
            if (facing==null) return s;
            return shaft()?s.setValue(RotatedPillarBlock.AXIS,front(turn).getAxis())
                    :s.setValue(HorizontalDirectionalBlock.FACING,front(turn));
        }
        public boolean matches(BlockState s,Rotation turn) {
            if (!s.is(block)) return false;
            if (block==Blocks.WATER) return s.getFluidState().isSource();
            return facing==null || (shaft()?s.getValue(RotatedPillarBlock.AXIS)==front(turn).getAxis()
                    :s.getValue(HorizontalDirectionalBlock.FACING)==front(turn));
        }
    }
    public record Line(String name,String start,String check,List<Part> parts) {}
    private static Part p(int x,int y,int z,Object id,Direction face,String hint) {
        Block b=id instanceof Block block?block:id instanceof MachineKind k?JugcraftMachines.MACHINES.get(k):IndustrialHeat.BLOCKS.get((String)id);
        return new Part(new BlockPos(x,y,z),java.util.Objects.requireNonNull(b),face,hint);
    }
    private static final String ROUTE="Sides > Layouts > Left to right.";
    private static final String FEED="Set Auto down. Keep redstone off.";
    private static final String SHAFT="Run the shaft straight out from the turbine into the next machine.";
    private static final String CELL="Send from the front. Other faces take charge. Start at zero reserve.";

    public static List<Line> all() {
        return List.of(
            new Line("Sun furnace","Leave the panel under open sky. Wait for daylight and charge the battery.",
                    "Put raw iron in the electric furnace. Look for an ingot. It can take time to save enough power.",List.of(
                p(0,0,0,MachineKind.SOLAR_PANEL,null,"Keep the column above the panel open. Daylight supplies power."),
                p(1,0,0,MachineKind.BATTERY_BOX,EAST,CELL),
                p(2,0,0,MachineKind.ELECTRIC_FURNACE,SOUTH,"Put raw iron in the input after the battery has charged."))),
            new Line("Spring tank","Start the plan in a one-block hole with solid sides. Place source water last if it could spill.",
                    "The pump draws from below. In daylight the tank should fill. A full tank eventually leaves fluid in the pump.",List.of(
                p(0,0,0,Blocks.WATER,null,"Use a bucket to put still water in a lined hole. The pump keeps the spring."),
                p(0,1,0,JugcraftFluids.ELECTRIC_PUMP,null,"Put this immediately over the source. It sends fluid up and sideways."),
                p(0,2,0,JugcraftFluids.FLUID_TANK,null,"This tank receives water directly. Leave room above the pump."),
                p(-1,1,0,MachineKind.BATTERY_BOX,EAST,CELL),
                p(-2,1,0,MachineKind.SOLAR_PANEL,null,"Keep open sky above the panel."))),
            new Line("Coal to wire","Feed coal to the heater. The hot fronts must touch. Apply Left to right to both item machines.",
                    "Put one copper ingot into the press. Expect three copper wires in the barrel. The small heat source takes time.",List.of(
                p(0,0,0,"solid_heat_generator",EAST,"Add coal. The hot front points directly into the Stirling front."),
                p(1,0,0,"stirling_generator",WEST,"Receive heat at the front. The back charges the battery."),
                p(2,0,0,MachineKind.BATTERY_BOX,EAST,CELL),
                p(3,0,0,JugcraftMachines.COPPER_CABLE,null,"Feed the press from behind."),
                p(4,0,0,JugcraftMachines.COPPER_CABLE,null,"Continue the cable behind the drawer."),
                p(3,0,1,MachineKind.METAL_PRESS,SOUTH,ROUTE+" Feed one copper ingot."),
                p(4,0,1,MachineKind.WIRE_DRAWER,SOUTH,ROUTE+" Leave the output filter clear or select copper wire."),
                p(5,0,1,Blocks.BARREL,null,"Leave room for wire. The drawer pushes directly into this barrel."))),
            new Line("Steam cascade","Set Superheated before filling the boiler. Enable Auto down on all three outlets. Supply water and coal.",
                    "The upper turbine returns ordinary steam. The lower one returns water. Keep both machines busy so neither shaft backs up.",List.of(
                p(0,0,0,JugcraftFluids.FLUID_TANK,null,"Collect the lower turbine's water. Empty the tank when full."),
                p(0,1,0,"steam_kinetic_generator",EAST,FEED+" Ordinary steam in, water out."),
                p(1,1,0,JugcraftKinetics.IRON_SHAFT,EAST,SHAFT),
                p(2,1,0,MachineKind.ELECTRIC_FURNACE,SOUTH,"Use raw iron as a load. An idle furnace can eventually fill its charge buffer."),
                p(0,2,0,"steam_kinetic_generator",EAST,FEED+" Hot steam in, ordinary steam out."),
                p(1,2,0,JugcraftKinetics.IRON_SHAFT,EAST,SHAFT),
                p(2,2,0,MachineKind.ELECTRIC_FURNACE,SOUTH,"Supply this furnace too. Each shaft needs its own load."),
                p(0,3,0,"steam_generator",WEST,"Select Superheated first. "+FEED+" Add water at the side."),
                p(-1,3,0,"solid_heat_generator",EAST,"Aim the hot front at the boiler front. Add coal after setting the grade."))));
    }
}
