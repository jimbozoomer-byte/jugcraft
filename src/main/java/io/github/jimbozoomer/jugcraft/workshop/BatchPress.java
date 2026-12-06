package io.github.jimbozoomer.jugcraft.workshop;

import io.github.jimbozoomer.jugcraft.kinetic.KineticNetworks;
import io.github.jimbozoomer.jugcraft.machine.Footprint;
import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.*;
import org.jspecify.annotations.Nullable;

/** A single left-hand drive socket keeps the working face and rear loading aisle clear. */
public final class BatchPress extends WorkshopBlock {
    public static final int STATION=4;
    private static final MachineShell BODY=MachineShell.read("batch_metal_press");
    BatchPress(Properties properties) { super(properties,STATION); }

    public static boolean die(Item item) {
        return item==JugcraftWorkshop.ITEMS.get("plate_die") || item==JugcraftWorkshop.ITEMS.get("rod_die")
                || item==JugcraftWorkshop.ITEMS.get("beam_die");
    }

    @Override protected IntegerProperty partProperty() { return BODY.index(); }
    @Override public Footprint footprint() { return BODY.shape(); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        return BODY.collision(s.getValue(partProperty()),s.getValue(FACING),s.getValue(LIT));
    }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos p,BlockState s) {
        return s.getValue(partProperty())==0 ? new BatchPressEntity(p,s) : null;
    }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
        return l instanceof ServerLevel && s.getValue(partProperty())==0
                ? createTickerHelper(type,JugcraftWorkshop.PRESS_ENTITY,(world,pos,state,be)->be.tick((ServerLevel)world)) : null;
    }
    @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moved) {
        if(!old.is(this) && s.getValue(partProperty())==0)KineticNetworks.invalidate(l);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos p,boolean moved) {
        super.affectNeighborsAfterRemoval(s,l,p,moved);
        if(s.getValue(partProperty())==0 && !l.getBlockState(p).is(this))KineticNetworks.invalidate(l);
    }
}
