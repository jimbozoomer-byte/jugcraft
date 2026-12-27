package io.github.jimbozoomer.jugcraft.weapons;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.jspecify.annotations.Nullable;

/** Player weapons can fight creatures. This rule applies outside claims, even with the vanilla PvP rule on. */
public final class PlayerCombat {
    private static final AttachmentType<UUID> LAUNCHED_BY = AttachmentRegistry.<UUID>builder()
            .persistent(UUIDUtil.CODEC).buildAndRegister(Jugcraft.id("launched_by_player"));

    private PlayerCombat() {}

    public static void register() {
        // Register before equipment handlers, including the callback probes used by guns and heavy weapons.
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) ->
                target instanceof Player ? InteractionResult.FAIL : InteractionResult.PASS);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Projectile || entity instanceof PrimedTnt || entity instanceof AreaEffectCloud) {
                // Vanilla owner lookup can stop resolving after logout, dimension travel or a chunk reload.
                rememberLauncher(entity, entity);
            }
        });
    }

    public static void rememberLauncher(Entity carrier, Entity source) {
        UUID id = responsible(source);
        if (id != null && !id.equals(carrier.getAttached(LAUNCHED_BY))) carrier.setAttached(LAUNCHED_BY, id);
    }

    public static boolean blocked(Player victim, DamageSource source) {
        Entity cause = source.getEntity();
        return fromOtherPlayer(victim, cause) || (source.getDirectEntity() != cause
                && fromOtherPlayer(victim, source.getDirectEntity()));
    }

    public static boolean fromOtherPlayer(Player victim, @Nullable Entity source) {
        if (source == null || source == victim) return false;
        UUID id = responsible(source);
        return id != null && !id.equals(victim.getUUID());
    }

    static @Nullable UUID responsible(@Nullable Entity entity) {
        // Bound work on malformed cycles. Prefer a live owner so redirected projectiles change sides.
        for (int depth = 0; depth < 6 && entity != null; depth++) {
            if (entity instanceof Player player) return player.getUUID();
            if (entity instanceof TamableAnimal pet && pet.isTame() && pet.getOwnerReference() != null)
                return pet.getOwnerReference().getUUID();
            if (entity instanceof TraceableEntity shot) {
                Entity owner = shot.getOwner();
                if (owner == null) return entity.getAttached(LAUNCHED_BY);
                entity = owner;
            } else if (entity instanceof OwnableEntity owned) {
                entity = owned.getOwner();
            } else return null;
        }
        return null;
    }
}
