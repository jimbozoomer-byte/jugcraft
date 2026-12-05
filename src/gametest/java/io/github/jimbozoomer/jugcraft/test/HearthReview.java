package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Inspect the actual baked slices under daylight and at night on a disposable casting floor. */
public final class HearthReview implements FabricClientGameTest {
    private static final BlockPos OVEN=new BlockPos(7,100,0), FOUNDRY=new BlockPos(-2,100,0);

    private static void place(TestSingleplayerContext w,BlockPos origin,Block block){
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            var state=block.defaultBlockState().setValue(MachineBlock.FACING,Direction.NORTH);
            l.setBlockAndUpdate(origin,state);
            block.setPlacedBy(l,origin,state,null,new ItemStack(block));
        });
    }
    private static void photo(ClientGameTestContext c,TestSingleplayerContext w,String name,double x,double y,double z,double tx,double ty,double tz){
        double yaw=Math.toDegrees(Math.atan2(x-tx,tz-z));
        double pitch=Math.toDegrees(Math.atan2(y+1.62-ty,Math.hypot(tx-x,tz-z)));
        w.getServer().runCommand("tp @p "+x+" "+y+" "+z+" "+yaw+" "+pitch);
        c.waitTicks(16);
        w.getConnection().waitForChunksRender();
        c.runOnClient(mc->mc.gui.toastManager().clear());
        c.waitTicks(4);
        c.takeScreenshot("hearth_"+name);
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            w.getConnection().waitForChunksRender();
            var server=w.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 0 104 -10");
            server.runCommand("time set 3000");
            server.runCommand("weather clear");
            server.runCommand("fill -29 99 -26 29 99 28 minecraft:smooth_stone");
            server.runCommand("fill -27 99 -3 27 99 -3 minecraft:deepslate_tiles");
            server.runCommand("fill -27 99 8 27 99 8 minecraft:deepslate_tiles");
            server.runCommand("fill -27 100 18 27 107 18 minecraft:bricks");
            server.runCommand("fill -27 108 18 27 108 18 minecraft:polished_deepslate");
            for(int x=-24;x<=24;x+=6){
                server.runCommand("fill "+x+" 100 17 "+x+" 109 17 minecraft:polished_basalt");
                server.runCommand("fill "+(x+1)+" 103 18 "+(x+4)+" 106 18 minecraft:light_blue_stained_glass");
                server.runCommand("setblock "+x+" 110 17 minecraft:lantern");
            }
            place(w,OVEN,JugcraftMachines.BULK_COKE_OVEN);
            place(w,FOUNDRY,JugcraftMachines.BULK_STEEL_FOUNDRY);
            c.getInput().pressKey(InputConstants.KEY_F1);
            photo(c,w,"yard",1,103,-11,1,102.7,2);
            photo(c,w,"oven_idle",10.4,103.4,-4.6,6,102.9,2);
            photo(c,w,"foundry_idle",-9.6,104.4,-5,-3.5,102.8,3);
            server.runOnServer(s->{
                var l=s.overworld();
                var oven=(MachineBlockEntity)l.getBlockEntity(OVEN);
                var foundry=(MachineBlockEntity)l.getBlockEntity(FOUNDRY);
                oven.setItem(0,new ItemStack(Items.COAL,32));
                foundry.setItem(0,new ItemStack(Items.IRON_INGOT,32));
                foundry.setItem(1,new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("coke")),32));
            });
            server.waitFor(s->s.overworld().getBlockState(OVEN).getValue(MachineBlock.LIT)
                    && s.overworld().getBlockState(FOUNDRY).getValue(MachineBlock.LIT),120);
            photo(c,w,"oven",2.8,102.8,-4.4,6,102.8,2);
            photo(c,w,"foundry",-8.3,104.6,-4.2,-3.5,102.7,3);
            photo(c,w,"drive",-5.8,101.1,0.8,-5.9,101.65,2.7);
            var angles=new java.util.ArrayList<java.util.List<Float>>();
            for(int i=0;i<8;i++){
                c.runOnClient(mc->{
                    var spins=io.github.jimbozoomer.jugcraft.client.MachineRotors.extract(mc.level.getBlockEntity(FOUNDRY),0);
                    if(spins.size()!=2)throw new AssertionError("Missing blower or air slide");
                    angles.add(spins.stream().map(s->s.angle()).toList());
                });
                c.waitTicks(3);
            }
            for(int i=0;i<2;i++){
                int part=i;
                if(angles.stream().map(v->v.get(part)).distinct().count()<3)throw new AssertionError("Frozen drive "+angles);
            }
            photo(c,w,"controls",1.3,102.4,-4,-3.5,102.1,2.2);
            photo(c,w,"rear",1,104,14,1,102.8,3);
            photo(c,w,"crown",7.7,108,4.8,6,103.6,2);
            server.runCommand("time set midnight");
            photo(c,w,"night",0,101.5,-10,1,102.6,2);
            c.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
