package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** A walk-through library. A bookcase stores its arrangement in the block state.
 * Only the hands and pendulum need per-frame rendering. */
final class WalnutLibrary {
    private WalnutLibrary(){}
    static void install(){
        var wood=Blocks.DARK_OAK_PLANKS;
        register("folio_cubby",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(0,0,0,16,1.5,16),bounds(0,14.5,0,16,16,16),bounds(0,1.5,14,16,14.5,16),
            bounds(0,1.5,0,1.5,14.5,14),bounds(14.5,1.5,0,16,14.5,14)}));
        register("folio_books",wood,Books::new,RoomPieces::hint);
        for(String name:new String[]{"folio_drawer","folio_cupboard"}){
            register(name,wood,p->new RoomPieces.Cabinet(p,bounds(0,0,0,16,16,16)));
            RoomPieces.storage(name);
        }
        register("folio_steps",wood,p->new FacingDecorationBlock(p,bounds(2,0,13,14,16,15)));
        register("folio_ladder",wood,p->new RoomPieces.Tall(p,bounds(2,0,13,14,32,15)));
        register("folio_armchair",wood,p->new RoomPieces.Throne(p,
            bounds(1,0,1,15,8,15),bounds(1,8,12,15,21,16),bounds(.5,8,1,3,13,12),bounds(13,8,1,15.5,13,12)));
        register("folio_chair",wood,p->new RoomPieces.Throne(p,
            bounds(1,6,1,15,9,14),bounds(1,9,12,15,20,15),bounds(1,0,1,3,13,14),bounds(13,0,1,15,13,14)));
        register("folio_table",wood,Table::new);
        register("folio_desk",wood,p->new RoomPieces.Sideboard(p,bounds(0,13.5,0,48,16,16),
            bounds(1,0,1,15,14,15),bounds(33,0,1,47,14,15),bounds(15,11.5,2,33,14,14)),RoomPieces::hint);
        RoomPieces.storage("folio_desk");
        register("folio_plinth",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(0,13.5,0,16,16,16),bounds(1,0,1,15,13.5,15)}));
        register("folio_clock",wood,Longcase::new);
        ((FabricBlockEntityType)WoodlandCamp.MECHANISM).addValidBlock(WoodlandCamp.block("folio_clock"));
        register("folio_chess",wood,p->new FacingDecorationBlock(p,bounds(.5,0,.5,15.5,5,15.5)));
        register("folio_quill",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(4,0,3,11,5,10),bounds(0,5,5,8,15,11)}));
        register("folio_easel",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(.5,1,4,15.5,14,9),bounds(7,0,8,9,12,13)}));
        register("folio_sign",wood,Sign::new);
        register("folio_globe",wood,Globe::new,RoomPieces::hint);
        register("folio_vase",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(4.5,0,4.5,11.5,10,11.5),bounds(2,10,2,14,20,14)}));
        register("folio_flush",wood,p->new MountedLight(p,false,bounds(1,10,1,15,16,15)));
        register("folio_hanging",wood,p->new MountedLight(p,false,bounds(1,1,1,15,7,15),bounds(6,7,6,10,16,10)));
        register("folio_sconce",wood,p->new MountedLight(p,true,bounds(3,6,3,13,15,12),bounds(5,2,8,11,10,16)));
        register("folio_lamp",wood,p->new RoomPieces.Lamp(p,14,bounds(3,6,3,13,16,13),bounds(4,0,4,12,6,12)));
        register("folio_pendant",wood,Pendant::new);
    }

    private static final class Books extends FacingDecorationBlock {
        private static final IntegerProperty LAYOUT=IntegerProperty.create("layout",0,9);
        Books(Properties p){super(p,bounds(0,0,0,16,16,16));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(LAYOUT);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            int n=Math.floorMod(s.getValue(LAYOUT)+(p.isSecondaryUseActive()?-1:1),10);
            if(!l.isClientSide())l.setBlock(pos,s.setValue(LAYOUT,n),UPDATE_ALL);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Globe extends FacingDecorationBlock {
        private static final BooleanProperty SIDE=BooleanProperty.create("hemisphere");
        Globe(Properties p){
            super(p,bounds(2.5,0,2.5,13.5,15,13.5));
            registerDefaultState(defaultBlockState().setValue(SIDE,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(SIDE);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide())l.setBlock(pos,s.cycle(SIDE),UPDATE_ALL);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Table extends RoomPieces.Large {
        private static final int[][] CELLS=box(3,1,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Table(Properties p){super(p,bounds(0,13.5,0,48,16,16),bounds(4,0,1,12,2,15),bounds(37,0,1,45,2,15),
            bounds(5,2,4,10,14,12),bounds(38,2,4,43,14,12),bounds(4,4,7,44,6,9));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    static final class Longcase extends RoomPieces.Tall implements EntityBlock {
        Longcase(Properties p){super(p,bounds(1,0,3,15,6,13),bounds(3,6,4,13,18,12),bounds(1,18,3,15,32,13));}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){
            return part(s)==1?new WoodlandCamp.Mechanism(pos,s):null;
        }
    }
    private static final class Sign extends RoomPieces.Tall {
        Sign(Properties p){super(p,bounds(6.8,1,0,9.2,20,15.5),bounds(7,20,0,9,31,16));}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            Direction f=s.getValue(FACING);
            BlockPos mount=masterPos(pos,s).above().relative(f.getOpposite());
            return l.getBlockState(mount).isFaceSturdy(l,mount,f);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos next,BlockState ns,RandomSource r){
            return dir==s.getValue(FACING).getOpposite()&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
    }
    private static final class MountedLight extends RoomPieces.Lamp {
        private final boolean wall;
        MountedLight(Properties p,boolean wall,double[]... bounds){super(p,14,bounds);this.wall=wall;}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            Direction dir=wall?s.getValue(FACING).getOpposite():Direction.UP;
            BlockPos mount=pos.relative(dir);
            return l.getBlockState(mount).isFaceSturdy(l,mount,dir.getOpposite());
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos next,BlockState ns,RandomSource r){
            return canSurvive(s,l,pos)?s:Blocks.AIR.defaultBlockState();
        }
    }
    private static final class Pendant extends RoomPieces.Large {
        private static final int[][] CELLS={{0,0,0},{1,0,0},{0,-1,0},{1,-1,0}};
        private static final IntegerProperty PART=IntegerProperty.create("part",0,3);
        Pendant(Properties p){super(p.lightLevel(s->s.getValue(LIT)?15:0),
            bounds(0,3,5,32,8,11),bounds(1,7,7,31,16,9),
            bounds(1,-9,6,5,3,10),bounds(7,-13,6,11,3,10),bounds(14,-10,6,18,3,10),
            bounds(21,-15,6,25,3,10),bounds(27,-11,6,31,3,10));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            BlockPos at=masterPos(pos,s).above();
            return l.getBlockState(at).isFaceSturdy(l,at,Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos next,BlockState ns,RandomSource r){
            return dir==Direction.UP&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,hit);
        }
    }
}
