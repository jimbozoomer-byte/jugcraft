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
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** A boiler or turbine has one persistent reservoir, regardless of how many valves are connected. */
public final class SteamPlant extends BlockEntity implements HeatSink, ExtendedMenuProvider<BlockPos> {
    static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int MAX = WorkshopShell.MAX;
    private static final long VOLUME = (long)MAX * MAX * MAX;
    private static final double BOILING = 373.15;
    static final int HEAT_PER_SODIUM = 5;
    static final int HEAT_PER_STEAM = 50;
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();

    record Contents(long water, long steam, long energy, int remainder, long hot, long cooled) {
        private static Codec<Long> bounded(long max) {
            return Codec.LONG.validate(n -> n >= 0 && n <= max ? com.mojang.serialization.DataResult.success(n)
                    : com.mojang.serialization.DataResult.error(() -> "Invalid steam reservoir quantity"));
        }
        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                bounded(VOLUME * 64_000 * MB).fieldOf("water").forGetter(Contents::water),
                bounded(VOLUME * 160_000 * MB).fieldOf("steam").forGetter(Contents::steam),
                bounded(VOLUME * 16_000_000).fieldOf("energy").forGetter(Contents::energy),
                Codec.intRange(0, 27).fieldOf("remainder").forGetter(Contents::remainder),
                bounded(VOLUME * 64_000 * MB).optionalFieldOf("hot", 0L).forGetter(Contents::hot),
                bounded(VOLUME * 160_000 * MB).optionalFieldOf("cooled", 0L).forGetter(Contents::cooled)
        ).apply(i, Contents::new));
    }
    private final boolean turbine, vent;
    private final Tank water, steam, hot, cooled;
    private final SimpleEnergyStorage battery = new SimpleEnergyStorage(VOLUME * 16_000_000, 0, Long.MAX_VALUE, this::setChanged);
    private @Nullable SteamLayout layout;
    private List<Direction> outside = List.of();
    private long checked = -1, expires, lastTick = Long.MIN_VALUE, nextPulse;
    private double heat;
    private int flow, generated, remainder;
    private String fault = "Check the shell.";

    SteamPlant(BlockPos pos, BlockState state) {
        super(Juganism.steamPlantType, pos, state);
        vent = state.is(Juganism.turbineVent);
        turbine = vent || state.is(Juganism.turbineValve);
        water = new Tank(FluidVariant.of(Fluids.WATER), false, !turbine);
        steam = new Tank(FluidVariant.of(PetroFluids.STEAM.fluid()), true, turbine);
        hot = new Tank(FluidVariant.of(PetroFluids.GASES.get("superheated_sodium").fluid()), false, !turbine);
        cooled = new Tank(FluidVariant.of(PetroFluids.GASES.get("sodium").fluid()), true, false);
    }

    private final class Tank extends SingleFluidStorage {
        final boolean upper, input;
        final FluidVariant fluid;
        Tank(FluidVariant fluid, boolean upper, boolean input) {
            this.fluid = fluid;
            this.upper = upper;
            this.input = input;
        }
        @Override public boolean supportsInsertion() {
            return input && (this != hot || JugcraftConfig.isFeatureEnabled("salt"));
        }
        @Override protected boolean canInsert(FluidVariant resource) {
            return supportsInsertion() && fluid.equals(resource);
        }
        @Override protected long getCapacity(FluidVariant resource) {
            return layout == null ? 0 : Math.max(amount, (upper ? layout.steamMb() : layout.waterMb()) * MB);
        }
        @Override protected void onFinalCommit() { setChanged(); }
        long room() { return (getCapacity(fluid) - amount) / MB; }
        void store(long droplets) {
            amount = droplets;
            variant = amount == 0 ? FluidVariant.blank() : fluid;
        }
    }

    private boolean inputPort() { return turbine ? !vent : !getBlockState().getValue(LIT); }
    int selectedGauge() {
        return (coolantPort() ? 2 : 0) + (inputPort() ? 0 : 1);
    }
    private boolean coolantPort() { return !turbine && getBlockState().getValue(SteamBlock.COOLANT); }
    private Tank selected(SteamPlant master) {
        if (coolantPort()) return inputPort() ? master.hot : master.cooled;
        return inputPort() == turbine ? master.steam : master.water;
    }
    private @Nullable Tank tank() {
        var master = resolve();
        return master == null ? null : selected(master);
    }

    public final SingleSlotStorage<FluidVariant> port = new PlantPort(this::inputPort, this::tank);
    public final EnergyStorage power = new EnergyStorage() {
        @Override public Object transferIdentity() {
            var master = resolve();
            return master == null ? this : master.battery;
        }
        @Override public boolean supportsInsertion() { return false; }
        @Override public boolean supportsExtraction() { return turbine && !vent; }
        @Override public long insert(long amount, TransactionContext tx) { return 0; }
        @Override public long extract(long amount, TransactionContext tx) {
            var master = supportsExtraction() ? resolve() : null;
            return master == null ? 0 : master.battery.extract(amount, tx);
        }
        @Override public long getAmount() {
            var master = resolve();
            return master == null ? 0 : master.battery.getAmount();
        }
        @Override public long getCapacity() {
            var master = resolve();
            return master == null ? 0 : Math.max(master.battery.getAmount(), master.layout.energy());
        }
    };

    static void invalidate(ServerLevel level) { VERSIONS.merge(level, 1L, Long::sum); }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) invalidate(server);
        layout = null;
        super.setRemoved();
    }
    boolean hasContents() { return water.amount > 0 || steam.amount > 0 || hot.amount > 0 || cooled.amount > 0
                || battery.getAmount() > 0 || remainder != 0; }
    void bind(SteamLayout shape, long version, long until) {
        layout = shape;
        checked = version;
        expires = until;
        outside = List.of(shape.box().outside(worldPosition));
    }

    @Nullable SteamPlant resolve() {
        if (!(level instanceof ServerLevel server) || isRemoved() || !JugcraftConfig.isFeatureEnabled("machines")) return null;
        long now = server.getGameTime(), version = VERSIONS.getOrDefault(server, 0L);
        if (checked != version || now >= expires) {
            checked = version;
            layout = null;
            expires = now + 40;
            fault = SteamLayout.assemble(server, worldPosition, turbine, version, now + 100);
        }
        if (layout == null) return null;
        var box = layout.box();
        var center = layout.owner();
        if (server.hasChunksAt(box.min(), box.max()) && ClaimTransfers.allowed(server, worldPosition, center)
                && server.getBlockEntity(center) instanceof SteamPlant master && master.layout == layout && !master.isRemoved())
            return master;
        layout = null;
        fault = "Check loaded chunks and land boundaries.";
        expires = now + 20;
        return null;
    }

    @Nullable SteamPlant boiler() { return turbine ? null : resolve(); }
    private double mass() {
        if (layout == null) return 1;
        var box = layout.box();
        return 50.0 * (box.volume() - (box.width() - 2) * (box.height() - 2) * (box.depth() - 2));
    }
    @Override public double temperature() { return 300 + heat / mass(); }
    @Override public boolean needsHeat() {
        return !turbine && layout != null && water.amount >= MB && steam.room() > 0 && temperature() < 3000;
    }
    @Override public double addHeat(double offered) {
        if (!needsHeat() || !Double.isFinite(offered) || offered <= 0) return 0;
        double accepted = Math.min(offered, Math.max(0, 2700 * mass() - heat));
        heat += accepted;
        setChanged();
        return accepted;
    }

    void tick(ServerLevel server) {
        // An idle shell can wait for a valve interaction or network lookup to assemble it.
        // After a reload, the one valve carrying the reservoir wakes the entire plant.
        if (layout == null && !hasContents() && heat == 0) return;
        var master = resolve();
        if (master == null) return;
        long now = server.getGameTime();
        if (master == this && lastTick != now) {
            lastTick = now;
            generated = flow = 0;
            if (turbine) spin();
            else {
                if (hot.amount >= MB) coolSodium();
                boil();
            }
            if (flow > 0) {
                if (now >= nextPulse) {
                    for (var p : layout.activeParts()) SteamBlock.pulse(server, p);
                    nextPulse = now + 20;
                }
                setChanged();
            }
        }
        if (!port.supportsInsertion()) {
            var output = selected(master);
            if (output.amount > 0) FluidNetworks.pushToNeighbors(server, worldPosition, output, output.amount, outside);
        } else if (turbine && master.battery.getAmount() > 0) {
            EnergyNetworks.pushToNeighbors(server, worldPosition, power, master.battery.getAmount(), outside);
        }
    }

    private void coolSodium() {
        // No heat is credited unless the same amount of cooled sodium fits in the return tank.
        if (layout == null || !needsHeat() || !JugcraftConfig.isFeatureEnabled("salt")) return;
        long available = Math.min(hot.amount / MB, cooled.room());
        long thermalLimit = (long)((2700 * mass() - heat) / HEAT_PER_SODIUM);
        long rate = (long)layout.limit() * HEAT_PER_STEAM / HEAT_PER_SODIUM;
        long moved = Math.min(available, Math.min(thermalLimit, rate));
        if (moved <= 0) return;
        hot.store(hot.amount - moved * MB);
        cooled.store(cooled.amount + moved * MB);
        heat += moved * HEAT_PER_SODIUM;
        setChanged();
    }

    private void boil() {
        if (heat <= 0) return;
        heat = Math.max(0, heat - heat / 110_001);
        if (heat < .01) heat = 0;
        if (lastTick % 100 == 0 || heat == 0) setChanged();
        double available = (heat - (BOILING - 300) * mass()) * .7;
        if (available < 50) return;
        // 10 energy per steam and 20% efficiency. A superheater moves at most 16 million heat per tick.
        flow = (int)Math.min(Math.min(available / HEAT_PER_STEAM, layout.limit()), Math.min(water.amount / MB, steam.room()));
        if (flow == 0) return;
        heat -= (double)flow * HEAT_PER_STEAM;
        water.store(water.amount - flow * MB);
        steam.store(steam.amount + flow * MB);
    }

    private void spin() {
        long amount = steam.amount / MB, room = layout.energy() - battery.getAmount();
        if (amount <= 0 || room <= 0) return;
        int per = layout.effectiveBlades() * SteamLayout.FULL_YIELD;
        long possible = Math.min(layout.limit(), Math.min(amount, (room * SteamLayout.MAX_BLADES - remainder) / per));
        if (possible < 1) return;
        double pressure = Math.min(1, amount / (double)layout.steamMb());
        // Allow a small starter supply to drain. Carry fractional JE forward rather than rounding each batch.
        flow = (int)Math.max(1, (long)(possible * pressure));
        long scaled = (long)flow * per + remainder;
        generated = (int)(scaled / SteamLayout.MAX_BLADES);
        remainder = (int)(scaled % SteamLayout.MAX_BLADES);
        battery.setAmount(battery.getAmount() + generated);
        steam.store(steam.amount - flow * MB);
        long recovered = Math.min(flow, Math.min(water.room(), layout.condensers() * 64_000L));
        if (recovered > 0) water.store(water.amount + recovered * MB);
    }

    public int flow() { return flow; }
    public int generated() { return generated; }
    public boolean turbine() { return turbine; }
    long storedEnergy() { return battery.getAmount(); }
    public boolean formed() { return resolve() != null; }
    @Nullable SteamLayout layout() { return layout; }
    @Nullable SingleFluidStorage gauge(int index) {
        return switch (index) {
            case 0 -> turbine ? steam : water;
            case 1 -> turbine ? water : steam;
            case 2 -> turbine ? null : hot;
            case 3 -> turbine ? null : cooled;
            default -> null;
        };
    }

    void inspect(ServerPlayer player) {
        if (resolve() == null) player.sendOverlayMessage(Component.literal(fault));
        else player.openMenu(this);
    }
    @Override public Component getDisplayName() {
        return Component.literal(turbine ? "Industrial Turbine" : "Thermoelectric Boiler");
    }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public SteamMenu createMenu(int sync, Inventory inventory, Player player) {
        return new SteamMenu(sync, inventory, this);
    }

    private Contents contents() { return new Contents(water.amount, steam.amount, battery.getAmount(), remainder, hot.amount, cooled.amount); }
    private void restore(Contents contents) {
        if (vent) return;
        water.store(contents.water());
        steam.store(contents.steam());
        if (turbine) {
            battery.setAmount(contents.energy());
            remainder = contents.remainder();
        } else {
            hot.store(contents.hot());
            cooled.store(contents.cooled());
        }
        layout = null;
        checked = -1;
        if (level instanceof ServerLevel server) invalidate(server);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (hasContents()) {
            builder.set(Juganism.steamContents, contents());
            builder.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var saved = components.get(Juganism.steamContents);
        if (saved != null) {
            restore(saved);
            if (level instanceof ServerLevel server) invalidate(server);
        }
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (hasContents()) output.store("reservoir", Contents.CODEC, contents());
        if (heat > 0) output.putDouble("heat", heat);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        restore(input.read("reservoir", Contents.CODEC).orElse(new Contents(0, 0, 0, 0, 0, 0)));
        double stored = input.getDoubleOr("heat", 0);
        heat = !turbine && Double.isFinite(stored) ? Math.clamp(stored, 0, VOLUME * 50.0 * 2700) : 0;
    }
}
