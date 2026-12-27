package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.juganism.FissionBlock.Mode;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A workshop generator. One server-side transaction per paid game tick on the elected port. */
public final class FissionPlant extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    static final long MB = FluidNetworks.DROPLETS_PER_MB;
    static final int STEAM_PER_BATCH = 1000;
    // The supplied coolant carries five heat per mB. Keep the same heat budget as direct steam.
    static final int SODIUM_PER_BATCH = STEAM_PER_BATCH * SteamPlant.HEAT_PER_STEAM / SteamPlant.HEAT_PER_SODIUM;
    private static final int MAX_RATE = 64;
    private static final long RESERVOIR_MB_PER_ASSEMBLY = 8_000L;
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();

    record Contents(long fuel, long water, long steam, long waste, boolean sodium) {
        private static Codec<Long> bounded(long max) {
            return Codec.LONG.validate(n -> n >= 0 && n <= max ? com.mojang.serialization.DataResult.success(n)
                    : com.mojang.serialization.DataResult.error(() -> "Invalid reactor reservoir quantity"));
        }
        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                bounded(64_000L * MB * 5832).fieldOf("fuel").forGetter(Contents::fuel),
                bounded(64_000L * MB * 5832).fieldOf("water").forGetter(Contents::water),
                bounded(160_000L * MB * 5832).fieldOf("steam").forGetter(Contents::steam),
                bounded(64_000L * MB * 5832).fieldOf("waste").forGetter(Contents::waste),
                Codec.BOOL.optionalFieldOf("sodium", false).forGetter(Contents::sodium)
        ).apply(i, Contents::new));
    }

    public enum Status {
        OFF("Stopped"), RUNNING("Running"), REDSTONE("Paused by redstone"),
        FUEL("Add fuel"), WATER("Add water"), STEAM("Drain steam"), WASTE("Drain waste"),
        DISCONNECTED("Check the frame"), SODIUM("Add sodium"), HOT("Drain hot sodium"),
        DISABLED("Salt disabled");
        public final String title;
        Status(String title) { this.title = title; }
    }

    private final Tank[] tanks;
    private @Nullable FissionLayout layout;
    private ReactorLogic.@Nullable Group reporting;
    private List<Direction> outside = List.of();
    private long checked = -1, expires;
    private String fault = "Check the frame.";
    private int rate = 1;
    private boolean enabled, sodium;
    private int produced;
    private Status status = Status.OFF;

    FissionPlant(BlockPos pos, BlockState state) {
        super(Juganism.fissionType, pos, state);
        tanks = new Tank[]{
            new Tank(Mode.FUEL, FluidVariant.of(PetroFluids.GASES.get("fissile_fuel").fluid())),
            new Tank(Mode.WATER, FluidVariant.of(Fluids.WATER)),
            new Tank(Mode.STEAM, FluidVariant.of(PetroFluids.STEAM.fluid())),
            new Tank(Mode.WASTE, FluidVariant.of(PetroFluids.GASES.get("nuclear_waste").fluid()))
        };
    }

    private final class Tank extends SingleFluidStorage {
        final Mode role;
        FluidVariant resource;
        Tank(Mode mode, FluidVariant resource) { this.role = mode; this.resource = resource; }
        @Override public boolean supportsInsertion() { return role.input; }
        @Override protected boolean canInsert(FluidVariant type) { return role.input && resource.equals(type)
                && (role != Mode.WATER || !sodium || JugcraftConfig.isFeatureEnabled("salt")); }
        @Override protected long getCapacity(FluidVariant type) {
            if (layout == null) return 0;
            long capacity = switch (role) {
                case FUEL, WASTE -> layout.assemblies() * RESERVOIR_MB_PER_ASSEMBLY;
                case WATER -> layout.box().volume() * 64_000L;
                case STEAM -> layout.box().volume() * 160_000L;
            };
            return Math.max(amount, capacity * MB);
        }
        @Override protected void onFinalCommit() { setChanged(); }
        void store(long n) { amount = n; variant = n == 0 ? FluidVariant.blank() : resource; }
        long room() { return getCapacity(resource) - amount; }
    }

    public Mode mode() { return getBlockState().getValue(FissionBlock.MODE); }
    private @Nullable Tank tank() {
        var main = resolve();
        return main == null ? null : main.tanks[mode().ordinal()];
    }

    public final SingleSlotStorage<FluidVariant> port = new PlantPort(() -> mode().input, this::tank);

    static void invalidate(ServerLevel server) { VERSIONS.merge(server, 1L, Long::sum); }
    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) {
            invalidate(server);
            disconnectLogic(server);
        }
        layout = null;
        super.setRemoved();
    }
    boolean hasContents() {
        for (var tank : tanks) if (tank.amount > 0) return true;
        return false;
    }
    void bind(FissionLayout layout, long version, long until) {
        this.layout = layout;
        outside = List.of(layout.box().outside(worldPosition));
        checked = version;
        expires = until;
        if (!layout.owner().equals(worldPosition) && (enabled || rate != 1)) {
            enabled = false;
            rate = 1;
            setChanged();
        }
    }
    @Nullable FissionPlant resolve() {
        if (isRemoved() || !(level instanceof ServerLevel server) || !JugcraftConfig.isFeatureEnabled("machines")
                || !JugcraftConfig.isFeatureEnabled("uranium")) return null;
        long now = server.getGameTime(), version = VERSIONS.getOrDefault(server, 0L);
        if (checked != version || now >= expires) {
            layout = null;
            checked = version;
            expires = now + 40;
            fault = FissionLayout.assemble(server, worldPosition, version, now + 100);
        }
        if (layout == null) return null;
        var box = layout.box();
        if (server.hasChunksAt(box.min(), box.max()) && ClaimTransfers.allowed(server, worldPosition, layout.owner())
                && server.getBlockEntity(layout.owner()) instanceof FissionPlant main && main.layout == layout
                && !main.isRemoved()) return main;
        layout = null;
        expires = now + 20;
        fault = "Check the loaded chunks and land boundaries.";
        return null;
    }


    private void disconnectLogic(ServerLevel server) {
        if (reporting != null) reporting.clear(server);
        reporting = null;
    }

    void tick(ServerLevel server) {
        // Wake an empty shell once on assembly changes. Only its elected port maintains idle alarms.
        if (!enabled && reporting == null && (layout == null ? !hasContents() : mode().input)
                && checked == VERSIONS.getOrDefault(server, 0L)
                && (layout == null || !layout.owner().equals(worldPosition) || !layout.logic().monitoring())) return;
        var main = resolve();
        if (main == null || layout == null) {
            disconnectLogic(server);
            produced = 0;
            status = Status.DISCONNECTED;
            return;
        }
        if (main == this) {
            if (enabled) produce(server);
            else {
                produced = 0;
                status = Status.OFF;
            }
        }
        var role = mode();
        if (!role.input) {
            var output = main.tanks[role.ordinal()];
            if (output.amount > 0 && server.hasChunkAt(worldPosition.relative(outside.getFirst())))
                FluidNetworks.pushToNeighbors(server, worldPosition, output, output.amount, outside);
        }
        if (main == this && layout.logic().monitoring()) {
            var next = layout.logic();
            // Use the rated capacity, even if a smaller rebuilt shell still carries excess waste.
            next.publish(server, tanks[Mode.FUEL.ordinal()].amount < MB,
                    tanks[Mode.WASTE.ordinal()].amount >= layout.assemblies() * RESERVOIR_MB_PER_ASSEMBLY * MB * 9 / 10);
            if (reporting != next) {
                disconnectLogic(server);
                reporting = next;
            }
        } else disconnectLogic(server);
    }

    private void produce(ServerLevel server) {
        produced = 0;
        if (layout == null) return;
        if (layout.logic().paused(server)) {
            status = Status.REDSTONE;
            return;
        }
        Tank fuel = tanks[Mode.FUEL.ordinal()], water = tanks[Mode.WATER.ordinal()];
        Tank steam = tanks[Mode.STEAM.ordinal()], waste = tanks[Mode.WASTE.ordinal()];
        if (sodium && !JugcraftConfig.isFeatureEnabled("salt")) { status = Status.DISABLED; return; }
        long fluid = (sodium ? SODIUM_PER_BATCH : STEAM_PER_BATCH) * MB;
        // Reserve both outputs before spending either input. The rate is a ceiling, in whole batches.
        long batches = Math.min(rate, limit());
        if ((batches = Math.min(batches, fuel.amount / MB)) == 0) { status = Status.FUEL; return; }
        if ((batches = Math.min(batches, water.amount / fluid)) == 0) { status = sodium ? Status.SODIUM : Status.WATER; return; }
        if ((batches = Math.min(batches, steam.room() / fluid)) == 0) { status = sodium ? Status.HOT : Status.STEAM; return; }
        if ((batches = Math.min(batches, waste.room() / MB)) == 0) { status = Status.WASTE; return; }
        fuel.store(fuel.amount - batches * MB);
        water.store(water.amount - batches * fluid);
        steam.store(steam.amount + batches * fluid);
        waste.store(waste.amount + batches * MB);
        produced = (int)batches;
        status = Status.RUNNING;
        setChanged();
    }

    String portTitle() {
        var main = resolve();
        return mode().title(main != null && main.sodium);
    }
    boolean sodium() { return sodium; }
    boolean canSwitchCoolant() {
        return !enabled && tanks[1].amount == 0 && tanks[2].amount == 0
                && (sodium || JugcraftConfig.isFeatureEnabled("salt"));
    }
    boolean switchCoolant() {
        // Check raw droplets, even when both rounded mB gauges appear empty.
        if (!canSwitchCoolant()) return false;
        selectCoolant(!sodium);
        if (level instanceof ServerLevel server) FluidNetworks.invalidate(server);
        setChanged();
        return true;
    }
    private void selectCoolant(boolean useSodium) {
        sodium = useSodium;
        tanks[1].resource = FluidVariant.of(sodium ? PetroFluids.GASES.get("sodium").fluid() : Fluids.WATER);
        tanks[2].resource = FluidVariant.of(sodium ? PetroFluids.GASES.get("superheated_sodium").fluid() : PetroFluids.STEAM.fluid());
    }

    void changeMode(ServerPlayer player) {
        var server = player.level();
        if (level != server || isRemoved()) return;
        server.setBlockAndUpdate(worldPosition, getBlockState().cycle(FissionBlock.MODE));
        FluidNetworks.invalidate(server);
    }
    int limit() { return layout == null ? 0 : Math.min(MAX_RATE, layout.assemblies()); }
    int columns() { return layout == null ? 0 : layout.columns(); }
    int rate() { return Math.min(rate, limit()); }
    int produced() { return produced; }
    Status status() { return status; }
    boolean enabled() { return enabled; }
    SingleSlotStorage<FluidVariant> gauge(int index) { return tanks[index]; }
    void toggle() {
        enabled = !enabled;
        if (!enabled) {
            produced = 0;
            status = Status.OFF;
        }
        setChanged();
    }
    void adjust(int delta) {
        if (limit() == 0) return;
        rate = Math.clamp(rate() + delta, 1, limit());
        setChanged();
    }

    void inspect(ServerPlayer player) {
        if (resolve() == null) player.sendOverlayMessage(Component.literal(fault));
        else player.openMenu(this);
    }
    @Override public Component getDisplayName() { return Component.literal("Fission Reactor"); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public FissionMenu createMenu(int sync, Inventory inventory, Player player) {
        return new FissionMenu(sync, inventory, this);
    }

    private Contents contents() {
        return new Contents(tanks[0].amount, tanks[1].amount, tanks[2].amount, tanks[3].amount, sodium);
    }
    private void restore(Contents saved) {
        selectCoolant(saved.sodium());
        tanks[0].store(saved.fuel());
        tanks[1].store(saved.water());
        tanks[2].store(saved.steam());
        tanks[3].store(saved.waste());
        layout = null;
        checked = -1;
        produced = 0;
        status = Status.OFF;
        if (level instanceof ServerLevel server) invalidate(server);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (hasContents()) {
            builder.set(Juganism.fissionContents, contents());
            builder.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var saved = components.get(Juganism.fissionContents);
        if (saved != null) {
            restore(saved);
            enabled = false;
            rate = 1;
        }
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (hasContents()) output.store("reservoir", Contents.CODEC, contents());
        else if (sodium) output.putBoolean("sodium", true);
        if (enabled) output.putBoolean("enabled", true);
        if (rate != 1) output.putInt("rate", rate);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        restore(input.read("reservoir", Contents.CODEC).orElse(new Contents(0, 0, 0, 0, input.getBooleanOr("sodium", false))));
        enabled = input.getBooleanOr("enabled", false);
        rate = Math.clamp(input.getIntOr("rate", 1), 1, MAX_RATE);
    }
}
