package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import static io.github.jimbozoomer.jugcraft.agriculture.GingerbreadStorefront.piece;

/** Woodwork, tile and glass for the Christmas cottage. All pieces are available year round. */
final class CottageBuildingSet {
    private CottageBuildingSet() {}

    static void register() {
        for (String id : new String[]{"blush_beadboard", "winter_rose_wallpaper", "ivory_wainscot", "bow_parquet"}) {
            piece("cottage_" + id, Properties.ofFullCopy(Blocks.CHERRY_PLANKS), Block::new);
        }
        piece("cottage_ribbon_frieze", Properties.ofFullCopy(Blocks.CALCITE), Block::new);
        piece("cottage_checkerboard_tile", Properties.ofFullCopy(Blocks.TERRACOTTA), Block::new);
        piece("cottage_pearl_mosaic", Properties.ofFullCopy(Blocks.CALCITE), Block::new);
        Block shingle = piece("cottage_cranberry_shingles", Properties.ofFullCopy(Blocks.BRICKS), Block::new);
        piece("cottage_cranberry_stairs", Properties.ofFullCopy(Blocks.BRICK_STAIRS),
                p -> new StairBlock(shingle.defaultBlockState(), p));
        piece("cottage_cranberry_slab", Properties.ofFullCopy(Blocks.BRICK_SLAB), SlabBlock::new);
        piece("cottage_lace_fascia", Properties.ofFullCopy(Blocks.CHERRY_PLANKS).noOcclusion(), Fascia::new);
        piece("cottage_fluted_column", Properties.ofFullCopy(Blocks.STRIPPED_BIRCH_LOG).noOcclusion(), Column::new);
        piece("cottage_bow_railing", Properties.ofFullCopy(Blocks.IRON_BARS).noOcclusion(), FenceBlock::new);
        piece("cottage_rose_casement", Properties.ofFullCopy(Blocks.GLASS).noOcclusion(), TransparentBlock::new);
        piece("cottage_ribbon_door", Properties.ofFullCopy(Blocks.CHERRY_DOOR),
                p -> new DoorBlock(BlockSetType.CHERRY, p));
    }

    private static final class Fascia extends WallDecorationBlock {
        private static final VoxelShape NORTH = Block.box(0, 10, 13, 16, 16, 16);
        private static final VoxelShape SOUTH = Block.box(0, 10, 0, 16, 16, 3);
        private static final VoxelShape EAST = Block.box(0, 10, 0, 3, 16, 16);
        private static final VoxelShape WEST = Block.box(13, 10, 0, 16, 16, 16);

        Fascia(Properties properties) {
            super(properties, 3, 0, 16);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(FACING)) {
                case SOUTH -> SOUTH;
                case EAST -> EAST;
                case WEST -> WEST;
                default -> NORTH;
            };
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        }
    }

    private static final class Column extends RotatedPillarBlock {
        private static final VoxelShape VERTICAL = Block.box(3, 0, 3, 13, 16, 13);
        private static final VoxelShape EAST_WEST = Block.box(0, 3, 3, 16, 13, 13);
        private static final VoxelShape NORTH_SOUTH = Block.box(3, 3, 0, 13, 13, 16);

        Column(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(AXIS)) {
                case X -> EAST_WEST;
                case Z -> NORTH_SOUTH;
                case Y -> VERTICAL;
            };
        }
    }
}
