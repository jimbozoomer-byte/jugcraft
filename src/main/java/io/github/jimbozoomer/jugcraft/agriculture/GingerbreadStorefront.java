package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** Year-round building pieces for a gingerbread shopfront. */
public final class GingerbreadStorefront {
    public static Block BISCUIT_PANEL;
    public static Block SWEET_WINDOW;

    private GingerbreadStorefront() {}

    public static void register() {
        CottageBuildingSet.register();
        BISCUIT_PANEL = piece("embossed_biscuit_panel", Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion(),
                BiscuitPanel::new);
        piece("piped_icing_corner", Properties.ofFullCopy(Blocks.CALCITE).noOcclusion(), IcingCorner::new);
        SWEET_WINDOW = piece("boiled_sweet_window", Properties.ofFullCopy(Blocks.GLASS).noOcclusion(),
                p -> new FacingDecorationBlock(p, new double[]{0, 0, 6, 16, 16, 10}));

        Block tiles = piece("chocolate_roof_tiles", Properties.ofFullCopy(Blocks.BRICKS), Block::new);
        piece("chocolate_roof_stairs", Properties.ofFullCopy(Blocks.BRICK_STAIRS),
                p -> new StairBlock(tiles.defaultBlockState(), p));
        piece("chocolate_roof_slab", Properties.ofFullCopy(Blocks.BRICK_SLAB), SlabBlock::new);
        piece("peppermint_door_handle", Properties.ofFullCopy(Blocks.STONE_BUTTON),
                p -> new ButtonBlock(BlockSetType.STONE, 20, p));
    }

    /** A centred window has the same physical plane when approached from either side. */
    public static Direction modelFacing(BlockState state) {
        Direction facing = state.getValue(FacingDecorationBlock.FACING);
        if (state.is(SWEET_WINDOW)) return facing.getAxis() == Direction.Axis.Z ? Direction.NORTH : Direction.EAST;
        return facing;
    }

    /** Local -X, +X, up and down in the north-facing artwork. No visual state is stored in the world. */
    public static int joinedEdges(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = modelFacing(state);
        return (joins(level, pos, state, facing, facing.getCounterClockWise()) ? 1 : 0)
                | (joins(level, pos, state, facing, facing.getClockWise()) ? 2 : 0)
                | (joins(level, pos, state, facing, Direction.UP) ? 4 : 0)
                | (joins(level, pos, state, facing, Direction.DOWN) ? 8 : 0);
    }

    private static boolean joins(BlockGetter level, BlockPos pos, BlockState state, Direction facing, Direction offset) {
        BlockState other = level.getBlockState(pos.relative(offset));
        return other.is(state.getBlock()) && modelFacing(other) == facing;
    }

    static Block piece(String name, Properties properties, Function<Properties, Block> factory) {
        var id = Jugcraft.id(name);
        var blockKey = ResourceKey.create(Registries.BLOCK, id);
        var block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(properties.setId(blockKey)));
        var itemKey = ResourceKey.create(Registries.ITEM, id);
        var itemProperties = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey, block instanceof DoorBlock
                ? new DoubleHighBlockItem(block, itemProperties) : new BlockItem(block, itemProperties));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(out -> out.accept(item));
        return block;
    }

    private static final class BiscuitPanel extends WallDecorationBlock {
        BiscuitPanel(Properties properties) {
            super(properties, 2, 0, 16);
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        }
    }

    /** Clicking a quadrant seats the piped column against that corner of the block space. */
    private static final class IcingCorner extends FacingDecorationBlock {
        IcingCorner(Properties properties) {
            super(properties, new double[]{0, 0, 0, 4, 16, 4});
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            if (mirror == Mirror.NONE) return state;
            // Each facing names the corner to its left. A reflection swaps left with right.
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)).getClockWise());
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var hit = context.getClickLocation();
            var pos = context.getClickedPos();
            boolean east = hit.x - pos.getX() >= 0.5;
            boolean south = hit.z - pos.getZ() >= 0.5;
            Direction facing = south ? (east ? Direction.SOUTH : Direction.WEST)
                                     : (east ? Direction.EAST : Direction.NORTH);
            return defaultBlockState().setValue(FACING, facing);
        }
    }
}

