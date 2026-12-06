package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;

/** Permanent, silent observers. The fingers and eyes follow each visitor locally.
 * The entire audience takes place at the keys, out of reach of the giant. */
public final class HourKeeper extends PathfinderMob {
    public enum Court {
        VESPER(Direction.WEST), LOOKING_GLASS(Direction.EAST), UNWOUND(Direction.NORTH);
        public final Direction side;
        public EntityType<HourKeeper> type;
        Court(Direction side) { this.side=side; }
        public String id() { return "meridian_"+name().toLowerCase(Locale.ROOT); }

        // Across increases to the visitor's right when looking out from the nave.
        BlockPos at(int across,int up,int out) {
            return HourHall.CENTER.relative(side,out).relative(side.getClockWise(),across).above(up);
        }
        BlockPos key(int i) { return at((i-2)*2,1,15); }
        BlockPos seat() { return at(0,-2,25); }
        UUID identity() { return UUID.nameUUIDFromBytes(("jugcraft:"+id()).getBytes(StandardCharsets.UTF_8)); }
    }

    private HourKeeper(EntityType<? extends HourKeeper> type, Level level) {
        super(type,level);
        setPersistenceRequired();
        setNoAi(true);
        setNoGravity(true);
    }

    static void register() {
        for (var court:Court.values()) {
            var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(court.id()));
            court.type=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                    EntityType.Builder.<HourKeeper>of(HourKeeper::new,MobCategory.MISC)
                            .sized(3.0F,16.0F).eyeHeight(10.7F).fireImmune()
                            .noLootTable().clientTrackingRange(7).build(key));
            FabricDefaultAttributeRegistry.register(court.type,Mob.createMobAttributes());
        }
    }

    // Call only while occupied. Saved entities can arrive several ticks after the terrain.
    static void attend(ServerLevel world) {
        for (var c:Court.values()) {
            var pos=c.seat();
            if (!world.isPositionEntityTicking(pos) || !world.areEntitiesLoaded(ChunkPos.containing(pos).pack())) continue;
            var id=c.identity();
            var existing=world.getEntity(id);
            if (existing!=null && !(existing instanceof HourKeeper)) continue;
            var elf=existing instanceof HourKeeper e ? e : c.type.create(world,EntitySpawnReason.STRUCTURE);
            if (elf==null) continue;
            float yaw=c.side.getOpposite().toYRot();
            Vec3 feet=Vec3.atBottomCenterOf(pos);
            if (existing!=null && elf.distanceToSqr(feet)<.0001) continue;
            elf.snapTo(feet.x,feet.y,feet.z,yaw,0);
            elf.setYBodyRot(yaw);
            elf.setYHeadRot(yaw);
            elf.setDeltaMovement(Vec3.ZERO);
            if (existing==null) {
                elf.setUUID(id);
                world.addFreshEntity(elf);
            }
        }
    }

    @Override public boolean canAttack(LivingEntity other) { return false; }
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount) { return false; }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override public boolean canUsePortal(boolean passenger) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity other) {}
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
}
