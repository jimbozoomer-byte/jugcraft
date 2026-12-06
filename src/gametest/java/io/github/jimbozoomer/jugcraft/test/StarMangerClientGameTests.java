package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import io.github.jimbozoomer.jugcraft.concordance.sky.StarManger;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;

/** All seven baked states, a close inspection and a night lighting check in a disposable world. */
public final class StarMangerClientGameTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(s->s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 8.5 248 11.5 180 24");
            world.getConnection().waitForChunksRender();
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 0 246 0 16 246 15 jugcraft:aged_maple_planks");
            server.runCommand("fill 0 247 1 16 250 1 minecraft:stripped_spruce_log");
            server.runCommand("fill 0 247 2 16 247 2 minecraft:hay_block");
            server.runCommand("fill 0 247 4 16 247 4 minecraft:spruce_fence");
            for (int x:new int[]{1,5,11,15}) {
                server.runCommand("setblock "+x+" 248 4 minecraft:lantern");
            }
            server.runCommand("summon minecraft:cow 8 247 3 {NoAI:1b,Rotation:[0f,0f]}");
            for (int i=0;i<7;i++)
                server.runCommand("setblock "+(2+2*i)+" 247 6 jugcraft:star_manger[facing=south,offering="+i+"]");
            c.waitFor(mc->mc.level!=null && mc.level.getBlockState(new BlockPos(14,247,6)).is(Sky.STAR_MANGER)
                    && mc.level.getBlockState(new BlockPos(14,247,6)).getValue(StarManger.MEAL)==6);
            c.getInput().pressKey(o->o.keyToggleGui);
            c.runOnClient(mc->mc.options.fov().set(55));
            server.runCommand("tp @p 8.5 249.7 14.5 180 21");
            c.waitTicks(30);
            c.takeScreenshot("manger_offerings");
            server.runCommand("tp @p 5.45 247.6 8.35 153 28");
            c.waitTicks(20);
            c.takeScreenshot("manger_gold");
            server.runCommand("tp @p 11.4 247.8 8.35 153 27");
            c.waitTicks(20);
            c.takeScreenshot("manger_crystal");
            server.runCommand("time set midnight");
            server.runCommand("tp @p 8.5 247.4 9 180 16");
            c.waitTicks(25);
            c.takeScreenshot("manger_night");
            c.getInput().pressKey(o->o.keyToggleGui);
        }
    }
}
