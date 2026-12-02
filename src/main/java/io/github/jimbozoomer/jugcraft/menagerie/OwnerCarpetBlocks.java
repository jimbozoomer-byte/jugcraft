package io.github.jimbozoomer.jugcraft.menagerie;

import java.util.List;
import java.util.IdentityHashMap;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Native stairs retain neighbor joins; the data stores the exact material beneath the carpet. */
public final class OwnerCarpetBlocks {
    public static final IntegerProperty LIGHT=BlockStateProperties.LEVEL;
    public static final EnumProperty<DyeColor> COLOR=EnumProperty.create("color",DyeColor.class);
    private OwnerCarpetBlocks(){}
    static InteractionResult interact(ItemStack held,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand){
        if(!Menagerie.mayChange(level,player,pos))return InteractionResult.FAIL;
        if(!(level.getBlockEntity(pos) instanceof OwnerAmendmentData data))return InteractionResult.PASS;
        if(held.is(Items.SHEARS)){
            if(!level.isClientSide()&&data.restore(player))held.hurtAndBreak(1,player,hand.asEquipmentSlot());return InteractionResult.SUCCESS;
        }
        if(held.getItem() instanceof DyeItem dye&&state.getValue(COLOR)!=dye.getDefaultInstance().getOrDefault(net.minecraft.core.component.DataComponents.DYE,net.minecraft.world.item.DyeColor.WHITE)){
            if(!level.isClientSide()){
                var block=BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(dye.getDefaultInstance().getOrDefault(net.minecraft.core.component.DataComponents.DYE,net.minecraft.world.item.DyeColor.WHITE).getName()+"_carpet"));
                data.decoration=block.defaultBlockState();level.setBlockAndUpdate(pos,state.setValue(COLOR,dye.getDefaultInstance().getOrDefault(net.minecraft.core.component.DataComponents.DYE,net.minecraft.world.item.DyeColor.WHITE)));data.changed();held.consume(1,player);
            }return InteractionResult.SUCCESS;
        }return InteractionResult.PASS;
    }
    public static final class Slab extends SlabBlock implements EntityBlock {
        private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 9, 16);
        Slab(Properties props){super(props);registerDefaultState(defaultBlockState().setValue(COLOR,DyeColor.WHITE).setValue(LIGHT,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(COLOR,LIGHT);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new OwnerAmendmentData(p,s);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos p,Player who,InteractionHand hand,BlockHitResult hit){return interact(held,s,l,p,who,hand);}
        @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder b){return OwnerAmendmentData.drops(b);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return OUTLINE;}
        @Override protected ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s,boolean data){return l.getBlockEntity(p) instanceof OwnerAmendmentData d?new ItemStack(d.base.getBlock()):ItemStack.EMPTY;}
    }
    public static final class Stairs extends StairBlock implements EntityBlock {
        private final IdentityHashMap<VoxelShape, VoxelShape> outlines = new IdentityHashMap<>();

        Stairs(Properties props) {
            super(Blocks.OAK_PLANKS.defaultBlockState(), props);
            registerDefaultState(defaultBlockState().setValue(COLOR, DyeColor.WHITE).setValue(LIGHT, 0));
            for (var direction : FACING.getPossibleValues()) {
                for (var half : HALF.getPossibleValues()) {
                    for (var join : SHAPE.getPossibleValues()) {
                        var state = defaultBlockState().setValue(FACING, direction).setValue(HALF, half).setValue(SHAPE, join);
                        var base = super.getShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
                        outlines.computeIfAbsent(base, Stairs::withCarpet);
                    }
                }
            }
        }

        private static VoxelShape withCarpet(VoxelShape base) {
            return Shapes.or(base, base.move(0, 1 / 16.0, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(COLOR,LIGHT);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new OwnerAmendmentData(p,s);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos p,Player who,InteractionHand hand,BlockHitResult hit){return interact(held,s,l,p,who,hand);}
        @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder b){return OwnerAmendmentData.drops(b);}
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            var base = super.getShape(state, level, pos, context);
            var outline = outlines.get(base);
            return outline != null ? outline : withCarpet(base);
        }
        @Override protected ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s,boolean data){return l.getBlockEntity(p) instanceof OwnerAmendmentData d?new ItemStack(d.base.getBlock()):ItemStack.EMPTY;}
    }
}
