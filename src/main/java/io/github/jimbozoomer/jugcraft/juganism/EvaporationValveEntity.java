package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Resolve through the world on use, including for pipe lookups cached across a rebuild. */
public final class EvaporationValveEntity extends BlockEntity {
    @Nullable BlockPos source;
    public final Storage<FluidVariant> port = new CombinedStorage<>(List.of(new End(false), new End(true)));

    EvaporationValveEntity(BlockPos pos, BlockState state) {
        super(Juganism.evaporationValveType, pos, state);
    }

    @Nullable EvaporationEntity controller() {
        if (source == null || isRemoved() || !(level instanceof ServerLevel server)
                || !server.hasChunkAt(source) || !ClaimTransfers.allowed(server, source, worldPosition)
                || !(server.getBlockEntity(source) instanceof EvaporationEntity tower)
                || !tower.connected(server, worldPosition)) return null;
        return tower;
    }

    private final class End implements SingleSlotStorage<FluidVariant> {
        final boolean input;

        End(boolean input) { this.input = input; }
        private @Nullable SingleFluidStorage tank() {
            var tower = controller();
            return tower == null ? null : input ? tower.feed : tower.product;
        }
        @Override public boolean supportsInsertion() { return input; }
        @Override public long insert(FluidVariant fluid, long maximum, TransactionContext tx) {
            var tower = input ? controller() : null;
            if (tower == null || tower.paused() || !tower.accepts(fluid)) return 0;
            return tower.feed.insert(fluid, maximum, tx);
        }
        @Override public long extract(FluidVariant fluid, long maximum, TransactionContext tx) {
            var tower = controller();
            if (tower == null || input && !tower.paused()) return 0;
            return (input ? tower.feed : tower.product).extract(fluid, maximum, tx);
        }
        @Override public boolean isResourceBlank() { return getAmount() == 0; }
        @Override public FluidVariant getResource() {
            var tank = tank();
            return tank == null ? FluidVariant.blank() : tank.variant;
        }
        @Override public long getAmount() {
            var tank = tank();
            return tank == null ? 0 : tank.amount;
        }
        @Override public long getCapacity() {
            var tank = tank();
            return tank == null ? 0 : tank.getCapacity();
        }
    }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) EvaporationEntity.invalidate(server);
        source = null;
        super.setRemoved();
    }
}
