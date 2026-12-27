package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Two fixed intakes with the same cycle. Pumps draw from below. The MM collector needs air above. */
public final class PumpEntity extends FluidWorkshopEntity {
    public static final int POWER = 100, CAPACITY = 40_000, TICKS = 19, TANK_MB = 10_000, OUTPUT_MB = 256;
    static final int FILTERED_MB = 10;
    static final int FIELDS = 8;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB, BUCKET = 1000 * MB;
    private static final List<Direction> UP = List.of(Direction.UP), DOWN = List.of(Direction.DOWN);
    private final boolean collector;
    Direction outlet() { return collector ? Direction.DOWN : Direction.UP; }
    public enum Status { NO_SOURCE, FULL, MISMATCH, NO_POWER, PROTECTED, DISABLED, PAUSED, RUNNING }
    private Status status = Status.NO_SOURCE;
    private @Nullable UUID owner;
    boolean ownedBy(UUID viewer) { return owner == null || owner.equals(viewer); }
    private int paid, retry;
    private boolean lava, filtering;
    private final SingleFluidStorage tank = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant variant) { return TANK_MB * MB; }
        @Override public boolean supportsInsertion() { return false; }
        @Override protected boolean canInsert(FluidVariant resource) { return false; }
        @Override protected void onFinalCommit() { setChanged(); }
    };

    PumpEntity(BlockPos pos, BlockState state) {
        super(Juganism.pumpType, pos, state, CAPACITY, POWER, 3);
        collector = state.is(Juganism.ambientCollector);
    }
    void setOwner(UUID id) {
        owner = id;
        setChanged();
    }
    public SingleFluidStorage output() { return tank; }

    void tick(ServerLevel level, BlockState state) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) status = Status.DISABLED;
        else if (retry > 0) {
            retry--;
            return;
        } else {
            if (level.hasNeighborSignal(worldPosition)) status = Status.PAUSED;
            else {
                var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
                if (tank.amount > 0 && level.hasChunkAt(worldPosition.relative(outlet())))
                    FluidNetworks.pushToNeighbors(level, worldPosition, tank, OUTPUT_MB * MB, collector ? DOWN : UP);
                status = collector ? collect(level, rates) : pump(level, rates);
            }
            // Give blocked output networks and dry wells time to change before trying again.
            if (status != Status.RUNNING) retry = 4;
        }
        boolean lit = status == Status.RUNNING;
        if (state.getValue(LIT) != lit)
            level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private Status collect(ServerLevel level, WorkshopUpgrades.Rates rates) {
        if (tank.amount + MB > TANK_MB * MB) return Status.FULL;
        int cost = rates.usage(POWER);
        if (energy.getAmount() < cost) return Status.NO_POWER;
        var intake = worldPosition.above();
        if (!level.isInWorldBounds(intake) || !level.getBlockState(intake).isAir()) return Status.NO_SOURCE;
        if (tank.amount != 0 && tank.variant.getFluid() != PetroFluids.UNSTABLE_DIMENSIONAL_GAS.fluid())
            return Status.MISMATCH;
        if (++paid >= rates.ticks(TICKS)) {
            tank.variant = FluidVariant.of(PetroFluids.UNSTABLE_DIMENSIONAL_GAS.fluid());
            tank.amount += MB;
            paid = 0;
        }
        energy.setAmount(energy.getAmount() - cost);
        setChanged();
        return Status.RUNNING;
    }

    private Status pump(ServerLevel level, WorkshopUpgrades.Rates rates) {
        boolean filter = getItem(2).is(Juganism.filterUpgrade);
        if (filter && !JugcraftConfig.isFeatureEnabled("tin")) return Status.DISABLED;
        int cost = rates.usage(POWER);
        if (energy.getAmount() < cost) return Status.NO_POWER;
        BlockPos below = worldPosition.below();
        if (!level.isInWorldBounds(below)) return Status.NO_SOURCE;
        var source = level.getBlockState(below);
        boolean hot = source.is(Blocks.LAVA);
        if (!(hot || source.is(Blocks.WATER)) || !source.getFluidState().isSource()) return Status.NO_SOURCE;
        boolean heavy = !hot && filter;
        var fluid = hot ? Fluids.LAVA : heavy ? PetroFluids.HEAVY_WATER.source() : Fluids.WATER;
        long volume = heavy ? FILTERED_MB * MB : BUCKET;
        if (TANK_MB * MB - tank.amount < volume) return Status.FULL;
        if (tank.amount != 0 && tank.variant.getFluid() != fluid) return Status.MISMATCH;
        boolean starting = paid == 0 || hot != lava || heavy != filtering;
        int next = starting ? 1 : paid + 1;
        boolean complete = next >= rates.ticks(TICKS);
        // Check ownership both before starting a batch and immediately before taking its source.
        if (starting || complete) {
            if (!ClaimTransfers.allowed(level, worldPosition, below)) return Status.PROTECTED;
            if (hot && !Authority.mayChange(level, Authority.answering(level, owner), below)) return Status.PROTECTED;
        }
        if (complete) {
            if (hot && (!level.getBlockState(below).equals(source)
                    || !level.setBlockAndUpdate(below, Blocks.AIR.defaultBlockState()))) return Status.PROTECTED;
            tank.variant = FluidVariant.of(fluid);
            tank.amount += volume;
        }
        paid = complete ? 0 : next;
        lava = hot;
        filtering = heavy;
        energy.setAmount(energy.getAmount() - cost);
        setChanged();
        return Status.RUNNING;
    }

    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return FIELDS; }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> (int)energy.getAmount() & 65535;
                case 1 -> (int)(energy.getAmount() >>> 16);
                case 2 -> (int)(tank.amount / MB);
                case 3 -> tank.amount == 0 ? 0 : collector ? 4 : tank.variant.getFluid() == Fluids.LAVA ? 2
                        : tank.variant.getFluid() == PetroFluids.HEAVY_WATER.source() ? 3 : 1;
                case 4 -> paid;
                case 5 -> status.ordinal();
                case 6 -> lava ? 1 : 0;
                case 7 -> collector ? 1 : 0;
                default -> 0;
            };
        }
    };

    @Override net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage gauge(int index) {
        return index == 0 ? tank : null;
    }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new PumpMenu(id, player, this, data);
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {}
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        var stored = StoredFluid.of(tank);
        if (stored != null) builder.set(JugcraftFluids.STORED_FLUID, stored);
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        restoreEnergy(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        var stored = components.get(JugcraftFluids.STORED_FLUID);
        if (stored != null && stored.amount() > 0) stored.restore(tank);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        paid = Math.clamp(input.getIntOr("paid", 0), 0, TICKS - 1);
        lava = input.getBooleanOr("lava", false);
        filtering = input.getBooleanOr("filtering", false);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        tank.readValue(input.childOrEmpty("tank"));
        tank.amount = tank.variant.isBlank() ? 0 : Math.clamp(tank.amount, 0L, TANK_MB * MB);
        if (tank.amount == 0) tank.variant = FluidVariant.blank();
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("paid", paid);
        output.putBoolean("lava", lava);
        output.putBoolean("filtering", filtering);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        tank.writeValue(output.child("tank"));
    }
}
