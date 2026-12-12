package io.github.jimbozoomer.jugcraft.season;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.Town;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.Level;

/** A temporary visual layer. No changes to skins, equipment, drops, trades or saved NPC data. */
public final class TownUniforms {
    private static final SeasonCalendar.Window SEASON =
            new SeasonCalendar.Window(MonthDay.of(12, 1), MonthDay.of(1, 15));
    private static final AttachmentType<Boolean> PARADE = AttachmentRegistry.<Boolean>builder()
            .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
            .buildAndRegister(Jugcraft.id("town_parade"));
    private static final Set<Entity> loaded = Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean active;

    private TownUniforms() {}

    public static boolean inSeason(LocalDate date) {
        return SEASON.contains(date);
    }

    public static boolean dressed(Entity entity) {
        return entity.hasAttached(PARADE);
    }

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof Townsfolk || entity instanceof IronGolem || entity instanceof AbstractVillager)) return;
            if (level.dimension() == Level.OVERWORLD) loaded.add(entity);
            refresh(entity);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> loaded.remove(entity));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            loaded.clear();
            active = false;
        });
        // Only tracked residents and visitors can cross the boundary. No scans of players, chunks or town blocks.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (active && server.getTickCount() % 20 == 0) loaded.forEach(TownUniforms::refresh);
        });
    }

    static void update(LocalDate date) {
        boolean next = inSeason(date);
        if (active == next) return;
        active = next;
        loaded.forEach(TownUniforms::refresh);
    }

    private static void refresh(Entity entity) {
        Level level = entity.level();
        boolean show = active && level.dimension() == Level.OVERWORLD
                && (Town.isInside(level, entity.blockPosition())
                || entity instanceof Townsfolk resident && resident.spot() >= 0 && Town.isProtected(level, resident.home()));
        if (show == dressed(entity)) return;
        if (show) entity.setAttached(PARADE, true);
        else entity.removeAttached(PARADE);
    }
}
