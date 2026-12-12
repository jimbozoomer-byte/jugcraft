package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** The Nightbloom parlor. Drawers, seats, lights and instruments work without idle ticking. */
final class Nightbloom {
    private Nightbloom(){}
    static void install(){
        Block wood=Blocks.DARK_OAK_PLANKS;
        register("nightbloom_left_drape",Blocks.WOOL.purple(),p->new Drape(p.noCollision(),false),RoomPieces::hint);
        register("nightbloom_right_drape",Blocks.WOOL.purple(),p->new Drape(p.noCollision(),true),RoomPieces::hint);
        register("nightbloom_bed",wood,JoinedBed::new,RoomPieces::hint);
        register("nightbloom_damask",Blocks.CARPET.purple(),WoodlandRushMatBlock::new);
        register("nightbloom_loveseat",wood,p->new RoomPieces.Sofa(p,
            bounds(1,2,1,31,8,15),bounds(1,8,11,31,19,15),
            bounds(0,6,2,4,12,12),bounds(28,6,2,32,12,12),
            bounds(2,0,2,5,3,14),bounds(27,0,2,30,3,14)));
        register("nightbloom_ottoman",wood,p->new RoomPieces.Stool(p,7,bounds(1,0,1,15,7,15)));
        register("nightbloom_sideboard",wood,p->new RoomPieces.Sideboard(p,
            bounds(0,3,1,48,16,15),bounds(1,0,2,4,3,14),bounds(44,0,2,47,3,14)),RoomPieces::hint);
        RoomPieces.storage("nightbloom_sideboard");
        register("nightbloom_table",wood,Table::new,RoomPieces::hint);
        register("nightbloom_throne",wood,p->new RoomPieces.Throne(p,
            bounds(1,0,1,15,8,15),bounds(1,8,12,15,27,15),bounds(3,27,12,13,30,15),
            bounds(0,7,1,3,14,12),bounds(13,7,1,16,14,12)));
        register("nightbloom_piano",wood,Piano::new,RoomPieces::hint);
        register("nightbloom_chandelier",Blocks.IRON_BLOCK,p->new RoomPieces.Pendant(p,15,
            bounds(6,10,6,10,16,10),bounds(3,0,3,13,10,13),bounds(0,-11,0,16,1,16),bounds(4,-15,4,12,-11,12)),RoomPieces::hint);
        register("nightbloom_lamp",wood,p->new RoomPieces.Lamp(p,14,
            bounds(5,0,5,11,8,11),bounds(3,8,3,13,16,13)));
        register("nightbloom_bat_lantern",wood,p->new RoomPieces.Lamp(p,13,
            bounds(3,1,3,13,11,13),bounds(5,11,6,11,15,10),bounds(5,0,5,11,1,11)));
        register("nightbloom_candle",wood,p->new RoomPieces.Lamp(p,12,
            bounds(3,0,3,13,3,13),bounds(6,3,6,10,10,10)));
        register("nightbloom_perfume",Blocks.GLASS,p->new FacingDecorationBlock(p,new double[][]{
            bounds(3,0,5,8,10,10),bounds(9,0,4,13,7,8)}));
        register("nightbloom_vanity_jar",Blocks.GLASS,p->new FacingDecorationBlock(p,bounds(5,0,5,11,6,11)));
        register("nightbloom_bouquet",Blocks.FLOWER_POT,p->new FacingDecorationBlock(p,new double[][]{
            bounds(5,0,5,11,7,11),bounds(2,7,2,14,15,14)}));
        register("nightbloom_pedestal",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(2,0,2,14,2,14),bounds(5,2,5,11,14,11),bounds(1,14,1,15,16,15)}));
        register("nightbloom_pumpkin_stack",Blocks.PUMPKIN,Pumpkins::new);
    }
    /** A real tray is consumed on placement and returned on removal, including a broken table. */
    private static final class Table extends FacingDecorationBlock {
        private static final BooleanProperty TRAY=BooleanProperty.create("tray");
        private static final BooleanProperty LIT=BlockStateProperties.LIT;
        private static final VoxelShape LOADED=Shapes.or(Block.box(0,7,0,16,9,16),
            Block.box(3,0,3,13,7,13),Block.box(3,9,3,13,12,13),Block.box(6,12,6,10,16,10));
        Table(Properties p){
            super(p.lightLevel(s->s.getValue(TRAY)&&s.getValue(LIT)?12:0),
                new double[][]{bounds(0,7,0,16,9,16),bounds(3,0,3,13,7,13)});
            registerDefaultState(defaultBlockState().setValue(TRAY,false).setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(TRAY,LIT);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            return s.getValue(TRAY)?LOADED:super.getShape(s,l,pos,ctx);
        }
        private static net.minecraft.world.item.Item candle(){return WoodlandCamp.block("nightbloom_candle").asItem();}
        @Override protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack held,BlockState s,Level l,BlockPos pos,
                Player p,InteractionHand hand,BlockHitResult hit){
            if(held.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(s.getValue(TRAY)||!held.is(candle()))return InteractionResult.PASS;
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(TRAY,true).setValue(LIT,true),UPDATE_ALL))held.consume(1,p);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!s.getValue(TRAY))return InteractionResult.PASS;
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()){
                if(!p.isSecondaryUseActive())l.setBlock(pos,s.cycle(LIT),UPDATE_ALL);
                else if(l.setBlock(pos,s.setValue(TRAY,false).setValue(LIT,false),UPDATE_ALL)){
                    var stack=candle().getDefaultInstance();
                    if(!p.getInventory().add(stack))popResource(l,pos,stack);
                }
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,net.minecraft.server.level.ServerLevel l,BlockPos pos,boolean moved){
            if(s.getValue(TRAY)&&!l.getBlockState(pos).is(this))popResource(l,pos,candle().getDefaultInstance());
            super.affectNeighborsAfterRemoval(s,l,pos,moved);
        }
    }
    private static final class Pumpkins extends RoomPieces.Tall {
        Pumpkins(Properties p){
            super(p.lightLevel(s->s.getValue(LIT)?13:0),bounds(1,0,1,15,10,15),
                  bounds(2,10,2,14,20,14),bounds(3,20,3,13,30,13),bounds(7,30,7,9,32,9));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult h){
            return toggle(s,l,pos,p,h);
        }
    }
    private static final class Drape extends RoomPieces.Large {
        private static final int[][] CELLS=box(1,3,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Drape(Properties p,boolean right){
            super(p,bounds(0,29,11,16,48,16),bounds(right?0:6,3,12,right?10:16,29,16));
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        private boolean attached(LevelReader l,BlockPos top,Direction facing){
            BlockPos wall=top.relative(facing.getOpposite());
            return l.getBlockState(wall).isFaceSturdy(l,wall,facing)
                || l.getBlockState(top.above()).isFaceSturdy(l,top.above(),Direction.DOWN);
        }
        @Override protected Direction placementFacing(BlockPlaceContext c){
            return c.getClickedFace().getAxis().isHorizontal()?c.getClickedFace():super.placementFacing(c);
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            return attached(l,pos.above(2-part(s)),s.getValue(FACING));
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return part(s)==2&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
    }
    /** Keep two ordinary bed pairs. Shared edges disappear independently on both halves.
     * Sleep, obstruction checks, respawns and broken-bed rules stay with vanilla. */
    private static final class JoinedBed extends BedBlock {
        private static final BooleanProperty LEFT=BooleanProperty.create("left");
        private static final BooleanProperty RIGHT=BooleanProperty.create("right");
        private static final java.util.Map<Direction,VoxelShape> HEAD=new java.util.EnumMap<>(Direction.class);
        static {
            for(Direction f:Direction.Plane.HORIZONTAL)HEAD.put(f,LongDecorationBlock.shape(new double[][]{
                bounds(0,0,0,16,9,16),bounds(0,9,0,16,19,2)},f));
        }
        JoinedBed(Properties p){
            super(DyeColor.PURPLE,p);
            registerDefaultState(defaultBlockState().setValue(LEFT,false).setValue(RIGHT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);
            b.add(LEFT,RIGHT);
        }
        private boolean joins(BlockState a,BlockState b){
            return b.is(this)&&a.getValue(FACING)==b.getValue(FACING)&&a.getValue(PART)==b.getValue(PART);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            BlockState s=super.getStateForPlacement(ctx);
            if(s==null)return null;
            Direction f=s.getValue(FACING);
            Level l=ctx.getLevel();
            BlockPos pos=ctx.getClickedPos();
            if(ctx.getPlayer()!=null&&!Authority.mayChange(l,ctx.getPlayer(),pos.relative(f)))return null;
            return s.setValue(LEFT,joins(s,l.getBlockState(pos.relative(f.getCounterClockWise()))))
                    .setValue(RIGHT,joins(s,l.getBlockState(pos.relative(f.getClockWise()))));
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos n,BlockState ns,RandomSource r){
            Direction f=s.getValue(FACING);
            if(dir==f.getCounterClockWise())return s.setValue(LEFT,joins(s,ns));
            if(dir==f.getClockWise())return s.setValue(RIGHT,joins(s,ns));
            return super.updateShape(s,l,t,pos,dir,n,ns,r);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            return s.getValue(PART)==BedPart.HEAD?HEAD.get(s.getValue(FACING)):super.getShape(s,l,pos,ctx);
        }
        @Override protected BlockState mirror(BlockState s,Mirror mirror){
            BlockState result=super.mirror(s,mirror);
            return mirror==Mirror.NONE?result:result.setValue(LEFT,s.getValue(RIGHT)).setValue(RIGHT,s.getValue(LEFT));
        }
    }
    static class Piano extends RoomPieces.Square {
        private static final int[] WHITE={0,2,4,5,7,9,11};
        private final boolean candle;
        Piano(Properties p){this(p,true);}
        Piano(Properties p,boolean candle){
            super(p.lightLevel(s->candle&&s.getValue(LIT)&&s.getValue(PART)==2?10:0),
                bounds(0,0,8,32,23,16),bounds(0,10,1,32,14,8),
                bounds(1,0,2,3,10,8),bounds(29,0,2,31,10,8),
                bounds(9,17,6,23,24,8),candle?bounds(1,23,9,5,30,13):bounds(0,22,8,32,23,16));
            this.candle=candle;
        }
        static int note(double across,double depth){
            // Two octaves. The short keys occupy only the back of the keyboard.
            double key=Math.clamp((across-2)/2,0,13.999);
            int index=(int)key;
            if(depth>=4.3){
                int boundary=(int)Math.round(key);
                if(boundary>0&&boundary<14&&Math.abs(key-boundary)<=.28){
                    int previous=WHITE[(boundary-1)%7];
                    if(previous!=4&&previous!=11)return 12*((boundary-1)/7)+previous+1;
                }
            }
            return 12*(index/7)+WHITE[index%7];
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit){
            if(candle&&player.isSecondaryUseActive())return toggle(s,l,pos,player,hit);
            if(!l.isClientSide()){
                Direction face=s.getValue(FACING),right=face.getCounterClockWise();
                var delta=hit.getLocation().subtract(net.minecraft.world.phys.Vec3.atCenterOf(masterPos(pos,s)));
                double across=8+16*(delta.x*right.getStepX()+delta.z*right.getStepZ());
                double depth=8-16*(delta.x*face.getStepX()+delta.z*face.getStepZ());
                int n=note(across,depth);
                l.playSound(null,pos,SoundEvents.NOTE_BLOCK_HARP.value(),SoundSource.BLOCKS,1f,
                    (float)Math.pow(2,(n-12)/12.0));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
