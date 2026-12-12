package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.core.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

final class RoseGarden {
    private RoseGarden(){}
    static void install(){
        var wood=Blocks.CHERRY_PLANKS;
        register("rosebow_swing",wood,Swing::new,RoomPieces::hint);
        register("rosebow_frame",wood,Frame::new);
        register("rosebow_urn",wood,p->new RoomPieces.Tall(p,bounds(1,0,1,15,3,15),bounds(4,3,4,12,17,12),bounds(1,17,1,15,30,15)));
        for(String name:new String[]{"box","bowl"})register("rosebow_"+name,wood,p->new FacingDecorationBlock(p,bounds(2,0,2,14,12,14)));
        register("rosebow_votive",wood,p->new RoomPieces.Lamp(p,12,bounds(4,0,4,12,6,12),bounds(6,6,6,10,12,10)));
        register("rosebow_camera",wood,p->new FacingDecorationBlock(p,bounds(4,0,3,13,6,10)));
        register("rosebow_ribbon_chair",wood,p->new Chair(p,bounds(1,0,2,15,9,14),bounds(2,9,12,14,19,14),
            bounds(2,9,2,4,13,12),bounds(12,9,2,14,13,12)));
        register("rosebow_heart_chair",wood,p->new Chair(p,bounds(1,0,2,15,9,14),bounds(2,9,12,14,25,14)));
        register("rosebow_heart",wood,p->new FacingDecorationBlock(p.noCollision(),bounds(3,0,7,13,13,9)));
        register("rosebow_hearts",wood,p->new RoomPieces.Wide(p.noCollision(),bounds(3,0,7,13,13,9),bounds(19,0,7,29,13,9)));
        register("rosebow_curtain",wood,p->new RoomPieces.Tall(p.noCollision(),bounds(0,0,7,5,32,9),
            bounds(11,0,7,16,32,9),bounds(5,31,7,11,32,9)));
        register("rosebow_banner",wood,p->new RoomPieces.Wide(p.noCollision(),bounds(0,1,7,32,12,9)));
        for(String l:new String[]{"l","o","v","e"})register("rosebow_letter_"+l,wood,
            p->new FacingDecorationBlock(p,bounds(0,0,0,16,16,16)),RoomPieces::hint);
        register("rosebow_table",wood,Table::new);
        register("rosebow_gift",wood,p->new FacingDecorationBlock(p,bounds(2,0,2,14,9,14)));
        for(String n:new String[]{"balloons","balloon_gift"})register("rosebow_"+n,wood,p->new RoomPieces.Tall(p.noCollision(),
            n.equals("balloons")?bounds(6,0,4,10,15,12):bounds(2,0,2,14,9,14),bounds(1,15,2,15,25,14),bounds(4,25,9,12,31,14)));
    }
    private static final class Chair extends RoomPieces.Throne {
        Chair(Properties p,double[]... boxes){super(p,boxes);}
        @Override public double seatHeight(BlockState s){return 9.4/16;}
    }
    // Share the existing four-neighbor join and structure transforms with rugs.
    static class Table extends WoodlandRushMatBlock {
        private final java.util.Map<BlockState,VoxelShape> outlines=new java.util.IdentityHashMap<>();
        Table(Properties p){
            super(p);
            for(var s:getStateDefinition().getPossibleStates()){
                var shape=Block.box(0,14,0,16,16,16);
                for(int x:new int[]{2,12})for(int z:new int[]{2,12}){
                    if(!s.getValue(x==2?WEST:EAST)&&!s.getValue(z==2?NORTH:SOUTH))
                        shape=Shapes.or(shape,Block.box(x,0,z,x+2,14,z+2));
                }
                if(!s.getValue(NORTH))shape=Shapes.or(shape,Block.box(0,7,0,16,14,.5));
                if(!s.getValue(SOUTH))shape=Shapes.or(shape,Block.box(0,7,15.5,16,14,16));
                if(!s.getValue(WEST))shape=Shapes.or(shape,Block.box(0,7,0,.5,14,16));
                if(!s.getValue(EAST))shape=Shapes.or(shape,Block.box(15.5,7,0,16,14,16));
                outlines.put(s,shape.optimize());
            }
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){return outlines.get(s);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){return true;}
    }
    // Only the sides and lintel occupy cells. The middle stays usable for a path.
    private static final class Frame extends RoomPieces.Large {
        private static final int[][] CELLS={{0,0,0},{2,0,0},{0,1,0},{2,1,0},{0,2,0},{1,2,0},{2,2,0}};
        private static final IntegerProperty PART=IntegerProperty.create("part",0,6);
        Frame(Properties p){
            super(p,bounds(0,0,1,10,47,7),bounds(38,0,1,48,47,7),bounds(10,36,1,38,47,7),
                bounds(3,0,7,7,14,15),bounds(41,0,7,45,14,15));
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Swing extends RoomPieces.Large implements Seat.Sittable {
        private static final int[][] CELLS=box(2,3,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,5);
        Swing(Properties p){
            super(p,bounds(0,0,0,2,42,16),bounds(30,0,0,32,42,16),bounds(2,5,2,30,8,14),
                bounds(0,41,0,32,44,16));
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override public double seatHeight(BlockState s){return .5;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){return pos.below(cells()[part(s)][1]);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return RoomPieces.sit(l,pos,p);
        }
    }
}
