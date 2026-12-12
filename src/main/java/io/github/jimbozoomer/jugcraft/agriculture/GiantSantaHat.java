package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import org.jspecify.annotations.Nullable;

/** One centered, wearable-by-a-pumpkin display. The pumpkin and its block entity stay untouched. */
public final class GiantSantaHat extends MultiDecorationBlock {
    private static final int[][] CELLS=GiantHatShape.CELLS;
    private static final IntegerProperty PART=IntegerProperty.create("part",0,CELLS.length-1);
    private static final Map<Direction,VoxelShape[]> SHAPES=makeShapes();

    GiantSantaHat(Properties props){super(props);}

    private static Map<Direction,VoxelShape[]> makeShapes(){
        int[][] corner=new int[CELLS.length][3];
        for(int i=0;i<CELLS.length;i++)corner[i]=new int[]{CELLS[i][0]+1,CELLS[i][1],CELLS[i][2]+1};
        var result=partShapes(GiantHatShape.BOXES[0],corner);
        for(int i=1;i<GiantHatShape.BOXES.length;i++){
            var pieces=partShapes(GiantHatShape.BOXES[i],corner);
            for(var face:Direction.Plane.HORIZONTAL){
                var shapes=result.get(face);
                var extra=pieces.get(face);
                for(int j=0;j<shapes.length;j++)if(!extra[j].isEmpty())
                    shapes[j]=Shapes.joinUnoptimized(shapes[j],extra[j],BooleanOp.OR);
            }
        }
        for(var shapes:result.values())for(int j=0;j<shapes.length;j++)shapes[j]=shapes[j].optimize();
        return result;
    }
    @Override public int[][] cells(){return CELLS;}
    @Override public IntegerProperty partProperty(){return PART;}
    @Override public int across(){return 3;}
    @Override public int deep(){return 3;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){
        return SHAPES.get(state.getValue(FACING))[part(state)];
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        return part(state)!=MASTER||level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState state,LevelReader level,ScheduledTickAccess ticks,BlockPos pos,
            Direction side,BlockPos other,BlockState neighbor,RandomSource random){
        if(side==Direction.DOWN&&!canSurvive(state,level,pos))return Blocks.AIR.defaultBlockState();
        return super.updateShape(state,level,ticks,pos,side,other,neighbor,random);
    }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx){
        var level=ctx.getLevel();
        var player=ctx.getPlayer();
        var center=ctx.getClickedPos();
        var face=ctx.getHorizontalDirection().getOpposite();
        if(player!=null&&player.isShiftKeyDown())face=face.getOpposite();
        var state=defaultBlockState().setValue(FACING,face);
        if(!canSurvive(state,level,center))return null;
        for(int i=0;i<CELLS.length;i++){
            var pos=partPos(center,face,i);
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos)
                    ||!level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(ctx,pos,Direction.UP))
                    ||!level.isUnobstructed(state.setValue(PART,i),pos,CollisionContext.empty())
                    ||player!=null&&!player.mayUseItemAt(pos,Direction.UP,ctx.getItemInHand()))return null;
        }
        return player==null||mayChangeWhole(level,center,face,player)?state:null;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit){
        return InteractionResult.PASS;
    }

    static final class HatItem extends BlockItem {
        HatItem(Block block,Item.Properties properties){super(block,properties);}
        @Override public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext ctx){
            if(ctx.getClickedFace()!=Direction.UP)return ctx;
            var under=ctx.getClickedPos().below();
            var pumpkin=ctx.getLevel().getBlockState(under);
            if(!(pumpkin.getBlock() instanceof GiantPumpkinBlock)||pumpkin.getValue(GiantPumpkinBlock.SIZE)!=3)return ctx;
            var crown=GiantPumpkinBlock.masterPos(under,pumpkin).offset(1,3,1);
            var centered=BlockPlaceContext.at(ctx,crown,Direction.UP);
            return centered.getClickedPos().equals(crown)&&centered.canPlace()?centered:null;
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,TooltipDisplay display,
                                               Consumer<Component> out,TooltipFlag flag){
            out.accept(Component.translatable("tooltip.jugcraft.giant_santa_hat").withStyle(ChatFormatting.GRAY));
        }
    }
}
