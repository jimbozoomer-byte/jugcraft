package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;
import static io.github.jimbozoomer.jugcraft.space.MarsGameTests.touch;

public final class MarsDustReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("time set noon");
            host.runCommand("gamerule minecraft:advance_time false");
            host.runCommand("gamemode creative @p");
            host.runCommand("gamerule minecraft:advance_weather true");
            var c=host.computeOnServer(s->ZeroSites.find(s.getLevel(Spaceflight.MARS),BlockPos.ZERO,null));
            camera(world,c,-17,1,22,175,-10);
            ctx.waitTicks(70);
            world.getConnection().waitForChunksRender();
            ctx.takeScreenshot("calm");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var hand=InteractionHand.OFF_HAND;
                p.setItemInHand(hand,new net.minecraft.world.item.ItemStack(ShoreReply.CHART));
                ShoreReply.CHART.use(p.level(),p,hand);
                var pin=ChartBearing.held(p.getMainHandItem(),p.getOffhandItem(),p.getX(),p.getZ());
                var mast=ZeroSites.mast(c);
                long distance=Math.round(Math.hypot(mast.getX()+.5-p.getX(),mast.getZ()+.5-p.getZ()));
                check(pin!=null && pin.metres()==distance,"Held chart follows the mast from "+p.position()+" got "+pin);
            });
            host.runOnServer(s->s.getLevel(Spaceflight.MARS).getDataStorage()
                    .set(DustFront.Season.DATA,new DustFront.Season(-96)));
            ctx.waitTicks(76);
            ctx.takeScreenshot("wind");
            ctx.waitTicks(85);
            ctx.takeScreenshot("breakthrough");
            check(host.computeOnServer(s->s.getLevel(Spaceflight.MARS).isEmptyBlock(c.offset(-18,2,10))),
                    "A real server tick must clear the doorway");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(65);
            ctx.takeScreenshot("door");
            camera(world,c,-20,1,5,0,0);
            ctx.waitTicks(85);
            ctx.takeScreenshot("shelter");
            host.runOnServer(s->s.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY));
            host.runCommand("gamerule minecraft:advance_weather false");
            camera(world,c,-17,1,22,175,-10);
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(85);
            ctx.takeScreenshot("clear");
        }
    }
}
