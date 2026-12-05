package io.github.jimbozoomer.jugcraft.machine;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A larger casing for an existing processor. Same recipes, controller, menus and sided ports.
 * The part list and collision boxes come from the same solid as the baked artwork.
 * A static plan per subclass is available even while Block constructs its state definition. */
public abstract class BulkHearth extends LargeMachineBlock {
    public static final int RATE = 2;

    static final class Oven extends BulkHearth {
        private static final MachineShell PLAN = MachineShell.read("bulk_coke_oven");
        Oven(Properties props) { super(props, MachineKind.COKE_OVEN); }
        @Override MachineShell plan() { return PLAN; }
    }
    static final class Foundry extends BulkHearth {
        private static final MachineShell PLAN = MachineShell.read("bulk_steel_foundry");
        Foundry(Properties props) { super(props, MachineKind.STEEL_FOUNDRY); }
        @Override MachineShell plan() { return PLAN; }
    }

    private BulkHearth(Properties props, MachineKind kind) {
        super(props,kind);
    }

    abstract MachineShell plan();

    @Override protected IntegerProperty partProperty() {return plan().index();}
    @Override public Footprint footprint(BlockState state) {return plan().shape();}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        return plan().collision(part(state),state.getValue(FACING),state.getValue(LIT));
    }

    // Touch only cells whose model changes. Reconcile after a neighboring chunk becomes available
    // without keeping the branch loaded or creating a block entity for each window.
    void display(ServerLevel level,BlockPos origin,BlockState base,boolean active){
        Direction facing=base.getValue(FACING);
        for(int i:plan().indicators()){
            if(i==0)continue;
            var at=plan().shape().partPos(origin,facing,i);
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
