package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;

/** Six relative faces, five bits per face. Zero preserves the original machine on old worlds. */
public final class WorkshopPorts {
    public enum Face {
        FRONT("Front"), LEFT("Left"), RIGHT("Right"), BACK("Back"), TOP("Top"), BOTTOM("Bottom");

        public final String label;
        Face(String label) { this.label = label; }

        /** Stand in front looking at the machine. */
        public Direction world(Direction front) {
            return switch (this) {
                case FRONT -> front;
                case LEFT -> front.getClockWise();
                case RIGHT -> front.getCounterClockWise();
                case BACK -> front.getOpposite();
                case TOP -> Direction.UP;
                case BOTTOM -> Direction.DOWN;
            };
        }

        static Face relative(Direction side, Direction front) {
            if (side == Direction.UP) return TOP;
            if (side == Direction.DOWN) return BOTTOM;
            if (side == front) return FRONT;
            if (side == front.getOpposite()) return BACK;
            return side == front.getClockWise() ? LEFT : RIGHT;
        }
    }

    public enum Role {
        INPUT("Input"), OUTPUT("Output"), FEED("Extra"), SECOND("Second"), THIRD("Third"), CLOSED("Off"),
        PRIMARY("Main out"), BYPRODUCT("Byproduct");
        public final String label;
        Role(String label) { this.label = label; }
        boolean allowed(Station station) {
            return switch (this) {
                case FEED -> station.usesFeed();
                case SECOND, THIRD -> station == Station.PRESSER;
                case PRIMARY, BYPRODUCT -> station.twoOutputs();
                default -> true;
            };
        }

        boolean output() { return this == OUTPUT || this == PRIMARY || this == BYPRODUCT; }

        Role next(Station station) {
            var codes = roles(station);
            int index = codes.indexOf(this);
            do index = (index + 1) % codes.size(); while (!codes.get(index).allowed(station));
            return codes.get(index);
        }
    }

    public static final List<Face> FACES = List.of(Face.values());
    // Codes 4 and 5 belonged exclusively to the Presser. A two-output machine has no
    // such feeds, so it can use the same three bits without changing any old role.
    private static final List<Role> STANDARD = List.of(Role.INPUT, Role.OUTPUT, Role.FEED, Role.SECOND, Role.THIRD, Role.CLOSED);
    private static final List<Role> DUAL = List.of(Role.INPUT, Role.OUTPUT, Role.FEED, Role.PRIMARY, Role.BYPRODUCT, Role.CLOSED);
    private static List<Role> roles(Station station) { return station.twoOutputs() ? DUAL : STANDARD; }
    static final int ITEMS = 7, POWER_OFF = 8, PIPE_OFF = 16;
    private static final int MASK = 31;
    private static final List<Direction> ALL = List.of(Direction.values());

    private final WorkshopEntity owner;
    private final Station station;
    private int bits;
    // Low two bits select always, high, low or pulse. Bit 2 enables item ejection.
    // A copied configuration never carries a live batch or manufactures a rising edge.
    private int pulseLanes;
    private boolean high;
    private static final int EJECT = 4;
    private int controls;
    private int turn;
    private List<Direction> outputs = ALL;
    private @Nullable Direction cachedFront;

    WorkshopPorts(WorkshopEntity owner) {
        this.owner = owner;
        station = owner.workshop.station;
    }

    static boolean hasPipe(Station station) { return station.hasGasPort() || station.fluidFuel(); }

    private Direction front() {
        return owner.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    static Role standard(Station station, Face face) {
        if (face == Face.BOTTOM) return Role.OUTPUT;
        return face == Face.TOP || !station.usesFeed() ? Role.INPUT : Role.FEED;
    }

    static Role role(Station station, Face face, int value) {
        int code = value & ITEMS;
        return code == 0 ? standard(station, face) : roles(station).get(code - 1);
    }

    int get(Face face) { return (bits >>> (5 * face.ordinal())) & MASK; }

    Role role(Direction side) {
        Face face = Face.relative(side, front());
        return role(station, face, get(face));
    }

    boolean energy(@Nullable Direction side) {
        return bits == 0 || side == null || (get(Face.relative(side, front())) & POWER_OFF) == 0;
    }

    boolean pipe(@Nullable Direction side) {
        return bits == 0 || side == null || (get(Face.relative(side, front())) & PIPE_OFF) == 0;
    }

    List<Direction> generationSides() {
        if (bits == 0) return ALL;
        Direction front = front();
        if (front != cachedFront) {
            outputs = ALL.stream().filter(this::energy).toList();
            cachedFront = front;
        }
        return outputs;
    }

    private boolean valid(int value) {
        int code = value & ITEMS;
        var codes = roles(station);
        return value >= 0 && value <= MASK && (hasPipe(station) || (value & PIPE_OFF) == 0)
                && (code == 0 || code <= codes.size() && codes.get(code - 1).allowed(station));
    }

    enum Signal {
        UNKNOWN, LOW, HIGH;

        static Signal read(ServerLevel level, BlockPos pos) {
            // A conductor can sample its far side. Skip chunk probes on interior blocks.
            int x = pos.getX() & 15, z = pos.getZ() & 15;
            if ((x < 2 || x >= 14 || z < 2 || z >= 14)
                    && !level.hasChunksAt(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) return UNKNOWN;
            return level.hasNeighborSignal(pos) ? HIGH : LOW;
        }
    }

    boolean paused(ServerLevel level) {
        int mode = controls & 3;
        if (mode != 1 && mode != 2) return false;
        return Signal.read(level, owner.getBlockPos()) != (mode == 1 ? Signal.HIGH : Signal.LOW);
    }

    boolean pulsed() { return (controls & 3) == 3; }

    /** Sample only on the ordinary block tick. Overclock ticks cannot create or repeat an edge. */
    boolean rising(ServerLevel level) {
        var signal = Signal.read(level, owner.getBlockPos());
        if (signal == Signal.UNKNOWN) return false; // Keep the previous sample and any work already ordered.
        boolean powered = signal == Signal.HIGH;
        boolean start = powered && !high;
        high = powered;
        return start;
    }

    int pulseLanes() { return pulseLanes; }

    void arm(int lanes) {
        if (pulseLanes != lanes) {
            pulseLanes = lanes;
            owner.setChanged();
        }
    }

    void restorePulse(int lanes) {
        // The signal may already be high when this chunk returns. Wait for a low sample.
        high = true;
        pulseLanes = pulsed() ? lanes & ((1 << owner.workshop.lanes) - 1) : 0;
    }

    int controls() { return controls; }
    boolean ejecting() { return (controls & EJECT) != 0; }
    void toggleEject() { setControls(controls ^ EJECT); }
    void cycleSignal() { setControls((controls & EJECT) | (((controls & 3) + 1) % (station.generator() ? 3 : 4))); }

    private boolean validControls(int setting) {
        return setting >= 0 && setting <= 7 && (!station.generator() || (setting & 3) != 3);
    }

    void loadControls(int setting) {
        controls = validControls(setting) ? setting : 0;
    }

    private void setControls(int setting) {
        if (controls != setting) {
            if ((controls & 3) != (setting & 3)) {
                pulseLanes = 0;
                high = (setting & 3) == 3 && (!(owner.getLevel() instanceof ServerLevel level)
                        || Signal.read(level, owner.getBlockPos()) != Signal.LOW);
            }
            controls = setting;
            owner.setChanged();
        }
    }

    private boolean stocked(int[] slots) {
        for (int slot : slots) if (!owner.getItem(slot).isEmpty()) return true;
        return false;
    }

    /** At most one delivery per half second across the whole block, including Ultimate factories. */
    void eject(ServerLevel level) {
        var pos = owner.getBlockPos();
        if (Math.floorMod(level.getGameTime() + 3L * pos.getX() + 7L * pos.getY() + pos.getZ(), 10) != 0) return;
        if (!stocked(owner.workshop.outputs)) return;
        for (int i = 0; i < FACES.size(); i++) {
            Face face = FACES.get(turn);
            turn = (turn + 1) % FACES.size();
            Role role = role(station, face, get(face));
            if (!role.output() || role != Role.OUTPUT && !stocked(owner.slotsFor(role))) continue;
            var side = face.world(front());
            var origin = pos;
            if (station == Station.PLANTER && face == Face.TOP) {
                // The inventory lives at the base, but the external top face is one block higher.
                origin = pos.above();
                var roof = level.getBlockState(origin);
                if (!roof.is(owner.workshop) || roof.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.UPPER
                        || roof.getValue(BlockStateProperties.HORIZONTAL_FACING) != front()
                        || !ClaimTransfers.allowed(level, pos, origin)) return;
            }
            var inventory = ItemStorage.SIDED.find(level, pos, side);
            if (inventory != null) {
                // The greenhouse roof exposes this same inventory to hoppers.
                var exclude = station == Station.PLANTER ? Set.of(pos, pos.above()) : Set.of(pos);
                ItemNetworks.push(level, origin, side, inventory, 64, exclude);
            }
            break;
        }
    }

    int save() { return bits; }
    void load(int packed) {
        bits = packed >>> 30 == 0 ? packed : 0;
        for (Face face : FACES) if (!valid(get(face))) bits = 0;
        cachedFront = null;
    }

    List<Integer> snapshot() {
        var values = new java.util.ArrayList<Integer>(FACES.size() + 1);
        for (Face face : FACES) values.add(get(face));
        values.add(controls);
        return List.copyOf(values);
    }

    boolean apply(List<Integer> values) {
        if (values.size() != FACES.size() + 1 || !validControls(values.getLast())) return false;
        int packed = 0;
        for (int i = 0; i < FACES.size(); i++) {
            int value = values.get(i);
            if (!valid(value)) return false;
            packed |= value << (5 * i);
        }
        change(packed);
        setControls(values.getLast());
        return true;
    }

    void cycle(Face face) {
        Role next = role(station, face, get(face)).next(station);
        int code = next == standard(station, face) ? 0 : roles(station).indexOf(next) + 1;
        int shift = 5 * face.ordinal();
        change((bits & ~(ITEMS << shift)) | (code << shift));
    }

    void power(Face face) { change(bits ^ (POWER_OFF << (5 * face.ordinal()))); }
    void togglePipe(Face face) {
        if (hasPipe(station)) change(bits ^ (PIPE_OFF << (5 * face.ordinal())));
    }
    void reset() { change(0); setControls(0); }

    private void change(int packed) {
        if (bits == packed) return;
        bits = packed;
        owner.setChanged();
        invalidate();
    }

    void invalidate() {
        cachedFront = null;
        var level = owner.getLevel();
        if (level == null) return;
        ItemNetworks.invalidate(level);
        EnergyNetworks.invalidate(level);
        if (hasPipe(station)) FluidNetworks.invalidate(level);
        level.updateNeighborsAt(owner.getBlockPos(), owner.workshop);
    }
}
