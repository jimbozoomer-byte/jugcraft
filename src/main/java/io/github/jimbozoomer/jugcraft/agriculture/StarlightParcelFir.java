package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The five-block street display is anchored at the trunk. Only occupied canopy cells belong to it. */
public final class StarlightParcelFir extends MultiDecorationBlock {
    private static final int[][] CELLS = makeCells();
    private static final IntegerProperty PART = IntegerProperty.create("part", 0, CELLS.length-1);
    private static final Map<Direction,VoxelShape[]> SHAPES = makeShapes();

    public StarlightParcelFir(Properties properties) {
        super(properties);
    }

    private static int[][] makeCells() {
        var cells = new ArrayList<int[]>();
        cells.add(new int[] {0,0,0});
        for (int up=0; up<5; up++) {
            for (int away=-1; away<=1; away++) {
                for (int right=-1; right<=1; right++) {
                    if (right==0 && up==0 && away==0) continue;
                    if (up==3 && away!=0 && right!=0 || up==4 && (away!=0 || right!=0)) continue;
                    cells.add(new int[]{right,up,away});
                }
            }
        }
        return cells.toArray(int[][]::new);
    }

    private static Map<Direction,VoxelShape[]> makeShapes() {
        // shapesOf expects offsets from a corner; placement offsets are relative to the trunk.
        int[][] fromCorner = new int[CELLS.length][];
        for (int i=0; i<CELLS.length; i++) {
            int[] cell = CELLS[i];
            fromCorner[i] = new int[]{cell[0]+1,cell[1],cell[2]+1};
        }
        var boxes = new ArrayList<>(List.of(new double[]{3,0,3,45,.48,45},
                new double[]{21.7,.48,21.7,26.3,65,26.3}, new double[]{17.7,65,23.4,30.3,77.65,24.6}));
        // Wrapped boxes around the foot and the narrowing tiers of branches above them.
        for (double[] gift : new double[][]{{12,7,7,5,6},{20,6,5,5,4},{31,8,6,7,7},
                {38,13,6,5,4},{7,25,5,6,5},{10,35,7,5,4},{19,40,5,5,6},{31,39,7,6,5},{39,32,6,5,6}}) {
            boxes.add(new double[]{gift[0]-gift[2]/2,.48,gift[1]-gift[3]/2,
                    gift[0]+gift[2]/2,gift[4],gift[1]+gift[3]/2});
        }
        for (double[] tier : new double[][]{{8.3,17,20.5},{17,25,18.4},{25,33,16.2},
                {33,40,14.2},{40,47,11.8},{47,53,9.2},{53,58,7.1},{58,62,4.8},{62,66,2.8}}) {
            double r=tier[2], diagonal=r*.78;
            boxes.add(new double[]{24-diagonal,tier[0],24-diagonal,24+diagonal,tier[1],24+diagonal});
            boxes.add(new double[]{24-r,tier[0],24-r/2,24+r,tier[1],24+r/2});
            boxes.add(new double[]{24-r/2,tier[0],24-r,24+r/2,tier[1],24+r});
        }
        return shapesOf(fromCorner, boxes.toArray(double[][]::new));
    }

    @Override public int[][] cells() { return CELLS; }
    @Override public IntegerProperty partProperty() { return PART; }
    @Override public int across() { return 3; }
    @Override public int deep() { return 3; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING))[part(state)];
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return part(state)!=MASTER || level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (direction==Direction.DOWN && !state.canSurvive(level,pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state,level,ticks,pos,direction,neighborPos,neighbor,random);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var trunk = context.getClickedPos();
        if (!defaultBlockState().canSurvive(level,trunk)) return null;
        var facing = context.getHorizontalDirection().getOpposite();
        var state = defaultBlockState().setValue(FACING,facing);
        for (int i=0; i<CELLS.length; i++) {
            var pos = partPos(trunk,facing,i);
            if (!level.hasChunkAt(pos) || !level.isUnobstructed(state.setValue(PART,i),pos,CollisionContext.empty())
                    || context.getPlayer()!=null && !context.getPlayer().mayUseItemAt(pos,Direction.UP,context.getItemInHand()))
                return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }
}
