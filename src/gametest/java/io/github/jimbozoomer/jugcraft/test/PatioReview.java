package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.HouseholdAppliance;
import io.github.jimbozoomer.jugcraft.menagerie.HouseholdBlock;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class PatioReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    private static final BlockPos OVEN=at(1,66,0);
    static Item pizza(String name){return BuiltInRegistries.ITEM.getValue(Identifier.parse("jugcraft:household_"+name+"_vegetable_pizza"));}
    @Override String[] build(){return new String[]{
        "fill -20 63 -12 20 64 22 grass_block","fill -9 64 -1 9 64 10 smooth_sandstone",
        "fill -18 65 -4 18 71 -4 green_terracotta","fill -18 65 -3 18 70 -3 azalea_leaves[persistent=true]",
        "fill -12 65 -2 12 65 -2 flowering_azalea_leaves[persistent=true]",
        "fill -2 65 -1 2 67 -1 stripped_oak_log","time set 3600"
    };}
    static void cook(ServerPlayer p,int ticks){
        var l=p.level();var oven=(HouseholdAppliance)l.getBlockEntity(OVEN);
        for(int i=0;i<ticks;i++)AbstractFurnaceBlockEntity.serverTick(l,OVEN,l.getBlockState(OVEN),oven);
    }
    @Override void furnish(ServerPlayer p){
        place(p,"cider_arbor3",-7,65,0);place(p,"cider_arbor2",4,65,0);
        place(p,"cider_urn",-8,65,1);place(p,"cider_pot",3,65,1);place(p,"cider_vine",6,65,1);
        place(p,"cider_crates",-3,65,0);
        for(int i=0;i<4;i++)place(p,"cider_"+new String[]{"cupboard","shelves","drawers","woodbin"}[i],i-2,65,0);
        place(p,"cider_oven",1,66,0);place(p,"cider_flue",1,67,0);
        place(p,"cider_board",-1,66,0);place(p,"cider_rack",0,66,0);
        place(p,"cider_rail",-2,67,0,Direction.SOUTH,180);place(p,"cider_tools",2,65,0,Direction.SOUTH,180);
        for(int x=-4;x<=4;x+=4)place(p,"cider_post",x,65,4);
        place(p,"cider_lights",-3,67,4,Direction.EAST,90);place(p,"cider_lights",3,67,4,Direction.WEST,90);
        place(p,"cider_bench",-2,65,5);place(p,"cider_picnic",-2,65,6);
        place(p,"cider_napkins",-2,66,6);place(p,"cider_seat",-3,65,6,Direction.UP,90);
        place(p,"cider_chair",0,65,6,Direction.UP,-90);
        place(p,"cider_runner",2,65,6);place(p,"cider_napkins",2,66,6);
        place(p,"cider_pad",3,65,6,Direction.UP,-90);
        var l=p.level();var oven=(HouseholdAppliance)l.getBlockEntity(OVEN);
        check(oven!=null&&pizza("raw")!=Items.AIR,"Oven and pizza");
        oven.setItem(0,new ItemStack(pizza("raw")));oven.setItem(1,new ItemStack(Items.COAL));
        cook(p,63);
        check(HouseholdBlock.flag(l.getBlockState(OVEN),"lit"),"Hot oven");
    }
    @Override String[] views(){return new String[]{
        "patio 6.6 68.3 16.3 157 16","service 0.2 65.6 3.85 177 12",
        "kitchen -3.2 65.8 3.9 224 17","mint -2.2 65.4 3.6 205 16",
        "oven 2.6 65.6 3.7 161 5","hooks -1.6 66.6 3.1 193 -2",
        "triple -4.1 65.6 4.4 160 10","double 6.7 65.6 5 160 8",
        "seams -4.1 65.1 2.9 150 23","tomato 7.7 65.3 4 156 18",
        "lanterns 0.5 66.5 14 180 10","tables -3.4 66.7 12.6 210 23",
        "runner 1.2 65.7 9.5 208 23","gingham -3.4 65.6 10 208 20",
        "join 1.3 66.6 6.9 163 -5","garden -6 66.7 11 218 16"
    };}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        cook(p,1201);
        check(((HouseholdAppliance)l.getBlockEntity(OVEN)).getItem(2).is(pizza("cooked")),"Bake vegetable pizza");
        use(p,OVEN);check(p.containerMenu!=p.inventoryMenu,"Open oven");p.closeContainer();
        for(int x=-7;x<=-5;x++)sit(p,at(x,67,0));
        sit(p,at(4,65,0));sit(p,at(5,66,0));sit(p,at(-3,65,6));sit(p,at(0,66,6));sit(p,at(3,65,6));
        sit(p,at(-2,65,5));sit(p,at(-1,65,5));
        use(p,at(-2,67,4));
        check(!l.getBlockState(at(-1,67,4)).getValue(BlockStateProperties.LIT)
            &&l.getBlockState(at(1,67,4)).getValue(BlockStateProperties.LIT),"Separate spans at shared post");
        l.destroyBlock(at(0,65,4),true);
        for(int x=-3;x<=3;x++)check(l.isEmptyBlock(at(x,67,4)),"Dangling lantern at "+x);
        check(drops(p,at(0,67,4),block("cider_lights").asItem())==2,"One drop per span");
    }
}
