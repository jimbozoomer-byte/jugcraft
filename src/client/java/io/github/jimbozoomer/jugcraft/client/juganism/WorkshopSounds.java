package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopMotor;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Listen to at most three different nearby machines. No server sound packets,
 * per-block client tickers or scans of distant factories. */
public final class WorkshopSounds {
    private static final int LIMIT = 3;
    private static final Long2ObjectOpenHashMap<List<WorkshopEntity>> sections = new Long2ObjectOpenHashMap<>();
    private static final List<WorkshopEntity> nearest = new ArrayList<>(LIMIT + 1);
    private static final Map<WorkshopEntity, Loop> active = new IdentityHashMap<>();
    private static ClientLevel tracked;
    private static int countdown;

    private WorkshopSounds() {}

    public static void register() {
        ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof WorkshopEntity machine && machine.workshop instanceof WorkshopMotor) {
                if (level != tracked) reset(level);
                long key = SectionPos.asLong(entity.getBlockPos());
                var group = sections.computeIfAbsent(key, k -> new ArrayList<>());
                if (!group.contains(machine)) group.add(machine);
            }
        });
        ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
            if (level != tracked || !(entity instanceof WorkshopEntity machine)) return;
            long key = SectionPos.asLong(entity.getBlockPos());
            var group = sections.get(key);
            if (group != null && group.remove(machine) && group.isEmpty()) sections.remove(key);
            var sound = active.remove(machine);
            if (sound != null) sound.finish();
        });
        ClientTickEvents.END_CLIENT_TICK.register(WorkshopSounds::tick);
    }

    private static void reset(ClientLevel level) {
        for (var sound : active.values()) sound.finish();
        sections.clear();
        active.clear();
        nearest.clear();
        countdown = 0;
        tracked = level;
    }

    private static float level(WorkshopEntity machine) {
        if (machine.isRemoved() || machine.getLevel() != tracked) return 0;
        var state = machine.getBlockState();
        if (!state.is(machine.workshop) || !state.getValue(LIT)) return 0;
        return WorkshopMotor.volume(state);
    }

    private static void consider(WorkshopEntity machine, Vec3 listener) {
        if (level(machine) == 0) return;
        double distance = machine.getBlockPos().distToCenterSqr(listener);
        if (distance >= 100) return;
        // Sorted nearest first, keeping only the closest of each type.
        int insert = 0;
        for (int i = 0; i < nearest.size(); i++) {
            var other = nearest.get(i);
            boolean closer = other.getBlockPos().distToCenterSqr(listener) <= distance;
            if (other.workshop.station == machine.workshop.station) {
                if (closer) return;
                nearest.remove(i);
                break;
            }
            if (closer) insert++;
        }
        if (insert == LIMIT) return;
        nearest.add(insert, machine);
        if (nearest.size() > LIMIT) nearest.removeLast();
    }

    private static void tick(Minecraft mc) {
        if (mc.level != tracked) reset(mc.level);
        if (tracked == null || mc.isPaused() || --countdown > 0) return;
        countdown = 5;
        if (sections.isEmpty() && active.isEmpty()) return;
        nearest.clear();
        if (mc.player != null && mc.options.getSoundSourceVolume(SoundSource.BLOCKS) > 0
                && mc.options.getSoundSourceVolume(SoundSource.MASTER) > 0) {
            var listener = mc.player.getEyePosition();
            int sx = SectionPos.blockToSectionCoord(listener.x);
            int sy = SectionPos.blockToSectionCoord(listener.y);
            int sz = SectionPos.blockToSectionCoord(listener.z);
            for (int x = sx - 1; x <= sx + 1; x++)
                for (int y = sy - 1; y <= sy + 1; y++)
                    for (int z = sz - 1; z <= sz + 1; z++) {
                        var group = sections.get(SectionPos.asLong(x, y, z));
                        if (group != null) for (var machine : group) consider(machine, listener);
                    }
        }
        var sounds = mc.getSoundManager();
        active.entrySet().removeIf(entry -> {
            var loop = entry.getValue();
            if (!nearest.contains(entry.getKey())) loop.finish();
            return loop.isStopped() || !sounds.isActive(loop);
        });
        for (var machine : nearest) {
            if (active.containsKey(machine)) continue;
            var loop = new Loop(machine);
            sounds.play(loop);
            active.put(machine, loop);
        }
        nearest.clear();
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final WorkshopEntity machine;

        Loop(WorkshopEntity machine) {
            super(((WorkshopMotor)machine.workshop).loop, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.machine = machine;
            var pos = machine.getBlockPos();
            x = pos.getX() + 0.5;
            y = pos.getY() + 0.5;
            z = pos.getZ() + 0.5;
            looping = true;
            delay = 0;
            volume = 0.04F * level(machine);
            pitch = 1;
            attenuation = Attenuation.LINEAR;
        }

        void finish() { stop(); }

        @Override public void tick() {
            float target = 0.16F * level(machine);
            if (target == 0) stop();
            else volume += (target - volume) * 0.35F;
        }
    }
}
