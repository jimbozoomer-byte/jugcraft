package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.machine.Footprint;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public class SolarGeneratorBlock extends BaseEntityBlock implements EnergyConnectable {
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 10);
    static final IntegerProperty HEIGHT = IntegerProperty.create("part", 0, 4);
    static final Footprint TOWER = Footprint.tall(5);
    static final Footprint ARRAY = Footprint.of(Vec3i.ZERO, new Vec3i(0, 1, 0), new Vec3i(0, 2, 0),
            new Vec3i(-1, 2, 0), new Vec3i(1, 2, 0), new Vec3i(0, 2, -1), new Vec3i(0, 2, 1),
            new Vec3i(-1, 2, -1), new Vec3i(1, 2, -1), new Vec3i(-1, 2, 1), new Vec3i(1, 2, 1));
    private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape FOOT = Block.box(1, 0, 1, 15, 13, 15);
    private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape PANEL = Block.box(0, 13, 0, 16, 15, 16);
    private static final VoxelShape HUB = Block.box(0, 5, 0, 16, 16, 16);

    SolarGeneratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING);
    }

    static boolean wind(BlockState state) { return state.getBlock() instanceof Wind; }
    private static IntegerProperty index(BlockState state) { return wind(state) ? HEIGHT : PART; }
    public static int part(BlockState state) { return state.getValueOrElse(index(state), 0); }

    public static BlockPos base(BlockState state, BlockPos pos) {
        return part(state) == 0 ? pos : (wind(state) ? TOWER : ARRAY).masterPos(pos, state.getValue(HORIZONTAL_FACING), part(state));
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
        if (mirror == Mirror.NONE || wind(state) || part(state) < 3) return turned;
        Vec3i offset = ARRAY.offsets().get(part(state));
        return turned.setValue(PART, ARRAY.offsets().indexOf(new Vec3i(-offset.getX(), offset.getY(), offset.getZ())));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.hasProperty(PART)) return FLAT;
        return switch (part(state)) {
            case 0 -> FOOT;
            case 1 -> POST;
            case 2 -> HUB;
            default -> PANEL;
        };
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return part(state) == 0 ? new SolarGeneratorEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server) || part(state) != 0) return null;
        return createTickerHelper(type, wind(state) ? Juganism.windType : Juganism.solarType, (world, pos, block, panel) -> panel.tick(server, block));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(base(state, pos)) instanceof SolarGeneratorEntity panel)
            server.sendOverlayMessage(Component.literal(String.format(Locale.ROOT, "%s  +%d JE/t   %,d / %,d JE",
                    panel.status, panel.generation, panel.energy().getAmount(), panel.energy().getCapacity())));
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof Chargeable && !(stack.getItem() instanceof EnergyItems.Cube)) {
            BlockPos origin = base(state, pos);
            if (player instanceof ServerPlayer server && level.getBlockEntity(origin) instanceof SolarGeneratorEntity panel) {
                if (!Juganism.canModify(player, level, origin, hit.getDirection(), stack)) return InteractionResult.FAIL;
                EnergyItems.move(server, stack, panel.energy(), true);
                panel.setChanged();
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this) && part(state) == 0) EnergyNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (part(state) == 0) EnergyNetworks.invalidate(level);
    }

    static final class Advanced extends Raised {
        Advanced(Properties properties) { super(properties, ARRAY); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PART);
        }
    }

    static final class Wind extends Raised {
        private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 12, 16);
        private static final VoxelShape STEM = Block.box(4, 0, 4, 12, 16, 12);
        private static final VoxelShape HEAD = Block.box(4, 0, 0, 12, 12, 16);
        Wind(Properties properties) { super(properties, TOWER); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(HEIGHT);
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (part(state)) {
                case 0 -> BASE;
                case 4 -> state.getValue(HORIZONTAL_FACING).getAxis() == Direction.Axis.Z ? HEAD : EAST_WEST;
                default -> STEM;
            };
        }
        private static final VoxelShape EAST_WEST = Block.box(0, 0, 4, 16, 12, 12);
    }

    /** Only the foot has a ticker. Breaking a part dismantles its exact structure without extra drops. */
    abstract static class Raised extends SolarGeneratorBlock implements StructureGhost.Source {
        private final Footprint layout;

        Raised(Properties properties, Footprint layout) {
            super(properties);
            this.layout = layout;
            registerDefaultState(defaultBlockState().setValue(index(defaultBlockState()), 0));
        }

        private static boolean fits(BlockPlaceContext context, BlockPos pos) {
            var level = context.getLevel();
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos))
                return false;
            if (context.getPlayer() instanceof ServerPlayer user
                    && !Juganism.canModify(user, level, pos, Direction.UP, context.getItemInHand())) return false;
            return level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(context, pos, Direction.UP));
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            Direction facing = state.getValue(HORIZONTAL_FACING);
            for (int i = 1; i < layout.size(); i++)
                if (!fits(context, layout.partPos(context.getClickedPos(), facing, i))) return null;
            return state;
        }

        @Override public StructureGhost ghost(BlockPlaceContext context) {
            var state = super.getStateForPlacement(context);
            var cells = new ArrayList<StructureGhost.Cell>();
            var blocked = new ArrayList<BlockPos>();
            for (int i = 0; i < layout.size(); i++) {
                var pos = layout.partPos(context.getClickedPos(), state.getValue(HORIZONTAL_FACING), i);
                cells.add(new StructureGhost.Cell(pos, state.setValue(index(state), i)));
                if (i == 0 ? !context.canPlace() : !fits(context, pos)) blocked.add(pos);
            }
            return new StructureGhost(cells, blocked);
        }

        @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                                          ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (!(level instanceof ServerLevel)) return;
            for (int i = 1; i < layout.size(); i++)
                level.setBlock(layout.partPos(pos, state.getValue(HORIZONTAL_FACING), i), state.setValue(index(state), i), Block.UPDATE_ALL);
        }

        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            var origin = base(state, pos);
            var facing = state.getValue(HORIZONTAL_FACING);
            for (int i = 0; i < layout.size(); i++) {
                var other = layout.partPos(origin, facing, i);
                if (!pos.equals(other) && level.getBlockState(other) == state.setValue(index(state), i))
                    level.setBlock(other, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_ALL | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
            }
            EnergyNetworks.invalidate(level);
        }
    }
}
