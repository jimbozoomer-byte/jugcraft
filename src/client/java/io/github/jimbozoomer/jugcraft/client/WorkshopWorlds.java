package io.github.jimbozoomer.jugcraft.client;

/** Three little globes. Sample the same continuous relief on every side so rivers and
 * ridges meet around corners. Emit exposed voxel faces once per design, on first use. */
final class WorkshopWorlds {
    private WorkshopWorlds(){}
    private static final int N=19,R=N/2;
    private static final int[][] STEP={{0,0,1},{0,0,-1},{-1,0,0},{1,0,0},{0,1,0},{0,-1,0}};
    private static final int[][] PALETTE={
        {0x17407a,0x196495,0x188ba8,0x41bdbd,0x97eae3,0xffde93,0x347969,0x215f59,0xd6faff},
        {0x291c39,0x42223b,0x682740,0xa34039,0xd95023,0xff7425,0xffac38,0xffdb62,0xfff4ae},
        {0x192754,0x263968,0x167583,0x83c4b3,0x477855,0x83ad57,0xc0cb77,0xdc5b7e,0xffb1ac}
    };
    @FunctionalInterface interface Surface {
        void face(int side,float x,float y,float z,float size,int tint);
    }
    private static double relief(double x,double y,double z){
        return Math.sin(4*x+1.4*Math.cos(4*z-y))+Math.cos(6*y+1.7*Math.sin(4*z+x))
                +.57*Math.sin(9*z-5*x+2*y)+.31*Math.cos(14*x+11*y-7*z);
    }
    private static int paint(int core,double x,double y,double z,int hash){
        double h=relief(x,y,z)+((hash&7)-3)*.043;
        int shade;
        if(core==0){
            // Islands with sandy shores, curling breakers and polar ice.
            shade=h< -1.1?0:h<-.36?1:h<.06?2:h<.41?3:h<.58?4:h<.78?5:h<1.31?6:7;
            if(Math.abs(y)>.86+.05*h || (shade<=2 && (hash&127)==0))shade=8;
        }else if(core==1){
            double seam=Math.abs(h+.25*Math.sin(9*y));
            shade=seam<.085?8:seam<.22?7:seam<.34?6:seam<.47?5:seam<.62?4:seam<.81?3:
                    seam<1.04?2:seam<1.53?1:0;
        }else{
            shade=h<-.99?0:h<-.68?1:h<-.45?2:h<-.35?3:h<.14?4:h<.83?5:6;
            if(shade>=4 && Math.cos(11*x-3*z)+Math.sin(10*y+6*z)>.86)shade=(hash&3)==0?8:7;
        }
        double light=.8+.31*y-.14*x+((hash>>5)&7)*.012;
        if(core==1&&shade>=5 || core==0&&shade==8 || core==2&&shade>=7)light=Math.max(1,light);
        int rgb=PALETTE[core][shade];
        return 0xff000000 | channel(rgb>>16,light)<<16 | channel(rgb>>8,light)<<8 | channel(rgb,light);
    }
    private static int channel(int c,double light){return Math.min(255,(int)((c&255)*light));}
    private static boolean inside(int x,int y,int z){return x*x+y*y+z*z<=R*R+R;}
    static void bake(int core,Surface surface){
        float size=3.25F/N;
        for(int y=-R;y<=R;y++)for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++){
            if(!inside(x,y,z))continue;
            int tint=0;
            for(int f=0;f<6;f++){
                int[] d=STEP[f];
                if(inside(x+d[0],y+d[1],z+d[2]))continue;
                if(tint==0){
                    int seed=x*73428767 ^ y*912931 ^ z*438289;
                    tint=paint(core,x/(R+.5),y/(R+.5),z/(R+.5),seed^(seed>>>13));
                }
                surface.face(f,x*size,y*size,z*size,size,tint);
            }
        }
    }
}
