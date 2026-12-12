package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;

/** Survey the glassworks, both tube routes and the orchard in ordinary light. */
public final class MarsCutReview implements FabricClientGameTest {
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
            check(c!=null,"Missing crossing");
            camera(world,c,31,1,-6,180,0);
            ctx.waitTicks(80);
            view(ctx,world,c,28,3,7,0,12,"herd");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                var herd=w.getEntitiesOfClass(Sailback.class,new net.minecraft.world.phys.AABB(c).inflate(60));
                check(herd.size()==2,"Expect a pair of pack animals, found "+herd.size());
                var p=s.getPlayerList().getPlayers().getFirst();
                for(var a:herd){
                    boolean pale=a.pale();
                    a.setNoAi(true);
                    a.snapTo(c.getX()+(pale ? 32.5 : 26.5),c.getY()+1,c.getZ()+13.5,pale ? 155 : 240,0);
                    a.setYBodyRot(a.getYRot());a.setYHeadRot(a.getYRot());
                    if(!pale){
                        p.teleportTo(a.getX(),a.getY(),a.getZ()-2);
                        MarsCutGameTests.use(p,a,new net.minecraft.world.item.ItemStack(MirrorBasin.FRUIT),false);
                        MarsCutGameTests.use(p,a,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST),false);
                        check(a.packed(),"Harness did not fit");
                    }
                }
            });
            view(ctx,world,c,29,1,10,45,10,"panniers");
            view(ctx,world,c,31,1,10,-25,10,"salt");
            view(ctx,world,c,0,73,0,180,90,"plan");
            view(ctx,world,c,17,20,38,158,31,"cut");
            view(ctx,world,c,-3,3,18,190,8,"span");
            view(ctx,world,c,12,1,-6,90,0,"tube");
            view(ctx,world,c,20,1,-6,-90,0,"market");
            view(ctx,world,c,30,1,-7,180,0,"glazier");
            view(ctx,world,c,29,1,3,-90,0,"kiln");
            view(ctx,world,c,-31,-6,-6,90,1,"garden");
            view(ctx,world,c,-42,-6,-9,198,-5,"dates");
            view(ctx,world,c,-39,-6,-7,150,14,"pipes");
            view(ctx,world,c,-42,-6,-10,200,-8,"close");
            view(ctx,world,c,-2,4,18,142,28,"break");
            view(ctx,world,c,5,-10,7,170,6,"stream");
            view(ctx,world,c,-8,-4,10,180,38,"descent");
            view(ctx,world,c,-15,-16,-4,52,4,"nursery");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                for(int x=-23;x<=-18;x++){
                    var at=c.offset(x,-16,-6+(int)Math.round(.065*(x+20)*(x+20)));
                    var den=w.getBlockState(at);
                    if(den.is(ShellDen.DEN))w.setBlockAndUpdate(at,den.setValue(ShellDen.PHASE,x%2==0 ? 2 : 1));
                }
            });
            view(ctx,world,c,-20,-16,-3,180,24,"shells");
            view(ctx,world,c,-15,1,-6,90,-12,"garden_gate");
        }
    }
}
