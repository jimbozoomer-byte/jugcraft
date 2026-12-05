package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.test.HearthReview.photo;
import static net.minecraft.core.Direction.*;

/** One complete build for checking silhouettes, paired doors, daylight, matching corners and night lighting. */
public final class SunlineReview implements FabricClientGameTest {
    private record Hall(ServerLevel l) {
        BlockPos p(int x,int y,int z){return new BlockPos(x,100+y,z);}
        void put(int x,int y,int z,BlockState s){
            var pos=p(x,y,z);
            l.setBlockAndUpdate(pos,Block.updateFromNeighbourShapes(s,l,pos));
        }
        void at(int x,int y,int z,String k){at(x,y,z,k,NORTH);}
        void at(int x,int y,int z,String k,Direction f){
            if(k.startsWith("patternshop_")||k.startsWith("millworks_")){
                put(x,y,z,PatternShopGameTests.part(k.startsWith("patternshop_")?k.substring("patternshop_".length()):k,f));
                return;
            }
            put(x,y,z,SunlineGameTests.part(k,f));
        }
        void van(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
        void door(int x,int z,boolean left){
            var s=SunlineGameTests.part("door",NORTH).setValue(DoorBlock.HINGE,left?DoorHingeSide.LEFT:DoorHingeSide.RIGHT);
            // Write both before asking either half to check for its neighbour.
            l.setBlock(p(x,0,z),s,Block.UPDATE_CLIENTS);
            put(x,1,z,s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
        void sign(int x,int y,int z,int n){
            var s=SunlineGameTests.part("number",NORTH);
            put(x,y,z,s.setValue((IntegerProperty)s.getBlock().getStateDefinition().getProperty("bay"),n));
        }
        void apron(){
            for(int x=-23;x<=23;x++)for(int z=-15;z<=18;z++){
                boolean inside=Math.abs(x)<=17 && z>=0 && z<=14;
                Block b=inside?(x<-3?Blocks.SMOOTH_SANDSTONE:Blocks.POLISHED_ANDESITE):Blocks.CONCRETE.gray();
                if(!inside && z>=-5 && (x<4||z>0))b=Blocks.SMOOTH_STONE;
                if(z<0 && (x==4||x==10||x==16) && z%4!=-3)b=Blocks.CONCRETE.yellow();
                if(z==-7 && x<3 && x>-4 || z==-9 && x<3 && x>-4)b=Blocks.CONCRETE.white();
                if(inside && (x==-3||x==3||z==1||z==13))b=Blocks.DEEPSLATE_TILES;
                van(x,-1,z,b);
            }
            for(int x:new int[]{-14,-8,19}){
                for(int i=-2;i<=2;i++){
                    at(x+i,0,-4,"planter");
                }
            }
            for(int x:new int[]{4,10,16})at(x,0,-1,"millworks_bollard");
        }
        void shell(){
            for(int x=-17;x<=17;x++)for(int z=0;z<=14;z++){
                boolean side=Math.abs(x)==17,front=z==0,end=z==14;
                boolean returnEnd=side&&(front||end);
                Direction f=front?NORTH:end?SOUTH:x<0?WEST:EAST;
                if(returnEnd)f=front?(x<0?WEST:NORTH):(x<0?SOUTH:EAST);
                boolean post=side?(z==0||z==7||z==14):(Math.abs(x)==4||Math.abs(x)==10||Math.abs(x)>=16);
                if(side||front||end)for(int y=0;y<=7;y++){
                    String k=switch(y) {
                        case 0 -> "graphite";
                        case 1 -> "lagoon";
                        case 6 -> returnEnd?"arc":"stripe";
                        case 7 -> "milk";
                        default -> post?"milk":end&&x<0?"reed":"view";
                    };
                    if(returnEnd && y>=2 && y<=5)k="bend";
                    if(front&&x>=5&&x<=15&&x!=10&&y<5)continue;
                    if(front&&Math.abs(x)<=3&&y<6)continue;
                    if(front&&x<0&&!post&&y==5)k="vent";
                    at(x,y,z,k,f);
                }
                if(!side&&!front&&!end){
                    boolean glass=z>=3&&z<=11&&(x>=-15&&x<=-6||x>=6&&x<=15);
                    at(x,7,z,glass?(x<0?"roof":"wire"):"skin");
                    if(z==3||z==11)at(x,6,z,"truss");
                    if((z==3||z==11)&&Math.abs(x)%3!=0)at(x,5,z,"strip");
                    if((x==-4||x==4)&&z!=3&&z!=11)at(x,6,z,"tie",EAST);
                }
            }
            for(int x:new int[]{-16,-4,4,16})for(int z:new int[]{3,11}){
                for(int y=0;y<=5;y++)at(x,y,z,"pier");
                int a=x<0?1:-1;
                at(x+a,5,z,"brace",a==1?NORTH:SOUTH);
                at(x,5,z,"pier");
            }
            for(int x=-15;x<=-5;x++)at(x,5,-1,"shade");
            for(int x:new int[]{-16,-10,-4}){
                for(int y=2;y<6;y++)at(x,y,-1,"fin");
                at(x,1,-1,"lamp");
            }
            for(int z=2;z<13;z++)at(-18,1,z,"sill",WEST);
            for(int x:new int[]{4,10,16})at(x,3,-1,"lamp");
            for(int x:new int[]{7,13}){
                sign(x,5,-1,x==7?1:2);
                if(x==7)van(x+1,5,0,Blocks.REDSTONE_BLOCK);
                put(x+1,5,-1,SunlineGameTests.part("lane",NORTH).setValue(BlockStateProperties.LIT,x==7));
                for(int i=-2;i<=2;i++)at(x+i,4,0,"graphite");
            }
        }
        void tower(){
            for(int x=-3;x<=3;x++){
                for(int z=-2;z<=3;z++){
                    int height=15-Math.max(0,Math.abs(x)-1)*2;
                    for(int y=0;y<=height;y++){
                        if(y<7&&z>-2&&Math.abs(x)<3)continue;
                        if(y<7&&z>=0)continue;
                        if(y<7&&z==-2&&x>=-1&&x<=0&&y<2)continue;
                        if(y>=8&&y<height&&z>-2&&z<3&&Math.abs(x)<1)continue;
                        String k=y==0?"graphite":y==6?"stripe":y==height?"lagoon":"milk";
                        if(z==-2&&Math.abs(x)<3&&y<3)k=y==0?"lagoon":"view";
                        if(z==-2&&x==0&&y>=5&&y<height)k="graphite";
                        if(z==-2&&Math.abs(x)==1&&y>=6&&y<height)k="lagoon";
                        if(y==7&&z<=0)k="milk";
                        at(x,y,z,k);
                    }
                }
                for(int z=-5;z<=-3;z++)at(x,3,z,z==-5&&Math.abs(x)==3?"tip":"porch",x==-3?WEST:NORTH);
            }
            door(-1,-2,true);door(0,-2,false);
            for(int x:new int[]{-3,3})at(x,2,-3,"lamp");
            for(int x:new int[]{-2,2})for(int y=7;y<=12;y++)at(x,y,-3,"fin");
            for(int x:new int[]{-1,1})for(int y=6;y<=10;y++)at(x,y,-3,"tube");
            var dial=(MultiDecorationBlock)BuiltInRegistries.BLOCK.getValue(Jugcraft.id("meridian_tower_clock"));
            var clock=dial.defaultBlockState().setValue(MultiDecorationBlock.FACING,NORTH);
            l.setBlockAndUpdate(p(1,11,-3),clock);
            dial.setPlacedBy(l,p(1,11,-3),clock,null,net.minecraft.world.item.ItemStack.EMPTY);
            at(0,5,-3,"wings");
            for(int x:new int[]{-4,4})for(int z=0;z<=3;z++){
                for(int y=8;y<=10;y++)at(x,y,z,z==0||z==3?"lagoon":"reed",x>0?EAST:WEST);
                at(x,11,z,"skin");
            }
            for(int x:new int[]{-3,3})for(int y=8;y<=10;y++)for(int z=1;z<=2;z++)at(x,y,z,"graphite");
            for(int y=16;y<=18;y++)at(0,y,0,"tower");
            for(int x:new int[]{-1,1})for(int y=16;y<=17;y++)at(x,y,0,"pier");
            van(0,19,0,Blocks.IRON_BARS);
        }
        void dispatch(){
            for(int x=-15;x<=-5;x++){
                if(x!=-6)for(int y=0;y<=3;y++)at(x,y,10,y<2?"lagoon":y==2?"stripe":"milk");
                if(x<=-8)at(x,0,7,x==-15||x==-8?"cabinet":"counter");
                if(x<=-8)at(x,4,10,"louver");
            }
            for(int x:new int[]{-14,-13,-12,-9,-8,-7})at(x,0,2,"chair",SOUTH);
            for(int x:new int[]{-14,-11,-8})at(x,2,9,"lamp");
            at(-11,3,9,"clock");at(-15,1,7,"board");
            at(-12,1,7,"patternshop_bell");at(-9,1,7,"patternshop_plan");
            for(int x=-15;x<=-6;x++)for(int z=4;z<=5;z++)van(x,0,z,Blocks.CARPET.cyan());
            for(int x=-2;x<=2;x++)at(x,0,10,"counter");
            at(0,1,10,"board");
            for(int x:new int[]{-2,2})at(x,1,10,"patternshop_plan");
            for(int x=5;x<=15;x++){
                at(x,0,12,x%3==0?"cabinet":"patternshop_bench");
                at(x,1,12,x%3==0?"patternshop_flask":"patternshop_gear");
                if(x%2==0)at(x,2,13,"lamp");
            }
            for(int z=4;z<=8;z++){
                at(7,0,z,"patternshop_roller",EAST);
                at(13,0,z,"patternshop_pallet");
            }
            at(7,0,3,"patternshop_cart");
            at(14,0,6,"patternshop_cart");
        }
        void build(){
            apron();shell();tower();dispatch();
            var id=Jugcraft.id("sunline_dispatch");
            var templates=l.getStructureTemplateManager();
            templates.getOrCreate(id).fillFromWorld(l,p(-23,-1,-15),new Vec3i(47,21,34),false,java.util.List.of());
            if(!templates.save(id))throw new AssertionError("Cannot save dispatch hall");
        }
    }

    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            var server=w.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 0 103 -8");
            server.runCommand("time set 3000");
            server.runCommand("weather clear");
            w.getConnection().waitForChunksRender();
            server.runOnServer(s->new Hall(s.overworld()).build());
            // Continue the street beyond the exported plot for the exterior views.
            server.runCommand("fill -79 98 -65 79 98 68 minecraft:grass_block");
            server.runCommand("fill -75 99 -22 75 99 -16 minecraft:gray_concrete");
            for(int x:new int[]{-51,-39,-31,31,39,51})for(int z:new int[]{-12,2,15}){
                server.runCommand("setblock "+x+" 98 "+z+" minecraft:grass_block");
                server.runCommand("place feature minecraft:oak "+x+" 99 "+z);
            }
            c.getInput().pressKey(InputConstants.KEY_F1);
            int fov=c.computeOnClient(mc->mc.options.fov().get());
            try{
                c.runOnClient(mc->mc.options.fov().set(47));
                photo(c,w,"terminal",19,108,-27,0,107,2);
                c.runOnClient(mc->mc.options.fov().set(67));
                photo(c,w,"entry",-6,101,-11,0,104,-1);
                photo(c,w,"lobby",-5,100,3,-11,101.4,7);
                photo(c,w,"hangar",5,101,1,13,104,10);
                c.runOnClient(mc->mc.options.fov().set(49));
                photo(c,w,"roof",-22,116,-16,-1,105,5);
                c.runOnClient(mc->mc.options.fov().set(67));
                photo(c,w,"glass",-12,101,-5,-8,103,1);
                server.runCommand("time set midnight");
                c.runOnClient(mc->mc.options.fov().set(46));
                photo(c,w,"avenue",-20,106,-29,0,107,1);
                c.runOnClient(mc->mc.options.fov().set(67));
                photo(c,w,"bays",12,100,-9,8,103,0);
                server.runOnServer(s->WorkshopTemplateChecks.copy(s.overworld(),"sunline_dispatch",new BlockPos(-23,99,-15)));
            }finally{c.runOnClient(mc->mc.options.fov().set(fov));c.getInput().pressKey(InputConstants.KEY_F1);}
        }
    }
}
