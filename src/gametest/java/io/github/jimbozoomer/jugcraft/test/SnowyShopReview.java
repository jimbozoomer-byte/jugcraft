package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.WoodlandCamp;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class SnowyShopReview implements FabricClientGameTest {
    private static final String[] SHOPS={"pet","blacksmith","cosmetics","general_store","furniture"};
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static BlockHitResult hit(BlockPos at,Direction face){
        return new BlockHitResult(Vec3.atCenterOf(at).relative(face,.5),face,at,false);
    }
    private static boolean place(ServerPlayer p,String shop,BlockPos anchor,Direction out){
        var item=WoodlandCamp.block("snowy_"+shop+"_sign").asItem();
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));
        return p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit(anchor,out))).consumesAction();
    }
    private static void fit(ServerPlayer p){
        var l=p.level();
        BlockPos post=new BlockPos(0,67,10);
        l.setBlockAndUpdate(post,Blocks.SPRUCE_LOG.defaultBlockState());
        for(Direction f:Direction.Plane.HORIZONTAL){
            var far=post.relative(f,3).above();
            l.setBlockAndUpdate(far,Blocks.STONE.defaultBlockState());
            check(!place(p,"general_store",post,f)&&l.isEmptyBlock(post.relative(f)),"Blocked arm");
            l.removeBlock(far,false);
            check(place(p,"general_store",post,f),"Mount on "+f);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            l.getBlockState(far).useWithoutItem(l,p,hit(far,f));
            check(!l.getBlockState(post.relative(f)).getValue(BlockStateProperties.LIT),"Far end controls lights");
            l.destroyBlock(post,true);
            for(int i=1;i<=3;i++)for(int y=0;y<2;y++)check(l.isEmptyBlock(post.relative(f,i).above(y)),"Detached sign remained");
            var drops=l.getEntitiesOfClass(ItemEntity.class,new AABB(post).inflate(4));
            check(drops.stream().filter(e->e.getItem().is(WoodlandCamp.block("snowy_general_store_sign").asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"Return exactly one sign");
            drops.forEach(ItemEntity::discard);
            l.setBlockAndUpdate(post,Blocks.SPRUCE_LOG.defaultBlockState());
        }
        l.removeBlock(post,false);
        for(int i=0;i<SHOPS.length;i++){
            int x=(i-2)*5+2;
            check(place(p,SHOPS[i],new BlockPos(x,67,0),Direction.WEST),"Street sign "+SHOPS[i]);
        }
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=w.getServer();
            host.runCommand("gamemode survival @p");host.runCommand("tp @p 0 65 7 180 0");
            host.runCommand("time set 12300");host.runCommand("weather clear");ctx.waitTicks(25);
            host.runCommand("fill -27 64 -18 27 64 20 snow_block");
            host.runCommand("tp @p 0 65 7 180 0");
            for(int i=0;i<5;i++){
                int x=(i-2)*5+2;
                host.runCommand("fill "+x+" 65 0 "+x+" 69 0 stripped_spruce_log");
                host.runCommand("setblock "+x+" 70 0 snow");
                for(int z:new int[]{-5,5}){
                    host.runCommand("fill "+(x-4)+" 65 "+z+" "+x+" 69 "+z+" dark_oak_planks");
                    host.runCommand("fill "+x+" 65 "+z+" "+x+" 69 "+z+" spruce_log");
                    host.runCommand("fill "+(x-3)+" 66 "+z+" "+(x-2)+" 67 "+z+" shroomlight");
                    host.runCommand("fill "+(x-4)+" 70 "+z+" "+x+" 70 "+z+" snow_block");
                }
            }
            host.runOnServer(s->fit(s.getPlayerList().getPlayers().getFirst()));
            host.runCommand("gamemode spectator @p");ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(int i=0;i<5;i++){
                double x=(i-2)*5+.5;
                host.runCommand("tp @p "+(x-.42)+" 66.15 -2.4 -8 0");
                ctx.waitTicks(17);w.getConnection().waitForChunksRender();ctx.takeScreenshot(SHOPS[i]+"_front");
                host.runCommand("tp @p "+(x+.42)+" 66.15 3.4 172 0");
                ctx.waitTicks(15);ctx.takeScreenshot(SHOPS[i]+"_back");
            }
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
