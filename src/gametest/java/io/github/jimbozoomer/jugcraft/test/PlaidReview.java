package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class PlaidReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "fill -10 64 -2 10 64 13 oak_planks","fill -10 65 -1 10 70 -1 mushroom_stem",
        "fill -10 70 -1 10 70 13 dark_oak_planks","fill -10 65 -1 -10 70 13 stripped_spruce_log",
        "fill 10 65 -1 10 70 13 stripped_spruce_log","fill -10 65 13 10 70 13 smooth_sandstone",
        "fill -7 66 -1 -6 67 -1 air","fill -7 67 -2 -6 67 -2 mushroom_stem",
        "fill -7 66 -2 -6 66 -2 light_blue_stained_glass","fill -7 66 -3 -6 66 -3 sea_lantern","fill -9 65 -1 -9 69 -1 stripped_dark_oak_log","fill -4 65 -1 -4 69 -1 stripped_dark_oak_log",
        "fill 8 65 -1 8 69 -1 stripped_dark_oak_log","fill -8 70 6 8 70 6 ochre_froglight",
        "fill -8 70 1 8 70 1 ochre_froglight","fill -10 65 -1 10 65 -1 dark_oak_planks"
    };}
    private void wall(ServerPlayer p,String name,int x,int y){place(p,"den_"+name,x,y,0,Direction.SOUTH,180);}
    private void seat(ServerPlayer p,int x,int z,float yaw){place(p,"den_section",x,65,z,Direction.UP,yaw);}
    @Override void furnish(ServerPlayer p){
        place(p,"den_swing",-8,65,0);
        place(p,"den_piano",-7,65,0);place(p,"den_stool",-7,65,1);
        place(p,"den_drapes",-7,66,-1,Direction.SOUTH,180);
        place(p,"den_speaker",-5,65,1);
        place(p,"den_console",-1,65,0);
        place(p,"den_hutch",-1,66,0);
        for(int x:new int[]{-2,1}){
            place(p,"den_base",x,65,0);
            place(p,x<0?"den_tower_left":"den_tower_right",x,66,0);
        }
        wall(p,"clock",1,68);
        wall(p,"print",3,67);wall(p,"landscape",6,67);
        place(p,"den_end",2,65,0);place(p,"den_side",2,66,0);
        place(p,"den_console",4,65,0);place(p,"den_tv",4,66,0);
        place(p,"den_end",7,65,0);place(p,"den_radio",7,66,0);
        place(p,"den_fan",-2,69,3,Direction.DOWN,180);
        place(p,"den_palm",-6,65,5);
        for(int x=-3;x<=1;x++)for(int z=2;z<=4;z++)place(p,"den_rug",x,65,z);
        for(int x=-4;x<=1;x++)seat(p,x,5,0);
        seat(p,-4,4,90);seat(p,-4,3,90);
        place(p,"den_tall",2,65,5);
        place(p,"den_coffee",4,65,4);
        place(p,"den_glass",7,65,4);place(p,"den_side",7,66,4);
        place(p,"den_easy_chair",6,65,5,Direction.UP,-90);
        place(p,"den_easy_chair",3,65,5,Direction.UP,90);
        use(p,at(4,66,0));
    }
    @Override String[] views(){return new String[]{
        "den 1 67.1 11 180 16","corner -1 66.6 2 41 35","seats -3.6 66.3 1.5 -28 27",
        "music -3.1 65.8 3.7 136 18","cabinet 1.93 65.52 3.92 151 8",
        "screen 6.1 65.55 3.2 182 10","glass 6.8 66.5 2.1 42 38",
        "chair 4.4 65.55 6.84 -122 38","fan -2.8 67.74 4.84 -135 -3",
        "palm -3.6 65.91 7.8 140 21","pattern -2.95 65.49 4.4 6 51",
        "room 8.8 67 8.7 125 18","lamps 3.5 65.8 7.2 151 24",
        "piano -5.15 65.52 2.4 143 26","lounge 4.1 67.4 8.6 146 22","sofa -1.4 65.3 2.2 22 24"
    };}
    private void join(ServerPlayer p,BlockPos pos,int bits){
        var s=p.level().getBlockState(pos);
        check(s.toString().contains("join="+bits),"Expected join "+bits+" at "+pos+" got "+s);
    }
    @Override void verify(ServerPlayer p){
        var l=p.level();
        join(p,at(-4,65,5),9);
        join(p,at(-4,65,4),3);
        join(p,at(-3,65,5),3);
        sit(p,at(-4,65,5));sit(p,at(-4,65,4));sit(p,at(6,65,5));sit(p,at(-7,65,1));
        l.destroyBlock(at(-4,65,4),true);
        join(p,at(-4,65,5),1);join(p,at(-4,65,3),0);
        for(var pos:new BlockPos[]{at(-1,65,0),at(0,65,0),at(1,65,0)}){
            use(p,pos);check(p.containerMenu!=p.inventoryMenu,"Open media drawer");
            ((Container)l.getBlockEntity(pos)).setItem(0,new ItemStack(Items.PAPER,2));p.closeContainer();
        }
        l.destroyBlock(at(-1,65,0),true);
        check(drops(p,at(0,65,0),Items.PAPER)==4,"Console returns drawers");
        for(var pos:new BlockPos[]{at(2,66,0),at(2,66,5),at(-8,65,0),at(-2,69,3),at(4,66,0),at(0,67,0)}){
            var old=l.getBlockState(pos).getValue(BlockStateProperties.LIT);
            use(p,pos);check(old!=l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Switch "+pos);
        }
        p.setShiftKeyDown(true);use(p,at(-2,69,3));p.setShiftKeyDown(false);
        check(l.getBlockState(at(-2,69,3)).toString().contains("spinning=false"),"Stop fan");
        use(p,at(-7,65,0));use(p,at(-5,66,1));use(p,at(7,66,0));
        l.destroyBlock(at(-6,67,-2),true);check(l.isEmptyBlock(at(-7,66,-1)),"Rods need both supports");
        l.destroyBlock(at(7,67,-1),true);check(l.isEmptyBlock(at(6,67,0)),"Landscape falls");
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        place(p,"den_radio",5,66,3);
        for(Direction f:Direction.Plane.HORIZONTAL){
            var a=at(0,65,9);var b=a.relative(f.getClockWise());var c=a.relative(f);
            seat(p,a.getX(),a.getZ(),f.getOpposite().toYRot());
            seat(p,b.getX(),b.getZ(),f.getOpposite().toYRot());
            join(p,a,1);join(p,b,2);
            seat(p,c.getX(),c.getZ(),f.getCounterClockWise().toYRot());
            join(p,a,9);join(p,c,1);
            l.destroyBlock(c,false);join(p,a,1);
            l.destroyBlock(b,false);join(p,a,0);l.destroyBlock(a,false);
        }
    }
}
