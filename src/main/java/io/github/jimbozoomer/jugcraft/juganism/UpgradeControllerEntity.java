package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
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
import static io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerModule.ALL;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class UpgradeControllerEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    static final int CAPACITY = 1024, ENERGY = 200_000, COST = 400;
    static final Codec<Map<String, List<Integer>>> SETTINGS =
            Codec.unboundedMap(Codec.string(1, 128), Codec.INT.listOf(0, 32));
    static final int READY = 0, SCANNING = 1, FOUND = 2, APPLYING = 3, DONE = 4, STOP = 5, POWER = 6,
            SIGNAL = 7, FIRST = 8, EMPTY = 9, NOTHING = 10, CHANGED = 11;

    final int[] stock = new int[ALL.length];
    final Map<String, int[]> preferences = new HashMap<>();
    final SimpleContainer equipment = new SimpleContainer(2) {
        @Override public void setChanged() {
            super.setChanged();
            UpgradeControllerEntity.this.changed();
        }
    };
    final SimpleEnergyStorage energy = new SimpleEnergyStorage(ENERGY, ENERGY, 0, this::changed);
    final Storage<ItemVariant> vault = new Vault();
    private @Nullable UUID owner;
    private WeakReference<ServerPlayer> operator = new WeakReference<>(null);
    private int job;
    int redstone, status, selected;
    UpgradeControllerSurvey survey;

    UpgradeControllerEntity(BlockPos pos, BlockState state) {
        super(Juganism.upgradeControllerType, pos, state);
        survey = new UpgradeControllerSurvey(pos);
    }

    private final class Vault extends SnapshotParticipant<int[]> implements Storage<ItemVariant> {
        @Override protected int[] createSnapshot() { return stock.clone(); }
        @Override protected void readSnapshot(int[] before) { System.arraycopy(before, 0, stock, 0, stock.length); }
        @Override protected void onFinalCommit() { setChanged(); }
        @Override public boolean supportsExtraction() { return false; }
        @Override public long extract(ItemVariant resource, long max, TransactionContext tx) { return 0; }
        @Override public Iterator<StorageView<ItemVariant>> iterator() { return Collections.emptyIterator(); }
        @Override public long insert(ItemVariant resource, long max, TransactionContext tx) {
            if (max <= 0 || resource.isBlank() || isRemoved() || !(level instanceof ServerLevel world)
                    || !JugcraftConfig.isFeatureEnabled("machines") || !ClaimTransfers.allowed(world, worldPosition, worldPosition))
                return 0;
            var mod = UpgradeControllerModule.of(resource.toStack());
            if (mod == null) return 0;
            int i = mod.ordinal(), count = (int)Math.min(max, CAPACITY - stock[i]);
            if (count > 0) {
                updateSnapshots(tx);
                stock[i] += count;
            }
            return count;
        }
    }

    int deposit(ItemStack stack, boolean one) {
        var mod = UpgradeControllerModule.of(stack);
        if (mod == null) return 0;
        int i = mod.ordinal(), count = Math.min(CAPACITY - stock[i], one ? 1 : stack.getCount());
        if (count > 0) {
            stock[i] += count;
            stack.shrink(count);
            setChanged();
        }
        return count;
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

    boolean busy() { return job != READY; }
    boolean applying() { return job == APPLYING; }
    int speed() {
        var slot = equipment.getItem(1);
        return slot.is(Juganism.speedUpgrade) ? Math.min(8, slot.getCount()) : 0;
    }
    int cost() { return WorkshopUpgrades.rates(equipment.getItem(1), ItemStack.EMPTY).usage(COST); }

    void start(ServerPlayer actor, boolean scan) {
        if (busy() || !permits(actor)) return;
        if (scan) {
            survey = new UpgradeControllerSurvey(worldPosition);
            job = SCANNING;
        } else {
            if (!survey.complete) { status = FIRST; return; }
            survey.plan(selected);
            if (survey.total == 0) { status = NOTHING; return; }
            job = APPLYING;
        }
        operator = new WeakReference<>(actor);
        status = job;
        wake();
    }

    void stop() {
        if (job == SCANNING) survey = new UpgradeControllerSurvey(worldPosition);
        finish(STOP);
        wake();
    }

    private void finish(int message) {
        job = READY;
        status = message;
        survey.release(this);
        operator.clear();
    }

    void wake() {
        if (level instanceof ServerLevel world && !isRemoved()
                && !world.getBlockTicks().hasScheduledTick(worldPosition, Juganism.upgradeController))
            world.scheduleTick(worldPosition, Juganism.upgradeController, 1);
    }
    private void changed() { setChanged(); wake(); }

    void tick(ServerLevel world) {
        boolean paid = false;
        if (JugcraftConfig.isFeatureEnabled("machines")) {
            var battery = equipment.getItem(0);
            if (battery.getItem() instanceof EnergyItems.Reservoir) {
                long amount = Math.min(Chargeable.energy(battery), ENERGY - energy.getAmount());
                if (amount > 0 && Chargeable.drain(battery, amount)) {
                    energy.setAmount(energy.getAmount() + amount);
                    setChanged();
                }
            }
        }
        if (busy()) {
            var actor = operator.get();
            if (actor == null || !permits(actor) || actor.hasDisconnected()) stop();
            else if (redstone != 0 && world.hasNeighborSignal(worldPosition) != (redstone == 1)) status = SIGNAL;
            else if (energy.getAmount() < cost()) status = POWER;
            else {
                status = job;
                int moves = speed() + 1;
                if (job == SCANNING) {
                    survey.scan(world, actor, this, moves);
                    paid = true;
                    if (survey.complete) finish(survey.rows(selected).isEmpty() ? EMPTY : FOUND);
                } else {
                    paid = survey.move(world, actor, this, moves) > 0;
                    if (survey.finished(stock[selected])) finish(survey.skipped == 0 ? DONE : CHANGED);
                }
                if (paid) {
                    energy.setAmount(energy.getAmount() - cost());
                    setChanged();
                }
                if (busy() || paid) wake();
            }
        }
        if (status == POWER || status == SIGNAL) survey.yieldTargets(this);
        var state = getBlockState();
        if (state.getValue(LIT) != paid)
            world.setBlock(worldPosition, state.setValue(LIT, paid), Block.UPDATE_CLIENTS);
    }

    @Override public void setRemoved() {
        survey.release(this);
        super.setRemoved();
    }

    private Map<String, List<Integer>> settings() {
        Map<String, List<Integer>> data = new TreeMap<>();
        data.put("stock", Arrays.stream(stock).boxed().toList());
        data.put("controls", List.of(redstone, selected));
        preferences.forEach((name, counts) -> {
            if (Arrays.stream(counts).anyMatch(v -> v > 0)) data.put(name, Arrays.stream(counts).boxed().toList());
        });
        return Map.copyOf(data);
    }

    private void restore(Map<String, List<Integer>> data) {
        var counts = data.getOrDefault("stock", List.of());
        for (int i = 0; i < stock.length; i++)
            stock[i] = i < counts.size() ? Math.clamp(counts.get(i), 0, CAPACITY) : 0;
        var controls = data.getOrDefault("controls", List.of());
        redstone = controls.size() < 2 ? 0 : Math.clamp(controls.get(0), 0, 2);
        selected = controls.size() < 2 ? 0 : Math.clamp(controls.get(1), 0, ALL.length - 1);
        preferences.clear();
        data.forEach((name, values) -> {
            if (!name.startsWith("jugcraft:") || values.isEmpty() || preferences.size() >= 256) return;
            int[] restored = new int[ALL.length + 1];
            for (int i = 0; i < Math.min(ALL.length, values.size() - 1); i++)
                restored[i] = Math.clamp(values.get(i), 0, ALL[i].limit);
            restored[ALL.length] = values.getLast() == 1 ? 1 : 0;
            preferences.put(name, restored);
        });
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        ContainerHelper.saveAllItems(out, equipment.getItems());
        out.putLong("je", energy.getAmount());
        out.store("controller", SETTINGS, settings());
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        ContainerHelper.loadAllItems(in, equipment.getItems());
        energy.setAmount(in.getLongOr("je", 0));
        restore(in.read("controller", SETTINGS).orElse(Map.of()));
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.controllerSettings, settings());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        if (!equipment.isEmpty()) builder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(equipment.getItems()));
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        restore(components.getOrDefault(Juganism.controllerSettings, Map.of()));
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(equipment.getItems());
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return player instanceof ServerPlayer actor && permits(actor)
                ? new UpgradeControllerMenu(id, inventory, worldPosition, this) : null;
    }
}
