package io.github.jimbozoomer.jugcraft.guide.magic;

import java.util.List;
import net.minecraft.core.Vec3i;

/** Shared geometry. The guide draws exactly the patterns the stations check. */
public final class MagicLayouts {
    private MagicLayouts(){}
    private static final List<String> FLOOR=List.of("***PPP***","*PPPAPPP*","*PAPPPAP*","PPPPCPPPP",
            "PAPCACPAP","PPPPCPPPP","*PAPPPAP*","*PPPAPPP*","***PPP***");
    public static final List<Vec3i> STANDS=List.of(new Vec3i(0,0,-3),new Vec3i(-2,0,-2),new Vec3i(2,0,-2),
            new Vec3i(-3,0,0),new Vec3i(3,0,0),new Vec3i(-2,0,2),new Vec3i(2,0,2),new Vec3i(0,0,3));
    public static char floor(int x,int z){return FLOOR.get(z+4).charAt(x+4);}
    public static boolean stand(int x,int z){
        for(var p:STANDS)if(p.getX()==x&&p.getZ()==z)return true;
        return false;
    }
    public static String stone(char symbol){
        return switch(symbol){
            case 'A' -> "gilded_chiseled_polished_darkstone";
            case 'C' -> "chiseled_arcane_polished_darkstone";
            case 'P' -> "polished_darkstone";
            default -> throw new IllegalArgumentException("No stone at "+symbol);
        };
    }
    public static boolean lapis(int x,int z){return (Math.abs(x)+Math.abs(z))%2!=0;}
    public static char gate(int x,int height){
        if(height==0&&x==0)return 'F';
        if((height==0||height==4)&&Math.abs(x)==2)return '*';
        if(height==4&&x==0||height==2&&Math.abs(x)==2)return 'G';
        return height==0||height==4||Math.abs(x)==2?'L':'.';
    }
}
