package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class TeaReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    static Item item(String name){return BuiltInRegistries.ITEM.getValue(Identifier.parse("jugcraft:"+name));}
    static int count(ServerPlayer p,BlockPos pos){
        var state=p.level().getBlockState(pos);
        return state.getValue((IntegerProperty)state.getBlock().getStateDefinition().getProperty("contents"));
    }
    static void add(ServerPlayer p,BlockPos pos,String name){
        var i=item(name);check(i!=Items.AIR,"Missing "+name);int old=count(p,pos);
        p.setItemInHand(HAND,new ItemStack(i));
        check(p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),HAND,hit(pos,Direction.UP)).consumesAction()&&count(p,pos)!=old,
            "Failed to serve "+name+" at "+pos);
        if(!p.isCreative())check(p.getMainHandItem().isEmpty(),"Did not take portion");
    }
    static void serve(ServerPlayer p,String dish,int x,int z,String... items){
        place(p,"sugartea_"+dish,x,66,z);
        for(String i:items)add(p,at(x,66,z),i);
    }
    static final String CUP="sugartea_cupcake",PIE="strawberry_pie_slice",TART="strawberry_tart_slice",
        CHOC="chocolate_pie_slice",SHAKE="chocolate_milkshake",PLATE="sugartea_plate";
    @Override String[] build(){return new String[]{
        "fill -16 63 -8 16 64 14 cherry_planks","fill -13 65 -3 13 69 -3 azalea_leaves[persistent=true]",
        "fill -13 65 -2 13 65 -2 flowering_azalea_leaves[persistent=true]",
        "fill -4 65 7 4 65 7 glass","fill -5 61 6 5 64 9 air"
    };}
    @Override void furnish(ServerPlayer p){
        for(int z=0;z<3;z++)for(int x=-2;x<=2;x++)place(p,"rosebow_table",x,65,z);
        serve(p,"mug",-2,0,"strawberry_milkshake");
        serve(p,"platter",-1,0,CUP,CUP,CUP,CUP);
        serve(p,"jar",0,0,SHAKE,SHAKE,SHAKE,SHAKE);
        serve(p,"plate",1,0,"pancakes");
        serve(p,"platter",2,0,PIE,PIE,PIE,PIE);
        serve(p,"platter",-2,1,TART,CHOC,CHOC,TART);
        serve(p,"glass",0,1);use(p,at(0,66,0));
        serve(p,"glass",-1,1,SHAKE);
        serve(p,"plate",1,1,"cavern_sundae");
        serve(p,"plate",2,1,PLATE,PLATE,PLATE);
        serve(p,"plate",-1,2,CUP);
        serve(p,"platter",0,2,PIE,PIE,PIE);
        serve(p,"plate",1,2,"blueberry_tart_slice");
        place(p,"rosebow_votive",-2,66,2);place(p,"rosebow_gift",2,66,2);
        place(p,"rosebow_urn",-4,65,0);place(p,"rosebow_urn",4,65,0);
        place(p,"rosebow_balloons",4,65,2);
        place(p,"rosebow_swing",-6,65,0);
        serve(p,"platter",-3,7,PIE,PIE);serve(p,"plate",-2,7,"pancakes");serve(p,"mug",-1,7,"strawberry_milkshake");
        serve(p,"jar",0,7,SHAKE);serve(p,"plate",1,7,"cavern_sundae");serve(p,"glass",2,7,SHAKE);serve(p,"cupcake",3,7);
    }
    @Override String[] views(){return new String[]{
        "tea 4.4 68.7 7.1 146 30","desserts 0.5 69.4 6.4 180 45","settings -2.5 67.8 5.7 216 32",
        "cupcakes -1.6 67.18 1.94 216 42","tap 1.43 66.7 2.6 156 33",
        "pancakes 2.18 67.05 2.05 156 48","slice 2.2 67 3.95 154 48",
        "sundae 2.5 66.93 2.94 145 46","pastries -2.55 67 2.94 216 47",
        "lattice_pie 3.45 67.04 1.95 147 49","shake -2.7 66.7 2.14 216 40",
        "plates 3.6 66.9 3.02 144 43","underside -0.4 62.6 12 191 -19",
        "on_glass 1 67 15 176 18","servings -0.7 67.1 4.49 207 42"
    };}
    void take(ServerPlayer p,BlockPos at,String id){
        p.getInventory().clearContent();
        use(p,at);check(p.getInventory().countItem(item(id))==1,"Recover "+id);
    }
    @Override void verify(ServerPlayer p){
        var l=p.level();var jar=at(0,66,0);var glass=at(0,66,1);
        check(count(p,jar)==3&&count(p,glass)==1,"Saved tap and glass");
        take(p,glass,SHAKE);use(p,jar);check(count(p,jar)==2&&count(p,glass)==1,"Refill tumbler");
        take(p,jar,SHAKE);check(count(p,jar)==1,"Full glass leaves shake for pickup");
        take(p,at(-2,66,0),"strawberry_milkshake");
        take(p,at(1,66,1),"cavern_sundae");take(p,at(1,66,2),"blueberry_tart_slice");
        take(p,at(1,66,0),"pancakes");take(p,at(-1,66,2),CUP);
        for(int i=0;i<4;i++){take(p,at(-1,66,0),CUP);take(p,at(2,66,0),PIE);}
        for(int i=0;i<3;i++)take(p,at(2,66,1),PLATE);
        var tray=at(-2,66,1);
        for(String name:new String[]{TART,CHOC,CHOC,TART})take(p,tray,name);
        for(int mask=0;mask<16;mask++){
            for(int i=0;i<4;i++)add(p,tray,(mask&(1<<i))!=0?TART:CHOC);
            for(int i=3;i>=0;i--)take(p,tray,(mask&(1<<i))!=0?TART:CHOC);
            check(count(p,tray)==0,"Empty after four portions");
        }
        add(p,tray,TART);add(p,tray,CHOC);add(p,tray,TART);
        l.destroyBlock(tray,true);
        check(drops(p,tray,item(TART))==2&&drops(p,tray,item(CHOC))==1&&drops(p,tray,item("sugartea_platter"))==1,"No lost or copied servings");
    }
}
