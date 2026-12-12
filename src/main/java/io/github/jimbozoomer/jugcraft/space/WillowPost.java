package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** A public landing with one locker. Only the locker owns the stack. The
 * moving hull carries permission to finish that particular trip, never a copy. */
class WillowPost extends Block implements EntityBlock {
    static final IntegerProperty MAIL = IntegerProperty.create("mail",0,2);
    private static final VoxelShape SHAPE = Shapes.or(box(1,0,2,15,10,14),box(5,10,5,11,16,11));
    static final Block TIMBER = block("sealed_willow",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS),Block::new);
    static final Block PENNANT = block("bellmarket_pennant",BlockBehaviour.Properties.of().strength(.4f).sound(SoundType.WOOL)
            .noCollision().noOcclusion(),Pennant::new);
    static final Block SIGN = block("boatwright_sign",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
            .noOcclusion(),p->new WallDisplay(p,1,15));
    static final Block POST = block("willow_landing",BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL)
            .noOcclusion().pushReaction(PushReaction.IMMOVEABLE).lightLevel(s->s.getValue(MAIL)==2 ? 12 : 5),WillowPost::new);
    static final Block SKY = block("saucer_post",BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA)
            .noOcclusion().pushReaction(PushReaction.IMMOVEABLE).lightLevel(s->s.getValue(MAIL)==2 ? 12 : 5),SkyPost::new);
    private static BlockEntityType<Locker> type;

    static void register() {
        type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("willow_landing"),
                FabricBlockEntityTypeBuilder.create(Locker::new,POST,SKY).build());
        PostBoat.register();
    }
    WillowPost(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(MAIL,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(MAIL);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Locker(p,s);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext ctx){return SHAPE;}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos at,Direction side){
        return switch(s.getValue(MAIL)){case 1 -> 4; case 2 -> 15; default -> 0;};
    }
    static void tell(ServerPlayer p,String key,Object... args){
        p.sendSystemMessage(Component.translatable("willow.jugcraft."+key,args));
    }

    /** A short woven drop suspended from a beam. The lower points leave the walkway clear. */
    private static final class Pennant extends Block {
        private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape X=box(0,3,7,16,16,9), Z=box(7,3,0,9,16,16);
        Pennant(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            return defaultBlockState().setValue(FACE,c.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
        @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACE)));}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return s.getValue(FACE).getAxis()==Direction.Axis.X ? Z : X;
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos at){
            return w.getBlockState(at.above()).isFaceSturdy(w,at.above(),Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos at,
                Direction side,BlockPos other,BlockState next,RandomSource random){
            return side==Direction.UP && !canSurvive(s,w,at) ? Blocks.AIR.defaultBlockState() : s;
        }
    }

    static final class Locker extends BlockEntity {
        ItemStack stack = ItemStack.EMPTY;
        UUID trip;
        BlockPos advertised;
        UUID reader;
        Locker(BlockPos at,BlockState s){super(type,at,s);}
        @Override protected void saveAdditional(ValueOutput out){
            super.saveAdditional(out);
            out.store("Parcel",ItemStack.OPTIONAL_CODEC,stack);
        }
        @Override protected void loadAdditional(ValueInput in){
            super.loadAdditional(in);
            stack=in.read("Parcel",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
            trip=null;
        }
        @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){
            if(level instanceof ServerLevel w && !stack.isEmpty())popResource(w,pos,stack.copyAndClear());
            trip=null;
            super.preRemoveSideEffects(pos,state);
        }
        void signal(ServerLevel w,int mail){
            var at=getBlockPos();
            setChanged();
            w.setBlock(at,getBlockState().setValue(MAIL,mail),UPDATE_ALL);
            w.updateNeighbourForOutputSignal(at,getBlockState().getBlock());
        }
        boolean busy(ServerLevel w){
            return trip!=null && w.getEntity(trip) instanceof PostBoat b && b.isAlive();
        }
    }

    @Override protected InteractionResult useItemOn(ItemStack hand,BlockState s,Level level,BlockPos at,
            Player player,InteractionHand which,BlockHitResult hit){
        if(hand.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(p.level(),p,at)
                && level.getBlockEntity(at) instanceof Locker box){
            if(!box.stack.isEmpty())tell(p,"occupied",box.stack.getHoverName(),box.stack.getCount());
            else {
                box.stack=hand.copyAndClear();
                box.signal(p.level(),1);
                tell(p,"loaded",box.stack.getHoverName(),box.stack.getCount());
                PostBoat.preview(p,box);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(p.level(),p,at)
                && level.getBlockEntity(at) instanceof Locker box){
            var w=p.level();
            if(box.stack.isEmpty())PostBoat.preview(p,box);
            else if(p.isShiftKeyDown() || s.getValue(MAIL)==2){
                box.trip=null;
                var item=box.stack.copyAndClear();
                box.signal(w,0);
                p.getInventory().placeItemBackInInventory(item,Prediction.SERVER_ONLY);
                w.playSound(null,at,SoundEvents.BARREL_OPEN,SoundSource.BLOCKS,.6f,1.2f);
            }else if(box.busy(w))tell(p,s.is(SKY) ? "flying" : "sailing");
            else PostBoat.launch(p,box);
        }
        return InteractionResult.SUCCESS;
    }
}
