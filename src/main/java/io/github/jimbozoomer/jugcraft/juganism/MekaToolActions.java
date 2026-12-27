package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

/** Server-only work uses the equipped tool and the normal player permissions at every position. */
final class MekaToolActions {
    private MekaToolActions() {}
    private static final int[] BONUS = {0, 4, 8, 16, 24, 32};
    private static final int WORK = 10;
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    private static final Direction[] SIDES = Direction.values();
    private static final Set<ServerPlayer> MINING = new HashSet<>();

    static int attackBonus(ItemStack stack) {
        int bonus = BONUS[ATTACK.count(stack)];
        return Chargeable.energy(stack) >= bonus * 500L ? bonus : 0;
    }

    private static boolean allowed(ServerPlayer player, BlockPos origin, BlockPos target, ItemStack stack) {
        var world = player.level();
        return world.isInWorldBounds(target) && world.hasChunkAt(target) && world.getWorldBorder().isWithinBounds(target)
                && ClaimTransfers.allowed(world, origin, target)
                && Juganism.canModify(player, world, target, Direction.UP, stack);
    }

    static void mine(ServerPlayer player, ItemStack stack, BlockPos origin, BlockState initial, long cost) {
        int vein = VEIN.count(stack), radius = BLASTING.radius(stack);
        if (vein == 0 && radius == 0 || player.isShiftKeyDown() || player.isCreative()
                || initial.hasBlockEntity() || Chargeable.energy(stack) < cost || player.getMainHandItem() != stack
                || !MINING.add(player)) return;
        try {
            // gameMode.destroyBlock invokes the same tool callbacks, including the per-block debit.
            if (vein > 0 && (initial.is(BlockTags.ORES) || initial.is(ORES))) {
                var frontier = new ArrayDeque<BlockPos>();
                var seen = new HashSet<BlockPos>();
                frontier.add(origin);
                seen.add(origin);
                int remaining = 8 * vein - 1;
                while (remaining > 0 && !frontier.isEmpty()) {
                    var from = frontier.removeFirst();
                    for (var face : SIDES) {
                        if (remaining == 0 || Chargeable.energy(stack) < cost) return;
                        var at = from.relative(face);
                        if (seen.add(at) && at.closerThan(origin, 2 + 2 * vein)
                                && breakMatch(player, stack, origin, at, initial)) {
                            frontier.addLast(at);
                            remaining--;
                        }
                    }
                }
            } else if (radius > 0 && (initial.is(BlockTags.BASE_STONE_OVERWORLD) || initial.is(BlockTags.BASE_STONE_NETHER)
                    || initial.is(BlockTags.SAND) || initial.is(Blocks.GRAVEL) || initial.is(Blocks.END_STONE)
                    || initial.is(Blocks.DIRT) || initial.is(Blocks.GRASS_BLOCK))) {
                var normal = player.getNearestViewDirection().getAxis();
                // Spend limited charge close to the original hit first.
                for (int r = 1; r <= radius; r++) {
                    for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
                        if (Math.abs(a) != r && Math.abs(b) != r) continue;
                        if (Chargeable.energy(stack) < cost) return;
                        var at = switch (normal) {
                            case X -> origin.offset(0, a, b);
                            case Y -> origin.offset(a, 0, b);
                            case Z -> origin.offset(a, b, 0);
                        };
                        breakMatch(player, stack, origin, at, initial);
                    }
                }
            }
        } finally {
            MINING.remove(player);
        }
    }

    private static boolean breakMatch(ServerPlayer player, ItemStack stack, BlockPos origin, BlockPos pos, BlockState initial) {
        var world = player.level();
        if (!player.isAlive() || player.getMainHandItem() != stack || !world.hasChunkAt(pos)) return false;
        var state = world.getBlockState(pos);
        return state.is(initial.getBlock()) && !state.hasBlockEntity() && state.getDestroySpeed(world, pos) > 0
                && allowed(player, origin, pos, stack) && player.gameMode.destroyBlock(pos);
    }

    static InteractionResult shear(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (SHEARING.count(stack) == 0 || !(entity instanceof Shearable target) || !target.readyForShearing())
            return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            if (player.getItemInHand(hand) != stack || !entity.isAlive() || !server.hasLineOfSight(entity)
                    || !server.isWithinEntityInteractionRange(entity, 0) || !allowed(server, server.blockPosition(), entity.blockPosition(), stack)
                    || !Chargeable.drain(stack, WORK)) return InteractionResult.FAIL;
            target.shear(server.level(), SoundSource.PLAYERS, stack);
        }
        return InteractionResult.SUCCESS;
    }

    private static @Nullable BlockState stripped(BlockState state) {
        if (!state.is(BlockTags.LOGS) || state.hasBlockEntity()) return null;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id.getPath().startsWith("stripped_")) return null;
        var next = BuiltInRegistries.BLOCK.getValue(id.withPrefix("stripped_"));
        return next == null || next == Blocks.AIR ? null : next.withPropertiesOf(state);
    }

    static InteractionResult farm(UseOnContext context) {
        var stack = context.getItemInHand();
        int radius = FARMING.radius(stack);
        if (radius == 0 || context.getPlayer() == null) return InteractionResult.PASS;
        var world = context.getLevel();
        var center = context.getClickedPos();
        var first = world.getBlockState(center);
        boolean paths = context.getPlayer().isShiftKeyDown();
        var peeled = stripped(first);
        if (peeled == null && (context.getClickedFace() == Direction.DOWN || !world.isEmptyBlock(center.above())
                || !(first.is(Blocks.GRASS_BLOCK) || first.is(Blocks.DIRT) || first.is(Blocks.COARSE_DIRT)
                || !paths && first.is(Blocks.DIRT_PATH)))) return InteractionResult.PASS;
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!allowed(player, center, center, stack) || Chargeable.energy(stack) < WORK) return InteractionResult.FAIL;
        var result = peeled != null ? peeled : paths ? Blocks.DIRT_PATH.defaultBlockState()
                : first.is(Blocks.COARSE_DIRT) ? Blocks.DIRT.defaultBlockState() : Blocks.FARMLAND.defaultBlockState();
        if (peeled != null) radius = 0;
        for (int r = 0; r <= radius && Chargeable.energy(stack) >= WORK; r++) {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (Math.abs(x) != r && Math.abs(z) != r) continue;
                var at = center.offset(x, 0, z);
                if (!world.hasChunkAt(at) || !world.getBlockState(at).is(first.getBlock())
                        || peeled == null && !world.isEmptyBlock(at.above()) || !allowed(player, center, at, stack)) continue;
                if (Chargeable.energy(stack) < WORK) return InteractionResult.SUCCESS;
                if (world.setBlockAndUpdate(at, result)) Chargeable.drain(stack, WORK);
                else if (r == 0) return InteractionResult.FAIL;
            }
        }
        world.playSound(null, center, (peeled != null ? SoundEvents.AXE_STRIP
                : paths ? SoundEvents.SHOVEL_FLATTEN : SoundEvents.HOE_TILL).value(), SoundSource.BLOCKS, 1, 1);
        return InteractionResult.SUCCESS;
    }

    static InteractionResult teleport(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || TELEPORT.count(stack) == 0 || player.isPassenger() || player.isVehicle()
                || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        var level = server.level();
        // Stop before missing chunks, even on a diagonal or at the edge of the world.
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        int range = 0;
        for (int i = 1; i <= 100; i++) {
            var at = BlockPos.containing(eye.add(look.scale(i)));
            if (!level.hasChunksAt(at.offset(-1, 0, -1), at.offset(1, 0, 1))) break;
            range = i;
        }
        if (range < 2 || !(player.pick(range, 1, false) instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
        var floor = hit.getBlockPos();
        var feet = floor.above();
        var point = Vec3.atBottomCenterOf(feet);
        double distance = player.distanceToSqr(point);
        if (distance < 5 || distance > 100 * 100 || !allowed(server, player.blockPosition(), floor, stack)
                || !allowed(server, floor, feet, stack) || !allowed(server, floor, feet.above(), stack)
                || !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                || !level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())
                || !level.noCollision(player, player.getBoundingBox().move(point.subtract(player.position()))))
            return InteractionResult.FAIL;
        long cost = (long)Math.ceil((stack.getItem() instanceof MekaTana ? 500 : 100) * distance);
        if (Chargeable.energy(stack) < cost || !server.teleportTo(level, point.x, point.y, point.z,
                Set.of(), player.getYRot(), player.getXRot(), true)) return InteractionResult.FAIL;
        Chargeable.drain(stack, cost);
        player.resetFallDistance();
        player.getCooldowns().addCooldown(stack, 10);
        level.playSound(null, feet, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1F, 1F);
        return InteractionResult.SUCCESS;
    }
}
