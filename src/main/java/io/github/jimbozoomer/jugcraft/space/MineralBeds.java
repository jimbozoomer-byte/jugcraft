package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** A seeded mineral bed grows on ice-bearing rock. An empty bed needs a cutting or a burrowbee. */
final class MineralBeds {
    static final IntegerProperty CROP=IntegerProperty.create("crop",0,3);
    static final Block BED=block("mica_fan_bed",BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF)
            .noOcclusion().randomTicks().strength(.7f),Bed::new);
    static final Item FAN=item("mica_fan",p->new Item(p.food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(.3f).build())));
    static final Block GRIDDLE=MoonDairy.serving("mica_fan_griddle",8,.74f);
    static void register(){}
    private MineralBeds(){}

    static boolean moist(BlockGetter world,BlockPos pos){
        var base=world.getBlockState(pos.below());
        return base.is(DriftBelt.SEAM) || base.is(DriftBelt.BRINE);
    }
    static boolean atStage(BlockGetter world,BlockPos pos,int crop){
        var state=world.getBlockState(pos);
        return state.is(BED) && state.getValue(CROP)==crop && moist(world,pos);
    }

    private static final class Bed extends Block {
        private static final VoxelShape[] OUTLINES={box(1,0,1,15,3,15),box(1,0,1,15,5,15),
                box(1,0,1,15,8,15),box(1,0,1,15,11,15)};
        Bed(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(CROP,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(CROP);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return OUTLINES[s.getValue(CROP)];}
        @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return OUTLINES[0];}
        @Override protected boolean isRandomlyTicking(BlockState s){return s.getValue(CROP)==1 || s.getValue(CROP)==2;}
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos at,RandomSource rng){
            if(isRandomlyTicking(s) && moist(w,at))w.setBlockAndUpdate(at,s.cycle(CROP));
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos at,
                Player player,net.minecraft.world.InteractionHand hand,BlockHitResult hit){
            if(!stack.is(FAN) || state.getValue(CROP)!=0)return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(w,p,at)){
                if(!moist(w,at))p.sendOverlayMessage(Component.translatable("drift.jugcraft.fan_dry"));
                else if(w.setBlockAndUpdate(at,state.setValue(CROP,1)))stack.consume(1,p);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()){
                int growth=state.getValue(CROP);
                if(growth==3){
                    if(Authority.mayChange(w,p,at) && w.setBlockAndUpdate(at,state.setValue(CROP,1)))
                        Milkglass.give(p,new ItemStack(FAN,2));
                }else p.sendOverlayMessage(Component.translatable(!moist(w,at) ? "drift.jugcraft.fan_dry"
                        : growth==0 ? "drift.jugcraft.fan_empty" : "drift.jugcraft.fan_buds"));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
