package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopEngines;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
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
        private net.minecraft.world.level.block.state.properties.EnumProperty<Direction> facingProperty() {
            return block.defaultBlockState().hasProperty(DirectionalBlock.FACING)?DirectionalBlock.FACING:HorizontalDirectionalBlock.FACING;
        }
        public BlockState state(Rotation turn) {
            var s=block.defaultBlockState();
            if (facing==null) return s;
            return shaft()?s.setValue(RotatedPillarBlock.AXIS,front(turn).getAxis())
                    :s.setValue(facingProperty(),front(turn));
        }
        public boolean matches(BlockState s,Rotation turn) {
            if (!s.is(block)) return false;
            if (block==Blocks.WATER) return s.getFluidState().isSource();
            return facing==null || (shaft()?s.getValue(RotatedPillarBlock.AXIS)==front(turn).getAxis()
                    :s.getValue(facingProperty())==front(turn));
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

    private static Block mill(String key) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValueOrThrow(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                        io.github.jimbozoomer.jugcraft.Jugcraft.id("millworks_"+key)));
    }
    private static final String METER="Face the dial away from storage. Read it with an empty hand.";
    private static final String LOW="Point the top arrow away from the dial. Keep Power when low and 3 / 12.";
    public static List<Line> all() {
        return List.of(
            new Line("Sun furnace","Leave the generator under open sky. Aim the cube output at the Energized Smelter.",
                    "Feed one raw iron. One ingot takes 10,000 JE, about ten seconds in clear daylight. Rain halves solar output.",List.of(
                p(0,0,0,Juganism.solar,null,"Keep the sky clear above the Solar Generator. It supplies 50 JE/t in full daylight."),
                p(1,0,0,Juganism.CUBES.getFirst(),EAST,"Before placing the smelter, sneak and use an empty hand on the cube face that will touch it."),
                p(2,0,0,Juganism.Station.SMELTER.block,SOUTH,"Put raw iron in the left slot. Collect the ingot on the right."))),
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
                p(2,1,0,MachineKind.TREE_FARM,SOUTH,"Feed oak saplings. Clear logs and byproducts so the lower turbine can keep turning."),
                p(0,2,0,"steam_kinetic_generator",EAST,FEED+" Hot steam in, ordinary steam out."),
                p(1,2,0,JugcraftKinetics.IRON_SHAFT,EAST,SHAFT),
                p(2,2,0,MachineKind.TREE_FARM,SOUTH,"Give this farm its own supply of oak saplings. Each shaft needs a load."),
                p(0,3,0,"steam_generator",WEST,"Select Superheated first. "+FEED+" Add water at the side."),
                p(-1,3,0,"solid_heat_generator",EAST,"Aim the hot front at the boiler front. Add coal after setting the grade."))),
            new Line("Motor drive","Start with stored charge. Point the motor at the shaft. Load the farm with oak saplings.",
                    "Watch Conversion at the motor. A full stroke costs 128 JE for 96 KE. Once the load fills the motor stops spending.",List.of(
                p(0,0,0,MachineKind.BATTERY_BOX,EAST,"Start charged. "+CELL),
                p(1,0,0,JugcraftKinetics.ELECTRIC_MOTOR,EAST,"Place while looking along the line. Any face takes JE. The front alone turns a shaft."),
                p(2,0,0,JugcraftKinetics.IRON_SHAFT,EAST,"Align the shaft between the motor front and the Tree Farm."),
                p(3,0,0,MachineKind.TREE_FARM,SOUTH,"One oak sapling yields six logs. A direct cable is cheaper unless you need a shared shaft."))),
            new Line("Magnet link","Charge the first battery only. Face both batteries along the line. This demonstration spends charge to cross a shaft.",
                    "100 JE through both 95% stages gives about 90 JE before rounding. Check both Conversion panels. Use cable for a straight electrical run.",List.of(
                p(0,0,0,MachineKind.BATTERY_BOX,EAST,"Source. Start charged. "+CELL),
                p(1,0,0,JugcraftKinetics.MAGNET_MOTOR,EAST,"The front turns the shaft at up to 384 KE/t. Partial ticks round the charge cost up."),
                p(2,0,0,JugcraftKinetics.IRON_SHAFT,EAST,"A belt and matching pulleys can extend this span later."),
                p(3,0,0,JugcraftKinetics.MAGNET_DYNAMO,null,"Accepts a shaft at any face. Keeps hundredths of JE between turns."),
                p(4,0,0,MachineKind.BATTERY_BOX,EAST,"Receiver. Start empty. Put the back against the dynamo."))),
            new Line("Coal shaft","Face the heater into the Stirling inlet. Add coal. The shaft goes behind the Stirling machine.",
                    "8 HU can make 4 KE and then 3 JE. Check the battery. For pure electricity use the shorter Stirling generator route in Coal to wire.",List.of(
                p(0,0,0,"solid_heat_generator",EAST,"Supply coal. Keep redstone away from both heat machines."),
                p(1,0,0,"stirling_kinetic_generator",WEST,"The hot front faces the heater. The rear pays 2 heat per unit of accepted shaft work."),
                p(2,0,0,JugcraftKinetics.IRON_SHAFT,EAST,"Join the rear to the dynamo. Branch through a gearbox if you have another load."),
                p(3,0,0,JugcraftKinetics.DYNAMO,null,"Take rotation on any face. The copper winding converts 75% and saves fractions."),
                p(4,0,0,MachineKind.BATTERY_BOX,EAST,"Start empty. Take charge from the dynamo through the back."))),
            new Line("Loss bench","Precharge only the first battery. Keep heat machines unpowered by redstone. Signal just the last dynamo. Stay nearby as operator.",
                    "Follow JE to heat, back to JE, then KE and charge. Every exchange costs something. For production take just the stage you need.",List.of(
                p(0,0,0,MachineKind.BATTERY_BOX,EAST,"Source. Start charged. "+CELL),
                p(1,0,0,"electric_heat_generator",EAST,"5 JE buys 4 heat. Aim the hot front at the next front."),
                p(2,0,0,"stirling_generator",WEST,"2 heat makes 1 JE. Send it out the back."),
                p(3,0,0,"electric_kinetic_generator",EAST,"Accept charge. The front turns a shaft at up to 64 KE/t with 80% conversion."),
                p(4,0,0,JugcraftKinetics.IRON_SHAFT,EAST,"Connect the two drive faces. Keep the signal away from the heat equipment."),
                p(5,0,0,WorkshopEngines.BLOCKS.get("kinetic_dynamo"),EAST,"Rear shaft in, front charge out. Needs redstone and operator. Converts 85% with carry."),
                p(6,0,0,MachineKind.BATTERY_BOX,EAST,"Receiver. Leave space in the battery."),
                p(5,1,0,Blocks.REDSTONE_BLOCK,null,"Switch on the workshop dynamo from above."))),
            new Line("Tank alarm","Keep the relay on its starting limits. An empty tank sounds the bell once.",
                    "Fill the tank until the signal reaches 12. Drain to 3. Listen for one fresh ring.",List.of(
                p(0,0,0,JugcraftFluids.GLASS_TANK,null,"Take a reading before filling the tank."),
                p(1,0,0,mill("tank_meter"),EAST,METER),
                p(2,0,0,io.github.jimbozoomer.jugcraft.agriculture.StockRelay.BLOCK,EAST,LOW),
                p(3,0,0,mill("shift"),SOUTH,"The bell rings on the rising edge. Use an empty hand to test the sound."))),
            new Line("Full store","Use Power when high and Full. Load the barrel with stock.",
                    "Every slot must be full for signal 15. Remove stock down to 10 to extinguish the lamp.",List.of(
                p(0,0,0,Blocks.BARREL,null,"Fill this barrel. The stock meter reads the comparator level."),
                p(1,0,0,mill("stock_meter"),EAST,METER),
                p(2,0,0,io.github.jimbozoomer.jugcraft.agriculture.StockRelay.BLOCK,EAST,"Choose Power when high and Full (10 / 15)."),
                p(3,0,0,mill("green_beacon"),SOUTH,"Green means the store reached capacity."))),
            new Line("Cell warning","Start with an empty battery. Leave the switch at 3 / 12.",
                    "The red light stays on until the battery meter reaches 12. Drain the battery to 3 to light it again.",List.of(
                p(0,0,0,MachineKind.BATTERY_BOX,EAST,"Charge from a different face. The meter draws no energy."),
                p(1,0,0,mill("energy_meter"),EAST,METER),
                p(2,0,0,io.github.jimbozoomer.jugcraft.agriculture.StockRelay.BLOCK,EAST,LOW),
                p(3,0,0,mill("red_beacon"),SOUTH,"Red means the battery is running low."))),
            new Line("Auto refill","Line the spring hole. Set the pump to Signal on. Charge the battery last.",
                    "Water goes around the back. At 12 the pump rests. Draw down to 3 and the relay starts it again.",List.of(
                p(0,0,0,Blocks.WATER,null,"Place still water in a lined hole. Leave the top open for the pump."),
                p(0,1,0,JugcraftFluids.ELECTRIC_PUMP,null,"Choose Signal on. Leave the intake open and the rear pipe outlet enabled."),
                p(-3,1,0,JugcraftFluids.GLASS_TANK,null,"Leave room to draw water with a bucket."),
                p(-2,1,0,mill("tank_meter"),EAST,METER),
                p(-1,1,0,io.github.jimbozoomer.jugcraft.agriculture.StockRelay.BLOCK,EAST,LOW),
                p(0,1,-1,JugcraftFluids.BRONZE_FLUID_PIPE,null,"Take water from the pump."),
                p(-1,1,-1,JugcraftFluids.BRONZE_FLUID_PIPE,null,"Run behind the relay."),
                p(-2,1,-1,JugcraftFluids.BRONZE_FLUID_PIPE,null,"Pass behind the dial."),
                p(-3,1,-1,JugcraftFluids.BRONZE_FLUID_PIPE,null,"Join the tank."),
                p(1,1,0,MachineKind.BATTERY_BOX,WEST,"Charge the battery. Aim output at the pump."))));
    }
}
