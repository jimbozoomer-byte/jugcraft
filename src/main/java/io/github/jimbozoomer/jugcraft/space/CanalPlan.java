package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.QuayWare.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** The old shoreline runs east of the quay. Coordinates are relative to the
 * survey square. Build the plans once, without a reference to a world or seed. */
final class CanalPlan extends SurveyPlan {
    private static final class Plans {
        static final CanalPlan[] ALL={new CanalPlan(0),new CanalPlan(1),new CanalPlan(2)};
    }
    static CanalPlan get(int variant){return Plans.ALL[variant];}
    private static final class Market {
        static final CanalPlan[] ALL={new CanalPlan(0,false),new CanalPlan(1,false),new CanalPlan(2,false)};
    }
    static CanalPlan market(int variant){return Market.ALL[variant];}
    private static final class Original {
        static final CanalPlan[] ALL={new CanalPlan(0,true),new CanalPlan(1,true),new CanalPlan(2,true)};
    }
    static CanalPlan original(int variant){return Original.ALL[variant];}
    private final boolean original,regional;
    boolean regional(){return regional;}
    private final int variant;

    // Overlapping rounded terraces keep the approach irregular and blend into the
    // cliffs. No part of a building may land on the sloping skirt.
    private static double distance(int x,int z,int cx,int cz,int rx,int rz){
        double a=Math.max(0,Math.abs(x-cx)-rx+6),b=Math.max(0,Math.abs(z-cz)-rz+6);
        return Math.hypot(a,b)-6;
    }
    @Override double weight(int x,int z){
        double d=Math.min(distance(x,z,0,-28,24,23),distance(x,z,0,11,33,23));
        d=Math.min(d,distance(x,z,-18,30,13,11));
        d=Math.min(d,distance(x,z,29,-24,17,21));
        // The old well sits south of the face. The other ports spread inland.
        if(!original)d=Math.min(d,variant==0 ? distance(x,z,-37,16,13,16) : distance(x,z,-30,14,20,28));
        double edge=Math.max(0,d)/(15+1.5*Math.sin(.3*x)+1.5*Math.cos(.36*z));
        if(variant==0){
            // A shorter outer slope here keeps the mesa within its survey cell
            // even at the smallest World Designer spacing.
            double rim=distance(x,z,FaceMesa.X,FaceMesa.Z,20,25);
            edge=Math.min(edge,Math.max(0,rim)/7);
        }
        return edge>=1 ? 0 : 1-edge*edge*(3-2*edge);
    }
    void pillar(int x,int y,int z,int h){
        put(x,y,z,ASHLAR);
        fill(x,y+1,z,x,y+h-2,z,FLUTE);
        put(x,y+h-1,z,LOTUS);
    }
    void beacon(int x,int y,int z,int h){
        pillar(x,y,z,h);
        put(x,y+h,z,LAMP);
        put(x,y+h+1,z,HALF);
    }
    private CanalPlan(int variant){this(variant,false,true);}
    private CanalPlan(int variant,boolean original){this(variant,original,false);}
    private CanalPlan(int variant,boolean original,boolean regional){
        this.original=original;
        this.variant=variant;
        this.regional=regional;
        if(regional){
            new RiverTemples(this).build(variant);
            sanctuary();
        }else pyramid();
        square();
        var west=new WestQuarters(this);
        if(original)bazaar();
        else switch(variant){
            case 0 -> {bazaar();west.well();}
            case 1 -> west.dyeStreet();
            default -> west.songCourt();
        }
        farms();
        streets();
        boats();
        if(!original){
            bridge(14);
            bridge(25);
        }
        eastQuarter();
        if(variant==0)FaceMesa.raise(this::put);
        put(-17,0,-1,SUN);
        put(12,0,13,SUN);
        if(regional)EchoRooms.build(this,variant);
    }

    private void pyramid(){
        // Horizontal scarps, shining corners and a pale limestone stair cut across
        // the dark bands. The sanctuary is entered partway up the south face.
        int cz=-28;
        for(int y=0;y<=20;y++){
            int r=19-(y/3)*2-(y>14 ? 1 : 0);
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                int edge=Math.max(Math.abs(x),Math.abs(z));
                if(edge<r-2 && y<20 && y>0){put(x,y,cz+z,SCARP);continue;}
                Block b=y%3==0 ? (y>=15 ? LOTUS : PAVER) : BRICK;
                if(Math.abs(x)==r && Math.abs(z)==r)b=y%3==0 ? SUN : FLUTE;
                if(y==20)b=ASHLAR;
                put(x,y,cz+z,b);
            }
        }
        // Close the plinth and the roof over the traversable gallery.
        fill(-17,1,cz-17,17,2,cz+17,SCARP);
        fill(-15,3,cz-15,15,5,cz+15,SCARP);
        fill(-15,6,cz-15,15,6,cz+15,PAVER);
        for(int y=1;y<=6;y++){
            int z=-5-y;
            fill(-5,0,z,5,y-1,z,ASHLAR);
            for(int x=-4;x<=4;x++)stair(x,y,z,Direction.NORTH);
            for(int s:new int[]{-1,1}){
                put(s*5,y,z,y%3==0 ? LAMP : SUN);
                put(s*5,y+1,z,HALF);
            }
        }
        fill(-5,1,-14,5,6,-12,ASHLAR);
        fill(-3,7,-20,3,12,-12,Blocks.AIR);
        for(int s:new int[]{-1,1}){
            fill(s*4,7,-20,s*4,12,-12,ASHLAR);
            for(int z=-20;z<=-12;z+=4)pillar(s*3,7,z,6);
            beacon(s*9,1,-6,8+variant);
            beacon(s*13,1,-6,5);
        }
        fill(-4,13,-20,4,13,-12,LOTUS);
        put(0,13,-12,SUN);
        for(int z=-20;z<=-12;z++)put(0,6,z,z%4==0 ? LAMP : WAVE);
        // Three different nave widths, sightlines and side chapels.
        int width=7+variant;
        fill(-width,7,-36,width,13,-20,ASHLAR);
        fill(1-width,7,-35,width-1,12,-21,Blocks.AIR);
        fill(-2,7,-20,2,12,-20,Blocks.AIR);
        for(int z=-35;z<=-21;z++)for(int x=1-width;x<width;x++){
            int d=Math.max(Math.abs(x),Math.abs(z-cz));
            put(x,6,z,d==5 ? WAVE : d==4 ? ASHLAR : PAVER);
            if(d==4 || (x==0 && z%3==0))put(x,13,z,LAMP);
        }
        for(int s:new int[]{-1,1}){
            for(int z=-34;z<=-22;z+=6){
                pillar(s*(width-2),7,z,6);
                put(s*(width-1),9,z,LAMP);
            }
            for(int z=-35;z<=-21;z++)put(s*width,10,z,LOTUS);
        }
        for(int x=-width;x<=width;x++)put(x,11,-36,LOTUS);
        // Open crown, with a lamp visible on the skyline from all four approaches.
        for(int x:new int[]{-3,3})for(int z:new int[]{cz-3,cz+3})pillar(x,21,z,5);
        fill(-4,26,cz-4,4,26,cz+4,LOTUS);
        fill(-3,27,cz-3,3,27,cz+3,SUN);
        fill(-1,21,cz-1,1,23,cz+1,LAMP);
        put(0,28,cz,SUN);
        if(variant==1){
            for(int s:new int[]{-1,1}){
                beacon(4*s,27,cz,5);
                put(4*s,32,cz,LAMP);
            }
        }else if(variant==2){
            for(int x=-3;x<=3;x++)fill(x,28,cz,x,28+3-Math.abs(x),cz,x==0 ? LAMP : INDIGO);
        }
        sanctuary();
    }

    private void sanctuary(){
        fill(-4,7,-34,4,7,-32,ASHLAR);
        for(int x=-3;x<=3;x++)stair(x,7,-31,Direction.NORTH);
        for(int x=-4;x<=4;x++){
            put(x,8,-35,x%2==0 ? FLUTE : WAVE);
            put(x,12,-35,x%2==0 ? SUN : LAMP);
        }
        archive();
        var origin=net.minecraft.core.BlockPos.ZERO;
        set(TideArchive.seal(origin),TideArchive.SEAL.defaultBlockState());
        for(int i=0;i<3;i++){
            int clue=TideArchive.clue(variant,i);
            set(TideArchive.wall(origin,i),TideArchive.TABLET.defaultBlockState().setValue(TideArchive.MARK,clue));
            set(TideArchive.dial(origin,i),TideArchive.DIAL.defaultBlockState());
        }
    }

    private void set(net.minecraft.core.BlockPos p,BlockState s){put(p.getX(),p.getY(),p.getZ(),s);}

    private void archive(){
        // A walkable descent. The lintel, seal and all foreign blocks stay put.
        // The long return passage turns east or west under the shrine.
        int side=variant==1 ? -1 : 1, hall=side*6;
        fill(-1,7,-36,1,11,-35,ASHLAR);
        // Bury the stair gradually. Avoid a projecting rectangular spine behind the pyramid.
        for(int n=2;n<=11;n++)fill(-1,-5,-35-n,1,Math.max(0,12-n),-35-n,BRICK);
        for(int n=0;n<=11;n++){
            int z=-35-n,y=7-n;
            put(0,y,z,ASHLAR);
            fill(0,y+1,z,0,y+4,z,Blocks.AIR);
            if(n>0)stair(0,y+1,z,Direction.SOUTH);
            if(n%3==1)put(side,y+2,z,LAMP);
        }
        // The first stair begins behind the shutter, at the old floor height.
        for(int i=0;i<3;i++)put(0,8+i,-35,TideArchive.DOOR);
        int lo=Math.min(0,hall),hi=Math.max(0,hall);
        fill(lo-1,-4,-48,hi+1,0,-46,BRICK);
        fill(lo,-3,-47,hi,-1,-46,Blocks.AIR);
        put(0,-3,-46,STEP.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
        // The turn's ceiling used to overwrite the last stair's headroom.
        // A standing player still straddles the higher tread here. Keep the
        // original plan byte-for-byte for unfinished legacy districts.
        if(!original)put(0,0,-46,Blocks.AIR);
        put(hall,-2,-48,LAMP);
        fill(hall-1,-4,-45,hall+1,0,-32,ASHLAR);
        fill(hall,-3,-45,hall,-1,-32,Blocks.AIR);
        for(int z=-44;z<=-33;z+=4)put(hall,0,z,LAMP);

        fill(-8,-4,-32,8,2,-20,PAVER);
        fill(-7,-3,-31,7,1,-21,Blocks.AIR);
        fill(hall,-3,-32,hall,-1,-32,Blocks.AIR);
        for(int x=-7;x<=7;x++)for(int z=-31;z<=-21;z++){
            if(Math.abs(x)+Math.abs(z+26)==4)put(x,-4,z,WAVE);
            if((x*x+(z+26)*(z+26))%13==0)put(x,2,z,LAMP);
        }
        for(int s:new int[]{-1,1}){
            for(int z:new int[]{-30,-22})pillar(s*4,-3,z,5);
            put(s*2,-1,-32,LAMP);
            put(s*2,0,-32,LAMP);
        }
        for(int i=0;i<6;i++)put(i%3-1,-i/3,-32,TideArchive.MURAL[i]);
        put(0,-3,-26,TideArchive.RECORD);
    }

    private void square(){
        fill(-10,0,-5,10,0,5,ASHLAR);
        for(int x=-10;x<=10;x++)for(int z=-5;z<=5;z++){
            int d=Math.abs(x)+Math.abs(z);
            boolean border=switch(original ? 0 : variant){
                case 0 -> d==3 || d==5;
                case 1 -> Math.abs(z-Math.floorMod(x,6)+2)==2;
                default -> {int r=x*x+z*z;yield r>=15 && r<=23 || r>=47 && r<=55;}
            };
            if(border || Math.abs(x)==10)put(x,0,z,WAVE);
            if(d<=1)put(x,0,z,SUN);
        }
        for(int s:new int[]{-1,1})for(int z=5;z<=31;z++){
            for(int x=3;x<=8;x++)put(s*x,0,z,x==3 ? LOTUS : x==8 ? BRICK : ASHLAR);
            if(z%8==5)beacon(s*8,1,z,3);
        }
        // Keep the channel open under both footbridges.
        for(int z=6;z<=30;z++)for(int x=-2;x<=2;x++){
            put(x,-2,z,PAVER);
            put(x,-1,z,CHANNEL);
            boolean flatBridge=original && (Math.abs(z-14)<=1 || Math.abs(z-25)<=1);
            put(x,0,z,flatBridge ? ASHLAR : Blocks.AIR);
        }
        put(0,-2,6,CHALK);
        put(0,-1,6,GATE);
        // Shallow steps at both ends let a visitor walk back out.
        for(int x=-2;x<=2;x++)stair(x,0,31,Direction.SOUTH);
    }

    private void bazaar(){
        fill(-28,0,-7,-11,0,31,PAVER);
        for(int z=-6;z<=30;z+=6)fill(-28,0,z,-11,0,z,ASHLAR);
        // Two opposing arcades with scalloped sails suspended from a high spine.
        for(int k=0;k<3;k++){
            int z=-4+10*k;
            Block cloth=(k+variant)%2==0 ? STRIPE : INDIGO;
            for(int x:new int[]{-27,-20,-13})for(int end:new int[]{z,z+7})
                pillar(x,1,end,x==-20 ? 8 : 4);
            for(int x=-28;x<=-12;x++){
                int y=8-(Math.abs(x+20)+1)/2;
                for(int v=0;v<8;v++)
                    put(x,y+(v==0 || v==7 ? 1 : 0),z+v,
                            v==1 || v==6 || v==3 && k==1 ? ASHLAR : cloth);
            }
            for(int side:new int[]{-1,1}){
                int x=-20+side*4;
                fill(x,1,z+2,x,1,z+5,ADOBE);
                put(x,1,z+3,LOTUS);
                // South to north, the weavers, potters and bakers each exhibit their own work.
                Block[] goods=switch(k){
                    case 0 -> side>0 ? new Block[]{LOAF,MEAL,FRUIT,RED} : new Block[]{FRUIT,LOAF,MEAL,LOAF};
                    case 1 -> side>0 ? new Block[]{BLUE,RED,BLUE,HALF} : new Block[]{RED,HALF,RED,BLUE};
                    default -> side>0 ? new Block[]{MAT,STRIPE,MAT,INDIGO} : new Block[]{INDIGO,MAT,STRIPE,MAT};
                };
                for(int t=0;t<4;t++)put(x,2,z+2+t,goods[t]);
                if(k==2)for(int t=2;t<=5;t++)put(x-side,1,z+t,MAT);
                if(k==1)for(int t:new int[]{1,6})put(x+side,1,z+t,t==1 ? BLUE : RED);
                put(x,5,z+3,FLUTE);
                put(x,4,z+3,LAMP);
                put(x,6,z+3,LAMP);
            }
        }
        house(-27,27,14,9,variant==1 ? 2 : 1);
        fill(-21,0,26,-19,0,26,ASHLAR);
    }

    // Thick walls, shaded doors, an accessible flat roof and an offset wind tower.
    void house(int x,int z,int width,int depth,int tower){
        int right=x+width-1,back=z+depth-1,door=x+width/2;
        fill(x,0,z,right,5,back,ADOBE);
        fill(x+1,1,z+1,right-1,4,back-1,Blocks.AIR);
        fill(x,0,z,right,0,back,ASHLAR);
        fill(door-1,1,z,door+1,3,z,Blocks.AIR);
        fill(door-2,4,z,door+2,4,z,LOTUS);
        put(door,4,z,SUN);
        for(int y=2;y<=3;y++)for(int dx:new int[]{2,width-3}){
            put(x+dx,y,z,Blocks.AIR);
            put(x+dx,y,back,Blocks.AIR);
        }
        for(int i=x;i<=right;i++){
            if((i-x)%3!=1)put(i,6,z,HALF);
            put(i,5,z,ASHLAR);
        }
        for(int v=1;v<=5;v++)stair(right-1,v,z+v,Direction.SOUTH);
        put(right-1,5,z+2,Blocks.AIR);
        put(right-1,5,z+4,Blocks.AIR);
        put(right-1,5,z+3,Blocks.AIR);
        put(door,5,z+3,LAMP);
        for(int dx:new int[]{2,width-3}){
            put(x+dx,3,z,BLIND);
            put(x+dx,3,back,BLIND);
        }
        // Sleeping alcove, low work surface and a shaded roof terrace.
        fill(x+1,1,back-2,x+3,1,back-1,HALF);
        fill(x+1,1,back-3,x+1,1,back-3,INDIGO);
        put(x+1,2,back-3,BLUE);
        fill(door-1,1,z+2,door+1,1,back-1,MAT);
        fill(door+2,1,back-1,right-2,1,back-1,ASHLAR);
        put(door+2,2,back-1,x>0 ? MEAL : RED);
        put(right-2,2,back-1,x>0 ? LOAF : BLUE);
        fill(x+1,1,z+1,x+1,1,z+3,PAVER);
        put(x+1,2,z+1,LAMP);
        put(x+1,2,z+2,x>0 ? FRUIT : BLUE);
        put(x+1,2,z+3,RED);
        for(int dx:new int[]{1,6})for(int dz:new int[]{1,3})pillar(x+dx,6,z+dz,3);
        for(int dx=0;dx<=7;dx++)fill(x+dx,9,z,x+dx,9,z+4,
                (dx==2 || dx==5) ? ASHLAR : x>0 ? STRIPE : INDIGO);
        fill(x+2,6,z+2,x+5,6,z+3,MAT);
        put(x+5,6,z+1,BLUE);
        put(x+6,6,z+2,FRUIT);
        int h=9+tower;
        fill(x+1,6,back-4,x+4,h,back-1,ASHLAR);
        fill(x+2,h-2,back-4,x+3,h-1,back-1,Blocks.AIR);
        fill(x+1,h-2,back-3,x+4,h-1,back-2,Blocks.AIR);
        fill(x,h,back-5,x+5,h,back,LOTUS);
        put(x+2,h-1,back-2,LAMP);
    }

    // Two walkable arches leave room for a standing pilot. The central
    // channel is level all the way between the three trading stops.
    private void bridge(int center){
        Block trim=switch(variant){case 0 -> WAVE;case 1 -> STRIPE;default -> INDIGO;};
        for(int z=center-1;z<=center+1;z++){
            for(int side:new int[]{-1,1}){
                for(int rise=1;rise<=4;rise++){
                    int x=side*(7-rise);
                    fill(x,1,z,x,rise-1,z,z==center ? BRICK : ASHLAR);
                    stair(x,rise,z,side<0 ? Direction.EAST : Direction.WEST);
                }
                fill(side*2,1,z,side*2,3,z,ASHLAR);
                put(side,3,z,ASHLAR);
            }
            for(int x=-2;x<=2;x++){
                put(x,4,z,z==center ? PAVER : x==0 ? SUN : trim);
                if(z!=center)put(x,5,z,Math.abs(x)==2 ? LAMP : HALF);
            }
        }
    }

    private void boats(){
        // Moor the chart boat beside the north bridge. The others carry freight.
        for(int[] dock:new int[][]{{-2,10},{2,20},{-2,28}}){
            int x=dock[0],z=dock[1];
            put(x,0,z-1,RiverMarket.facing(RiverMarket.PROW,Direction.NORTH));
            put(x,0,z+1,RiverMarket.facing(RiverMarket.PROW,Direction.SOUTH));
            put(x,0,z,RiverMarket.DECK);
        }
        put(-3,1,10,Blocks.AIR);
        put(-3,1,11,Blocks.AIR);
        put(3,1,20,Blocks.AIR);
        put(-3,1,28,Blocks.AIR);
        for(int z:new int[]{8,12}){
            pillar(-3,1,z,3);
            put(-3,4,z,LAMP);
        }
        for(int x=-4;x<=-1;x++)fill(x,5,8,x,5,12,x%2==0 ? INDIGO : STRIPE);
    }

    private void eastQuarter(){
        // The eastern road passes behind the farmhouse, clear of the pyramid steps.
        fill(16,0,-8,32,0,-7,ASHLAR);
        fill(29,0,-16,31,0,-7,ASHLAR);
        for(int x=20;x<=28;x+=4)put(x,0,-8,WAVE);
        for(int z=-15;z< -8;z+=3)put(30,0,z,SUN);
        fill(21,0,-38,40,0,-15,PAVER);
        for(int x:new int[]{22,39})beacon(x,1,-15,4);
        switch(variant){
            case 0 -> waterStair();
            case 1 -> sailLoft();
            default -> harp();
        }
    }

    // Three independent gardens step down from the spring. Each terrace has
    // its own brine well, so the cactus nursery can dry while the reeds grow.
    private void waterStair(){
        for(int k=0;k<3;k++){
            int z=-17-k*6,h=3+3*k;
            fill(22,0,z-5,38,h,z,ASHLAR);
            for(int x=29;x<=31;x++)for(int j=0;j<3;j++){
                fill(x,1,z+j,x,h-j-1,z+j,BRICK);
                stair(x,h-j,z+j,Direction.NORTH);
            }
            for(int x:new int[]{22,38}){
                beacon(x,h+1,z,3);
                put(x,h,z,LOTUS);
            }
            for(int x:new int[]{24,32}){
                // A planted channel on either side of a clear central stair.
                put(x,h-1,z-2,CHALK);
                put(x,h,z-2,GATE.defaultBlockState().setValue(WET,k!=1));
                for(int j=1;j<=4;j++){
                    put(x+j,h,z-2,CHANNEL.defaultBlockState().setValue(WET,k!=1));
                    put(x+j,h,z-3,CHALK);
                    put(x+j,h+1,z-3,(k==1 ? CACTUS : REED).defaultBlockState().setValue(AGE,1+j%3));
                    put(x+j,h,z,LOTUS);
                }
            }
        }
        for(int x:new int[]{27,33})pillar(x,10,-33,4);
        fill(26,14,-34,34,14,-32,LOTUS);
        put(30,13,-33,LAMP);
        put(30,10,-33,BLUE);
    }

    // Paired lateen sails face opposite winds over a dye courtyard.
    private void sailLoft(){
        for(int side:new int[]{-1,1}){
            int x=30+side*6;
            Block color=side<0 ? STRIPE : INDIGO;
            int high=side<0 ? 17 : 21;
            pillar(x,1,-28,high);
            put(x,high+1,-28,LAMP);
            int previous=-28+side*2;
            for(int i=0;i<=8;i++){
                int row=x-side*i,z=-28+side*(2+Math.min(i,8-i)/2);
                int top=high-1-i,bottom=high-12+i/3;
                fill(row,bottom,Math.min(previous,z),row,top,Math.max(previous,z),i==1 || i==7 ? ASHLAR : color);
                previous=z;
                put(row,bottom-1,z,LOTUS);
            }
            fill(x,high-1,-30,x,high-1,-26,FLUTE);
            fill(x,high-14,-30,x,high-14,-26,FLUTE);
            fill(x-2,1,-35,x+2,1,-32,ADOBE);
            fill(x-1,1,-34,x+1,1,-33,color);
            for(int z=-24;z<=-19;z+=2){
                put(x,1,z,color);
                put(x,2,z,side<0 ? RED : BLUE);
                put(x-side,1,z,MAT);
            }
        }
        for(int z=-36;z<=-16;z++)put(30,0,z,z%3==0 ? SUN : WAVE);
    }

    // A stepped stone lyre. Shorter courses sound higher. All seven strings
    // can be played from the same aisle, including the shortest at the east end.
    private void harp(){
        fill(21,1,-34,39,1,-24,ASHLAR);
        for(int x=27;x<=33;x++)stair(x,1,-23,Direction.NORTH);
        for(int x=22;x<=38;x++){
            int h=4+(38-x)/2;
            put(x,1,-28,LOTUS);
            put(x,h,-28,INDIGO);
            put(x,h+1,-28,HALF);
            if(x==22 || x==38){
                pillar(x,2,-28,h-2);
                put(x,h+1,-28,LAMP);
            }else if(x%2==0){
                int n=7-(x-24)/2;
                fill(x,2,-28,x,n+1,-28,WindString.STRING);
                fill(x,n+2,-28,x,h-1,-28,SUN);
            }
        }
        for(int x=22;x<=38;x+=4){
            put(x,2,-33,LAMP);
            put(x,3,-33,BLUE);
            put(x,2,-25,MAT);
        }
    }

    private void streets(){
        // Line the quay with pots, unloading steps and low moorings.
        for(int z:new int[]{9,18,28}){
            for(int side:new int[]{-1,1}){
                int x=3*side;
                put(x,1,z,HALF);
                put(x,1,z+1,side<0 ? RED : BLUE);
                put(x,1,z+2,side<0 ? MEAL : FRUIT);
                put(side*4,1,z+1,MAT);
            }
        }
        for(int side:new int[]{-1,1}){
            for(int z:new int[]{-4,4}){
                int x=side*9;
                put(x,1,z,ASHLAR);
                put(x,2,z,side<0 ? BLUE : RED);
                put(x-side,1,z,HALF);
            }
        }
        // The eastern drying court. Open sides leave the rows sunlit.
        for(int z:new int[]{6,14,22}){
            fill(29,1,z,29,1,z+3,BRICK);
            put(29,2,z,RED);
            put(29,2,z+1,z==6 ? FRUIT : MEAL);
            put(29,2,z+2,z==6 ? FRUIT : LOAF);
            for(int end:new int[]{z,z+3})pillar(30,1,end,4);
            for(int x=28;x<=31;x++)fill(x,5,z,x,5,z+3,x==29 ? ASHLAR : z==14 ? INDIGO : STRIPE);
        }
        fill(13,1,12,15,1,12,ASHLAR);
        put(13,2,12,FRUIT);
        put(14,2,12,LOAF);
        put(15,2,12,MEAL);
        for(int x:new int[]{13,16})for(int z:new int[]{11,14})pillar(x,1,z,4);
        for(int x=12;x<=17;x++)fill(x,5,11,x,5,14,x%3==0 ? ASHLAR : STRIPE);
        // Low walls shelter the flock. The reed gate straddles the middle channel.
        for(int x=18;x<=27;x++){
            put(x,1,14,ADOBE);
            put(x,2,14,HALF);
            put(x,1,19,ADOBE);
            put(x,2,19,HALF);
        }
        for(int z=15;z<=18;z++){
            put(27,1,z,ADOBE);
            put(27,2,z,HALF);
            if(z==16){
                put(18,1,z,PEN.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
                continue;
            }
            put(18,1,z,ADOBE);
            put(18,2,z,HALF);
        }
        for(int x:new int[]{20,22,24})put(x,0,18,ADOBE);
        for(int x:new int[]{23,27})for(int z:new int[]{18,19})pillar(x,1,z,3);
        for(int x=23;x<=28;x++)fill(x,4,17,x,4,20,x%2==0 ? STRIPE : ASHLAR);
        put(25,1,18,MAT);
        // Broken paving and exposed salt at the edge of the graded ground.
        for(int x=-32;x<=32;x++)for(int z=-48;z<=39;z++){
            if(weight(x,z)!=1 || column(x,z)!=null)continue;
            int hash=Math.floorMod(x*131+z*187+x*z*419+variant*17,97);
            if(hash<9)put(x,0,z,hash<2 ? CHALK : SCARP);
            if(hash==0 && Math.abs(x)>21 && z< -9)put(x,1,z,HALF);
        }
    }

    private void farms(){
        house(13,-6,14,10,variant+1);
        fill(9,0,4,29,0,28,ADOBE);
        for(int z:new int[]{5,13,21,28})fill(9,0,z,29,0,z,ASHLAR);
        for(int x:new int[]{12,20,28}){
            fill(x,0,5,x,0,28,ASHLAR);
            beacon(x,1,28,3);
        }
        for(int z:new int[]{8,16,24}){
            put(13,-1,z,CHALK);
            put(13,0,z,GATE);
            boolean wet=z==16;
            if(wet)put(13,0,z,GATE.defaultBlockState().setValue(WET,true));
            for(int x=14;x<=26;x++){
                put(x,0,z,CHANNEL.defaultBlockState().setValue(WET,wet));
                for(int side:new int[]{-1,1}){
                    put(x,0,z+side,CHALK);
                    if(x%3==0)continue;
                    Block crop=z==8 || z==16 && side<0 ? CACTUS : REED;
                    int age=z==16 ? 1 : x%4==0 ? 2 : 3;
                    put(x,1,z+side,crop.defaultBlockState().setValue(AGE,age));
                }
            }
        }
    }
}
