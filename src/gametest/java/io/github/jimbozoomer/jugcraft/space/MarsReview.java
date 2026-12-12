package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class MarsReview implements FabricClientGameTest {
    private static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             int x,int y,int z,int yaw,int pitch,String name){
        world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().teleportTo(
                server.getLevel(Spaceflight.MARS),c.getX()+.5+x,c.getY()+y,c.getZ()+.5+z,Set.of(),yaw,pitch,true));
        ctx.waitTicks(25);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("mars_"+name);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(server->{
                var w=server.getLevel(Spaceflight.MARS);
                if(w==null)throw new AssertionError("Mars missing");
                return CanalSites.of(w).nearest(w.getSeed(),BlockPos.ZERO);
            });
            view(ctx,world,c,29,23,39,149,24,"skyline");
            view(ctx,world,c,-3,2,21,-173,-9,"quay");
            view(ctx,world,c,7,3,3,164,-17,"temple");
            view(ctx,world,c,0,7,-19,180,1,"sanctuary");
            view(ctx,world,c,-19,2,21,180,-8,"market");
            view(ctx,world,c,9,4,22,-149,12,"farms");
            view(ctx,world,c,0,39,-6,180,90,"plan");
            view(ctx,world,c,9,1,13,-90,0,"grower");
            host.runOnServer(server->{
                var w=server.getLevel(Spaceflight.MARS);
                var trader=w.getEntity(Martian.id(Martian.post(c,false)));
                if(trader instanceof Martian m){
                    m.setNoAi(true);
                    m.setYRot(-90);m.setYHeadRot(-90);m.setYBodyRot(-90);
                }
            });
            view(ctx,world,c,-14,2,-1,90,10,"surveyor");
            view(ctx,world,c,14,2,11,163,31,"orchard");
            view(ctx,world,c,14,2,20,-45,28,"reeds");
            view(ctx,world,c,14,2,24,90,36,"gate");
            view(ctx,world,c,0,-3,-22,180,0,"shore");
            view(ctx,world,c,0,8,-24,180,8,"dials");
            view(ctx,world,c,-97,41,25,90,12,"seabed");
            view(ctx,world,c,-28,8,-4,-54,-14,"sun");
            view(ctx,world,c,19,2,17,-81,18,"flock");
            view(ctx,world,c,21,1,-6,14,8,"house");
            view(ctx,world,c,-18,1,8,71,12,"pottery");
            view(ctx,world,c,27,8,7,129,20,"roofs");
            view(ctx,world,c,16,2,14,151,27,"produce");
            view(ctx,world,c,24,2,16,86,20,"pen");
            // Photograph actual generated examples rather than assembling an exhibit.
            for(int k=0;k<3;k++){
                final int kind=k;
                var site=host.computeOnServer(server->{
                    var w=server.getLevel(Spaceflight.MARS);
                    return CanalSites.variant(w.getSeed(),c)==kind ? c : RiverMarket.find(CanalSites.of(w),w.getSeed(),c,kind);
                });
                if(site==null)throw new AssertionError("No regional sample");
                view(ctx,world,site,38,10,-12,151,14,"district_"+k);
                view(ctx,world,site,30,k==0 ? 5 : 3,-18,180,k==0 ? 5 : -9,"inside_"+k);
                if(k==0){
                    view(ctx,world,site,FaceMesa.X,60,FaceMesa.Z,180,90,"face");
                    view(ctx,world,site,FaceMesa.X+7,14,FaceMesa.Z-4,135,62,"mirror");
                    host.runCommand("gamemode creative @p");
                    host.runOnServer(server->{
                        var p=server.getPlayerList().getPlayers().getFirst();
                        MarsGameTests.touch(p,FaceMesa.eye(site));
                        MarsGameTests.touch(p,FaceMesa.eye(site));
                    });
                    ctx.waitTicks(3);
                    ctx.takeScreenshot("mars_sunset");
                    host.runCommand("gamemode spectator @p");
                }
            }
            view(ctx,world,c,-3,2,10,-90,63,"chart");
            host.runCommand("gamemode creative @p");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                if(!CanalFarm.operate(p,c.offset(0,-1,6)))throw new AssertionError("Flood for market");
            });
            host.runCommand("gamemode spectator @p");
            view(ctx,world,c,-3,1,11,-129,55,"afloat");
            view(ctx,world,c,1,2,8,59,32,"berth");
            // Supplement the generated town views with a staged serving comparison.
            host.runOnServer(server->{
                var w=server.getLevel(Spaceflight.MARS);
                for(int x=5;x<=8;x++){
                    var counter=c.offset(x,1,2);
                    w.setBlockAndUpdate(counter,Mars.ASHLAR.defaultBlockState());
                    if(x==6 || x==7)w.setBlockAndUpdate(counter.above(),
                            (x==6 ? FarmLetters.FIGS : FarmLetters.GRATIN).defaultBlockState());
                }
            });
            view(ctx,world,c,6,3,4,166,49,"recipes");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(String page:new String[]{"letters","mars","sluices","beds","flock","river","charts_mars","mirror_mars","shore"}){
                ctx.runOnClient(mc->mc.player.connection.sendCommand("flightguide "+page));
                ctx.waitTicks(7);
                ctx.runOnClient(mc->{
                    if(mc.gui.screen()==null || !mc.gui.screen().getClass().getSimpleName().equals("FlightGuide"))
                        throw new AssertionError("Missing guide page "+page);
                });
                ctx.takeScreenshot("guide_"+page);
                if(page.equals("shore")){
                    ctx.getInput().pressKey(InputConstants.KEY_I);
                    ctx.waitTicks(4);
                    ctx.takeScreenshot("guide_index");
                }
                ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
                ctx.waitTicks(3);
            }
        }
    }
}
