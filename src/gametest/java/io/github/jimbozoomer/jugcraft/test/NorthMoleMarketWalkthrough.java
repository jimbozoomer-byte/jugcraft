package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FirGifts;
import io.github.jimbozoomer.jugcraft.town.WinterMarket;
import io.github.jimbozoomer.jugcraft.town.WinterMarketSite;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.BlockHitResult;

/** Walk the proposed seasonal quay in a copy of the furnished harbour. Live operations are outside this fixture. */
public final class NorthMoleMarketWalkthrough implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        var source = System.getenv("JUGCRAFT_NORTH_MOLE_SAVE");
        if (source == null) return;
        var save = HarbourWalkthroughWorlds.furnishedSave(c, Path.of(source));
        var preservation = Path.of("dimensions/minecraft/overworld/data/jugcraft/town_upgrades.dat");
        try {
            var input = Path.of(source).resolve(preservation);
            if (Files.exists(input))
                Files.copy(input, save.getSaveDirectory().resolve(preservation), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { throw new AssertionError("Cannot copy the harbour's preserved decorations", e); }
        var deck = WinterMarketSite.DECK;
        var tree = deck.offset(15, 1, 3);
        try (var world = save.open()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_weather false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("weather clear");
            server.runCommand("time set 3000");
            WesternApartmentWalkthrough.teleport(server,1056.5,70,450.5,180,0);
            server.runCommand("forceload add 1024 416 1087 559");
            c.waitTicks(40);
            server.runOnServer(s -> {
                var level = s.overworld();
                try {
                    int result = s.getCommands().getDispatcher().execute("jugcraft town wintermarketsite", s.createCommandSourceStack());
                    if (result != 1) throw new AssertionError("Operator site survey failed");
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { throw new AssertionError(e); }
                var frame = WinterMarketSite.survey(level);
                var edit = deck.offset(10, 2, 10);
                level.setBlockAndUpdate(edit, Blocks.BARREL.defaultBlockState());
                expectConflict(level,"fixture");
                if (!level.getBlockState(edit).is(Blocks.BARREL)) throw new AssertionError("Edited barrel lost");
                level.removeBlock(edit,false);
                var existing = new BlockPos(1056,68,450);
                if (!level.isEmptyBlock(existing)) throw new AssertionError("Counter test cell occupied");
                level.setBlockAndUpdate(existing,WinterMarket.TOYS.defaultBlockState());
                expectConflict(level,"counter");
                level.removeBlock(existing,false);
                var confirmed = WinterMarketSite.survey(level);
                if (!frame.equals(confirmed)) throw new AssertionError("Survey changed the support plan");
                confirmed.forEach((p,state)->level.setBlock(p,state,Block.UPDATE_CLIENTS));
                var market = level.getStructureTemplateManager().get(Jugcraft.id("holiday/west_gate_winter_market")).orElseThrow();
                if (!market.placeInWorld(level,deck,deck,new StructurePlaceSettings().setKnownShape(true),level.getRandom(),Block.UPDATE_CLIENTS))
                    throw new AssertionError("Market preview failed");
                expectConflict(level,"0 parcels");
                if (!(level.getBlockEntity(tree) instanceof FirGifts gifts) || !gifts.deposit(new ItemStack(Items.COOKIE,7),0))
                    throw new AssertionError("Preview tree did not accept the gift");
                expectConflict(level,"1 parcel.");
                System.out.println("Previewed north mole market with " + frame.size() + " timber cells.");
            });
            WesternApartmentWalkthrough.teleport(server,1028.5,82.5,408.0,-36,24);
            // Look southeast across the fir and the stalls toward the city; leave the working quay in frame.
            c.runOnClient(mc -> {if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
            world.getConnection().waitForChunksRender(false,1200);
            c.waitTicks(35);
            c.takeScreenshot("north_mole_overview");
            WesternApartmentWalkthrough.teleport(server,1052.0,66.6,448.7,157,9);
            c.waitTicks(40);
            world.getConnection().waitForChunksRender(false,1200);
            c.takeScreenshot("north_mole_entrance");
            WesternApartmentWalkthrough.teleport(server,1047.6,65.2,446.5,179,1);
            c.waitTicks(30);
            c.takeScreenshot("north_mole_aisle");
            c.runOnClient(mc -> {if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
            WesternApartmentWalkthrough.teleport(server,1056.5,65,451.5,180,0);
            server.runCommand("gamemode survival @p");
            c.waitTicks(10);
            boolean auto = c.computeOnClient(mc -> mc.options.autoJump().get());
            c.runOnClient(mc -> mc.options.autoJump().set(false));
            try {
                walk(c,1056,446);
                walk(c,1047,446);
                walk(c,1047,440);
                visit(c,deck.offset(6,1,17),1043,440);
                walk(c,1047,440);
                walk(c,1047,436);
                visit(c,deck.offset(16,1,13),1051,436);
                walk(c,1047,436);
                walk(c,1047,430);
                visit(c,deck.offset(6,1,7),1043,430);
                walk(c,1047,430);
                walk(c,1047,424);
                walk(c,1047,446);
                walk(c,1056,446);
                walk(c,1056,451);
            } finally {c.runOnClient(mc -> mc.options.autoJump().set(auto));}
        }
        try (var world = save.open()) {
            world.getServer().runOnServer(s -> {
                var level=s.overworld();
                level.getChunkAt(tree);
                if (!(level.getBlockEntity(tree) instanceof FirGifts gifts) || gifts.count(0)!=1)
                    throw new AssertionError("Reopened harbour lost the outstanding parcel");
                var recovered=gifts.collect(0);
                if (!recovered.is(Items.COOKIE) || recovered.getCount()!=7 || gifts.hasGifts())
                    throw new AssertionError("Gift recovery differed after reopening");
            });
        }
        System.out.println("North mole crossing, three counter menus, return route and gift recovery passed.");
    }

    private static void expectConflict(net.minecraft.server.level.ServerLevel level,String message) {
        try { WinterMarketSite.survey(level); }
        catch(IllegalStateException e) {
            if(e.getMessage().toLowerCase(java.util.Locale.ROOT).contains(message))return;
            throw e;
        }
        throw new AssertionError("Survey accepted " + message);
    }

    private static void walk(ClientGameTestContext c,int x,int z) {
        c.getInput().holdKey(o->o.keyUp);
        try {
            c.waitFor(mc->{
                double dx=x+.5-mc.player.getX(),dz=z+.5-mc.player.getZ();
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));
                mc.player.setXRot(2);
                return dx*dx+dz*dz<.16;
            },280);
        } finally {c.getInput().releaseKey(o->o.keyUp);}
    }

    private static void visit(ClientGameTestContext c,BlockPos counter,int x,int z) {
        walk(c,x,z);
        c.runOnClient(mc -> {
            double dx=counter.getX()+.5-mc.player.getX(),dz=counter.getZ()+.5-mc.player.getZ();
            mc.player.setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));
            mc.player.setXRot((float)Math.toDegrees(Math.atan2(mc.player.getEyeY()-counter.getY()-.5,Math.hypot(dx,dz))));
        });
        c.waitFor(mc->mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(counter),100);
        c.getInput().pressKey(o->o.keyUse);
        c.waitForScreen(io.github.jimbozoomer.jugcraft.client.WinterMarketScreen.class);
        c.getInput().pressKey(o->o.keyInventory);
        c.waitForScreen(null);
    }
}
