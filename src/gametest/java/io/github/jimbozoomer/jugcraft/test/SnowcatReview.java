package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.snowmobile.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import java.util.Random;

/** Inspect both actual cabins, including the driver's sightline and dashboard after dusk. */
public final class SnowcatReview implements FabricClientGameTest {
    private static void clearing(ServerLevel level) {
        Random rng=new Random(190);
        for(int x=-31;x<=29;x++)for(int z=-32;z<=23;z++){
            int h=Math.max(0,(int)((Math.max(Math.abs(x),Math.abs(z))-11)*(.32+.13*Math.sin(x*.31+z*.16))));
            for(int y=64;y<=64+h;y++)level.setBlock(new BlockPos(x,y,z),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        }
        for(int x=-27;x<=26;x+=6)for(int z=-28;z<=15;z+=6){
            if(x>-13 && z>-12)continue;
            int tx=x+rng.nextInt(4),tz=z+rng.nextInt(4),height=9+rng.nextInt(11);
            int base=65;
            while(!level.isEmptyBlock(new BlockPos(tx,base,tz)))base++;
            for(int y=0;y<height;y++)level.setBlock(new BlockPos(tx,base+y,tz),Blocks.SPRUCE_LOG.defaultBlockState(),2);
            for(int y=height;y>=3;y--){
                int width=y==height?0:Math.min(3,1+(height-y)/5)-(y%3==0?1:0);
                for(int i=-width;i<=width;i++)for(int j=-width;j<=width;j++){
                    if(Math.abs(i)+Math.abs(j)>width+1 || (i==0&&j==0&&y<height))continue;
                    var p=new BlockPos(tx+i,base+y,tz+j);
                    level.setBlock(p,Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true),2);
                    if(level.isEmptyBlock(p.above()))level.setBlock(p.above(),Blocks.SNOW.defaultBlockState(),2);
                }
            }
        }
    }
    private static Snowcat create(ServerPlayer owner,boolean tour){
        var l=owner.level();
        for(Snowcat old:l.getEntitiesOfClass(Snowcat.class,new AABB(-10,60,-10,10,75,10)))old.discard();
        var cat=(tour?SnowVehicles.COACH:SnowVehicles.CREW).create(l,EntitySpawnReason.COMMAND);
        cat.snapTo(0,65,0,0,0);l.addFreshEntity(cat);
        return cat;
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=w.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 9 72 8 132 18");
            host.runCommand("weather clear 99999");
            ctx.waitTicks(25);
            host.runOnServer(s->clearing(s.overworld()));
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(boolean tour:new boolean[]{false,true}){
                String label=tour?"snowcoach":"snowcat";
                host.runCommand("gamemode spectator @p");
                host.runCommand("time set 1800");
                host.runCommand(tour?"tp @p 5.55 67.45 4.85 131 17":"tp @p 4.18 67.23 4.7 138 18");
                host.runOnServer(s->create(s.getPlayerList().getPlayers().getFirst(),tour));
                ctx.waitTicks(32);w.getConnection().waitForChunksRender();ctx.takeScreenshot(label);
                host.runCommand(tour?"tp @p -5.1 67 -5.9 -40 14":"tp @p -4.1 67 -4.7 -40 16");
                ctx.waitTicks(18);ctx.takeScreenshot(label+"_rear");
                host.runCommand("tp @p 0 66.18 "+(tour?-3.13:-.95)+" 0 8");
                ctx.waitTicks(18);ctx.takeScreenshot(label+"_aisle");
                host.runCommand("tp @p 0 66.23 "+(tour?"2.75":".74")+" 180 16");
                ctx.waitTicks(18);ctx.takeScreenshot(label+"_cabin");
                host.runCommand("gamemode creative @p");
                host.runCommand("ride @p mount @e[type=jugcraft:"+(tour?"expedition_snowcoach":"crew_snowcat")+",limit=1]");
                ctx.waitFor(mc->mc.player.getVehicle() instanceof Snowcat cat && cat.seat(mc.player)==0,200);
                ctx.runOnClient(mc->mc.player.setXRot(15));
                ctx.waitTicks(20);ctx.takeScreenshot(label+"_driver");
                host.runCommand("time set midnight");
                ctx.waitTicks(30);ctx.takeScreenshot(label+"_night");
                host.runCommand("ride @p dismount");
                ctx.waitTicks(12);
            }
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
