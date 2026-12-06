package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** A gatehouse and a furnished hall made from ordinary blocks in a disposable flat world. */
public class YardClientTests implements FabricClientGameTest {
    private static final int FLOOR=226;
    private static final Direction N=Direction.NORTH,S=Direction.SOUTH,E=Direction.EAST,W=Direction.WEST;
    private record Site(ServerLevel l,int dx,int dz,String prefix) {
        BlockPos at(int x,int y,int z) { return new BlockPos(x+dx,FLOOR+y,z+dz); }
        void put(int x,int y,int z,BlockState s) { l.setBlock(at(x,y,z),s,Block.UPDATE_CLIENTS); }
        void put(int x,int y,int z,Block b) { put(x,y,z,b.defaultBlockState()); }
        void put(int x,int y,int z,String k) { put(x,y,z,k,S); }
        void put(int x,int y,int z,String k,Direction f) {
            BlockState s=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(prefix+k)).defaultBlockState();
            if (s.isAir()) throw new AssertionError(k);
            var face=BlockStateProperties.HORIZONTAL_FACING;
            if (s.hasProperty(face)) s=s.setValue(face,f);
            l.setBlockAndUpdate(at(x,y,z),Block.updateFromNeighbourShapes(s,l,at(x,y,z)));
        }
        void fill(int x,int y,int z,int X,int Y,int Z,String k) {
            var s=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(prefix+k)).defaultBlockState();
            if (s.isAir()) throw new AssertionError(k);
            for(var p:BlockPos.betweenClosed(at(x,y,z),at(X,Y,Z))) l.setBlock(p,s,Block.UPDATE_CLIENTS);
        }
        void gate(int x,int y,int z,boolean open) {
            var s=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("citadel_gate")).defaultBlockState()
                    .setValue(DoorBlock.OPEN,open);
            put(x,y,z,s);
            put(x,y+1,z,s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
        void pine(int x,int z,int h) {
            for (int y=1;y<=h;y++) {
                int r=Math.min(3,(h-y+2)/2);
                if (y>2 && (h-y)%3!=2) for(int a=-r;a<=r;a++) for(int b=-r;b<=r;b++) {
                    if(Math.abs(a)+Math.abs(b)>r+1) continue;
                    put(x+a,y,z+b,Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true));
                }
                if (y<h) put(x,y,z,Blocks.SPRUCE_LOG);
            }
        }
    }

    // A plain block list for reproducing each example layer by layer. Never export player worlds.
    private static void plan(String name,Site t,int x,int z,int X,int Y,int Z) {
        var lines=new ArrayList<String>();
        for(var p:BlockPos.betweenClosed(t.at(x,0,z),t.at(X,Y,Z))) {
            var state=t.l.getBlockState(p);
            if(!state.isAir()) lines.add((p.getX()-t.dx)+" "+(p.getY()-FLOOR)+" "+(p.getZ()-t.dz)+" "+state);
        }
        try {
            java.nio.file.Files.write(java.nio.file.Path.of("yard-"+name+".txt"),lines);
        } catch(java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static void tower(Site t,int x,boolean tall) {
        int height=tall?12:9;
        for(int y=1;y<=height;y++) for(int a=-3;a<=3;a++) for(int z=-6;z<=0;z++) {
            if(Math.abs(a)!=3 && z!=-6 && z!=0 && y%4!=0 && y!=height) continue;
            t.put(x+a,y,z,y<=2?"basalt":y%4==0?"honey":Math.floorMod(7*a+5*z+y,11)<2?"flint":"ashlar");
        }
        for(int y=1;y<=2;y++)t.put(x,y,-6,Blocks.AIR);
        for(int y=1;y<=height;y++)t.put(x-2,y,-4,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,E));
        for(int y=3;y<height;y+=4) {
            for(int a:new int[]{-1,1}) t.put(x+a,y,0,"slit");
            for(int z:new int[]{-2,-4}) for(int s:new int[]{-1,1}) t.put(x+s*3,y,z,"slit",s>0?E:W);
        }
        t.put(x,6,1,tall?"stag_banner":"swan_banner");
        for(int a=-3;a<=3;a+=2) {
            t.put(x+a,height,1,"corbel");
            t.put(x+a,height+1,1,"merlon");
            t.put(x+a,height+1,-7,"merlon");
            for(int s:new int[]{-1,1}) {
                t.put(x+4*s,height,a-3,"corbel",s>0?E:W);
                t.put(x+4*s,height+1,a-3,"merlon",s>0?E:W);
            }
        }
        for(int a=-4;a<=4;a++) for(int z=-7;z<=1;z++) {
            if(Math.abs(a)!=4 && z!=-7 && z!=1)continue;
            t.put(x+a,height,z,"honey");
            t.put(x+a,height-1,z,"corbel",z==1?S:z==-7?N:a<0?W:E);
        }
        if(tall) {
            t.fill(x-2,height+1,-5,x+2,height+3,-1,"cross");
            for(int y=1;y<=3;y++)for(int a=-1;a<=1;a++)for(int z=-4;z<=-2;z++)
                t.put(x+a,height+y,z,Blocks.AIR);
            for(int y=1;y<=2;y++)t.put(x,height+y,-1,Blocks.AIR);
            t.put(x,height+3,-1,"oriel");
            for(int y=1;y<=2;y++)t.put(x-2,height+y,-4,Blocks.AIR);
            for(int n=0;n<4;n++) {
                int r=3-n;
                t.fill(x-r,height+4+n,-3-r,x+r,height+4+n,-3+r,"slate");
                for(int a=-r;a<=r;a++) {
                    t.put(x+a,height+4+n,-3-r-1,"slate_stairs",S);
                    t.put(x+a,height+4+n,-3+r+1,"slate_stairs",N);
                    t.put(x-r-1,height+4+n,a-3,"slate_stairs",E);
                    t.put(x+r+1,height+4+n,a-3,"slate_stairs",W);
                }
            }
            t.put(x,height+8,-3,"spire");
        } else {
            for(int a:new int[]{-2,2}) t.fill(x+a,height+1,-3,x+a,height+4,-3,"stud");
            t.fill(x-2,height+4,-3,x+2,height+4,-3,"stud");
            t.put(x,height+3,-3,"bell");
            for(int a=-3;a<=3;a++)for(int z=-4;z<=-2;z++)
                t.put(x+a,height+7-Math.abs(a),z,a==0?"pantile_ridge":"pantile_stairs",a==0?S:a<0?E:W);
        }
    }

    private static void castle(Site t) {
        for(int x=-26;x<=26;x++)for(int z=-23;z<=26;z++) {
            t.put(x,-1,z,Blocks.STONE);
            t.put(x,0,z,Math.abs(x)<4?Blocks.GRAVEL:Blocks.GRASS_BLOCK);
            if (z>2 && z<8 && Math.abs(x)>2)t.put(x,0,z,Blocks.WATER);
        }
        for(int x=-17;x<=17;x++)for(int z=-19;z<=-13;z++) {
            t.fill(x,1,z,x,5,z,"stud");
            t.put(x,6+Math.min(z+19,-13-z),z,z==-16?"slate_ridge":"slate_stairs",z==-16?E:z< -16?S:N);
            if(z==-13 && x%3==0)t.put(x,3,z,"oriel");
        }
        tower(t,-7,true);
        tower(t,7,false);
        t.fill(-3,1,-4,3,6,-1,"ashlar");
        for(int x=-1;x<=1;x++) {
            for(int y=1;y<=3;y++)for(int z=-4;z<=0;z++)t.put(x,y,z,Blocks.AIR);
            t.gate(x,1,-2,false);
            t.put(x,3,-2,"basalt");
            t.put(x,4,0,x==0?"key":x<0?"arch_left":"arch_right");
            t.put(x,4,-1,x==0?"key":x<0?"arch_right":"arch_left",N);
        }
        for(int s:new int[]{-1,1}) {
            int x=2*s;
            t.put(x,1,0,"foot");t.put(x,2,0,"shaft");t.put(x,3,0,"shaft");t.put(x,4,0,"crown");
            t.put(x,3,1,"sconce");
            for(int z=-9;z<=-5;z++)t.fill(s*3,1,z,s*3,5,z,"ashlar");
            t.put(x,1,2,"basalt");t.put(x,2,2,"griffin");
            for(int z=3;z<=8;z++) t.put(x,1,z,"ashlar_wall");
            t.put(x,1,9,"basalt");t.put(x,2,9,"brazier");
            for(int a=11;a<=21;a++) {
                t.fill(s*a,1,-5,s*a,5,-5,"ashlar");
                if(a%2==1)t.put(s*a,6,-5,"merlon");
            }
            for(int i=0;i<4;i++)t.pine(s*(14+i*4),-9-i%2*4,10+i*2);
            t.pine(15*s,1,10); t.pine(20*s,0,16);
        }
        t.fill(-3,5,0,3,5,0,"honey");
        t.put(0,5,0,"rose");
        t.fill(-3,6,0,3,6,0,"ashlar");
        for(int x=-3;x<=3;x+=2)t.put(x,7,0,"merlon");
        t.fill(-4,6,-9,4,11,-5,"stud");
        for(int x=-3;x<=3;x++)for(int y=7;y<=10;y++)for(int z=-8;z<=-6;z++)t.put(x,y,z,Blocks.AIR);
        for(int s:new int[]{-1,1}) {
            for(int z=-9;z<=-5;z++)for(int y=12;y<15-Math.abs(z+7);y++)t.put(4*s,y,z,"cross");
            for(int y=1;y<=5;y++)t.put(s*4,y,-9,"ashlar");
            for(int y=7;y<=8;y++) {
                t.put(s*4,y,-7,Blocks.AIR);
                t.put(s*4,y,-6,Blocks.AIR);
                t.put(s*4,y,-5,Blocks.AIR);
            }
            for(int z=-6;z<=-4;z++)t.put(s*4,6,z,"ashlar");
            // A rear gallery links the upper room to both tower ladders.
            for(int x=4;x<=6;x++)t.put(s*x,6,-7,"ashlar");
            for(int y=7;y<=9;y++)t.put(s*6,y,-6,Blocks.AIR);
            for(int z=-5;z<=-4;z++)t.put(s*6,8,z,Blocks.AIR);
            t.put(s*6,5,-5,"ashlar");
            t.put(s*6,6,-6,"ashlar");
            t.put(s*6,5,-4,"ashlar_stairs",N);
            t.put(s*6,7,-5,Blocks.AIR);
            t.put(s*6,7,-4,Blocks.AIR);
        }
        for(int x=-4;x<=4;x++) {
            if(x%2==0)t.put(x,9,-5,"cross");
            else {
                t.put(x,9,-5,"oriel");t.put(x,8,-4,"sun_banner");
            }
            for(int z=-10;z<=-4;z++)t.put(x,12+Math.min(z+10,-4-z),z,z==-7?"pantile_ridge":"pantile_stairs",z==-7?E:z< -7?S:N);
            t.put(x,11,-5,"honey");
        }
        for(int y=1;y<=5;y++) t.put(0,y,-9,Blocks.DARK_OAK_LOG);
        for(int x=-2;x<=2;x++)for(int z=2;z<=9;z++)t.put(x,0,z,Blocks.SPRUCE_PLANKS);
        for(int s:new int[]{-1,1}) {
            for(int x=4;x<=12;x++) for(int z=1;z<=2;z++) {
                t.put(s*x,1,z,Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true));
                if((x+z)%3==0)t.put(s*x,2,z,Blocks.CARPET.red());
            }
            for(int y=1;y<=7;y++) {
                for(int x:new int[]{4,10})t.put(s*x,y,1,y%3==0?"honey":"ashlar");
                if(y>=5)t.put(s*3,y,-1,"cross");
            }
            for(int x:new int[]{6,8}) {
                t.put(s*x,6,1,"sconce");
                t.put(s*x,4,1,"corbel");
            }
            t.put(s*7,4,1,"oriel");
            for(int y=5;y<=7;y++)t.put(s*7,y,1,s<0?"stag_banner":"swan_banner");
            for(int z:new int[]{3,8})t.put(s*2,0,z,Blocks.STRIPPED_SPRUCE_LOG);
            for(int a=10;a<=21;a+=3)t.pine(s*a,-17,13+a%6);
        }
    }

    private static void hall(Site t) {
        for(int x=-6;x<=6;x++)for(int z=-5;z<=10;z++) {
            t.put(x,0,z,Blocks.DARK_OAK_PLANKS);
            t.put(x,7,z,Blocks.SPRUCE_PLANKS);
            if(Math.abs(x)==6 || z==-5 || z==10 && Math.abs(x)>1)t.fill(x,1,z,x,6,z,"ashlar");
            if(Math.abs(x)==6 && z%3==0)t.put(x,3,z,"oriel",x>0?W:E);
            if(z==-5 && x%2==0)t.put(x,4,z,"stag_glass");
        }
        for(int x:new int[]{-4,4})for(int z=-4;z<=8;z+=4) {
            t.put(x,1,z,"foot");
            for(int y=2;y<6;y++)t.put(x,y,z,"shaft");
            t.put(x,6,z,"crown");
            for(int i=-3;i<=3;i++)t.put(i,6,z,Blocks.DARK_OAK_LOG);
            t.put(0,5,z,"chandelier");
            t.put(x,3,z+1,"sconce");
        }
        for(int x=-3;x<=3;x++)t.put(x,1,-3,"honey");
        t.put(0,2,-3,"throne");t.put(0,3,-3,"crest");
        for(int x:new int[]{-2,2}) {
            t.put(x,2,-3,"hound");t.put(x,4,-4,"stag_banner");t.put(x,3,-4,"stag_banner");t.put(x,5,-4,"stag_banner");
            t.put(x,5,0,"stag_pennon");t.put(x,5,4,"stag_pennon");
            for(int z=0;z<7;z++) {
                t.put(x,1,z,"table",x<0?E:W);
                t.put(x,2,z,new String[]{"candles","place","bread","roast","goblets","ewer","candles"}[z]);
                if(z%2==1)t.put(x+Integer.signum(x),1,z,"chair",x<0?E:W);
            }
        }
        for(int z=-2;z<10;z++)t.put(0,1,z,"stag_runner");
        t.put(-5,1,-1,"desk");t.put(-5,2,-1,"book");t.put(-5,1,-2,"scrolls");
        t.put(5,1,-2,"coffer");t.put(5,1,-1,"harp");
    }

    private static void mill(Site t) {
        t.fill(-23,0,-20,23,0,27,"paving");
        for(int x=-12;x<=12;x++)for(int z=-12;z<=0;z++) {
            if(x%4==0 && z%4==0 && !(x==0 && (z==-4 || z==0))) {
                t.put(x,1,z,"shoe");
                for(int y=2;y<=8;y++)t.put(x,y,z,"column");
            }
            if(Math.abs(x)==12 || z==0 || z==-12) {
                for(int y=1;y<=8;y++) {
                    String k=y==1?"clinker":y==3 || y==8?"buff":"kiln";
                    if(x%4!=0 && z==0 && y>=4 && y<=6)k="verdigris";
                    if(Math.abs(x)==12 && z%4!=0 && y>=4 && y<=6)k="sash";
                    if(Math.abs(x)<2 && z==0 && y<=5)continue;
                    t.put(x,y,z,k,Math.abs(x)==12?E:S);
                }
                if(z==0)t.put(x,9,0,"cornice");
            }
            if(x!=0 && x%4==0 && z==0) {
                t.fill(x,1,1,x,8,1,"pier");
                t.put(x,1,1,"base");t.put(x,8,1,"cap");
                t.put(x,5,2,"wall_light");
            }
            if(z%4==0)t.put(x,8,z,"truss");
            if(z==0)t.put(x,8,z,"buff");
            t.put(x,9,z,"siding");
            if(z<0 && Math.floorMod(z,4)==2) {
                t.put(x,9,z,"saw",N);
                t.put(x,10,z,"verdigris");
                t.put(x,11,z,"siding");
            }
            if(z<0 && Math.floorMod(z,4)==1) {
                t.put(x,10,z,"saw",N);
                t.put(x,11,z,"siding");
            }
            if(z<0 && Math.floorMod(z,4)==0)t.put(x,10,z,"saw",N);
        }
        for(int x=-11;x<=11;x+=4) {
            t.put(x,7,0,"arch_left");t.put(x+1,7,0,"arch_centre");t.put(x+2,7,0,"arch_right");
            t.put(x,7,-1,"arch_right",N);t.put(x+1,7,-1,"arch_centre",N);t.put(x+2,7,-1,"arch_left",N);
        }
        for(int s:new int[]{-1,1}) {
            t.fill(s*2,1,0,s*2,6,0,"kiln");
            t.put(s*2,1,2,"bollard");t.put(s*2,1,5,"bollard");
            for(int z=1;z<13;z++)t.put(s*2,0,z,s<0?"left_stripe":"right_stripe");
            for(int x=4;x<12;x++)t.put(x*s,0,2,"drain",E);
            for(int x=5;x<12;x++) {
                t.put(x*s,5,-3,"deck");
                t.put(x*s,6,-3,"rail");
            }
            for(int x=13;x<=20;x++)t.put(x*s,1,0,"clinker_wall");
        }
        for(int x=-1;x<=1;x++) {
            t.put(x,6,0,"oxide");
            var shutter=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("millworks_shutter"));
            var st=shutter.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,E);
            var p=t.at(x,5,0);
            t.l.setBlockAndUpdate(p,st);
            shutter.setPlacedBy(t.l,p,st,null,new net.minecraft.world.item.ItemStack(shutter));
            t.l.setBlockAndUpdate(t.at(x,6,0),Blocks.REDSTONE_BLOCK.defaultBlockState());
            t.put(x,6,-1,"oxide");
            t.put(x,6,1,"oxide");
        }
        for(int i=0;i<2;i++) {
            int x=i==0?-9:9,h=i==0?19:15;
            t.fill(x-1,1,-11,x+1,h,-9,"kiln");
            for(int y:new int[]{h-6,h-4,h})t.fill(x-1,y,-11,x+1,y,-9,y==h?"clinker":"buff");
            t.put(x,h,-10,Blocks.CAMPFIRE);
            for(int a:new int[]{-1,1}) {
                t.put(x+a,h+1,-10,"clinker_wall");t.put(x,h+1,-10+a,"clinker_wall");
            }
        }
        for(int x=-3;x<=3;x++) {
            t.put(x,1,-7,"bench");
            t.put(x,2,-7,new String[]{"spool","drawing","clipboard","spool","drawing","spool","drawing"}[x+3]);
            t.fill(x,1,-8,x,5,-8,"ivory");
            t.put(x,2,-8,"jade");
            t.put(x,5,-8,"jade");
            if(x%3==0)t.put(x,5,-7,"wall_light");
        }
        for(int x:new int[]{-4,4}) {
            t.put(x,1,-7,"cabinet");t.put(x,2,-7,"locker");t.put(x,3,-7,"locker");
        }
        t.put(-3,3,-7,"shift");t.put(3,3,-7,"clock");
        t.put(0,2,-7,"clipboard");t.put(-1,2,-7,"drawing");t.put(1,2,-7,"spool");
        for(int i=0;i<3;i++) {
            String k=new String[]{"battery_box","fluid_tank","millworks_locker"}[i];
            t.put(i-1,3,-8,BuiltInRegistries.BLOCK.getValue(Jugcraft.id(k)));
            t.put(i-1,3,-7,new String[]{"energy_meter","tank_meter","stock_meter"}[i]);
            t.put(i-1,3,-9,"ivory");
            t.l.setBlockAndUpdate(t.at(i-1,4,-9),Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING,N));
            t.l.setBlockAndUpdate(t.at(i-1,4,-10),Blocks.REDSTONE_BLOCK.defaultBlockState());
            t.put(i-1,4,-8,"ivory");
            t.put(i-1,4,-7,new String[]{"red_beacon","amber_beacon","green_beacon"}[i]);
        }
        YardGameTests.fillMeters(t.l,t.at(-1,3,-8));
        for(int x:new int[]{-6,0,6})for(int z:new int[]{-4,-8}) {
            t.put(x,8,z,"beam");
            t.put(x,7,z,"drop_light");
        }
        for(int x:new int[]{-8,8}) {
            int s=Integer.signum(x);
            for(int a=0;a<7;a++) {
                t.put(x-3+a,0,7,"paving");
                t.put(x-3+a,1,7,Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true));
                if(a%3==0)t.put(x-3+a,1,6,"bollard");
            }
            t.pine(17*s,-5,13);
            t.pine(21*s,-11,16);
            for(int z=-12;z<=0;z++)t.put(s*13,8,z,"gutter",s>0?E:W);
            for(int a=0;a<3;a++) {
                t.put(x-1+a,1,1,Blocks.BARREL);
                t.put(x-1+a,2,1,a==1?"spool":"cabinet");
            }
            t.put(x,1,3,"spool");t.put(x+1,1,3,"spool");t.put(x,1,4,Blocks.BARREL);
        }
    }

    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc->{
            int keep=0,mill=0,shop=0,sun=0;
            for(var id:BuiltInRegistries.BLOCK.keySet()) {
                if(!id.getNamespace().equals("jugcraft"))continue;
                if(id.getPath().startsWith("citadel_"))keep++;
                else if(id.getPath().startsWith("millworks_"))mill++;
                else if(id.getPath().startsWith("patternshop_"))shop++;
                else if(id.getPath().startsWith("sunline_"))sun++;
                else continue;
                for(var state:BuiltInRegistries.BLOCK.getValue(id).getStateDefinition().getPossibleStates()) {
                    var parts=new ArrayList<BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0),parts);
                    // Vanilla includes a theoretical wall with no post and no arms.
                    if (state.getBlock() instanceof WallBlock && !state.getValue(WallBlock.UP)
                            && WallBlock.PROPERTY_BY_DIRECTION.values().stream().allMatch(p->
                            state.getValue(p)==net.minecraft.world.level.block.state.properties.WallSide.NONE)) continue;
                    if(parts.isEmpty())throw new AssertionError(state);
                }
            }
            if(keep!=80 || mill!=120 || shop!=40 || sun!=44)throw new AssertionError(keep+" / "+mill+" / "+shop+" / "+sun);
        });
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 0 235 25 180 0");
            world.getConnection().waitForChunksRender();
            host.runCommand("weather clear");
            host.runCommand("time set 3100");
            host.runOnServer(s->castle(new Site(s.overworld(),0,0,"citadel_")));
            int old=c.computeOnClient(mc->mc.options.fov().get());
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                c.runOnClient(mc->mc.options.fov().set(50));
                host.runCommand("tp @p 8 234 25 164 2");
                c.waitTicks(16);
                world.getConnection().waitForChunksRender();
                c.takeScreenshot("three_banners");
                host.runCommand("tp @p 0.5 227.7 11 180 -6");
                c.waitTicks(13);
                c.takeScreenshot("lift_gate");
                host.runCommand("tp @p 0 228 63 180 3");
                world.getConnection().waitForChunksRender();
                host.runOnServer(s->hall(new Site(s.overworld(),0,56,"citadel_")));
                host.runCommand("tp @p 0.5 227.7 64.9 180 7");
                c.waitTicks(18);
                world.getConnection().waitForChunksRender();
                c.takeScreenshot("great_hall");
                host.runCommand("tp @p -0.4 227.1 59.85 135 29");
                c.waitTicks(16);
                c.takeScreenshot("banquet");
                host.runCommand("tp @p 12 231 121 155 -3");
                world.getConnection().waitForChunksRender();
                host.runOnServer(s->mill(new Site(s.overworld(),0,96,"millworks_")));
                c.waitTicks(30);
                world.getConnection().waitForChunksRender();
                c.takeScreenshot("mill");
                host.runCommand("tp @p 4.5 228.1 107 161 -7");
                c.waitTicks(15);
                c.takeScreenshot("loading_bay");
                host.runCommand("tp @p 0.6 227.45 94.8 180 3");
                c.waitTicks(16);
                c.takeScreenshot("shop_floor");
                host.runCommand("tp @p 0.5 227.85 91.9 180 -3");
                c.waitTicks(12);
                c.takeScreenshot("meter_bank");
                host.runOnServer(s->{
                    plan("gate",new Site(s.overworld(),0,0,"citadel_"),-11,-10,11,20,9);
                    plan("hall",new Site(s.overworld(),0,56,"citadel_"),-6,-5,6,7,10);
                    plan("factory",new Site(s.overworld(),0,96,"millworks_"),-13,-12,13,20,12);
                });
            } finally {
                c.runOnClient(mc->mc.options.fov().set(old));
                c.getInput().pressKey(o->o.keyToggleGui);
            }
        }
    }
}
