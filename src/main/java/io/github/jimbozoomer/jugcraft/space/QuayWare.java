package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** Portable wares of the three arcades. Keep half-height baskets and suspended
 * reed shades selectable without blocking the rest of their cell. */
final class QuayWare extends Block {
    private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape JAR=Shapes.or(box(3,0,3,13,11,13),box(5,11,5,11,16,11),
            box(1,8,6,15,14,10));
    private static final VoxelShape BASKET=Shapes.or(box(1,0,2,15,7,14),box(3,7,4,13,10,12));
    private static final VoxelShape RUG=box(0,0,0,16,1,16);
    private static final VoxelShape SHADE=box(0,5,6,16,16,10);
    private static final VoxelShape SIDE_SHADE=box(6,5,0,10,16,16);
    static final Block PEN=block("reed_fence_gate",Properties.ofFullCopy(Blocks.OAK_FENCE_GATE),
            p->new FenceGateBlock(WoodType.OAK,p));
    static final Block BLUE=make("sea_amphora",JAR,SoundType.DECORATED_POT);
    static final Block RED=make("sun_amphora",JAR,SoundType.DECORATED_POT);
    static final Block FRUIT=make("helix_fig_basket",BASKET,SoundType.BAMBOO);
    static final Block MEAL=make("reed_grain_basket",BASKET,SoundType.BAMBOO);
    static final Block MAT=make("woven_delta_mat",RUG,SoundType.WOOL);
    static final Block BLIND=make("reed_sunshade",SHADE,SoundType.BAMBOO);
    private final VoxelShape shape;
    private QuayWare(Properties props,VoxelShape shape){
        super(props);
        this.shape=shape;
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    static void register(){}
    static Block make(String key,VoxelShape shape,SoundType sound){
        return block(key,Properties.of().strength(.5f).sound(sound).noOcclusion(),p->new QuayWare(p,shape));
    }
    static BlockState facing(Block b,Direction d){return b.defaultBlockState().setValue(FACE,d);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return facing(this,ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        return shape==SHADE && s.getValue(FACE).getAxis()==Direction.Axis.X ? SIDE_SHADE : shape;
    }
}
