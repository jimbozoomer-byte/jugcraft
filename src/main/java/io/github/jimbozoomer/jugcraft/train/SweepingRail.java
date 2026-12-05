package io.github.jimbozoomer.jugcraft.train;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** One cell of a surveyed quarter circle. Vanilla sees the usual pair of rail exits.
 * Jugcraft follows the exact arc between grid crossings, in either direction. */
public final class SweepingRail extends BaseRailBlock {
    public static final IntegerProperty PIECE=IntegerProperty.create("piece",0,25);
    public static final EnumProperty<Direction> TURN=BlockStateProperties.HORIZONTAL_FACING;
    private static final EnumProperty<RailShape> SHAPE=BlockStateProperties.RAIL_SHAPE;
    private static final List<Piece> PIECES=makePieces();

    public SweepingRail(Properties p) {
        super(false,p);
        registerDefaultState(state(0,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(PIECE,TURN,SHAPE,WATERLOGGED);
    }
    @Override public Property<RailShape> getShapeProperty() { return SHAPE; }
    @Override protected ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s,boolean data) {
        return new ItemStack(Items.RAIL);
    }
    // The layout fixes both exits. Do not let an adjacent junction reshape the arc.
    @Override protected BlockState updateState(BlockState s,Level l,BlockPos p,boolean moved) { return s; }
    @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moved) {
        if(!l.isClientSide() && s!=fixed(s))l.scheduleTick(p,this,1);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random) {
        if(s!=fixed(s))l.setBlockAndUpdate(p,fixed(s));
    }
    private static BlockState fixed(BlockState s) {
        return s.setValue(SHAPE,shape(segment(s),s.getValue(TURN)));
    }
    private BlockState state(int index,Direction turn) {
        return fixed(stateDefinition.any().setValue(PIECE,index).setValue(TURN,turn).setValue(WATERLOGGED,false));
    }
    @Override protected BlockState rotate(BlockState s,Rotation rotation) {
        return fixed(s.setValue(TURN,rotation.rotate(s.getValue(TURN))));
    }
    @Override protected BlockState mirror(BlockState s,Mirror mirror) {
        if(mirror==Mirror.NONE)return s;
        var p=segment(s);
        int first=p.size==5?0:9;
        int opposite=first+(2*p.size-2)-(s.getValue(PIECE)-first);
        var entry=mirror.mirror(turn(p.from,s.getValue(TURN)));
        return fixed(s.setValue(PIECE,opposite).setValue(TURN,rotation(PIECES.get(opposite).to,entry)));
    }

    // NORTH denotes the unrotated model. It enters through the north face and leaves east.
    private static Direction turn(Direction d,Direction rot) {
        return switch(rot) {
            case EAST -> d.getClockWise();
            case SOUTH -> d.getOpposite();
            case WEST -> d.getCounterClockWise();
            default -> d;
        };
    }
    private static Direction rotation(Direction base,Direction target) {
        for(var r:Direction.Plane.HORIZONTAL)if(turn(base,r)==target)return r;
        throw new IllegalArgumentException("Horizontal direction required");
    }
    private static Vec3 rotate(double x,double z,Direction r) {
        return switch(r) {
            case EAST -> new Vec3(-z,0,x);
            case SOUTH -> new Vec3(-x,0,-z);
            case WEST -> new Vec3(z,0,-x);
            default -> new Vec3(x,0,z);
        };
    }
    private record Piece(int size,int x,int z,double start,double end,Direction from,Direction to) {
        double radius() { return size-.5; }
        double angle(double t) { return start+(end-start)*t; }
    }
    private static List<Piece> makePieces() {
        List<Piece> all=new ArrayList<>();
        for(int n:new int[]{5,9}) {
            double r=n-.5;
            List<Double> cuts=new ArrayList<>(List.of(0.,Math.PI/2));
            for(int i=1;i<n;i++) {
                cuts.add(Math.asin(i/r));
                cuts.add(Math.acos(i/r));
            }
            cuts.sort(Double::compare);
            Direction enter=Direction.NORTH;
            for(int i=1;i<cuts.size();i++) {
                double a=cuts.get(i-1),b=cuts.get(i),mid=(a+b)/2;
                int x=(int)(n-r*Math.cos(mid)),z=(int)(r*Math.sin(mid));
                Direction exit=Math.abs(n-r*Math.cos(b)-(x+1))<1e-7?Direction.EAST:Direction.SOUTH;
                all.add(new Piece(n,x,z,a,b,enter,exit));
                enter=exit.getOpposite();
            }
        }
        return List.copyOf(all);
    }
    private static Piece segment(BlockState s) { return PIECES.get(s.getValue(PIECE)); }
    private static RailShape shape(Piece p,Direction rot) {
        Direction a=turn(p.from,rot),b=turn(p.to,rot);
        if(a==b.getOpposite())return a.getAxis()==Direction.Axis.X?RailShape.EAST_WEST:RailShape.NORTH_SOUTH;
        if(a==Direction.NORTH||b==Direction.NORTH)return a==Direction.EAST||b==Direction.EAST?RailShape.NORTH_EAST:RailShape.NORTH_WEST;
        return a==Direction.EAST||b==Direction.EAST?RailShape.SOUTH_EAST:RailShape.SOUTH_WEST;
    }
    static double length(BlockState s) {
        var p=segment(s);
        return p.radius()*(p.end-p.start);
    }
    public static Vec3 sample(BlockState s,TrackPoint at,boolean heading) {
        var p=segment(s);
        var rot=s.getValue(TURN);
        boolean forward=turn(p.from,rot)==at.from();
        double a=p.angle(forward?at.t():1-at.t());
        if(heading)return rotate(Math.sin(a),Math.cos(a),rot).scale(forward?1:-1);
        return Vec3.atBottomCenterOf(at.rail()).add(0,TrackPoint.RAIL_TOP,0)
                .add(rotate(p.size-p.radius()*Math.cos(a)-p.x-.5,p.radius()*Math.sin(a)-p.z-.5,rot));
    }

    /** In travel order, including the two rail cells that meet the ordinary straight approaches. */
    public Map<BlockPos,BlockState> layout(BlockPos first,Direction forward,boolean right,boolean large) {
        int start=large?9:0,count=large?17:9;
        var rot=rotation(right?Direction.WEST:Direction.SOUTH,forward);
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        var origin=PIECES.get(right?start+count-1:start);
        for(int i=0;i<count;i++) {
            int index=start+(right?count-1-i:i);
            var p=PIECES.get(index);
            var offset=rotate(p.x-origin.x,p.z-origin.z,rot);
            plan.put(first.offset((int)offset.x,0,(int)offset.z),state(index,rot));
        }
        return plan;
    }
}
