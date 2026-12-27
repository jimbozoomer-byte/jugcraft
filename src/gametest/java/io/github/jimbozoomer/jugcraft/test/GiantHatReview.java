package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.registries.BuiltInRegistries;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class GiantHatReview implements FabricClientGameTest {
    private static void build(ServerPlayer p,int x,boolean flip) {
        var level=p.level();
        var base=new BlockPos(x,65,0);
        var block=JugcraftAgriculture.block("giant_pumpkin");
        var stack=new ItemStack(block);
        var state=block.defaultBlockState().setValue(GiantPumpkinBlock.SIZE,3);
        level.setBlockAndUpdate(base,state);
        block.setPlacedBy(level,base,state,p,stack);
        var fruit=(GiantPumpkinBlockEntity)level.getBlockEntity(base);
        for(var side:Direction.Plane.HORIZONTAL)if(!flip||side!=Direction.NORTH)
            fruit.setFace(side,CarvingFace.scale(CarvingTemplates.ALL.get(flip?1:0).face(),48),null);
        fruit.setLit(true,flip);
        var rim=base.offset(2,2,2);
        p.setShiftKeyDown(flip);
        p.setYRot(180);
        stack=new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("giant_santa_hat")));
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(Vec3.atCenterOf(rim).add(0,.5,0),Direction.UP,rim,false);
        stack.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
        p.setShiftKeyDown(false);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        if(!(level.getBlockState(base.offset(1,3,1)).getBlock() instanceof GiantSantaHat))
            throw new AssertionError("Hat did not center on pumpkin");
    }
    @Override public void runTest(ClientGameTestContext ctx) {
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 1 68 11 180 14");
            server.runCommand("time set 11000");
            server.runCommand("weather clear");
            ctx.waitTicks(25);
            w.getConnection().waitForChunksRender();
            server.runCommand("fill -22 64 -22 22 64 18 minecraft:snow_block");
            server.runCommand("fill -15 65 -8 15 73 -8 minecraft:spruce_planks");
            for(int x=-15;x<=15;x+=5){
                server.runCommand("fill "+x+" 65 -7 "+x+" 74 -7 minecraft:stripped_spruce_log");
                server.runCommand("setblock "+x+" 68 -6 minecraft:lantern");
                server.runCommand("setblock "+x+" 67 -6 minecraft:spruce_fence");
                server.runCommand("fill "+(x+1)+" 65 -7 "+(x+4)+" 66 -7 minecraft:spruce_leaves[persistent=true]");
            }
            for(int x:new int[]{-9,0,9}){
                server.runCommand("fill "+x+" 65 -4 "+x+" 71 -4 minecraft:spruce_log");
                for(int y=66;y<=73;y++){
                    int radius=(74-y)/3+(y%2==0?1:0);
                    server.runCommand("fill "+(x-radius)+" "+y+" "+(-4-radius)+" "+(x+radius)+" "+y+" "+(-4+radius)+" minecraft:spruce_leaves[persistent=true] replace minecraft:air");
                }
            }
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                build(p,-4,false);
                build(p,2,true);
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            int i=0;
            for(String view:new String[]{"0.5 67 9.7 180 8","0.6 68 7 151 21","-2.5 67 -4 0 9","-8 68 1.5 -90 20","3.5 67 -4 0 9","8.8 68 1.5 90 20"}){
                server.runCommand("tp @p "+view);
                ctx.waitTicks(19);
                w.getConnection().waitForChunksRender();
                ctx.takeScreenshot("giant_hat_"+i++);
            }
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
