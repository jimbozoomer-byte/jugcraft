package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.sounds.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** A loom keeps its town's pattern when carried home. A finished hanging
 * occupies the thin strip against its supporting wall, in any rotation. */
final class CanalLoom extends Block {
    private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape FRAME=box(0,0,4,16,16,12),SIDE=box(4,0,0,12,16,16);
    static final Block[] LOOMS=new Block[3],CLOTH=new Block[3];
    static void register(){
        for(int i=0;i<3;i++){
            int k=i;
            String name=RiverMarket.NAMES[i];
            LOOMS[i]=Spaceflight.block(name+"_loom",Properties.of().strength(1).sound(SoundType.BAMBOO).noOcclusion(),
                    p->new CanalLoom(p,k));
            CLOTH[i]=Spaceflight.block(name+"_hanging",Properties.of().strength(.25f).sound(SoundType.WOOL).noCollision(),
                    p->new WallDisplay(p,0,16));
        }
    }
    private final int region;
    private CanalLoom(Properties props,int region){
        super(props);
        this.region=region;
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    static BlockState facing(Block b,Direction face){return b.defaultBlockState().setValue(FACE,face);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return facing(this,ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        Direction face=s.getValue(FACE);
        return face.getAxis()==Direction.Axis.X ? SIDE : FRAME;
    }
    @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player player,
                                                    InteractionHand hand,BlockHitResult hit){
        if(!(held.is(INDIGO.asItem()) || held.is(STRIPE.asItem())))return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            held.consume(1,p);
            Milkglass.give(p,new ItemStack(CLOTH[region]));
            w.playSound(null,at,SoundEvents.UI_LOOM_TAKE_RESULT,SoundSource.BLOCKS,.9f,1f);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p)tell(p,"weave");
        return InteractionResult.SUCCESS;
    }
}
