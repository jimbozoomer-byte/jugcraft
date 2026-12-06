package io.github.jimbozoomer.jugcraft.pharmacology;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.Knitting;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.shapes.*;

/** Nine wool colours and one fold bit. The model carries 36 numbered faces.
 * Normal chunk tinting bakes the pattern once. No per-frame renderer or image upload. */
public final class FoldedWeave extends Block implements EntityBlock {
    public static final long TURN=1L<<36, MAX=TURN*2-1, SAMPLE=0x4eb03bbe4L;
    public static DataComponentType<Long> PATTERN;
    static BlockEntityType<Cloth> type;
    private static final java.util.Map<Direction,VoxelShape> SHAPES=java.util.Map.of(
            Direction.UP,box(0,0,0,16,1,16),Direction.DOWN,box(0,15,0,16,16,16),
            Direction.NORTH,box(0,0,15,16,16,16),Direction.SOUTH,box(0,0,0,16,16,1),
            Direction.EAST,box(0,0,0,1,16,16),Direction.WEST,box(15,0,0,16,16,16));

    FoldedWeave(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING,Direction.NORTH));
    }
    static void register(Block block) {
        PATTERN=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Jugcraft.id("folded_weave"),
                DataComponentType.<Long>builder().persistent(Codec.LONG.validate(v->v>=0 && v<=MAX?com.mojang.serialization.DataResult.success(v):com.mojang.serialization.DataResult.error(()->"Invalid weave"))).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
        type=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("folded_weave"),
                FabricBlockEntityTypeBuilder.create(Cloth::new,block).build());
    }
    public static long pattern(ItemStack stack) { return stack.getOrDefault(PATTERN,SAMPLE)&MAX; }
    static ItemStack stack(long pattern,int count) {
        var s=new ItemStack(DreamWorkshop.panel,count);
        s.set(PATTERN,pattern&MAX);
        return s;
    }
    static long read(Level level,BlockPos loom,Direction front,boolean turn) {
        long data=turn?TURN:0;
        // From the operator's side, far left to near right. Never request missing chunks.
        for (int row=0;row<3;row++) for (int col=0;col<3;col++) {
            var p=loom.relative(front.getOpposite(),3-row).relative(front.getCounterClockWise(),col-1);
            if (!level.hasChunkAt(p)) return -1;
            var dye=Knitting.woolColor(new ItemStack(level.getBlockState(p).getBlock()));
            if (dye==null) return -1;
            data|=(long)dye.getId()<<(4*(row*3+col));
        }
        return data;
    }
    public static int dye(long pattern,int cell) {
        int x=cell%6,y=cell/6;
        if ((pattern&TURN)==0) {
            x=Math.min(x,5-x);
            y=Math.min(y,5-y);
        } else {
            // Rotate the sample into the other three quadrants.
            for (int i=0;i<3 && (x>=3 || y>=3);i++) {
                int old=x;
                x=y;
                y=5-old;
            }
        }
        return (int)(pattern>>>(4*(x+y*3)))&15;
    }
    public static int color(long pattern,int cell) {
        return 0xff000000 | DyeColor.byId(dye(pattern,cell)).getTextureDiffuseColor();
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new Cloth(p,s); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BlockStateProperties.FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(BlockStateProperties.FACING,c.getClickedFace());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(BlockStateProperties.FACING,r.rotate(s.getValue(BlockStateProperties.FACING))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return rotate(s,m.getRotation(s.getValue(BlockStateProperties.FACING))); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        return SHAPES.get(s.getValue(BlockStateProperties.FACING));
    }
    @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,net.minecraft.world.entity.LivingEntity who,ItemStack stack) {
        if (l.getBlockEntity(p) instanceof Cloth cloth) {
            cloth.pattern=pattern(stack);
            cloth.setChanged();
            l.sendBlockUpdated(p,s,s,Block.UPDATE_CLIENTS);
        }
    }
    @Override protected ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s,boolean includeData) {
        return stack(l.getBlockEntity(p) instanceof Cloth a?a.pattern:SAMPLE,1);
    }
    public static final class Cloth extends BlockEntity {
        private volatile long pattern=SAMPLE;
        @Override public Object getRenderData() { return pattern; }
        Cloth(BlockPos p,BlockState s) { super(type,p,s); }
        public long pattern() { return pattern; }
        @Override protected void saveAdditional(ValueOutput out) { super.saveAdditional(out);out.putLong("weave",pattern); }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            long before=pattern;
            pattern=in.getLongOr("weave",SAMPLE)&MAX;
            if (before!=pattern && level!=null && level.isClientSide())
                level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }
        @Override protected void applyImplicitComponents(DataComponentGetter c) {
            super.applyImplicitComponents(c);
            pattern=c.getOrDefault(PATTERN,SAMPLE)&MAX;
        }
        @Override protected void collectImplicitComponents(DataComponentMap.Builder c) {
            super.collectImplicitComponents(c);
            c.set(PATTERN,pattern);
        }
        @Override public void removeComponentsFromTag(ValueOutput out) { super.removeComponentsFromTag(out);out.discard("weave"); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) {
            var tag=new CompoundTag();
            tag.putLong("weave",pattern);
            return tag;
        }
    }
}
