package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;

/** Streets, submerged baskets and the keeper's counter in ordinary lunar light. */
public final class LunarBellwaterReview implements FabricClientGameTest {
    private static Lunaryan shorehand(ServerLevel level, BlockPos c) {
        var hands=level.getEntitiesOfClass(Lunaryan.class,new AABB(c).inflate(32),
                npc->npc.role()==Lunaryan.Role.SHOREHAND);
        if (hands.size()!=1) throw new AssertionError("Expected one shorehand, got "+hands.size());
        return hands.getFirst();
    }

    private static void rounds(ClientGameTestContext ctx, TestSingleplayerContext world, BlockPos c) {
        var host=world.getServer();
        var resident=host.computeOnServer(server->{
            var w=server.getLevel(Spaceflight.MOON);
            var hand=shorehand(w,c);
            if (!hand.blockPosition().equals(c.offset(15,1,15)))
                throw new AssertionError("Expected the north inspection, got "+hand.position());
            Lunaryan.staff(w,new LunarDistricts.Site(c,LunarDistricts.Kind.BELL));
            if (shorehand(w,c)!=hand || !hand.blockPosition().equals(c.offset(15,1,15)))
                throw new AssertionError("Restaffing must preserve the same hand on the jetty");
            return hand.getUUID();
        });
        view(ctx,world,c,15,1,12.3,0,10,"shorehand");
        view(ctx,world,c,15,1.2,17.9,180,15,"shorehand_back");
        view(ctx,world,c,10,3,9,-40,22,"shorehand_jetty");

        var barrier=c.offset(14,1,15);
        host.runOnServer(server->{
            var w=server.getLevel(Spaceflight.MOON);
            if (!w.isEmptyBlock(barrier)) throw new AssertionError("The willow jetty is obstructed");
            w.setBlockAndUpdate(barrier,Blocks.STONE.defaultBlockState());
        });
        host.runCommand("time set 1200");
        ctx.waitTicks(70);
        host.runOnServer(server->{
            var w=server.getLevel(Spaceflight.MOON);
            if (!shorehand(w,c).blockPosition().equals(c.offset(15,1,15)) || !w.getBlockState(barrier).is(Blocks.STONE))
                throw new AssertionError("The hand must wait and leave a blocked plank alone");
            w.removeBlock(barrier,false);
        });
        ctx.waitTicks(125);
        host.runOnServer(server->{
            var hand=shorehand(server.getLevel(Spaceflight.MOON),c);
            if (!hand.getUUID().equals(resident) || !hand.blockPosition().equals(c.offset(10,1,15)))
                throw new AssertionError("Open the route to the canal mouth, got "+hand.position());
        });
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().create()) {
            var host = world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode creative @p");
            host.runCommand("gamerule minecraft:advance_time false");
            host.runCommand("time set 600");
            var center = enter(world, LunarDistricts.Kind.BELL);
            ctx.waitTicks(145);
            host.runCommand("gamemode spectator @p");
            host.runCommand("effect clear @p");
            rounds(ctx,world,center);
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
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Spaceflight.HELMET));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Spaceflight.PACK));
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Spaceflight.LEGS));
                p.setItemSlot(EquipmentSlot.FEET,new ItemStack(Spaceflight.BOOTS));
                Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),Suit.CAPACITY);
            });
            host.runCommand("gamemode survival @p");
            host.runCommand("execute in jugcraft:moon run tp @p "+start+" -90 0");
            host.runCommand("execute in jugcraft:moon run summon jugcraft:bell_willow_market_skiff "+start+" {Rotation:[-90f,0f]}");
            host.runCommand("execute in jugcraft:moon run tp @e[type=jugcraft:bell_willow_market_skiff,limit=1] "+start+" -90 0");
            host.runCommand("execute in jugcraft:moon run ride @p mount @e[type=jugcraft:bell_willow_market_skiff,sort=nearest,limit=1]");
            ctx.waitFor(mc->mc.player.getVehicle()!=null,100);
            host.runOnServer(server->{
                var pilot=server.getPlayerList().getPlayers().getFirst();
                var hold=(net.minecraft.world.entity.vehicle.boat.ChestBoat)pilot.getVehicle();
                hold.setItem(0,new ItemStack(Bellwater.MUSSEL,8));
                pilot.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        new ItemStack(Bellwater.MUSSEL));
            });
            // Give the world setup and recipe discovery messages time to clear.
            ctx.waitTicks(215);
            // Ask from the boat before paddling to the merchant. The tally
            // must be visible, and both the sample and freight must stay put.
            ctx.runOnClient(mc->{
                var p=mc.player;
                var hand=mc.level.getEntitiesOfClass(Lunaryan.class,p.getBoundingBox().inflate(6),
                        npc->npc.role()==Lunaryan.Role.SHOREHAND).getFirst();
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,hand.getEyePosition());
            });
            ctx.waitTicks(5);
            if(!ctx.computeOnClient(mc->mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                    && hit.getEntity() instanceof Lunaryan hand && hand.role()==Lunaryan.Role.SHOREHAND))
                throw new AssertionError("The pilot must be able to ask the shorehand from the canal mouth");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitTicks(12);
            ctx.takeScreenshot("skiff_tally");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                if (JettyRounds.tally(p).loads()!=1 || p.getInventory().countItem(Spaceflight.SELENITE.asItem())!=0
                        || p.getMainHandItem().getCount()!=1) throw new AssertionError("A crew report cannot sell cargo");
            });
            ctx.runOnClient(mc->{mc.player.setYRot(-90);mc.player.setXRot(0);});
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
