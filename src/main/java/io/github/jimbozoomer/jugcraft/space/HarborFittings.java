package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Salvage-yard fittings and the two shipbuilders' marks pilots can take home. */
final class HarborFittings {
    static final Block CUTTER=block("crab_cutter_hull",metal(),Block::new);
    static final Block HAULER=block("ice_hauler_hull",metal(),Block::new);
    static final Block LINE=block("braided_towline",metal().strength(.5f).noOcclusion().noCollision(),Line::new);
    static final Block SAIL=block("harbor_sailcloth",cloth(),p->new Fitting(p,Block.box(0,12,0,16,16,16)));
    static final Block WINCH=block("tether_windlass",metal().noOcclusion(),
            p->new Fitting(p,Block.box(1,0,2,15,13,14)));
    static final Block COUNTER=block("shell_sorting_table",metal().noOcclusion(),
            SortingTable::new);
    static final Block PLATE=block("hauler_builders_plate",metal(),BuildersPlate::new);
    static final Item CUTTER_ROLL=item("crab_cutter_pattern",p->new Pattern(p,CUTTER));
    static final Item HAULER_ROLL=item("ice_hauler_pattern",p->new Pattern(p,HAULER));

    private static BlockBehaviour.Properties metal(){return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.0f,5.0f);}
    private static BlockBehaviour.Properties cloth(){return BlockBehaviour.Properties.ofFullCopy(Blocks.WOOL.white()).noOcclusion();}
    static BlockState line(Direction.Axis axis){return LINE.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis);}
    static void register() {}
    private HarborFittings(){}

    private static class Fitting extends Block {
        private final VoxelShape outline;
        Fitting(Properties p,VoxelShape outline){super(p);this.outline=outline;}
        @Override protected VoxelShape getShape(BlockState state,BlockGetter w,BlockPos pos,CollisionContext ctx){return outline;}
    }
    private static final class SortingTable extends Fitting {
        SortingTable(Properties p){super(p,Shapes.or(Block.box(0,9,0,16,15,14),Block.box(2,0,3,14,9,12)));}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(w instanceof ServerLevel level && player instanceof ServerPlayer p){
                if(!HarborPassage.publicCounter(level,at))return InteractionResult.PASS;
                if(p.isSecondaryUseActive() && p.getMainHandItem().isEmpty())HarborPassage.reserve(p,at);
                else p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.prompt"));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Line extends RotatedPillarBlock {
        private static final VoxelShape X=box(0,6,6,16,10,10),Y=box(6,0,6,10,16,10),Z=box(6,6,0,10,10,16);
        Line(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){
            return switch(s.getValue(AXIS)){case X->X;case Y->Y;case Z->Z;};
        }
    }
    private static final class Pattern extends Item {
        private final Block finish;
        Pattern(Properties p,Block finish){super(p.stacksTo(1));this.finish=finish;}
        @Override public InteractionResult useOn(UseOnContext ctx){
            var w=ctx.getLevel();var pos=ctx.getClickedPos();
            if(!w.getBlockState(pos).is(DriftBelt.DECK))return InteractionResult.PASS;
            if(!(w instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer p))return InteractionResult.SUCCESS;
            if(!Authority.mayChange(level,p,pos))return InteractionResult.FAIL;
            var inv=p.getInventory();
            ItemStack scale=ItemStack.EMPTY;
            for(int slot=0;slot<inv.getContainerSize();slot++){
                if(inv.getItem(slot).is(DriftBelt.PLATE)){scale=inv.getItem(slot);break;}
            }
            if(scale.isEmpty() && !p.hasInfiniteMaterials()){
                p.sendOverlayMessage(Component.translatable("drift.jugcraft.pattern_cost"));
            }else if(w.setBlockAndUpdate(pos,finish.defaultBlockState())){
                scale.consume(1,p);
                w.playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.42f,1.27f);
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class BuildersPlate extends Block {
        BuildersPlate(Properties p){super(p);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player player,
                                                       InteractionHand hand,BlockHitResult hit){
            if(!held.is(Items.PAPER))return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(w instanceof ServerLevel level && player instanceof ServerPlayer p && Authority.mayChange(level,p,at)){
                if(w.dimension().equals(Spaceflight.BELT) && at.equals(DriftHarbor.buildersPlate(DriftHarbor.center(level.getSeed(),at)))){
                    held.consume(1,p);
                    Milkglass.give(p,new ItemStack(HAULER_ROLL));
                    p.sendSystemMessage(Component.translatable("drift.jugcraft.rubbing"));
                }else p.sendOverlayMessage(Component.translatable("drift.jugcraft.replica_plate"));
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer visitor)visitor.sendOverlayMessage(Component.translatable("drift.jugcraft.paper"));
            return InteractionResult.SUCCESS;
        }
    }
}
