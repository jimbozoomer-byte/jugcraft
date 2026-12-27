package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** A cliff browser. Its claw pads catch short ledges, then it folds its feet to rest. */
public final class GripHare extends Animal {
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(GripHare.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> STANCE = SynchedEntityData.defineId(GripHare.class, EntityDataSerializers.BYTE);
    private static final byte WALK = 0, CLING = 1, REST = 2;
    static final int REGROW_TICKS = 6_000;
    private long nextCoat = -1;
    private UUID breeder;

    GripHare(EntityType<? extends GripHare> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOWN, true);
        builder.define(STANCE, WALK);
    }

    public boolean grip() { return entityData.get(STANCE) == CLING; }
    public boolean resting() { return entityData.get(STANCE) == REST; }
    public boolean fleeced() { return !isBaby() && entityData.get(DOWN); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.2));
        goalSelector.addGoal(2, new BreedGoal(this, .95));
        goalSelector.addGoal(3, new TemptGoal(this, 1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1));
        goalSelector.addGoal(5, new Perch());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .72));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 5));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(DriftBelt.ROOT); }

    @Override public GripHare getBreedOffspring(ServerLevel world, AgeableMob mate) {
        return DriftCrew.HARE.create(world, EntitySpawnReason.BREEDING);
    }

    @Override public void finalizeSpawnChildFromBreeding(ServerLevel world, Animal mate, AgeableMob young) {
        // Only a genuine birth earns a travel permit, never a spawn egg or a named wild hare.
        ServerPlayer player = getLoveCause();
        if (player == null) player = mate.getLoveCause();
        if (player != null && young instanceof GripHare kit) kit.breeder = player.getUUID();
        super.finalizeSpawnChildFromBreeding(world, mate, young);
    }

    boolean bredBy(ServerPlayer p) { return p.getUUID().equals(breeder); }

    void fromNest(UUID owner, int remaining, float health) {
        breeder = owner;
        setAge(remaining);
        setHealth(health);
    }

    static Component message(String key) {
        return Component.translatable("drift.jugcraft.hare." + key);
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.BRUSH) && !held.is(DriftCrew.NEST) && !isFood(held))
            return super.mobInteract(player, hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!isAlive() || !p.isAlive() || p.isSpectator() || level() != p.level()
                || !p.isWithinEntityInteractionRange(this, 0) || !Authority.mayChange(p.level(), p, blockPosition()))
            return InteractionResult.FAIL;
        if (isFood(held)) return super.mobInteract(p, hand);
        if (held.is(DriftCrew.NEST)) return GripNest.pack(this, p, held);
        if (!fleeced()) {
            p.sendOverlayMessage(message(isBaby() ? "young" : "growing"));
            return InteractionResult.SUCCESS;
        }
        entityData.set(DOWN, false);
        nextCoat = p.level().getServer().overworld().getGameTime() + REGROW_TICKS;
        held.hurtAndBreak(1, p, hand);
        Milkglass.give(p, new ItemStack(DriftBelt.DOWN));
        p.sendOverlayMessage(message("brushed"));
        return InteractionResult.SUCCESS;
    }

    @Override public void tick() {
        super.tick();
        if (nextCoat >= 0 && level() instanceof ServerLevel world)
            updateCoat(world.getServer().overworld().getGameTime());
    }

    void updateCoat(long now) {
        if (nextCoat >= 0 && now >= nextCoat) {
            nextCoat = -1;
            entityData.set(DOWN, true);
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (nextCoat >= 0) out.putLong("NextCoat", nextCoat);
        if (breeder != null) out.store("Breeder", UUIDUtil.CODEC, breeder);
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        nextCoat = in.getLongOr("NextCoat", -1);
        entityData.set(DOWN, nextCoat < 0);
        breeder = in.read("Breeder", UUIDUtil.CODEC).orElse(null);
    }

    // Protect the centre of the next footstep, including jumps, when a goal steers across
    // an open gap. A legal descent is at most two blocks. Never fetch the next chunk.
    @Override protected Vec3 maybeBackOffFromEdge(Vec3 movement, MoverType type) {
        var step = super.maybeBackOffFromEdge(movement, type);
        if (type != MoverType.SELF || level().isClientSide() || (step.x == 0 && step.z == 0) || isInWater()) return step;
        double x = getX() + step.x, z = getZ() + step.z;
        var next = BlockPos.containing(x, getY() - .001, z);
        // During a climb our hind feet are on the vertical face, not the ground below.
        if (grip() && next.getX() == getBlockX() && next.getZ() == getBlockZ()) return step;
        if (level().hasChunkAt(next)) {
            for (int drop = 0; drop <= 2; drop++) {
                var floor = next.below(drop);
                var shape = level().getBlockState(floor).getCollisionShape(level(), floor);
                // VoxelShape.max takes the two axes following Y in cyclic order (Z, X).
                // An open trapdoor or the far side of a rope isn't a floor under this foot.
                if (!shape.isEmpty() && shape.max(Direction.Axis.Y, z - next.getZ(), x - next.getX()) > 0) return step;
            }
        }
        return new Vec3(0, step.y, 0);
    }

    /** Check just the four touching faces at long intervals. Climbs use ordinary collision
     * movement and can be interrupted by food, danger or a newly placed obstruction. */
    private final class Perch extends Goal {
        private BlockPos perch;
        private int retryAt, until;

        Perch() { setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK)); }

        private boolean foothold(BlockPos at) {
            var state = level().getBlockState(at);
            return state.is(HarborFittings.WINCH) || state.isFaceSturdy(level(), at, Direction.UP);
        }

        @Override public boolean canUse() {
            if (tickCount < retryAt || !onGround() || isInLove() || isLeashed() || isPassenger() || isInWater()) return false;
            retryAt = tickCount + 160 + random.nextInt(140);
            var origin = blockPosition();
            int start = random.nextInt(4);
            for (int i = 0; i < 4; i++) {
                var face = origin.relative(Direction.from2DDataValue((start + i) & 3));
                if (!level().hasChunkAt(face) || !foothold(face)) continue;
                for (int rise = 1; rise <= 2; rise++) {
                    var feet = face.above(rise);
                    if (!level().getBlockState(origin.above(rise)).isAir()) break;
                    if (level().getBlockState(feet).isAir()) {
                        perch = feet;
                        return true;
                    }
                    if (!foothold(feet)) break;
                }
            }
            perch = null;
            return random.nextInt(3) == 0;
        }

        @Override public void start() {
            getNavigation().stop();
            if (perch == null) rest();
            else {
                entityData.set(STANCE, CLING);
                until = tickCount + 28;
            }
        }

        private void rest() {
            entityData.set(STANCE, REST);
            until = tickCount + 60 + random.nextInt(60);
        }

        @Override public boolean canContinueToUse() {
            return tickCount < until && !isInLove() && !isLeashed() && !isPassenger() && !isInWater()
                    && (resting() ? onGround() : level().hasChunkAt(perch)
                    && level().getBlockState(perch).isAir()
                    && foothold(perch.below()));
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void tick() {
            if (resting()) return;
            var delta = Vec3.atBottomCenterOf(perch).subtract(position());
            getLookControl().setLookAt(perch.getX() + .5, perch.getY(), perch.getZ() + .5);
            double distance = delta.horizontalDistance();
            if (distance < .22 && onGround() && Math.abs(delta.y) < .24) {
                rest();
                return;
            }
            double scale = Math.min(1, .13 / Math.max(.01, distance));
            double lift = distance < .88 && distance > .45 && delta.y > -.04
                    ? Math.min(.18, delta.y + .04) : getDeltaMovement().y;
            setDeltaMovement(delta.x * scale, lift, delta.z * scale);
        }

        @Override public void stop() {
            entityData.set(STANCE, WALK);
            perch = null;
        }
    }
}
