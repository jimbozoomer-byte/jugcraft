package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.WoodlandCamp;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class WoodlandReview implements FabricClientGameTest {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static BlockHitResult hit(BlockPos at,Direction face){
        return new BlockHitResult(Vec3.atCenterOf(at).relative(face,.5),face,at,false);
    }
    private static void place(ServerPlayer p,String name,int x,int y,int z,Direction face){
        var cell=new BlockPos(x,y,z);
        var block=WoodlandCamp.block(name);
        p.setYRot(180);
        p.setItemInHand(HAND,new ItemStack(block));
        p.getMainHandItem().useOn(new UseOnContext(p,HAND,hit(cell.relative(face.getOpposite()),face)));
        check(p.level().getBlockState(cell).is(block),"Failed to place "+name+" at "+cell+" got "+p.level().getBlockState(cell));
    }
    private static void use(ServerPlayer p,BlockPos pos){
        p.setItemInHand(HAND,ItemStack.EMPTY);
        p.level().getBlockState(pos).useWithoutItem(p.level(),p,hit(pos,Direction.SOUTH));
    }
    private static void furnish(ServerPlayer p){
        place(p,"ivy_log_bench",-6,65,0,Direction.UP);
        place(p,"gabled_trail_shelter",-10,65,1,Direction.UP);
        place(p,"canvas_sling_chair",-3,67,0,Direction.DOWN);
        place(p,"trail_cot",-9,65,5,Direction.UP);
        place(p,"trail_picnic_basket",-7,65,4,Direction.UP);
        place(p,"trail_director_chair",-4,65,4,Direction.UP);
        place(p,"bracket_cage_lantern",-7,67,0,Direction.SOUTH);
        place(p,"ram_skull_mount",-5,67,0,Direction.SOUTH);
        place(p,"trail_compass_clock",1,67,0,Direction.SOUTH);
        place(p,"ivy_bracket_shelf",4,66,0,Direction.SOUTH);
        place(p,"blue_message_bottle",4,67,0,Direction.UP);
        place(p,"trail_map_drawers",1,65,0,Direction.UP);
        place(p,"expedition_board",2,65,0,Direction.UP);
        place(p,"expedition_trunk",5,65,1,Direction.UP);
        place(p,"trail_binoculars",5,66,1,Direction.UP);
        place(p,"brass_trail_telescope",0,65,3,Direction.UP);
        place(p,"expedition_floor_chart",3,65,3,Direction.UP);
        place(p,"leaf_ceiling_fan",2,68,2,Direction.DOWN);
        var l=p.level();BlockPos fan=new BlockPos(2,68,2);
        check(l.getBlockEntity(fan)!=null && l.getBlockEntity(new BlockPos(1,67,0))!=null,"Missing mechanism");
        use(p,fan);
        check(!l.getBlockState(fan).getValue(BlockStateProperties.LIT)&&l.getBlockState(fan).getValue(WoodlandCamp.SPIN),"Light independent");
        p.setShiftKeyDown(true);use(p,fan);p.setShiftKeyDown(false);
        check(!l.getBlockState(fan).getValue(BlockStateProperties.LIT)&&!l.getBlockState(fan).getValue(WoodlandCamp.SPIN),"Motor independent");
        use(p,fan);p.setShiftKeyDown(true);use(p,fan);p.setShiftKeyDown(false);
        for(var at:new BlockPos[]{new BlockPos(5,65,1),new BlockPos(1,65,0),new BlockPos(-7,65,4)}){
            check(l.getBlockEntity(at) instanceof net.minecraft.world.Container,"Expected storage at "+at);
            var box=(net.minecraft.world.Container)l.getBlockEntity(at);
            box.setItem(0,new ItemStack(Items.PAPER,7));box.setChanged();
            use(p,at);check(p.containerMenu!=p.inventoryMenu,"Open "+at);p.closeContainer();
            check(box.getItem(0).getCount()==7,"Contents survive closing");
        }
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=w.getServer();
            host.runCommand("gamemode creative @p");host.runCommand("tp @p 0 65 7 180 0");
            host.runCommand("time set 2500");host.runCommand("weather clear");
            ctx.waitTicks(30);
            for(String cmd:new String[]{
                    "fill -14 64 -2 9 64 12 spruce_planks","fill -14 65 -1 9 70 -1 smooth_sandstone",
                    "fill -14 65 -1 9 65 -1 dark_oak_planks","fill -14 69 -1 9 69 -1 stripped_spruce_log[axis=x]",
                    "fill -14 70 -1 9 70 4 spruce_planks","fill 2 69 -1 2 69 4 stripped_spruce_log[axis=z]",
                    "fill -3 68 -1 -3 68 2 stripped_spruce_log[axis=z]","fill -1 65 -1 -1 69 -1 stripped_spruce_log",
                    "fill -8 65 -1 -8 69 -1 stripped_spruce_log","fill 6 65 -1 6 69 -1 stripped_spruce_log",
                    "fill -12 65 -1 -12 69 -1 stripped_spruce_log","fill -14 65 -1 -14 69 6 spruce_planks",
                    "setblock 6 68 1 lantern[hanging=true]","setblock -10 68 1 lantern[hanging=true]"
            })host.runCommand(cmd);
            host.runOnServer(s->furnish(s.getPlayerList().getPlayers().getFirst()));
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 1.5 66.05 6.7 -169 13");
            ctx.waitTicks(34);w.getConnection().waitForChunksRender();ctx.takeScreenshot("expedition");
            host.runCommand("tp @p -5.4 66.12 8.3 170 12");
            ctx.waitTicks(22);ctx.takeScreenshot("shelter");
            host.runCommand("tp @p 4.55 65.57 4.13 158 15");
            ctx.waitTicks(22);ctx.takeScreenshot("charts");
            host.runCommand("tp @p -3.9 65.22 3 180 0");
            ctx.waitTicks(22);ctx.takeScreenshot("sling");
            host.runCommand("gamemode survival @p");
            host.runCommand("tp @p 4.5 65 3 180 0");
            host.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
            ctx.waitTicks(8);
            for(boolean scope:new boolean[]{false,true}){
                BlockPos at=scope?new BlockPos(0,65,3):new BlockPos(5,66,1);
                if(scope){host.runCommand("tp @p 0.5 65 5 180 0");ctx.waitTicks(8);}
                ctx.runOnClient(mc->{
                    var use=net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker();
                    for(int i=0;i<2;i++){
                        var result=use.interact(mc.player,mc.level,HAND,hit(at,Direction.UP));
                        check(result.consumesAction(),"Use "+at+" as "+mc.gameMode.getPlayerMode()+" with "+mc.player.getMainHandItem()+" on "+mc.level.getBlockState(at));
                        float expected=i==1?72:scope?12:24;
                        check(io.github.jimbozoomer.jugcraft.client.OwnerZoom.fov(72,false)==expected,"Optics toggle at "+at);
                    }
                });
            }
            host.runCommand("tp @p -5 65 2 180 0");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                for(var at:new BlockPos[]{new BlockPos(-6,66,0),new BlockPos(-5,65,0),new BlockPos(-10,67,1),
                        new BlockPos(-9,65,1),new BlockPos(-4,66,4),new BlockPos(-3,67,0)}){
                    use(p,at);check(p.isPassenger(),"Sit from "+at);p.stopRiding();
                }
                var l=p.level();l.destroyBlock(new BlockPos(-3,68,0),true);
                for(int y=65;y<=67;y++)check(l.isEmptyBlock(new BlockPos(-3,y,0)),"Chair left floating after beam removal");
            });
            host.runCommand("time set midnight");
            host.runCommand("tp @p -8 65 5 180 0");ctx.waitTicks(15);
            host.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();use(p,new BlockPos(-9,65,5));check(p.isSleeping(),"Cot supports sleep");});
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
