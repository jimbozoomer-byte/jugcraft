package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopEngines;
import io.github.jimbozoomer.jugcraft.kinetic.*;

/** Each drawing includes an example source and load. Only count work when it actually
 * changes units. Moving stored charge to a neighbor belongs to the separate dispatch view. */
public enum Conversion {
    MOTOR("JE","KE","75%   /   up to 96 KE/t", "The motor rounds the charge cost up on each working tick.",4),
    MAGNET_MOTOR("JE","KE","95%   /   up to 384 KE/t","The motor rounds the charge cost up on each working tick.",5),
    DYNAMO("KE","JE","75%   /   up to 128 KE/t in","Fractional charge carries into the next conversion.",6),
    MAGNET_DYNAMO("KE","JE","95%   /   up to 512 KE/t in","Fractional charge carries into the next conversion.",5),
    WORKSHOP("KE","JE","85%   /   up to 64 KE/t in","Counts the rear buffer as it is processed. Fractions carry.",7),
    HEATER("JE","HU","5 JE for 4 HU   /   up to 256 HU/t","Heat stays in the heater until a neighbor draws it.",7),
    STIRLING("HU","JE","2 HU for 1 JE   /   up to 64 JE/t","The hot fronts touch. Stored charge can leave later.",2),
    STIRLING_SHAFT("HU","KE","2 HU for 1 KE   /   up to 64 KE/t","The hot fronts touch. The rear shaft needs a load.",6),
    DRIVE("JE","KE","80%   /   up to 64 KE/t","Only accepted work costs charge. Fractions round up.",7);

    public final String input,output,rate,note;
    public final int guide;
    Conversion(String in,String out,String rate,String note,int guide) {
        input=in;output=out;this.rate=rate;this.note=note;this.guide=guide;
    }
    public boolean carries() { return input.equals("KE"); }
    public static Conversion of(Object node) {
        if(node instanceof ElectricMotorBlockEntity m) return m.stats().equals(ElectricMotorBlockEntity.MAGNET)?MAGNET_MOTOR:MOTOR;
        if(node instanceof DynamoBlockEntity d) return d.stats().equals(DynamoBlockEntity.MAGNET)?MAGNET_DYNAMO:DYNAMO;
        if(node instanceof WorkshopEngines.Node e && e.kind().equals("kinetic_dynamo")) return WORKSHOP;
        if(node instanceof IndustrialHeat.Node h) return switch(h.kind()) {
            case "electric_heat_generator" -> HEATER;
            case "stirling_generator" -> STIRLING;
            case "stirling_kinetic_generator" -> STIRLING_SHAFT;
            case "electric_kinetic_generator" -> DRIVE;
            default -> null;
        };
        return null;
    }
}
