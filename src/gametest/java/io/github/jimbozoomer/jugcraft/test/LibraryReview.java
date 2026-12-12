package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.tags.BlockTags;

public final class LibraryReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "fill -10 64 -5 10 64 12 spruce_planks",
        "fill -10 65 -4 10 70 -4 smooth_sandstone",
        "fill -10 65 -1 -2 70 -1 smooth_sandstone","fill 2 65 -1 10 70 -1 smooth_sandstone",
        "fill -10 69 -1 10 70 -1 smooth_sandstone",
        "fill -10 70 -4 10 70 12 dark_oak_planks",
        "fill -10 65 -4 -10 70 12 stripped_spruce_log","fill 10 65 -4 10 70 12 stripped_spruce_log",
        "fill -10 65 12 10 70 12 smooth_sandstone",
        "fill -7 65 -1 -7 69 -1 stripped_spruce_log","fill 7 65 -1 7 69 -1 stripped_spruce_log",
        "fill -8 70 4 8 70 4 ochre_froglight","fill -4 70 -2 4 70 -2 ochre_froglight",
        "fill -7 64 2 -2 64 5 cyan_terracotta","fill 2 64 2 7 64 5 cyan_terracotta"
    };}
    @Override void furnish(ServerPlayer p){
        int i=0;
        for(int x:new int[]{-3,-2,2,3}){
            place(p,x%2==0?"folio_drawer":"folio_cupboard",x,65,0);
            for(int y=66;y<69;y++){
                place(p,"folio_books",x,y,0);
                for(int k=0;k<i%10;k++)use(p,at(x,y,0));
                i++;
            }
        }
        for(int x=-1;x<=1;x++){
            var below=at(x,67,0);
            p.level().setBlockAndUpdate(below,net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
            place(p,x==0?"folio_cubby":"folio_books",x,68,0);
            p.level().removeBlock(below,false);
        }
        place(p,"folio_globe",1,69,0);
        place(p,"folio_clock",5,65,0);
        place(p,"folio_sign",-7,66,0,Direction.SOUTH,180);
        place(p,"folio_ladder",-3,65,1);
        place(p,"folio_steps",-3,67,1,Direction.SOUTH,180);
        place(p,"folio_sconce",4,67,0,Direction.SOUTH,180);
        place(p,"folio_desk",3,65,3);
        place(p,"folio_lamp",5,66,3,Direction.UP,180);
        place(p,"folio_pendant",0,69,3,Direction.DOWN,180);
        place(p,"folio_flush",-5,69,2,Direction.DOWN,180);
        place(p,"folio_hanging",5,69,2,Direction.DOWN,180);
        place(p,"folio_table",-6,65,3);
        place(p,"folio_chess",-5,66,3);
        place(p,"folio_vase",-4,66,3);
        place(p,"folio_chair",-7,65,3,Direction.UP,90);
        place(p,"folio_chair",-5,65,2);
        place(p,"folio_plinth",-6,65,0);
        place(p,"folio_easel",-6,66,0);
        place(p,"folio_quill",3,66,3);
        place(p,"folio_armchair",4,65,2);
    }
    @Override String[] views(){return new String[]{
        "library 1 66.5 11 180 8","study 6.6 65.72 6.1 142 17",
        "games -2.6 65.89 5.35 -231 20","shelves .4 66.15 5.7 180 2",
        "bindings 2.9 66 2.8 180 1","clock 4.3 65 2.09 -148 16",
        "books -4.75 65.6 1.96 122 13","chess -4.4 65.77 4.67 177 47",
        "quill 2.7 65.14 4.45 -143 19","reading 4.5 65 3.15 180 49",
        "lights -1.35 67.46 5.8 -130 0","globe 2.5 68.2 2.5 154 9",
        "hall 4.5 66 8.05 147 12","room -5.1 66 7.1 -148 10","display -6.08 65.37 1.94 -160 18"
    };}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        var book=at(2,66,0);
        var first=l.getBlockState(book);
        for(int i=0;i<10;i++){
            use(p,book);
            check((l.getBlockState(book)==first)==(i==9),"Ten book arrangements");
        }
        check(first.is(BlockTags.ENCHANTMENT_POWER_PROVIDER),"Bookcase powers enchanting");
        for(int y=65;y<68;y++)check(l.getBlockState(at(-3,y,1)).is(BlockTags.CLIMBABLE),"Climb ladder");
        check(l.getBlockEntity(at(5,66,0))!=null,"Clock movement");
        var globe=at(1,69,0);var side=l.getBlockState(globe);
        use(p,globe);check(l.getBlockState(globe)!=side,"Turn globe");
        sit(p,at(-5,66,2));sit(p,at(4,65,2));
        for(var pos:new BlockPos[]{at(4,67,0),at(1,68,3),at(5,66,3),at(-5,69,2),at(5,69,2)}){
            use(p,pos);check(!l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Lamp toggles "+pos);
        }
        for(int x=3;x<=5;x++){
            var at=at(x,65,3);
            use(p,at);check(p.containerMenu!=p.inventoryMenu,"Open writing desk");p.closeContainer();
            ((Container)l.getBlockEntity(at)).setItem(0,new ItemStack(Items.PAPER,x));
        }
        l.destroyBlock(at(4,65,3),true);
        check(drops(p,at(4,65,3),Items.PAPER)==12,"Desk returns contents");
        l.destroyBlock(at(0,70,3),true);check(l.isEmptyBlock(at(1,68,3)),"Drop chandelier");
        l.destroyBlock(at(-7,67,-1),true);check(l.isEmptyBlock(at(-7,66,0)),"Drop sign");
    }
}
