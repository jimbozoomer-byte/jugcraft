package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A working cook's stove, on the freight road or in a player's own kitchen. */
final class FreightCanteen {
    static final Block STOVE=Spaceflight.block("freight_yard_stove",BlockBehaviour.Properties.ofFullCopy(Blocks.SMOKER)
            .strength(2f).noOcclusion().lightLevel(s->6),Stove::new);
    static final Block BRAID=MoonDairy.serving("saffron_curd_braid",6,.6f);
    static void register(){}
    private FreightCanteen(){}

    private static final class Stove extends Block {
        private static final java.util.Map<net.minecraft.core.Direction,VoxelShape> SHAPES=Shapes.rotateHorizontal(
                Shapes.or(Block.box(1,0,2,15,12,14),Block.box(9,12,9,14,16,14)));
        Stove(Properties properties){
            super(properties);
            registerDefaultState(defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,net.minecraft.core.Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
            builder.add(HorizontalDirectionalBlock.FACING);
        }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx){
            return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState state,Rotation rotation){
            return state.setValue(HorizontalDirectionalBlock.FACING,rotation.rotate(state.getValue(HorizontalDirectionalBlock.FACING)));
        }
        @Override protected BlockState mirror(BlockState state,Mirror mirror){
            return rotate(state,mirror.getRotation(state.getValue(HorizontalDirectionalBlock.FACING)));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPES.get(s.getValue(HorizontalDirectionalBlock.FACING));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p)p.sendSystemMessage(Component.translatable("lunar.jugcraft.freight_stove"));
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level level,BlockPos at,Player player,
                                                       InteractionHand hand,BlockHitResult hit){
            if(!held.is(MoonDairy.CURD.asItem()))return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(w,p,at)){
                Item saffron=LunarTimber.SPIRE.flower.asItem();
                var garnish=p.getInventory().getNonEquipmentItems().stream().filter(stack->stack.is(saffron)).findFirst();
                if(garnish.isEmpty() && p.getOffhandItem().is(saffron))garnish=java.util.Optional.of(p.getOffhandItem());
                if(garnish.isEmpty()){p.sendSystemMessage(Component.translatable("lunar.jugcraft.freight_stove"));return InteractionResult.SUCCESS;}
                held.consume(1,p);garnish.get().consume(1,p);
                Milkglass.give(p,new ItemStack(BRAID));
                w.playSound(null,at,SoundEvents.LAVA_EXTINGUISH,SoundSource.BLOCKS,.25f,1.6f);
                p.sendOverlayMessage(Component.translatable("lunar.jugcraft.freight_cooked"));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
