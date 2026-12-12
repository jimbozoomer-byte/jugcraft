package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class FiresideReview implements FabricClientGameTest {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static final BlockPos FIRE=new BlockPos(-1,65,0), CHAIR=new BlockPos(2,65,2), FOOT=new BlockPos(0,65,4);
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static ItemStack stack(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)));}
    private static BlockHitResult hit(BlockPos pos){return new BlockHitResult(Vec3.atCenterOf(pos).add(0,.5,0),Direction.UP,pos,false);}
    private static void place(ServerPlayer p,BlockPos at,String id,float yaw){
        p.setYRot(yaw);
        p.setItemInHand(HAND,stack(id));
        p.getItemInHand(HAND).useOn(new UseOnContext(p,HAND,hit(at.below())));
        check(p.level().getBlockState(at).is(net.minecraft.world.level.block.Block.byItem(stack(id).getItem())),"Could not place "+id);
    }
    private static void use(ServerPlayer p,BlockPos pos,ItemStack held){
        p.setItemInHand(HAND,held);
        var s=p.level().getBlockState(pos);
        var result=held.isEmpty()?s.useWithoutItem(p.level(),p,hit(pos)):s.useItemOn(held,p.level(),p,HAND,hit(pos));
        check(result.consumesAction(),"Use failed "+pos+" "+s+" "+held+" "+result);
    }
    private static void build(ServerPlayer p){
        place(p,FIRE,"winterberry_fireplace",180);
        use(p,FIRE,stack("winterberry_mantel_spray"));
        place(p,new BlockPos(-2,65,1),"brass_rail_firewood_stand",180);
        for(int i=0;i<11;i++)use(p,new BlockPos(-2,65,1),new ItemStack(i%2==0?Items.OAK_LOG:Items.BIRCH_LOG));
        place(p,new BlockPos(-3,66,1),"ribboned_table_fir",180);
        place(p,CHAIR,"cranberry_slatted_armchair",180);
        place(p,FOOT,"tartan_sled_lounger",90);
        for(String id:new String[]{"walnut_serving_tray","holly_green_parcel","cranberry_parcel","fireside_cocoa_mug"})
            use(p,FOOT,stack(id));
        place(p,new BlockPos(1,65,3),"cranberry_carry_lantern",180);
        place(p,new BlockPos(3,66,1),"walnut_serving_tray",180);
        use(p,new BlockPos(3,66,1),stack("fireside_cocoa_mug"));
        p.setItemInHand(HAND,ItemStack.EMPTY);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=w.getServer();
            host.runCommand("gamemode creative @p");
            host.runCommand("tp @p 1 65 8 180 0");
            host.runCommand("time set 12900");
            host.runCommand("weather clear");
            ctx.waitTicks(20);
            for(String command:new String[]{
                    "fill -10 64 -6 10 64 13 minecraft:spruce_planks",
                    "fill -8 65 -1 8 71 -1 minecraft:spruce_planks",
                    "fill -8 67 -1 8 70 -1 minecraft:smooth_sandstone",
                    "fill -1 65 -1 1 71 -1 minecraft:stone_bricks",
                    "fill -5 70 -1 5 70 -1 minecraft:dark_oak_log[axis=x]",
                    "fill -5 65 0 5 65 0 minecraft:air",
                    "fill -6 65 0 -6 71 12 minecraft:stripped_spruce_wood",
                    "fill -6 71 -1 8 71 12 minecraft:dark_oak_planks",
                    "fill -5 65 0 -5 70 0 minecraft:dark_oak_log",
                    "fill 5 65 0 5 70 0 minecraft:dark_oak_log",
                    "fill -5 65 7 -5 70 7 minecraft:dark_oak_log",
                    "fill -6 66 1 -6 69 6 minecraft:glass_pane",
                    "fill -6 66 3 -6 69 3 minecraft:spruce_log",
                    "fill -9 64 -1 -7 64 8 minecraft:snow_block",
                    "fill -3 64 2 3 64 5 minecraft:red_wool",
                    "fill -3 64 2 3 64 2 minecraft:white_wool",
                    "fill -2 64 3 2 64 4 minecraft:red_wool",
                    "setblock 3 65 1 minecraft:chiseled_bookshelf","setblock -3 65 1 minecraft:barrel",
                    "fill -3 68 0 -3 70 0 minecraft:iron_chain",
                    "fill 3 68 0 3 70 0 minecraft:iron_chain",
                    "setblock -3 67 0 minecraft:lantern[hanging=true]","setblock 3 67 0 minecraft:lantern[hanging=true]",
                    "setblock 0 70 6 minecraft:lantern[hanging=true]",
                    "setblock 1 65 6 minecraft:barrier",
                    "fill -3 64 5 3 64 5 minecraft:white_wool",
                    "fill -3 64 3 -3 64 4 minecraft:white_wool",
                    "fill 3 64 3 3 64 4 minecraft:white_wool"})host.runCommand(command);
            host.runOnServer(s->build(s.getPlayerList().getPlayers().getFirst()));
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("tp @p 1.45 66 6.75 171 17");
            ctx.waitTicks(26);w.getConnection().waitForChunksRender();ctx.takeScreenshot("fireside");
            host.runCommand("tp @p 3.95 65 4.65 146 18");
            ctx.waitTicks(18);ctx.takeScreenshot("fireside_chair");
            host.runCommand("tp @p -1.55 65 4.08 -146 4");
            ctx.waitTicks(18);ctx.takeScreenshot("fireside_mantel");
            host.runCommand("tp @p 1.9 65 5.7 137 24");
            ctx.waitTicks(18);ctx.takeScreenshot("fireside_tray");
            host.runCommand("time set noon");
            host.runCommand("tp @p 1.23 65 6.19 135 26");
            ctx.waitTicks(20);ctx.takeScreenshot("fireside_lounger");
            host.runCommand("tp @p 1.45 66 6.75 171 17");
            ctx.waitTicks(20);ctx.takeScreenshot("fireside_day");
            host.runCommand("time set 12900");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                use(p,FIRE.above(),ItemStack.EMPTY);
                check(!p.level().getBlockState(FIRE.east()).getValue(MultiDecorationBlock.LIT),"Cold hearth");
                use(p,FIRE.above(2),ItemStack.EMPTY);
                use(p,CHAIR.above(),ItemStack.EMPTY);
                check(p.getVehicle() instanceof Seat,"Chair");
                p.stopRiding();
                use(p,FOOT.west(),ItemStack.EMPTY);
                check(p.getVehicle() instanceof Seat && p.getVehicle().blockPosition().equals(FOOT.west()),"Lounger seat");
                p.stopRiding();
            });
            host.runCommand("tp @p 0.5 65 5.6 180 2");
            ctx.waitTicks(18);ctx.takeScreenshot("fireside_cold");
            host.runCommand("gamemode survival @p");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var level=p.level();
                p.getInventory().clearContent();
                use(p,FIRE,stack("winterberry_mantel_spray"));
                check(p.getMainHandItem().isEmpty(),"Spray not consumed");
                var lamp=new BlockPos(1,65,3);
                use(p,lamp,ItemStack.EMPTY);
                check(!level.getBlockState(lamp).getValue(MultiDecorationBlock.LIT),"Lantern stayed lit");
                var side=new BlockPos(3,66,1);
                use(p,side,ItemStack.EMPTY);
                check(p.getInventory().countItem(stack("fireside_cocoa_mug").getItem())==1,"Missing mug");
                var named=stack("cranberry_parcel");
                named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Keep this name"));
                p.setItemInHand(HAND,named);
                check(!level.getBlockState(side).useItemOn(named,level,p,HAND,hit(side)).consumesAction()&&!named.isEmpty(),"Accepted named parcel");
                level.destroyBlock(FOOT.west().above(),true);
                level.destroyBlock(FIRE.east(2).above(2),true);
                level.destroyBlock(new BlockPos(-2,65,1),true);
                var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(-5,63,-2,5,70,6));
                for(String id:new String[]{"winterberry_mantel_spray","winterberry_fireplace","brass_rail_firewood_stand",
                        "tartan_sled_lounger","walnut_serving_tray","fireside_cocoa_mug","cranberry_parcel","holly_green_parcel"}){
                    int count=drops.stream().map(e->e.getItem()).filter(v->v.is(stack(id).getItem())).mapToInt(ItemStack::getCount).sum();
                    check(count==1,"Expected one "+id+" got "+count);
                }
                for(Item log:new Item[]{Items.OAK_LOG,Items.BIRCH_LOG}){
                    int count=drops.stream().map(e->e.getItem()).filter(v->v.is(log)).mapToInt(ItemStack::getCount).sum();
                    check(count==(log==Items.OAK_LOG?6:5),"Rack lost logs");
                }
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
