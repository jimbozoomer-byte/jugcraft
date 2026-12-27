package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.GasFluid;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidPipeBlock;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

/** Stateless runs use the shared networks. Only an inlet schedules repeated work. */
public final class Transport {
    private Transport() {}
    private static final int[] ITEMS = {1, 16, 32, 64};
    private static final int[] LIQUID_MB = {250, 1_000, 8_000, 32_000};
    private static final int[] GAS_MB = {750, 2_000, 64_000, 256_000};
    private static final Direction[] FACES = {Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final IntegerProperty PULL = IntegerProperty.create("pull", 0, 6);

    static class Conveyor extends ItemPipeBlock {
        private final int limit;

        Conveyor(Properties properties, int tier) {
            super(properties);
            limit = ITEMS[tier - 1];
            registerDefaultState(defaultBlockState().setValue(PULL, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PULL);
        }

        @Override public long transferLimit() { return limit; }
        @Override public boolean routesTo(BlockState state, Direction direction, BlockState other) {
            return other.getBlock() instanceof ItemPipeBlock || !isSource(state, direction);
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            super.tick(state, level, pos, random);
            if (state.getValue(PULL) != 0) pull(level, pos, state, limit, false);
        }
    }

    static final class Restrictive extends Conveyor {
        Restrictive(Properties properties) { super(properties, 1); }
        @Override public boolean overflowOnly() { return true; }
        @Override public boolean directionalRouting() { return true; }
    }

    static final class Diversion extends Conveyor implements net.minecraft.world.level.block.EntityBlock {
        Diversion(Properties properties) { super(properties, 1); }
        @Override public boolean directionalRouting() { return true; }
        @Override public DiversionEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new DiversionEntity(pos, state);
        }
        @Override public boolean allowsTravel(net.minecraft.world.level.Level level, BlockPos pos, Direction side) {
            return level.getBlockEntity(pos) instanceof DiversionEntity gate && gate.open(level, side);
        }
    }

    static class Pipe extends FluidPipeBlock {
        private final boolean gas;

        Pipe(Properties properties, int tier, boolean gas) {
            super(properties, (gas ? GAS_MB : LIQUID_MB)[tier - 1]);
            this.gas = gas;
            registerDefaultState(defaultBlockState().setValue(PULL, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PULL);
        }

        // Do not join across media, including through an untyped legacy pipe.
        @Override public boolean joins(BlockState own, BlockState other) {
            return other.getBlock() instanceof Pipe pipe && pipe.gas == gas;
        }
        @Override public boolean acceptsFluid(FluidVariant fluid) {
            return (fluid.getFluid() instanceof GasFluid) == gas;
        }
        @Override public boolean acceptsPort(Direction side, BlockState neighbor) {
            var block = neighbor.getBlock();
            if (block instanceof TankBlock tank) return tank.gas == gas;
            if (block instanceof SteamBlock.Valve) {
                if (block == Juganism.turbineVent) return !gas;
                if (block == Juganism.turbineValve) return gas;
                return gas == (neighbor.getValue(SteamBlock.COOLANT) || neighbor.getValue(BlockStateProperties.LIT));
            }
            if (block instanceof IndustrialPumpBlock pump) return !gas && pump.fluidFace(neighbor, side.getOpposite());
            if (block == Juganism.ambientCollector) return gas && side == Direction.UP;
            if (block == Juganism.pump) return !gas && side == Direction.DOWN;
            if (block instanceof LiquifierBlock) return !gas && side == neighbor.getValue(BlockStateProperties.HORIZONTAL_FACING);
            if (block instanceof PlenisherBlock) return !gas && (side == Direction.DOWN
                    || side == neighbor.getValue(BlockStateProperties.HORIZONTAL_FACING));
            if (block instanceof SlurryBlock processor) {
                int port = processor.port(neighbor, side.getOpposite());
                return port >= 0 && gas == processor.step.gasPort(port);
            }
            if (block instanceof GasProcessBlock processor) {
                // side points from the pipe toward the neighboring port.
                int port = processor.port(neighbor, side.getOpposite());
                return port >= 0 && gas == (!processor.rotary || port == 0);
            }
            if (block instanceof SeparatorBlock) {
                var front = neighbor.getValue(BlockStateProperties.HORIZONTAL_FACING);
                return gas == (side == front.getClockWise() || side == front.getCounterClockWise());
            }
            if (block instanceof PetrogenicBlock stone) return !gas && stone.inlet(neighbor, side.getOpposite()) >= 0;
            if (block instanceof EngineeringForge || block instanceof RadioactivePort) return gas;
            if (block instanceof WorkshopBlock machine) {
                var station = machine.station;
                // The Bio-Generator takes both liquid bioethanol and biogas.
                return station == Juganism.Station.BIO || gas && (station == Juganism.Station.GAS
                        || station.hasGasPort());
            }
            return true;
        }
        @Override public boolean routesTo(BlockState state, Direction direction, BlockState other) {
            return other.getBlock() instanceof FluidPipeBlock
                    || !isSource(state, direction) && acceptsPort(direction, other);
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            super.tick(state, level, pos, random);
            if (state.getValue(PULL) != 0) pull(level, pos, state, transferRate(), true);
        }
    }

    private static boolean isSource(BlockState state, Direction direction) {
        int side = state.getValue(PULL);
        return side > 0 && FACES[side - 1] == direction;
    }

    private static void pull(ServerLevel level, BlockPos pos, BlockState state, long limit, boolean fluid) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) return;
        // Stagger work even when an entire bank of inlets was placed in one tick.
        int interval = fluid ? 5 : 10;
        int phase = Math.floorMod(level.getGameTime() + 3L * pos.getX() + 7L * pos.getY() + pos.getZ(), interval);
        level.scheduleTick(pos, state.getBlock(), interval - phase);
        if (phase != 0 || (!(state.getBlock() instanceof Diversion) && level.hasNeighborSignal(pos))) return;
        Direction side = FACES[state.getValue(PULL) - 1];
        BlockPos source = pos.relative(side);
        if (!ClaimTransfers.allowed(level, pos, source)) return;
        Direction outlet = side.getOpposite();
        if (fluid) {
            if (!((Pipe) state.getBlock()).acceptsPort(side, level.getBlockState(source))) return;
            var store = FluidStorage.SIDED.find(level, source, outlet);
            if (store != null && store.supportsExtraction())
                FluidNetworks.pushToNeighbors(level, source, store, limit, List.of(outlet));
        } else {
            var store = ItemStorage.SIDED.find(level, source, outlet);
            if (store != null && store.supportsExtraction())
                ItemNetworks.push(level, source, outlet, store, limit, Set.of(source));
        }
    }

    static final class Configurator extends Item {
        Configurator(Properties properties) { super(properties.stacksTo(1)); }

        @Override public InteractionResult useOn(UseOnContext context) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof RefineryBlock part) return part.configure(context);
            if (state.is(Juganism.constructor)) {
                if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
                return ConstructorBlock.turn(player, ConstructorBlock.base(state, pos));
            }
            if (state.is(Juganism.distributor) || state.is(Juganism.upgradeController)) {
                if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
                if (!Juganism.canModify(player, level, pos, context.getClickedFace(), context.getItemInHand()))
                    return InteractionResult.FAIL;
                level.setBlockAndUpdate(pos, state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90));
                ItemNetworks.invalidate(level);
                return InteractionResult.SUCCESS;
            }
            if (state.getBlock() instanceof EngineeringForge) {
                if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
                if (!Juganism.canModify(player, level, pos, context.getClickedFace(), context.getItemInHand()))
                    return InteractionResult.FAIL;
                if (level.getBlockEntity(pos) instanceof ForgeEntity forge)
                    player.sendOverlayMessage(Component.literal("Items   " + forge.configure(context.getClickedFace())));
                return InteractionResult.SUCCESS;
            }
            if (state.is(Juganism.amplifier)) {
                if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
                if (!Juganism.canModify(player, level, pos, context.getClickedFace(), context.getItemInHand()))
                    return InteractionResult.FAIL;
                if (level.getBlockEntity(pos) instanceof WorkshopLaser.Cell cell) {
                    cell.cycle();
                    player.sendOverlayMessage(Component.literal(cell.setting()));
                }
                return InteractionResult.SUCCESS;
            }
            if (state.is(Juganism.inductionPort) || state.is(Juganism.boilerValve)) {
                if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
                if (!Juganism.canModify(player, level, pos, context.getClickedFace(), context.getItemInHand()))
                    return InteractionResult.FAIL;
                var mode = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
                if (state.is(Juganism.boilerValve)) {
                    var next = state.cycle(mode);
                    boolean output = next.getValue(mode);
                    if (!output) next = next.setValue(SteamBlock.COOLANT, !state.getValue(SteamBlock.COOLANT)
                            && io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("salt"));
                    level.setBlock(pos, next, net.minecraft.world.level.block.Block.UPDATE_ALL);
                    FluidNetworks.invalidate(level);
                    String title = next.getValue(SteamBlock.COOLANT)
                            ? (output ? "Sodium return" : "Superheated sodium input")
                            : (output ? "Steam output" : "Water input");
                    player.sendOverlayMessage(Component.literal(title));
                    return InteractionResult.SUCCESS;
                }
                level.setBlock(pos, state.cycle(mode), net.minecraft.world.level.block.Block.UPDATE_ALL);
                io.github.jimbozoomer.jugcraft.energy.EnergyNetworks.invalidate(level);
                player.sendOverlayMessage(Component.literal(state.getValue(mode) ? "Matrix input" : "Matrix output"));
                return InteractionResult.SUCCESS;
            }
            if (!(state.getBlock() instanceof Conveyor || state.getBlock() instanceof Pipe)) return InteractionResult.PASS;
            if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            if (!Juganism.canModify(player, level, pos, context.getClickedFace(), context.getItemInHand()))
                return InteractionResult.FAIL;
            Direction side = context.getClickedFace();
            Vec3 hit = context.getClickLocation().subtract(Vec3.atCenterOf(pos));
            // An arm can be selected from the side, even when its end touches a chest.
            double longest = .255;
            for (Direction face : FACES) {
                double along = hit.dot(Vec3.atLowerCornerOf(face.getUnitVec3i()));
                if (along > longest) {
                    longest = along;
                    side = face;
                }
            }
            if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof DiversionEntity gate) {
                var mode = gate.cycle(side);
                player.sendOverlayMessage(Component.literal(side.getSerializedName() + " arm  " + mode));
                return InteractionResult.SUCCESS;
            }
            boolean clear = player.isShiftKeyDown() || isSource(state, side);
            int setting = 0;
            if (!clear) {
                var source = pos.relative(side);
                if (!ClaimTransfers.allowed(level, pos, source)) return InteractionResult.FAIL;
                if (state.getBlock() instanceof Pipe pipe && !pipe.acceptsPort(side, level.getBlockState(source))) {
                    player.sendOverlayMessage(Component.literal(pipe.gas
                            ? "Use a Mechanical Pipe for liquids." : "Use a Pressurized Tube for gases."));
                    return InteractionResult.FAIL;
                }
                var storage = state.getBlock() instanceof Conveyor
                        ? ItemStorage.SIDED.find(level, source, side.getOpposite())
                        : FluidStorage.SIDED.find(level, source, side.getOpposite());
                if (storage == null || !storage.supportsExtraction()) {
                    player.sendOverlayMessage(Component.literal("Select the arm touching the source inventory."));
                    return InteractionResult.FAIL;
                }
                for (int i = 0; i < FACES.length; i++) if (FACES[i] == side) setting = i + 1;
            }
            level.setBlock(pos, state.setValue(PULL, setting), Block.UPDATE_ALL);
            if (state.getBlock() instanceof Conveyor) ItemNetworks.invalidate(level);
            else FluidNetworks.invalidate(level);
            if (!clear) level.scheduleTick(pos, state.getBlock(), 1);
            player.sendOverlayMessage(Component.literal(clear ? "Pull off" : "Pull from " + side.getSerializedName()));
            return InteractionResult.SUCCESS;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal("Use on a workshop machine to set its six sides."));
            tooltip.accept(Component.literal("Use on a transporter, pipe or tube arm to pull from that side."));
            tooltip.accept(Component.literal("Use again to clear. Redstone pauses ordinary inlets."));
            tooltip.accept(Component.literal("Sneak-use a Boiler Valve for water input or steam output."));
            tooltip.accept(Component.literal("Sneak-use a Diversion Transporter arm to set its redstone mode."));
        }
    }
}
