package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Direction;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** The ore processes use fixed, labelled ports relative to the front of the machine. */
public class SlurryBlock extends FluidWorkshopBlock {
    public enum Step {
        DISSOLVING(400, 3), WASHING(200, 2), CRYSTALLIZING(400, 3), OXIDIZING(200, 3), REACTING(5, 4),
        EXTRACTING(200, 3, 40_000), PAINTING(100, 4), NUCLEOSYNTHESIZING(100_000, 4, 1_000_000_000),
        REPLICATE_LIQUID(Replication.POWER, 2, Replication.CAPACITY),
        REPLICATE_GAS(Replication.POWER, 2, Replication.CAPACITY);

        public boolean replicating() { return this == REPLICATE_LIQUID || this == REPLICATE_GAS; }
        public int tankSize(int port) {
            if (port == 2 && replicating()) return this == REPLICATE_LIQUID ? 1_000 : 1;
            return SlurryEntity.TANK_MB;
        }
        public boolean gasPort(int port) {
            if (replicating()) return port == 0 || this == REPLICATE_GAS;
            return port != 2;
        }
        public boolean takesItems() { return slots > 2 && this != CRYSTALLIZING; }
        public boolean hasResultSlot() { return slots == 4; }
        public boolean hasGasInput() { return this != OXIDIZING && this != EXTRACTING; }
        public boolean hasGasOutput() { return this != CRYSTALLIZING && !itemConversion(); }
        public boolean itemConversion() { return this == PAINTING || this == NUCLEOSYNTHESIZING; }

        public final int cost, capacity, slots;

        Step(int cost, int slots) { this(cost, slots, cost * 400); }

        Step(int cost, int slots, int capacity) {
            this.cost = cost;
            this.capacity = capacity;
            this.slots = slots;
        }
    }
    public final Step step;
    public final int tier, lanes;
    final int[] inputs, outputs;
    public int slots() { return 2 + (step.slots - 2) * lanes; }
    public int tankSize(int port) { return step.tankSize(port) * lanes; }
    public boolean bulkSynthesis() { return this instanceof LargeMachine.Synthesizer; }
    long reservoir() { return bulkSynthesis() ? LargeMachine.SYNTHESIS_JE : baseCapacity(); }
    public int baseCapacity() { return step.capacity * lanes; }
    public int input(int lane) { return 2 + (step.slots - 2) * lane; }
    public int output(int lane) { return input(lane) + (step.hasResultSlot() ? 1 : 0); }
    public ExtendedMenuType<SlurryMenu, BlockPos> menu;

    SlurryBlock(Properties properties, Step step, int tier) {
        super(properties);
        this.step = step;
        this.tier = tier;
        lanes = 1 + tier * 2;
        inputs = step.takesItems() ? java.util.stream.IntStream.range(0, lanes).map(this::input).toArray() : new int[0];
        outputs = step.hasResultSlot() || step == Step.CRYSTALLIZING
                ? java.util.stream.IntStream.range(0, lanes).map(this::output).toArray() : new int[0];
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlurryEntity(pos, state);
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server)) return null;
        return createTickerHelper(type, Juganism.slurryType, (world, pos, block, cell) -> cell.tick(server, block));
    }

    // Viewed from the front, slurry flows left to right. The washer has a separate water port.
    int port(BlockState state, @Nullable Direction face) {
        Direction front = state.getValue(HORIZONTAL_FACING);
        if (face == front.getClockWise() && step.hasGasInput()) return 0;
        if (face == front.getCounterClockWise() && step.hasGasOutput()) return 1;
        if ((step == Step.REACTING || step.replicating()) && face == front.getOpposite()) return 2;
        return step == Step.WASHING && (face == front.getOpposite() || face == Direction.UP) ? 2 : -1;
    }
}
