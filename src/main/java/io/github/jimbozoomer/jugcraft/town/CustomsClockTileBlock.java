package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** One masonry tile of the two five-block enamel dials in the harbour customs house. */
final class CustomsClockTileBlock extends Block {
    private static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 24);

    private CustomsClockTileBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(TILE, 12));
    }

    static void register() {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id("customs_clock_tile"));
        Registry.register(BuiltInRegistries.BLOCK, key, new CustomsClockTileBlock(
                Properties.ofFullCopy(Blocks.TERRACOTTA).noLootTable().setId(key)));
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HorizontalDirectionalBlock.FACING, rotation.rotate(state.getValue(HorizontalDirectionalBlock.FACING)));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING, TILE);
    }
}
