package io.github.jimbozoomer.jugcraft.agriculture;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** Ashcombe village workshop. The two hearths share vanilla smelting, fuel and saved inventories. */
final class VillageSmithy {
    private VillageSmithy(){}
    static void install(){
        Block wood=Blocks.SPRUCE_PLANKS,stone=Blocks.STONE_BRICKS,iron=Blocks.IRON_BLOCK;
        register("ashcombe_chimney_forge",stone,Chimney::new,RoomPieces::hint);
        register("ashcombe_brick_forge",stone,Compact::new,RoomPieces::hint);
        for(String id:new String[]{"ashcombe_chimney_forge","ashcombe_brick_forge"}){
            ((FabricBlockEntityType)BlockEntityTypes.FURNACE).addValidBlock(WoodlandCamp.block(id));
        }
        register("ashcombe_workbench",wood,Bench::new,RoomPieces::hint);
        register("ashcombe_grinding_wheel",wood,p->new Wheel(p));
        register("ashcombe_anvil",iron,p->new FacingDecorationBlock(p,new double[][]{
            bounds(2,0,3,14,3,13),bounds(4,3,5,12,9,11),bounds(0,9,3,16,12,13),bounds(4,12,4,13,15,12)}));
        register("ashcombe_lantern",iron,p->new RoomPieces.Lamp(p,14,bounds(4,0,4,12,10,12),bounds(6,10,6,10,13,10)));
        register("ashcombe_quench_tub",wood,p->new FacingDecorationBlock(p,bounds(1,0,1,15,13,15)));
        register("ashcombe_stock_bin",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(1,0,1,15,10,15),bounds(3,10,3,13,16,13)}));
        register("ashcombe_iron_basket",iron,p->new FacingDecorationBlock(p,bounds(2,0,2,14,16,14)));
        register("ashcombe_metalwork_panel",wood,Panel::new);
        register("ashcombe_iron_sample",wood,p->new WallDecorationBlock(p,2,2,14));
        register("ashcombe_shop_sign",wood,p->new WallFit(p,15,bounds(6,1,1,10,11,14),bounds(7,10,0,9,16,16)));
        register("ashcombe_display_stand",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(0,0,4,16,2,12),bounds(1,2,6,15,15,10)}));
        register("ashcombe_barrow",wood,p->new Barrow(p));
        register("ashcombe_loose_stone",stone,p->new FacingDecorationBlock(p,bounds(3,0,4,13,5,12)));
        register("ashcombe_rubble",stone,p->new FacingDecorationBlock(p.noCollision(),bounds(1,0,1,15,2,15)));
        register("ashcombe_offcuts",stone,p->new FacingDecorationBlock(p,new double[][]{
            bounds(1,0,1,15,9,15),bounds(3,9,4,12,15,12)}));
        register("ashcombe_split_log",wood,p->new FacingDecorationBlock(p,bounds(1,0,5,15,4,11)));
        register("ashcombe_crossed_logs",wood,p->new FacingDecorationBlock(p,bounds(1,0,1,15,8,15)));
        register("ashcombe_fanned_logs",wood,p->new FacingDecorationBlock(p,bounds(0,0,1,16,7,15)));
        register("ashcombe_stacked_logs",wood,p->new FacingDecorationBlock(p,bounds(1,0,1,15,12,15)));
        register("ashcombe_log_cradle",wood,p->new RoomPieces.Wide(p,bounds(0,0,1,32,14,15)));
    }

    private static final class WallFit extends WallDecorationBlock {
        private final java.util.Map<Direction,net.minecraft.world.phys.shapes.VoxelShape> shapes=new java.util.EnumMap<>(Direction.class);
        WallFit(Properties p,double depth,double[]... boxes){
            super(p,depth,0,16);
            for(Direction f:Direction.Plane.HORIZONTAL)shapes.put(f,LongDecorationBlock.shape(boxes,f));
        }
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,
                BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext c){return shapes.get(s.getValue(FACING));}
    }
    private static final class Panel extends RoomPieces.Wide {
        Panel(Properties p){super(p,bounds(0,3,14,32,13,16));}
        @Override protected Direction placementFacing(net.minecraft.world.item.context.BlockPlaceContext c){
            return c.getClickedFace().getAxis().isHorizontal()?c.getClickedFace():super.placementFacing(c);
        }
        @Override protected boolean canSurvive(BlockState s,net.minecraft.world.level.LevelReader l,BlockPos pos){
            Direction f=s.getValue(FACING);
            BlockPos at=masterPos(pos,s).relative(f.getOpposite());
            return backed(l,at,f)&&backed(l,at.relative(f.getCounterClockWise()),f);
        }
        private boolean backed(net.minecraft.world.level.LevelReader l,BlockPos at,Direction f){
            BlockState support=l.getBlockState(at);
            if(support.getBlock() instanceof Chimney chimney){
                return support.getValue(FACING)==f && (chimney.part(support)==4||chimney.part(support)==5);
            }
            return support.isFaceSturdy(l,at,f);
        }
        @Override protected BlockState updateShape(BlockState s,net.minecraft.world.level.LevelReader l,net.minecraft.world.level.ScheduledTickAccess t,
                BlockPos pos,Direction dir,BlockPos n,BlockState ns,net.minecraft.util.RandomSource r){
            return dir==s.getValue(FACING).getOpposite()&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
    }
    private static final class Barrow extends RoomPieces.Wide {
        Barrow(Properties p){super(p.lightLevel(s->s.getValue(LIT)&&s.getValue(PART)==0?12:0),
            bounds(13,4,2,31,12,14),bounds(1,7,2,13,9,4),bounds(1,7,12,13,9,14),
            bounds(25,0,6,32,7,10),bounds(13,0,3,15,4,13),bounds(15,12,4,28,16,12));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,hit);
        }
    }
    private static final class Bench extends RoomPieces.Wide {
        Bench(Properties p){super(p,bounds(0,13,0,32,16,16),bounds(2,0,2,5,13,14),bounds(27,0,2,30,13,14));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()){
                BlockPos root=masterPos(pos,s);
                p.openMenu(new SimpleMenuProvider((id,inv,who)->new CraftingMenu(id,inv,ContainerLevelAccess.create(l,pos)){
                    @Override public boolean stillValid(Player user){
                        return l.getBlockState(root).is(Bench.this) && user.isWithinBlockInteractionRange(pos,4.0);
                    }
                },Component.translatable("container.crafting")));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Wheel extends FacingDecorationBlock {
        Wheel(Properties p){super(p,new double[][]{bounds(1,0,2,15,9,14),bounds(3,7,5,13,16,11)});}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()){
                l.playSound(null,pos,SoundEvents.GRINDSTONE_USE,SoundSource.BLOCKS,.55f,1.1f);
                p.openMenu(new SimpleMenuProvider((id,inv,who)->new GrindstoneMenu(id,inv,ContainerLevelAccess.create(l,pos)){
                    @Override public boolean stillValid(Player user){
                        return l.getBlockState(pos).is(Wheel.this)&&user.isWithinBlockInteractionRange(pos,4.0);
                    }
                },Component.translatable("container.grindstone_title")));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private abstract static class Forge extends RoomPieces.Large implements EntityBlock {
        Forge(Properties p,double[]... shapes){
            super(p.lightLevel(s->s.getValue(LIT)?13:0),shapes);
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){
            return part(state)==0?new FurnaceBlockEntity(pos,state):null;
        }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState s,BlockEntityType<T> type){
            if(level.isClientSide()||part(s)!=0||type!=BlockEntityTypes.FURNACE)return null;
            return (world,pos,state,entity)->{
                AbstractFurnaceBlockEntity.serverTick((ServerLevel)world,pos,state,(FurnaceBlockEntity)entity);
                boolean burning=world.getBlockState(pos).getValue(LIT);
                if(burning==state.getValue(LIT))return;
                Direction f=state.getValue(FACING);
                for(int i=1;i<cells().length;i++){
                    BlockPos at=partPos(pos,f,i);
                    if(isPart(world,at,i,f))world.setBlock(at,world.getBlockState(at).setValue(LIT,burning),UPDATE_ALL);
                }
            };
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()&&l.getBlockEntity(masterPos(pos,s)) instanceof FurnaceBlockEntity furnace)p.openMenu(furnace);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Compact extends Forge {
        private static final int[][] CELLS=box(2,2,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,3);
        Compact(Properties p){super(p,bounds(0,0,0,32,11,16),bounds(0,11,13,32,27,16),
            bounds(0,11,6,5,21,13),bounds(27,11,6,32,21,13),bounds(0,21,6,32,27,13));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Chimney extends Forge {
        // The projecting hearth occupies just the bottom row in front. The chimney
        // sits behind it, leaving room above the coals for a separate wall panel.
        private static final int[][] CELLS={{0,0,0},{1,0,0},{0,0,1},{1,0,1},{0,1,1},{1,1,1},
            {0,2,1},{1,2,1},{0,3,1},{1,3,1}};
        private static final IntegerProperty PART=IntegerProperty.create("part",0,9);
        Chimney(Properties p){super(p,bounds(6,0,1,26,13,16),bounds(0,0,16,32,13,32),
            bounds(0,13,16,6,21,32),bounds(26,13,16,32,21,32),bounds(6,13,28,26,21,32),
            bounds(0,21,16,32,30,32),bounds(5,30,16,27,35,32),bounds(8,35,16,24,62,32),
            bounds(7,62,16,25,64,32));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
}
