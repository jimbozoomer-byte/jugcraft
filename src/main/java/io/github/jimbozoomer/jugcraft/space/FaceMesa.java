package io.github.jimbozoomer.jugcraft.space;

import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** An eroded mesa west of Water Stair. The hollows, brows and wind stripes
 * read as a face from high above. Only the eastern socket contains glass. */
final class FaceMesa {
    static final int X=-51,Z=-27;
    static final int EX=6,EZ=-5,H=13;
    static BlockPos eye(BlockPos plaza){return plaza.offset(X+EX,H,Z+EZ);}

    @FunctionalInterface interface Column {void put(int x,int y,int z,BlockState block);}
    private static double bell(double x,double z,double w,double d){
        return Math.exp(-x*x/(w*w)-z*z/(d*d));
    }
    private static double cliff(double u,double v){
        // Long slanting faults cut all the way across the face. Keep natural
        // asymmetry in the lips, the two orbits and the broken western rim.
        double x=u+.09*v+.45*Math.sin(v*.6),z=v+.06*u;
        double a=Math.abs(x);
        double grit=.55*Math.sin(1.8*u+.45*v)+.36*Math.sin(2.3*v-.6*u)+.8*Math.cos(.83*u+.32*v);
        double outline=Math.pow(a/(v<5 ? 16 : 16-.25*(v-5)),2)+Math.pow(z/21,2);
        double slope=Math.clamp((1.26-outline)*1.8,0,1);
        double h=14+grit+1.6*Math.sin(.5*x+.07*z);
        h+=3*bell(x,z+13,10,5);
        h+=5*bell(a-6,z+8+.12*a,5,1.9);
        h-=6*bell(a-6,z+5,4.7,2.1);
        h+=4*bell(a-8,z,4.5,3.2);
        h-=3*bell(a-11,z-6,2.4,4);
        h+=6*bell(x,z+1,2.1,7)+5*bell(x,z-3,3.6,1.8);
        h-=3*bell(a-2.5,z-4,1.1,1);
        h+=2.7*bell(x,z-7,6,1.5);
        h-=5*bell(x,z-8.6+.05*a,6,.9);
        h+=2*bell(x,z-10,5,1.1)+4*bell(x,z-14,7,3);
        return Math.max(0,slope*h);
    }
    static void raise(Column out){
        for(int u=-19;u<=19;u++)for(int v=-24;v<=24;v++){
            int dx=u-EX,dz=v-EZ;
            int top=(int)Math.round(cliff(u,v));
            boolean glass=Math.abs(dx)<=2 && Math.abs(dz)<=1 && Math.abs(dx)+Math.abs(dz)<=2;
            if(glass)top=H;
            else if(Math.abs(dx)<=3 && Math.abs(dz)<=2)top=Math.min(top,H+1);
            if(top==0)continue;
            double a=Math.abs(u+.09*v);
            boolean shadow=(a-6)*(a-6)/23+(v+5)*(v+5)/4.4<1 || a<6 && v==9
                    || v==4 && Math.abs(a-2.5)<1.1;
            for(int y=1;y<=top;y++){
                var rock=(y==7 || y==12 || y==18) ? SHALE : SCARP;
                if(y==top){
                    rock=shadow ? SHALE : OCHRE;
                    if(!shadow && (u+.14*v< -2 && top>=17 || a<1.6 && v>=-4 && v<=3))
                        rock=SCARP;
                    if(glass)rock=dx==0 && dz==0 ? SunsetGlass.EYE : Math.abs(dx)==2 ? CHALK : WAVE;
                }
                out.put(X+u,y,Z+v,rock.defaultBlockState());
            }
        }
        // A narrow prospecting path on the east cheek leads up to the glass.
        for(int i=0;i<12;i++){
            int x=X+EX+3+i, y=12-i;
            for(int k=1;k<=y;k++)out.put(x,k,Z+EZ,(k==y ? ASHLAR : SCARP).defaultBlockState());
            for(int k=y+1;k<=31;k++)out.put(x,k,Z+EZ,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        }
    }
    private FaceMesa(){}
}
