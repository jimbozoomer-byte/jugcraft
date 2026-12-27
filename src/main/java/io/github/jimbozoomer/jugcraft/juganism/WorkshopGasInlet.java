package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/** Transactional input into one shared gas or liquid balance. Transfer only whole mB. */
final class WorkshopGasInlet extends SnapshotParticipant<Integer> implements SingleSlotStorage<FluidVariant> {
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private final int index;
    private final FluidVariant gas;
    private final net.minecraft.world.level.block.entity.BlockEntity owner;
    private final Infusion material;
    private final int[] balances;
    private final int limit;

    WorkshopGasInlet(WorkshopEntity owner, int[] balances, int limit, Infusion material) {
        this(owner, balances, limit, material, material.ordinal());
    }

    WorkshopGasInlet(net.minecraft.world.level.block.entity.BlockEntity owner, int[] balances,
                      int limit, Infusion material, int index) {
        this.index = index;
        this.material = material;
        this.gas = FluidVariant.of(material.pipeFluid());
        this.owner = owner;
        this.balances = balances;
        this.limit = limit;
    }

    WorkshopGasInlet(PetrogenicEntity owner, int[] balances, FluidVariant liquid, int index) {
        this.owner = owner;
        this.material = Infusion.NONE;
        this.gas = liquid;
        this.balances = balances;
        this.limit = owner.machine.tank;
        this.index = index;
    }

    static net.fabricmc.fabric.api.transfer.v1.storage.Storage<FluidVariant> manifold(
            WorkshopEntity owner, int[] balances, int limit) {
        var ports = new java.util.ArrayList<WorkshopGasInlet>();
        for (var material : Infusion.values()) {
            if (material != Infusion.OSMIUM && owner.workshop.station.acceptsMaterial(material))
                ports.add(new WorkshopGasInlet(owner, balances, limit, material));
        }
        return new net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage<>(ports);
    }

    private int capacity() {
        return owner instanceof WorkshopEntity workshop ? workshop.reagentCapacity(limit) : limit;
    }
    @Override public boolean isResourceBlank() { return balances[index] == 0; }
    @Override public FluidVariant getResource() {
        return isResourceBlank() ? FluidVariant.blank() : gas;
    }
    @Override public long getCapacity() { return Math.max(balances[index], capacity()) * MB; }
    @Override public long getAmount() { return balances[index] * MB; }
    @Override public boolean supportsExtraction() { return false; }
    @Override public long extract(FluidVariant kind, long max, TransactionContext tx) { return 0; }
    @Override public long insert(FluidVariant kind, long max, TransactionContext tx) {
        if (max < MB || !kind.equals(gas)
                || !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("machines")
                || material == Infusion.ANTIMATTER && !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("uranium")
                || material == Infusion.TIN && !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("tin"))
            return 0;
        int accepted = (int) Math.min(capacity() - balances[index], max / MB);
        if (accepted <= 0) return 0;
        updateSnapshots(tx);
        balances[index] += accepted;
        return accepted * MB;
    }
    @Override protected Integer createSnapshot() { return balances[index]; }
    @Override protected void readSnapshot(Integer previous) { balances[index] = previous; }
    @Override protected void onFinalCommit() { owner.setChanged(); }
}
