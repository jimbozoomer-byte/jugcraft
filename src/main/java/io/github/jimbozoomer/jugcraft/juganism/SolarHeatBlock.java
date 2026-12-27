package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The full tracking envelope belongs to one controller. Sockets turn with the console. */
public final class SolarHeatBlock extends FluidWorkshopBlock implements LargeMachine, WorldlyContainerHolder {
    private static final IntegerProperty PART = IntegerProperty.create("part", 0, 342);
    private static final int CONSOLE = 52;
    private static final int[] OUTLETS = {45, 94, 3, 5};
    private static final VoxelShape SLAB = Block.box(0, 0, 0, 16, 8, 16);

    SolarHeatBlock(Properties props) { super(props); }

    @Override public IntegerProperty part() { return PART; }
    @Override public int height() { return 7; }
    @Override public int cellCount() { return 343; }
    @Override protected boolean propagatesSkylightDown(BlockState state) { return state.getValue(PART) >= 49; }

    // Keep the centre as part zero. Number other cells across each row from the front to the back.
    private static int index(int part) { return part == 0 ? 24 : part <= 24 ? part - 1 : part; }

    @Override public BlockPos offset(BlockPos origin, Direction front, int part, int sign) {
        int i = index(part);
        return origin.above(sign * (i / 49)).relative(front.getClockWise(), sign * (i % 7 - 3))
                .relative(front, sign * (3 - i / 7 % 7));
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var ghost = ghost(context);
        if (ghost.fits()) return ghost.cells().getFirst().state();
        if (context.getPlayer() instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Clear 7 x 7 x 7 around the center and leave the sky open."));
        return null;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int i = index(state.getValue(PART));
        int x = Math.abs(i % 7 - 3), z = Math.abs(i / 7 % 7 - 3);
        return switch (i / 49) {
            case 0 -> x + z > 4 ? SLAB : Shapes.block();
            case 1 -> x <= 2 && z <= 2 ? SLAB : x <= 1 && z == 3 || x == 3 && z <= 1 ? Shapes.block() : Shapes.empty();
            case 2, 3 -> z == 0 && (x == 0 || x == 3) || z == 2 ? Shapes.block() : Shapes.empty();
            case 4 -> z == 0 || z == 2 && (x == 0 || x == 3) ? Shapes.block() : Shapes.empty();
            case 5 -> z >= 2 ? Shapes.block() : Shapes.empty();
            default -> z == 0 ? Shapes.block() : Shapes.empty();
        };
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new SolarHeatEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel world) || state.getValue(PART) != 0) return null;
        return createTickerHelper(type, Juganism.solarHeatType, (w, pos, block, plant) -> plant.tick(world, block));
    }

    @Override public void light(ServerLevel world, BlockPos pos, BlockState state, boolean lit) {
        var panel = offset(pos, state.getValue(HORIZONTAL_FACING), CONSOLE, 1);
        if (!world.hasChunkAt(panel)) return;
        var screen = world.getBlockState(panel);
        if (screen.is(this) && screen.getValue(PART) == CONSOLE)
            world.setBlock(panel, screen.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    @Override public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        if (!(level instanceof Level world)) return null;
        return LargeMachine.resolve(world, pos, state, level.getBlockEntity(pos)) instanceof SolarHeatEntity plant
                ? plant : null;
    }

    // In local coordinates the front row has indices 0..6, the rear row 42..48.
    private static boolean power(int i) { return i == 2 || i == 4 || i == 45 || i == 94; }

    static boolean powerPort(BlockState state, @Nullable Direction side) {
        int i = index(state.getValue(PART));
        Direction front = state.getValue(HORIZONTAL_FACING);
        return power(i) && (side == null || side == (i < 7 ? front : front.getOpposite()));
    }

    @Override public boolean connectsEnergy(BlockState state, Direction side) { return powerPort(state, side); }

    static @Nullable Storage<FluidVariant> port(BlockState state, @Nullable Direction side, SolarHeatEntity plant) {
        if (side != null && side != state.getValue(HORIZONTAL_FACING).getOpposite()) return null;
        return switch (index(state.getValue(PART))) {
            case 44, 46 -> plant.water;
            case 93 -> plant.hot;
            case 95 -> plant.cold;
            default -> null;
        };
    }

    int export(ServerLevel world, SolarHeatEntity unit, BlockState state, int budget) {
        BlockPos origin = unit.getBlockPos();
        Direction front = state.getValue(HORIZONTAL_FACING);
        int start = (int)world.getGameTime() & 3, sent = 0;
        for (int i = 0; i < 4 && sent < budget && unit.energy.getAmount() > 0; i++) {
            int part = OUTLETS[(i + start) & 3];
            var face = part <= 7 ? front : front.getOpposite();
            var port = offset(origin, front, part, 1);
            var target = port.relative(face);
            if (world.hasChunkAt(target) && !world.isEmptyBlock(target) && world.hasChunkAt(port)
                    && world.getBlockState(port).is(this) && ClaimTransfers.allowed(world, origin, port))
                sent += (int)EnergyNetworks.pushToNeighbors(world, port, unit.energy, budget - sent, List.of(face));
        }
        return sent;
    }
}
