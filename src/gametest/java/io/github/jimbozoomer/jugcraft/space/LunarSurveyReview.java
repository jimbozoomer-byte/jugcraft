package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.view;

public final class LunarSurveyReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            host.runCommand("time set noon");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(int i=0;i<3;i++){
                int k=i;
                var c=host.computeOnServer(s->LunarSurveyGameTests.find(s.getLevel(Spaceflight.MOON),k));
                view(ctx,world,c,12,12,16,144,32,"survey_"+i);
                view(ctx,world,c,0,2,10,180,6,"walk_"+i);
                if(i==0){
                    view(ctx,world,c,3,3,2,135,18,"dome");
                    view(ctx,world,c,-1,2,1,207,23,"scope");
                }
                if(i==1){
                    view(ctx,world,c,7,3,4,122,16,"cabin");
                    view(ctx,world,c,-1,1,1,180,17,"plate");
                }
                if(i==2){
                    view(ctx,world,c,-3,1,7,180,31,"fault");
                    view(ctx,world,c,-3,-6,-1,247,0,"tube");
                    view(ctx,world,c,2,-5,1,233,-5,"nursery");
                    view(ctx,world,c,3,-5,1.35,216,1,"moth");
                }
                var lens=c.offset(LunarSurveyGameTests.LENS[i]);
                view(ctx,world,lens,.85,0,1.6,152,25,"camera_"+i);
                if(i==2){
                    host.runOnServer(s->{
                        var w=s.getLevel(Spaceflight.MOON);
                        for(int j=0;j<3;j++){
                            var at=c.offset(j-1,2,4);
                            w.setBlockAndUpdate(at.north(),LunarMaterials.BRICK.defaultBlockState());
                            w.setBlockAndUpdate(at,FieldPlates.PRINTS[j].defaultBlockState()
                                    .setValue(StationFittings.FACE,net.minecraft.core.Direction.SOUTH));
                        }
                    });
                    view(ctx,world,c,0,1,6,180,2,"prints");
                }
            }
        }
    }
}
