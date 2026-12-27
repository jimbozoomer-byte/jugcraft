package io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

/** Only the three non-boss wizard summons carry this owner ID. A servant and its caster can
 *  enter the loaded entity index in either order, even on the same server tick. */
final class JimtaServants {
    static final int LOAD_GRACE = 40;
    private static AttachmentType<UUID> master;
    // Transient per-level queue. Save the ownership on the mob, never a second world roster.
    private static AttachmentType<LinkedHashMap<UUID, Long>> pending;

    private JimtaServants() {}

    static void register() {
        master = AttachmentRegistry.<UUID>builder().persistent(UUIDUtil.CODEC)
                .buildAndRegister(Jugcraft.id("jimtafacts_wizard_master"));
        pending = AttachmentRegistry.<LinkedHashMap<UUID, Long>>builder().initializer(LinkedHashMap::new)
                .buildAndRegister(Jugcraft.id("jimtafacts_servant_checks"));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.hasAttached(master)) {
                level.getAttachedOrCreate(pending).put(mob.getUUID(), level.getGameTime() + LOAD_GRACE);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.hasAttached(master)) {
                var checks = level.getAttached(pending);
                if (checks != null) checks.remove(mob.getUUID());
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(JimtaServants::checkLoads);
    }

    /** Called only for a new summon or a UUID explicitly present in the wizard's old save. */
    static boolean bind(JimtaWizard wizard, Mob mob) {
        boolean match = switch (wizard.kind()) {
            case "necromancer" -> mob.getType() == EntityTypes.ZOMBIE;
            case "archevoker" -> mob.getType() == EntityTypes.VEX;
            case "cryomancer" -> mob.getType() == EntityTypes.POLAR_BEAR;
            default -> false;
        };
        if (!match) return false;
        var owner = mob.getAttached(master);
        if (owner != null) return owner.equals(wizard.getUUID());
        mob.setAttached(master, wizard.getUUID());
        return true;
    }

    private static void checkLoads(ServerLevel level) {
        var checks = level.getAttached(pending);
        if (checks == null || checks.isEmpty()) return;
        // Visit each pending ID at most once per tick and never request its chunk.
        for (int budget = Math.min(32, checks.size()); budget > 0 && !checks.isEmpty(); budget--) {
            var check = checks.pollFirstEntry();
            if (!(level.getEntity(check.getKey()) instanceof Mob mob)) continue;
            var owner = mob.getAttached(master);
            if (owner == null) continue;
            var caster = level.getEntity(owner);
            if (caster == null && level.getGameTime() < check.getValue()) {
                checks.put(check.getKey(), check.getValue());
            } else if (!(caster instanceof JimtaWizard wizard) || !wizard.keepsServant(mob.getUUID())) {
                // The wizard died while this chunk was away, or already released its slot.
                mob.discard();
            }
        }
    }
}
