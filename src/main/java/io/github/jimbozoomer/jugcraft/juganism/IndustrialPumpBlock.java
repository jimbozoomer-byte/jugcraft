package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public class IndustrialPumpBlock extends FacingWorkshopBlock implements StructureGhost.Source, FluidConnectable {
    private static final MachineShell SHELL = MachineShell.read("quantum_fluid_pump");
    public static final int SPEED = 0, ECONOMY = 1, FILTER = 2, MUFFLER = 3, ANCHOR = 4, STABILIZER = 5, POWER = 6, SLOTS = 7;
    public ExtendedMenuType<IndustrialPumpMenu, BlockPos> menu;
    public final boolean digital;

    IndustrialPumpBlock(Properties props, boolean digital) {
        super(props);
        this.digital = digital;
        registerDefaultState(defaultBlockState().setValue(shell().index(), 0));
    }

    MachineShell shell() { return SHELL; }
    static final class Digital extends IndustrialPumpBlock {
        private static final MachineShell DIGITAL = MachineShell.read("quantum_digital_pump");
        Digital(Properties props) { super(props, true); }
        @Override MachineShell shell() { return DIGITAL; }
    }

    boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case SPEED -> stack.is(Juganism.speedUpgrade);
            case ECONOMY -> stack.is(Juganism.energyUpgrade);
            case MUFFLER -> stack.is(Juganism.mufflingUpgrade);
            case ANCHOR -> stack.is(Juganism.anchorUpgrade);
            case FILTER -> !digital && stack.is(Juganism.filterUpgrade);
            case STABILIZER -> !digital && stack.is(Juganism.sourceStabilizer);
            case POWER -> stack.getItem() instanceof EnergyItems.Reservoir;
            default -> false;
        };
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(shell().index()) == 0 ? new IndustrialPumpEntity(pos, state) : null;
    }

    static @Nullable IndustrialPumpEntity master(BlockState state, LevelAccessor level, BlockPos pos) {
        var shell = ((IndustrialPumpBlock)state.getBlock()).shell();
        var facing = state.getValue(HORIZONTAL_FACING);
        var center = shell.shape().masterPos(pos, facing, state.getValue(shell.index()));
        if (!level.hasChunkAt(center) || !(level.getBlockEntity(center) instanceof IndustrialPumpEntity unit)
                || unit.isRemoved() || !unit.getBlockState().is(state.getBlock())
                || unit.getBlockState().getValue(HORIZONTAL_FACING) != facing) return null;
        return unit;
    }

    // Horizontal sockets numbered left, right and back as seen standing at the front.
    int socket(BlockState state, @Nullable Direction side) {
        if (side == null) return -1;
        var face = state.getValue(HORIZONTAL_FACING);
        var offset = shell().shape().offsets().get(state.getValue(shell().index()));
        if (offset.getX() == 0 && offset.getY() == 1 && offset.getZ() == 1 && side == face.getOpposite()) return 2;
        if (offset.getY() != 0) return -1;
        if (digital && offset.getX() == 0 && offset.getZ() == 0 && side == Direction.DOWN) return 3;
        if (offset.getZ() != (digital ? 0 : 1)) return -1;
        if (offset.getX() == 1 && side == face.getClockWise()) return 0;
        if (offset.getX() == -1 && side == face.getCounterClockWise()) return 1;
        return -1;
    }

    boolean fluidFace(BlockState state, Direction side) {
        int port = socket(state, side);
        return digital ? port == 2 : port >= 0;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof IndustrialPumpEntity unit) unit.run(level);
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                             @Nullable Orientation orientation, boolean moved) {
        if (level.isClientSide()) return;
        var unit = master(state, level, pos);
        if (unit != null) unit.wake();
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            var unit = master(state, level, pos);
            if (unit == null || !unit.stillValid(server)
                    || !Juganism.canModify(server, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            server.openMenu(unit);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !accepts(STABILIZER, stack))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (player instanceof ServerPlayer server) {
            var unit = master(state, level, pos);
            if (unit == null || !unit.stillValid(server) || !unit.canOpen(player)
                    || !Juganism.canModify(server, level, pos, hit.getDirection(), stack)) return InteractionResult.FAIL;
            if (unit.getItem(STABILIZER).isEmpty()) {
                unit.setItem(STABILIZER, stack.copyWithCount(1));
                stack.consume(1, player);
                server.sendOverlayMessage(Component.literal("Source Stabilizer installed"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    static final class Portable extends BlockItem {
        Portable(Block block, Properties props) { super(block, props.useBlockDescriptionPrefix().stacksTo(1)); }
        @Override public boolean canFitInsideContainerItems() { return false; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                               Consumer<Component> text, TooltipFlag flag) {
            if (getBlock() instanceof IndustrialPumpBlock pump) {
                text.accept(Component.literal(pump.digital ? "Set a drain zone before starting." :
                        "Run a separate Mechanical Pipe into a fluid source."));
                for (var fluid : stack.getOrDefault(Juganism.pumpStock, List.<StoredFluid>of())) text.accept(fluid.describe());
            } else if (stack.get(io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids.STORED_FLUID) instanceof
                    StoredFluid fluid) text.accept(fluid.describe());
        }
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(shell().index());
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shell().collision(state.getValue(shell().index()), state.getValue(HORIZONTAL_FACING), false);
    }
    @Override public StructureGhost ghost(BlockPlaceContext ctx) {
        return EngineeringShell.preview(shell(), super.getStateForPlacement(ctx), ctx);
    }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return EngineeringShell.placement(ghost(context), context);
    }
    @Override public void setPlacedBy(Level level, BlockPos center, BlockState state, @Nullable LivingEntity player, ItemStack stack) {
        super.setPlacedBy(level, center, state, player, stack);
        if (!(level instanceof ServerLevel world)) return;
        EngineeringShell.place(shell(), world, center, state);
        if (world.getBlockEntity(center) instanceof IndustrialPumpEntity controller) {
            if (player instanceof ServerPlayer owner) controller.owner = owner.getUUID();
            controller.placed(world);
        }
    }
    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel world && player.hasInfiniteMaterials() && state.getValue(shell().index()) != 0) {
            var unit = master(state, world, pos);
            if (unit != null) world.removeBlock(unit.getBlockPos(), false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        EngineeringShell.remove(shell(), level, pos, state);
    }
}
