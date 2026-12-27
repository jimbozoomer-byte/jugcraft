package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** An orchard run. Loads live in the placed state. Picks and tablet patterns
 * always give the empty prop. Recover the contents separately exactly once. */
final class OrchardYard {
    private OrchardYard(){}
    private static final String PREFIX="orchard_";
    static void install(){
        var wood=Blocks.OAK_PLANKS;
        var straw=Blocks.HAY_BLOCK;
        register(PREFIX+"pickets",Blocks.OAK_FENCE,FenceBlock::new);
        register(PREFIX+"gate",Blocks.OAK_FENCE_GATE,p->new FenceGateBlock(WoodType.OAK,p));
        register(PREFIX+"coop",wood,Coop::new);
        register(PREFIX+"ramp",wood,p->new FacingDecorationBlock(p,new double[][]{
            bounds(2,0,1,14,3,5),bounds(2,2,5,14,5,9),bounds(2,4,9,14,7,13),bounds(2,6,13,14,9,16)}));
        register(PREFIX+"hutch",wood,p->new FacingDecorationBlock(p,bounds(1,0,1,15,14,15)));
        register(PREFIX+"waterer",wood,p->new Supply(p,true),RoomPieces::hint);
        register(PREFIX+"trough",wood,p->new Supply(p,false),RoomPieces::hint);
        register(PREFIX+"basket",wood,Basket::new,RoomPieces::hint);
        for(String name:new String[]{"feed","scatter"})
            register(PREFIX+name,straw,p->new FacingDecorationBlock(p.noCollision(),bounds(0,0,0,16,.3,16)));
        register(PREFIX+"tuft",straw,p->new FacingDecorationBlock(p.noCollision(),bounds(2,0,2,14,10,14)));
        register(PREFIX+"nest",straw,p->new FacingDecorationBlock(p,bounds(2,0,2,14,3,14)));
        register(PREFIX+"bundle",straw,p->new FacingDecorationBlock(p,bounds(2,0,4,14,7,12)));
        register(PREFIX+"bale",straw,p->new RoomPieces.Wide(p,bounds(1,0,1,31,14,15)));
        register(PREFIX+"bedding",wood,p->new FacingDecorationBlock(p,bounds(1,0,2,15,7,14)));
        register(PREFIX+"barrow",wood,Barrow::new,RoomPieces::hint);
        register(PREFIX+"rack",wood,p->new RoomPieces.Wide(p,bounds(3,1,5,30,16,11),bounds(3,0,4,5,2,14),bounds(27,0,4,29,2,14)));
        for(String name:new String[]{"fork","spade"})
            register(PREFIX+name,wood,p->new RoomPieces.Tall(p,bounds(5,0,9,11,7,12),bounds(7,7,10,9,24,15)));
        for(String name:new String[]{"stack","stagger","fork_stack","spade_stack"}){
            boolean offset=name.equals("stagger")||name.equals("spade_stack");
            register(PREFIX+name,straw,p->new RoomPieces.Square(p,bounds(1,0,1,31,13,15),
                bounds(offset?6:1,13,2,31,26,15)));
        }
    }
    private static final class Coop extends RoomPieces.Large {
        private static final int[][] CELLS=box(2,3,1);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,5);
        Coop(Properties p){
            super(p,bounds(1,0,2,16,18,14),bounds(16,7,2,31,8.5,14),bounds(16,8,2,19,22,14),
                bounds(28,8,2,31,22,14),bounds(19,8,13,28,22,14),bounds(16,0,2,18,7,14),
                bounds(29,0,2,31,7,14),bounds(16,20,1,32,25,15),bounds(0,17,1,16,21,15),
                bounds(8,21,4,24,37,14));
        }
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static void give(Level l,BlockPos pos,Player p,ItemStack result){
        if(!p.getInventory().add(result))Block.popResource(l,pos,result);
    }
    private static final class Supply extends FacingDecorationBlock {
        private static final BooleanProperty FULL=BooleanProperty.create("full");
        private final boolean water;
        Supply(Properties p,boolean water){
            super(p,water?bounds(1,0,1,15,14,15):bounds(1,0,2,15,6,14));this.water=water;
            registerDefaultState(defaultBlockState().setValue(FULL,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(FULL);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            if(stack.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            boolean full=s.getValue(FULL);
            if(water?!stack.is(full?Items.BUCKET:Items.WATER_BUCKET):full||!stack.is(Items.WHEAT_SEEDS))return InteractionResult.PASS;
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.cycle(FULL),UPDATE_ALL)){
                if(water)p.setItemInHand(hand,ItemUtils.createFilledResult(stack,p,new ItemStack(full?Items.WATER_BUCKET:Items.BUCKET)));
                else stack.consume(1,p);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(water||!s.getValue(FULL))return InteractionResult.PASS;
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.cycle(FULL),UPDATE_ALL))give(l,pos,p,new ItemStack(Items.WHEAT_SEEDS));
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moved){
            if(!water&&s.getValue(FULL)&&!l.getBlockState(pos).is(this))popResource(l,pos,new ItemStack(Items.WHEAT_SEEDS));
            super.affectNeighborsAfterRemoval(s,l,pos,moved);
        }
    }
    private static final class Basket extends FacingDecorationBlock {
        private static final IntegerProperty CONTENTS=IntegerProperty.create("contents",0,12);
        private static final String[] EGGS={"egg","brown_egg","blue_egg"};
        Basket(Properties p){super(p,bounds(1.6,0,2.6,14.4,6,13.4));}
        private static Item egg(int kind){return BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:"+EGGS[kind]));}
        private static int count(int n){return n==0?0:(n-1)%4+1;}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(CONTENTS);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            if(stack.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            int kind=0;while(kind<EGGS.length&&!stack.is(egg(kind)))kind++;
            if(kind==EGGS.length)return InteractionResult.PASS;
            int n=s.getValue(CONTENTS);
            if(count(n)==4||(n>0&&(n-1)/4!=kind)||!ItemStack.isSameItemSameComponents(stack,egg(kind).getDefaultInstance())
                    ||!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(CONTENTS,4*kind+count(n)+1),UPDATE_ALL))stack.consume(1,p);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            int n=s.getValue(CONTENTS);
            if(n==0)return InteractionResult.PASS;
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            int amount=p.isSecondaryUseActive()?count(n):1;
            int next=amount==count(n)?0:n-1;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(CONTENTS,next),UPDATE_ALL))give(l,pos,p,new ItemStack(egg((n-1)/4),amount));
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moved){
            int n=s.getValue(CONTENTS);
            if(n>0&&!l.getBlockState(pos).is(this))popResource(l,pos,new ItemStack(egg((n-1)/4),count(n)));
            super.affectNeighborsAfterRemoval(s,l,pos,moved);
        }
    }
    private static final class Barrow extends RoomPieces.Wide {
        private static final BooleanProperty LOADED=BooleanProperty.create("loaded");
        private static Item bundle(){return WoodlandCamp.block(PREFIX+"bundle").asItem();}
        Barrow(Properties p){
            super(p,bounds(10,6,2,27,12,14),bounds(21,0,6,29,8,10),bounds(11,0,3,13,6,13),
                bounds(1,6,3,11,9,5),bounds(1,6,11,11,9,13));
            registerDefaultState(defaultBlockState().setValue(LOADED,false));
        }
        @Override protected BooleanProperty lightProperty(){return LOADED;}
        private boolean change(BlockState s,Level l,BlockPos pos,Player p){
            var f=s.getValue(FACING);var base=masterPos(pos,s);var end=partPos(base,f,1);
            if(!isPart(l,base,0,f)||!isPart(l,end,1,f)||!mayChangeWhole(l,base,f,p))return false;
            if(!l.isClientSide()){
                boolean next=!s.getValue(LOADED);
                if(!l.setBlock(base,l.getBlockState(base).setValue(LOADED,next),UPDATE_ALL))return false;
                l.setBlock(end,l.getBlockState(end).setValue(LOADED,next),UPDATE_ALL);
            }
            return true;
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            if(stack.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(!stack.is(bundle())||s.getValue(LOADED))return InteractionResult.PASS;
            if(!ItemStack.isSameItemSameComponents(stack,bundle().getDefaultInstance())||!change(s,l,pos,p))return InteractionResult.FAIL;
            if(!l.isClientSide())stack.consume(1,p);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!s.getValue(LOADED))return InteractionResult.PASS;
            if(!change(s,l,pos,p))return InteractionResult.FAIL;
            if(!l.isClientSide())give(l,pos,p,new ItemStack(bundle()));
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moved){
            if(part(s)==0&&s.getValue(LOADED)&&!l.getBlockState(pos).is(this))popResource(l,pos,new ItemStack(bundle()));
            super.affectNeighborsAfterRemoval(s,l,pos,moved);
        }
    }
}
