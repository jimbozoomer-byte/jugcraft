package io.github.jimbozoomer.jugcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.botany.BotanicalGaia;
import io.github.jimbozoomer.jugcraft.nouveau.NouveauSummons;
import io.github.jimbozoomer.jugcraft.pets.Pets;
import io.github.jimbozoomer.jugcraft.world.SurfaceHostiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class SurfaceMobDamageMixin {
    @Unique
    private static final TagKey<EntityType<?>> JUGCRAFT_FULL_DAMAGE =
            TagKey.create(Registries.ENTITY_TYPE, Jugcraft.id("surface_hostiles/full_damage"));

    @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
    private float jugcraft$surfaceMobDamage(float damage, @Local(argsOnly = true) DamageSource source) {
        if (damage <= 0 || !((Object) this instanceof ServerPlayer player)
                || !player.level().dimension().equals(Level.OVERWORLD)
                || !(source.getEntity() instanceof Mob attacker) || !SurfaceHostiles.hostile(attacker)) return damage;

        if (attacker.is(JUGCRAFT_FULL_DAMAGE) || BotanicalGaia.minion(attacker)
                || attacker instanceof Raider raider && raider.hasActiveRaid()
                || attacker instanceof io.github.jimbozoomer.jugcraft.raiders.Raider member && member.raid() != null
                || NouveauSummons.owned(attacker) || Pets.owner(attacker) != null) return damage;

        var level = player.level();
        BlockPos pos = player.blockPosition();
        // A street archer can still hit a player standing under a shop awning.
        if (!SurfaceHostiles.onSurface(level, pos) && (attacker.level() != level
                || Math.abs(attacker.getY() - player.getY()) > 4 || attacker.distanceToSqr(player) > 64 * 64
                || !level.hasChunkAt(attacker.blockPosition())
                || !SurfaceHostiles.onSurface(level, attacker.blockPosition()))) return damage;

        double distance = Math.sqrt(SurfaceHostiles.distanceToSpawnSquared(level, pos));
        double outskirts = Math.clamp((distance - SurfaceHostiles.SPAWN_RADIUS)
                / (SurfaceHostiles.OUTSKIRTS_RADIUS - SurfaceHostiles.SPAWN_RADIUS), 0.0, 1.0);
        return (float) (damage * (0.35 + 0.20 * outskirts));
    }
}
