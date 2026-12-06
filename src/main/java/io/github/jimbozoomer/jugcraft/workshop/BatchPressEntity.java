package io.github.jimbozoomer.jugcraft.workshop;

import io.github.jimbozoomer.jugcraft.kinetic.KineticConsumer;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;

/** At most one paid tick in the clutch. Several weak sources may add up to one stroke. */
public final class BatchPressEntity extends WorkshopBlockEntity implements KineticConsumer {
    public static final int COST=16;
    private int drive;
    public BatchPressEntity(BlockPos pos,BlockState state) { super(JugcraftWorkshop.PRESS_ENTITY,pos,state); }
    public Direction socket() { return getBlockState().getValue(WorkshopBlock.FACING).getClockWise(); }

    @Override public long acceptKinetic(Direction side,long offered) {
        if(!(level instanceof ServerLevel) || isRemoved() || side!=socket() || offered<=0 || drive>=COST
                || (!busy() && getItem(0).isEmpty()) || super.status()!=0)return 0;
        int accepted=(int)Math.min(COST-drive,offered);
        drive+=accepted;
        setChanged();
        return accepted;
    }

    @Override public int status() {
        int issue=super.status();
        if(issue==2)return 16;
        return issue!=0 ? issue : drive<COST ? 17 : 0;
    }
    @Override public int driveReading() { return drive; }
    @Override protected int displayedStatus() {
        int current=status();
        return current==17 && getBlockState().getValue(WorkshopBlock.LIT) ? 0 : current;
    }
    @Override public void tick(ServerLevel server) {
        if(!busy() && getItem(0).isEmpty() && !getBlockState().getValue(WorkshopBlock.LIT))return;
        super.tick(server);
    }
    @Override protected void paidStep(ServerLevel server,boolean finished) {
        drive-=COST;
        if(finished)server.playSound(null,worldPosition,SoundEvents.ANVIL_LAND,SoundSource.BLOCKS,.23F,.68F);
    }
    @Override public boolean canPlaceItem(int slot,ItemStack stack) {
        if(slot==TOOL)return !locked(slot) && !stack.isEmpty() && BatchPress.die(stack.getItem());
        return slot==0 && super.canPlaceItem(slot,stack);
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("clutch",drive);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        drive=Math.clamp(in.getIntOr("clutch",0),0,COST);
    }
}
