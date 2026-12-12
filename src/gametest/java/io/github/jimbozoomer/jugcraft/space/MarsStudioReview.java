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

public final class MarsStudioReview implements FabricClientGameTest {
    private static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             double x,double y,double z,float yaw,float pitch,String label){
        camera(world,c,x,y,z,yaw,pitch);
        ctx.waitTicks(23);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot(label);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("time set noon");
            host.runCommand("gamerule minecraft:advance_time false");
            host.runCommand("gamemode creative @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->ZeroSites.find(s.getLevel(Spaceflight.MARS),BlockPos.ZERO,null));
            check(c!=null,"No buried port");
            camera(world,c,-18,2,17,180,8);
            ctx.waitTicks(75);
            view(ctx,world,c,-4,17,36,155,21,"ridge");
            view(ctx,world,c,-17,1,19,170,-14,"crust");
            host.runOnServer(s->touch(s.getPlayerList().getPlayers().getFirst(),ZeroSites.mast(c)));
            ctx.waitTicks(14);
            ctx.takeScreenshot("gust");
            ctx.waitTicks(88);
            ctx.takeScreenshot("open");
            view(ctx,world,c,-16,1,7,151,0,"stage");
            view(ctx,world,c,-21,1,7,189,7,"camera");
            view(ctx,world,c,-20,1,4,180,-5,"take_one");
            camera(world,c,-23.5,1.5,4.55,0,-8);
            ctx.waitTicks(18);
            host.runOnServer(s->touch(s.getPlayerList().getPlayers().getFirst(),ZeroWorks.reel(c,0)));
            ctx.waitTicks(35);
            ctx.takeScreenshot("film_0_early");
            ctx.waitTicks(83);
            ctx.takeScreenshot("film_0_late");
            view(ctx,world,c,-12,1,-7,83,0,"warehouse");
            camera(world,c,-15.5,1.5,-6.45,180,-8);
            ctx.waitTicks(18);
            host.runOnServer(s->touch(s.getPlayerList().getPlayers().getFirst(),ZeroWorks.reel(c,1)));
            ctx.waitTicks(35);
            ctx.takeScreenshot("film_1_early");
            ctx.waitTicks(83);
            ctx.takeScreenshot("film_1_late");
            view(ctx,world,c,-28,1,5,155,3,"bunks");
            view(ctx,world,c,-8,1,5,180,34,"stairs");
            view(ctx,world,c,-13,-9,-4,152,9,"platform");
            host.runOnServer(s->StudioTram.call(s.getPlayerList().getPlayers().getFirst(),StudioTram.bell(c,StudioTram.WEST)));
            view(ctx,world,c,-11,-9,-6,128,12,"tram");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var tram=(StudioTram)p.level().getEntity(StudioTram.id(c));
                check(tram!=null,"Car arrived");
                p.teleportTo(tram.getX(),tram.getY(),tram.getZ()+2);
                p.setYRot(-90);
                tram.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                check(p.getVehicle()==tram,"Boarded");
            });
            ctx.waitTicks(12);
            ctx.runOnClient(mc->{mc.player.setYRot(-90);mc.player.setXRot(0);});
            ctx.waitTicks(108);
            ctx.takeScreenshot("crossing");
            ctx.waitTicks(190);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                check(!p.isPassenger() && p.getX()>c.getX()+17,"Arrived aboard tram");
            });
            view(ctx,world,c,25,-9,-5,0,8,"harbor");
            view(ctx,world,c,17,-9,-4,-34,7,"balcony");
            view(ctx,world,c,15,-14,3,-59,-12,"hull");
            view(ctx,world,c,24,-16,15,-22,4,"porter");
            camera(world,c,25.5,-15.45,15.5,0,-8);
            ctx.waitTicks(18);
            host.runOnServer(s->touch(s.getPlayerList().getPlayers().getFirst(),ZeroWorks.reel(c,2)));
            ctx.waitTicks(35);
            ctx.takeScreenshot("film_2_early");
            ctx.waitTicks(83);
            ctx.takeScreenshot("film_2_late");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var at=c.offset(23,-16,16);
                p.level().setBlockAndUpdate(at,ShoreReply.TABLE.defaultBlockState());
                p.setItemInHand(InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(LunarArchive.BOXES[0]));
                ShoreReply.fromSea(p,p.getMainHandItem());
                touch(p,at);
            });
            view(ctx,world,c,23.5,-15.6,14.5,19,40,"projection");
            ctx.waitTicks(90);
            ctx.takeScreenshot("shoreline");
            System.out.println("[survey] Reached the buried port and played the reply at "+c);
        }
    }
}
