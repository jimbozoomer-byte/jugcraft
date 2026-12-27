package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.juganism.GasRecipes.Dose;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One 4 x 4 column. The controller owns both liquids and only formed valves have access. */
public final class EvaporationEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos>, HeatSink {
    static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int MAX = 18;
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();

    public enum State {
        ASSEMBLY("4 x 4 base, 3 to 18 high"), WALL("Close sides with casing or glass"),
        EDGE("Use casing on vertical edges"), FLOOR("Fill the base with 16 casings"),
        INTERIOR("Clear the 2 x 2 core to the top"), VALVE("Put a valve in a side wall"),
        CLAIM("Check claims and loaded chunks"), SECOND("Use a single controller"),
        OFF("Disabled"), PAUSED("Paused - both tanks can drain"), DRY("Supply water or brine"),
        WARMING("Warm above 300 K"), DRAIN("Drain the product tank"), LOW("Needs 10 mB of input"),
        RUNNING("Evaporating");
        public final String label;
        State(String label) { this.label = label; }
    }

    private record Recipe(String feature, Dose input, Dose result) {}
    private static final class Recipes {
        static final List<Recipe> ALL = read();
        private static List<Recipe> read() {
            var rows = new ArrayList<Recipe>();
            try (var stream = EvaporationEntity.class.getResourceAsStream("/jugcraft/juganism_evaporation.json");
                    var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
                for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                    var row = element.getAsJsonObject();
                    rows.add(new Recipe(row.get("feature").getAsString(),
                            new Dose(row.getAsJsonArray("fluids").get(0).getAsJsonArray()),
                            new Dose(row.getAsJsonArray("fluid_results").get(0).getAsJsonArray())));
                }
            } catch (IOException e) { throw new IllegalStateException("Thermal evaporation data", e); }
            return List.copyOf(rows);
        }
    }

    private record Plant(BlockPos min, BlockPos max, List<BlockPos> valves, List<BlockPos> panels, int height) {}
    private @Nullable Plant shape;
    private long version = -1, checkAt, sampleAt;
    private State fault = State.ASSEMBLY;
    private State status = State.ASSEMBLY;
    private double temperature = 300, ambient = 300, heat, credit, rate;
    private boolean initialized;
    private int suns;
    private @Nullable Direction checkedFacing;

    final SingleFluidStorage feed = tank(true), product = tank(false);
    private SingleFluidStorage tank(boolean input) {
        return new SingleFluidStorage() {
            @Override protected long getCapacity(FluidVariant variant) {
                return Math.max(amount, (input ? height() * 4L * 64_000 : 10_000) * MB);
            }
            @Override protected void onFinalCommit() { setChanged(); }
        };
    }

    public EvaporationEntity(BlockPos pos, BlockState state) {
        super(Juganism.evaporationType, pos, state);
    }

    public int height() { return shape == null ? 0 : shape.height; }
    public double temperature() { return temperature; }
    public int activePanels() { return suns; }
    public State status() { return status; }
    public long feedAmount() { return feed.amount; }
    public long outputAmount() { return product.amount; }
    public long inputLimit() { return feed.getCapacity(); }
    int hundredths() { return (int)Math.round(rate * 100); }
    boolean paused() { return status == State.PAUSED; }

    @Override public boolean needsHeat() {
        return shape != null && temperature < 3000 && (status == State.WARMING || status == State.RUNNING);
    }

    @Override public double addHeat(double offered) {
        if (!needsHeat() || offered <= 0 || !Double.isFinite(offered)) return 0;
        double capacity = 100.0 * shape.height;
        double applied = Math.min(offered, (3000 - temperature) * capacity);
        temperature += applied / capacity;
        setChanged();
        return applied;
    }
    Component summary() {
        return Component.literal(status.label + "  " + Math.round(temperature) + " K   "
                + feed.amount / MB + " mB in   " + product.amount / MB + " mB out");
    }
    static void invalidate(ServerLevel level) { VERSIONS.merge(level, 1L, Long::sum); }

    boolean connected(ServerLevel server, BlockPos valve) {
        return shape != null && !isRemoved() && JugcraftConfig.isFeatureEnabled("machines")
                && JugcraftConfig.isFeatureEnabled("salt") && version == VERSIONS.getOrDefault(server, 0L) && shape.valves.contains(valve)
                && server.hasChunksAt(shape.min, shape.max);
    }

    private static @Nullable Recipe recipe(FluidVariant input) {
        if (input.isBlank() || !JugcraftConfig.isFeatureEnabled("salt")) return null;
        for (var row : Recipes.ALL)
            if (row.input.fluid().equals(input) && JugcraftConfig.isFeatureEnabled(row.feature)) return row;
        return null;
    }

    boolean accepts(FluidVariant input) {
        var row = recipe(input);
        return row != null && (product.amount == 0 || row.result.fluid().equals(product.variant));
    }

    private static boolean panel(BlockState state) {
        return state.is(Juganism.advancedSolar) && SolarGeneratorBlock.part(state) == 0;
    }

    private static boolean side(ServerLevel server, BlockPos pos) {
        if (!server.hasChunkAt(pos)) return false;
        BlockState state = server.getBlockState(pos);
        return state.getBlock() instanceof EvaporationBlock || state.is(Juganism.structuralGlass);
    }

    private void inspect(ServerLevel server, BlockState state, long now) {
        shape = null;
        version = VERSIONS.getOrDefault(server, 0L);
        fault = State.ASSEMBLY;
        checkedFacing = state.getValue(HORIZONTAL_FACING);
        Direction across = checkedFacing.getClockWise();
        Direction in = state.getValue(HORIZONTAL_FACING).getOpposite();
        BlockPos foot = worldPosition, rim = worldPosition;
        for (int i = 1; i <= MAX && side(server, foot.below()); i++) foot = foot.below();
        for (int i = 1; i <= MAX && side(server, rim.above()); i++) rim = rim.above();
        int height = rim.getY() - foot.getY() + 1;
        checkAt = now + 40;
        if (height < 3 || height > MAX || foot.equals(worldPosition)) return;
        // The controller occupies either of the two middle positions on a wall.
        boolean first = side(server, foot.relative(across, 2)) && !side(server, foot.relative(across, -2));
        var start = foot.relative(across, first ? -1 : -2);
        var end = start.relative(in, 3).relative(across, 3).above(height - 1);
        var min = new BlockPos(Math.min(start.getX(), end.getX()), start.getY(), Math.min(start.getZ(), end.getZ()));
        var max = min.offset(3, height - 1, 3);
        if (!server.hasChunksAt(min, max)) { fault = State.CLAIM; return; }
        var valves = new ArrayList<BlockPos>();
        var panels = new ArrayList<BlockPos>();
        for (var p : BlockPos.betweenClosed(min, max)) {
            int y = p.getY() - min.getY();
            int edges = (p.getX() == min.getX() || p.getX() == max.getX() ? 1 : 0)
                    + (p.getZ() == min.getZ() || p.getZ() == max.getZ() ? 1 : 0);
            var wall = server.getBlockState(p);
            if (edges == 0 && y > 0) {
                if (!wall.isAir()) { fault = State.INTERIOR; return; }
                continue;
            }
            if (!ClaimTransfers.allowed(server, worldPosition, p)) { fault = State.CLAIM; return; }
            if (wall.is(Juganism.evaporationBlock)) continue;
            if (y == 0) { fault = State.FLOOR; return; }
            if (edges == 2) {
                if (y != height - 1 || !panel(wall)) { fault = State.EDGE; return; }
                panels.add(p.immutable());
            } else if (wall.is(Juganism.evaporationValve) && server.getBlockEntity(p) instanceof EvaporationValveEntity) {
                valves.add(p.immutable());
            } else if (wall.is(Juganism.evaporationController)) {
                if (!p.equals(worldPosition)) { fault = State.SECOND; return; }
            } else if (!wall.is(Juganism.structuralGlass)) {
                fault = State.WALL;
                return;
            }
        }
        if (valves.isEmpty()) { fault = State.VALVE; return; }
        for (var p : valves) ((EvaporationValveEntity)server.getBlockEntity(p)).source = worldPosition;
        shape = new Plant(min, max, valves, panels, height);
        checkAt = now + 100;
        sampleAt = 0;
    }

    private void sample(ServerLevel server, Plant plant, long now) {
        sampleAt = now + 20;
        // Vanilla plains (0.8) are the 300 K reference. Warmer biomes can evaporate passively.
        ambient = 300 + (server.getBiome(worldPosition).value().getBaseTemperature() - 0.8F) * 25;
        if (!initialized) { initialized = true; temperature = ambient; }
        suns = 0;
        for (BlockPos pos : plant.panels) {
            if (!panel(server.getBlockState(pos))) {
                shape = null;
                checkAt = now + 1;
                fault = State.EDGE;
                return;
            }
            if (server.dimensionType().hasSkyLight() && server.isBrightOutside()
                    && server.getBlockState(pos.above(2)).is(Juganism.advancedSolar)
                    && SolarGeneratorEntity.exposed(server, pos.above(2))) suns++;
        }
        heat = suns * (server.isRaining() ? 0.1 : 0.2);
    }

    private State work(ServerLevel server, BlockState state) {
        rate = 0;
        if (!JugcraftConfig.isFeatureEnabled("machines") || !JugcraftConfig.isFeatureEnabled("salt")) {
            shape = null;
            checkAt = 0;
            return State.OFF;
        }
        long now = server.getGameTime();
        if (now >= checkAt || state.getValue(HORIZONTAL_FACING) != checkedFacing
                || version != VERSIONS.getOrDefault(server, 0L)) inspect(server, state, now);
        if (shape == null) return fault;
        if (!server.hasChunksAt(shape.min, shape.max)) {
            shape = null;
            checkAt = now + 20;
            return fault = State.CLAIM;
        }
        if (now >= sampleAt) sample(server, shape, now);
        if (shape == null) return fault;
        double difference = temperature - ambient;
        double dissipation = Math.min(Math.abs(difference), 0.02 * Math.sqrt(Math.abs(difference)));
        temperature = Math.clamp(temperature + heat - Math.copySign(dissipation, difference), 0, 3000);
        if (now % 100 == 0) setChanged();
        if (server.hasNeighborSignal(worldPosition)) return State.PAUSED;
        if (feed.amount == 0) return State.DRY;
        Recipe job = recipe(feed.variant);
        if (job == null) return State.OFF;
        if (product.amount > 0 && !product.variant.equals(job.result.fluid())) return State.DRAIN;
        long room = (product.getCapacity() - product.amount) / job.result.amount();
        if (room <= 0) return State.DRAIN;
        long batches = feed.amount / job.input.amount();
        if (batches <= 0) return State.LOW;
        if (temperature <= 300) return State.WARMING;
        rate = (temperature - 300) * .4 * shape.height / MAX;
        double work = credit + rate;
        long count = Math.min((long)work, Math.min(room, batches));
        credit = work - (long)work;
        if (count > 0) {
            feed.amount -= count * job.input.amount();
            if (feed.amount == 0) feed.variant = FluidVariant.blank();
            product.variant = job.result.fluid();
            product.amount += count * job.result.amount();
            setChanged();
        }
        return State.RUNNING;
    }

    void tick(ServerLevel level, BlockState state) {
        status = work(level, state);
        if (shape == null) suns = 0;
        boolean formed = shape != null;
        if (formed != state.getValue(LIT))
            level.setBlock(worldPosition, state.setValue(LIT, formed), Block.UPDATE_CLIENTS);
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public EvaporationMenu createMenu(int sync, Inventory inventory, Player player) {
        return new EvaporationMenu(sync, inventory, this);
    }

    @Override public void setRemoved() {
        shape = null;
        super.setRemoved();
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        var input = StoredFluid.of(feed);
        var output = StoredFluid.of(product);
        if (input != null) builder.set(Juganism.evaporationFeed, input);
        if (output != null) builder.set(Juganism.evaporationProduct, output);
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var input = components.get(Juganism.evaporationFeed);
        var output = components.get(Juganism.evaporationProduct);
        restore(feed, input, MAX * 256_000L);
        restore(product, output, 10_000);
        shape = null;
        checkAt = 0;
    }

    // Height is not known on placement. Keep any overfill after a resize and allow it to drain.
    private static void restore(SingleFluidStorage tank, @Nullable StoredFluid data, long maxMb) {
        tank.amount = data == null || data.variant().isBlank() ? 0 : Math.clamp(data.amount(), 0L, maxMb * MB);
        tank.variant = tank.amount > 0 ? data.variant() : FluidVariant.blank();
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        feed.writeValue(output.child("feed"));
        product.writeValue(output.child("product"));
        if (initialized) output.putDouble("temperature", temperature);
        output.putDouble("credit", credit);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        feed.readValue(input.childOrEmpty("feed"));
        product.readValue(input.childOrEmpty("product"));
        restore(feed, StoredFluid.of(feed), MAX * 256_000L);
        restore(product, StoredFluid.of(product), 10_000);
        temperature = input.getDoubleOr("temperature", -1);
        initialized = Double.isFinite(temperature) && temperature >= 0 && temperature <= 3000;
        credit = input.getDoubleOr("credit", 0);
        if (!(credit >= 0 && credit < 1)) credit = 0;
        checkAt = 0;
        shape = null;
    }
}
