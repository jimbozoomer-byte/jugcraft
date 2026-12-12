package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;

/** Inspect all three entrances in generated terrain, and the public workshops beneath them. */
public final class MarsPyramidReview implements FabricClientGameTest {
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
            host.runCommand("gamerule minecraft:advance_weather false");
            host.runCommand("time set noon");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(int region=0;region<3;region++){
                int k=region;
                var c=host.computeOnServer(s->MarsPyramidGameTests.town(s.getLevel(Spaceflight.MARS),k,3));
                host.runCommand("gamemode spectator @p");
                camera(world,c,0,18,3,180,17);
                ctx.waitTicks(70);
                view(ctx,world,c,32,32,12,141,25,"sky_"+k);
                view(ctx,world,c,0,1,1,180,-21,"street_"+k);
                view(ctx,world,c,-23,21,-63,-32,20,"rear_"+k);
                view(ctx,world,c,0,7,-26,180,-9,"archive_"+k);
                switch(k){
                    case 0 -> {
                        view(ctx,world,c,2,11,-15,153,25,"basin");
                        view(ctx,world,c,-5,7,-12,122,29,"source");
                        view(ctx,world,c,-5,7,-20,135,22,"mirror");
                    }
                    case 1 -> {
                        view(ctx,world,c,-11,15,-21,180,-17,"west");
                        view(ctx,world,c,-4,15,-19,-90,4,"span");
                        view(ctx,world,c,11,15,-19,180,-17,"sleep");
                    }
                    case 2 -> {
                        view(ctx,world,c,0,8,-12,180,7,"harp");
                        view(ctx,world,c,0,15,-18,180,90,"floor");
                    }
                }
                switch(k){
                    case 0 -> {
                        view(ctx,world,c,-15,1,-5,180,5,"bath_entry");
                        view(ctx,world,c,-13,-2.8,-25.5,138,24,"salt");
                    }
                    case 1 -> {
                        view(ctx,world,c,1,22,-6,180,3,"silk");
                        view(ctx,world,c,11,15,-24,180,25,"crypt");
                        view(ctx,world,c,0,1,-16,-90,8,"slipway");
                        view(ctx,world,c,-1,1,-5,40,-10,"shade");
                        view(ctx,world,c,17,-2.5,-24,119,13,"wreck");
                    }
                    case 2 -> {
                        view(ctx,world,c,-4,7,-25,0,28,"aisle");
                        view(ctx,world,c,1,-8,-9,155,-9,"concert");
                    }
                }
                var wall=c.offset(EchoRooms.WALL[k]);
                view(ctx,world,wall,0,-1,7,180,1,"gallery_"+k);
                view(ctx,world,wall,3,-1,7,153,8,"room_"+k);
                host.runOnServer(s->{
                    var w=s.getLevel(Spaceflight.MARS);
                    w.setBlockAndUpdate(wall.offset(0,-2,6),TempleCraft.PLINTH.defaultBlockState());
                    w.setBlockAndUpdate(wall.offset(0,-1,6),TempleOrrery.GIFTS[k].defaultBlockState());
                });
                view(ctx,world,wall,.76,-1.5,7.45,152,18,"orrery_"+k);
            }
            // Ask from street height in the last port. Keep the bearings
            // on screen so long coordinates can be checked at normal scale.
            var street=host.computeOnServer(s->MarsPyramidGameTests.town(s.getLevel(Spaceflight.MARS),2,3));
            camera(world,street,0,1,1,180,-21);
            host.runCommand("gamemode creative @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(20);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
                p.setItemInHand(hand,new net.minecraft.world.item.ItemStack(Mars.OCHRE));
                p.setShiftKeyDown(true);
                try{
                    if(!p.gameMode.useItem(p,p.level(),p.getMainHandItem(),hand).consumesAction())
                        throw new AssertionError("Survey from the plaza");
                }finally{p.setShiftKeyDown(false);}
            });
            ctx.waitTicks(12);
            ctx.takeScreenshot("port_survey");
        }
    }
}
