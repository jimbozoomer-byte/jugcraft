package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.util.Prediction;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A communal mat. Each missing square exposes a quarter of the woven sun.
 * Breaking a partly served batch returns only the pieces still on the mat. */
final class DateSquares extends Block {
    static final Item PIECE=Spaceflight.item("glazier_date_square",p->new Item(p.food(
            new FoodProperties.Builder().nutrition(4).saturationModifier(.55f).build())));
    static final IntegerProperty LEFT=IntegerProperty.create("squares",1,4);
    private static final VoxelShape SHAPE=box(1,0,1,15,4,15);
    static final Block MAT=Spaceflight.block("glazier_date_mat",Properties.of().strength(.4f)
            .sound(SoundType.WOOL).noOcclusion(),DateSquares::new);

    static void register(){}
    private DateSquares(Properties p){
        super(p);
        registerDefaultState(defaultBlockState().setValue(LEFT,4));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(LEFT);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos at,Direction side){
        return s.getValue(LEFT)*4-1;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player player,BlockHitResult hit){
        return serve(level,at,player,null);
    }
    @Override protected InteractionResult useItemOn(ItemStack held,BlockState state,Level level,BlockPos at,
            Player player,InteractionHand hand,BlockHitResult hit){
        if(held.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(!held.is(PIECE) || state.getValue(LEFT)==4)return InteractionResult.PASS;
        return serve(level,at,player,held);
    }
    private InteractionResult serve(Level level,BlockPos at,Player player,ItemStack refill){
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        var w=p.level();
        if(p.isSpectator() || !Authority.mayChange(w,p,at))return InteractionResult.FAIL;
        var current=w.getBlockState(at);
        if(!current.is(this))return InteractionResult.FAIL;
        int left=current.getValue(LEFT)+(refill==null ? -1 : 1);
        if(left>4)return InteractionResult.FAIL;
        var next=left==0 ? Blocks.AIR.defaultBlockState() : current.setValue(LEFT,left);
        if(!w.setBlockAndUpdate(at,next))return InteractionResult.FAIL;
        if(refill==null)p.getInventory().placeItemBackInInventory(new ItemStack(PIECE),Prediction.SERVER_ONLY);
        else refill.consume(1,p);
        w.playSound(null,at,SoundEvents.WOOL_PLACE,SoundSource.BLOCKS,.8f,left*.1f+.8f);
        return InteractionResult.SUCCESS;
    }
}
