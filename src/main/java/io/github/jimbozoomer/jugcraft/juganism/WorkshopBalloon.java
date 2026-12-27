package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** ADDITIONS balloons. A tied decoration is stationary and needs no per-tick search or position updates. */
public final class WorkshopBalloon extends Entity {
    public static EntityType<WorkshopBalloon> TYPE;
    static final List<Item> ITEMS = new ArrayList<>();
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(WorkshopBalloon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LOOSE =
            SynchedEntityData.defineId(WorkshopBalloon.class, EntityDataSerializers.BOOLEAN);
    private @Nullable BlockPos anchor;
    private @Nullable UUID animalId;
    private @Nullable UUID owner;
    private int absentTicks;
    private int flightTicks;

    static void register() {
        var id = Jugcraft.id("workshop_balloon");
        var key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<WorkshopBalloon>of(WorkshopBalloon::new, MobCategory.MISC)
                        .sized(.39F, .44F).eyeHeight(.22F).clientTrackingRange(5).updateInterval(3).noLootTable().build(key));
        for (String color : Hdpe.COLORS) {
            int slot = ITEMS.size();
            var item = JugcraftRegistry.item(color + "_balloon", p -> new WorkshopBalloonItem(p, slot));
            WorkshopBalloonItem.registerDispenser(item, slot);
            ITEMS.add(item);
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COLORED_BLOCKS)
                .register(entries -> ITEMS.forEach(entries::accept));
    }

    WorkshopBalloon(EntityType<? extends WorkshopBalloon> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLOR, 0);
        builder.define(LOOSE, true);
    }

    public int color() { return entityData.get(COLOR); }
    public boolean loose() { return entityData.get(LOOSE); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public ItemStack getPickResult() { return new ItemStack(ITEMS.get(color())); }

    static boolean spawn(ServerLevel level, int color, Vec3 point, @Nullable Player player,
                         @Nullable BlockPos base, @Nullable Animal animal) {
        var balloon = new WorkshopBalloon(TYPE, level);
        balloon.setPos(point);
        balloon.entityData.set(COLOR, color);
        balloon.entityData.set(LOOSE, base == null && animal == null);
        balloon.anchor = base == null ? null : base.immutable();
        balloon.animalId = animal == null ? null : animal.getUUID();
        balloon.owner = player == null ? null : player.getUUID();
        var box = balloon.getBoundingBox();
        if (box.maxY > level.getMaxY() || !level.getWorldBorder().isWithinBounds(box)
                || !level.hasChunkAt(balloon.blockPosition()) || !level.noCollision(balloon, box)) return false;
        if (!balloon.loose() && !level.getEntitiesOfClass(WorkshopBalloon.class, box.inflate(.15),
                other -> !other.loose()).isEmpty()) return false;
        return level.addFreshEntity(balloon);
    }

    private void release() {
        anchor = null;
        animalId = null;
        entityData.set(LOOSE, true);
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        if (anchor != null) {
            if ((tickCount + getId()) % 10 == 0 && world.hasChunkAt(anchor)
                    && !Block.canSupportCenter(world, anchor, Direction.UP)) release();
            return;
        }
        if (animalId != null) {
            var target = world.getEntity(animalId);
            if (target == null) {
                // Allow both save-order permutations when a chunk loads. Never request another chunk.
                if (++absentTicks >= 100) release();
                return;
            }
            absentTicks = 0;
            if (!(target instanceof Animal animal) || !animal.isAlive() || distanceToSqr(target) > 64
                    || !WorkshopBalloonItem.canLift(animal, owner)
                    || !LandRegistry.mayBuildFor(owner, world, target.blockPosition())
                    || TownProtection.shieldsBlock(world, target.blockPosition())) {
                release();
                return;
            }
            var next = WorkshopBalloonItem.above(animal);
            if (!world.noCollision(this, getBoundingBox().move(next.subtract(position())))) {
                release();
                return;
            }
            setPos(next);
            lift(world, animal);
            return;
        }
        if (++flightTicks >= 20 * 90 || getY() >= world.getMaxY() - 1) {
            pop(world);
            return;
        }
        double rise = Math.min(.2, .04 * Math.pow(1.02, Math.min(82, flightTicks)));
        move(MoverType.SELF, new Vec3(0, rise, 0));
        if (verticalCollision) pop(world);
    }

    // Keep livestock just above the ground. Never toggle noGravity on a persistent mob.
    private static void lift(ServerLevel world, Animal animal) {
        double height = Math.min(4, Math.ceil(animal.getBbHeight()));
        var pos = animal.blockPosition().mutable();
        double floor = Double.NEGATIVE_INFINITY;
        for (int i = 0; i <= 5 && pos.getY() >= world.getMinY(); i++, pos.move(Direction.DOWN)) {
            var shape = world.getBlockState(pos).getCollisionShape(world, pos);
            if (!shape.isEmpty()) {
                floor = pos.getY() + shape.max(Direction.Axis.Y);
                break;
            }
        }
        double difference = floor + height - animal.getY();
        double dy = Math.clamp(difference * .2, -.065, .105);
        var v = animal.getDeltaMovement();
        animal.setDeltaMovement(v.x, dy, v.z);
        animal.resetFallDistance();
    }

    private void pop(ServerLevel world) {
        world.sendParticles(ParticleTypes.POOF, getX(), getY() + .2, getZ(), 5, .1, .08, .1, .025);
        discard();
    }

    @Override public boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
        if (isRemoved() || isInvulnerableToBase(source)) return false;
        if (!loose()) {
            var pos = anchor == null ? blockPosition() : anchor;
            if (!(source.getEntity() instanceof Player attacker)) {
                if (TownProtection.shieldsBlock(world, pos) || !LandRegistry.mayBuildFor(null, world, pos)) return false;
            } else if (!Juganism.canModify(attacker, world, pos, Direction.UP, attacker.getMainHandItem())) return false;
        }
        pop(world);
        return true;
    }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("pigment", Hdpe.COLORS.get(color()));
        if (anchor != null) output.store("tied", BlockPos.CODEC, anchor);
        if (animalId != null) output.store("animal", UUIDUtil.CODEC, animalId);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        if (loose()) output.putInt("flight", flightTicks);
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        entityData.set(COLOR, Math.max(0, Hdpe.COLORS.indexOf(input.getStringOr("pigment", "white"))));
        anchor = input.read("tied", BlockPos.CODEC).orElse(null);
        if (anchor != null && anchor.distToCenterSqr(position()) > 16) anchor = null;
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        animalId = anchor == null && owner != null ? input.read("animal", UUIDUtil.CODEC).orElse(null) : null;
        entityData.set(LOOSE, anchor == null && animalId == null);
        flightTicks = Math.clamp(input.getIntOr("flight", 0), 0, 1800);
    }
}
