package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Supplies are ordinary, unmodified blocks. Each site is checked again immediately before the edit. */
public final class ConstructorEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    static final int ENERGY = 4_000_000, COST = 5_000, MAX_STOCK = 32;
    static final Codec<Map<String, List<Integer>>> SETTINGS =
            Codec.unboundedMap(Codec.string(1, 128), Codec.INT.listOf(0, 16));
    public enum Status {
        IDLE("Ready"), NEED("Items missing"), CHECK("Checking site"), BUILD("Building"), FINAL("Final check"),
        MASTER("Placing master"), DONE("Done"), VERIFY("Verifying"), PAUSED("Paused"), POWER("Need power"),
        CHUNK("Area unloaded"), DENIED("Protected area"), BLOCKED("In the way"), OCCUPIED("Stand clear"),
        DISABLED("Unavailable"), INSPECT("Check removal"), REMOVE("Removing"), CHANGED("Site changed"),
        STORED("Drain contents"), LEFTOVERS("Empty supply");
        public final String label;
        Status(String label) { this.label = label; }
    }
    final SimpleContainer gear = new SimpleContainer(4) {
        @Override public void setChanged() {
            super.setChanged();
            ConstructorEntity.this.changed();
        }
    };
    final SimpleEnergyStorage energy = new SimpleEnergyStorage(ENERGY, 200_000, 0, this::changed);
    final Map<Item,Integer> stock = new LinkedHashMap<>();
    final Map<Item,Integer> present = new HashMap<>();
    private final Map<Item,Integer> observed = new HashMap<>();
    final List<Item> lines = new ArrayList<>();
    private final Cargo cargo = new Cargo();
    private @Nullable UUID owner;
    private WeakReference<ServerPlayer> operator = new WeakReference<>(null);
    private Status op = Status.IDLE;
    Status status = Status.IDLE;
    ConstructorPlan plan;
    int cursor, fitted, blocked;
    private int observedCount, lastSignal, lastLayer = -1, layer = -1;
    private boolean processing, played;
    private @Nullable BlockPos problem;

    ConstructorEntity(BlockPos pos, BlockState state) {
        super(Juganism.constructorType, pos, state);
        plan = new ConstructorPlan(Config.initial(Kind.TANK), state.getValue(HORIZONTAL_FACING));
        updateLines();
    }

    public ConstructorPlan plan() { return plan; }
    public int layer() { return layer; }
    boolean busy() { return op != Status.IDLE; }
    int signal() { return status == Status.DONE ? 15 : Math.min(14, fitted * 15 / plan.blocks); }
    int cost() { return WorkshopUpgrades.rates(ItemStack.EMPTY, gear.getItem(2)).usage(COST); }
    int rate() {
        int speed = gear.getItem(1).is(Juganism.speedUpgrade) ? Math.min(8, gear.getItem(1).getCount()) : 0;
        return switch (speed) {
            case 0 -> 4; case 1 -> 6; case 2 -> 8; case 3 -> 11; case 4 -> 16;
            case 5 -> 23; case 6 -> 32; case 7 -> 45; default -> 64;
        };
    }
    int required(Item item) { return plan.bill.getOrDefault(item, 0); }
    int count(Item item) { return stock.getOrDefault(item, 0); }
    int built(Item item) { return present.getOrDefault(item, 0); }
    int room(Item item) { return Math.max(0, required(item) - built(item) - count(item)); }
    int missing() {
        int sum = 0;
        for (var item : plan.bill.keySet()) sum += room(item);
        return sum;
    }
    @Nullable BlockPos problem() { return problem; }

    private void updateLines() {
        lines.clear();
        lines.addAll(plan.bill.keySet());
        for (var item : stock.keySet()) if (required(item) == 0 && count(item) > 0) lines.add(item);
    }

    boolean replan(Config config) {
        if (busy()) return false;
        var next = new ConstructorPlan(config, getBlockState().getValue(HORIZONTAL_FACING));
        if (next.bill.size() + stock.keySet().stream().filter(i -> count(i) > 0 && !next.bill.containsKey(i)).count()
                > MAX_STOCK) { status = Status.LEFTOVERS; return false; }
        plan = next;
        present.clear();
        observed.clear();
        fitted = cursor = blocked = 0;
        problem = null;
        status = Status.IDLE;
        updateLines();
        publish();
        changed();
        return true;
    }

    boolean assign(ServerPlayer player) {
        if (owner == null && level == player.level() && Juganism.canModify(player, level, worldPosition,
                Direction.UP, ItemStack.EMPTY)) {
            owner = player.getUUID();
            setChanged();
        }
        return permits(player);
    }
    boolean permits(ServerPlayer player) {
        return !isRemoved() && level == player.level() && player.getUUID().equals(owner) && player.isAlive()
                && !player.isSpectator() && ClaimTransfers.allowed(level, worldPosition, worldPosition.above())
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)
                && Juganism.canModify(player, level, worldPosition.above(), Direction.UP, ItemStack.EMPTY);
    }

    private final class Cargo extends SnapshotParticipant<Map<Item,Integer>> {
        void remember(TransactionContext tx) { updateSnapshots(tx); }
        @Override protected Map<Item,Integer> createSnapshot() { return new LinkedHashMap<>(stock); }
        @Override protected void readSnapshot(Map<Item,Integer> before) { stock.clear(); stock.putAll(before); }
        @Override protected void onFinalCommit() { changed(); }
    }

    boolean accepts(@Nullable Direction side) {
        return side != null && side.getAxis() == getBlockState().getValue(HORIZONTAL_FACING).getClockWise().getAxis();
    }
    Storage<ItemVariant> inlet(Direction side) {
        return new Storage<>() {
            @Override public boolean supportsExtraction() { return false; }
            @Override public long extract(ItemVariant resource, long amount, TransactionContext tx) { return 0; }
            @Override public Iterator<StorageView<ItemVariant>> iterator() { return Collections.emptyIterator(); }
            @Override public long insert(ItemVariant resource, long max, TransactionContext tx) {
                if (max <= 0 || isRemoved() || !accepts(side) || !plan.config.enabled() || resource.isBlank()
                        || !(level instanceof ServerLevel world) || !ClaimTransfers.allowed(world, worldPosition, worldPosition))
                    return 0;
                var stack = resource.toStack();
                if (!stack.getComponentsPatch().isEmpty()) return 0;
                var item = stack.getItem();
                int amount = (int)Math.min(max, room(item));
                if (amount > 0) {
                    cargo.remember(tx);
                    stock.merge(item, amount, Integer::sum);
                }
                return amount;
            }
        };
    }

    int deposit(ItemStack stack, boolean single) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty() || !plan.config.enabled()) return 0;
        var item = stack.getItem();
        int n = Math.min(room(item), single ? 1 : stack.getCount());
        if (n > 0) {
            stock.merge(item, n, Integer::sum);
            stack.shrink(n);
            changed();
        }
        return n;
    }

    void take(Item item, int count) {
        if (count < 1 || count > count(item)) return;
        if (count == count(item)) stock.remove(item);
        else stock.merge(item, -count, Integer::sum);
        updateLines();
        changed();
    }

    boolean start(ServerPlayer actor, Status mode) {
        if (busy() || !permits(actor) || mode != Status.CHECK && mode != Status.VERIFY && mode != Status.INSPECT)
            return false;
        if (!plan.config.enabled()) { status = Status.DISABLED; return false; }
        if (mode == Status.INSPECT && status != Status.DONE) return false;
        if (mode == Status.CHECK && missing() > 0 && status != Status.PAUSED && status != Status.DONE) {
            status = Status.NEED;
            return false;
        }
        operator = new WeakReference<>(actor);
        blocked = observedCount = cursor = 0;
        problem = null;
        observed.clear();
        op = status = mode;
        wake(1);
        return true;
    }

    void pause() {
        if (busy()) finish(Status.PAUSED);
        wake(1);
    }

    private void finish(Status result) {
        op = Status.IDLE;
        status = result;
        operator.clear();
        setChanged();
    }

    private void changed() { setChanged(); wake(1); }
    private void wake(int delay) {
        if (!processing && level instanceof ServerLevel world && !isRemoved()
                && !world.getBlockTicks().hasScheduledTick(worldPosition, Juganism.constructor))
            world.scheduleTick(worldPosition, Juganism.constructor, delay);
    }

    private void publish() {
        if (!(level instanceof ServerLevel server)) return;
        int next = signal();
        if (next != lastSignal) {
            lastSignal = next;
            server.updateNeighbourForOutputSignal(worldPosition, Juganism.constructor);
        }
        var state = getBlockState();
        if (state.getValue(LIT) != busy()) {
            server.setBlock(worldPosition, state.setValue(LIT, busy()), Block.UPDATE_CLIENTS);
            state = getBlockState();
        }
        server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    void tick(ServerLevel world) {
        if (isRemoved() || processing) return;
        processing = true;
        played = false;
        int previous = signal();
        try {
            var battery = gear.getItem(0);
            if (JugcraftConfig.isFeatureEnabled("machines") && battery.getItem() instanceof EnergyItems.Reservoir) {
                long amount = Math.min(Chargeable.energy(battery), ENERGY - energy.getAmount());
                if (amount > 0 && Chargeable.drain(battery, amount)) {
                    energy.setAmount(energy.getAmount() + amount);
                    setChanged();
                }
            }
            if (busy()) {
                var player = operator.get();
                if (player == null || player.hasDisconnected() || !permits(player)
                        || !world.getBlockState(worldPosition.above()).is(Juganism.constructor)) finish(Status.DENIED);
                else if (!plan.config.enabled()) finish(Status.DISABLED);
                else if (getBlockState().getValue(HORIZONTAL_FACING) != plan.facing) finish(Status.PAUSED);
                else {
                    if (status == Status.CHUNK || status == Status.OCCUPIED) problem = null;
                    status = op;
                    for (int n = rate(); n > 0 && busy(); n--) if (!step(world, player)) break;
                }
            }
            if (!busy()) layer = -1;
            if (previous != signal() || lastSignal != signal() || lastLayer != layer || getBlockState().getValue(LIT) != busy()) {
                lastLayer = layer;
                publish();
            }
        } finally {
            processing = false;
        }
        if (busy()) wake(status == Status.CHUNK || status == Status.NEED || status == Status.OCCUPIED
                || status == Status.POWER ? 20 : 1);
    }

    private boolean editAllowed(ServerLevel world, ServerPlayer actor, BlockPos pos) {
        if (!world.isInWorldBounds(pos) || !world.getWorldBorder().isWithinBounds(pos)) {
            finish(Status.DENIED);
            return false;
        }
        if (world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            if (op == Status.INSPECT || op == Status.REMOVE) finish(Status.CHANGED);
            else status = Status.CHUNK;
            return false;
        }
        if (!ClaimTransfers.allowed(world, worldPosition, pos)
                || !Juganism.canModify(actor, world, pos, Direction.UP, ItemStack.EMPTY)) {
            finish(Status.DENIED);
            return false;
        }
        return true;
    }

    public static boolean unobstructed(Site site, BlockState found) {
        return found.isAir() || !site.state().isAir() && found.canBeReplaced()
                && found.getFluidState().isEmpty() && !found.hasBlockEntity();
    }

    private boolean step(ServerLevel world, ServerPlayer actor) {
        int last = plan.sites.size() - 1;
        int i = op == Status.REMOVE ? last - cursor : cursor;
        Site site = plan.sites.get(i);
        var pos = worldPosition.offset(site.offset());
        layer = site.offset().getY();
        if (!editAllowed(world, actor, pos)) { problem = pos; return false; }
        var found = world.getBlockState(pos);
        boolean matches = site.matches(found);
        if (op == Status.CHECK || op == Status.VERIFY) {
            if (matches) {
                site.count(observed, 1);
                if (!site.state().isAir()) observedCount++;
            } else if (!unobstructed(site, found)) {
                if (blocked++ == 0) problem = pos;
            }
            if (++cursor > last) {
                present.clear();
                present.putAll(observed);
                fitted = observedCount;
                if (blocked > 0) finish(Status.BLOCKED);
                else if (fitted == plan.blocks) finish(Status.DONE);
                else if (op == Status.VERIFY) finish(missing() > 0 ? Status.NEED : Status.IDLE);
                else {
                    op = Status.BUILD;
                    cursor = 0;
                }
            }
            return true;
        }
        if (op == Status.INSPECT || op == Status.REMOVE) {
            if (!matches) { problem = pos; finish(Status.CHANGED); return false; }
            var entity = world.getBlockEntity(pos);
            if (entity != null && !entity.collectComponents().isEmpty()) {
                problem = pos;
                finish(Status.STORED);
                return false;
            }
            if (op == Status.REMOVE && !found.isAir()) {
                if (!world.removeBlock(pos, false)) { finish(Status.CHANGED); return false; }
                site.count(stock, 1);
                site.count(present, -1);
                fitted--;
                setChanged();
            }
            if (++cursor > last) {
                if (op == Status.REMOVE) finish(Status.IDLE);
                else { op = Status.REMOVE; cursor = 0; }
            }
            return true;
        }
        if (op == Status.FINAL) {
            if (!matches) { problem = pos; finish(Status.CHANGED); return false; }
            if (++cursor == last) op = Status.MASTER;
            return true;
        }
        if (!matches) {
            if (!unobstructed(site, found)) {
                problem = pos;
                blocked = 1;
                finish(Status.BLOCKED);
                return false;
            }
            Item item = site.state().getBlock().asItem();
            if (count(item) < 1 || count(Juganism.turbineBlade) < site.blades()) {
                status = Status.NEED;
                return false;
            }
            int price = cost();
            if (energy.getAmount() < price) { status = Status.POWER; return false; }
            if (!world.isUnobstructed(site.state(), pos, CollisionContext.empty())) {
                status = Status.OCCUPIED;
                problem = pos;
                return false;
            }
            if (!world.setBlockAndUpdate(pos, site.state())) { problem = pos; finish(Status.CHANGED); return false; }
            if (plan.config.kind() == Kind.REFINERY && world.getBlockEntity(pos) instanceof RefineryEntity controller)
                controller.initialize(actor, plan.config.tier() + 1);
            site.count(stock, -1);
            site.count(present, 1);
            fitted++;
            energy.setAmount(energy.getAmount() - price);
            setChanged();
            if ((world.getGameTime() & 3) == 0 && !played) {
                var sound = site.state().getSoundType();
                float volume = .4f - .1f * Math.min(4, gear.getItem(3).getCount());
                if (volume > 0) world.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, volume, 1);
                played = true;
            }
        }
        if (op == Status.MASTER) {
            present.clear();
            present.putAll(plan.bill);
            fitted = plan.blocks;
            finish(Status.DONE);
        } else if (++cursor == last) {
            op = Status.FINAL;
            cursor = 0;
        }
        return true;
    }

    private Map<String, List<Integer>> settings() {
        var data = new TreeMap<String, List<Integer>>();
        data.put("config", plan.config.pack());
        data.put("progress", List.of(fitted, busy() || status == Status.PAUSED ? 1 : 0));
        for (var item : lines) if (count(item) > 0 || built(item) > 0)
            data.put(BuiltInRegistries.ITEM.getKey(item).toString(), List.of(count(item), built(item)));
        return Map.copyOf(data);
    }

    private static boolean material(Item item) {
        var block = Block.byItem(item);
        return item == Juganism.turbineBlade || block instanceof InductionBlock || block instanceof DynamicTankBlock
                || block instanceof EvaporationBlock || block instanceof SteamBlock || block instanceof SpsBlock
                || block instanceof FissionBlock || block instanceof FusionBlock || block instanceof ReactorLogic;
    }

    private void restore(Map<String, List<Integer>> data) {
        plan = new ConstructorPlan(Config.read(data.getOrDefault("config", List.of())),
                getBlockState().getValue(HORIZONTAL_FACING));
        stock.clear();
        present.clear();
        for (var entry : data.entrySet()) {
            if (entry.getValue().size() != 2 || !entry.getKey().startsWith("jugcraft:")) continue;
            var id = Identifier.tryParse(entry.getKey());
            if (id == null) continue;
            var item = BuiltInRegistries.ITEM.getValue(id);
            if (item == null || !material(item)) continue;
            int stored = Math.clamp(entry.getValue().getFirst(), 0, 16384);
            if (stored != 0 && stock.size() < MAX_STOCK) stock.put(item, stored);
            if (required(item) > 0) present.put(item, Math.clamp(entry.getValue().getLast(), 0, required(item)));
        }
        updateLines();
        var progress = data.getOrDefault("progress", List.of());
        fitted = progress.isEmpty() ? 0 : Math.clamp(progress.getFirst(), 0, plan.blocks);
        status = fitted > 0 || progress.size() == 2 && progress.getLast() == 1 ? Status.PAUSED : Status.IDLE;
        op = Status.IDLE;
        // A packed or reloaded plan can be on a different site. Always survey again before resuming.
        cursor = 0;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        ContainerHelper.saveAllItems(out, gear.getItems());
        out.putLong("je", energy.getAmount());
        out.store("constructor", SETTINGS, settings());
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        var hologram = in.read("hologram", Codec.INT.listOf(9, 9));
        if (hologram.isPresent()) {
            var config = Config.read(hologram.get());
            if (!plan.config.equals(config) || plan.facing != getBlockState().getValue(HORIZONTAL_FACING))
                plan = new ConstructorPlan(config, getBlockState().getValue(HORIZONTAL_FACING));
            layer = in.getIntOr("layer", -1);
            return;
        }
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        ContainerHelper.loadAllItems(in, gear.getItems());
        energy.setAmount(in.getLongOr("je", 0));
        restore(in.read("constructor", SETTINGS).orElse(Map.of()));
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.constructionPlan, settings());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        if (!gear.isEmpty()) builder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(gear.getItems()));
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        restore(components.getOrDefault(Juganism.constructionPlan, Map.of()));
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(gear.getItems());
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putIntArray("hologram", plan.config.pack().stream().mapToInt(Integer::intValue).toArray());
        tag.putInt("layer", busy() ? layer : -1);
        return tag;
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer actor) { return worldPosition; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return player instanceof ServerPlayer actor && permits(actor) ? new ConstructorMenu(id, inventory, worldPosition, this) : null;
    }
}
