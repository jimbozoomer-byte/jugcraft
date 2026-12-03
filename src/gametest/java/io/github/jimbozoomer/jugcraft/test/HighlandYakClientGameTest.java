package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class HighlandYakClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var camera = context.computeOnClient(c -> c.options.getCameraType());
        boolean hidden = context.computeOnClient(c -> c.gui.hud.isHidden());
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            var presets = settings.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET);
            settings.setWorldType(new WorldCreationUiState.WorldTypeEntry(presets.getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -12 60 -12 12 60 12 minecraft:grass_block");
            server.runCommand("tp @p -3.1 61 3.0 -125 8");
            server.runCommand("summon jugcraft:mount_highland_yak 0.5 61 0.5 {NoAI:1b,Rotation:[0f,0f]}");
            int id = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(MenagerieAnimal.class,
                    s.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(10),
                    a -> a.species().id().equals("mount_highland_yak")).getFirst().getId());
            context.runOnClient(c -> {
                if (!c.gui.hud.isHidden()) c.gui.hud.toggle();
                c.options.setCameraType(CameraType.FIRST_PERSON);
            });
            context.waitFor(c -> c.level.getEntity(id) instanceof MenagerieAnimal);
            context.waitTicks(24);
            WinterPreview.capture(context, "highland_yak_coat");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var yak = (MenagerieAnimal) s.overworld().getEntity(id);
                p.teleportTo(-1, 61, 1);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 64));
                for (int n = 0; n < 64 && !yak.ownedBy(p); n++) yak.mobInteract(p, InteractionHand.MAIN_HAND);
                if (!yak.ownedBy(p)) throw new AssertionError("Wheat failed to bond the yak");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
                yak.mobInteract(p, InteractionHand.MAIN_HAND);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            server.runCommand("tp @p -3.1 61 3.0 -125 8");
            context.waitFor(c -> c.level.getEntity(id) instanceof MenagerieAnimal yak && yak.saddled());
            context.waitTicks(14);
            WinterPreview.capture(context, "highland_yak_tack");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var yak = (MenagerieAnimal) s.overworld().getEntity(id);
                p.teleportTo(-1, 61, 1);
                yak.setNoAi(false);
                yak.mobInteract(p, InteractionHand.MAIN_HAND);
            });
            context.waitFor(c -> c.player.getVehicle() instanceof MenagerieAnimal yak && yak.getId() == id);
            context.runOnClient(c -> {
                c.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                c.player.setXRot(-10);
                c.player.setYRot(20);
            });
            var origin = context.computeOnClient(c -> c.player.getVehicle().position());
            context.getInput().holdKey(o -> o.keyUp);
            context.waitFor(c -> c.player.getVehicle() instanceof MenagerieAnimal yak
                    && yak.getId() == id && yak.position().distanceToSqr(origin) > 4);
            context.getInput().releaseKey(o -> o.keyUp);
            context.waitTicks(12);
            WinterPreview.capture(context, "highland_yak_rider");
            context.runOnClient(c -> c.setCameraEntity(c.player));
            context.getInput().holdKey(o -> o.keyShift);
            context.waitFor(c -> !c.player.isPassenger());
        } finally {
            context.getInput().releaseKey(o -> o.keyUp);
            context.getInput().releaseKey(o -> o.keyShift);
            context.runOnClient(c -> {
                if (c.player != null) c.setCameraEntity(c.player);
                c.options.setCameraType(camera);
                if (c.gui.hud.isHidden() != hidden) c.gui.hud.toggle();
            });
        }
    }
}
