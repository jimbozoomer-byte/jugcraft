package io.github.jimbozoomer.jugcraft.grave;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;

final class OfficeGate extends Block {
    private static final EnumProperty<Direction> FACE = BlockStateProperties.HORIZONTAL_FACING;
    private static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, 11);
    static OfficeGate BLOCK;

    private OfficeGate(Properties properties) { super(properties); }

    static void register() {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id("office_passage"));
        BLOCK = Registry.register(BuiltInRegistries.BLOCK, key, new OfficeGate(Properties.of().setId(key)
                .strength(-1, 3600000).noOcclusion().noLootTable().pushReaction(PushReaction.IMMOVEABLE)
                .lightLevel(s -> open(s) ? 10 : 0)));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(FACE, PIECE);
    }

    static boolean open(BlockState state) {
        return state.is(BLOCK) && state.getValue(PIECE) < 9 && state.getValue(PIECE) % 3 == 1;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        if (!open(state)) return Shapes.block();
        return normal(state).getAxis() == Direction.Axis.Z ? box(0,0,7,16,16,9) : box(7,0,0,9,16,16);
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return open(state) ? Shapes.empty() : Shapes.block();
    }

    static Direction normal(BlockState state) { return state.getValue(FACE); }

    private static BlockPos offset(Direction normal, int i) {
        return BlockPos.ZERO.above(i / 3).relative(normal.getClockWise(), i % 3 - 1);
    }

    static BlockPos base(BlockPos pos, BlockState state) {
        return pos.subtract(offset(normal(state), state.getValue(PIECE)));
    }

    static Map<BlockPos,BlockState> plan(BlockPos base, Direction face) {
        Map<BlockPos,BlockState> blocks = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) blocks.put(base.offset(offset(face,i)), BLOCK.defaultBlockState()
                .setValue(FACE, face).setValue(PIECE, i));
        return blocks;
    }

    static boolean complete(ServerLevel level, BlockPos base) {
        BlockState state = level.getBlockState(base);
        return open(state) && plan(base, normal(state)).entrySet().stream()
                .allMatch(e -> level.getBlockState(e.getKey()) == e.getValue());
    }

    static int place(ServerPlayer p) {
        var level = p.level();
        if (level.dimension() != Level.OVERWORLD) {
            DeathsOffice.tell(p, "Place an entrance in the Overworld.");
            return 0;
        }
        BlockPos base = p.blockPosition().relative(p.getDirection(), 3);
        var blocks = plan(base, p.getDirection().getOpposite());
        for (BlockPos pos : blocks.keySet()) {
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.isEmptyBlock(pos)
                    || pos.getY() == base.getY() && !level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)) {
                DeathsOffice.tell(p, "Clear a 3 wide, 4 tall doorway on solid ground three blocks ahead. Check " + pos.toShortString());
                return 0;
            }
        }
        for (var e : blocks.entrySet()) {
            if (!level.setBlockAndUpdate(e.getKey(), e.getValue())) {
                erase(level, blocks);
                return 0;
            }
        }
        DeathsOffice.tell(p, "Death’s Office entrance at " + base.toShortString() + ". Look at it and use /jugcraft office remove to relocate it.");
        return 1;
    }

    static int remove(ServerPlayer p) {
        var level = p.level();
        if (level.dimension() != Level.OVERWORLD) return 0;
        var hit = p.pick(8, 1, false);
        if (!(hit instanceof net.minecraft.world.phys.BlockHitResult block)) return 0;
        var state = level.getBlockState(block.getBlockPos());
        if (!state.is(BLOCK)) {
            DeathsOffice.tell(p, "Look at the entrance to remove.");
            return 0;
        }
        erase(level, plan(base(block.getBlockPos(), state), normal(state)));
        DeathsOffice.tell(p, "Removed this entrance. Visitors can still exit safely.");
        return 1;
    }

    private static void erase(ServerLevel level, Map<BlockPos,BlockState> blocks) {
        blocks.forEach((pos,state) -> {
            if (level.getBlockState(pos) == state) level.removeBlock(pos, false);
        });
    }
}
