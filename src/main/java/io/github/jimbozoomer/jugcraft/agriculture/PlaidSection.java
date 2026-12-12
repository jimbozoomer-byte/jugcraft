package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** Each seat retains the direction the builder chose. A perpendicular row
 * starting in front folds the back around the outside of the bend. Always
 * derive joins from facing, so the order of placement cannot lock in an arm. */
final class PlaidSection extends FacingDecorationBlock implements Seat.Sittable {
    enum Join implements StringRepresentable {
        BOTH_ARMS(0),OPEN_LEFT(1),OPEN_RIGHT(2),MIDDLE(3),
        TURN_LEFT(4),TURN_LEFT_OPEN(6),TURN_RIGHT(8),TURN_RIGHT_OPEN(9);
        final int bits;
        Join(int bits){this.bits=bits;}
        @Override public String getSerializedName(){return Integer.toString(bits);}
        static Join of(int bits){
            return switch(bits){
                case 0->BOTH_ARMS;
                case 1->OPEN_LEFT;
                case 2->OPEN_RIGHT;
                case 3->MIDDLE;
                case 4->TURN_LEFT;
                case 6->TURN_LEFT_OPEN;
                case 8->TURN_RIGHT;
                case 9->TURN_RIGHT_OPEN;
                default->throw new IllegalArgumentException("Sectional join "+bits);
            };
        }
    }
    private static final EnumProperty<Join> JOIN=EnumProperty.create("join",Join.class);
    private final Map<Direction,VoxelShape[]> shapes=new EnumMap<>(Direction.class);
    PlaidSection(Properties p){
        super(p,bounds(0,0,0,16,8,16));
        registerDefaultState(defaultBlockState().setValue(JOIN,Join.BOTH_ARMS));
        for(Direction f:Direction.Plane.HORIZONTAL){
            VoxelShape[] choices=new VoxelShape[Join.values().length];
            for(Join j:Join.values()){
                var boxes=new ArrayList<double[]>();
                boxes.add(bounds(0,0,.5,16,8.25,15.5));
                boxes.add(bounds(0,8.25,12,16,16,16));
                if((j.bits&1)==0)boxes.add(bounds(13,8.25,.5,16,(j.bits&4)!=0?16:11.25,12));
                if((j.bits&2)==0)boxes.add(bounds(0,8.25,.5,3,(j.bits&8)!=0?16:11.25,12));
                choices[j.ordinal()]=LongDecorationBlock.shape(boxes.toArray(double[][]::new),f);
            }
            shapes.put(f,choices);
        }
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);b.add(JOIN);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){
        return shapes.get(s.getValue(FACING))[s.getValue(JOIN).ordinal()];
    }
    private Direction facing(BlockGetter l,BlockPos pos){
        var neighbor=l.getBlockState(pos);
        return neighbor.is(this)?neighbor.getValue(FACING):null;
    }
    private int bend(BlockGetter l,BlockPos pos,Direction f){
        Direction next=facing(l,pos.relative(f));
        if(next==null||next.getAxis()==f.getAxis())return 0;
        // A continuous straight row takes priority over an adjacent return.
        if(facing(l,pos.relative(next.getOpposite()))==f)return 0;
        return next==f.getClockWise()?8:4;
    }
    private boolean open(BlockGetter l,BlockPos pos,Direction f,Direction side){
        BlockPos at=pos.relative(side);
        Direction next=facing(l,at);
        return next==f || (next==side.getOpposite() && bend(l,at,next)!=0);
    }
    private BlockState join(BlockState s,BlockGetter l,BlockPos pos){
        Direction f=s.getValue(FACING);
        int bits=bend(l,pos,f);
        if(bits!=4 && open(l,pos,f,f.getClockWise()))bits|=1;
        if((bits&8)==0 && open(l,pos,f,f.getCounterClockWise()))bits|=2;
        return s.setValue(JOIN,Join.of(bits));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return join(super.getStateForPlacement(ctx),ctx.getLevel(),ctx.getClickedPos());
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
            Direction dir,BlockPos next,BlockState ns,RandomSource r){
        return dir.getAxis().isHorizontal()?join(s,l,pos):s;
    }
    @Override protected BlockState mirror(BlockState s,Mirror mirror){
        if(mirror==Mirror.NONE)return s;
        int bits=s.getValue(JOIN).bits;
        return super.mirror(s,mirror).setValue(JOIN,Join.of(((bits&5)<<1)|((bits&10)>>1)));
    }
    @Override public double seatHeight(BlockState s){return .5;}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
        return RoomPieces.sit(l,pos,p);
    }
}
