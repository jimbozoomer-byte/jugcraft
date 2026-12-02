package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.town.CounterweightLift;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Exercise the public passenger controls and reversible installation in a copy of the November harbour. */
public final class DeepsteadLiftWalkthrough implements FabricClientGameTest {
    private static final BlockPos SQUARE = new BlockPos(1383, 114, 497);
    private static final BlockPos GALLERY = new BlockPos(1383, 60, 497);
    private static final String COMMAND = "jugcraft town minelift";

    @Override
    public void runTest(ClientGameTestContext client) {
        String reference = System.getenv("JUGCRAFT_DEEPSTEAD_LIFT_SAVE");
        if (reference == null) return;
        var save = HarbourWalkthroughWorlds.furnishedSave(client, Path.of(reference));
        Map<BlockPos, BlockState> original;
        try (var world = save.open()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("forceload add 1376 493 1393 515");
            original = server.computeOnServer(s -> snapshot(s.overworld()));
            clearWorkArea(server);
            var seam = new BlockPos(1383, 87, 498);
            if (!original.get(seam).is(Blocks.COAL_ORE)) throw new AssertionError("Expected the harbour coal seam");
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(seam, Blocks.GOLD_BLOCK.defaultBlockState()));
            server.runCommand(COMMAND + " apply");
            server.runOnServer(s -> {
                if (!s.overworld().getBlockState(seam).is(Blocks.GOLD_BLOCK))
                    throw new AssertionError("Installation overwrote a shaft edit");
                s.overworld().setBlockAndUpdate(seam, original.get(seam));
            });
            compare(server, original);
            server.runCommand(COMMAND);
            compare(server, original);
            server.runCommand(COMMAND + " apply");
            server.runOnServer(s -> checkPlatforms(s.overworld()));
            server.runOnServer(s -> checkSquare(s.overworld()));
            WesternApartmentWalkthrough.teleport(server, 1369.5, 121, 487.5, -44, 13);
            world.getConnection().waitForChunksRender(true, 1200);
            photo(client, "deepstead_square_landing");
            WesternApartmentWalkthrough.teleport(server, 1396.5, 118, 507.5, 113, 6);
            client.waitFor(mc -> mc.player.distanceToSqr(1396.5,118,507.5)<.1,120);
            world.getConnection().waitForChunksRender(true,1200);
            photo(client,"deepstead_fountain_crossing");

            // Ride an outside pad so the check also covers the usable width of the car.
            var start = SQUARE.east();
            var end = GALLERY.east();
            WesternApartmentWalkthrough.teleport(server, start.getX()+.5, start.getY()+1, 502.5, 180, 0);
            server.runCommand("gamemode survival @p");
            server.runCommand("item replace entity @p weapon.mainhand with air");
            client.waitFor(mc -> !mc.player.isSpectator() && mc.player.distanceToSqr(start.getX()+.5,115,502.5)<.1,120);
            world.getConnection().waitForChunksRender(true, 1200);
            client.getInput().holdKey(o -> o.keyUp);
            try {
                client.waitFor(mc -> mc.player.blockPosition().equals(start.above()),100);
            } finally {
                client.getInput().releaseKey(o -> o.keyUp);
            }
            client.waitTicks(5);
            ride(client, start, end, "Down 54 blocks · Deepstead · High Gallery", "deepstead_square_directory");
            client.runOnClient(mc -> { mc.player.setYRot(180); mc.player.setXRot(0); });
            client.getInput().holdKey(o -> o.keyUp);
            try {
                client.waitFor(mc -> mc.player.getZ() < GALLERY.getZ() - 7, 130);
            } finally {
                client.getInput().releaseKey(o -> o.keyUp);
            }
            client.waitTicks(6);
            client.runOnClient(mc -> { mc.player.setYRot(7); mc.player.setXRot(3); });
            photo(client, "deepstead_gallery_landing");
            client.runOnClient(mc -> mc.player.setYRot(0));
            client.getInput().holdKey(o -> o.keyUp);
            try {
                client.waitFor(mc -> mc.player.blockPosition().equals(end.above()), 100);
            } finally {
                client.getInput().releaseKey(o -> o.keyUp);
            }
            client.waitTicks(4);
            ride(client, end, start, "Up 54 blocks · Town Square", null);
        }
        try (var world = save.open()) {
            var server = world.getServer();
            server.runOnServer(s -> checkPlatforms(s.overworld()));
            server.runOnServer(s -> checkSquare(s.overworld()));
            server.runCommand("gamemode spectator @p");
            clearWorkArea(server);
            var edited = SQUARE.above(2);
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(edited, Blocks.GOLD_BLOCK.defaultBlockState()));
            server.runCommand(COMMAND + " remove");
            server.runOnServer(s -> {
                if (!s.overworld().getBlockState(edited).is(Blocks.GOLD_BLOCK))
                    throw new AssertionError("Removal overwrote a later edit");
                checkPlatforms(s.overworld());
                s.overworld().setBlockAndUpdate(edited, Blocks.AIR.defaultBlockState());
            });
            server.runCommand(COMMAND + " remove");
            compare(server, original);
        }
        String legacy=System.getenv("JUGCRAFT_LEGACY_DEEPSTEAD_SAVE");
        if(legacy!=null) verifyLegacy(client,Path.of(legacy),original);
        System.out.println("Deepstead winding house passed the fountain crossing, both rides, reopen and restoration.");
    }

    private static void verifyLegacy(ClientGameTestContext client,Path reference,Map<BlockPos,BlockState> original) {
        var save=HarbourWalkthroughWorlds.furnishedSave(client,reference);
        var legacyOriginal=new LinkedHashMap<>(original);
        var journal=Path.of("dimensions/minecraft/overworld/data/jugcraft/deepstead_square_lift.dat");
        try {
            java.nio.file.Files.copy(reference.resolve(journal),save.getSaveDirectory().resolve(journal),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch(java.io.IOException ex) { throw new AssertionError("Cannot copy the old lift journal",ex); }
        try(var world=save.open()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("forceload add 1376 493 1393 515");
            server.runOnServer(s -> {
                checkPlatforms(s.overworld());
                var crown=s.overworld().getBlockState(SQUARE.offset(1,4,7));
                if(!crown.is(Blocks.WATER) && !crown.is(Blocks.ICE)) throw new AssertionError("Expected the old fountain");
                // The archived shaft may have experienced different weather since the earlier copy.
                for(var pos:original.keySet()) if (pos.getY()>SQUARE.getY()+4 ||
                    Math.abs(pos.getX()-SQUARE.getX())>2 || Math.abs(pos.getZ()-SQUARE.getZ())>2)
                    legacyOriginal.put(pos,s.overworld().getBlockState(pos));
            });
            clearWorkArea(server);
            var edited=SQUARE.offset(0,9,0);
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(edited,Blocks.GOLD_BLOCK.defaultBlockState()));
            server.runCommand(COMMAND+" apply");
            server.runOnServer(s -> {
                checkPlatforms(s.overworld());
                if(!s.overworld().getBlockState(edited).is(Blocks.GOLD_BLOCK)) throw new AssertionError("Upgrade overwrote an edit");
                s.overworld().setBlockAndUpdate(edited,Blocks.AIR.defaultBlockState());
            });
            server.runCommand(COMMAND+" apply");
            server.runCommand(COMMAND+" apply");
            server.runOnServer(s -> checkSquare(s.overworld()));
        }
        try(var world=save.open()) {
            var server=world.getServer();
            clearWorkArea(server);
            server.runCommand(COMMAND+" remove");
            compare(server,legacyOriginal);
        }
        System.out.println("Upgraded the legacy shaft, reopened it and restored the original fountain and terrain.");
    }

    private static void ride(ClientGameTestContext c, BlockPos from, BlockPos to, String label, String screenshot) {
        // From the east pad, look across the platform and use its middle pad.
        c.waitFor(mc -> {
            var eye = mc.player.getEyePosition();
            var target = net.minecraft.world.phys.Vec3.atBottomCenterOf(from.west().above());
            var delta = target.subtract(eye);
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            mc.player.setXRot((float) Math.toDegrees(Math.atan2(-delta.y, delta.horizontalDistance())));
            return mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                    && hit.getBlockPos().equals(from.west());
        }, 120);
        WesternApartmentWalkthrough.openLift(c, from.west());
        if (screenshot != null) photo(c, screenshot);
        WesternApartmentWalkthrough.clickDestination(c, label);
        c.waitFor(mc -> mc.gui.screen() == null && mc.player.blockPosition().equals(to.above()), 120);
    }

    private static void photo(ClientGameTestContext c, String name) {
        boolean hudVisible = c.computeOnClient(mc -> !mc.gui.hud.isHidden());
        if (hudVisible) c.runOnClient(mc -> mc.gui.hud.toggle());
        try {
            c.waitTicks(5);
            WinterPreview.capture(c, name);
        } finally {
            if (hudVisible) c.runOnClient(mc -> mc.gui.hud.toggle());
        }
    }

    private static void clearWorkArea(TestServerContext server) {
        // A passerby's hitbox can overlap a corner of either station.
        // Move occupants onto the adjacent path on their own storey in this disposable copy.
        server.runCommand("execute as @e[type=!minecraft:player,x=1381,y=60,z=495,dx=4,dy=58,dz=4] at @s run tp @s 1384.5 ~ 490.5");
        server.runCommand("execute as @e[type=!minecraft:player,x=1376,y=114,z=493,dx=17,dy=12,dz=22] at @s run tp @s 1395.5 ~ 497.5");
    }

    private static Map<BlockPos, BlockState> snapshot(ServerLevel level) {
        var states = new LinkedHashMap<BlockPos, BlockState>();
        for (var pos : BlockPos.betweenClosed(GALLERY.offset(-2, 0, -2), SQUARE.offset(2, 4, 2)))
            states.put(pos.immutable(), level.getBlockState(pos));
        try(var in=DeepsteadLiftWalkthrough.class.getResourceAsStream("/data/jugcraft/town/deepstead_square_headhouse.json.gz");
            var reader=new java.io.InputStreamReader(new java.util.zip.GZIPInputStream(in),java.nio.charset.StandardCharsets.UTF_8)) {
            for(var entry:com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("cells")) {
                var row=entry.getAsJsonArray();
                var pos=new BlockPos(1296+row.get(0).getAsInt(),114+row.get(1).getAsInt(),400+row.get(2).getAsInt());
                states.put(pos,level.getBlockState(pos));
            }
        } catch(java.io.IOException ex) { throw new AssertionError(ex); }
        return states;
    }

    private static void checkSquare(ServerLevel level) {
        if(!level.getBlockState(SQUARE.offset(1,4,11)).is(Blocks.WATER)
                || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(SQUARE.above(8)).getBlock()).getPath().equals("deepstead_winding_gear"))
            throw new AssertionError("Missing fountain crown or hoist wheel");
        for(int dx=-4;dx<=4;dx++) for(int dz=-4;dz<=4;dz++) {
            var water=SQUARE.offset(1+dx,1,11+dz);
            if(dx*dx+dz*dz<=10 && (dx!=0 || dz!=0) && (!level.getFluidState(water).isSource()
                    || level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,water)<10))
                throw new AssertionError("Cold or missing source at "+water);
        }
        for(int z=3;z<=6;z++) for(int x=-2;x<=2;x++) {
            var path=SQUARE.offset(x,1,z);
            if(!level.isEmptyBlock(path) || !level.isEmptyBlock(path.above())
                    || !level.getBlockState(path.below()).isCollisionShapeFullBlock(level,path.below()))
                throw new AssertionError("Obstructed crossing at "+path);
        }
    }

    private static void compare(TestServerContext server, Map<BlockPos, BlockState> original) {
        server.runOnServer(s -> original.forEach((pos, state) -> {
            if (s.overworld().getBlockState(pos) != state)
                throw new AssertionError("Shaft differs from its original state at " + pos);
        }));
    }

    private static void checkPlatforms(ServerLevel level) {
        for (var center : new BlockPos[]{SQUARE, GALLERY}) {
            for (var pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                if (!level.getBlockState(pos).is(CounterweightLift.BLOCK))
                    throw new AssertionError("Missing passenger pad at " + pos);
            }
        }
    }
}
