package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One component-sensitive item key and an independent count, even for a full Ultimate Bin. */
public final class BinEntity extends BlockEntity {
    public record Contents(ItemVariant item, int count, boolean locked) {
        public Contents(ItemVariant item, int count) { this(item, count, false); }

        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemVariant.CODEC.fieldOf("item").forGetter(Contents::item),
                Codec.intRange(0, 262_144).fieldOf("count").forGetter(Contents::count),
                Codec.BOOL.optionalFieldOf("locked", false).forGetter(Contents::locked)
        ).apply(i, Contents::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Contents> STREAM = StreamCodec.composite(
                ItemVariant.PACKET_CODEC, Contents::item, ByteBufCodecs.VAR_INT, Contents::count,
                ByteBufCodecs.BOOL, Contents::locked, Contents::new);
    }

    static boolean accepts(ItemStack sample) {
        return sample.isStackable() && sample.getItem().canFitInsideContainerItems()
                && !sample.has(DataComponents.CONTAINER) && !sample.has(Juganism.binContents);
    }

    private final BinBlock bin;
    // A lock is a filter, never a stored unit. Fabric clears the storage variant
    // on the last extraction, including inside a transaction that might roll back.
    private ItemVariant filter = ItemVariant.blank();
    private boolean pendingDisplay;
    private int lastSignal;
    final SingleVariantStorage<ItemVariant> inventory = new SingleVariantStorage<>() {
        @Override protected ItemVariant getBlankVariant() { return ItemVariant.blank(); }
        @Override protected long getCapacity(ItemVariant variant) { return bin.capacity; }
        @Override protected boolean canInsert(ItemVariant variant) {
            // Bulk goods only. Prevent nesting portable inventories or treating different components as identical.
            if (isRemoved() || !JugcraftConfig.isFeatureEnabled("machines")) return false;
            if (locked() && !filter.equals(variant)) return false;
            if (amount > 0) return this.variant.equals(variant);
            return accepts(variant.toStack());
        }
        @Override protected boolean canExtract(ItemVariant variant) {
            return !isRemoved() && JugcraftConfig.isFeatureEnabled("machines");
        }
        @Override protected void onFinalCommit() { changed(); }
    };

    BinEntity(BlockPos pos, BlockState state) {
        super(Juganism.binType, pos, state);
        bin = (BinBlock) state.getBlock();
    }

    public int count() { return (int) inventory.amount; }
    public ItemStack sample() { return inventory.variant.toStack(); }
    public boolean locked() { return !filter.isBlank(); }
    public ItemStack label() { return locked() ? filter.toStack() : sample(); }

    String toggleLock() {
        if (locked()) {
            filter = ItemVariant.blank();
            changed();
            return "Bin unlocked";
        }
        if (count() == 0) return "Put an item in the bin before locking it.";
        filter = inventory.variant;
        changed();
        return "Locked to " + label().getHoverName().getString();
    }

    int signal() { return count() == 0 ? 0 : 1 + 14 * count() / bin.capacity; }

    int store(ItemStack stack) {
        try (var tx = Transaction.openOuter()) {
            int moved = (int) inventory.insert(ItemVariant.of(stack), stack.getCount(), tx);
            if (moved > 0) {
                stack.shrink(moved);
                tx.commit();
            }
            return moved;
        }
    }

    ItemStack take() {
        if (count() == 0) return ItemStack.EMPTY;
        ItemStack stack = sample();
        try (var tx = Transaction.openOuter()) {
            int taken = (int) inventory.extract(inventory.variant, stack.getMaxStackSize(), tx);
            if (taken == 0) return ItemStack.EMPTY;
            tx.commit();
            return stack.copyWithCount(taken);
        }
    }

    void changed() {
        if (!(level instanceof ServerLevel server) || isRemoved()) return;
        server.blockEntityChanged(worldPosition);
        if (signal() != lastSignal) {
            lastSignal = signal();
            server.updateNeighbourForOutputSignal(worldPosition, bin);
        }
        if (!pendingDisplay) {
            pendingDisplay = true;
            server.scheduleTick(worldPosition, bin, 4);
        }
    }

    void update(ServerLevel server, BlockState state) {
        if (state.getValue(LIT) && count() > 0 && JugcraftConfig.isFeatureEnabled("machines")) {
            ItemNetworks.push(server, worldPosition, Direction.DOWN, inventory,
                    sample().getMaxStackSize(), Set.of(worldPosition));
            if (count() > 0) server.scheduleTick(worldPosition, bin, 10);
        }
        if (pendingDisplay) {
            pendingDisplay = false;
            server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private Contents contents() {
        return new Contents(locked() ? filter : inventory.variant, count(), locked());
    }

    private void restore(Contents contents) {
        var key = contents == null ? ItemVariant.blank() : contents.item();
        filter = contents != null && contents.locked() ? key : ItemVariant.blank();
        inventory.amount = key.isBlank() ? 0 : Math.clamp(contents.count(), 0, bin.capacity);
        inventory.variant = count() == 0 ? ItemVariant.blank() : key;
        lastSignal = signal();
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (count() > 0 || locked()) output.store("goods", Contents.CODEC, contents());
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        restore(input.read("goods", Contents.CODEC).orElse(null));
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (count() > 0 || locked()) components.set(Juganism.binContents, contents());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        restore(components.get(Juganism.binContents));
        changed();
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
