package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import java.util.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** District orchards and player-grown cuttings share the cultivated crowns.
 * Wild stands mix those with larger trees shaped by the local terrain and wind.
 * All positions are relative to the cutting. Plan the entire tree before touching a block. */
final class LunarGrove {
    static final IntegerProperty AGE = IntegerProperty.create("growth", 0, 3);
    static final IntegerProperty STAGE = BlockStateProperties.STAGE;
    static final Block MOSS = block("crater_moss", BlockBehaviour.Properties.ofFullCopy(Blocks.MOSS_BLOCK), Block::new);
    static final Block TURF = block("silver_pasture", BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)
            .sound(SoundType.GRASS), Block::new);

    static void register() {
        for (var tree : LunarTimber.values()) tree.register();
        GroveTrim.register();
        WillowPost.register();
        LunarMaterials.register();
        OrchardApiary.register();
    }

    private static boolean bed(BlockState s) {
        return s.is(DUST) || s.is(ROCK) || s.is(MOSS) || s.is(TURF);
    }

    static class Bloom extends VegetationBlock {
        Bloom(Properties p) { super(p); }
        @Override protected boolean mayPlaceOn(BlockState s, BlockGetter w, BlockPos at) { return bed(s); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos at, CollisionContext ctx) {
            return box(3, 0, 3, 13, 13, 13);
        }
    }

    static final class Cutting extends Bloom implements BonemealableBlock {
        private final LunarTimber tree;

        Cutting(LunarTimber tree, Properties p) {
            super(p);
            this.tree = tree;
            registerDefaultState(defaultBlockState().setValue(STAGE, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(STAGE); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos at, CollisionContext ctx) {
            return s.getValue(STAGE) == 0 ? box(4, 0, 4, 12, 9, 12) : box(2, 0, 2, 14, 16, 14);
        }
        @Override protected void randomTick(BlockState s, ServerLevel w, BlockPos pos, RandomSource random) {
            if (random.nextInt(5) == 0) grow(w, pos, s);
        }
        @Override public boolean isValidBonemealTarget(LevelReader w, BlockPos pos, BlockState s, BonemealSource source) {
            return bed(w.getBlockState(pos.below()));
        }
        @Override public boolean isBonemealSuccess(Level w, RandomSource r, BlockPos pos, BlockState s, BonemealSource source) {
            return true;
        }
        @Override public void performBonemeal(ServerLevel w, RandomSource r, BlockPos pos, BlockState s, BonemealSource source) {
            grow(w, pos, s);
        }

        void grow(ServerLevel w, BlockPos pos, BlockState s) {
            if (!w.getBlockState(pos).equals(s) || !bed(w.getBlockState(pos.below()))) return;
            if (s.getValue(STAGE) == 0) {
                w.setBlockAndUpdate(pos, s.setValue(STAGE, 1));
                return;
            }
            var plan = crown(tree, Long.hashCode(pos.asLong()) ^ Integer.rotateLeft(pos.getZ(), 11), false);
            for (BlockPos offset : plan.keySet()) {
                BlockPos at = pos.offset(offset);
                if (w.isOutsideBuildHeight(at) || !w.hasChunkAt(at) || !w.getWorldBorder().isWithinBounds(at)
                        || (!at.equals(pos) && !w.getBlockState(at).isAir())) return;
            }
            // Logs first, then leaves from nearest to farthest, then their hanging fruit.
            plan.forEach((offset, state) -> w.setBlockAndUpdate(pos.offset(offset), state));
        }
    }

    static final class Cluster extends Block implements BonemealableBlock {
        private final LunarTimber tree;
        private static final VoxelShape[] SHAPES = {box(6, 12, 6, 10, 16, 10), box(5, 9, 5, 11, 16, 11),
                box(4, 6, 4, 12, 16, 12), box(3, 3, 3, 13, 16, 13)};

        Cluster(LunarTimber tree, Properties p) {
            super(p);
            this.tree = tree;
            registerDefaultState(defaultBlockState().setValue(AGE, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos at, CollisionContext ctx) {
            return SHAPES[s.getValue(AGE)];
        }
        @Override protected boolean canSurvive(BlockState s, LevelReader w, BlockPos at) {
            return w.getBlockState(at.above()).is(tree.leaves);
        }
        @Override protected BlockState updateShape(BlockState s, LevelReader w, ScheduledTickAccess ticks, BlockPos at,
                Direction side, BlockPos other, BlockState next, RandomSource random) {
            return side == Direction.UP && !next.is(tree.leaves) ? Blocks.AIR.defaultBlockState() : s;
        }
        @Override protected boolean isRandomlyTicking(BlockState s) { return s.getValue(AGE) < 3; }
        @Override protected void randomTick(BlockState s, ServerLevel w, BlockPos pos, RandomSource random) {
            if (random.nextInt(3) == 0) ripen(w, pos, s);
        }
        @Override public boolean isValidBonemealTarget(LevelReader w, BlockPos pos, BlockState s, BonemealSource source) {
            return s.getValue(AGE) < 3;
        }
        @Override public boolean isBonemealSuccess(Level w, RandomSource r, BlockPos pos, BlockState s, BonemealSource source) {
            return true;
        }
        @Override public void performBonemeal(ServerLevel w, RandomSource r, BlockPos pos, BlockState s, BonemealSource source) {
            ripen(w, pos, s);
        }
        private void note(ServerLevel w, BlockPos pos, int age) {
            w.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .7f,
                    new float[]{.7f, .88f, 1.05f, 1.4f}[age]);
        }
        private void ripen(ServerLevel w, BlockPos pos, BlockState s) {
            int age = s.getValue(AGE);
            if (age < 3 && w.getBlockState(pos).equals(s) && canSurvive(s, w, pos)
                    && w.setBlockAndUpdate(pos, s.setValue(AGE, age + 1)) && tree == LunarTimber.WILLOW)
                note(w, pos, age + 1);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                    && w.getBlockState(pos).equals(s) && Authority.mayChange(w, p, pos)) {
                int age = s.getValue(AGE);
                if (tree == LunarTimber.WILLOW) note(w, pos, age);
                if (age == 3 && w.setBlockAndUpdate(pos, s.setValue(AGE, 0))) {
                    p.getInventory().placeItemBackInInventory(new ItemStack(tree.harvest), Prediction.SERVER_ONLY);
                    if (tree != LunarTimber.WILLOW)
                        w.playSound(null, pos, tree == LunarTimber.PEAR ? SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES
                                : SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, .85f, 1.15f);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    private final LunarTimber tree;
    private final Rotation turn;
    private final RandomSource random;
    private final Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
    private final Set<BlockPos> foliage = new HashSet<>();

    private LunarGrove(LunarTimber tree, int seed) {
        this.tree = tree;
        random = RandomSource.create(seed);
        turn = Rotation.values()[random.nextInt(4)];
    }

    static Map<BlockPos, BlockState> crown(LunarTimber tree, int seed, boolean bearing) {
        var grove = new LunarGrove(tree, seed);
        switch (tree) {
            case WILLOW -> grove.willow();
            case PEAR -> grove.pear();
            case SPIRE -> grove.spire();
        }
        grove.leavesAndFruit(bearing);
        return grove.plan;
    }

    // Over mature stands a prevailing wind bends the willow fans, the weight
    // of fruit pulls pear limbs into arches, and resin spurs grow like chimneys.
    // Younger trees still use the same habit as a cultivated cutting.
    static Map<BlockPos, BlockState> wild(LunarTimber tree, int seed) {
        var g = new LunarGrove(tree, seed);
        if (g.random.nextInt(4) == 0) return crown(tree, seed, true);
        switch (tree) {
            case WILLOW -> g.fan();
            case PEAR -> g.bower();
            case SPIRE -> g.chimneys();
        }
        g.leavesAndFruit(true);
        return g.plan;
    }

    private void fan() {
        int h = 5 + random.nextInt(2);
        trunk(0, 0, 0, 2);
        log(1, 2, 0, Direction.Axis.X);
        trunk(1, 0, 3, h - 1);
        log(2, h - 1, 0, Direction.Axis.X);
        trunk(2, 0, h, h);
        tuft(1, h, 0, 2);
        for (int z = -2; z <= 2; z++) {
            if (z != 0) log(2, h, z, Direction.Axis.Z);
            int end = 4 - Math.abs(z) / 2;
            for (int x = 3; x <= end; x++) log(x, h, z, Direction.Axis.X);
            tuft(end, h + 1, z, 1);
            for (int x = 2; x <= end + 1; x++) foliage.add(at(x, h, z));
            if ((z & 1) == 0) curtain(end + 1, h, z, 1 + random.nextInt(h - 2));
            if (Math.abs(z) == 2) {
                curtain(1, h, z + Integer.signum(z), 1 + random.nextInt(2));
                curtain(end, h, z + Integer.signum(z), 2 + random.nextInt(h - 2));
            }
        }
    }

    private void curtain(int x, int y, int z, int drop) {
        for (int i = 0; i <= drop; i++) foliage.add(at(x, y - i, z));
    }

    private void bower() {
        int h = 4 + random.nextInt(2);
        trunk(0, 0, 0, h);
        tuft(0, h + 1, 0, 2);
        for (int side : new int[]{-1, 1}) {
            int y = side == 1 ? h : h - 1;
            for (int i = 1; i <= 3; i++) log(side * i, y, 0, Direction.Axis.X);
            trunk(side * 3, 0, y - 1, y - 1);
            tuft(side * 2, y + 1, 0, 2);
            tuft(side * 3, y - 1, 0, 2);
            for (int j = 1; j <= 2; j++) log(side, y, j * side, Direction.Axis.Z);
            tuft(side, y, 2 * side, 2);
        }
    }

    private void chimneys() {
        int h = 8 + random.nextInt(3);
        trunk(0, 0, 0, h - 3);
        log(1, h - 3, 0, Direction.Axis.X);
        trunk(1, 0, h - 2, h);
        spear(1, h, 0);
        int i = 0;
        for (Direction face : Direction.Plane.HORIZONTAL) {
            int x = face.getStepX(), z = face.getStepZ(), y = 1 + i++;
            log(x, y, z, face.getAxis());
            log(2 * x, y, 2 * z, face.getAxis());
            int peak = y + 2 + random.nextInt(3);
            trunk(2 * x, 2 * z, y + 1, peak);
            spear(2 * x, peak, 2 * z);
        }
    }

    private void spear(int x, int y, int z) {
        tuft(x, y - 1, z, 1);
        tuft(x, y, z, 1);
        foliage.add(at(x, y + 2, z));
    }

    private BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z).rotate(turn); }
    private void log(int x, int y, int z, Direction.Axis axis) {
        if (axis.isHorizontal() && (turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90))
            axis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        plan.put(at(x, y, z), tree.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
    }
    private void trunk(int x, int z, int from, int to) {
        for (int y = from; y <= to; y++) log(x, y, z, Direction.Axis.Y);
    }
    private void tuft(int x, int y, int z, int radius) {
        for (int u = -radius; u <= radius; u++) for (int v = -radius; v <= radius; v++) {
            if (Math.abs(u) + Math.abs(v) > radius + (radius > 1 && random.nextBoolean() ? 1 : 0)) continue;
            foliage.add(at(x + u, y, z + v));
            if (Math.abs(u) + Math.abs(v) < radius) foliage.add(at(x + u, y + 1, z + v));
        }
    }

    // A bent trunk and long curtains at the outer tips leave an open space below the crown.
    private void willow() {
        int h = 4 + random.nextInt(2);
        trunk(0, 0, 0, 2);
        log(1, 2, 0, Direction.Axis.X);
        trunk(1, 0, 3, h);
        tuft(1, h + 1, 0, 2);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX(), z = side.getStepZ();
            int reach = x == 1 ? 1 : 2;
            for (int i = 1; i <= reach; i++) log(1 + x * i, h, z * i, side.getAxis());
            int endX = 1 + x * reach, endZ = z * reach;
            tuft(endX, h, endZ, 1);
            tuft(endX, h + 1, endZ, 1);
            for (int j = -1; j <= 1; j++) {
                int drop = 1 + random.nextInt(j == 0 ? 3 : 2);
                for (int i = 0; i <= drop; i++)
                    foliage.add(at(endX + x + j * z, h - i, endZ + z + j * x));
            }
        }
    }

    // Two unequal, spreading forks bear broad, low shelves of blossom.
    private void pear() {
        int h = 2 + random.nextInt(2);
        trunk(0, 0, 0, h);
        for (int sign : new int[]{-1, 1}) {
            int y = h + (sign > 0 ? 1 : 0);
            log(sign, h, 0, Direction.Axis.X);
            trunk(sign, 0, h + 1, y + 1);
            log(2 * sign, y + 1, 0, Direction.Axis.X);
            tuft(2 * sign, y + 1, 0, 2);
            tuft(sign, y + 2, 0, 1);
            for (int dz : new int[]{-1, 1}) tuft(sign, y + 1, 2 * dz, 1);
        }
        tuft(0, h + 2, 0, 1);
    }

    // Narrow resin trees fit rock fissures. Stagger the upright spurs around a tall central leader.
    private void spire() {
        int h = 7 + random.nextInt(3), i = 0;
        trunk(0, 0, 0, h);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX(), z = side.getStepZ(), y = 2 + i++;
            log(x, y, z, side.getAxis());
            trunk(x, z, y + 1, y + 2);
            tuft(x, y + 2, z, 1);
            tuft(2 * x, y + 3, 2 * z, 1);
            foliage.add(at(2 * x, y + 4, 2 * z));
        }
        tuft(0, h, 0, 1);
        foliage.add(at(0, h + 2, 0));
    }

    private void leavesAndFruit(boolean bearing) {
        // World generation skips block placement updates. Compute real distances so
        // leaves stay until felled and decay normally afterwards, even across a seam.
        var queue = new ArrayDeque<>(plan.keySet());
        while (!queue.isEmpty()) {
            BlockPos p = queue.removeFirst();
            int distance = plan.get(p).getOptionalValue(LeavesBlock.DISTANCE).orElse(0) + 1;
            if (distance > 6) continue;
            for (Direction dir : Direction.values()) {
                BlockPos next = p.relative(dir);
                if (!plan.containsKey(next) && foliage.contains(next)) {
                    plan.put(next, tree.leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false)
                            .setValue(LeavesBlock.DISTANCE, distance));
                    queue.addLast(next);
                }
            }
        }
        // Space clusters apart and favour the low edge where a player can reach them.
        var tips = new ArrayList<BlockPos>();
        plan.forEach((p, state) -> {
            if (state.is(tree.leaves) && p.getY() >= 2 && !plan.containsKey(p.below())) tips.add(p.below());
        });
        tips.sort(Comparator.comparingInt(p -> p.getY() * 3 + Math.floorMod(p.hashCode(), 5)));
        int count = 0;
        for (BlockPos tip : tips) {
            boolean close = false;
            for (Direction dir : Direction.Plane.HORIZONTAL)
                if (plan.getOrDefault(tip.relative(dir), Blocks.AIR.defaultBlockState()).is(tree.buds)) close = true;
            if (close) continue;
            plan.put(tip, tree.buds.defaultBlockState().setValue(AGE, bearing ? 3 - count % 3 : 0));
            if (++count == 6) break;
        }
    }
}
