package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.machine.form.FormSide;
import java.util.*;
import net.minecraft.core.*;

/** Physical connection choices for ordinary processors. Formed machines declare exact ports
 * in their form instead. Index outputs separately from inputs, just like FluidRecipe. */
public final class MachineSockets {
    private MachineSockets() {}
    public record Socket(int part,FormSide side) {}

    public static boolean offered(MachineKind kind,int input,Direction side) {
        return kind!=MachineKind.CHEMICAL_REACTOR || input!=2 || side==Direction.UP;
    }
    public static List<Socket> options(MachineKind kind,Footprint shape,int tank,boolean output) {
        var offsets=shape.offsets();
        var occupied=new HashSet<Vec3i>(offsets);
        int layer=output?kind.outputLayer(tank):-1;
        List<Socket> result=new ArrayList<>();
        // Prefer different working faces for the common case of one inlet and one outlet.
        for(var side:output?List.of(FormSide.RIGHT,FormSide.BACK,FormSide.FRONT,FormSide.LEFT,FormSide.TOP,FormSide.BOTTOM)
                            :List.of(FormSide.LEFT,FormSide.FRONT,FormSide.BACK,FormSide.RIGHT,FormSide.TOP,FormSide.BOTTOM)) {
            Direction d=side.world(Direction.NORTH);
            if(!output && !offered(kind,tank,d)) continue;
            for(int i=0;i<offsets.size();i++) {
                var p=offsets.get(i);
                if(layer>=0 && p.getY()!=layer) continue;
                if(!occupied.contains(p.relative(d))) result.add(new Socket(i,side));
            }
        }
        return List.copyOf(result);
    }
}
