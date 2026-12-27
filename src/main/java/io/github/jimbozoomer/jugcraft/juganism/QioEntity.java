package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Signal;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

/** Physical drive bays are private. Only the buses touch a neighboring inventory. */
public final class QioEntity extends BlockEntity implements ExtendedMenuProvider<Integer> {
    public static final int BAYS = 12;
    final Kind kind;
    private final NonNullList<ItemStack> disks;
    private QioStorage.Channel channel;
    private ItemVariant filter = ItemVariant.blank();
    private long threshold = 1;
    private boolean inverted, emitting, running, roundRobin;
    private int turn;
    private long bayLights;

    public long bayLights() { return bayLights; }

    QioEntity(BlockPos pos, BlockState state) {
        super(Juganism.qioType, pos, state);
        kind = ((QioBlock)state.getBlock()).kind;
        disks = NonNullList.withSize(kind == Kind.ARRAY ? BAYS : 0, ItemStack.EMPTY);
    }

    QioStorage.Channel channel() { return channel; }
    ItemStack bay(int index) { return disks.get(index); }
    int firstOccupied() {
        int bay = 0;
        while (bay < BAYS && disks.get(bay).isEmpty()) bay++;
        return bay;
    }
    ItemVariant filter() { return filter; }
    long threshold() { return threshold; }
    boolean inverted() { return inverted; }
    boolean emitting() { return emitting; }
    boolean running() { return running; }
    boolean roundRobin() { return roundRobin; }

    void toggleRoundRobin() {
        if (kind != Kind.EXPORT) return;
        roundRobin = !roundRobin;
        turn = 0;
        setChanged();
    }

    boolean available() {
        return channel != null && !isRemoved() && level instanceof ServerLevel world && world.hasChunkAt(worldPosition)
                && JugcraftConfig.isFeatureEnabled("machines") && LandRegistry.mayBuildFor(channel.owner(), world, worldPosition)
                && !TownProtection.shieldsBlock(world, worldPosition);
    }

    boolean assign(ServerPlayer player) {
        if (!Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
        if (channel == null) {
            channel = new QioStorage.Channel(player.getUUID(), 0);
            join((ServerLevel)level);
            setChanged();
        }
        return player.getUUID().equals(channel.owner());
    }

    boolean allows(Player player) {
        return channel != null && channel.owner().equals(player.getUUID()) && !isRemoved()
                && player.level() == level && Container.stillValidBlockEntity(this, player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }

    void join(ServerLevel world) {
        if (kind == Kind.ARRAY && channel != null) QioStorage.get(world).connect(this);
    }

    void leave(ServerLevel world) {
        if (kind == Kind.ARRAY && channel != null) QioStorage.get(world).disconnect(this);
    }

    void tune(int delta) {
        ServerLevel world = (ServerLevel)level;
        leave(world);
        channel = new QioStorage.Channel(channel.owner(), Math.floorMod(channel.number() + delta, 16));
        join(world);
        running = false;
        turn = 0;
        setChanged();
    }

    boolean install(int i, ItemStack stack) {
        if (kind != Kind.ARRAY || !bay(i).isEmpty() || !available()) return false;
        if (!QioStorage.get((ServerLevel)level).mount(stack, channel.owner())) return false;
        disks.set(i, stack.split(1));
        setChanged();
        return true;
    }

    ItemStack eject(int i) {
        ItemStack removed = disks.set(i, ItemStack.EMPTY);
        if (!removed.isEmpty()) {
            QioStorage.get((ServerLevel)level).unmount(removed, channel.owner());
            setChanged();
        }
        return removed;
    }

    void copyFilter(ItemStack sample) {
        filter = ItemVariant.of(sample);
        running = false;
        turn = 0;
        setChanged();
    }
    void threshold(long target) {
        threshold = Math.clamp(target, 1L, 16_000_000_000L);
        setChanged();
    }
    void toggle() {
        if (kind == Kind.SENSOR) inverted = !inverted;
        else if (kind == Kind.IMPORT || kind == Kind.EXPORT) running = !running;
        setChanged();
    }

    boolean update(ServerLevel world) {
        emitting = false;
        if (kind == Kind.ARRAY) return refreshLights(world);
        if (!available()) return false;
        var store = QioStorage.get(world);
        boolean bus = kind == Kind.IMPORT || kind == Kind.EXPORT;
        if (kind == Kind.DASHBOARD || bus && (!running || kind == Kind.EXPORT && filter.isBlank()))
            return store.online(channel);
        var view = store.open(channel);
        if (view.size() == 0) return false;
        if (kind == Kind.SENSOR) {
            long amount = filter.isBlank() ? view.used() : view.amount(filter);
            emitting = (amount >= threshold) != inverted;
        } else if (bus && Signal.read(world, worldPosition) == Signal.LOW) {
            transfer(world, view);
        }
        return true;
    }

    // 0 is an open bay, 1 offline, 2 empty, 3 partial, 4 full. Three bits per bay.
    private boolean refreshLights(ServerLevel world) {
        long packed = 0;
        boolean active = false;
        int start = firstOccupied();
        var store = start < BAYS && available() ? QioStorage.get(world) : null;
        for (int i = start; i < BAYS; i++) {
            if (bay(i).isEmpty()) continue;
            var drive = store == null ? null : store.read(bay(i), channel.owner());
            int status = drive == null ? 1 : drive.used() == 0 ? 2 : drive.used() < drive.capacity() ? 3 : 4;
            active |= drive != null;
            packed |= (long)status << (3 * i);
        }
        if (packed != bayLights) {
            bayLights = packed;
            world.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return active;
    }

    // Never broadcast inventory contents, serials, samples, or owner IDs with the chunk.
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        if (kind == Kind.ARRAY) tag.putLong("bay_lights", bayLights);
        return tag;
    }

    private void transfer(ServerLevel world, QioStorage.View view) {
        // Do not open a neighboring inventory if there is nowhere to put the
        // import or no matching export. Type-limited disks may still stack.
        if (kind == Kind.IMPORT && view.full()) return;
        if (kind == Kind.EXPORT && !view.contains(filter)) return;
        Direction face = getBlockState().getValue(FACING);
        BlockPos neighbor = worldPosition.relative(face.getOpposite());
        if (!ClaimTransfers.allowed(world, worldPosition, neighbor)
                || !LandRegistry.mayBuildFor(channel.owner(), world, neighbor)
                || TownProtection.shieldsBlock(world, neighbor)
                || !TransportAttachments.openEdge(world, neighbor, face)) return;
        if (kind == Kind.EXPORT && world.getBlockState(neighbor).getBlock() instanceof ItemPipeBlock) {
            exportToPipe(world, face.getOpposite(), view);
            return;
        }
        var inventory = ItemStorage.SIDED.find(world, neighbor, face);
        if (inventory == null) return;
        if (kind == Kind.IMPORT) {
            if (!inventory.supportsExtraction()) return;
            int checked = 0;
            for (var slot : inventory.nonEmptyViews()) {
                if (++checked > 256) break;
                var key = slot.getResource();
                if (!filter.isBlank() && !filter.equals(key)) continue;
                long limit = view.space(key, 64);
                if (limit <= 0) continue;
                try (var tx = Transaction.openOuter()) {
                    long moved = slot.extract(key, limit, tx);
                    if (moved <= 0) continue;
                    if (view.insert(key, moved) != moved) throw new IllegalStateException("QIO capacity changed during transfer");
                    tx.commit();
                    return;
                }
            }
        } else if (!filter.isBlank() && inventory.supportsInsertion()) {
            long limit = Math.min(64, view.amount(filter));
            if (limit <= 0) return;
            try (var tx = Transaction.openOuter()) {
                long moved = inventory.insert(filter, limit, tx);
                if (moved > 0) {
                    if (view.extract(filter, moved) != moved) throw new IllegalStateException("QIO count changed during transfer");
                    tx.commit();
                }
            }
        }
    }

    // A pulse offers one exact variant through a temporary transactional source.
    // A pipe can neither pull from the private ledger nor browse the other keys.
    private static final class Offer extends SingleVariantStorage<ItemVariant> {
        Offer(ItemVariant item, long count) { variant = item; amount = count; }
        @Override protected ItemVariant getBlankVariant() { return ItemVariant.blank(); }
        @Override protected long getCapacity(ItemVariant variant) { return 64; }
    }

    private void exportToPipe(ServerLevel world, Direction side, QioStorage.View view) {
        var frequency = channel;
        var item = filter;
        long limit = Math.min(64, view.amount(item));
        if (limit == 0) return;
        var offer = new Offer(item, limit);
        try (var tx = Transaction.openOuter()) {
            long moved = ItemNetworks.pushSorted(world, worldPosition, side, offer, worldPosition, item,
                    -1, roundRobin ? turn : 0, limit, tx, pos ->
                            LandRegistry.mayBuildFor(frequency.owner(), world, pos) && !TownProtection.shieldsBlock(world, pos));
            if (moved <= 0 || moved > limit || offer.amount != limit - moved) return;
            // A target may invoke other code during insertion. Abort every leg if
            // the bus, mounted drives, permissions or stock changed in the meantime.
            if (!running || !item.equals(filter) || !frequency.equals(channel) || !available()) return;
            var current = QioStorage.get(world).open(frequency);
            if (!current.same(view) || current.amount(item) < moved) return;
            current.extract(item, moved);
            tx.commit();
        }
        if (roundRobin) {
            turn = turn == Integer.MAX_VALUE ? 0 : turn + 1;
            setChanged();
        }
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public Integer getScreenOpeningData(ServerPlayer player) { return kind.ordinal(); }
    @Override public AbstractContainerMenu createMenu(int sync, Inventory inventory, Player player) {
        return allows(player) ? new QioMenu(sync, inventory, kind, this) : null;
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel world && kind == Kind.ARRAY) {
            leave(world);
            for (int i = 0; i < BAYS; i++) {
                if (bay(i).isEmpty()) continue;
                var drop = channel == null ? disks.set(i, ItemStack.EMPTY) : eject(i);
                Containers.dropItemStack(world, pos.getX(), pos.getY(), pos.getZ(), drop);
            }
        }
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (channel != null) {
            out.store("owner", UUIDUtil.CODEC, channel.owner());
            out.putInt("frequency", channel.number());
        }
        if (kind == Kind.ARRAY) ContainerHelper.saveAllItems(out, disks);
        if (!filter.isBlank()) out.store("sample", ItemVariant.CODEC, filter);
        if (threshold != 1) out.putLong("threshold", threshold);
        if (inverted) out.putBoolean("inverted", true);
        if (running) out.putBoolean("running", true);
        if (roundRobin) {
            out.putBoolean("round_robin", true);
            out.putInt("turn", turn);
        }
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        bayLights = in.getLongOr("bay_lights", 0L);
        if (level != null && level.isClientSide()) return;
        if (level instanceof ServerLevel world) leave(world);
        channel = in.read("owner", UUIDUtil.CODEC)
                .map(owner -> new QioStorage.Channel(owner, Math.clamp(in.getIntOr("frequency", 0), 0, 15))).orElse(null);
        if (kind == Kind.ARRAY) {
            disks.clear();
            ContainerHelper.loadAllItems(in, disks);
        }
        filter = in.read("sample", ItemVariant.CODEC).orElse(ItemVariant.blank());
        threshold = Math.clamp(in.getLongOr("threshold", 1), 1L, 16_000_000_000L);
        inverted = in.getBooleanOr("inverted", false);
        running = in.getBooleanOr("running", false);
        roundRobin = kind == Kind.EXPORT && in.getBooleanOr("round_robin", false);
        turn = roundRobin ? Math.max(0, in.getIntOr("turn", 0)) : 0;
        if (level instanceof ServerLevel world) join(world);
    }
}
