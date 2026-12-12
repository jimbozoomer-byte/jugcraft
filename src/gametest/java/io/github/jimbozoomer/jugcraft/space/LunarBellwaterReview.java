package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;

/** Streets, submerged baskets and the keeper's counter in ordinary lunar light. */
public final class LunarBellwaterReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().create()) {
            var host = world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode creative @p");
            var center = enter(world, LunarDistricts.Kind.BELL);
            ctx.waitTicks(80);
            host.runCommand("gamemode spectator @p");
            host.runCommand("effect clear @p");
            host.runCommand("execute in jugcraft:moon run summon jugcraft:bell_willow_market_skiff "
                    +(center.getX()+17.5)+" "+(center.getY()-.15)+" "+(center.getZ()+17.5)+" {Rotation:[-90f,0f]}");
            view(ctx, world, center, 13.4, .65, 18.5, -110, 12, "skiff");
            view(ctx, world, center, 16.1, .10, 19.4, -157, 24, "loaded_hull");
            view(ctx, world, center, 7, 1.5, 12, -70, 6, "bridgehead");
            view(ctx, world, center, 14.2, 1, 15, -79, 9, "jetty");
            view(ctx, world, center, 12, -.68, 14.78, 180, 49, "basket");
            // Photograph the counter as a customer so the resident greets the camera.
            host.runCommand("gamemode creative @p");
            view(ctx, world, center, 20.85, 1.0, 15.53, -103, 10, "keeper");
            view(ctx, world, center, 20.25, 1.2, 14.8, -83, 18, "counter");
            view(ctx, world, center, 21.2, 1.4, 14.25, -105, 42, "chowder");
            // Clear the photographed hull, then board at the western mouth.
            // Use real forward input through the finished canal in Survival.
            host.runCommand("execute in jugcraft:moon run kill @e[type=jugcraft:bell_willow_market_skiff]");
            var start=(center.getX()+8.5)+" "+(center.getY()-.1)+" "+(center.getZ()+17.5);
            host.runCommand("gamemode survival @p");
            host.runCommand("execute in jugcraft:moon run tp @p "+start+" -90 0");
            host.runCommand("execute in jugcraft:moon run summon jugcraft:bell_willow_market_skiff "+start+" {Rotation:[-90f,0f]}");
            host.runCommand("execute in jugcraft:moon run tp @e[type=jugcraft:bell_willow_market_skiff,limit=1] "+start+" -90 0");
            host.runCommand("execute in jugcraft:moon run ride @p mount @e[type=jugcraft:bell_willow_market_skiff,sort=nearest,limit=1]");
            ctx.waitFor(mc->mc.player.getVehicle()!=null,100);
            host.runOnServer(server->{
                var pilot=server.getPlayerList().getPlayers().getFirst();
                var hold=(net.minecraft.world.entity.vehicle.boat.ChestBoat)pilot.getVehicle();
                hold.setItem(0,new net.minecraft.world.item.ItemStack(Bellwater.MUSSEL,8));
                pilot.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.item.ItemStack(Bellwater.MUSSEL));
            });
            ctx.getInput().holdKey(options->options.keyUp);
            try {
                ctx.waitFor(mc->mc.player.getVehicle()!=null && mc.player.getVehicle().getX()>center.getX()+19.5,140);
                host.runOnServer(server->{
                    var boat=server.getPlayerList().getPlayers().getFirst().getVehicle();
                    if(boat!=null)io.github.jimbozoomer.jugcraft.Jugcraft.LOGGER.info("Market skiff at {} facing {}",boat.position(),boat.getYRot());
                });
                // Release the oars while there is still room to turn toward the counter.
            } finally {
                ctx.getInput().releaseKey(options->options.keyUp);
            }
            ctx.waitTicks(12);
            ctx.runOnClient(mc->{
                var pilot=mc.player;
                var keeper=mc.level.getEntitiesOfClass(Lunaryan.class,pilot.getBoundingBox().inflate(10),
                        npc->npc.role()==Lunaryan.Role.SHELLKEEPER).getFirst();
                var target=keeper.getBoundingBox().getCenter();
                pilot.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,target);
                io.github.jimbozoomer.jugcraft.Jugcraft.LOGGER.info("Skiff handoff at {} looking at {} (range {})",
                        pilot.position(),target,pilot.getEyePosition().distanceTo(target));
            });
            ctx.waitTicks(4);
            if(!ctx.computeOnClient(mc->mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                    && hit.getEntity() instanceof Lunaryan keeper && keeper.role()==Lunaryan.Role.SHELLKEEPER))
                throw new AssertionError("The pilot must be able to target the keeper from the slip");
            ctx.takeScreenshot("arrive_by_water");
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitFor(mc->mc.player.getInventory().countItem(Spaceflight.SELENITE.asItem())==1,80);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                if(!(p.getVehicle() instanceof net.minecraft.world.entity.vehicle.boat.ChestBoat hold)
                        || hold.countItem(Bellwater.MUSSEL)!=0 || !p.getMainHandItem().is(Bellwater.MUSSEL))
                    throw new AssertionError("Trade must leave the sample and rider on board");
            });
        }
    }
}
