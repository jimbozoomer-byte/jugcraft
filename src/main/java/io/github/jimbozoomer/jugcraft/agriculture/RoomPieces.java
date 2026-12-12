package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Shared room fittings. Shapes are measured looking at the north face, in sixteenths.
 * Reuse the protected multi-block placement and destruction path for every large piece. */
final class RoomPieces {
    private RoomPieces() {}
    static double[] bounds(double x,double y,double z,double X,double Y,double Z){
        return new double[]{x,y,z,X,Y,Z};
    }
    static BlockItem hint(Block block, Item.Properties props){
        return new BlockItem(block,props){
            @Override public void appendHoverText(ItemStack s,TooltipContext ctx,
                    net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> out,TooltipFlag flag){
                out.accept(Component.translatable("hint.jugcraft."+net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath()));
            }
        };
    }
    static void storage(String name){
        ((FabricBlockEntityType)JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(WoodlandCamp.block(name));
    }
    static class Cabinet extends KitchenCabinetBlock {
        final Map<Direction,VoxelShape> shapes=new EnumMap<>(Direction.class);
        Cabinet(Properties p,double[]... boxes){
            super(p.pushReaction(PushReaction.IMMOVEABLE));
            for(Direction f:Direction.Plane.HORIZONTAL)shapes.put(f,LongDecorationBlock.shape(boxes,f));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            return shapes.get(s.getValue(FACING));
        }
    }
    static class Lamp extends FacingDecorationBlock {
        static final BooleanProperty LIT=BlockStateProperties.LIT;
        Lamp(Properties p,int light,double[]... boxes){
            super(p.lightLevel(s->s.getValue(LIT)?light:0),boxes);
            registerDefaultState(defaultBlockState().setValue(LIT,true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!io.github.jimbozoomer.jugcraft.concordance.Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide())l.setBlock(pos,s.cycle(LIT),UPDATE_ALL);
            return InteractionResult.SUCCESS;
        }
    }
    static class Stool extends FacingDecorationBlock implements Seat.Sittable {
        private final double height;
        Stool(Properties p,double height,double[]... boxes){super(p,boxes);this.height=height/16;}
        @Override public double seatHeight(BlockState s){return height;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return sit(l,pos,p);
        }
    }
    static InteractionResult sit(Level level,BlockPos pos,Player player){
        if(level instanceof ServerLevel server)Seat.sit(server,pos,server.getBlockState(pos),player);
        return InteractionResult.SUCCESS;
    }
    abstract static class Large extends MultiDecorationBlock {
        private final Map<Direction,VoxelShape[]> shapes;
        Large(Properties p,double[]... boxes){
            super(p.pushReaction(PushReaction.IMMOVEABLE));
            shapes=shapesOf(cells(),boxes);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){
            return shapes.get(s.getValue(FACING))[part(s)];
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            BlockState s=super.getStateForPlacement(ctx);
            if(s==null)return null;
            Level l=ctx.getLevel();
            for(int i=0;i<cells().length;i++){
                BlockPos at=partPos(ctx.getClickedPos(),s.getValue(FACING),i);
                if(!l.getFluidState(at).isEmpty() || !l.isUnobstructed(s.setValue(partProperty(),i),at,CollisionContext.empty()))return null;
            }
            return s;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return InteractionResult.PASS;
        }
        protected InteractionResult toggle(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return super.useWithoutItem(s,l,pos,p,hit);
        }
    }
    static class Tall extends Large {
        private static final int[][] CELLS=box(1,2,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,1);
        Tall(Properties p,double[]... boxes){super(p,boxes);}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    static class Wide extends Large {
        private static final int[][] CELLS=box(2,1,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,1);
        Wide(Properties p,double[]... boxes){super(p,boxes);}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    static class Square extends Large {
        private static final int[][] CELLS=box(2,2,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,3);
        Square(Properties p,double[]... boxes){super(p,boxes);}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    static class Sofa extends Square implements Seat.Sittable {
        Sofa(Properties p,double[]... boxes){super(p,boxes);}
        @Override public double seatHeight(BlockState s){return .5;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){return pos.below(cells()[part(s)][1]);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return sit(l,pos,p);
        }
    }
    static class Throne extends Tall implements Seat.Sittable {
        Throne(Properties p,double[]... boxes){super(p,boxes);}
        @Override public double seatHeight(BlockState s){return .5;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){return masterPos(pos,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return sit(l,pos,p);
        }
    }
    /** Each physical drawer has its own saved inventory and shows its own open state. */
    static class Sideboard extends Large implements EntityBlock {
        private static final int[][] CELLS=box(3,1,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Sideboard(Properties p,double[]... boxes){
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(KitchenCabinetBlock.OPEN,false));
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override protected BooleanProperty lightProperty(){return KitchenCabinetBlock.OPEN;}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new KitchenCabinetBlockEntity(pos,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide() && l.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity drawer)p.openMenu(drawer);
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r){
            if(l.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity drawer)drawer.recheckOpen();
        }
    }
    /** Hang from the top cell. Shape coordinates below that cell have negative Y. */
    static class Pendant extends Large {
        private static final int[][] CELLS={{0,0,0},{0,-1,0}};
        private static final IntegerProperty PART=IntegerProperty.create("part",0,1);
        Pendant(Properties p,int light,double[]... boxes){super(p.lightLevel(s->s.getValue(LIT)?light:0),boxes);}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            return part(s)!=0 || l.getBlockState(pos.above()).isFaceSturdy(l,pos.above(),Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
                Direction dir,BlockPos neighbor,BlockState ns,RandomSource r){
            return dir==Direction.UP && !canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,hit);
        }
    }
}
