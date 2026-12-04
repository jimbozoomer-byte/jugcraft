package io.github.jimbozoomer.jugcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.KitchenCabinetBlockEntity;
import io.github.jimbozoomer.jugcraft.lineage.StableCare;

/** A fitted working stable. The gallery is built in a disposable world only. */
public final class StableClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 8 248 12 180 7");
            world.getConnection().waitForChunksRender();
            host.runCommand("time set 2900");
            host.runCommand("weather clear");
            for (String cmd:("""
                    fill -18 245 -14 32 245 21 grass_block
                    fill -17 246 -13 31 246 20 snow
                    fill -1 246 -1 17 246 10 spruce_planks
                    fill 3 246 11 13 246 18 dirt_path
                    fill -8 247 11 2 247 11 spruce_fence
                    fill 14 247 11 23 247 11 spruce_fence
                    fill 0 247 1 16 251 1 white_terracotta
                    fill 0 247 1 16 248 1 dark_oak_planks
                    fill 0 251 1 16 251 1 dark_oak_log[axis=x]
                    fill 0 252 1 16 252 9 spruce_planks
                    fill -1 252 10 17 252 10 dark_oak_stairs[facing=north]
                    fill 0 253 3 16 253 9 dark_oak_planks
                    fill -1 253 9 17 253 9 dark_oak_stairs[facing=north]
                    fill -1 253 10 17 253 10 snow
                    fill 0 254 4 16 254 8 dark_oak_planks
                    fill -1 254 8 17 254 8 dark_oak_stairs[facing=north]
                    fill -1 254 9 17 254 9 snow
                    fill 0 255 5 16 255 7 dark_oak_planks
                    fill -1 255 7 17 255 7 dark_oak_stairs[facing=north]
                    fill -1 255 8 17 255 8 snow
                    fill -1 256 5 17 256 7 snow
                    fill 2 251 2 2 251 7 dark_oak_log[axis=z]
                    fill 8 251 2 8 251 7 dark_oak_log[axis=z]
                    fill 14 251 2 14 251 7 dark_oak_log[axis=z]
                    setblock 5 250 5 lantern[hanging=true]
                    setblock 11 250 5 lantern[hanging=true]
                    setblock 5 251 5 iron_chain
                    setblock 11 251 5 iron_chain
                    fill 4 249 1 6 250 1 glass_pane
                    fill 11 249 1 13 250 1 glass_pane
                    fill 2 247 2 2 251 2 stripped_dark_oak_log
                    fill 8 247 2 8 251 2 stripped_dark_oak_log
                    fill 14 247 2 14 251 2 stripped_dark_oak_log
                    fill 3 247 2 7 247 6 jugcraft:stable_bedding
                    fill 2 247 3 2 247 6 jugcraft:stable_stall_front[facing=east]
                    fill 8 247 3 8 247 6 jugcraft:stable_stall_front[facing=west]
                    fill 2 247 7 8 247 7 jugcraft:stable_stall_front[facing=south]
                    fill 2 248 7 3 248 7 jugcraft:stable_stall_grille[facing=south]
                    fill 7 248 7 8 248 7 jugcraft:stable_stall_grille[facing=south]
                    fill 2 247 8 2 251 8 stripped_dark_oak_log
                    fill 8 247 8 8 251 8 stripped_dark_oak_log
                    fill 14 247 8 14 251 8 stripped_dark_oak_log
                    fill 2 251 8 14 251 8 stripped_dark_oak_log[axis=x]
                    setblock 4 247 7 spruce_fence_gate
                    setblock 5 247 7 spruce_fence_gate
                    """).strip().split("\\R")) host.runCommand(cmd.strip());
            for (int x:new int[]{-7,-4,-1,17,21,24}) {
                int z=Math.floorMod(x*7,9)-2, height=6+Math.floorMod(x,4);
                host.runCommand("fill "+x+" 246 "+z+" "+x+" "+(246+height)+" "+z+" spruce_log");
                for (int i=0;i<height;i++) {
                    int r=(height-i)/3;
                    host.runCommand("fill "+(x-r)+" "+(248+i)+" "+(z-r)+" "+(x+r)+" "+(248+i)+" "+(z+r)+" spruce_leaves[persistent=true]");
                    host.runCommand("fill "+(x-r)+" "+(249+i)+" "+(z-r)+" "+(x+r)+" "+(249+i)+" "+(z+r)+" snow");
                }
            }
            for (String item:("""
                    2 250 9 lantern
                    8 250 9 lantern
                    14 250 9 lantern
                    8 248 9 nameplate
                    2 248 9 shoe
                    7 247 8 water
                    3 247 8 treats
                    6 247 8 manger
                    9 247 2 tack_locker
                    10 247 2 groom_bench
                    11 247 2 grain_bin
                    12 247 2 rug_chest
                    13 247 2 tack_locker
                    9 248 2 halter
                    10 248 2 groom_box
                    11 248 2 oats
                    12 248 2 oils
                    13 248 2 reins
                    9 249 2 rosettes
                    13 249 2 shoe
                    14 249 3 lantern
                    8 249 3 lantern
                    9 247 5 midnight_rail
                    10 247 5 saddle_tree
                    11 247 5 parade_rail
                    12 247 5 clover_rail
                    13 247 5 boots
                    9 247 8 groom_bench
                    9 248 8 ledger
                    13 247 8 steps
                    """).strip().split("\\R"))
                host.runCommand("setblock "+item.strip().replaceFirst(" ([a-z])"," jugcraft:stable_$1")+"[facing=south]");
            host.runOnServer(s -> {
                var level=s.getPlayerList().getPlayers().getFirst().level();
                for (int x=9;x<=13;x++) {
                    BlockEntity bin=level.getBlockEntity(new BlockPos(x,247,2));
                    if (!(bin instanceof KitchenCabinetBlockEntity)) throw new AssertionError("No storage at "+x);
                }
                var horse=EntityTypes.HORSE.create(level,EntitySpawnReason.COMMAND);
                horse.snapTo(5.2,247.06,6,12,0);
                horse.setYHeadRot(12);
                horse.setYBodyRot(12);
                horse.setNoAi(true);
                horse.setPersistenceRequired();
                level.addFreshEntity(horse);
                if (StableCare.entries(level,new BlockPos(9,248,8)).size()<3) throw new AssertionError("Empty ledger");
            });
            int old=c.computeOnClient(mc -> mc.options.fov().get());
            c.getInput().pressKey(o -> o.keyToggleGui);
            try {
                for (String shot:new String[]{"yard 8.5 249.6 21.2 180 4 48","tack 11.4 247.14 8 180 9 42",
                        "blankets 12.1 246.95 7.9 164 22 42","ledger 10.25 247.55 10.1 156 32 36",
                        "stall 6.9 247.27 11.6 166 10 44"}) {
                    String[] p=shot.split(" ");
                    c.runOnClient(mc -> mc.options.fov().set(Integer.parseInt(p[6])));
                    host.runCommand("tp @p "+String.join(" ",java.util.Arrays.copyOfRange(p,1,6)));
                    world.getConnection().waitForChunksRender();
                    c.waitTicks(21);
                    c.takeScreenshot("stud_"+p[0]);
                }
            } finally {
                c.getInput().pressKey(o -> o.keyToggleGui);
                c.runOnClient(mc -> mc.options.fov().set(old));
            }
        }
    }
}
