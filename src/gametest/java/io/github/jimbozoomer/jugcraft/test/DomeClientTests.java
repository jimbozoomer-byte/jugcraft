package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.NightChartScreen;
import io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class DomeClientTests implements FabricClientGameTest {
    private static final BlockPos CLOCK=new BlockPos(20,241,12);

    private static void check(ServerLevel level,BlockPos pos,boolean on) {
        var s=level.getBlockState(pos);
        if (!(s.getBlock() instanceof PatternClock)
                || level.getSignal(pos,Direction.UP)!=(on?15:0)
                || !level.getBlockState(pos.above()).is(Blocks.REDSTONE_LAMP)
                || level.getBlockState(pos.above()).getValue(BlockStateProperties.LIT)!=on)
            throw new AssertionError("Expected clock and adjacent lamp "+on+" at "+pos+" but found "+s+" / "+level.getBlockState(pos.above()));
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 18000");
            server.runCommand("tp @p 16 246 16");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill -21 239 -19 53 239 54 minecraft:grass_block");
            server.runCommand("place template jugcraft:town/observatory 0 239 0");
            c.waitTicks(45);
            server.runOnServer(s->{
                check(s.overworld(),CLOCK,true);
                check(s.overworld(),CLOCK.south(4),false);
            });
            c.getInput().pressKey(o->o.keyToggleGui);
            for (String line:new String[]{
                    "midnight 32 248 49 154 -4","instrument 23 252 20 118 -5",
                    "observer 12 253 7 -27 10","lobby 16.5 241 26 180 4",
                    "dials 18.85 241 13.45 233 8","darkroom 14 241 10 -157 9",
                    "drive 19 248 21 152 -22","port 9.5 251 14 -66 -11"}) {
                var fields=line.split(" ",2);
                server.runCommand("tp @p "+fields[1]);
                world.getConnection().waitForChunksRender();
                c.waitTicks(18);
                c.takeScreenshot("dome_"+fields[0]);
            }
            server.runCommand("time set 5000");
            server.runCommand("tp @p 23 251 13 69 -12");
            c.waitTicks(30);
            c.takeScreenshot("dome_daylight");
            server.runCommand("time set 18000");
            c.waitTicks(28);
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 18 241 12");
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var stack=new ItemStack(Items.SPYGLASS);
                p.setItemInHand(InteractionHand.MAIN_HAND,stack);
                s.overworld().getBlockState(CLOCK).useItemOn(stack,p.level(),p,InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(CLOCK),Direction.WEST,CLOCK,false));
            });
            c.waitTicks(28);
            server.runOnServer(s->{
                if (!s.overworld().getBlockState(CLOCK).getValue(PatternClock.OPTICAL)) throw new AssertionError("Mode");
                check(s.overworld(),CLOCK,false);
                // Clear the roof in this test world and substitute an adjacent lamp for the obstructing one.
                for(int i=1;i<32;i++) s.overworld().setBlockAndUpdate(CLOCK.above(i),Blocks.AIR.defaultBlockState());
                s.overworld().setBlockAndUpdate(CLOCK.north(),Blocks.REDSTONE_LAMP.defaultBlockState());
                var pos=new BlockPos(16,241,19);
                openChart(s.getPlayerList().getPlayers().getFirst(),pos);
            });
            c.waitTicks(15);
            c.runOnClient(mc->{
                if (!(mc.gui.screen() instanceof NightChartScreen)) throw new AssertionError("Public forecast");
                mc.gui.setScreen(null);
            });
            server.runCommand("gamemode spectator @p");
            c.waitTicks(30);
            server.runOnServer(s->{
                if (!s.overworld().getBlockState(CLOCK.north()).getValue(BlockStateProperties.LIT))
                    throw new AssertionError("Open sky did not reactivate the clock");
            });
            server.runCommand("time set 114000");
            server.runCommand("tp @p 16 244 23");
            c.waitTicks(40);
            server.runOnServer(s->check(s.overworld(),CLOCK.south(4),true));
            server.runCommand("time set 3000");
            server.runCommand("tp @p 33 252 49 153 4");
            world.getConnection().waitForChunksRender();
            c.waitTicks(35);
            server.runOnServer(s->check(s.overworld(),CLOCK.south(4),false));
            c.takeScreenshot("dome_front");
            server.runCommand("tp @p 6 266 39 204 32");
            world.getConnection().waitForChunksRender();
            c.waitTicks(23);
            c.takeScreenshot("dome_slit");
            c.getInput().pressKey(o->o.keyToggleGui);
        }
    }

    private static void openChart(net.minecraft.server.level.ServerPlayer p,BlockPos pos) {
        p.level().getBlockState(pos).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
    }
}
