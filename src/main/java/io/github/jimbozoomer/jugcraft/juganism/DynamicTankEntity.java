package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.GasFluid;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidTankBlock;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Every valve delegates to one reservoir. An existing charge wins over position order when the
 * player expands a tank. Never redistribute fluid across chunks or silently merge two filled valves.
 */
public final class DynamicTankEntity extends BlockEntity {
    private static final int MAX = WorkshopShell.MAX;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();
    private record Shape(BlockPos min, BlockPos max, BlockPos master, int volume, long version, long expires) {}
    private @Nullable Shape shape;
    private long retryAt, failedVersion = -1;
    private String fault = "Build a hollow tank with a valve on a flat face.";
    private final SingleFluidStorage contents = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant fluid) {
            long blocks = shape == null ? 0 : shape.volume();
            long perBlock = fluid.getFluid() instanceof GasFluid ? 16_000_000L : 350_000L;
            // A smaller replacement shell can drain an existing overfill. It cannot accept more.
            return Math.max(amount, blocks * perBlock * MB);
        }
        @Override protected void onFinalCommit() { setChanged(); }
    };

    public final SingleSlotStorage<FluidVariant> port = new SingleSlotStorage<>() {
        @Override public long insert(FluidVariant fluid, long maximum, TransactionContext tx) {
            var tank = resolve();
            return tank == null ? 0 : tank.insert(fluid, maximum, tx);
        }
        @Override public long extract(FluidVariant fluid, long maximum, TransactionContext tx) {
            var tank = resolve();
            return tank == null ? 0 : tank.extract(fluid, maximum, tx);
        }
        @Override public boolean isResourceBlank() { return getAmount() == 0; }
        @Override public FluidVariant getResource() {
            var tank = resolve();
            return tank == null ? FluidVariant.blank() : tank.variant;
        }
        @Override public long getAmount() {
            var tank = resolve();
            return tank == null ? 0 : tank.amount;
        }
        @Override public long getCapacity() {
            var tank = resolve();
            return tank == null ? 0 : tank.getCapacity();
        }
    };

    DynamicTankEntity(BlockPos pos, BlockState state) { super(Juganism.dynamicTankType, pos, state); }

    static void invalidate(ServerLevel server) { VERSIONS.merge(server, 1L, Long::sum); }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) invalidate(server);
        super.setRemoved();
    }

    @Override public void clearRemoved() {
        super.clearRemoved();
        shape = null;
        retryAt = 0;
        if (level instanceof ServerLevel server) invalidate(server);
    }

    Component description() {
        var tank = resolve();
        if (tank == null || shape == null) return Component.literal(fault);
        return Component.literal((shape.max.getX() - shape.min.getX() + 1) + " x "
                + (shape.max.getY() - shape.min.getY() + 1) + " x "
                + (shape.max.getZ() - shape.min.getZ() + 1) + "   ").append(FluidTankBlock.describe(tank));
    }

    private @Nullable SingleFluidStorage resolve() {
        if (!(level instanceof ServerLevel server) || isRemoved() || !JugcraftConfig.isFeatureEnabled("machines")) return null;
        long version = VERSIONS.getOrDefault(server, 0L);
        long now = server.getGameTime();
        if (shape == null || shape.version != version || now >= shape.expires) {
            if (failedVersion == version && now < retryAt) return null;
            shape = null;
            if (!form(server, version, now)) {
                failedVersion = version;
                retryAt = now + 20;
                return null;
            }
        }
        if (shape == null || !server.hasChunksAt(shape.min, shape.max)
                || !ClaimTransfers.allowed(server, worldPosition, shape.master)
                || !(server.getBlockEntity(shape.master) instanceof DynamicTankEntity valve)
                || valve.shape != shape || valve.isRemoved()) {
            fault = "Check loaded chunks and land boundaries.";
            shape = null;
            return null;
        }
        return valve.contents;
    }

    private boolean reject(String message) {
        fault = message;
        return false;
    }

    private boolean form(ServerLevel server, long version, long now) {
        var shell = WorkshopShell.find(server, worldPosition, block -> block instanceof DynamicTankBlock);
        if (shell == null) return reject("Use a complete 3 to 18 block tank. Mount valves on flat faces.");
        BlockPos min = shell.min(), max = shell.max();
        var valves = new ArrayList<DynamicTankEntity>();
        DynamicTankEntity leader = null;
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            int edges = shell.edges(p);
            var state = server.getBlockState(p);
            if (edges == 0) {
                if (!state.isAir()) return reject("Clear the inside of the tank.");
                continue;
            }
            if (!ClaimTransfers.allowed(server, worldPosition, p)) return reject("Keep the tank inside one claim owner.");
            if (state.is(Juganism.dynamicTank)) continue;
            if (edges > 1) return reject("Use Dynamic Tank blocks on every edge.");
            if (state.is(Juganism.structuralGlass)) continue;
            if (!state.is(Juganism.dynamicValve) || !(server.getBlockEntity(p) instanceof DynamicTankEntity valve))
                return reject("Close the shell with casing, valves or Structural Glass.");
            if (valve.contents.amount > 0 && leader != null && leader.contents.amount > 0)
                return reject("Keep only one filled valve. Drain the other in a separate tank.");
            if (leader == null || valve.contents.amount > 0) leader = valve;
            valves.add(valve);
        }
        if (leader == null || !valves.contains(this)) return reject("Check the valve position.");
        var built = new Shape(min, max, leader.worldPosition, shell.volume(), version, now + 100);
        for (var valve : valves) {
            valve.shape = built;
            valve.failedVersion = -1;
        }
        return true;
    }


    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        var stored = StoredFluid.of(contents);
        if (stored != null) {
            components.set(JugcraftFluids.STORED_FLUID, stored);
            components.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        }
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var stored = components.get(JugcraftFluids.STORED_FLUID);
        if (stored != null) restore(stored.variant(), stored.amount());
    }
    private void restore(FluidVariant fluid, long amount) {
        contents.amount = fluid.isBlank() ? 0 : Math.clamp(amount, 0L, 16_000_000L * MB * MAX * MAX * MAX);
        contents.variant = contents.amount > 0 ? fluid : FluidVariant.blank();
        shape = null;
        if (level instanceof ServerLevel server) invalidate(server);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        contents.readValue(input);
        restore(contents.variant, contents.amount);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        contents.writeValue(output);
    }
}
