package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemConnectable;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** The controller is the only ticking block. All port capabilities resolve it on the server. */
public class RefineryBlock extends Block {
    public enum Part {
        CONTROLLER, PILLAR, CASING, GIRDER, GLASS, CONVEYOR, ACCELERATOR,
        MODULE_DISSOLUTION, MODULE_WASHING, MODULE_CRYSTALLIZATION, MODULE_INJECTION,
        MODULE_PURIFICATION, MODULE_ENRICHMENT, MODULE_SMELTING, MODULE_QUANTUM,
        TANK_SULFURIC_ACID, TANK_WATER, TANK_HYDROGEN_CHLORIDE, TANK_OXYGEN,
        INPUT_PORT, ENERGY_PORT, OUTPUT_PORT;
        String id() { return "ore_refinery_" + name().toLowerCase(Locale.ROOT); }
        public RefineryBlock block() { return Juganism.refinery.get(this); }
        RefineryBlock create(Properties props) {
            return switch (this) {
                case CONTROLLER -> new Controller(props);
                case PILLAR, TANK_WATER, TANK_OXYGEN, TANK_HYDROGEN_CHLORIDE, TANK_SULFURIC_ACID -> new Stack(props, this);
                case CASING, ACCELERATOR, GLASS -> new RefineryBlock(props, this);
                case GIRDER, CONVEYOR -> new Rail(props, this);
                case INPUT_PORT -> new Input(props);
                case OUTPUT_PORT -> new Output(props);
                case ENERGY_PORT -> new Energy(props);
                default -> new Facing(props, this);
            };
        }
    }
    enum Mode implements StringRepresentable {
        ITEMS, FLUIDS, GASES;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);
    private final Part part;
    RefineryBlock(Properties props, Part part) {
        super(props);
        this.part = part;
    }
    public Part part() { return part; }

    boolean matches(BlockState plan, BlockState found) {
        // The trim on pipes and pillars follows adjacent blocks automatically.
        if (this instanceof Stack) return true;
        if (this instanceof Controller) return plan.getValue(HORIZONTAL_FACING) == found.getValue(HORIZONTAL_FACING);
        return plan == found;
    }
    private void network(Level level) {
        if (this instanceof ItemConnectable) ItemNetworks.invalidate(level);
        if (this instanceof EnergyConnectable) EnergyNetworks.invalidate(level);
        if (this instanceof FluidConnectable) FluidNetworks.invalidate(level);
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel world && !old.is(this)) {
            network(level);
            RefineryLayout.changed(world, pos);
            if (this instanceof Controller) world.scheduleTick(pos, this, 1);
        }
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        network(level);
        RefineryLayout.changed(level, pos);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer actor)) return InteractionResult.SUCCESS;
        var world = actor.level();
        if (!Juganism.canModify(player, world, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
        var entity = world.getBlockEntity(pos) instanceof RefineryEntity unit ? unit : RefineryLayout.at(world, pos);
        if (entity == null) return InteractionResult.PASS;
        if (!entity.open(actor, pos)) return InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }

    InteractionResult configure(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer actor)) return InteractionResult.SUCCESS;
        var world = actor.level();
        var pos = context.getClickedPos();
        if (!Juganism.canModify(actor, world, pos, context.getClickedFace(), context.getItemInHand()))
            return InteractionResult.FAIL;
        var state = world.getBlockState(pos);
        var unit = RefineryLayout.at(world, pos);
        if (unit != null && !unit.permits(actor)) return InteractionResult.FAIL;
        if (this instanceof Input) {
            boolean end = unit != null && unit.layout.ends.contains(pos);
            if (!end && actor.isShiftKeyDown()) {
                state = state.cycle(MODE);
                world.setBlockAndUpdate(pos, state);
                network(world);
            }
            actor.sendOverlayMessage(Component.literal(end ? "End port   Items only"
                    : "Input   " + state.getValue(MODE).getSerializedName()));
        } else if (unit == null && (this instanceof Facing || this instanceof Rail)) {
            world.setBlockAndUpdate(pos, state.rotate(Rotation.CLOCKWISE_90));
        } else return InteractionResult.PASS;
        return InteractionResult.SUCCESS;
    }

    private static class Facing extends RefineryBlock {
        Facing(Properties props, Part part) { super(props, part); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HORIZONTAL_FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
        }
        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
        }
    }
    private static final class Input extends Facing implements FluidConnectable, ItemConnectable {
        Input(Properties props) { super(props, Part.INPUT_PORT); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(MODE);
        }
    }
    private static final class Output extends Facing implements ItemConnectable {
        Output(Properties props) { super(props, Part.OUTPUT_PORT); }
    }
    private static final class Energy extends Facing implements EnergyConnectable {
        Energy(Properties props) { super(props, Part.ENERGY_PORT); }
    }
    private static final class Controller extends Facing implements EntityBlock {
        Controller(Properties props) { super(props, Part.CONTROLLER); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new RefineryEntity(pos, state);
        }
        @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                          @Nullable LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof ServerPlayer actor && level.getBlockEntity(pos) instanceof RefineryEntity unit)
                unit.initialize(actor, unit.maximum);
        }
        @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
            if (world.getBlockEntity(pos) instanceof RefineryEntity unit) unit.tick(world);
        }
    }
    private static final class Rail extends RefineryBlock {
        Rail(Properties props, Part part) { super(props, part); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HORIZONTAL_AXIS);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var axis = context.getClickedFace().getAxis();
            return defaultBlockState().setValue(HORIZONTAL_AXIS, axis.isHorizontal()
                    ? axis : context.getHorizontalDirection().getClockWise().getAxis());
        }
        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(HORIZONTAL_AXIS, rotation.rotate(Direction.get(
                    Direction.AxisDirection.POSITIVE, state.getValue(HORIZONTAL_AXIS))).getAxis());
        }
    }
    private static final class Stack extends RefineryBlock {
        Stack(Properties props, Part part) {
            super(props, part);
            registerDefaultState(defaultBlockState().setValue(UP, false).setValue(DOWN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(UP, DOWN);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var pos = context.getClickedPos();
            var level = context.getLevel();
            return defaultBlockState().setValue(UP, level.getBlockState(pos.above()).is(this))
                    .setValue(DOWN, level.getBlockState(pos.below()).is(this));
        }
        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            return side.getAxis().isHorizontal() ? state
                    : state.setValue(side == Direction.UP ? UP : DOWN, neighbor.is(this));
        }
    }
}
