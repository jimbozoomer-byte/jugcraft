package io.github.jimbozoomer.jugcraft.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shared indexed footprint and rotated collision built from the same cells as the baked model. */
public record MachineShell(Footprint shape, IntegerProperty index, List<Cell> cells, List<Integer> indicators) {
    public record Cell(VoxelShape[] idle, VoxelShape[] working) {}

    public VoxelShape collision(int part,Direction facing,boolean active) {
        Cell cell=cells.get(part);
        int turn=switch(facing){case EAST->1;case SOUTH->2;case WEST->3;default->0;};
        return (active?cell.working:cell.idle)[turn];
    }

    public static MachineShell read(String name) {
        String path="/jugcraft/hearth/"+name+".json";
        try(var in=new InputStreamReader(Objects.requireNonNull(MachineShell.class.getResourceAsStream(path),path),StandardCharsets.UTF_8)){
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
            return new MachineShell(new Footprint(List.copyOf(points)),IntegerProperty.create("part",0,points.size()-1),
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
}
