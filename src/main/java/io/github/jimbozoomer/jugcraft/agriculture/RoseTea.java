package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

/** Small, finite serving arrangements. Only default stacks can enter, so a
 * named or modified dessert can never lose its components in the display. */
final class RoseTea {
    private RoseTea(){}
    private static final String CUP="sugartea_cupcake",PLATE="sugartea_plate",COCOA="chocolate_milkshake";
    private static Item item(String id){return BuiltInRegistries.ITEM.getValue(Identifier.parse("jugcraft:"+id));}
    static void install(){
        var ceramic=Blocks.BRICKS;
        register(CUP,ceramic,p->new FacingDecorationBlock(p,bounds(5,0,5,11,9,11)),
            (block,p)->RoomPieces.hint(block,p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(.4f).build())));
        register(PLATE,ceramic,Plate::new,RoomPieces::hint);
        register("sugartea_platter",ceramic,Platter::new,RoomPieces::hint);
        register("sugartea_jar",ceramic,Jar::new,RoomPieces::hint);
        register("sugartea_glass",ceramic,p->new Glass(p,false),RoomPieces::hint);
        register("sugartea_mug",ceramic,p->new Glass(p,true),RoomPieces::hint);
    }
    private abstract static class Service extends FacingDecorationBlock {
        Service(Properties p,double[] box){
            super(p,box);
            registerDefaultState(defaultBlockState().setValue(key(),0));
        }
        abstract IntegerProperty key();
        abstract int add(int n,ItemStack s);
        abstract String last(int n);
        abstract int pop(int n);
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(key());
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            if(held.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            int n=s.getValue(key()),next=add(n,held);
            if(next<0)return InteractionResult.PASS;
            if(!ItemStack.isSameItemSameComponents(held,held.getItem().getDefaultInstance())||!Authority.mayChange(l,p,pos))
                return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(key(),next),UPDATE_ALL)){
                held.consume(1,p);
                l.playSound(null,pos,SoundEvents.WOOL_PLACE,SoundSource.BLOCKS,.5f,1.15f);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            int n=s.getValue(key());
            if(n==0)return InteractionResult.PASS;
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(key(),pop(n)),UPDATE_ALL)){
                ItemStack back=new ItemStack(item(last(n)));
                if(!p.getInventory().add(back))popResource(l,pos,back);
                l.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.42f,1);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moved){
            if(!l.getBlockState(pos).is(this)){
                for(int n=s.getValue(key());n!=0;n=pop(n))popResource(l,pos,new ItemStack(item(last(n))));
            }
            super.affectNeighborsAfterRemoval(s,l,pos,moved);
        }
    }
    private static final class Plate extends Service {
        private static final IntegerProperty CONTENTS=IntegerProperty.create("contents",0,7);
        private static final String[] FOOD={CUP,"pancakes","cavern_sundae","blueberry_tart_slice"};
        private static final VoxelShape[] SHAPES=java.util.stream.DoubleStream.of(2.15,4.3,6.45,8.6,10,7.3,12,7)
            .mapToObj(h->Block.box(2,0,2,14,h,14)).toArray(VoxelShape[]::new);
        Plate(Properties p){super(p,bounds(2,0,2,14,2,14));}
        IntegerProperty key(){return CONTENTS;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){
            return SHAPES[s.getValue(CONTENTS)];
        }
        int add(int n,ItemStack s){
            if(n<3&&s.is(item(PLATE)))return n+1;
            if(n==0)for(int i=0;i<FOOD.length;i++)if(s.is(item(FOOD[i])))return 4+i;
            return -1;
        }
        String last(int n){return n<4?PLATE:FOOD[n-4];}
        int pop(int n){return n<4?n-1:0;}
    }
    private static final class Platter extends Service {
        private static final IntegerProperty CONTENTS=IntegerProperty.create("contents",0,38);
        private static final String PIE="strawberry_pie_slice",TART="strawberry_tart_slice",CHOC="chocolate_pie_slice";
        private static final VoxelShape EMPTY=Block.box(.5,0,.5,15.5,2.15,15.5);
        private static final VoxelShape CAKES=Block.box(.5,0,.5,15.5,10,15.5);
        Platter(Properties p){super(p,bounds(.5,0,.5,15.5,6,15.5));}
        IntegerProperty key(){return CONTENTS;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){
            int n=s.getValue(CONTENTS);
            return n==0?EMPTY:n<=4?CAKES:super.getShape(s,l,pos,c);
        }
        // 1..4 cupcakes, 5..8 quarters. Above that a leading 1 and up to four
        // bits remember the order of the two kinds of pastry. Remove newest first.
        int add(int n,ItemStack s){
            if(s.is(item(CUP))&&n<4)return n+1;
            if(s.is(item(PIE))&&(n==0||n>=5&&n<8))return n==0?5:n+1;
            if((s.is(item(TART))||s.is(item(CHOC)))&&(n==0||n>=9&&n<23))
                return 7+2*(n==0?1:n-7)+(s.is(item(CHOC))?1:0);
            return -1;
        }
        String last(int n){return n<=4?CUP:n<=8?PIE:(n-7)%2==0?TART:CHOC;}
        int pop(int n){
            if(n<=8)return n==5?0:n-1;
            return n<=10?0:7+(n-7)/2;
        }
    }
    private static final class Glass extends Service {
        private static final IntegerProperty CONTENTS=IntegerProperty.create("contents",0,1);
        final boolean mug;
        Glass(Properties p,boolean mug){
            super(p,mug?bounds(4.75,0,4.75,14,9,11.25):bounds(5.7,0,5.7,10.3,5,10.3));
            this.mug=mug;
        }
        IntegerProperty key(){return CONTENTS;}
        int add(int n,ItemStack s){return n==0&&s.is(item(last(1)))?1:-1;}
        String last(int n){return mug?"strawberry_milkshake":COCOA;}
        int pop(int n){return 0;}
    }
    private static final class Jar extends Service {
        private static final IntegerProperty CONTENTS=IntegerProperty.create("contents",0,4);
        Jar(Properties p){super(p,bounds(2.5,0,1,13.5,15,13.5));}
        IntegerProperty key(){return CONTENTS;}
        int add(int n,ItemStack s){return n<4&&s.is(item(COCOA))?n+1:-1;}
        String last(int n){return COCOA;}
        int pop(int n){return n-1;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            int n=s.getValue(CONTENTS);
            BlockPos target=pos.relative(s.getValue(FACING));
            BlockState glass=l.getBlockState(target);
            if(n==0||!(glass.getBlock() instanceof Glass g)||g.mug||glass.getValue(g.key())!=0)
                return super.useWithoutItem(s,l,pos,p,hit);
            if(!Authority.mayChange(l,p,pos)||!Authority.mayChange(l,p,target))return InteractionResult.FAIL;
            if(!l.isClientSide()&&l.setBlock(pos,s.setValue(CONTENTS,n-1),UPDATE_ALL)){
                if(l.getBlockState(target)!=glass||!l.setBlock(target,glass.setValue(g.key(),1),UPDATE_ALL)){
                    if(!l.getBlockState(pos).is(this)||!l.setBlock(pos,s,UPDATE_ALL))popResource(l,pos,new ItemStack(item(COCOA)));
                    return InteractionResult.FAIL;
                }
                l.playSound(null,pos,SoundEvents.BOTTLE_FILL,SoundSource.BLOCKS,.6f,1.12f);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
