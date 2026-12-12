package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.StationFittings.FACE;

/** The last pictures of a lunar survey. A print can start a second
 * darkroom anywhere. Nothing remembers a player or a visit order. */
final class FieldPlates {
    static final String[] NAMES={"earthrise","groundfall","silk_cave"};
    static final Block[] CAMERAS=new Block[3], PRINTS=new Block[3];
    static final IntegerProperty SILK=IntegerProperty.create("silk",0,2);
    static final Block ROOST=block("glass_moth_roost",wood().randomTicks()
            .lightLevel(s->5+4*s.getValue(SILK)),Roost::new);
    static final Item COCOON=item("glass_moth_cocoon",Item::new);
    static final Item NOTES=item("lunar_field_book",Book::new);
    private static BlockBehaviour.Properties wood(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion();
    }
    static void register(){
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("lunar_survey"),SurveyField.CODEC);
        for(int i=0;i<NAMES.length;i++){
            int plate=i;
            CAMERAS[i]=block(NAMES[i]+"_camera",wood(),p->new Negative(p,plate,false));
            PRINTS[i]=block(NAMES[i]+"_print",wood().lightLevel(s->4).noCollision(),p->new Negative(p,plate,true));
        }
    }
    private static void tell(Player p,String key,Object...args){
        p.sendSystemMessage(Component.translatable("survey.jugcraft."+key,args));
    }
    static final int PAGES=8;
    private static final String PAGE="jugcraft_survey_page";
    static int page(ItemStack book){
        return Math.floorMod(book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY)
                .copyTag().getIntOr(PAGE,0),PAGES);
    }
    private static final class Book extends Item {
        Book(Properties p){super(p.stacksTo(1));}
        @Override public InteractionResult use(Level level,Player user,InteractionHand hand){
            if(user instanceof ServerPlayer p){
                var w=p.level();
                if(!w.dimension().equals(MOON))tell(p,"moon");
                else {
                    // All bearings come from seed math, even far beyond the
                    // explored frontier. Never load terrain to check a camera.
                    var held=p.getItemInHand(hand);
                    int index=p.isShiftKeyDown()?(page(held)+1)%PAGES:0;
                    if(page(held)!=index)CustomData.update(DataComponents.CUSTOM_DATA,held,tag->{
                        if(index==0)tag.remove(PAGE);
                        else tag.putInt(PAGE,index);
                    });
                    tell(p,"bearing",index+1,PAGES);
                    for(var mark:SurveyField.nearest(w,p.blockPosition(),index))
                        tell(p,"where_"+mark.kind(),mark.center().getX(),mark.center().getZ());
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    // Each camera holds one fixed negative. The framed contact prints
    // double as copy plates so friends can share the picture at home.
    private static final class Negative extends StationFittings.Facing {
        private static final VoxelShape TRIPOD=Shapes.or(box(2,0,2,14,9,14),box(1,9,0,15,18,16));
        private static final Map<Direction,VoxelShape> FRAMES=Shapes.rotateHorizontal(box(0,0,14,16,16,16));
        private final int plate;
        private final boolean framed;
        Negative(Properties p,int plate,boolean framed){super(p);this.plate=plate;this.framed=framed;}
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx){
            var side=ctx.getClickedFace();
            return framed && side.getAxis().isHorizontal() ? defaultBlockState().setValue(FACE,side) : super.getStateForPlacement(ctx);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){
            return framed ? FRAMES.get(s.getValue(FACE)) : TRIPOD;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos q,Player user,BlockHitResult hit){
            return useItemOn(ItemStack.EMPTY,state,w,q,user,InteractionHand.MAIN_HAND,hit);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos q,
                Player user,InteractionHand hand,BlockHitResult hit){
            if(user instanceof ServerPlayer p && !p.isSpectator()){
                tell(p,"caption_"+plate);
                if(stack.is(Items.PAPER)){
                    stack.consume(1,p);
                    Milkglass.give(p,new ItemStack(PRINTS[plate]));
                    level.playSound(null,q,SoundEvents.BOOK_PAGE_TURN,SoundSource.BLOCKS,1,.8f);
                }else tell(p,"copy");
            }
            return InteractionResult.SUCCESS;
        }
    }

    static boolean browse(BlockGetter w,BlockPos q){
        for(var dir:Direction.values()){
            var leaves=w.getBlockState(q.relative(dir));
            for(var tree:LunarTimber.values())if(leaves.is(tree.leaves))return true;
        }
        return false;
    }
    private static final class Roost extends Block {
        private static final VoxelShape NEST=box(1,0,1,15,14,15);
        Roost(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(SILK);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){return NEST;}
        @Override protected boolean isRandomlyTicking(BlockState state){return state.getValue(SILK)<2;}
        @Override protected void randomTick(BlockState state,ServerLevel w,BlockPos q,RandomSource rng){
            if(isRandomlyTicking(state) && w.hasChunksAt(q.offset(-1,-1,-1),q.offset(1,1,1)) && browse(w,q))
                w.setBlockAndUpdate(q,state.cycle(SILK));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos q,Player user,BlockHitResult hit){
            return useItemOn(ItemStack.EMPTY,state,w,q,user,InteractionHand.MAIN_HAND,hit);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos q,
                Player user,InteractionHand hand,BlockHitResult hit){
            if(user instanceof ServerPlayer p && !p.isSpectator()){
                if(state.getValue(SILK)==2){
                    if(Authority.mayChange(p.level(),p,q) && level.setBlockAndUpdate(q,state.setValue(SILK,0))){
                        Milkglass.give(p,new ItemStack(Items.STRING,4));
                        Milkglass.give(p,new ItemStack(COCOON));
                        level.playSound(null,q,SoundEvents.WOOL_BREAK,SoundSource.BLOCKS,1,1.4f);
                        tell(p,"harvest");
                    }
                }else tell(p,browse(level,q)?"spinning":"leaves");
            }
            return InteractionResult.SUCCESS;
        }
    }
}
