package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;
import static io.github.jimbozoomer.jugcraft.space.MirrorBasin.*;

public final class MarsMirrorReview implements FabricClientGameTest {
    static BlockPos town(ServerLevel w,int region){
        var grid=CanalSites.of(w);
        var first=grid.nearest(w.getSeed(),BlockPos.ZERO);
        return CanalSites.variant(w.getSeed(),first)==region ? first : RiverMarket.find(grid,w.getSeed(),first,region);
    }
    private static void toggle(net.minecraft.server.MinecraftServer s,BlockPos q,String why){
        var p=s.getPlayerList().getPlayers().getFirst();
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        check(CanalFarm.operate(p,q.below().west()),why);
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            host.runCommand("time set noon");
            host.runCommand("gamerule minecraft:advance_time false");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var q=host.computeOnServer(s->town(s.getLevel(Spaceflight.MARS),1).offset(-33,1,8));
            camera(world,q,-5,1.5,4,230,22);
            ctx.waitTicks(48);
            world.getConnection().waitForChunksRender();
            ctx.takeScreenshot("nursery");
            camera(world,q,1.1,.22,-1.45,37,40);
            ctx.waitTicks(21);
            ctx.takeScreenshot("charged");
            camera(world,q,2.5,.76,.16,94,23);
            ctx.waitTicks(20);
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                check(stage(w,q,CHARGED),"Generated charged basin "+w.getBlockState(q));
                toggle(s,q,"Drain demonstration bed");
                check(stage(w,q,AWAY),"Departure "+w.getBlockState(q));
            });
            ctx.waitTicks(34);
            ctx.takeScreenshot("reed");
            camera(world,q,1.32,.55,2.4,151,16);
            ctx.waitTicks(42);
            ctx.takeScreenshot("crossing");
            ctx.waitTicks(20);
            ctx.takeScreenshot("pollen");
            camera(world,q,.95,.54,-2.3,22,14);
            ctx.waitTicks(18);
            ctx.takeScreenshot("return");
            ctx.waitTicks(19);
            ctx.takeScreenshot("harvest");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                check(stage(w,q,RIPE),"Harvest");
                toggle(s,q,"Refill from Saltstone");
                for(int i=0;i<7;i++){
                    var at=q.offset(i-3,1,6);
                    w.setBlockAndUpdate(at.below(),Mars.ASHLAR.defaultBlockState());
                    w.setBlockAndUpdate(at,BASIN.defaultBlockState().setValue(STAGE,i));
                }
                var table=q.offset(1,1,8);
                w.setBlockAndUpdate(table.below(),Mars.WAVE.defaultBlockState());
                w.setBlockAndUpdate(table,TART.defaultBlockState());
            });
            camera(world,q,0,2,2,0,31);
            ctx.waitTicks(18);
            ctx.takeScreenshot("stages");
            camera(world,q,1.48,.98,8.91,152,51);
            ctx.waitTicks(20);
            ctx.takeScreenshot("tart");
            camera(world,q,-2.1,1.13,4.6,-4,46);
            ctx.waitTicks(15);
            ctx.takeScreenshot("brood");
            var stand=q.offset(-2,1,10);
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                var p=s.getPlayerList().getPlayers().getFirst();
                w.setBlockAndUpdate(stand.below(),CanalFarm.CHANNEL.defaultBlockState().setValue(CanalFarm.WET,true));
                w.setBlockAndUpdate(stand.east().below(),Mars.ASHLAR.defaultBlockState());
                w.setBlockAndUpdate(stand,PortKeepsakes.CLOCK.defaultBlockState());
                w.setBlockAndUpdate(stand.east(),PortKeepsakes.SHIP.defaultBlockState());
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                MarsGameTests.touch(p,stand.east());
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            });
            camera(world,stand,-.1,-.38,-2, -16,18);
            ctx.waitTicks(33);
            ctx.takeScreenshot("keepsakes");
            ctx.waitTicks(70);
            ctx.takeScreenshot("moored");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                check(w.getBlockState(stand.east()).getValue(PortKeepsakes.NOTE)==0,"Last bell");
                check(w.getBlockState(stand).getValue(PortKeepsakes.HAND)>0,"Timer moving");
            });
        }
    }
}
