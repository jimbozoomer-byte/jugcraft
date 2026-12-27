package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.LunarGameTests.*;

public final class LunarFissureReview implements FabricClientGameTest {
    private static void look(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             double x,double y,double z,float yaw,float pitch,String label){
        world.getServer().runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            p.teleportTo(s.getLevel(Spaceflight.MOON),c.getX()+.5+x,c.getY()+y,c.getZ()+.5+z,Set.of(),yaw,pitch,true);
            p.getAbilities().flying=true;
            p.onUpdateAbilities();
        });
        ctx.waitTicks(30);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot(label);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
        }).create()){
            world.getConnection().waitForChunksRender();
            var host=world.getServer();
            host.runCommand("gamemode creative @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->{
                var w=s.getLevel(Spaceflight.MOON);
                return upper(w,find(w,LunarDistricts.Kind.BELL));
            });
            int d=MoonFissure.side(c);
            look(ctx,world,c,-d,4,10,-120*d,32,"lip");
            look(ctx,world,c,1.6*d,.55,5,-90*d,30,"steps");
            look(ctx,world,c,6*d,-2,5,0,81,"first");
            look(ctx,world,c,5.98*d,-10,5,90*d,33,"shelf");
            var low=c.below(LunarArchive.DEPTH);
            look(ctx,world,low,0,.7,1,48,12,"books");
            look(ctx,world,low,-3,0,3,0,77,"second");
            look(ctx,world,c.atY(LunarDistricts.STREET+1),0,1,8,139,-17,"street");
        }
    }
}
