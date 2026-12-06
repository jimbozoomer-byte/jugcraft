package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Reclaimed metalwork and a parked winch crawler from the goblin freight yards. */
final class GoblinIronworks {
    private GoblinIronworks() {}

    static void register() {
        for (String name : new String[]{"kiln_red_corrugated_sheet", "aged_green_corrugated_sheet", "riveted_iron_plating"}) {
            registerBlock(name, Block::new, CreativeModeTabs.BUILDING_BLOCKS);
        }
        registerBlock("goblin_salvage_crawler", Crawler::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
        registerBlock("goblin_heavy_recovery_crawler", HeavyCrawler::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
        MissingCargoProps.register();
        ScrapwaterFittings.register();
    }

    private static void registerBlock(String name, Function<Properties, Block> create, ResourceKey<CreativeModeTab> tab) {
        registerBlock(name, Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5F, 6F), create, tab);
    }

    static void registerBlock(String name, Properties properties, Function<Properties, Block> create, ResourceKey<CreativeModeTab> tab) {
        var blockKey = ResourceKey.create(Registries.BLOCK, Jugcraft.id(name));
        var block = Registry.register(BuiltInRegistries.BLOCK, blockKey,
                create.apply(properties.setId(blockKey)));
        var itemKey = ResourceKey.create(Registries.ITEM, Jugcraft.id(name));
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(tab).register(out -> out.accept(item));
    }

    private abstract static class TrackedCrawler extends MultiDecorationBlock {
        TrackedCrawler(Properties properties) {
            super(properties.noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            if (mirror == Mirror.NONE) return state;
            // Each indexed row runs across the tracks. Reflection exchanges its outer columns.
            int part = part(state);
            int reflected = part + across() - 1 - 2 * cells()[part][0];
            return super.mirror(state, mirror).setValue(partProperty(), reflected);
        }
    }

    private static final class Crawler extends TrackedCrawler {
        private static final int[][] CELLS = box(2, 2, 3);
        private static final IntegerProperty PART = IntegerProperty.create("part", 0, CELLS.length - 1);
        private static final Map<Direction, VoxelShape[]> SHAPES = shapesOf(CELLS,
                new double[]{1, 0, 3, 7, 8, 46}, new double[]{25, 0, 3, 31, 8, 46},
                new double[]{3, 8, 3, 29, 15, 46}, new double[]{7, 15, 10, 25, 23, 28},
                new double[]{6, 22, 9, 26, 25, 29}, new double[]{6, 14, 29, 26, 18, 44},
                new double[]{6, 16, 30, 9, 29, 33}, new double[]{23, 16, 30, 26, 31, 33},
                new double[]{13, 7, 0, 19, 15, 5});

        Crawler(Properties properties) {
            super(properties.lightLevel(s -> s.getValue(LIT) && s.getValue(PART) < 2 ? 8 : 0));
        }

        @Override public int[][] cells() { return CELLS; }
        @Override public IntegerProperty partProperty() { return PART; }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING))[part(state)];
        }
    }

    private static final class HeavyCrawler extends TrackedCrawler {
        private static final int[][] CELLS = occupiedCells();
        private static final IntegerProperty PART = IntegerProperty.create("part", 0, CELLS.length - 1);
        private static final Map<Direction, VoxelShape[]> SHAPES = shapesOf(CELLS,
                new double[]{1.5, 0, 4, 10.6, 12.4, 61.3}, new double[]{37.4, 0, 4, 46.5, 12.4, 61.3},
                new double[]{4.5, 12.4, 6.2, 43.5, 18, 60.5}, new double[]{7.8, 17.4, 15, 40.2, 32, 38},
                new double[]{8.6, 31, 14.3, 39.4, 34, 38.7}, new double[]{10.5, 17.4, 38, 37.5, 25.6, 56.7},
                new double[]{9.2, 22.5, 39.5, 13.3, 39.5, 44.1}, new double[]{34.8, 22.5, 39.5, 39.5, 42.5, 44.1},
                new double[]{10.7, 17.4, 6.3, 37.5, 23.3, 14}, new double[]{19.5, 12.4, 1, 29, 19.3, 6.4});

        HeavyCrawler(Properties properties) {
            super(properties.lightLevel(s -> s.getValue(LIT) && (s.getValue(PART) == 3 || s.getValue(PART) == 5) ? 9 : 0));
        }

        private static int[][] occupiedCells() {
            // The cab and stacks alone reach the third layer; leave clear air over the nose and tail.
            int[][] cells = Arrays.copyOf(box(3, 2, 4), 30);
            int part = 24;
            for (int away = 1; away <= 2; away++) {
                for (int across = 0; across < 3; across++) cells[part++] = new int[] {across, 2, away};
            }
            return cells;
        }

        @Override public int[][] cells() { return CELLS; }
        @Override public IntegerProperty partProperty() { return PART; }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING))[part(state)];
        }
    }
}
