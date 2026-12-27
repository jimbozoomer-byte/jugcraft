package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Supply and collection use the same private links and mounted QIO drives as the workstation.
 * All three routes are independent. At most one stack per direction per half second. */
final class QuantumMining {
    static final int SPEED = SIZE, ECONOMY = SPEED + 1, FILLER = ECONOMY + 1, SLOTS = FILLER + 1 + MinerPlan.LIMIT;
    static final int RESERVE = CAPACITY * 4;
    private final DigitalMinerEntity machine;
    final QuantumFlow.Connection connection = new QuantumFlow.Connection();
    private int last = -10, lastImport = -10, slot;

    QuantumMining(DigitalMinerEntity machine) { this.machine = machine; }
    private MinerPlan plan() { return machine.survey.plan; }
    WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(machine.getItem(SPEED), machine.getItem(ECONOMY)); }
    int capacity() { return rates().capacity(RESERVE); }

    void join(ServerLevel world) {
        connection.join(machine.owner != null && plan().power() >= 0
                ? QuantumStore.get(world).link(new QuantumStore.Key(machine.owner, plan().power())) : null, QuantumFlow.MINER);
    }

    boolean authorized(ServerLevel world, BlockPos pos) {
        return machine.owner != null && ClaimTransfers.allowed(world, machine.getBlockPos(), pos)
                && LandRegistry.mayBuildFor(machine.owner, world, pos) && !TownProtection.shieldsBlock(world, pos);
    }

    boolean paused(ServerLevel world) {
        return !plan().on(MinerPlan.IGNORE) && world.hasNeighborSignal(machine.getBlockPos()) != plan().on(MinerPlan.HIGH);
    }

    boolean needsBlock(int index) {
        var fill = plan().supply(index);
        return fill != Items.AIR && !((fill == Items.STONE || fill == Items.COBBLESTONE)
                && machine.getItem(STONE).is(Juganism.stoneUpgrade));
    }

    boolean ready(ServerLevel world, int index) {
        var item = plan().supply(index);
        if (!MinerPlan.filler(item)) return false;
        if (!needsBlock(index)) return true;
        int target = FILLER + index;
        var stack = machine.getItem(target);
        if (!stack.isEmpty() && !machine.canPlaceItem(target, stack)) return false;
        // Pull on demand. A full default stack cannot block the other six supplies.
        int now = world.getServer().getTickCount();
        if (plan().on(MinerPlan.IMPORT) && now - lastImport >= 10 && stack.getCount() < item.getDefaultMaxStackSize()) {
            lastImport = now;
            int n = move(world, plan().input(), true, ItemVariant.of(item), item.getDefaultMaxStackSize() - stack.getCount());
            if (n > 0) machine.setItem(target, new ItemStack(item, stack.getCount() + n));
        }
        return machine.canPlaceItem(target, machine.getItem(target));
    }

    BlockState replacement(int index) { return Block.byItem(plan().supply(index)).defaultBlockState(); }

    void power(ServerLevel world) {
        var energy = machine.energy();
        if (plan().power() < 0 || energy.getAmount() >= energy.getCapacity()) return;
        var link = QuantumStore.get(world).link(new QuantumStore.Key(machine.owner, plan().power()));
        if (!link.sending) link.flow.delivered(QuantumFlow.MINER,
                EnergyNetworks.move(link.power, energy, energy.getCapacity() - energy.getAmount()));
    }

    boolean exchange(ServerLevel world) {
        var plan = plan();
        if (!plan.on(MinerPlan.IMPORT | MinerPlan.EXPORT)) return false;
        int now = world.getServer().getTickCount();
        if (now - last < 10) return false;
        last = now;
        if (!plan.on(MinerPlan.EXPORT)) return false;
        for (int i = 0; i < OUTPUTS; i++) {
            int index = slot;
            slot = (slot + 1) % OUTPUTS;
            var stack = machine.getItem(index);
            if (stack.isEmpty()) continue;
            int sent = move(world, plan.output(), false, ItemVariant.of(stack), stack.getCount());
            if (sent > 0) machine.removeItem(index, sent);
            return true;
        }
        return false;
    }

    private int move(ServerLevel world, int route, boolean take, ItemVariant key, int amount) {
        UUID owner = machine.owner;
        if (route >= 16) {
            var drives = QioStorage.get(world).open(new QioStorage.Channel(owner, route - 16));
            return (int)(take ? drives.extract(key, amount) : drives.insert(key, amount));
        }
        Direction front = machine.getBlockState().getValue(HORIZONTAL_FACING);
        Direction face = take ? Direction.DOWN : front;
        var pos = take ? machine.getBlockPos().above(2) : machine.getBlockPos().above().relative(front.getOpposite(), 2);
        if (route < 0 && (!world.hasChunkAt(pos) || !authorized(world, pos) || !TransportAttachments.openEdge(world, pos, face))) return 0;
        var target = route < 0 ? ItemStorage.SIDED.find(world, pos, face)
                : QuantumStore.get(world).link(new QuantumStore.Key(owner, route)).items;
        if (target == null) return 0;
        try (var tx = Transaction.openOuter()) {
            long accepted = take ? target.extract(key, amount, tx) : target.insert(key, amount, tx);
            if (accepted <= 0) return 0;
            tx.commit();
            return (int)accepted;
        }
    }
}
