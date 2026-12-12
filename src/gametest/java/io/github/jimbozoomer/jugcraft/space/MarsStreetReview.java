package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;

/** Compare the three street plans at the same scale, then inspect them on foot. */
public final class MarsStreetReview implements FabricClientGameTest {
    private static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             double x,double y,double z,float yaw,float pitch,String name){
        camera(world,c,x,y,z,yaw,pitch);
        ctx.waitTicks(28);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot(name);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            host.runCommand("time set noon");
            host.runCommand("gamerule minecraft:advance_time false");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(int k=0;k<3;k++){
                int region=k;
                var c=host.computeOnServer(s->{
                    var w=s.getLevel(Spaceflight.MARS);
                    var grid=CanalSites.of(w);
                    var first=grid.nearest(w.getSeed(),BlockPos.ZERO);
                    return CanalSites.variant(w.getSeed(),first)==region ? first :
                            RiverMarket.find(grid,w.getSeed(),first,region);
                });
                check(c!=null,"Missing region "+k);
                System.out.println("[survey] region "+k+" at "+c);
                camera(world,c,-23,17,16,180,45);
                ctx.waitTicks(80);
                view(ctx,world,c,-24,48,12,180,90,"plan_"+k);
                view(ctx,world,c,-4,23,39,142,28,"market_"+k);
                view(ctx,world,c,-12,1,-1,90,0,"counter_"+k);
                view(ctx,world,c,6,3,31,164,2,"bridges_"+k);
                switch(k){
                    case 0 -> {
                        view(ctx,world,c,-29,8,24,127,38,"well");
                        view(ctx,world,c,-21,2,20,107,9,"stair_loom");
                        view(ctx,world,c,-39,-5,17,180,-15,"waterline");
                    }
                    case 1 -> {
                        view(ctx,world,c,-32,4,4,34,4,"dye_lane");
                        view(ctx,world,c,-32,1,5,161,9,"sails_loom");
                        view(ctx,world,c,-35,1,22,146,-14,"bolts");
                    }
                    default -> {
                        view(ctx,world,c,-18,10,21,122,21,"theatre");
                        view(ctx,world,c,-25,1,28,15,9,"harp_loom");
                        view(ctx,world,c,-39,4,14,-90,6,"seats");
                    }
                }
            }
        }
    }
}
