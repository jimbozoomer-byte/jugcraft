package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;

/** Review the descent, shell mosaic, changing beds and both encounter silhouettes. */
public final class MarsSoundingReview implements FabricClientGameTest {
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
            host.runCommand("gamemode creative @p");
            host.runCommand("gamerule minecraft:advance_weather false");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->MarsDestination.CUT.find(s.getLevel(Spaceflight.MARS),BlockPos.ZERO,null));
            var h=RedArchive.hall(c);
            camera(world,c,48,1,-12,0,0);
            ctx.waitTicks(75);
            view(ctx,world,c,45,3,-8,-68,14,"entrance");
            view(ctx,world,c,49,0,-5,0,31,"stairs");
            view(ctx,world,h,16,0,14,90,0,"tunnel");
            view(ctx,world,h,3,0,11,164,-15,"nave");
            view(ctx,world,h,0,0,5,180,-19,"shell");
            view(ctx,world,h,2,0,-6,150,14,"horn");
            view(ctx,world,h,-3,1,2,112,19,"full");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                MarsSoundingGameTests.solve(p,h);
                check(java.util.Arrays.equals(RedArchive.read(p,h,false),RedArchive.GOAL),"Levels");
            });
            view(ctx,world,h,-3,1,2,112,19,"ebb");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                MarsSoundingGameTests.touch(p,RedArchive.voice(h),false);
                check(Undertow.running(p.level(),h),"Keeper");
            });
            view(ctx,world,h,0,0,-7,0,-12,"court");
            view(ctx,world,h,1,0,-5,-50,-4,"scribe");
            view(ctx,world,h,4,1,3,129,-8,"side");
            view(ctx,world,h,0,0,-6,0,-14,"keeper");
            host.runCommand("effect give @p minecraft:resistance 120 4 true");
            host.runCommand("gamemode survival @p");
            boolean saw=false;
            for(int i=0;i<60;i++){
                ctx.waitTicks(2);
                if(host.computeOnServer(s->s.getLevel(Spaceflight.MARS).getEntitiesOfClass(Undertow.class,
                        new net.minecraft.world.phys.AABB(h).inflate(12)).stream()
                        .anyMatch(a->a.getType()==Undertow.KEEPER && a.warning()>0))){
                    ctx.waitTicks(6);
                    ctx.takeScreenshot("call");
                    saw=true;break;
                }
            }
            check(saw,"Survival visitor did not trigger a call");
            ctx.waitTicks(28);
            ctx.takeScreenshot("water");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
