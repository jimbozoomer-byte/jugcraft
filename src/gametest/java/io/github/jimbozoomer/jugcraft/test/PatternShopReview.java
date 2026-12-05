package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.PantryShelfBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.test.PatternShopGameTests.*;
import static io.github.jimbozoomer.jugcraft.test.CastingGameTests.*;
import static io.github.jimbozoomer.jugcraft.test.HearthReview.photo;
import static io.github.jimbozoomer.jugcraft.workshop.WorkshopBlockEntity.*;
import static net.minecraft.core.Direction.*;

/** Open-front demonstration bay in an isolated flat world. The saved template belongs to that world only. */
public final class PatternShopReview implements FabricClientGameTest {
    private record Bay(ServerLevel l) {
        void at(int x,int y,int z,String key){at(x,y,z,key,NORTH);}
        void at(int x,int y,int z,String key,Direction f){
            l.setBlockAndUpdate(new BlockPos(x,y+100,z),part(key,f));
        }
        void build(){
            for(int x=-15;x<=15;x++)for(int z=-12;z<=8;z++){
                at(x,-1,z,z==-5||x%6==0?"engineer":"firebrick");
                if(z==8 || Math.abs(x)==15 && z>=-5)for(int y=0;y<9;y++){
                    boolean pier=z==8?x%5==0:(z+5)%4==0;
                    String wall=pier?"engineer":y<2?"millworks_kiln":y<=6?"millworks_sash":"firebrick";
                    at(x,y,z,wall,z==8?NORTH:x>0?WEST:EAST);
                }
                if(z>=-5 && (z==-5||z==7||x%5==0))at(x,9,z,"engineer");
                else if(z>=-5)l.setBlockAndUpdate(new BlockPos(x,109,z),Blocks.GLASS.defaultBlockState());
            }
            // Steel gantry uprights carry the runway back into the roof trusses.
            for(int x:new int[]{-15,15})for(int y=0;y<=8;y++)at(x,y,-2,"engineer");
            for(int x=-10;x<=10;x+=5) {
                at(x,4,7,"lamp");
                at(x,3,7,"fan");
                for(int z=-5;z<=7;z++)at(x,8,z,"millworks_beam",EAST);
            }
            for(int x=-14;x<=14;x++){
                at(x,1,7,"millworks_cornice");
                if(x%5!=0)at(x,7,7,"millworks_cornice");
            }
            for(int x=-14;x<=14;x+=5)if(x!=6)at(x,0,6,"pallet");
            for(int side:new int[]{-1,1})for(int z=-5;z<=3;z+=4)at(side*14,3,z,"lamp",side>0?WEST:EAST);
            for(int x=-14;x<=14;x++){
                at(x,7,-2,"rail");
                if(Math.abs(x)<12)at(x,0,-5,"line");
            }
            for(int x=-15;x<=15;x+=5) {
                at(x,8,-2,"engineer");
                at(x,8,-5,"engineer");
                l.setBlockAndUpdate(new BlockPos(x,107,-5),Blocks.LANTERN.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING,true));
            }
            for(int x:new int[]{-10,3}){
                at(x,6,-2,"trolley");
                for(int y=3;y<=5;y++)at(x,y,-2,"chain");
                at(x,2,-2,x<0?"sling":"hook");
            }
            for(int x=-13;x<=-10;x++)at(x,0,-2,"roller");
            at(-13,0,0,"cart");at(-12,0,1,"slag");at(-11,0,0,"cooling");at(-9,0,-2,"ladle");
            at(-11,3,0,"hood");at(-11,4,0,"duct");at(-11,5,0,"elbow",SOUTH);
            for(int z=1;z<=7;z++)at(-11,5,z,"cross");
            l.setBlockAndUpdate(new BlockPos(-11,105,8),part("elbow",NORTH).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.UP,true));
            at(-11,6,8,"duct");at(-11,7,8,"duct");at(-11,8,8,"duct");at(-11,9,8,"duct");at(-11,10,8,"cap");
            at(4,0,-2,"pallet");at(3,0,-2,"cart");
            for(int x=9;x<=14;x++)for(int y=0;y<=3;y++)at(x,y,1,y==0?"engineer":"firebrick");
            at(14,0,0,"locker");at(14,1,0,"coat");at(13,0,0,"desk");at(13,1,0,"plan");
            at(13,0,-1,"stool");at(12,0,0,"bench");at(12,1,0,"gear");at(11,0,0,"locker");
            at(11,1,0,"rack");at(10,0,0,"sand");at(10,1,0,"bay");at(9,0,0,"flask");
            at(11,2,0,"lamp");at(13,2,0,"clock");at(9,1,0,"bell");
            stock((PantryShelfBlockEntity)l.getBlockEntity(new BlockPos(11,101,0)));

            for(int x=9;x<=14;x++)at(x,4,1,"millworks_cornice");
            at(14,1,-1,"ladle");
            at(14,0,-1,"locker");
            at(10,2,0,"fan");at(12,2,0,"fan");
            at(9,2,0,"lamp");at(14,2,0,"lamp");
            for(int x:new int[]{-14,-3,7})at(x,0,-4,"pallet");
            for(int x=-13;x<=-10;x++)at(x,0,-3,"line");
            var hearth=new BlockPos(-4,100,1);
            install(l,hearth,NORTH);
            var bowl=fit(l,hearth.north(),NORTH);
            select(bowl,"steel_gear");
            bowl.setItem(LINING,stack("fired_fireclay_lining",1));
            bowl.setItem(TOOL,stack("steel_gear_mould",1));
            bowl.setItem(FUEL,new ItemStack(Items.COAL,6));
            bowl.setItem(0,stack("steel_ingot",64));
            BatchPressGameTests.drive(l,hearth.north().east(),EAST);
            var root=new BlockPos(5,100,2);
            var press=BatchPressGameTests.install(l,root,NORTH);
            BatchPressGameTests.choose(press,"steel_plate");
            press.setItem(TOOL,stack("plate_die",1));press.setItem(0,stack("steel_ingot",64));
            BatchPressGameTests.drive(l,root,EAST);
            var id=Jugcraft.id("pattern_shop_review");
            var templates=l.getStructureTemplateManager();
            templates.getOrCreate(id).fillFromWorld(l,new BlockPos(-15,99,-12),new Vec3i(31,12,22),false,java.util.List.of());
            if(!templates.save(id))throw new AssertionError("Could not save the example bay");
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
            server.runOnServer(s->new Bay(s.overworld()).build());
            c.getInput().pressKey(InputConstants.KEY_F1);
            photo(c,w,"shop",1,102,-11,0,103,1);
            photo(c,w,"toolroom",9.3,100.4,-3.2,11.9,101.35,.6);
            photo(c,w,"rack",11.26,100.02,-.43,11.5,101.5,.5);
            photo(c,w,"gantry",-14,101.4,-5.4,-7,102,-1);
            photo(c,w,"ladle",-12.2,100.4,-4.9,-9.5,102.1,-1.4);
            photo(c,w,"floor",13,101,-6,1,102.2,2.6);
            server.runCommand("time set midnight");
            photo(c,w,"night",-12,100.7,-6,-3,102.6,2.2);
            server.runOnServer(s->WorkshopTemplateChecks.copy(s.overworld(),"pattern_shop_review",new BlockPos(-15,99,-12)));
            c.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
