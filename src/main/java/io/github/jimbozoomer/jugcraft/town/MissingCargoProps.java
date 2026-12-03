package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.agriculture.LongDecorationBlock;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import io.github.jimbozoomer.jugcraft.tower.FurnitureBlock;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

final class MissingCargoProps {
    static final BooleanProperty CORRECTED = BooleanProperty.create("corrected");

    private MissingCargoProps() {}

    static void register() {
        var tab = CreativeModeTabs.FUNCTIONAL_BLOCKS;
        GoblinIronworks.registerBlock("salvage_tun", timber().pushReaction(PushReaction.IMMOVEABLE), SalvageTun::new, tab);
        GoblinIronworks.registerBlock("split_claim_hatch", timber(), ClaimHatch::new, tab);
        GoblinIronworks.registerBlock("green_seam_crate", timber().lightLevel(state -> 3),
                p -> new FacingDecorationBlock(p, new double[]{0.5,0,0.5,15.5,15,15.5}), tab);
        GoblinIronworks.registerBlock("rope_bound_pile_sleeve", timber(),
                p -> new FacingDecorationBlock(p, new double[]{0,0,0,16,16,16}), tab);
        GoblinIronworks.registerBlock("claim_tag_rail", timber(),
                p -> new MountedFitting(p, new double[]{0,4,12,16,14,16}), tab);
        GoblinIronworks.registerBlock("hanging_key_sign", timber(), p -> new MountedFitting(p,
                new double[]{6,4,14,10,16,16}, new double[]{6,14,0,10,16,16}, new double[]{7,2,1,9,13,13}), tab);
        GoblinIronworks.registerBlock("riveted_knee_brace", iron(), p -> new MountedFitting(p,
                new double[]{5,0,13,11,16,16}, new double[]{5,13,0,11,16,16},
                new double[]{6,8,3,10,14,9}, new double[]{6,3,8,10,10,14}), tab);
        GoblinIronworks.registerBlock("patch_pane_lantern", iron().lightLevel(state -> 13), PatchPaneLantern::new, tab);
    }

    private static Properties timber() {
        return Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion();
    }

    private static Properties iron() {
        return Properties.of().strength(2F, 4F).sound(SoundType.METAL).noOcclusion();
    }

    /** The slot between the lower door and shelf clears a dropped parcel in either direction. */
    private static final class ClaimHatch extends FurnitureBlock {
        ClaimHatch(Properties properties) {
            super(properties, new double[]{.1,10.7,4,15.9,12,14}, new double[]{2.4,.7,9,13.6,4.95,12.3},
                    new double[]{.35,.1,6,2.45,11.1,13.8}, new double[]{13.55,.1,6,15.65,11.1,13.8},
                    new double[]{2.45,4.95,9,4.5,10.7,12.3}, new double[]{11.5,4.95,9,13.55,10.7,12.3});
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
    }

    /** Two chocked cask ends and eight interlocking block cells, with one claim plate per complete cask. */
    private static final class SalvageTun extends MultiDecorationBlock {
        private static final int[][] CELLS = box(2, 2, 2);
        private static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);
        private static final Map<Direction, VoxelShape[]> SHAPES = shapesOf(CELLS,
                new double[]{3,0,4,9,6,28}, new double[]{23,0,4,29,6,28},
                new double[]{6,2,1,26,30,31}, new double[]{2,7,1,30,25,31},
                new double[]{0.5,11,2,31.5,21,30});

        SalvageTun(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(CORRECTED, false));
        }

        @Override public int[][] cells() { return CELLS; }
        @Override public IntegerProperty partProperty() { return PART; }
        @Override protected BooleanProperty lightProperty() { return CORRECTED; }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState placed = super.getStateForPlacement(context);
            return placed == null ? null : placed.setValue(CORRECTED, context.isSecondaryUseActive());
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return InteractionResult.PASS;
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING))[part(state)];
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            if (mirror == Mirror.NONE) return state;
            return super.mirror(state, mirror).setValue(PART, part(state) ^ 1);
        }
    }

    /** North-facing models attach at their +Z edge. Mounts check the actual face the builder clicked. */
    static class MountedFitting extends HorizontalDirectionalBlock {
        private final Map<Direction, VoxelShape> outlines = new EnumMap<>(Direction.class);

        MountedFitting(Properties properties, double[]... boxes) {
            super(properties);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                outlines.put(facing, LongDecorationBlock.shape(boxes, facing));
            }
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        protected Direction supportDirection(BlockState state) {
            return state.getValue(FACING).getOpposite();
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            Direction face = context.getClickedFace();
            if (!face.getAxis().isHorizontal()) return null;
            BlockState placed = defaultBlockState().setValue(FACING, face);
            return placed.canSurvive(context.getLevel(), context.getClickedPos()) ? placed : null;
        }

        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            Direction towards = supportDirection(state);
            BlockPos support = pos.relative(towards);
            return level.getBlockState(support).isFaceSturdy(level, support, towards.getOpposite());
        }

        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                Direction side, BlockPos neighbor, BlockState neighborState, RandomSource random) {
            if (side == supportDirection(state) && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
            return super.updateShape(state, level, ticks, pos, side, neighbor, neighborState, random);
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return outlines.get(state.getValue(FACING));
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }
    }

    private static final class PatchPaneLantern extends MountedFitting {
        private static final BooleanProperty HANGING = BlockStateProperties.HANGING;
        private static final VoxelShape CAGE = Block.box(4, 1, 4, 12, 16, 12);

        PatchPaneLantern(Properties properties) {
            super(properties, new double[]{4,1,4,12,16,12}, new double[]{6,13,9,10,16,16});
            registerDefaultState(defaultBlockState().setValue(HANGING, false));
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            if (context.getClickedFace() != Direction.DOWN) return super.getStateForPlacement(context);
            BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(HANGING, true);
            return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
        }

        @Override protected Direction supportDirection(BlockState state) {
            return state.getValue(HANGING) ? Direction.UP : super.supportDirection(state);
        }

        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return state.getValue(HANGING) ? Block.canSupportCenter(level, pos.above(), Direction.DOWN)
                    : super.canSurvive(state, level, pos);
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(HANGING) ? CAGE : super.getShape(state, level, pos, context);
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(HANGING);
        }
    }
}
