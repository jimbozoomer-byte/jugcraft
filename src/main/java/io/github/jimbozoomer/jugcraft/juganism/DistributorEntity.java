package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** One item variant per cycle. The buffer cannot be pulled by hoppers or exposed by an unsided lookup. */
public final class DistributorEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    static final Codec<List<Integer>> SETTINGS = Codec.INT.listOf(0, 48);
    static final int SLOTS = 9, IDLE = 0, ACTIVE = 1, BLOCKED = 2, FULL = 3, WAIT = 4, NO_PORT = 5, STOP = 6;
    private static final int[] INTERVAL = {40, 30, 22, 17, 13, 10, 7, 5, 4};
    final Distribution config = new Distribution();
    final SimpleContainer buffer = new SimpleContainer(SLOTS + 1) {
        @Override public void setChanged() {
            super.setChanged();
            DistributorEntity.this.setChanged();
            wake();
        }
    };
    static final int HAND = 6;
    private final int[] origin = new int[SLOTS];

    static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().canFitInsideContainerItems()
                && !stack.has(DataComponents.CONTAINER);
    }

    boolean manual(int slot) { return buffer.getItem(slot).isEmpty() || origin[slot] == HAND; }
    void markManual(int slot) { origin[slot] = HAND; }
    private final Cargo cargo = new Cargo();
    private final Inlet[] ports = new Inlet[6];
    private int turn, pendingTicks;
    private boolean powered, pulse;
    int redstone, status;

    DistributorEntity(BlockPos pos, BlockState state) {
        super(Juganism.distributorType, pos, state);
        for (var side : Direction.values()) ports[side.ordinal()] = new Inlet(side);
    }

    public static Direction side(Direction front, int face) {
        return switch (face) {
            case 0 -> front;
            case 1 -> front.getClockWise();
            case 2 -> front.getCounterClockWise();
            case 3 -> front.getOpposite();
            case 4 -> Direction.UP;
            default -> Direction.DOWN;
        };
    }

    private int relative(Direction world) {
        var front = getBlockState().getValue(HORIZONTAL_FACING);
        for (int f = 0; f < 6; f++) if (side(front, f) == world) return f;
        throw new IllegalArgumentException("Missing face");
    }

    public int ports() {
        int bits = 0;
        for (int f = 0; f < 6; f++) bits |= config.mode[f] << (2 * f);
        return bits;
    }

    Storage<ItemVariant> inlet(Direction side) {
        if (side == null || (config.mode[relative(side)] & Distribution.INPUT) == 0) return null;
        return ports[side.ordinal()];
    }

    // All six adapters share one snapshot, even when two pipes target this same block in a single transaction.
    private record Contents(List<ItemStack> stacks, int[] faces) {}
    private final class Cargo extends SnapshotParticipant<Contents> {
        void capture(TransactionContext context) { updateSnapshots(context); }
        @Override protected Contents createSnapshot() {
            // Transactional changes replace entire stacks. Prior references stay unmodified.
            return new Contents(List.copyOf(buffer.getItems()), origin.clone());
        }
        @Override protected void readSnapshot(Contents before) {
            for (int i = 0; i <= SLOTS; i++) buffer.getItems().set(i, before.stacks.get(i));
            System.arraycopy(before.faces, 0, origin, 0, SLOTS);
        }
        @Override protected void onFinalCommit() { buffer.setChanged(); }
    }

    private final class Inlet implements Storage<ItemVariant> {
        final Direction side;
        Inlet(Direction side) { this.side = side; }
        @Override public boolean supportsExtraction() { return false; }
        @Override public long extract(ItemVariant resource, long max, TransactionContext tx) { return 0; }
        @Override public Iterator<StorageView<ItemVariant>> iterator() { return Collections.emptyIterator(); }
        @Override public long insert(ItemVariant resource, long max, TransactionContext tx) {
            if (isRemoved() || level == null || max <= 0 || resource.isBlank() || inlet(side) != this
                    || !JugcraftConfig.isFeatureEnabled("machines")) return 0;
            var sample = resource.toStack();
            if (!accepts(sample)) return 0;
            int face = relative(side), moved = 0, limit = Math.min(64, sample.getMaxStackSize());
            for (int pass = 0; pass < 2 && moved < max; pass++) {
                for (int i = 0; i < SLOTS && moved < max; i++) {
                    var stack = buffer.getItem(i);
                    if (pass == 0 ? stack.isEmpty() || origin[i] != face || !resource.matches(stack) : !stack.isEmpty())
                        continue;
                    int n = (int)Math.min(max - moved, limit - stack.getCount());
                    if (n <= 0) continue;
                    cargo.capture(tx);
                    origin[i] = face;
                    buffer.getItems().set(i, sample.copyWithCount(stack.getCount() + n));
                    moved += n;
                }
            }
            return moved;
        }
    }

    int interval() {
        var speed = buffer.getItem(SLOTS);
        return INTERVAL[speed.is(Juganism.speedUpgrade) ? Math.min(8, speed.getCount()) : 0];
    }

    boolean stocked() {
        for (int i = 0; i < SLOTS; i++) if (!buffer.getItem(i).isEmpty()) return true;
        return false;
    }

    void wake() {
        if (level instanceof ServerLevel world && !isRemoved() && stocked()
                && !world.getBlockTicks().hasScheduledTick(worldPosition, Juganism.distributor))
            world.scheduleTick(worldPosition, Juganism.distributor, 1);
    }

    void configured(boolean sidesChanged) {
        setChanged();
        if (sidesChanged && level instanceof ServerLevel world) {
            ItemNetworks.invalidate(world);
            var state = getBlockState();
            world.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
            world.updateNeighborsAt(worldPosition, state.getBlock());
        }
        wake();
    }

    void signal(boolean live) {
        if (powered == live) return;
        powered = live;
        if (live && redstone == 3 && stocked()) pulse = true;
        wake();
    }

    void tick(ServerLevel world) {
        signal(world.hasNeighborSignal(worldPosition));
        if (!stocked()) {
            status = IDLE;
            pendingTicks = 0;
            pulse = false;
            return;
        }
        if (!JugcraftConfig.isFeatureEnabled("machines") || redstone == 1 && !powered
                || redstone == 2 && powered || redstone == 3 && !pulse) {
            status = STOP;
            pendingTicks = 0;
            return;
        }
        if (redstone == 3 || pendingTicks == 0 && status == STOP) pendingTicks = 1;
        int ticks = interval();
        if (pendingTicks <= 0 || pendingTicks > ticks) pendingTicks = ticks;
        if (--pendingTicks == 0) {
            pulse = false;
            status = route(world);
        }
        if (redstone != 3 && stocked()) wake();
    }

    private static final class Batch extends SingleVariantStorage<ItemVariant> {
        Batch(ItemVariant item, int count) { variant = item; amount = count; }
        @Override protected ItemVariant getBlankVariant() { return ItemVariant.blank(); }
        @Override protected long getCapacity(ItemVariant variant) { return 576; }
    }

    int route(ServerLevel world) {
        if (config.outputs() == 0) return NO_PORT;
        var kinds = new ArrayList<ItemVariant>();
        boolean full = true;
        for (int slot = 0; slot < SLOTS; slot++) {
            var current = buffer.getItem(slot);
            if (current.isEmpty() || current.getCount() < current.getMaxStackSize()) full = false;
            if (current.isEmpty()) continue;
            var key = ItemVariant.of(current);
            if (!kinds.contains(key)) kinds.add(key);
        }
        if (kinds.isEmpty()) return IDLE;
        // A blocked kind must not starve the next one. This is separate from the committed share cursors.
        var kind = kinds.get(Math.floorMod(turn++, kinds.size()));
        int[] stock = new int[HAND + 1], capacity = new int[6];
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            var stack = buffer.getItem(slot);
            if (kind.matches(stack)) {
                stock[origin[slot]] += stack.getCount();
                count += stack.getCount();
            }
        }
        var front = getBlockState().getValue(HORIZONTAL_FACING);
        for (int f = 0; f < 6; f++) {
            if (!config.output(f)) continue;
            var side = side(front, f);
            var target = worldPosition.relative(side);
            if (!world.hasChunkAt(target)) continue;
            // A genuinely empty side has no share. A full or protected inventory still gets a veto.
            if (world.getBlockState(target).getBlock() instanceof io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock
                    || net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(world, target, side.getOpposite()) != null)
                capacity[f] = count;
        }
        // Retry only when a non-waiting outlet rejects its share. Replan the whole batch with reduced
        // capacities, so retries cannot spend a pipe's per-push allowance twice or double-fill a chest.
        for (int pass = 0; pass <= 6; pass++) {
            var plan = config.plan(stock, capacity);
            if (plan.sent() == 0) break;
            if (config.waitForAll && plan.sent() != count) return WAIT;
            try (var tx = Transaction.openOuter()) {
                var source = new Batch(kind, count);
                boolean refused = false;
                for (int f = 0; f < 6; f++) {
                    int request = plan.give()[f];
                    if (request == 0) continue;
                    int moved = (int)ItemNetworks.pushSorted(world, worldPosition, side(front, f), source,
                            worldPosition, kind, config.color[f], turn, request, tx);
                    if (moved != request) {
                        if (config.waitForAll) return WAIT;
                        capacity[f] = moved;
                        refused = true;
                    }
                }
                if (refused) continue;
                if (source.amount != count - plan.sent()) throw new IllegalStateException("Distributor transfer mismatch");
                cargo.capture(tx);
                for (int i = 0; i < SLOTS; i++) {
                    var stack = buffer.getItem(i);
                    if (!kind.matches(stack)) continue;
                    int n = Math.min(plan.take()[origin[i]], stack.getCount());
                    plan.take()[origin[i]] -= n;
                    buffer.getItems().set(i, stack.copyWithCount(stack.getCount() - n));
                }
                tx.commit();
                System.arraycopy(plan.next(), 0, config.cursor, 0, config.cursor.length);
                return ACTIVE;
            }
        }
        return full ? FULL : BLOCKED;
    }

    private List<Integer> settings() {
        var list = new ArrayList<>(List.of(1, redstone, config.weighted ? 1 : 0, config.waitForAll ? 1 : 0,
                config.edited, turn));
        for (int[] values : List.of(config.mode, config.weight, config.color, config.cursor, origin))
            for (int value : values) list.add(value);
        return List.copyOf(list);
    }

    private void restore(List<Integer> data) {
        if (data.size() != 40 || data.getFirst() != 1) return;
        redstone = Math.clamp(data.get(1), 0, 3);
        config.weighted = data.get(2) == 1;
        config.waitForAll = data.get(3) == 1;
        config.edited = data.get(4) & 63;
        turn = data.get(5);
        boolean valid = true;
        int total = 0;
        for (int i = 0; i < 6; i++) {
            config.mode[i] = data.get(6 + i) & 3;
            config.weight[i] = Math.clamp(data.get(12 + i), 0, 64);
            config.color[i] = Math.clamp(data.get(18 + i), -1, 15);
            config.cursor[i] = Math.clamp(data.get(24 + i), 0, 63);
            total += config.weight[i];
            if ((config.weight[i] > 0) != config.output(i)) valid = false;
        }
        if (!valid || total != 64) config.balance();
        config.cursor[HAND] = Math.clamp(data.get(30), 0, 63);
        for (int i = 0; i < SLOTS; i++) origin[i] = Math.clamp(data.get(31 + i), 0, HAND);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, buffer.getItems());
        out.store("distribution", SETTINGS, settings());
        out.putBoolean("pulse", pulse);
        out.putBoolean("powered", powered);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int mask = in.getIntOr("display_ports", -1);
        if (mask >= 0) {
            for (int i = 0; i < 6; i++) config.mode[i] = mask >> (i * 2) & 3;
            return;
        }
        buffer.getItems().clear();
        ContainerHelper.loadAllItems(in, buffer.getItems());
        in.read("distribution", SETTINGS).ifPresent(this::restore);
        pulse = in.getBooleanOr("pulse", false);
        powered = in.getBooleanOr("powered", false);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.distribution, settings());
        if (!buffer.isEmpty()) builder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(buffer.getItems()));
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        restore(components.getOrDefault(Juganism.distribution, List.of()));
        components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(buffer.getItems());
        configured(true);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putInt("display_ports", ports());
        return tag;
    }
    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DistributorMenu(id, inventory, worldPosition, this);
    }
}
