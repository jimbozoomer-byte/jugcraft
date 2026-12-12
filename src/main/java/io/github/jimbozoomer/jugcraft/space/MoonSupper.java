package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;

final class MoonSupper {
    static final Block TOAST=MoonDairy.serving("crescent_cream_toast",8,.65f);
    static final Block DIP=MoonDairy.serving("swiss_fondue_plate",6,.65f);
    static final Block POT=Spaceflight.block("crater_swiss_fondue",
        BlockBehaviour.Properties.of().strength(.5f).noOcclusion(),Pot::new);
    static void register(){}

    private static final class Pot extends Tabletop {
        private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,3,15),box(2,3,2,14,10,14));
        Pot(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(PORTIONS,4));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PORTIONS);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()){
                int n=s.getValue(PORTIONS);
                if(p.isSecondaryUseActive())Milkglass.hint(p,"fondue",n);
                else if(Authority.mayChange(w,p,at) && w.setBlockAndUpdate(at,
                        n==1 ? Blocks.AIR.defaultBlockState() : s.setValue(PORTIONS,n-1))){
                    Milkglass.give(p,new ItemStack(DIP));
                    w.playSound(null,at,SoundEvents.HONEY_BLOCK_SLIDE,SoundSource.BLOCKS,.6f,1.3f);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
}
