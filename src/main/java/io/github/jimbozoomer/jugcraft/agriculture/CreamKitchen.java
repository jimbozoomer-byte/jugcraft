package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.menagerie.HouseholdCooking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** Cream kitchen. Drawers and the stove use the existing saved containers.
 * Small appliances schedule one finish tick per batch and never tick while idle. */
final class CreamKitchen {
    private CreamKitchen(){}
    private static final String PREFIX="milkglass_";
    private static Block piece(String name){return WoodlandCamp.block(PREFIX+name);}
    static void install(){
        var wood=Blocks.JUNGLE_PLANKS;
        var metal=Blocks.IRON_BLOCK;
        register(PREFIX+"upper",wood,Upper::new);
        for(String key:new String[]{"base","drawers"})
            register(PREFIX+key,wood,p->new RoomPieces.Cabinet(p,bounds(0,0,0,16,16,16)));
        register(PREFIX+"fridge",metal,Icebox::new,RoomPieces::hint);
        for(String key:new String[]{"upper","base","drawers","fridge"})RoomPieces.storage(PREFIX+key);
        register(PREFIX+"range",metal,p->new KitchenStoveBlock(p.lightLevel(KitchenStoveBlock::light)
            .pushReaction(PushReaction.IMMOVEABLE)),RoomPieces::hint);
        ((FabricBlockEntityType)JugcraftAgriculture.KITCHEN_STOVE_ENTITY).addValidBlock(piece("range"));
        register(PREFIX+"sink",wood,Sink::new,RoomPieces::hint);
        register(PREFIX+"kettle",metal,Kettle::new);
        register(PREFIX+"toaster",metal,Toaster::new,RoomPieces::hint);
        register(PREFIX+"press",metal,Press::new,RoomPieces::hint);
        register(PREFIX+"pendant",wood,Pendant::new);
        register(PREFIX+"cart",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(1,2,1,15,3,15),bounds(1,8,1,15,9,15),bounds(1,15,1,15,16,15),
            bounds(.5,0,.5,2,16,15.5),bounds(14,0,.5,15.5,16,15.5)}));
        register(PREFIX+"dispenser",metal,Dispenser::new,RoomPieces::hint);
        register(PREFIX+"cup",Blocks.BRICKS,p->new FacingDecorationBlock(p,bounds(6,0,6,11,4,10)));
        register(PREFIX+"water",Blocks.BRICKS,Cup::new,RoomPieces::hint);
    }

    private static final class Upper extends RoomPieces.Cabinet {
        Upper(Properties p){super(p,bounds(0,1,5,16,15,16));}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            Direction f=s.getValue(FACING);
            var back=pos.relative(f.getOpposite());
            return l.getBlockState(back).isFaceSturdy(l,back,f);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return canSurvive(s,l,pos)?s:Blocks.AIR.defaultBlockState();
        }
    }

    /** Upper and lower compartments intentionally have independent inventories. */
    private static final class Icebox extends RoomPieces.Tall implements EntityBlock {
        Icebox(Properties p){
            super(p.pushReaction(PushReaction.IMMOVEABLE),bounds(.3,0,.4,15.7,32,16));
            registerDefaultState(defaultBlockState().setValue(KitchenCabinetBlock.OPEN,false));
        }
        @Override protected BooleanProperty lightProperty(){return KitchenCabinetBlock.OPEN;}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new KitchenCabinetBlockEntity(pos,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()&&l.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity drawer)p.openMenu(drawer);
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r){
            if(l.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity drawer)drawer.recheckOpen();
        }
    }
    private static final class Kettle extends StovetopBlock {
        Kettle(Properties p){super(p,bounds(1,0,3,13,12,13));}
        @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r){
            if(!s.getValue(HEATED)||r.nextInt(3)!=0)return;
            Direction spout=s.getValue(FACING).getCounterClockWise();
            l.addParticle(ParticleTypes.CLOUD,pos.getX()+.5+.38*spout.getStepX(),pos.getY()+.49,
                pos.getZ()+.5+.38*spout.getStepZ(),.008*spout.getStepX(),.038,.008*spout.getStepZ());
        }
    }
    private static final class Pendant extends RoomPieces.Lamp {
        Pendant(Properties p){super(p,15,bounds(.4,2,.4,15.6,9,15.6),bounds(7,9,7,9,16,9));}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            return l.getBlockState(pos.above()).isFaceSturdy(l,pos.above(),Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return canSurvive(s,l,pos)?s:Blocks.AIR.defaultBlockState();
        }
    }
    private static ItemStack water(){return PotionContents.createItemStack(Items.POTION,Potions.WATER);}
    private static ItemStack fill(ItemStack held,boolean buckets){
        if(held.is(Items.GLASS_BOTTLE))return water();
        if(held.is(piece("cup").asItem()))return new ItemStack(piece("water"));
        if(buckets&&held.is(Items.BUCKET))return new ItemStack(Items.WATER_BUCKET);
        return ItemStack.EMPTY;
    }
    private static void pour(Level l,BlockPos pos,Player p,InteractionHand hand,ItemStack held,ItemStack result){
        p.setItemInHand(hand,ItemUtils.createFilledResult(held,p,result));
        l.playSound(null,pos,SoundEvents.BOTTLE_FILL,SoundSource.BLOCKS,.65F,1);
    }
    private static final class Cup extends FacingDecorationBlock {
        Cup(Properties p){super(p,bounds(6,0,6,11,4,10));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            var empty=piece("cup").defaultBlockState().setValue(FACING,s.getValue(FACING));
            if(!l.isClientSide()&&l.setBlock(pos,empty,UPDATE_ALL)){
                // Consume the water. The placed cup is the remaining container.
                water().finishUsingItem(l,p);
                l.playSound(null,pos,SoundEvents.GENERIC_DRINK.value(),SoundSource.PLAYERS,.65F,1);
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Sink extends FacingDecorationBlock {
        Sink(Properties p){super(p,new double[][]{bounds(0,0,1,16,8,16),bounds(0,8,0,16,10,16),
            bounds(0,10,0,16,16,2),bounds(0,10,13,16,16,16),bounds(0,10,2,2,16,13),
            bounds(14,10,2,16,16,13),bounds(7,16,10,9,21,15)});}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            var result=fill(held,true);
            if(result.isEmpty())return InteractionResult.PASS;
            if(!l.isClientSide())pour(l,pos,p,hand,held,result);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Dispenser extends RoomPieces.Tall {
        private static final IntegerProperty LEVEL=IntegerProperty.create("level",0,3);
        Dispenser(Properties p){
            super(p,bounds(.5,0,.5,15.5,11.5,15.5),bounds(3,11.5,3,13,22.5,13.5));
            registerDefaultState(defaultBlockState().setValue(LEVEL,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(LEVEL);
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            var base=masterPos(pos,s);
            var bottom=l.getBlockState(base);var top=l.getBlockState(base.above());
            if(!bottom.is(this)||!top.is(this))return InteractionResult.FAIL;
            int n=bottom.getValue(LEVEL);
            boolean refill=held.is(Items.WATER_BUCKET);
            var result=refill?new ItemStack(Items.BUCKET):fill(held,false);
            if(result.isEmpty())return InteractionResult.PASS;
            if((refill?n==3:n==0)||!Authority.mayChange(l,p,base)||!Authority.mayChange(l,p,base.above()))return InteractionResult.FAIL;
            if(!l.isClientSide()){
                int next=refill?3:n-1;
                if(!l.setBlock(base,bottom.setValue(LEVEL,next),UPDATE_ALL))return InteractionResult.FAIL;
                l.setBlock(base.above(),top.setValue(LEVEL,next),UPDATE_ALL);
                pour(l,pos,p,hand,held,result);
            }
            return InteractionResult.SUCCESS;
        }
    }

    // Each appliance can hold only its exact, unmodified ingredient. A single
    // block state records the count and phase, including across chunk unloads.
    private static final class Press extends Batch {
        private static final IntegerProperty STAGE=IntegerProperty.create("stage",0,3);
        Press(Properties p){super(p,true);}
        @Override IntegerProperty stage(){return STAGE;}
    }
    private static final class Toaster extends Batch {
        private static final IntegerProperty STAGE=IntegerProperty.create("stage",0,6);
        Toaster(Properties p){super(p,false);}
        @Override IntegerProperty stage(){return STAGE;}
    }
    private abstract static class Batch extends FacingDecorationBlock {
        private final boolean press;
        private final java.util.Map<Direction,VoxelShape> loaded=new java.util.EnumMap<>(Direction.class);
        abstract IntegerProperty stage();
        Batch(Properties p,boolean press){
            super(p.pushReaction(PushReaction.IMMOVEABLE),press?bounds(.5,0,.7,15.5,6.2,14):bounds(0,0,3,15,8,13));
            this.press=press;
            registerDefaultState(defaultBlockState().setValue(stage(),0));
            for(Direction f:Direction.Plane.HORIZONTAL)loaded.put(f,LongDecorationBlock.shape(press?
                new double[][]{bounds(.5,0,1,15.5,6,14),bounds(1,6,6,15,15,15)}:
                new double[][]{bounds(0,0,3,15,8,13),bounds(4,8,5,12,12,11)},f));
        }
        private int capacity(){return press?1:2;}
        private int count(int n){return n==0?0:(n-1)%capacity()+1;}
        private int phase(int n){return n==0?-1:(n-1)/capacity();}
        private Item food(boolean done){
            String id=press?(done?"cheese_toastie":"cheese_sandwich"):(done?"toast":"bread_slice");
            return BuiltInRegistries.ITEM.getValue(Jugcraft.id("household_"+id));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(stage());
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            int n=s.getValue(stage());
            return n!=0&&phase(n)!=1?loaded.get(s.getValue(FACING)):super.getShape(s,l,pos,ctx);
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            if(held.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(!held.is(food(false)))return InteractionResult.PASS;
            int n=s.getValue(stage());
            if(n>=capacity()||!ItemStack.isSameItemSameComponents(held,food(false).getDefaultInstance())
                    ||!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(stage(),n+1),UPDATE_ALL))held.consume(1,p);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            int n=s.getValue(stage());
            if(n==0)return InteractionResult.PASS;
            if(phase(n)==1||!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(l instanceof ServerLevel server){
                if(phase(n)==2||p.isSecondaryUseActive()){
                    if(l.setBlock(pos,s.setValue(stage(),0),UPDATE_ALL)){
                        var stack=new ItemStack(food(phase(n)==2),count(n));
                        if(!p.getInventory().add(stack))popResource(l,pos,stack);
                    }
                }else{
                    int ticks=HouseholdCooking.toasterTicks(server,food(false),food(true));
                    // A recently broken appliance may still have a scheduled finish here.
                    if(ticks==0||server.getBlockTicks().hasScheduledTick(pos,this))return InteractionResult.FAIL;
                    if(l.setBlock(pos,s.setValue(stage(),n+capacity()),UPDATE_ALL)){
                        server.scheduleTick(pos,this,ticks);
                        l.playSound(null,pos,SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.5F,.8F);
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r){
            int n=s.getValue(stage());
            if(phase(n)!=1)return;
            l.setBlock(pos,s.setValue(stage(),n+capacity()),UPDATE_ALL);
            l.playSound(null,pos,SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.BLOCKS,.55F,1.6F);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moved){
            int n=s.getValue(stage());
            if(n!=0&&!l.getBlockState(pos).is(this))popResource(l,pos,new ItemStack(food(phase(n)==2),count(n)));
            super.affectNeighborsAfterRemoval(s,l,pos,moved);
        }
    }
}
