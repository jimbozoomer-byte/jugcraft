package io.github.jimbozoomer.jugcraft.workshop;

import io.github.jimbozoomer.jugcraft.machine.BulkHearth;
import io.github.jimbozoomer.jugcraft.machine.JugcraftMachines;
import io.github.jimbozoomer.jugcraft.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The rear lip meets a ground-level foundry casing. No remote inventory, owner or fuel is borrowed. */
public final class CastingBasin extends WorkshopBlock {
    public static final int STATION = 3;
    static final IntegerProperty MOULD = IntegerProperty.create("mould", 0, 3);
    private static final String[] MOULDS = {"steel_gear_mould", "steel_shaft_mould", "steel_beam_mould"};
    private static final VoxelShape BODY = Shapes.or(box(1,0,1,15,10,15),box(0,10,0,16,14,16));

    CastingBasin(Properties properties) {
        super(properties, STATION);
        registerDefaultState(defaultBlockState().setValue(MOULD,0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOULD);
    }

    @Override protected Direction front(BlockPlaceContext context) {
        Direction face=context.getClickedFace();
        return face.getAxis().isHorizontal() ? face : super.front(context);
    }

    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return BODY;
    }

    static int mould(ItemStack stack) {
        return stack.isEmpty() ? 0 : mould(stack.getItem());
    }

    static int mould(net.minecraft.world.item.Item item) {
        for (int i=0;i<MOULDS.length;i++)
            if (item == JugcraftWorkshop.ITEMS.get(MOULDS[i])) return i+1;
        return 0;
    }

    static boolean attached(Level level, BlockPos pos, BlockState state, boolean checkShell) {
        BlockPos rear=pos.relative(state.getValue(FACING).getOpposite());
        if (!level.hasChunkAt(rear)) return false;
        var side=level.getBlockState(rear);
        if (!side.is(JugcraftMachines.BULK_STEEL_FOUNDRY)) return false;
        var foundry=(BulkHearth)side.getBlock();
        BlockPos master=foundry.masterPos(rear,side);
        if (master.getY()!=pos.getY() || !level.hasChunkAt(master)
                || !(level.getBlockEntity(master) instanceof MachineBlockEntity)) return false;
        var facing=side.getValue(FACING);
        var root=level.getBlockState(master);
        if (!root.is(foundry) || foundry.part(root)!=0 || root.getValue(FACING)!=facing) return false;
        if (!checkShell) return true;
        var shape=foundry.footprint(root);
        for (int i=1;i<shape.size();i++) {
            BlockPos cell=shape.partPos(master,facing,i);
            if (!level.hasChunkAt(cell)) return false;
            var part=level.getBlockState(cell);
            if (!part.is(foundry) || foundry.part(part)!=i || part.getValue(FACING)!=facing) return false;
        }
        return true;
    }
}
