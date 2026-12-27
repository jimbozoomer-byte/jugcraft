package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;

/** Expedition furniture. Only the fan and clock have moving parts. Neither needs a server ticker. */
public final class WoodlandCamp {
    public static BlockEntityType<Mechanism> MECHANISM;
    public static final BooleanProperty SPIN=BooleanProperty.create("spinning");
    private static final BooleanProperty LIGHT=BlockStateProperties.LIT;
    private static final Block TIMBER=Blocks.SPRUCE_PLANKS;
    private WoodlandCamp(){}
    public static Block block(String name){return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));}
    public static void install(){
        register("trail_cot",TIMBER,Cot::new);
        register("trail_director_chair",TIMBER,Director::new);
        register("ivy_log_bench",TIMBER,Bench::new);
        register("gabled_trail_shelter",TIMBER,Shelter::new);
        register("canvas_sling_chair",TIMBER,Sling::new,WoodlandCamp::hint);
        register("expedition_board",TIMBER,Board::new);
        register("leaf_ceiling_fan",TIMBER,p->new Fan(p.lightLevel(s->s.getValue(LIGHT)?13:0)),WoodlandCamp::hint);
        register("bracket_cage_lantern",TIMBER,p->new BracketLamp(p.lightLevel(s->s.getValue(LIGHT)?14:0)));
        register("trail_compass_clock",TIMBER,Clock::new);
        MECHANISM=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("trail_mechanism"),
                FabricBlockEntityTypeBuilder.create(Mechanism::new,block("leaf_ceiling_fan"),block("trail_compass_clock")).build());
        register("ram_skull_mount",TIMBER,p->new Mount(p,12,2,15,new double[]{3,4,6,13,15,16},new double[]{5,1,2,11,10,8}));
        register("ivy_bracket_shelf",TIMBER,p->new Mount(p,16,0,16,new double[]{0,14,0,16,16,16},new double[]{6,1,10,10,14,16}));
        cabinet("trail_map_drawers",new double[]{2,0,2,14,14,14},new double[]{3,14,5,13,16,11});
        cabinet("expedition_trunk",new double[]{0,0,0,16,16,16});
        cabinet("trail_picnic_basket",new double[]{1,0,2,15,9,14},new double[]{2,9,7,14,15,9});
        register("blue_message_bottle",Blocks.GLASS,p->new FacingDecorationBlock(p,new double[][]{new double[]{5,0,5,11,9,11},new double[]{6,9,6,10,13,10}}));
        register("trail_binoculars",TIMBER,p->new FacingDecorationBlock(p,new double[]{3,0,4,13,9,12}),WoodlandCamp::hint);
        register("brass_trail_telescope",TIMBER,p->new FacingDecorationBlock(p,new double[][]{new double[]{2,0,2,14,10,14},new double[]{5,10,0,11,16,16}}),WoodlandCamp::hint);
        register("expedition_floor_chart",TIMBER,p->new FacingDecorationBlock(p.noCollision(),new double[][]{new double[]{0,0,0,16,1,16},new double[]{2,1,1,13,2,6}}));
    }
    private static BlockItem hint(Block block,Item.Properties props){
        return new BlockItem(block,props){
            @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,
                    net.minecraft.world.item.component.TooltipDisplay display,
                    java.util.function.Consumer<Component> out,TooltipFlag flag){
                out.accept(Component.translatable(getDescriptionId()+".hint").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        };
    }
    private static void cabinet(String name,double[]... boxes){
        register(name,TIMBER,p->new Case(p.pushReaction(PushReaction.IMMOVEABLE),boxes));
        ((FabricBlockEntityType)JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block(name));
    }
    private static final class Case extends KitchenCabinetBlock{
        final Map<Direction,VoxelShape> shapes=new EnumMap<>(Direction.class);
        Case(Properties p,double[][] boxes){super(p);fill(shapes,boxes);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){return shapes.get(s.getValue(FACING));}
    }
    private static void fill(Map<Direction,VoxelShape> shapes,double[][] boxes){
        for(Direction f:Direction.Plane.HORIZONTAL)shapes.put(f,LongDecorationBlock.shape(boxes,f));
    }
    private static final class Cot extends BedBlock {
        Cot(Properties p){super(DyeColor.GREEN,p);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            var s=super.getStateForPlacement(ctx);
            if(s==null)return null;
            var p=ctx.getPlayer();
            return p==null || Authority.mayChange(ctx.getLevel(),p,ctx.getClickedPos().relative(s.getValue(FACING)))?s:null;
        }
    }
    private static abstract class Furniture extends MultiDecorationBlock {
        private final Map<Direction,VoxelShape[]> shapes;
        Furniture(Properties p,double[]... boxes){super(p);shapes=shapesOf(cells(),boxes);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){return shapes.get(s.getValue(FACING))[part(s)];}
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            var s=super.getStateForPlacement(ctx);
            if(s==null)return null;
            for(int i=0;i<cells().length;i++){
                var at=partPos(ctx.getClickedPos(),s.getValue(FACING),i);
                if(ctx.getLevel().isOutsideBuildHeight(at)||!ctx.getLevel().getFluidState(at).isEmpty()
                        ||!ctx.getLevel().isUnobstructed(s.setValue(partProperty(),i),at,CollisionContext.empty()))return null;
            }
            return s;
        }
    }
    private static abstract class Seating extends Furniture implements Seat.Sittable {
        Seating(Properties p,double[]... boxes){super(p,boxes);}
        @Override public double seatHeight(BlockState s){return .5;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){
            return pos.below(cells()[part(s)][1]);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(l instanceof ServerLevel server)Seat.sit(server,pos,s,p);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Director extends Seating {
        static final int[][] CELLS=box(1,2,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,1);
        Director(Properties p){super(p,new double[]{1,0,2,15,8,15},new double[]{1,8,12,15,21,15},
                new double[]{1,8,2,3,13,12},new double[]{13,8,2,15,13,12});}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Bench extends Seating {
        static final int[][] CELLS=box(2,2,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,3);
        Bench(Properties p){super(p,new double[]{0,0,1,32,8,15},new double[]{1,8,12,31,18,15});}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Shelter extends Seating {
        static final int[][] CELLS=box(2,3,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,5);
        Shelter(Properties p){super(p,gable());}
        // Match both roof slopes and keep the space under the ridge open.
        private static double[][] gable(){
            List<double[]> boxes=new ArrayList<>();
            boxes.add(new double[]{2,4,1,30,8,14});
            for(int x:new int[]{2,27})for(int z:new int[]{3,11})boxes.add(new double[]{x,0,z,x+3,4,z+3});
            for(int i=0;i<8;i++)for(int x:new int[]{2*i,30-2*i}){
                int y=30+2*i;
                boxes.add(new double[]{x,i==0?0:y-1,0,x+2,y+2,16});
                if(i>0)boxes.add(new double[]{x,6,14,x+2,y,16});
            }
            return boxes.toArray(double[][]::new);
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Board extends Furniture {
        static final int[][] CELLS=box(2,2,1);
        static final IntegerProperty PART=IntegerProperty.create("part",0,3);
        Board(Properties p){super(p,new double[]{1,4,6,31,31,10},new double[]{2,0,3,6,4,13},new double[]{26,0,3,30,4,13});}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){return InteractionResult.PASS;}
    }
    private static boolean anchored(LevelReader l,BlockPos p){
        return l.getBlockState(p.above()).isFaceSturdy(l,p.above(),Direction.DOWN);
    }
    private static final class Sling extends Seating {
        // Click the underside of a beam. Part zero is the hook, part two holds the seat.
        static final int[][] CELLS={{0,0,0},{0,-1,0},{0,-2,0}};
        static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Sling(Properties p){super(p,hammock());}
        private static double[][] hammock(){
            List<double[]> boxes=new ArrayList<>();
            boxes.add(new double[]{1,-29,1,15,-24,15});
            boxes.add(new double[]{1,-24,12,15,-11.5,15});
            boxes.add(new double[]{6.75,-.5,6.75,9.25,14.5,9.25});
            boxes.add(new double[]{6,14.5,6,10,16,10});
            for(int side:new int[]{-1,1}){
                int x=8+side*6;
                boxes.add(new double[]{x-1,-24,1,x+1,-20,12});
                boxes.add(new double[]{x-1,-13,3,x+1,-12,12});
                for(int z:new int[]{3,11}){
                    boxes.add(new double[]{x-.5,-20,z,x+.5,-12,z+1});
                }
                for(int i=0;i<12;i+=2){
                    double u=x-side*(i+1)*.5;
                    boxes.add(new double[]{u-.85,-12+i,6.82,u+.85,-10+i,7.86});
                }
            }
            return boxes.toArray(double[][]::new);
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){return masterPos(pos,s).below(2);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){return part(s)!=0||anchored(l,pos);}
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return dir==Direction.UP&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
    }
    private static class Mount extends WallDecorationBlock {
        final Map<Direction,VoxelShape> shapes=new EnumMap<>(Direction.class);
        Mount(Properties p,double depth,double low,double high,double[]... boxes){super(p,depth,low,high);fill(shapes,boxes);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){return shapes.get(s.getValue(FACING));}
    }
    public static boolean squareClock(BlockState state){return state.getBlock() instanceof PlaidRoom.Clock;}
    public static boolean longcase(BlockState state){return state.getBlock() instanceof WalnutLibrary.Longcase;}
    public static final class Mechanism extends BlockEntity {
        public Mechanism(BlockPos pos,BlockState s){super(MECHANISM,pos,s);}
    }
    private static final class Clock extends Mount implements EntityBlock {
        Clock(Properties p){super(p,5,0,16,new double[]{2,5,11,14,16,16},new double[]{6,0,12,10,5,15});}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new Mechanism(pos,s);}
    }
    private static InteractionResult toggle(BlockState s,Level l,BlockPos pos,Player p,BooleanProperty key){
        if(!l.isClientSide()){
            if(!Authority.mayChange(l,p,pos)||!l.setBlockAndUpdate(pos,s.cycle(key)))return InteractionResult.FAIL;
            l.playSound(null,pos,SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.45F,s.getValue(key)?.8F:1.15F);
        }
        return InteractionResult.SUCCESS;
    }
    private static final class BracketLamp extends Mount {
        BracketLamp(Properties p){
            super(p,13,1,16,new double[]{6,10,4,10,16,16},new double[]{4,1,2,12,11,10});
            registerDefaultState(defaultBlockState().setValue(LIGHT,true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(LIGHT);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,LIGHT);
        }
    }
    static final class Fan extends FacingDecorationBlock implements EntityBlock {
        Fan(Properties p){
            super(p,new double[][]{new double[]{5,1,5,11,16,11},new double[]{0,7,0,16,9,16}});
            registerDefaultState(defaultBlockState().setValue(SPIN,true).setValue(LIGHT,true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(SPIN,LIGHT);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){return anchored(l,pos);}
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return dir==Direction.UP&&!anchored(l,pos)?Blocks.AIR.defaultBlockState():s;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,p.isSecondaryUseActive()?SPIN:LIGHT);
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new Mechanism(pos,s);}
    }
}
