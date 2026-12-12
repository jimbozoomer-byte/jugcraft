package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Open flowers wait for a visitor. Cross-pollinated flowers ripen into nectar bells. */
final class OrchidBasket extends Block {
    static final IntegerProperty STAGE=IntegerProperty.create("stage",0,3);
    static final BooleanProperty AMBER=BooleanProperty.create("amber");
    private static final VoxelShape BASE=box(2,0,2,14,6,14);
    private static final VoxelShape FOLIAGE=Shapes.or(BASE,box(3,6,3,13,15,13));
    OrchidBasket(Properties properties){
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STAGE,0).setValue(AMBER,true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        builder.add(STAGE,AMBER);
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext context){
        return state.getValue(STAGE)==0 ? BASE : FOLIAGE;
    }
    @Override protected VoxelShape getCollisionShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext context){return BASE;}
    @Override protected boolean isRandomlyTicking(BlockState state){
        return state.getValue(STAGE)==0 || state.getValue(STAGE)==2;
    }
    static final int CLOUD_TOP=96;
    static boolean canRipen(ServerLevel world,BlockPos pos){
        if(world.getMaxLocalRawBrightness(pos.above())<7)return false;
        if(!world.dimension().equals(Spaceflight.VENUS) || pos.getY()>=CLOUD_TOP)return true;
        for(int height=1;height<=8;height++){
            BlockState cover=world.getBlockState(pos.above(height));
            if(cover.is(OrchidFlotilla.GLASS) || cover.is(OrchidFlotilla.PANE))return true;
            if(!cover.isAir())return false;
        }
        return false;
    }
    @Override protected void randomTick(BlockState state,ServerLevel world,BlockPos pos,RandomSource random){
        if(isRandomlyTicking(state) && canRipen(world,pos))
            world.setBlockAndUpdate(pos,state.cycle(STAGE));
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,
                                                   Player player,InteractionHand hand,BlockHitResult hit){
        boolean dust=stack.is(OrchidFlotilla.POLLEN) && state.getValue(STAGE)==1;
        boolean dye=state.getValue(STAGE)==0 && (stack.is(Items.DYE.pick(DyeColor.ORANGE)) || stack.is(Items.DYE.pick(DyeColor.PINK)));
        if(!dust && !dye)return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(level instanceof ServerLevel world && player instanceof ServerPlayer who && !who.isSpectator()
                && Authority.mayChange(world,who,pos)){
            BlockState next=dust ? state.setValue(STAGE,2) : state.setValue(AMBER,stack.is(Items.DYE.pick(DyeColor.ORANGE)));
            if(next!=state && world.setBlockAndUpdate(pos,next))stack.consume(1,who);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,
                                                         Player player,BlockHitResult hit){
        if(level instanceof ServerLevel world && player instanceof ServerPlayer who && !who.isSpectator()){
            if(state.getValue(STAGE)==3 && Authority.mayChange(world,who,pos)){
                if(world.setBlockAndUpdate(pos,state.setValue(STAGE,0))){
                    Milkglass.give(who,new ItemStack(OrchidFlotilla.NECTAR,2));
                    Milkglass.give(who,new ItemStack(OrchidFlotilla.POLLEN));
                }
            }else who.sendOverlayMessage(Component.translatable("venus.jugcraft.bloom_"+state.getValue(STAGE)));
        }
        return InteractionResult.SUCCESS;
    }
}
