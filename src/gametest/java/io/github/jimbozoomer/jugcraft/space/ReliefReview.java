package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Private, disposable normal world. Only the camera is staged. Both journeys use the generated stops. */
public final class ReliefReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world=ctx.worldBuilder().adjustSettings(settings->{
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.NORMAL)) settings.setWorldType(preset);
            settings.setSeed("42");
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        }).create()) {
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("difficulty normal");
            host.runCommand("gamemode creative @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(server->{
                var w=server.getLevel(MOON);
                var site=LunarDistricts.of(w).site(w.getSeed(),0,0);
                var center=ReliefPlan.center(site);
                var p=server.getPlayerList().getPlayers().getFirst();
                w.getChunkAt(center);
                var star=lift(w,center);
                p.teleportTo(w,star.getX()+.5,star.getY()+1,star.getZ()+2.5,Set.of(),180,28,true);
                return center;
            });
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(85);
            var stop=host.computeOnServer(s->lift(s.getLevel(MOON),c));
            camera(ctx,world,stop,4,2.2,8,0,1,0);
            shot(ctx,world,"stop");
            camera(ctx,world,stop,0,1,2,0,30,1);
            shot(ctx,world,"below");
            host.runOnServer(s->check(ReliefBoarding.travel(s.getPlayerList().getPlayers().getFirst(),stop),
                    "Lift failed from "+stop));
            ctx.waitTicks(38);
            shot(ctx,world,"board");
            camera(ctx,world,c,21,29,44,0,7,-2);
            shot(ctx,world,"sails");
            camera(ctx,world,c,-42,20,-34,0,9,0);
            shot(ctx,world,"bow");
            camera(ctx,world,c,0,1,14,0,2,4);
            shot(ctx,world,"deck");
            camera(ctx,world,c,3,1,12,4,2.3,10);
            shot(ctx,world,"hatch");
            camera(ctx,world,c,0,1,4,0,1.8,-7);
            shot(ctx,world,"hall");
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(Pleiadian.class,new AABB(c).inflate(21)).size()==3,180);
            camera(ctx,world,c,0,1,-5.1,0,2.22,-8);
            shot(ctx,world,"pilot");
            camera(ctx,world,c,1.1,1.25,-6.6,0,2.92,-8);
            shot(ctx,world,"braid");
            camera(ctx,world,c,-5.5,1,2.1,-11,2.1,0);
            shot(ctx,world,"ward");
            camera(ctx,world,c,-7.3,1,0,-10,2.22,0);
            shot(ctx,world,"medic");
            camera(ctx,world,c,-12,1,1,-14,1.8,0);
            shot(ctx,world,"calf");
            camera(ctx,world,c,7,1,-.55,10,2.19,0);
            shot(ctx,world,"gardener");
            camera(ctx,world,c,11.8,1,1.12,14,1.62,0);
            shot(ctx,world,"garden");
            camera(ctx,world,c,0,1,15,0,1,16);
            host.runOnServer(s->check(ReliefBoarding.travel(s.getPlayerList().getPlayers().getFirst(),c.south(16)),
                    "Ground return failed"));
            ctx.waitTicks(22);
            shot(ctx,world,"returned");
        }
    }
    static BlockPos lift(net.minecraft.server.level.ServerLevel w,BlockPos c){
        var at=c.south(16);
        w.getChunkAt(at);
        check(w.getBlockState(at).is(Relief.DOCK),"Missing dock at "+at);
        for(int i=121;i>=38;i--)if(w.getBlockState(at.atY(i)).is(Relief.LIFT))return at.atY(i);
        throw new AssertionError("Missing lift under "+at);
    }
    static void shot(ClientGameTestContext ctx,TestSingleplayerContext world,String name){
        ctx.waitTicks(12);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("seven_sails_"+name);
    }
    private static void camera(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                               double x,double y,double z,double tx,double ty,double tz) {
        var origin=Vec3.atBottomCenterOf(c);
        var feet=origin.add(x,y,z);
        var target=origin.add(tx,ty,tz);
        world.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            p.teleportTo(server.getLevel(MOON),feet.x,feet.y,feet.z,Set.of(),180,0,true);
            if (p.isCreative() || y>1) {
                p.getAbilities().mayfly=true;
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            }
        });
        ctx.waitFor(mc->mc.player!=null && mc.level!=null && mc.level.dimension().equals(MOON)
                && mc.player.position().distanceToSqr(feet)<.09,200);
        ctx.waitTicks(3);
        ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,target));
    }
}
