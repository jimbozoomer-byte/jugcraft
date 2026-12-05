package io.github.jimbozoomer.jugcraft.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A larger casing for an existing processor. Same recipes, controller, menus and sided ports.
 * The part list and collision boxes come from the same solid as the baked artwork.
 * A static plan per subclass is available even while Block constructs its state definition. */
public abstract class BulkHearth extends LargeMachineBlock {
    public static final int RATE = 2;

    static final class Oven extends BulkHearth {
        private static final Plan PLAN = read("bulk_coke_oven");
        Oven(Properties props) { super(props, MachineKind.COKE_OVEN); }
        @Override Plan plan() { return PLAN; }
    }
    static final class Foundry extends BulkHearth {
        private static final Plan PLAN = read("bulk_steel_foundry");
        Foundry(Properties props) { super(props, MachineKind.STEEL_FOUNDRY); }
        @Override Plan plan() { return PLAN; }
    }

    private BulkHearth(Properties props, MachineKind kind) {
        super(props,kind);
    }

    private record Cell(VoxelShape[] idle, VoxelShape[] working) {}
    private record Plan(Footprint shape, IntegerProperty index, List<Cell> cells, List<Integer> indicators) {}
    abstract Plan plan();

    private static Plan read(String name) {
        String path="/jugcraft/hearth/"+name+".json";
        try(var in=new InputStreamReader(Objects.requireNonNull(BulkHearth.class.getResourceAsStream(path),path),StandardCharsets.UTF_8)){
            var points=new ArrayList<Vec3i>();
            var cells=new ArrayList<Cell>();
            var indicators=new ArrayList<Integer>();
            for(var element:JsonParser.parseReader(in).getAsJsonArray()){
                var c=element.getAsJsonObject();
                var p=c.getAsJsonArray("at");
                points.add(new Vec3i(p.get(0).getAsInt(),p.get(1).getAsInt(),p.get(2).getAsInt()));
                if(c.has("lit"))indicators.add(cells.size());
                var idle=shapes(c.getAsJsonArray("boxes"));
                cells.add(new Cell(idle,c.has("working")?shapes(c.getAsJsonArray("working")):idle));
            }
            if(!points.getFirst().equals(Vec3i.ZERO) || new HashSet<>(points).size()!=points.size())
                throw new IllegalArgumentException("Invalid hearth footprint "+path);
            return new Plan(new Footprint(List.copyOf(points)),IntegerProperty.create("part",0,points.size()-1),
                    List.copyOf(cells),List.copyOf(indicators));
        } catch(java.io.IOException e) {throw new IllegalStateException(path,e);}
    }
    private static VoxelShape[] shapes(JsonArray boxes) {
        var shapes=new VoxelShape[4];
        for(int turns=0;turns<4;turns++){
            VoxelShape shape=Shapes.empty();
            for(var element:boxes){
                var a=element.getAsJsonArray();
                int x=a.get(0).getAsInt(),y=a.get(1).getAsInt(),z=a.get(2).getAsInt();
                int X=a.get(3).getAsInt(),Y=a.get(4).getAsInt(),Z=a.get(5).getAsInt();
                for(int i=0;i<turns;i++){
                    int left=16-Z,right=16-z;
                    z=x;Z=X;x=left;X=right;
                }
                shape=Shapes.joinUnoptimized(shape,Block.box(x,y,z,X,Y,Z),BooleanOp.OR);
            }
            if(shape.isEmpty())throw new IllegalArgumentException("Empty hearth part");
            shapes[turns]=shape.optimize();
        }
        return shapes;
    }
    @Override protected IntegerProperty partProperty() {return plan().index;}
    @Override public Footprint footprint(BlockState state) {return plan().shape;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        Cell cell=plan().cells.get(part(state));
        int turn=switch(state.getValue(FACING)){case EAST->1;case SOUTH->2;case WEST->3;default->0;};
        return (state.getValue(LIT)?cell.working:cell.idle)[turn];
    }

    // Touch only cells whose model changes. Reconcile after a neighboring chunk becomes available
    // without keeping the branch loaded or creating a block entity for each window.
    void display(ServerLevel level,BlockPos origin,BlockState base,boolean active){
        Direction facing=base.getValue(FACING);
        for(int i:plan().indicators){
            if(i==0)continue;
            var at=plan().shape.partPos(origin,facing,i);
            if(!level.hasChunkAt(at))continue;
            var state=level.getBlockState(at);
            if(state.is(this) && part(state)==i && state.getValue(FACING)==facing && state.getValue(LIT)!=active)
                level.setBlock(at,state.setValue(LIT,active),Block.UPDATE_CLIENTS);
        }
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
        if(part(state)!=0 || !state.getValue(LIT))return;
        var front=state.getValue(FACING);
        var right=front.getCounterClockWise();
        double across=kind()==MachineKind.COKE_OVEN?1.5:1.875;
        double depth=kind()==MachineKind.COKE_OVEN?1.625:3.5;
        level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                pos.getX()+.5+right.getStepX()*across-front.getStepX()*depth, pos.getY()+6.05,
                pos.getZ()+.5+right.getStepZ()*across-front.getStepZ()*depth,0,.045,0);
    }

    // A removed dummy also receives a removal callback. Only the outermost callback
    // for this particular installation walks its footprint. Neighbour invalidation still runs.
    private static final ThreadLocal<Set<GlobalPos>> REMOVING=ThreadLocal.withInitial(HashSet::new);
    @Override protected void removeParts(BlockState state,ServerLevel level,BlockPos pos){
        var key=GlobalPos.of(level.dimension(),masterPos(pos,state));
        var pending=REMOVING.get();
        if(!pending.add(key))return;
        try {super.removeParts(state,level,pos);}
        finally {pending.remove(key);if(pending.isEmpty())REMOVING.remove();}
    }
}
