package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class OrchardReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "time set noon","fill -26 63 -22 26 64 23 grass_block",

        "fill -6 64 0 3 64 5 grass_block","fill -8 64 7 7 64 10 coarse_dirt",
        "fill -16 65 -8 16 70 -8 stripped_spruce_log","fill -16 65 -8 16 66 -8 stone_bricks",
        "fill -16 71 -8 16 71 -8 dark_oak_slab"
    };}
    static Item egg(String name){return BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:"+name));}
    static void put(ServerPlayer p,BlockPos pos,Item item){
        check(item!=null&&item!=Items.AIR,"Missing load at "+pos);
        p.setItemInHand(HAND,new ItemStack(item));
        check(p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),HAND,hit(pos,Direction.UP)).consumesAction(),
            "Could not add "+item+" at "+pos);
    }
    @Override void furnish(ServerPlayer p){
        for(int x=-6;x<=5;x++)for(int z=-1;z<=6;z++)if(x==-6||x==5||z==-1||z==6)
            place(p,x==0&&z==6?"orchard_gate":"orchard_pickets",x,65,z);
        place(p,"orchard_coop",-1,65,0);
        place(p,"orchard_ramp",0,65,1);
        place(p,"orchard_hutch",3,65,1);
        place(p,"orchard_bedding",3,65,2);
        place(p,"orchard_waterer",1,65,3);
        put(p,at(1,65,3),Items.WATER_BUCKET);
        place(p,"orchard_trough",-3,65,4);put(p,at(-3,65,4),Items.WHEAT_SEEDS);
        place(p,"orchard_stack",-5,65,0);
        place(p,"orchard_bale",-5,65,2);
        place(p,"orchard_basket",-4,66,2);
        for(int i=0;i<4;i++)put(p,at(-4,66,2),egg("egg"));
        place(p,"orchard_basket",-3,65,2);
        put(p,at(-3,65,2),egg("blue_egg"));
        place(p,"orchard_basket",-2,65,2);
        put(p,at(-2,65,2),egg("brown_egg"));
        place(p,"orchard_feed",0,65,3);place(p,"orchard_feed",1,65,4);
        place(p,"orchard_nest",-1,65,1);
        for(int[] v:new int[][]{{-3,1},{-5,4},{2,1},{2,2},{4,4},{-2,4}})place(p,"orchard_tuft",v[0],65,v[1]);
        place(p,"orchard_spade_stack",-7,65,8);place(p,"orchard_fork_stack",5,65,8);
        place(p,"orchard_stagger",2,65,9);
        place(p,"orchard_rack",-4,65,8);place(p,"orchard_barrow",-1,65,8);
        put(p,at(0,65,8),block("orchard_bundle").asItem());
        place(p,"orchard_spade",4,65,10);place(p,"orchard_fork",-8,65,8);
        place(p,"orchard_bundle",0,65,10);place(p,"orchard_scatter",-2,65,9);
    }
    @Override String[] views(){return new String[]{
        "yard 2 68.8 10.7 164 30","coop -2.3 65.94 4.5 -151 16",
        "eggs -1.4 65.95 4.27 130 33","gate -.8 65.32 8.63 -149 31",
        "hutch 4.12 65.74 4.1 163 35","straw 4 66.95 13.7 149 27",
        "barrow 1.7 65.76 10.26 132 32","tools -4.76 65.29 10.6 -139 24",
        "bales 3.4 65.86 11.33 -141 21","pen -.5 68.46 9.17 180 31",
        "bundles -6.1 66.38 11.7 -143 29"
    };}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        var gate=at(0,65,6);
        check(l.getBlockState(gate.west()).getValue(BlockStateProperties.EAST),"Pickets join gate");
        use(p,gate);check(l.getBlockState(gate).getValue(BlockStateProperties.OPEN),"Gate opens");
        check(l.getBlockState(gate.west()).getValue(BlockStateProperties.EAST),"Open gate stays connected");
        use(p,gate);l.destroyBlock(gate,true);
        check(!l.getBlockState(gate.west()).getValue(BlockStateProperties.EAST),"Picket end restored");
        var basket=at(-4,66,2);
        use(p,basket);check(p.getInventory().countItem(egg("egg"))==1,"Take one egg");
        l.destroyBlock(basket,true);check(drops(p,basket,egg("egg"))==3,"Return three eggs");
        for(int i=0;i<2;i++){
            var pos=at(i-3,65,2);var item=egg(i==0?"blue_egg":"brown_egg");
            put(p,pos,item);p.setShiftKeyDown(true);use(p,pos);p.setShiftKeyDown(false);
            check(p.getInventory().countItem(item)==2,"Retrieve egg color");
        }
        put(p,at(1,65,3),Items.BUCKET);check(p.getMainHandItem().is(Items.WATER_BUCKET),"Recover water");
        use(p,at(-3,65,4));check(p.getInventory().countItem(Items.WHEAT_SEEDS)==1,"Recover feed");
        var load=block("orchard_bundle").asItem();var cart=at(-1,65,8);
        use(p,cart);check(p.getInventory().countItem(load)==1,"Unload across parts");
        put(p,cart,load);l.destroyBlock(cart.east(),true);
        check(drops(p,cart,load)==1&&drops(p,cart,block("orchard_barrow").asItem())==1,"Return barrow and load once");
        l.destroyBlock(at(0,67,0),true);check(l.isEmptyBlock(at(-1,65,0)),"Remove coop from loft");
    }
}
