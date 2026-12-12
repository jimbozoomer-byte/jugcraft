package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Watch an actual crossing of both bridges in a generated town. Only move the camera. */
public final class MarsPilotReview implements FabricClientGameTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void camera(TestSingleplayerContext world,BlockPos c,double x,double y,double z,float yaw,float pitch){
        world.getServer().runOnServer(s->s.getPlayerList().getPlayers().getFirst().teleportTo(
                s.getLevel(Spaceflight.MARS),c.getX()+.5+x,c.getY()+y,c.getZ()+.5+z,Set.of(),yaw,pitch,true));
    }
    static Martian pilot(ServerLevel w,BlockPos c){
        var pilot=(Martian)w.getEntity(SurveyRun.id(c));
        check(pilot!=null,"Expected pilot at "+c);
        return pilot;
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            host.runCommand("time set noon");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                return CanalSites.of(w).nearest(w.getSeed(),BlockPos.ZERO);
            });
            camera(world,c,0,1,5,0,45);
            ctx.waitTicks(80);
            world.getConnection().waitForChunksRender();
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                check(CanalFarm.operate(s.getPlayerList().getPlayers().getFirst(),c.offset(0,-1,6)),"Open quay");
                Martian.staff(w,c);
                pilot(w,c);
            });
            host.runCommand("gamemode spectator @p");
            camera(world,c,-3.8,1.25,23.1f,-130,14);
            ctx.waitTicks(24);
            ctx.takeScreenshot("pilot");
            camera(world,c,0,1,29,180,6);
            ctx.waitTicks(90);
            ctx.takeScreenshot("arch");
            boolean south=false,north=false,back=false;
            for(int i=0;i<130;i++){
                double z=host.computeOnServer(s->pilot(s.getLevel(Spaceflight.MARS),c).getZ())-c.getZ()-.5;
                if(i%10==0)System.out.println("[survey] z="+z);
                if(!south && Math.abs(z-SurveyRun.SOUTH)<.001){
                    south=true;
                    camera(world,c,3.6,1.2,30.7f,128,13);
                    ctx.waitTicks(15);
                    ctx.takeScreenshot("stern_landing");
                }
                if(south && !north && Math.abs(z-SurveyRun.NORTH)<.001){
                    north=true;
                    camera(world,c,2.9,.85,12,125,17);
                    ctx.waitTicks(15);
                    ctx.takeScreenshot("chart_landing");
                }
                if(north && Math.abs(z-SurveyRun.MID)<.001){back=true;break;}
                ctx.waitTicks(10);
            }
            check(south && north && back,"Pilot must return via both end stops");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                Martian.staff(w,c);
                check(w.getEntitiesOfClass(Martian.class,new net.minecraft.world.phys.AABB(c).inflate(35),
                        m->m.getType()==Martian.PILOT).size()==1,"One pilot after repeated staffing");
            });
            System.out.println("[survey] Both bridges, all three stops and return passed");
        }
    }
}
