package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class CreamKitchenReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "fill -8 64 -2 8 64 11 birch_planks","fill -8 65 -1 8 70 -1 smooth_sandstone",
        "fill -8 70 -1 8 70 11 stripped_spruce_log","fill -8 65 -1 -8 70 11 terracotta",
        "fill 8 65 -1 8 70 11 terracotta","fill -8 65 11 8 70 11 smooth_sandstone",
        "fill -6 65 -1 -6 69 -1 stripped_spruce_log","fill 4 65 -1 4 69 -1 stripped_spruce_log",
        "fill -5 65 -1 3 68 -1 white_concrete","fill -2 65 -1 2 67 -1 quartz_bricks","fill -5 70 0 3 70 0 ochre_froglight","fill -5 70 3 5 70 3 ochre_froglight",
        "fill -5 65 2 3 65 2 light_blue_carpet"
    };}
    private static Item food(String id){return BuiltInRegistries.ITEM.getValue(Jugcraft.id("household_"+id));}
    private static void put(ServerPlayer p,BlockPos pos,Item item){
        p.setItemInHand(HAND,new ItemStack(item));
        var result=p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),HAND,hit(pos,Direction.UP));
        check(result.consumesAction(),"Could not use "+item+" at "+pos+" "+p.level().getBlockState(pos));
    }
    private static void state(ServerPlayer p,BlockPos pos,String text){
        check(p.level().getBlockState(pos).toString().contains(text),"Expected "+text+" at "+pos+" got "+p.level().getBlockState(pos));
    }
    @Override void furnish(ServerPlayer p){
        place(p,"milkglass_cart",-4,65,0);place(p,"milkglass_dispenser",-4,66,0);
        put(p,at(-4,67,0),Items.WATER_BUCKET);
        place(p,"milkglass_range",-2,65,0);
        put(p,at(-2,65,0),Items.FLINT_AND_STEEL);
        place(p,"milkglass_kettle",-2,66,0);
        state(p,at(-2,66,0),"heated=true");
        place(p,"milkglass_base",-1,65,0);
        place(p,"milkglass_drawers",0,65,0);
        place(p,"milkglass_sink",1,65,0);
        place(p,"milkglass_fridge",2,65,0);
        for(int x=-2;x<=1;x++)place(p,"milkglass_upper",x,67,0,Direction.SOUTH,180);
        place(p,"milkglass_pendant",0,69,1,Direction.DOWN,180);
        place(p,"milkglass_press",-1,66,0);
        place(p,"milkglass_toaster",0,66,0);
        put(p,at(-1,66,0),food("cheese_sandwich"));use(p,at(-1,66,0));
        put(p,at(0,66,0),food("bread_slice"));put(p,at(0,66,0),food("bread_slice"));use(p,at(0,66,0));
        state(p,at(-1,66,0),"stage=2");state(p,at(0,66,0),"stage=4");
        place(p,"milkglass_base",-5,65,0);place(p,"milkglass_water",-5,66,0);
        place(p,"milkglass_range",6,65,0);
        put(p,at(6,65,0),Items.FLINT_AND_STEEL);put(p,at(6,65,0),Items.POTATO);
    }
    @Override int settleTicks(){return 430;}
    @Override String[] views(){return new String[]{
        "kitchen 3.75 66.39 5.96 146 14","counter -.6 65.41 3.8 180 8",
        "grilled 1.43 65.7 2.43 139 31","kettle -.31 65.58 1.88 141 28",
        "water -2.41 65.63 2.8 148 14","sink 2.9 65.91 2.57 145 36",
        "lamp 1.8 67.99 3.65 148 8","cabinets -3.6 65.82 3.24 -138 6",
        "front 1.92 66.02 4.24 156 13","doors 3.4 65.24 2.16 150 13","galley -4.48 66.2 5.33 -149 16"
    };}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        for(int x=-2;x<=1;x++){use(p,at(x,67,0));check(p.containerMenu!=p.inventoryMenu,"Open wall cupboard");p.closeContainer();}
        for(int y=65;y<=66;y++){
            var pos=at(2,y,0);
            use(p,pos);check(l.getBlockState(pos).getValue(BlockStateProperties.OPEN),"Open icebox");
            ((Container)l.getBlockEntity(pos)).setItem(0,new ItemStack(Items.APPLE,y-63));p.closeContainer();
        }
        l.destroyBlock(at(2,66,0),true);
        check(drops(p,at(2,65,0),Items.APPLE)==5,"Return both compartments once");
        check(drops(p,at(2,65,0),block("milkglass_fridge").asItem())==1,"Return icebox once");
        var press=at(-1,66,0);var toaster=at(0,66,0);
        state(p,press,"stage=3");state(p,toaster,"stage=6");
        int before=p.getInventory().countItem(food("toast"));
        use(p,toaster);
        check(p.getInventory().countItem(food("toast"))==before+2,"Two slices of toast");
        use(p,press);
        check(p.getInventory().countItem(food("cheese_toastie"))>0,"Grilled cheese");
        put(p,press,food("cheese_sandwich"));use(p,press);l.destroyBlock(press,true);
        check(drops(p,press,food("cheese_sandwich"))==1,"Return sandwich once when interrupted");
        put(p,at(-2,65,0),Items.IRON_SHOVEL);state(p,at(-2,66,0),"heated=false");
        check(drops(p,at(6,65,0),Items.BAKED_POTATO)==1,"Range cooks potato");
        var sink=at(1,65,0);
        put(p,sink,Items.BUCKET);check(p.getMainHandItem().is(Items.WATER_BUCKET),"Tap fills bucket");
        var tap=at(-4,66,0);
        for(int i=0;i<2;i++){
            put(p,tap,Items.GLASS_BOTTLE);check(p.getMainHandItem().is(Items.POTION),"Bottle fills");
        }
        var cup=block("milkglass_cup").asItem();
        put(p,tap.above(),cup);check(p.getMainHandItem().is(block("milkglass_water").asItem()),"Cup fills");
        state(p,tap,"level=0");state(p,tap.above(),"level=0");
        p.setItemInHand(HAND,new ItemStack(cup));
        p.gameMode.useItemOn(p,l,p.getMainHandItem(),HAND,hit(tap,Direction.UP));
        check(p.getMainHandItem().is(cup),"Empty jug cannot serve");
        put(p,tap,Items.WATER_BUCKET);check(p.getMainHandItem().is(Items.BUCKET),"Keep bucket on refill");
        use(p,at(-5,66,0));check(l.getBlockState(at(-5,66,0)).is(block("milkglass_cup")),"Drinking leaves cup");
        put(p,sink,cup);check(p.getMainHandItem().is(block("milkglass_water").asItem()),"Tap fills cup");
        use(p,at(0,69,1));state(p,at(0,69,1),"lit=false");
    }
}
