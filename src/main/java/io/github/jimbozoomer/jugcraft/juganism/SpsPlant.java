package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One SPS account per formed shell. Integer progress keeps the last paid input across saves and port changes. */
public final class SpsPlant extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();
    static final int MB = (int)FluidNetworks.DROPLETS_PER_MB;
    static final int REQUIRED = 1_000, COST = 1_000_000, CAPACITY = COST * REQUIRED;
    static final int INPUT = 2 * REQUIRED, OUTPUT = 1_000;
    record Contents(int input, int output, int paid, int energy) {
        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, INPUT * MB).fieldOf("input").forGetter(Contents::input),
                Codec.intRange(0, OUTPUT * MB).fieldOf("output").forGetter(Contents::output),
                Codec.intRange(0, REQUIRED - 1).fieldOf("paid").forGetter(Contents::paid),
                Codec.intRange(0, CAPACITY).fieldOf("energy").forGetter(Contents::energy)
        ).apply(i, Contents::new));
    }
    private final Tank source = new Tank("polonium", INPUT, true);
    private final Tank result = new Tank("antimatter", OUTPUT, false);
    private final SimpleEnergyStorage buffer = new SimpleEnergyStorage(CAPACITY, CAPACITY, 0, this::setChanged);
    private @Nullable SpsLayout layout;
    private List<Direction> outside = List.of();
    private boolean coil;
    private long checked = -1, expires, nextPulse;
    private String fault = "Check the SPS frame.";
    private int paid, spent;
    private BlockPos effect = BlockPos.ZERO;
    private long effectUntil;

    SpsPlant(BlockPos pos, BlockState state) { super(Juganism.spsType, pos, state); }

    private final class Tank extends SingleFluidStorage {
        final FluidVariant gas;
        final long capacity;
        final boolean input;
        Tank(String id, int size, boolean input) {
            gas = FluidVariant.of(PetroFluids.GASES.get(id).fluid());
            capacity = size * MB;
            this.input = input;
        }
        @Override public boolean supportsInsertion() { return input; }
        @Override protected boolean canInsert(FluidVariant type) { return input && gas.equals(type); }
        @Override protected long getCapacity(FluidVariant type) { return capacity; }
        @Override protected void onFinalCommit() { setChanged(); }
        void store(long n) { amount = n; variant = n == 0 ? FluidVariant.blank() : gas; }
    }

    boolean output() { return getBlockState().getValue(LIT); }
    void switchMode(ServerLevel server) {
        server.setBlockAndUpdate(worldPosition, getBlockState().cycle(LIT));
        FluidNetworks.invalidate(server);
    }
    public final SingleSlotStorage<FluidVariant> port = new PlantPort(() -> !output(), () -> {
        var main = resolve();
        return main == null ? null : output() ? main.result : main.source;
    });
    public final EnergyStorage power = new EnergyStorage() {
        private @Nullable SimpleEnergyStorage target() {
            var main = resolve();
            return main == null || !coil ? null : main.buffer;
        }
        @Override public boolean supportsInsertion() { return target() != null; }
        @Override public boolean supportsExtraction() { return false; }
        @Override public long insert(long amount, TransactionContext tx) {
            var tank = target();
            return tank == null || amount <= 0 ? 0 : tank.insert(amount, tx);
        }
        @Override public long extract(long amount, TransactionContext tx) { return 0; }
        @Override public long getAmount() {
            var tank = target();
            return tank == null ? 0 : tank.getAmount();
        }
        @Override public long getCapacity() { return target() == null ? 0 : CAPACITY; }
        @Override public Object transferIdentity() {
            var tank = target();
            return tank == null ? this : tank;
        }
    };
    static void invalidate(ServerLevel level) { VERSIONS.merge(level, 1L, Long::sum); }
    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) invalidate(server);
        layout = null;
        super.setRemoved();
    }
    boolean hasContents() {
        return paid > 0 || buffer.getAmount() != 0 || source.amount > 0 || result.amount > 0;
    }
    void bind(SpsLayout shape, Direction face, boolean power, long version, long until) {
        layout = shape;
        outside = List.of(face);
        coil = power;
        checked = version;
        expires = until;
    }

    @Nullable SpsPlant resolve() {
        if (isRemoved() || !(level instanceof ServerLevel server) || !JugcraftConfig.isFeatureEnabled("machines")
                || !JugcraftConfig.isFeatureEnabled("uranium")) return null;
        long now = server.getGameTime(), version = VERSIONS.getOrDefault(server, 0L);
        if (checked != version || now >= expires) {
            layout = null;
            checked = version;
            expires = now + 40;
            fault = SpsLayout.assemble(server, worldPosition, version, now + 100);
        }
        if (layout == null) return null;
        var c = layout.center();
        if (server.hasChunksAt(c.offset(-3,-3,-3), c.offset(3,3,3))
                && ClaimTransfers.allowed(server, worldPosition, layout.master())
                && server.getBlockEntity(layout.master()) instanceof SpsPlant main && main.layout == layout
                && !main.isRemoved()) return main;
        layout = null;
        expires = now + 20;
        fault = "Check the loaded chunks and land boundaries.";
        return null;
    }

    void tick(ServerLevel server) {
        if (!hasContents() && (!output() || layout == null)) {
            spent = 0;
            return;
        }
        var main = resolve();
        if (main == null) { spent = 0; return; }
        if (main == this) convert(server);
        if (output() && main.result.amount > 0 && server.hasChunkAt(worldPosition.relative(outside.getFirst())))
            FluidNetworks.pushToNeighbors(server, worldPosition, main.result, main.result.amount, outside);
    }

    private void convert(ServerLevel server) {
        int space = (int)((result.capacity - result.amount) / MB);
        int affordable = (int)Math.min(source.amount / MB, buffer.getAmount() / COST);
        spent = Math.min(affordable, Math.max(0, space * REQUIRED - paid));
        if (spent == 0) return;
        buffer.setAmount(buffer.getAmount() - (long)spent * COST);
        source.store(source.amount - spent * MB);
        paid += spent;
        result.store(result.amount + (paid / REQUIRED) * MB);
        paid %= REQUIRED;
        setChanged();
        long now = server.getGameTime();
        if (layout != null && now >= nextPulse) {
            var offset = layout.center().subtract(worldPosition);
            server.blockEvent(worldPosition, getBlockState().getBlock(), 10 + offset.getX(),
                    (3 + offset.getY()) * 7 + 3 + offset.getZ());
            nextPulse = now + 10;
        }
    }

    // A single short event drives the client effect. No particle stream or per-frame packets.
    @Override public boolean triggerEvent(int event, int data) {
        if (event < 7 || event > 13 || data < 0 || data >= 49) return super.triggerEvent(event, data);
        if (level != null && level.isClientSide()) {
            effect = new BlockPos(event - 10, data / 7 - 3, data % 7 - 3);
            effectUntil = level.getGameTime() + 14;
        }
        return true;
    }
    public @Nullable BlockPos effectOffset() {
        return level != null && level.getGameTime() < effectUntil ? effect : null;
    }

    SingleSlotStorage<FluidVariant> gauge(int index) { return index == 0 ? source : result; }
    int progress() { return paid; }
    int rate() { return spent; }
    int energy() { return (int)buffer.getAmount(); }
    int coils() { return layout == null ? 0 : layout.coils(); }
    boolean poweredPort() { return layout != null && coil; }

    void inspect(ServerPlayer player) {
        if (resolve() == null) player.sendOverlayMessage(Component.literal(fault));
        else player.openMenu(this);
    }
    @Override public Component getDisplayName() { return Component.literal("Supercritical Phase Shifter"); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public SpsMenu createMenu(int sync, Inventory inventory, Player player) {
        return new SpsMenu(sync, inventory, this);
    }

    private Contents contents() { return new Contents((int)source.amount, (int)result.amount, paid, energy()); }
    private void restore(Contents saved) {
        source.store(saved.input());
        result.store(saved.output());
        buffer.setAmount(saved.energy());
        paid = saved.paid();
        spent = 0;
        layout = null;
        checked = -1;
        if (level instanceof ServerLevel server) invalidate(server);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (hasContents()) {
            builder.set(Juganism.spsContents, contents());
            builder.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var saved = components.get(Juganism.spsContents);
        if (saved != null) restore(saved);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (hasContents()) output.store("reservoir", Contents.CODEC, contents());
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        restore(input.read("reservoir", Contents.CODEC).orElse(new Contents(0, 0, 0, 0)));
    }
}
