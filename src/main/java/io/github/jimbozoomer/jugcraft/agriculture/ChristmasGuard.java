package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.artillery.AutomatedDefense;
import io.github.jimbozoomer.jugcraft.pets.Pets;
import io.github.jimbozoomer.jugcraft.menagerie.RottenStorage;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A placed Christmas guard. The post is the feet position at the center of the placement square. */
public final class ChristmasGuard extends AbstractGolem {
    public static final int POST_RADIUS = 15;
    public static final int MAX_HEALTH = 160;
    public static final int REGEN_PER_SECOND = 6;

    private double postRise;
    private boolean returning;
    private int stalledTicks;
    private @Nullable UUID unreachable;
    private int retryEnemyAt;

    public ChristmasGuard(EntityType<? extends ChristmasGuard> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, .29)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, .85)
                .add(Attributes.FOLLOW_RANGE, 2 * POST_RADIUS + 1);
    }

    public void setPost(BlockPos placement) {
        // Capture the actual standing surface, including the top of a bottom slab or snow layer.
        postRise = placement.equals(blockPosition()) ? getY() - placement.getY() : 0;
        setHomeTo(placement.immutable(), POST_RADIUS);
    }

    public BlockPos post() {
        return hasHome() ? getHomePosition() : blockPosition();
    }

    private Vec3 postFeet() {
        return Vec3.atBottomCenterOf(post()).add(0, postRise, 0);
    }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output); // Mob stores home_pos and home_radius.
        if (postRise != 0) output.putDouble("post_rise", postRise);
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setPersistenceRequired();
        double rise = input.getDoubleOr("post_rise", 0);
        postRise = rise >= 0 && rise < 1 ? rise : 0;
    }

    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }

    private boolean inside(double x, double y, double z) {
        BlockPos center = post();
        double dx = x - (center.getX() + .5);
        double dy = y - (center.getY() + postRise);
        double dz = z - (center.getZ() + .5);
        return dx * dx + dy * dy + dz * dz <= POST_RADIUS * POST_RADIUS;
    }

    @Override public boolean isWithinHome(Vec3 feet) {
        return inside(feet.x, feet.y, feet.z);
    }

    @Override public boolean isWithinHome(BlockPos cell) {
        return post().distSqr(cell) <= POST_RADIUS * POST_RADIUS;
    }

    @Override public boolean canAttack(LivingEntity other) {
        return level() == other.level() && isWithinHome(position()) && isWithinHome(other.position())
                && (other instanceof RottenStorage.HunterWolf wolf ? wolf.hunting() : AutomatedDefense.hostile(other))
                && (!(other instanceof Mob mob) || Pets.owner(mob) == null)
                && !isAlliedTo(other) && super.canAttack(other);
    }

    @Override public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !canAttack(target)) return;
        // Mob.getTarget() already hides a foe that died or stepped outside its post.
        if (getTargetUnchecked() != target) {
            stalledTicks = 0;
            if (target == null) {
                returning = true;
                getNavigation().stop();
            }
        }
        super.setTarget(target);
    }

    @Override public boolean doHurtTarget(ServerLevel level, Entity target) {
        return target instanceof LivingEntity living && canAttack(living) && isWithinMeleeAttackRange(living)
                && getSensing().hasLineOfSight(living) && super.doHurtTarget(level, target);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.12, true));
        goalSelector.addGoal(2, new ReturnToPost());
        // Keep patrolling even when no player is standing next to the guard.
        goalSelector.addGoal(3, new RandomStrollGoal(this, .8, 30, false) {
            @Override public boolean canUse() {
                return !returning && getTarget() == null && super.canUse();
            }

            @Override protected @Nullable Vec3 getPosition() {
                return LandRandomPos.getPos(ChristmasGuard.this, 9, 4);
            }
        });
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                (target, level) -> tickCount >= retryEnemyAt || !target.getUUID().equals(unreachable)) {
            @Override protected AABB getTargetSearchArea(double distance) {
                return new AABB(post()).inflate(POST_RADIUS);
            }
        });
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!hasHome()) setPost(blockPosition());
        if (tickCount % 20 == 0 && getHealth() < getMaxHealth()) heal(REGEN_PER_SECOND);

        LivingEntity target = getTargetUnchecked();
        if (target == null) return;
        if (!canAttack(target)) {
            setTarget(null);
        } else if (getNavigation().isDone() && !isWithinMeleeAttackRange(target)) {
            // A mob visible through fenced windows, or hovering over the roof, must not tie up the guard.
            if (++stalledTicks >= 60) {
                unreachable = target.getUUID();
                retryEnemyAt = tickCount + 120;
                setTarget(null);
            }
        } else {
            stalledTicks = 0;
        }
    }

    @Override protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override protected PathFinder createPathFinder(int visitBudget) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override public int getNeighbors(Node[] neighbors, Node current) {
                        int count = super.getNeighbors(neighbors, current);
                        if (!hasHome() || !isWithinHome(position())) return count;
                        // Even a route to an inside target can otherwise detour outside around a wall.
                        int kept = 0;
                        for (int i = 0; i < count; i++) {
                            Node node = neighbors[i];
                            if (inside(node.x + .5, getFloorLevel(node.asBlockPos()), node.z + .5)) neighbors[kept++] = node;
                        }
                        return kept;
                    }
                };
                return new PathFinder(nodeEvaluator, visitBudget);
            }
        };
    }

    private final class ReturnToPost extends Goal {
        private int nextAttempt;
        private int checkProgressAt;
        private double previousDistance;

        ReturnToPost() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() {
            return getTarget() == null && (returning || !isWithinHome(position()));
        }

        @Override public void start() {
            returning = true;
            nextAttempt = tickCount;
            watchProgress();
        }

        private double distanceHome() { return distanceToSqr(postFeet()); }

        private void watchProgress() {
            previousDistance = distanceHome();
            checkProgressAt = tickCount + 100;
        }

        @Override public boolean canContinueToUse() { return returning && getTarget() == null; }

        @Override public void tick() {
            double distance = distanceHome();
            if (distance <= 1.5 * 1.5) {
                returning = false;
                return;
            }
            if (tickCount < nextAttempt || !level().hasChunkAt(post())) return;
            nextAttempt = tickCount + 20;
            if (tickCount >= checkProgressAt) {
                if (distance >= previousDistance - 1) {
                    if (isWithinHome(position())) {
                        // A player may have built over the original square. Resume duty on the reachable side.
                        returning = false;
                        return;
                    }
                    if (recoverAtPost()) {
                        returning = false;
                        return;
                    }
                }
                watchProgress();
            }
            if (getNavigation().isDone()) {
                Vec3 home = postFeet();
                getNavigation().moveTo(home.x, home.y, home.z, 1);
            }
        }

        @Override public void stop() { getNavigation().stop(); }

        private boolean recoverAtPost() {
            // Knockback can leave a guard below a player-built platform with no staircase back up.
            // Search only after a stalled return, and only loaded, standable squares near the original post.
            for (BlockPos cell : BlockPos.withinManhattan(post(), 3)) {
                if (!level().hasChunkAt(cell) || !level().getWorldBorder().isWithinBounds(cell)
                        || WalkNodeEvaluator.getPathTypeStatic(ChristmasGuard.this, cell) != PathType.WALKABLE) continue;
                Vec3 feet = Vec3.atBottomCenterOf(cell);
                if (!level().noCollision(ChristmasGuard.this, getBoundingBox().move(feet.subtract(position())))) continue;
                teleportTo(feet.x, feet.y, feet.z);
                setDeltaMovement(Vec3.ZERO);
                fallDistance = 0;
                return true;
            }
            return false;
        }
    }
}
