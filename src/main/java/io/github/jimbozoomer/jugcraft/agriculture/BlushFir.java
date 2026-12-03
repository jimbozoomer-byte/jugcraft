package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.ArrayList;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Trunk-centered trees. Part order matches tools/blush_firs.py and is persisted in the world. */
abstract class BlushFir extends MultiDecorationBlock {
    private record Layout(int width, int[][] cells, IntegerProperty part, Map<Direction,VoxelShape[]> shapes) {
        static Layout make(boolean grand, double[]... boxes) {
            int radius = grand ? 1 : 0;
            var offsets = new ArrayList<int[]>();
            offsets.add(new int[]{0,0,0});
            for (int y=0; y<(grand ? 6 : 3); y++) {
                for (int z=-radius; z<=radius; z++) for (int x=-radius; x<=radius; x++) {
                    if (y==0 && x==0 && z==0) continue;
                    if (y==3 && x*z!=0 || y>3 && (x!=0 || z!=0)) continue;
                    offsets.add(new int[]{x,y,z});
                }
            }
            int[][] corners = offsets.stream().map(o -> new int[]{o[0]+radius,o[1],o[2]+radius}).toArray(int[][]::new);
            return new Layout(2*radius+1, offsets.toArray(int[][]::new),
                    IntegerProperty.create("part",0,offsets.size()-1), shapesOf(corners,boxes));
        }
    }

    // Block creates the state definition inside its constructor, before instance fields are available.
    static final class Parlor extends BlushFir {
        private static final Layout PLAN = Layout.make(false,
                new double[]{1,0,1,15,6,15}, new double[]{0,6,0,16,23,16},
                new double[]{2,23,2,14,32,14}, new double[]{4,32,4,12,40,12},
                new double[]{2,39,6,14,48,10});
        Parlor(Properties p) { super(p); }
        @Override Layout layout() { return PLAN; }
    }

    static final class Grand extends BlushFir {
        private static final Layout PLAN = Layout.make(true,
                new double[]{4,0,4,44,1,44}, new double[]{17,1,17,31,13,31},
                new double[]{9,1,7,38,8,15}, new double[]{6,1,18,14,7,29}, new double[]{34,1,19,42,8,30},
                new double[]{7,10,7,41,30,41}, new double[]{3,11,14,45,30,34}, new double[]{14,11,3,34,30,45},
                new double[]{10,30,10,38,46,38}, new double[]{6,30,16,42,42,32}, new double[]{16,30,6,32,42,42},
                new double[]{16,46,12,32,61,36}, new double[]{12,46,16,36,61,32},
                new double[]{16,61,16,32,72,32}, new double[]{19,72,19,29,82,29},
                new double[]{16,81,22,32,96,26});
        Grand(Properties p) { super(p); }
        @Override Layout layout() { return PLAN; }
    }

    abstract Layout layout();

    BlushFir(Properties p) {
        super(p.pushReaction(PushReaction.IMMOVEABLE).lightLevel(s -> s.getValue(LIT) ? 10 : 0));
    }

    @Override public int[][] cells() { return layout().cells(); }
    @Override public IntegerProperty partProperty() { return layout().part(); }
    @Override public int across() { return layout().width(); }
    @Override public int deep() { return across(); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return layout().shapes().get(s.getValue(FACING))[part(s)];
    }

    @Override protected boolean canSurvive(BlockState s, LevelReader world, BlockPos pos) {
        return part(s)!=MASTER || world.getBlockState(pos.below()).isFaceSturdy(world,pos.below(),Direction.UP);
    }

    @Override protected BlockState updateShape(BlockState s, LevelReader world, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
        if (side==Direction.DOWN && !s.canSurvive(world,pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(s,world,ticks,pos,side,other,neighbor,random);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var world=ctx.getLevel();
        var root=ctx.getClickedPos();
        var facing=ctx.getHorizontalDirection().getOpposite();
        var state=defaultBlockState().setValue(FACING,facing);
        if (!state.canSurvive(world,root)) return null;
        for (int i=0; i<cells().length; i++) {
            var pos=partPos(root,facing,i);
            if (world.isOutsideBuildHeight(pos) || !world.hasChunkAt(pos)
                    || !world.isUnobstructed(state.setValue(partProperty(),i),pos,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !ctx.getPlayer().mayUseItemAt(pos,Direction.UP,ctx.getItemInHand())) return null;
        }
        return super.getStateForPlacement(ctx);
    }
}
