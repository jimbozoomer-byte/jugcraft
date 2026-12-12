package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;

/** Physical one-batch dairy. Ingredients stay real inventory until the final
 * exchange. Vanilla drops the live container once on removal. No parallel loot
 * for the display, and no ticking block entities in an idle row of racks. */
public final class Creamery extends BlockEntity implements WorldlyContainer {
    enum Kind { VAT,PRESS,RACK,CLOTH }
    enum Batch {
        NONE(0,null),DRAIN(45,BUNDLE),PRESS(25,FRESH),SWISS(90,SWISS_WHEEL),BLUE(150,BLUE_WHEEL),GOLD(120,AGED),
        HANG(60,CLOUD);
        final int seconds;
        final Block product;
        Batch(int seconds,Block product){this.seconds=seconds;this.product=product;}
        String key(){return name().toLowerCase(java.util.Locale.ROOT);}
    }
    static final IntegerProperty VIEW=IntegerProperty.create("batch",0,9);
    static final int INPUT=0,STARTER=1,OUT=2,CAN=3,EXTRA=4;
    private static final int[] FEED={INPUT,STARTER},TAKE={OUT,CAN,EXTRA};
    private final NonNullList<ItemStack> slots=NonNullList.withSize(5,ItemStack.EMPTY);
    private Batch batch=Batch.NONE;
    private int seconds;
    Creamery(BlockPos pos,BlockState state){super(TYPE,pos,state);}
    private Kind kind(){return ((StationBlock)getBlockState().getBlock()).kind;}
    int remaining(){return Math.max(0,batch.seconds-seconds);}
    Batch batch(){return batch;}
    private boolean outputs(){return !slots.get(OUT).isEmpty() || !slots.get(CAN).isEmpty() || !slots.get(EXTRA).isEmpty();}
    private boolean loaded(){
        return !outputs() && switch(kind()){
            case VAT->slots.get(INPUT).is(MILK.asItem()) && slots.get(STARTER).is(CULTURE.asItem());
            case PRESS,CLOTH->slots.get(INPUT).is(BUNDLE.asItem());
            case RACK->slots.get(INPUT).is(FRESH.asItem());
        };
    }
    static Batch climate(ServerLevel w,BlockPos at){
        if(lamp(w,at))return Batch.GOLD;
        // Read the shelf opening, not the opaque work block. A cellar roof is
        // required so an outdoor shelf never changes recipes at sundown.
        var face=w.getBlockState(at).getValue(StationFittings.FACE);
        var front=at.relative(face);
        return !w.canSeeSky(front) && w.getRawBrightness(front,0)<=7 ? Batch.BLUE : Batch.SWISS;
    }
    private Batch next(ServerLevel w){
        return switch(kind()){
            case VAT->Batch.DRAIN;
            case PRESS->Batch.PRESS;
            case CLOTH->Batch.HANG;
            case RACK->climate(w,getBlockPos());
        };
    }
    private int appearance(){
        if(kind()==Kind.VAT){
            if(outputs())return 5;
            if(batch!=Batch.NONE)return seconds>=batch.seconds/2 ? 4 : 3;
            return slots.get(INPUT).isEmpty() ? slots.get(STARTER).isEmpty() ? 0 : 1 : 2;
        }
        if(kind()==Kind.PRESS || kind()==Kind.CLOTH)return outputs() ? 3 : batch==Batch.NONE ? 0 : seconds>=batch.seconds/2 ? 2 : 1;
        if(outputs()){
            var s=slots.get(OUT);
            return s.is(BLUE_WHEEL.asItem()) ? 6 : s.is(AGED.asItem()) ? 9 : 3;
        }
        if(batch==Batch.NONE)return 0;
        int base=batch==Batch.BLUE ? 4 : batch==Batch.GOLD ? 7 : 1;
        return base+(seconds>=batch.seconds/2 ? 1 : 0);
    }
    private void refresh(ServerLevel w){
        var at=getBlockPos();
        BlockState old=w.getBlockState(at);
        if(isRemoved() || !(old.getBlock() instanceof StationBlock))return;
        if(!loaded()){batch=Batch.NONE;seconds=0;}
        else if(batch==Batch.NONE){batch=next(w);seconds=0;}
        int view=appearance();
        if(old.getValue(VIEW)!=view)w.setBlock(at,old.setValue(VIEW,view),Block.UPDATE_CLIENTS);
        if(batch!=Batch.NONE)w.scheduleTick(at,old.getBlock(),20);
    }
    // Scheduled once per working second. Inputs and the selected climate are
    // checked again at completion. A failed check cannot spend the ingredients.
    void advance(ServerLevel w){
        if(isRemoved())return;
        if(!loaded() || batch==Batch.NONE){setChanged();return;}
        if(batch!=next(w)){
            // The cellar is too bright or the lamp was moved. Recheck without
            // dirtying the chunk or sending comparator updates while paused.
            w.scheduleTick(getBlockPos(),getBlockState().getBlock(),20);
            return;
        }
        if(++seconds>=batch.seconds){
            slots.get(INPUT).shrink(1);
            slots.set(OUT,new ItemStack(batch.product));
            if(batch==Batch.DRAIN){
                slots.set(CAN,new ItemStack(TIN));
                slots.set(EXTRA,new ItemStack(CULTURE));
            }
            w.playSound(null,getBlockPos(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.6f,1.2f);
            setChanged();
            return;
        }
        w.getChunkAt(getBlockPos()).markUnsaved();
        if(seconds==batch.seconds/2)refresh(w);
        else w.scheduleTick(getBlockPos(),getBlockState().getBlock(),20);
    }
    private void describe(ServerPlayer p){
        if(outputs()){
            for(int slot:TAKE)if(!slots.get(slot).isEmpty()){hint(p,"ready",slots.get(slot).getHoverName());return;}
        }
        if(batch!=Batch.NONE){
            var name=batch.product.getName();
            if(next(p.level())!=batch)hint(p,"paused_"+batch.key(),name,remaining());
            else hint(p,"working",name,remaining());
        } else if(kind()==Kind.VAT)hint(p,!slots.get(INPUT).isEmpty() ? "need_culture" :
            !slots.get(STARTER).isEmpty() ? "need_milk" : "vat");
        else if(kind()==Kind.RACK)hint(p,"rack",next(p.level()).product.getName());
        else hint(p,kind()==Kind.CLOTH ? "cloth" : "press");
    }
    boolean insert(ServerPlayer p,ItemStack held){
        if(!Authority.mayChange(p.level(),p,getBlockPos()))return false;
        for(int slot:FEED)if(canPlaceItem(slot,held)){
            setItem(slot,held.copyWithCount(1));
            held.consume(1,p);
            describe(p);return true;
        }
        describe(p);return false;
    }
    void touch(ServerPlayer p){
        if(!Authority.mayChange(p.level(),p,getBlockPos()))return;
        // Plain use reads progress or takes one finished item. Sneaking pulls
        // back a pending ingredient, including the reusable vat starter.
        if(outputs()){
            for(int slot:TAKE)if(!slots.get(slot).isEmpty()){give(p,removeItem(slot,1));return;}
        } else if(p.isSecondaryUseActive()){
            for(int slot:FEED)if(!slots.get(slot).isEmpty()){give(p,removeItem(slot,1));return;}
        }
        describe(p);
    }

    @Override public int getContainerSize(){return slots.size();}
    @Override public int getMaxStackSize(){return 1;}
    @Override public boolean isEmpty(){return slots.stream().allMatch(ItemStack::isEmpty);}
    @Override public ItemStack getItem(int slot){return slots.get(slot);}
    @Override public boolean stillValid(Player p){return Container.stillValidBlockEntity(this,p);}
    @Override public int[] getSlotsForFace(Direction face){return face==Direction.DOWN ? TAKE : FEED;}
    @Override public boolean canPlaceItem(int slot,ItemStack stack){
        if(stack.isEmpty() || slot<INPUT || slot>STARTER || !slots.get(slot).isEmpty() || outputs())return false;
        if(slot==STARTER)return kind()==Kind.VAT && stack.is(CULTURE.asItem());
        return stack.is((switch(kind()){case VAT->MILK;case PRESS,CLOTH->BUNDLE;case RACK->FRESH;}).asItem());
    }
    // Lithium adds LithiumTransferConditionInventory to Container at runtime.
    // Ask its hopper to test the single can it will move, even from a stack.
    // Keep this method free of optional class references for vanilla hoppers.
    public boolean lithium$itemInsertionTestRequiresStackSize1(){return true;}
    @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,@Nullable Direction face){
        // Vanilla can offer an entire dropped stack to an empty slot and
        // bypass getMaxStackSize. Decline that offer intact. Hoppers push singles.
        return face!=Direction.DOWN && stack.getCount()==1 && canPlaceItem(slot,stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,Direction face){
        return (face==null || face==Direction.DOWN) && slot>=OUT;
    }
    @Override public boolean canTakeItem(Container other,int slot,ItemStack stack){return slot>=OUT;}
    @Override public void setItem(int slot,ItemStack stack){
        slots.set(slot,stack);setChanged();
    }
    @Override public ItemStack removeItem(int slot,int amount){
        var taken=ContainerHelper.removeItem(slots,slot,amount);
        if(!taken.isEmpty())setChanged();
        return taken;
    }
    @Override public ItemStack removeItemNoUpdate(int slot){return ContainerHelper.takeItem(slots,slot);}
    @Override public void clearContent(){slots.clear();setChanged();}
    @Override public void setChanged(){
        if(level instanceof ServerLevel w && !isRemoved())refresh(w);
        super.setChanged();
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out,slots);
        out.putString("Recipe",batch.name());out.putInt("Worked",seconds);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        slots.clear();ContainerHelper.loadAllItems(in,slots);
        try{batch=Batch.valueOf(in.getStringOr("Recipe","NONE"));}
        catch(IllegalArgumentException ignored){batch=Batch.NONE;}
        seconds=Math.clamp(in.getIntOr("Worked",0),0,Math.max(0,batch.seconds-1));
    }

    // The cloth uses the same saved input, cancellation and single output
    // as the press. Losing its beam drops the current contents exactly once.
    static final class HangingCloth extends StationBlock {
        private static final VoxelShape LOOSE=box(2,1,6,14,16,10);
        private static final VoxelShape SIDE=Shapes.rotateHorizontal(LOOSE).get(Direction.EAST);
        private static final VoxelShape BAG=Shapes.or(box(3,1,3,13,10,13),box(6,10,6,10,16,10));
        HangingCloth(Properties p){super(p,Kind.CLOTH);}
        static VoxelShape outline(int view,boolean east){return view==0 ? (east ? SIDE : LOOSE) : BAG;}
        @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos at){
            return Block.canSupportCenter(w,at.above(),Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos at,
                Direction dir,BlockPos other,BlockState neighbor,RandomSource random){
            return dir==Direction.UP && !canSurvive(s,w,at) ? Blocks.AIR.defaultBlockState() : s;
        }
    }

    static class StationBlock extends StationFittings.Facing implements EntityBlock {
        private static final VoxelShape VAT_SHAPE=Shapes.or(box(0,0,0,16,3,16),box(1,3,1,15,15,15));
        private static final VoxelShape PRESS_SHAPE=Shapes.or(box(0,0,0,16,4,16),box(1,4,3,15,16,13));
        private static final VoxelShape RACK_SHAPE=Shapes.or(box(0,0,0,16,3,16),box(0,3,1,16,16,15));
        private final Kind kind;
        StationBlock(Properties p,Kind k){super(p);kind=k;registerDefaultState(defaultBlockState().setValue(VIEW,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(VIEW);
        }
        @Override public Creamery newBlockEntity(BlockPos at,BlockState s){return new Creamery(at,s);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            boolean east=s.getValue(StationFittings.FACE).getAxis()==Direction.Axis.X;
            return switch(kind){
                case CLOTH->HangingCloth.outline(s.getValue(VIEW),east);
                case VAT->VAT_SHAPE;
                case PRESS->east ? SIDE_PRESS : PRESS_SHAPE;
                case RACK->east ? SIDE_RACK : RACK_SHAPE;
            };
        }
        private static final VoxelShape SIDE_PRESS=Shapes.rotateHorizontal(PRESS_SHAPE).get(Direction.EAST);
        private static final VoxelShape SIDE_RACK=Shapes.rotateHorizontal(RACK_SHAPE).get(Direction.EAST);
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource rng){
            if(w.getBlockEntity(at) instanceof Creamery c)c.advance(w);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos at,
                Player player,InteractionHand hand,BlockHitResult hit){
            if(stack.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                && w.getBlockEntity(at) instanceof Creamery c)c.insert(p,stack);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                && w.getBlockEntity(at) instanceof Creamery c)c.touch(p);
            return InteractionResult.SUCCESS;
        }
    }
}
