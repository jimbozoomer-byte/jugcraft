package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Observe Minecraft's actual sound events on a line with four motor types and two crushers. */
public final class JuganismMotorReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        // An ongoing loop refreshes its subtitle. Count sound instances once.
        Set<SoundInstance> heard = new LinkedHashSet<>();
        SoundEventListener listener = (sound, event, range) -> {
            if (sound.isLooping() && sound.getY() == 80.5 && sound.getZ() == 10.5) heard.add(sound);
        };
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -10 79 0 40 79 20 minecraft:polished_deepslate");
            server.runCommand("tp @p 10.5 80 13.5 180 12");
            context.waitTicks(15);
            context.runOnClient(mc -> {
                var sounds = mc.getSoundManager();
                int total = 0;
                for (var station : Station.values()) if (station.block instanceof WorkshopMotor motor) {
                    if (sounds.getSoundEvent(motor.loop.location()) == null) throw new AssertionError(station);
                    total++;
                }
                if (total != 12) throw new AssertionError("Expected 12 machine recordings");
                sounds.addListener(listener);
            });
            try {
                server.runOnServer(s -> {
                    var level = s.overworld();
                    for (int x : new int[]{8, 9, 10, 11, 14}) {
                        var pos = new BlockPos(x, 80, 10);
                        var machine = switch (x) {
                            case 10 -> Station.CHAMBER;
                            case 11 -> Station.SMELTER;
                            case 14 -> Station.INFUSER;
                            default -> Station.CRUSHER;
                        };
                        level.setBlockAndUpdate(pos, machine.block.defaultBlockState());
                        var entity = (WorkshopEntity)level.getBlockEntity(pos);
                        entity.energy().setAmount(80_000);
                        entity.setItem(0, new ItemStack(switch (machine) {
                            case CHAMBER -> Items.COAL;
                            case SMELTER -> Items.COBBLESTONE;
                            case INFUSER -> Items.COPPER_INGOT;
                            default -> Items.WHEAT;
                        }, 32));
                        if (machine == Station.INFUSER) entity.setItem(2, new ItemStack(Items.REDSTONE, 32));
                    }
                });
                check(context, heard, Set.of(9, 10, 11));
                server.runOnServer(s -> {
                    var level = s.overworld();
                    var pos = new BlockPos(10, 80, 10);
                    level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(MufflingUpgrade.LEVEL, 4));
                });
                check(context, heard, Set.of(9, 11, 14));
                server.runCommand("setblock 9 80 10 minecraft:air");
                check(context, heard, Set.of(8, 11, 14));
                server.runCommand("tp @p 34 80 13");
                check(context, heard, Set.of());
                server.runCommand("tp @p 10.5 80 13.5");
                check(context, heard, Set.of(8, 11, 14));
                server.runCommand("fill 6 80 10 16 80 10 minecraft:air");
                check(context, heard, Set.of());
            } finally {
                context.runOnClient(mc -> mc.getSoundManager().removeListener(listener));
            }
        }
    }

    private static void check(ClientGameTestContext context, Set<SoundInstance> heard, Set<Integer> expected) {
        context.waitTicks(24);
        context.runOnClient(mc -> {
            var positions = new HashSet<Integer>();
            for (var sound : heard) if (mc.getSoundManager().isActive(sound)
                    && sound instanceof net.minecraft.client.resources.sounds.TickableSoundInstance live && !live.isStopped()) {
                if (!positions.add((int)sound.getX())) throw new AssertionError("Duplicate loop at " + sound.getX());
                if (sound.getVolume() <= 0 || sound.getVolume() > 0.17F) throw new AssertionError("Unexpected volume");
            }
            if (!positions.equals(expected)) throw new AssertionError("Playing " + positions + ", expected " + expected);
        });
    }
}
