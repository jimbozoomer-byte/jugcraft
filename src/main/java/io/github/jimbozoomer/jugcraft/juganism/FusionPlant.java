package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The top controller owns every balance. Reloading, rotating or mining a port cannot copy the store. */
public final class FusionPlant extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();
    static final int MB = (int)FluidNetworks.DROPLETS_PER_MB;
    static final int TANK = 1_000, COOLANT = 1_000_000, CAPACITY = 1_000_000_000;
    static final int START = 1_000_000, YIELD = 500_000, MAX_RATE = 98;
    static final int DEUTERIUM = 0, TRITIUM = 1, MIX = 2, WATER = 3, STEAM = 4;

    record Contents(int d, int t, int fuel, int water, int steam, int charge, int stored, boolean fitted, boolean ready) {
        private static final Codec<Integer> GAS = Codec.intRange(0, TANK * MB);
        private static final Codec<Integer> LIQUID = Codec.intRange(0, COOLANT * MB);
        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                GAS.fieldOf("deuterium").forGetter(Contents::d),
                GAS.fieldOf("tritium").forGetter(Contents::t),
                GAS.fieldOf("fuel").forGetter(Contents::fuel),
                LIQUID.fieldOf("water").forGetter(Contents::water),
                LIQUID.fieldOf("steam").forGetter(Contents::steam),
                Codec.intRange(0, START).fieldOf("charge").forGetter(Contents::charge),
                Codec.intRange(0, CAPACITY).fieldOf("stored").forGetter(Contents::stored),
                Codec.BOOL.fieldOf("fitted").forGetter(Contents::fitted),
                Codec.BOOL.fieldOf("ready").forGetter(Contents::ready)
        ).apply(i, Contents::new));
        static final Contents EMPTY = new Contents(0, 0, 0, 0, 0, 0, 0, false, false);
    }

    enum Status {
        OFF("Idle"), FRAME("Check shell"), PORT("Set an outlet"), STOP("Redstone pause"),
        STARTER("Fit a Hohlraum"), LASER("Supply laser JE"), FUEL("Supply fuel"),
        BUFFER("Drain JE"), RUN("Generating"), STEAM("Generating + steam");
        public final String label;
        Status(String label) { this.label = label; }
    }

    private final class Tank extends SingleFluidStorage {
        final FluidVariant type;
        final boolean input;
        final int size;
        Tank(FluidVariant type, boolean input, int capacity) {
            this.type = type;
            this.input = input;
            this.size = capacity * MB;
        }
        @Override public boolean supportsInsertion() { return input; }
        @Override protected boolean canInsert(FluidVariant variant) { return input && type.equals(variant); }
        @Override protected long getCapacity(FluidVariant variant) { return size; }
        @Override protected void onFinalCommit() { setChanged(); }
        void store(long quantity) {
            amount = quantity;
            variant = amount == 0 ? FluidVariant.blank() : type;
        }
    }

    private final Tank[] tanks;
    private final SimpleEnergyStorage charge = new SimpleEnergyStorage(START, START, 0, this::setChanged);
    private final SimpleEnergyStorage energy = new SimpleEnergyStorage(CAPACITY, 0, CAPACITY, this::setChanged);
    private @Nullable FusionLayout layout;
    private ReactorLogic.@Nullable Group reporting;
    private List<Direction> face = List.of();
    private String fault = "Check the fusion frame.";
    private long checked = -1, expires;
    private boolean enabled, fitted, ready;
    private int rate = 2, last;
    private Status status = Status.OFF;
    final Storage<FluidVariant> pipes;

    FusionPlant(BlockPos pos, BlockState state) {
        super(Juganism.fusionType, pos, state);
        tanks = state.is(Juganism.fusionController) ? new Tank[] {
            gas("deuterium"), gas("tritium"), gas("fusion_fuel"),
            new Tank(FluidVariant.of(Fluids.WATER), true, COOLANT),
            new Tank(FluidVariant.of(PetroFluids.STEAM.fluid()), false, COOLANT)
        } : new Tank[0];
        var parts = new ArrayList<PlantPort>();
        if (state.is(Juganism.fusionPort)) for (int i = 0; i <= STEAM; i++) {
            int index = i;
            parts.add(new PlantPort(() -> !output() && index != STEAM, () -> {
                if (output() != (index == STEAM)) return null;
                var main = resolve();
                return main == null ? null : main.tanks[index];
            }));
        }
        pipes = new CombinedStorage<>(parts);
    }

    private Tank gas(String name) {
        return new Tank(FluidVariant.of(PetroFluids.GASES.get(name).fluid()), true, TANK);
    }

    boolean isPort() { return getBlockState().is(Juganism.fusionPort); }
    boolean output() { return isPort() && getBlockState().getValue(LIT); }
    void switchMode(ServerLevel server) {
        if (!isPort()) return;
        server.setBlockAndUpdate(worldPosition, getBlockState().cycle(LIT));
        invalidate(server);
        FluidNetworks.invalidate(server);
        EnergyNetworks.invalidate(server);
    }
    final EnergyStorage power = new EnergyStorage() {
        private @Nullable SimpleEnergyStorage source() {
            var main = output() ? resolve() : null;
            return main == null ? null : main.energy;
        }
        @Override public boolean supportsInsertion() { return false; }
        @Override public boolean supportsExtraction() { return source() != null; }
        @Override public long insert(long amount, TransactionContext tx) { return 0; }
        @Override public long extract(long amount, TransactionContext tx) {
            var store = source();
            return store == null || amount <= 0 ? 0 : store.extract(amount, tx);
        }
        @Override public long getAmount() {
            var store = source();
            return store == null ? 0 : store.getAmount();
        }
        @Override public long getCapacity() { return source() == null ? 0 : CAPACITY; }
        @Override public Object transferIdentity() {
            var store = source();
            return store == null ? this : store;
        }
    };

    // A focus is a light receiver only. Ordinary cables cannot consume ignition charge or fill it.
    @Nullable EnergyStorage focus(Direction from) {
        if (!getBlockState().is(Juganism.focusMatrix)) return null;
        var main = resolve();
        return main == null || main.ready || face.getFirst() != from ? null : main.charge;
    }
    static void invalidate(ServerLevel world) { VERSIONS.merge(world, 1L, Long::sum); }
    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) {
            invalidate(server);
            disconnectLogic(server);
        }
        layout = null;
        super.setRemoved();
    }
    void bind(FusionLayout shape, Direction side, long version, long until) {
        layout = shape;
        face = List.of(side);
        checked = version;
        expires = until;
    }
    @Nullable FusionPlant resolve() {
        if (isRemoved() || !(level instanceof ServerLevel world) || !JugcraftConfig.isFeatureEnabled("machines")
                || !JugcraftConfig.isFeatureEnabled("uranium") || !JugcraftConfig.isFeatureEnabled("lithium")) return null;
        long version = VERSIONS.getOrDefault(world, 0L), now = world.getGameTime();
        if (checked != version || now >= expires) {
            layout = null;
            checked = version;
            expires = now + 20;
            fault = FusionLayout.assemble(world, worldPosition, version, now + 40);
        }
        if (layout == null) return null;
        var center = layout.center();
        if (world.hasChunksAt(center.offset(-2,-2,-2), center.offset(2,2,2))
                && ClaimTransfers.allowed(world, worldPosition, layout.top())
                && world.getBlockEntity(layout.top()) instanceof FusionPlant main
                && main.layout == layout && !main.isRemoved() && main.tanks.length != 0) return main;
        layout = null;
        fault = "Check loaded chunks and land boundaries.";
        expires = now + 10;
        return null;
    }

    private void disconnectLogic(ServerLevel server) {
        if (reporting != null) reporting.clear(server);
        reporting = null;
    }

    void tick(ServerLevel server) {
        last = 0;
        status = Status.OFF;
        if (enabled || stored() > 0 || tanks[STEAM].amount > 0 || reporting != null
                || checked != VERSIONS.getOrDefault(server, 0L) || layout != null && layout.logic().monitoring()) {
            if (resolve() != this || layout == null) {
                disconnectLogic(server);
                status = Status.FRAME;
            }
            else {
                if (enabled) status = generate(server, layout);
                for (var at : layout.outputs()) {
                    if (stored() == 0 && tanks[STEAM].amount == 0) break;
                    if (!ClaimTransfers.allowed(server, worldPosition, at)
                            || !(server.getBlockEntity(at) instanceof FusionPlant out) || out.layout != layout
                            || !out.output() || !server.hasChunkAt(at.relative(out.face.getFirst()))) continue;
                    if (stored() > 0) EnergyNetworks.pushToNeighbors(server, at, energy, energy.getAmount(), out.face);
                    if (tanks[STEAM].amount > 0)
                        FluidNetworks.pushToNeighbors(server, at, tanks[STEAM], tanks[STEAM].amount, out.face);
                }
                if (layout.logic().monitoring()) {
                    var next = layout.logic();
                    boolean depleted = amount(MIX) < 2 && (amount(DEUTERIUM) < 1 || amount(TRITIUM) < 1);
                    next.publish(server, depleted, !ready && fitted && charge() >= START && !depleted
                            && !layout.outputs().isEmpty() && CAPACITY - stored() >= 2 * YIELD);
                    if (reporting != next) {
                        disconnectLogic(server);
                        reporting = next;
                    }
                } else disconnectLogic(server);
            }
        }
        boolean active = last > 0;
        if (getBlockState().getValue(LIT) != active)
            server.setBlock(worldPosition, getBlockState().setValue(LIT, active), Block.UPDATE_CLIENTS);
    }

    private Status generate(ServerLevel server, FusionLayout shell) {
        if (shell.outputs().isEmpty()) return Status.PORT;
        if (shell.logic().paused(server)) return Status.STOP;
        if (!ready && !fitted) return Status.STARTER;
        if (!ready && charge() < START) return Status.LASER;

        int pairs = Math.min(rate / 2, (CAPACITY - stored()) / (2 * YIELD));
        if (pairs == 0) return Status.BUFFER;
        // Reserve room before touching the starter or either feed. Never consume a fractional pair.
        int mixed = Math.min(pairs, amount(MIX) / 2);
        int split = Math.min(pairs - mixed, Math.min(amount(DEUTERIUM), amount(TRITIUM)));
        if (mixed + split == 0) return Status.FUEL;
        if (!ready) {
            charge.setAmount(0);
            fitted = false;
            ready = true;
        }
        tanks[MIX].store(tanks[MIX].amount - 2L * mixed * MB);
        tanks[DEUTERIUM].store(tanks[DEUTERIUM].amount - (long)split * MB);
        tanks[TRITIUM].store(tanks[TRITIUM].amount - (long)split * MB);
        last = 2 * (mixed + split);
        energy.setAmount(energy.getAmount() + (long)last * YIELD);
        int coolant = Math.min(last * 500, Math.min(amount(WATER), (int)((tanks[STEAM].size - tanks[STEAM].amount) / MB)));
        if (coolant > 0) {
            tanks[WATER].store(tanks[WATER].amount - (long)coolant * MB);
            tanks[STEAM].store(tanks[STEAM].amount + (long)coolant * MB);
        }
        setChanged();
        return coolant > 0 ? Status.STEAM : Status.RUN;
    }

    void fit(ServerPlayer player, ItemStack held) {
        var main = resolve();
        String message;
        if (main == null) message = fault;
        else if (main.ready || main.fitted) message = "The starter is already fitted.";
        else if (!held.is(Juganism.hohlraum) || !held.getComponentsPatch().isEmpty()) message = "Use a plain Hohlraum.";
        else {
            main.fitted = true;
            if (!player.hasInfiniteMaterials()) held.shrink(1);
            main.setChanged();
            message = "Hohlraum fitted. Supply fuel and laser JE.";
        }
        player.sendOverlayMessage(Component.literal(message));
    }

    boolean enabled() { return enabled; }
    boolean fitted() { return fitted; }
    boolean primed() { return ready; }
    int rate() { return rate; }
    int charge() { return (int)charge.getAmount(); }
    int stored() { return (int)energy.getAmount(); }
    int amount(int index) { return (int)(tanks[index].amount / MB); }
    int last() { return last; }
    Status status() { return status; }
    SingleFluidStorage gauge(int index) { return tanks[index]; }
    void toggle() { enabled = !enabled; setChanged(); }
    void adjust(int step) { rate = Math.clamp(rate + 2 * step, 2, MAX_RATE); setChanged(); }

    void inspect(ServerPlayer player) {
        if (resolve() == null) player.sendOverlayMessage(Component.literal(fault));
        else player.openMenu(this);
    }
    @Override public Component getDisplayName() { return Component.literal("Fusion Reactor"); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public FusionMenu createMenu(int sync, Inventory inventory, Player player) {
        return new FusionMenu(sync, inventory, this);
    }

    private Contents contents() {
        return tanks.length == 0 ? Contents.EMPTY : new Contents((int)tanks[DEUTERIUM].amount, (int)tanks[TRITIUM].amount,
                (int)tanks[MIX].amount, (int)tanks[WATER].amount, (int)tanks[STEAM].amount, charge(), stored(), fitted, ready);
    }
    private void restore(Contents saved) {
        if (tanks.length == 0) return;
        tanks[DEUTERIUM].store(saved.d());
        tanks[TRITIUM].store(saved.t());
        tanks[MIX].store(saved.fuel());
        tanks[WATER].store(saved.water());
        tanks[STEAM].store(saved.steam());
        charge.setAmount(saved.charge());
        energy.setAmount(saved.stored());
        fitted = saved.fitted();
        ready = saved.ready();
        layout = null;
        checked = -1;
        last = 0;
        if (level instanceof ServerLevel server) invalidate(server);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        var snapshot = contents();
        if (!snapshot.equals(Contents.EMPTY)) {
            builder.set(Juganism.fusionContents, snapshot);
            builder.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var saved = components.get(Juganism.fusionContents);
        if (saved != null) restore(saved);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (tanks.length == 0) return;
        output.store("reservoir", Contents.CODEC, contents());
        if (enabled) output.putBoolean("enabled", true);
        if (rate != 2) output.putInt("rate", rate);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (tanks.length == 0) return;
        restore(input.read("reservoir", Contents.CODEC).orElse(Contents.EMPTY));
        enabled = input.getBooleanOr("enabled", false);
        rate = Math.clamp(input.getIntOr("rate", 2), 2, MAX_RATE) & ~1;
    }
}
