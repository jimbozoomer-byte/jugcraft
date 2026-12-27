package io.github.jimbozoomer.jugcraft.agriculture;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.menagerie.HouseholdBlock;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

final class CiderPatio {
    private CiderPatio(){}
    static void install(){
        var wood=Blocks.ACACIA_PLANKS;
        register("cider_arbor2",wood,Pair::new);
        register("cider_arbor3",wood,Triple::new);
        register("cider_post",wood,Post::new,RoomPieces::hint);
        register("cider_lights",wood,Lights::new,RoomPieces::hint);
        register("cider_seat",wood,p->new RoomPieces.Stool(p,8.5,bounds(1,0,1,15,9,15),
            bounds(1,9,11,15,16,16),bounds(1,9,1,2.5,13,11),bounds(13.5,9,1,15,13,11)));
        register("cider_bench",wood,Bench::new);
        for(String name:new String[]{"chair","pad"})register("cider_"+name,wood,p->new Chair(p,name.equals("pad")));
        register("cider_picnic",wood,p->new RoomPieces.Wide(p,bounds(0,13,0,32,16,16),
            bounds(1,0,1,3,13,15),bounds(29,0,1,31,13,15)));
        register("cider_runner",wood,p->new FacingDecorationBlock(p,new double[][]{bounds(0,13,0,16,16,16),bounds(1,0,1,15,13,15)}));
        register("cider_napkins",wood,p->new FacingDecorationBlock(p,bounds(4,0,6,12,7,10)));
        for(String name:new String[]{"cupboard","drawers"}){
            register("cider_"+name,wood,p->new RoomPieces.Cabinet(p,bounds(0,0,0,16,16,16)));
            RoomPieces.storage("cider_"+name);
        }
        for(String name:new String[]{"shelves","woodbin"})
            register("cider_"+name,wood,p->new FacingDecorationBlock(p,bounds(0,0,0,16,16,16)));
        // Use the existing oven block and inventory, including its saved cooking
        // progress, permission checks and data-pack recipes. Household registers
        // the appliance entity type after the agriculture furniture is installed.
        register("cider_oven",Blocks.BRICKS,p->HouseholdBlock.create(p.pushReaction(PushReaction.IMMOVEABLE)
            .lightLevel(s->HouseholdBlock.flag(s,"lit")?13:0),JsonParser.parseString("""
            {"kind":"oven","source":"cider_oven","properties":{"facing":["north","east","south","west"],"lit":["false","true"]},
             "shapes":{"":[[1,0,1,15,12,15],[5,12,5,11,16,11]]}}
            """).getAsJsonObject()),RoomPieces::hint);
        register("cider_flue",Blocks.IRON_BLOCK,p->new FacingDecorationBlock(p,bounds(5,0,5,11,16,11)));
        register("cider_board",wood,p->new FacingDecorationBlock(p,bounds(1,0,1,15,3,15)));
        register("cider_rack",wood,p->new FacingDecorationBlock(p,bounds(1,0,3,15,7,13)));
        register("cider_rail",wood,p->new RoomPieces.Wide(p,bounds(0,14,12,32,15.5,14),bounds(1,2,9,7,14,15),
            bounds(10,3,10,14,14,14),bounds(16,3,10,22,14,14),bounds(24,2,10,30,14,14)));
        register("cider_crates",wood,p->new FacingDecorationBlock(p,bounds(1,0,2,15,15,14)));
        for(String name:new String[]{"urn","pot"})register("cider_"+name,Blocks.BRICKS,p->new FacingDecorationBlock(p,bounds(2,0,2,14,11,14)));
        register("cider_vine",wood,p->new RoomPieces.Tall(p,bounds(2,0,2,14,12,14),bounds(3,12,5,13,30,11)));
        register("cider_tools",wood,p->new RoomPieces.Tall(p,bounds(1,25,12,15,28,16),
            bounds(1,1,9,7,26,11),bounds(10,1,8,14,26,12)));
    }
    private static final class Chair extends RoomPieces.Throne {
        final boolean pad;
        Chair(Properties p,boolean pad){super(p,bounds(1,0,1,15,pad?9.6:8.3,15),bounds(1,8,13,15,21,16));this.pad=pad;}
        @Override public double seatHeight(BlockState s){return (pad?9.64:8.34)/16;}
    }
    private abstract static class Row extends RoomPieces.Large implements Seat.Sittable {
        Row(Properties p,double[]... boxes){super(p,boxes);}
        @Override public double seatHeight(BlockState s){return 8.45/16;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){return pos.below(cells()[part(s)][1]);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return RoomPieces.sit(l,pos,p);
        }
    }
    private static final class Bench extends Row {
        private static final int[][] CELLS=box(2,1,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,1);
        Bench(Properties p){super(p,bounds(1,0,1,31,8.5,15),bounds(1,8,11,31,16,16));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private abstract static class Arbor extends Row {
        Arbor(Properties p,int w){
            super(p,bounds(0,0,0,4,40,4),bounds(0,0,12,4,40,16),
                bounds(w-4,0,0,w,40,4),bounds(w-4,0,12,w,40,16),
                bounds(3,4,3,w-3,8.45,14),bounds(3,8,10,w-3,17.2,15),bounds(0,40,0,w,45,16));
        }
    }
    private static final class Pair extends Arbor {
        private static final int[][] CELLS=box(2,3,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,5);
        Pair(Properties p){super(p,32);}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Triple extends Arbor {
        private static final int[][] CELLS=box(3,3,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,8);
        Triple(Properties p){super(p,48);}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Post extends RoomPieces.Large {
        private static final int[][] CELLS=box(1,3,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Post(Properties p){super(p,bounds(6,0,6,10,47,10));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        static boolean top(BlockState s){return s.getBlock() instanceof Post&&s.getValue(PART)==2;}
    }
    private static final class Lights extends RoomPieces.Large {
        private static final int[][] CELLS=box(3,1,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Lights(Properties p){super(p.noCollision().lightLevel(s->s.getValue(LIT)?13:0),bounds(0,2,6,48,15,10));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override protected Direction placementFacing(BlockPlaceContext ctx){
            var d=ctx.getClickedFace();
            return d.getAxis().isHorizontal()?d.getClockWise():super.placementFacing(ctx);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            var dir=ctx.getClickedFace();var pos=ctx.getClickedPos();var l=ctx.getLevel();
            if(!dir.getAxis().isHorizontal()||!Post.top(l.getBlockState(pos.relative(dir.getOpposite())))
                ||!Post.top(l.getBlockState(pos.relative(dir,3))))return null;
            return super.getStateForPlacement(ctx);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction d,BlockPos n,BlockState ns,RandomSource random){
            var along=s.getValue(FACING).getCounterClockWise();
            if((part(s)==0&&d==along.getOpposite()||part(s)==2&&d==along)&&!Post.top(ns))return Blocks.AIR.defaultBlockState();
            return super.updateShape(s,l,t,pos,d,n,ns,random);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,hit);
        }
    }
}
