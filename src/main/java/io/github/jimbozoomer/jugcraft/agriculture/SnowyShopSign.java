package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.*;

/** The lower hinge occupies the clicked cell. Lettering on the back is laid out separately. */
final class SnowyShopSign extends MultiDecorationBlock {
    private static final int[][] CELLS=box(3,2,1);
    private static final IntegerProperty PART=IntegerProperty.create("part",0,5);
    private final Map<Direction,VoxelShape[]> shapes;

    static void install(){
        sign("pet",new double[]{0,1,5,44,12,11},new double[]{10,12,3,34,24,13},new double[]{14,24,3,30,30,13});
        sign("blacksmith",new double[]{0,4,5,44,27,11});
        sign("cosmetics",new double[]{0,2,5,44,18,11},new double[]{20,18,5,34,23,11},new double[]{31,18,3,46,29,13});
        sign("general_store",new double[]{0,2,5,44,29,11});
        sign("furniture",new double[]{0,9,5,44,28,11},new double[]{2,1,4,42,10,12});
    }
    private static void sign(String name,double[]... boxes){
        ChristmasFurnishings.register("snowy_"+name+"_sign",Blocks.SPRUCE_PLANKS,
                p->new SnowyShopSign(p.lightLevel(s->s.getValue(LIT)&&s.getValue(PART)==1?11:0),boxes),
                (block,props)->new BlockItem(block,props){
                    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,
                            net.minecraft.world.item.component.TooltipDisplay display,
                            java.util.function.Consumer<Component> out,TooltipFlag flag){
                        out.accept(Component.translatable("tooltip.jugcraft.snowy_shop_sign").withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                });
    }
    SnowyShopSign(Properties p,double[][] boxes){
        super(p);
        shapes=shapesOf(CELLS,boxes);
        var hinge=shapesOf(CELLS,new double[]{46,4,6,48,22,10},new double[]{43,6,7,46,9,9},new double[]{43,16,7,46,19,9});
        shapes.forEach((f,parts)->{
            for(int i=0;i<parts.length;i++)parts[i]=Shapes.or(parts[i],hinge.get(f)[i]);
        });
    }
    @Override public int[][] cells(){return CELLS;}
    @Override public IntegerProperty partProperty(){return PART;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){
        return shapes.get(s.getValue(FACING))[part(s)];
    }
    @Override protected Direction placementFacing(BlockPlaceContext ctx){return ctx.getClickedFace().getClockWise();}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        if(!ctx.getClickedFace().getAxis().isHorizontal())return null;
        var state=super.getStateForPlacement(ctx);
        if(state==null)return null;
        var level=ctx.getLevel();
        for(int i=0;i<CELLS.length;i++){
            var at=partPos(ctx.getClickedPos(),state.getValue(FACING),i);
            if(level.isOutsideBuildHeight(at)||!level.getWorldBorder().isWithinBounds(at)||!level.getFluidState(at).isEmpty()
                    ||!level.isUnobstructed(state.setValue(PART,i),at,CollisionContext.empty()))return null;
        }
        return state;
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
        if(part(s)!=MASTER)return true;
        Direction wall=s.getValue(FACING).getClockWise();
        BlockPos support=pos.relative(wall);
        return l.getBlockState(support).isFaceSturdy(l,support,wall.getOpposite());
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
            Direction dir,BlockPos n,BlockState ns,RandomSource random){
        return dir==s.getValue(FACING).getClockWise()&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
    }
}
