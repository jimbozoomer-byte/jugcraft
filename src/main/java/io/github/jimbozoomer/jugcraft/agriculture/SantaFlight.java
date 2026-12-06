package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * One unsaved marker stays over the street that called the sleigh. The team can
 * fly beyond simulation distance without loading chunks or spawning five mobs.
 * The renderer and the positional audio follow the same server-clock path.
 */
public final class SantaFlight extends Entity {
    public static final int PASS = 160;
    public static final int DURATION = 360;
    public static EntityType<SantaFlight> TYPE;
    private static SoundEvent bells, greeting;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(SantaFlight.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> BEARING = SynchedEntityData.defineId(SantaFlight.class, EntityDataSerializers.FLOAT);
    private boolean greeted;

    static void register() {
        var key = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("santa_flight"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<SantaFlight>of(SantaFlight::new, MobCategory.MISC).sized(.1F,.1F)
                        .noSave().noSummon().noLootTable().fireImmune().clientTrackingRange(10).build(key));
        bells = sound("santa.bells");
        greeting = sound("santa.greeting");
    }

    private static SoundEvent sound(String name) {
        var id = Jugcraft.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, 112));
    }

    private SantaFlight(EntityType<? extends SantaFlight> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public SantaFlight(ServerLevel level, Vec3 origin, float yaw) {
        this(TYPE, level);
        setPos(origin);
        entityData.set(BEARING, yaw);
        entityData.set(START, level.getGameTime());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START, 0L).define(BEARING, 0F);
    }

    public long elapsed() { return level().getGameTime() - entityData.get(START); }

    /** In front and to the left, down across the skyline, then up and away to the right. */
    public static Vec3 offset(float yaw, double tick) {
        double t = (tick - PASS) / 20.0;
        double right = 5*t + (t < 0 ? .22 : .39)*t*t;
        double forward = 23 + .44*t*t;
        double height = 14 + (t < 0 ? .15 : .31)*t*t;
        double angle = Math.toRadians(yaw);
        return new Vec3(-right*Math.cos(angle) - forward*Math.sin(angle), height,
                forward*Math.cos(angle) - right*Math.sin(angle));
    }

    public Vec3 offset(double tick) { return offset(entityData.get(BEARING), tick); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        long age = elapsed();
        if (age < 0 || age >= DURATION) {
            discard();
            return;
        }
        if (!greeted && age >= PASS) {
            greeted = true;
            // A previously unloaded street must never play the greeting on departure.
            if (age < PASS + 5) {
                play(server, greeting, age, 1, 1);
                SantaSightings.witnessed(server, position().add(offset(age)));
            }
        }
        if (age % 20 == 0) {
            float envelope = Math.min(1, Math.min(.42F + age/140F, (DURATION-age)/115F));
            // Leave the greeting room above the bells.
            float gain = age >= PASS && age < PASS+50 ? .29F : .66F;
            play(server, bells, age, gain * envelope, 1.06F - .13F*age/DURATION);
        }
    }

    private void play(ServerLevel server, SoundEvent sound, long age, float volume, float pitch) {
        Vec3 p = position().add(offset(age));
        server.playSound(null, p.x, p.y, p.z, sound, SoundSource.AMBIENT, volume, pitch);
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 192*192; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}
