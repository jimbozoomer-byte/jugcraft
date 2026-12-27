package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class QioBlock extends BaseEntityBlock implements io.github.jimbozoomer.jugcraft.logistics.ItemConnectable.Sided {
    public enum Kind {
        ARRAY("qio_drive_array"), DASHBOARD("qio_dashboard"), IMPORT("qio_importer"),
        EXPORT("qio_exporter"), SENSOR("qio_redstone_adapter");
        public final String id;
        Kind(String id) { this.id = id; }
    }

    public final Kind kind;
    private final VoxelShape[] shapes = new VoxelShape[6];

    QioBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(LIT, false).setValue(POWERED, false));
        int edge = kind == Kind.DASHBOARD ? 1 : 4;
        int end = 16 - edge;
        int h = kind == Kind.DASHBOARD ? 1 : kind == Kind.SENSOR ? 11 : 10;
        for (Direction side : Direction.values()) {
            shapes[side.ordinal()] = kind == Kind.ARRAY ? Shapes.block() : switch (side) {
                case UP -> box(edge, 0, edge, end, h, end);
                case DOWN -> box(edge, 16 - h, edge, end, 16, end);
                case NORTH -> box(edge, edge, 16 - h, end, end, 16);
                case SOUTH -> box(edge, edge, 0, end, end, h);
                case EAST -> box(0, edge, edge, h, end, end);
                case WEST -> box(16 - h, edge, edge, 16, end, end);
            };
        }
    }

    @Override public boolean connectsItemPipe(BlockState state, Direction face) {
        return kind == Kind.EXPORT && face == state.getValue(FACING).getOpposite();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWERED);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new QioEntity(pos, state); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, kind == Kind.ARRAY
                ? context.getHorizontalDirection().getOpposite() : context.getClickedFace());
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).ordinal()];
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof QioEntity node)
            node.assign(player);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof QioEntity node) || !node.assign(server)) {
            server.sendOverlayMessage(Component.literal("This QIO connection is private."));
            return InteractionResult.FAIL;
        }
        server.openMenu(node);
        return InteractionResult.SUCCESS;
    }

    @Override protected boolean isSignalSource(BlockState state) { return kind == Kind.SENSOR; }
    @Override protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return kind == Kind.SENSOR && state.getValue(POWERED) ? 15 : 0;
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this) && level instanceof ServerLevel server)
            server.scheduleTick(pos, this, 1 + Math.floorMod(pos.hashCode(), 10));
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof QioEntity node)) return;
        boolean online = node.update(level);
        if (level.getBlockEntity(pos) != node) return;
        var next = state.setValue(LIT, online).setValue(POWERED, online && node.emitting());
        if (state != next) level.setBlock(pos, next, kind == Kind.SENSOR ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, kind == Kind.DASHBOARD || kind == Kind.ARRAY ? 20 : 10);
    }
}
