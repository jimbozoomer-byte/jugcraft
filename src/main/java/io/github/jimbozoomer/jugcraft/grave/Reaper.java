package io.github.jimbozoomer.jugcraft.grave;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.registries.*;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;

public final class Reaper extends PathfinderMob {
    private static final UUID ID = UUID.nameUUIDFromBytes("jugcraft:office_keeper".getBytes(StandardCharsets.UTF_8));
    public static EntityType<Reaper> TYPE;

    private Reaper(EntityType<? extends Reaper> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoAi(true);
        setNoGravity(true);
    }

    static void register() {
        var key = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("grim_reaper"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(Reaper::new, MobCategory.MISC)
                .sized(2.2F, 5.65F).eyeHeight(4.8F).fireImmune().noLootTable().clientTrackingRange(6).build(key));
        FabricDefaultAttributeRegistry.register(TYPE, Mob.createMobAttributes());
    }

    static void attend(ServerLevel level) {
        var at = DeathsOffice.REAPER;
        if (!level.isPositionEntityTicking(at) || !level.areEntitiesLoaded(ChunkPos.containing(at).pack())) return;
        Entity existing = level.getEntity(ID);
        if (existing != null && !(existing instanceof Reaper)) return;
        Reaper keeper = existing instanceof Reaper r ? r : TYPE.create(level, EntitySpawnReason.STRUCTURE);
        if (keeper == null) return;
        Vec3 feet = Vec3.atBottomCenterOf(at);
        if (existing != null && keeper.distanceToSqr(feet) < .0001) return;
        keeper.snapTo(feet.x, feet.y, feet.z, 0, 0);
        keeper.setYBodyRot(0);
        keeper.setYHeadRot(0);
        keeper.setDeltaMovement(Vec3.ZERO);
        if (existing == null) {
            keeper.setUUID(ID);
            level.addFreshEntity(keeper);
        }
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && ID.equals(getUUID())) DeathLedger.open(p);
        return InteractionResult.SUCCESS;
    }
    @Override public boolean canAttack(LivingEntity other) { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override public boolean canUsePortal(boolean passenger) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity other) {}
    @Override public boolean isAttackable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
}
