package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat.Node;

/** The heat panel and the handheld meter use the same explanation. Values are menu-local. */
public enum HeatAdvice {
    START("Starting", "Wait for the first work tick."),
    RUN("Working", "Watch the stores to see whether supply is keeping up."),
    OWNER("Access paused", "Check the operator and permission at this machine."),
    SIGNAL("Redstone pause", "Remove the signal to resume."),
    FUEL("Needs fuel", "Put a compatible fuel in the slot."),
    CHARGE("Needs charge", "Supply JE by cable. Check the sending face of the battery."),
    FULL_JE("Charge full", "Connect a load or battery to take power."),
    FULL_HEAT("Heat waiting", "Turn a boiler or Stirling front toward the hot face to draw heat."),
    INPUT("Needs liquid", "Supply the matching fluid from the top or a side."),
    STEAM("Needs steam", "Pipe in at least 10 mB of the same steam grade."),
    DRAIN("Outlet blocked", "Drain below. Leave room for a full batch and clear incompatible fluid."),
    PRESSURE("Steam store at limit", "Drain below. The boiler keeps five percent free."),
    LINK("Needs facing heater", "Touch the two front faces together. Check access on both sides."),
    HEAT("Waiting for heat", "The fronts match. Check fuel, supply rate and signal at the heater."),
    SHAFT("Waiting for load", "Align the shaft with a receiver that has room to run."),
    CREDIT("Shaft work stored", "Connect a receiver at the front. Paid work waits here until accepted."),
    MANUAL("Ready to crank", "Use the hand drive with a load connected to its front."),
    ROTOR("Fit a rotor", "Water needs iron or better. Leave room for the rotor disc."),
    WIND("No wind output", "Clear the full rotor disc and the sky above. Try greater height."),
    WATER("No water output", "Submerge the full clear disc and provide flowing water."),
    MIX("Separate fluids", "Empty the lower outlet before changing the fluid or steam grade."),
    IDLE("Waiting", "Check supply and receiving space.");

    public final String title,help;
    HeatAdvice(String title,String help) { this.title=title;this.help=help; }

    public static HeatAdvice read(Node n) {
        if (!n.checked()) return START;
        if (!n.operatorReady()) return OWNER;
        if (n.pausedBySignal()) return SIGNAL;
        if (n.active()) return RUN;
        int in=n.input.millibuckets(),out=n.output.millibuckets();
        long je=n.energy.getAmount();
        boolean empty=n.getItem(0).isEmpty();
        return switch(n.kind()) {
            case "solid_heat_generator" -> n.heat>4088?FULL_HEAT:empty && n.burn==0?FUEL:IDLE;
            case "radioisotope_heat_generator" -> n.heat>4092?FULL_HEAT:empty?FUEL:IDLE;
            case "radioisotope_generator" -> je>n.energy.getCapacity()-2?FULL_JE:empty?FUEL:IDLE;
            case "electric_heat_generator" -> n.heat>4092?FULL_HEAT:je<5?CHARGE:IDLE;
            case "fluid_heat_generator" -> in<1?INPUT:FULL_HEAT;
            case "liquid_heat_exchanger" -> in<1?INPUT:out>=n.output.capacityMb()?DRAIN:
                    !n.outputCompatible()?MIX:FULL_HEAT;
            case "steam_generator" -> out+10>n.output.capacityMb()*95/100?PRESSURE:in<1?INPUT:
                    !n.outputCompatible()?MIX:n.heatLinked()?HEAT:LINK;
            case "steam_kinetic_generator" -> n.shaftCredit()>0?CREDIT:in<10?STEAM:
                    !n.outputCompatible()?MIX:DRAIN;
            case "stirling_generator" -> je>=n.energy.getCapacity()?FULL_JE:n.heatLinked()?HEAT:LINK;
            case "stirling_kinetic_generator" -> !n.heatLinked()?LINK:n.enoughHeat()?SHAFT:HEAT;
            case "electric_kinetic_generator" -> je<2?CHARGE:SHAFT;
            case "manual_kinetic_generator" -> MANUAL;
            case "wind_kinetic_generator" -> empty?ROTOR:n.rotorRate()>0?SHAFT:WIND;
            case "water_kinetic_generator" -> empty?ROTOR:n.rotorRate()>0?SHAFT:WATER;
            default -> IDLE;
        };
    }
}
