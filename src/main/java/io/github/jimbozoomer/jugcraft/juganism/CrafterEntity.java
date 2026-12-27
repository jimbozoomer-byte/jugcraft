package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** The queue never holds real items. Recheck the private drive array before each atomic exchange. */
public final class CrafterEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    static final int LIMIT = 24, ENERGY = 10_000_000;
    public enum Status {
        QUEUED, INDEXING, PLANNING, CRAFTING, POWER, SIGNAL, OFFLINE, FULL, MISSING, CHANGED,
        DENIED, INVALID, COMPLEX, DONE, CANCELLED;

        public boolean finished() { return this == DONE || this == CANCELLED || this == INVALID || this == COMPLEX; }
    }

    record Order(int id, Item item, int count, int paid, Status status) {
        private static final Codec<Status> STATUS = Codec.STRING.comapFlatMap(name -> {
            for (var value : Status.values()) if (value.name().equals(name))
                return com.mojang.serialization.DataResult.success(value);
            return com.mojang.serialization.DataResult.error(() -> "Unknown order status " + name);
        }, Status::name);
        static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("id").forGetter(Order::id),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Order::item),
                Codec.intRange(1, CrafterPlanner.MAX_AMOUNT).fieldOf("amount").forGetter(Order::count),
                Codec.intRange(0, 100_663_316).fieldOf("paid").forGetter(Order::paid),
                STATUS.fieldOf("status").forGetter(Order::status)
        ).apply(i, Order::new));
        Order at(int progress, Status next) { return new Order(id, item, count, progress, next); }
    }

    final List<Order> queue = new ArrayList<>();
    final SimpleContainer equipment = new SimpleContainer(2) {
        @Override public void setChanged() {
            super.setChanged();
            CrafterEntity.this.changed();
        }
    };
    final SimpleEnergyStorage energy = new SimpleEnergyStorage(ENERGY * 10L, ENERGY, 0,
            this::changed, this::ceiling);
    private @Nullable UUID owner;
    int frequency = -1;
    private int nextId;
    private CrafterCatalog catalog;
    private CrafterPlanner search;
    private QioStorage.View missingView;
    CrafterPlanner.Plan work;
    List<CrafterPlanner.Shortage> missing = List.of();

    CrafterEntity(BlockPos pos, BlockState state) {
        super(Juganism.crafterType, pos, state);
    }

    private WorkshopUpgrades.Rates rates() {
        return WorkshopUpgrades.rates(ItemStack.EMPTY, equipment.getItem(1));
    }

    int cost() { return rates().usage(400); }
    int capacity() { return rates().capacity(ENERGY); }
    // Withdrawing an upgrade cannot destroy stored energy. The surplus must drain before refilling.
    private boolean restoring;
    private long ceiling() { return restoring ? ENERGY * 10L : Math.max(capacity(), energy.getAmount()); }

    private void restoreEnergy(long saved) {
        restoring = true;
        try { energy.setAmount(saved); }
        finally { restoring = false; }
    }
    boolean assign(ServerPlayer player) {
        if (owner == null && level == player.level() && Juganism.canModify(player, level, worldPosition,
                Direction.UP, ItemStack.EMPTY)) {
            owner = player.getUUID();
            setChanged();
        }
        return permits(player);
    }

    boolean permits(ServerPlayer actor) {
        return level == actor.level() && !isRemoved() && actor.isAlive() && !actor.isSpectator()
                && actor.getUUID().equals(owner) && ClaimTransfers.allowed(level, worldPosition, worldPosition)
                && Juganism.canModify(actor, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }


    boolean bind(ServerPlayer player, int number) {
        if (!permits(player) || number < 0 || number >= 16) return false;
        if (frequency == number) return true;
        if (active() != null) return false;
        frequency = number;
        queue.clear();
        reset();
        changed();
        return true;
    }

    Order active() {
        for (var order : queue) if (!order.status.finished()) return order;
        return null;
    }

    boolean enqueue(ServerPlayer player, Item item, int amount) {
        if (!permits(player) || frequency < 0 || amount < 1 || amount > CrafterPlanner.MAX_AMOUNT
                || queue.size() >= LIMIT || !(level instanceof ServerLevel world)) return false;
        var index = CrafterCatalog.get(world);
        if (!index.ready() || index.recipes(item).isEmpty()) return false;
        if (nextId == Integer.MAX_VALUE) nextId = 0;
        queue.add(new Order(++nextId, item, amount, 0, Status.QUEUED));
        changed();
        return true;
    }

    boolean cancel(ServerPlayer actor, int id) {
        if (!permits(actor)) return false;
        for (int i = 0; i < queue.size(); i++) {
            Order target = queue.get(i);
            if (target.id != id || target.status.finished()) continue;
            if (active() == target) reset();
            queue.set(i, target.at(target.paid, Status.CANCELLED));
            changed();
            return true;
        }
        return false;
    }

    void clear(ServerPlayer actor) {
        if (permits(actor) && queue.removeIf(q -> q.status.finished())) setChanged();
    }

    private void reset() {
        search = null;
        work = null;
        missingView = null;
        missing = List.of();
    }

    void wake() { schedule(1); }
    private void schedule(int delay) {
        if (!isRemoved() && level instanceof ServerLevel world)
            world.scheduleTick(worldPosition, Juganism.crafter, delay);
    }
    private void changed() { setChanged(); wake(); }

    private boolean allowed(ServerLevel world) {
        return owner != null && frequency >= 0 && !isRemoved() && world.hasChunkAt(worldPosition)
                && JugcraftConfig.isFeatureEnabled("machines") && LandRegistry.mayBuildFor(owner, world, worldPosition)
                && !TownProtection.shieldsBlock(world, worldPosition);
    }

    private void charge() {
        var battery = equipment.getItem(0);
        if (!(battery.getItem() instanceof EnergyItems.Reservoir)) return;
        long amount = Math.min(Chargeable.energy(battery), capacity() - energy.getAmount());
        if (amount > 0 && Chargeable.drain(battery, amount)) {
            energy.setAmount(energy.getAmount() + amount);
            setChanged();
        }
    }

    private Status resolve(ServerLevel world, Order order) {
        if (!allowed(world)) return Status.DENIED;
        if (world.hasNeighborSignal(worldPosition)) return Status.SIGNAL;
        var index = CrafterCatalog.get(world);
        if (catalog != index) {
            catalog = index;
            reset();
        }
        if (!index.ready()) return Status.INDEXING;
        if (work == null) {
            if (search == null) {
                var view = QioStorage.get(world).open(new QioStorage.Channel(owner, frequency));
                if (view.size() == 0) return Status.OFFLINE;
                if (view.same(missingView)) return Status.MISSING;
                missingView = view;
                missing = List.of();
                search = new CrafterPlanner(index, view, order.item, order.count);
            }
            search.advance(world, index.allowance(world));
            switch (search.state()) {
                case SEARCHING -> { return Status.PLANNING; }
                case MISSING -> {
                    missing = search.missing();
                    search = null;
                    return Status.MISSING;
                }
                case LIMIT -> { return Status.COMPLEX; }
                case INVALID -> { return Status.INVALID; }
                case READY -> {
                    work = search.plan();
                    search = null;
                    missingView = null;
                }
            }
        }
        // The JE ticks pay for work only. No ingredients have left any drive yet.
        if (order.paid == 0 || order.paid >= work.ticks() || order.status != Status.CRAFTING) {
            boolean finish = order.paid >= work.ticks();
            var storage = QioStorage.get(world).open(new QioStorage.Channel(owner, frequency));
            switch (storage.exchange(work.consume(), work.produce(), finish)) {
                case OFFLINE -> { return Status.OFFLINE; }
                case MISSING -> {
                    reset();
                    return Status.CHANGED;
                }
                case FULL -> { return Status.FULL; }
                case INVALID -> { return Status.INVALID; }
                case OK -> { if (finish) return Status.DONE; }
            }
        }
        int cost = cost();
        if (energy.getAmount() < cost) return Status.POWER;
        energy.setAmount(energy.getAmount() - cost);
        return Status.CRAFTING;
    }

    void tick(ServerLevel world) {
        if (JugcraftConfig.isFeatureEnabled("machines")) charge();
        Order order = active();
        boolean paid = false;
        if (order != null) {
            Status state = resolve(world, order);
            paid = state == Status.CRAFTING;
            if (paid || state != order.status) {
                queue.set(queue.indexOf(order), order.at(order.paid + (paid ? 1 : 0), state));
                setChanged();
                if (state.finished()) {
                    var player = world.getServer().getPlayerList().getPlayer(owner);
                    if (player != null) player.sendSystemMessage(Component.literal("QIO " + (frequency + 1)
                            + (state == Status.DONE ? " crafted " : " could not plan ") + order.count + " x ")
                            .append(new ItemStack(order.item).getHoverName()), false);
                    reset();
                }
            }
            if (active() != null) schedule(switch (state) {
                case SIGNAL, OFFLINE, FULL, MISSING, POWER, DENIED -> 20;
                default -> 1;
            });
        }
        var state = getBlockState();
        if (state.getValue(LIT) != paid)
            world.setBlock(worldPosition, state.setValue(LIT, paid), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        ContainerHelper.saveAllItems(out, equipment.getItems());
        out.putLong("je", energy.getAmount());
        out.putInt("frequency", frequency);
        out.putInt("nextId", nextId);
        out.store("orders", Order.CODEC.listOf(0, LIMIT), queue);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        ContainerHelper.loadAllItems(in, equipment.getItems());
        restoreEnergy(in.getLongOr("je", 0));
        frequency = Math.clamp(in.getIntOr("frequency", -1), -1, 15);
        nextId = Math.max(0, in.getIntOr("nextId", 0));
        queue.clear();
        if (owner != null && frequency >= 0)
            queue.addAll(in.read("orders", Order.CODEC.listOf(0, LIMIT)).orElse(List.of()));
        reset();
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        if (!equipment.isEmpty()) builder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(equipment.getItems()));
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(equipment.getItems());
        restoreEnergy(components.getOrDefault(JugcraftTools.ENERGY, 0L));
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return player instanceof ServerPlayer actor && permits(actor)
                ? new CrafterMenu(id, inventory, worldPosition, this) : null;
    }
}
