package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.Kind;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;

/** Opt-in portraits. Visit the generated stalls and gate before posing the
 * cattle and a costume lineup in the disposable Milkglass test world. */
public final class LunarRanchReview implements FabricClientGameTest {
    private static void pose(Mob e,BlockPos c,double x,double z,float facing) {
        e.getNavigation().stop();
        e.setNoAi(true);
        e.snapTo(c.getX()+.5+x,c.getY()+1,c.getZ()+.5+z,facing,0);
        e.setYHeadRot(facing);
        e.setYBodyRot(facing);
    }
    @Override public void runTest(ClientGameTestContext ctx) {
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(Kind k:new Kind[]{Kind.BELL,Kind.GATE,Kind.MILK}){
                host.runCommand("gamemode creative @p");
                var c=enter(world,k);
                ctx.waitTicks(90);
                host.runCommand("gamemode spectator @p");
                if(k==Kind.BELL){
                    for(var stand:Lunaryan.posts(k)){
                        int s=Integer.signum(stand.x());
                        view(ctx,world,c,stand.x()-s*2.55,1,stand.z()+.20,s>0 ? -95 : 95,7,stand.role().id());
                    }
                }else if(k==Kind.GATE){
                    view(ctx,world,c,0,-1.65,-19.35,180,-6,"keeper");
                }else pasture(ctx,world,c);
            }
        }
    }

    private static void pasture(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c){
        var host=world.getServer();
        host.runOnServer(server->{
            var w=server.getLevel(Spaceflight.MOON);
            var cattle=w.getEntitiesOfClass(MoonCow.class,new AABB(c).inflate(34));
            var adult=cattle.stream().filter(e->!e.isBaby() && e.dark()).findFirst().orElseThrow();
            var calf=cattle.stream().filter(MoonCow::isBaby).findFirst().orElseThrow();
            for(var cow:cattle)pose(cow,c,cow==adult?7.2:cow==calf?3.4:cow.dark()?-7:-4,19,155);
            var hand=Lunaryan.Role.DAIRY.type.create(w,EntitySpawnReason.COMMAND);
            pose(hand,c,5.1,18.5,164);
            w.addFreshEntity(hand);
        });
        view(ctx,world,c,4.3,1.18,14.5,-14,7,"herd");
        view(ctx,world,c,3.1,1.12,16.2,-41,7,"rancher");
        view(ctx,world,c,5.25,1,16.15,4,10,"cheese");
        // Sample an entire idle cycle without changing the renderer clock.
        for(int i=0;i<10;i++)
            view(ctx,world,c,4.35,.90,15.68,-17,6,"pasture_"+i);
        view(ctx,world,c,5.92,1.17,15.97,17,11,"wedge");
        host.runOnServer(server->{
            var w=server.getLevel(Spaceflight.MOON);
            w.setBlockAndUpdate(c.offset(0,1,13),GateKeeper.MASK.defaultBlockState());
        });
        view(ctx,world,c,.55,.07,11.35,18,32,"effigy");
        host.runOnServer(server->{
            var w=server.getLevel(Spaceflight.MOON);
            w.removeBlock(c.offset(0,1,13),false);
            int i=0;
            for(var role:new Lunaryan.Role[]{Lunaryan.Role.CHARTER,Lunaryan.Role.TUNER,
                    Lunaryan.Role.DAIRY,Lunaryan.Role.PORTER,Lunaryan.Role.WARDEN}){
                var e=role.type.create(w,EntitySpawnReason.COMMAND);
                pose(e,c,(i-2)*1.55,10,180-(i-2)*9);
                w.addFreshEntity(e);
                i++;
            }
        });
        view(ctx,world,c,0,.85,6.25,0,7,"crew");
        view(ctx,world,c,0,1.3,13.7,180,12,"backs");
    }
}
