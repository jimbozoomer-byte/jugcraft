package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** Removable surface details. The crafted versions use the same drops and supports. */
final class GroveTrim extends Block {
    static final Block FRINGE = block("willow_fringe", sprig(), p -> new GroveTrim(p, Direction.UP));
    static final Block PETALS = block("fallen_pear_blossoms", sprig(), p -> new GroveTrim(p, Direction.DOWN));
    static final Block AMBER = block("amber_seam_basalt", BlockBehaviour.Properties.ofFullCopy(Spaceflight.ROCK)
            .lightLevel(s -> 5), Block::new);
    static void register() {}

    private static BlockBehaviour.Properties sprig() {
        return BlockBehaviour.Properties.of().instabreak().noCollision().noOcclusion().sound(SoundType.AZALEA_LEAVES);
    }

    private final Direction support;
    private GroveTrim(Properties properties, Direction support) {
        super(properties);
        this.support = support;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter w, BlockPos at, CollisionContext context) {
        return support == Direction.UP ? box(2,2,2,14,16,14) : box(0,0,0,16,1,16);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader w, BlockPos at) {
        var base = at.relative(support);
        var s = w.getBlockState(base);
        return (support == Direction.UP && s.is(BlockTags.LEAVES)) || s.isFaceSturdy(w,base,support.getOpposite());
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader w, ScheduledTickAccess ticks, BlockPos at,
            Direction side, BlockPos other, BlockState next, RandomSource random) {
        return side == support && !canSurvive(state,w,at) ? Blocks.AIR.defaultBlockState() : state;
    }
}
