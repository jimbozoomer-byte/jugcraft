package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Builder versions of the fittings used along the Scrapwater freight route. */
final class ScrapwaterFittings {
    private ScrapwaterFittings() {}

    static void register() {
        var building = CreativeModeTabs.BUILDING_BLOCKS;
        var furniture = CreativeModeTabs.FUNCTIONAL_BLOCKS;
        GoblinIronworks.registerBlock("salt_worn_hull_boards", Properties.ofFullCopy(Blocks.SPRUCE_PLANKS), Block::new, building);
        GoblinIronworks.registerBlock("salt_worn_hull_slab", Properties.ofFullCopy(Blocks.SPRUCE_SLAB), SlabBlock::new, building);
        GoblinIronworks.registerBlock("salt_worn_hull_stairs", Properties.ofFullCopy(Blocks.SPRUCE_STAIRS),
                p -> new StairBlock(Blocks.SPRUCE_PLANKS.defaultBlockState(), p), building);

        GoblinIronworks.registerBlock("scrap_flashing", rigid(Blocks.IRON_BLOCK),
                p -> new MissingCargoProps.MountedFitting(p, new double[]{0,0,14.6,16,7,16},new double[]{0,0,2.75,16,1.6,15.6}), furniture);
        wall("spliced_sailcloth_awning", Blocks.WOOL.white(), 0,6,0,16,16,16);
        GoblinIronworks.registerBlock("crooked_amber_sash", wood().lightLevel(s -> 9),
                p -> new MissingCargoProps.MountedFitting(p, new double[]{0,0,11,16,16,16}), furniture);
        hang("fishing_float_curtain", Blocks.WOOL.white(), true, 0,2,6,16,16,10);
        wall("forwarding_box", Blocks.SPRUCE_PLANKS, 1.5,2,7,14.5,15,16);
        for (String id : new String[]{"hanging_bottle_sign","hanging_wrench_sign","hanging_spool_sign"}) {
            GoblinIronworks.registerBlock(id, wood(), p -> new MissingCargoProps.MountedFitting(p,
                    new double[]{6,4,14,10,16,16}, new double[]{6,14,0,10,16,16}, new double[]{7,2,1,9,13,13}), furniture);
        }
        for (String id : new String[]{"freight_stencil_plate","freight_stencil_plate_fish","freight_stencil_plate_cog"}) {
            wall(id, Blocks.IRON_BLOCK, 2.25,3,15,13.75,13,16);
        }
        floor("open_ballast_bin", Blocks.SPRUCE_PLANKS, .5,0,.5,15.5,8.25,15.5);
        floor("tied_provision_sacks", Blocks.WOOL.white(), .5,0,1,15.5,11.75,15.5);
        floor("fish_lot_tray", Blocks.SPRUCE_PLANKS, 0,0,.5,16,4,15.5);

        GoblinIronworks.registerBlock("spliced_fluke_anchor", rigid(Blocks.IRON_BLOCK), Anchor::new, furniture);
        hang("snatch_block_hook", Blocks.IRON_BLOCK, false, 4,0,5,12,16,11);
        floor("hawser_coil", Blocks.WOOL.white(), 1,0,1,15.5,3.25,15.5);
        floor("rivet_bucking_bench", Blocks.IRON_BLOCK, 0,0,2,16,14,14);
        floor("crawler_tread_rack", Blocks.IRON_BLOCK, 0,0,2,16,15,14);
        wall("bilge_pump_outlet", Blocks.COPPER_BLOCK.weathering().unaffected(), 4,1,5,12,15,16);
        floor("hull_rib_bar_front", Blocks.SPRUCE_PLANKS, 0,0,1,16,12,14);
        floor("header_keg", Blocks.SPRUCE_PLANKS, 1.75,0,0,14.25,12.5,12.75);
        wall("bottle_pigeonholes", Blocks.SPRUCE_PLANKS, 0,1,8,16,16,16);
        floor("mess_table", Blocks.SPRUCE_PLANKS, 0,0,0,16,13,16);
        GoblinIronworks.registerBlock("rag_hammock", rigid(Blocks.WOOL.white()), Hammock::new, furniture);
        GoblinIronworks.registerBlock("sailcloth_privacy_screen", rigid(Blocks.WOOL.white()), PrivacyScreen::new, furniture);
        floor("weighted_chart_table", Blocks.SPRUCE_PLANKS, .25,0,1.5,15.75,12.5,14.5);
        floor("swivel_spyglass", Blocks.COPPER_BLOCK.weathering().unaffected(), 2,0,1,14,16,15);
        wall("tide_staff", Blocks.SPRUCE_PLANKS, 5,0,13,11,16,16);
        floor("sounding_ledger", Blocks.SPRUCE_PLANKS, 1,0,3,15.25,10.5,14);
        floor("parrot_perch", Blocks.SPRUCE_PLANKS, 2,0,4.5,14.75,14.25,12);
        hang("rag_signal_pennants", Blocks.WOOL.white(), true, 0,4,6,16,16,10);
    }

    private static Properties wood() { return Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion(); }
    private static Properties rigid(Block material) { return Properties.ofFullCopy(material).noOcclusion().pushReaction(PushReaction.IMMOVEABLE); }

    private static void floor(String id, Block material, double... bounds) {
        GoblinIronworks.registerBlock(id, Properties.ofFullCopy(material).noOcclusion(),
                p -> new FacingDecorationBlock(p,bounds), CreativeModeTabs.FUNCTIONAL_BLOCKS);
    }

    private static void wall(String id, Block material, double... bounds) {
        GoblinIronworks.registerBlock(id, Properties.ofFullCopy(material).noOcclusion(),
                p -> new MissingCargoProps.MountedFitting(p,bounds), CreativeModeTabs.FUNCTIONAL_BLOCKS);
    }

    private static void hang(String id, Block material, boolean passable, double... bounds) {
        var properties = Properties.ofFullCopy(material).noOcclusion();
        if (passable) properties.noCollision();
        GoblinIronworks.registerBlock(id, properties, p -> new CeilingFitting(p,bounds), CreativeModeTabs.FUNCTIONAL_BLOCKS);
    }

    private static final class CeilingFitting extends MissingCargoProps.MountedFitting {
        CeilingFitting(Properties p, double[] bounds) { super(p,bounds); }
        @Override protected Direction supportDirection(BlockState state) { return Direction.UP; }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return Block.canSupportCenter(level,pos.above(),Direction.DOWN);
        }
        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            if (context.getClickedFace() != Direction.DOWN) return null;
            var state = defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
            return state.canSurvive(context.getLevel(),context.getClickedPos()) ? state : null;
        }
    }

    /** Shared placement, claim protection and single-drop removal come from MultiDecorationBlock. */
    private abstract static class Fixture extends MultiDecorationBlock {
        private final Map<Direction,VoxelShape[]> shapes;
        Fixture(Properties p, double[]... boxes) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(LIT,false));
            shapes = shapesOf(cells(),boxes);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return InteractionResult.PASS;
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shapes.get(state.getValue(FACING))[part(state)];
        }
        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            if (mirror == Mirror.NONE || across() == 1) return super.mirror(state,mirror);
            return super.mirror(state,mirror).setValue(partProperty(),part(state) ^ 1);
        }
    }

    private static final IntegerProperty PAIR = IntegerProperty.create("part",0,1);
    private static final class Anchor extends Fixture {
        private static final int[][] CELLS = box(2,3,1);
        private static final IntegerProperty PART = IntegerProperty.create("part",0,5);
        Anchor(Properties p) { super(p,new double[]{.5,0,7.5,3.5,45,11},new double[]{28.5,0,7.5,31.5,45,11},
                new double[]{.5,43,7,31.5,46.6,11},new double[]{12,2.5,4,20,44,8},
                new double[]{4,5,4,28.5,15,9},new double[]{5,25,4,27,28,9}); }
        @Override public int[][] cells() { return CELLS; }
        @Override public IntegerProperty partProperty() { return PART; }
    }
    private static final class Hammock extends Fixture {
        private static final int[][] CELLS = box(2,1,1);
        Hammock(Properties p) { super(p,new double[]{1,0,5,4,16,11},new double[]{28,0,5,31,16,11},new double[]{4,3,3,28,9,13}); }
        @Override public int[][] cells() { return CELLS; }
        @Override public IntegerProperty partProperty() { return PAIR; }
    }
    private static final class PrivacyScreen extends Fixture {
        private static final int[][] CELLS = box(1,2,1);
        PrivacyScreen(Properties p) { super(p,new double[]{1,0,4,15,2,12},new double[]{1,1,6,15,31,10}); }
        @Override public int[][] cells() { return CELLS; }
        @Override public IntegerProperty partProperty() { return PAIR; }
    }
}
