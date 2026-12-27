package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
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
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Input reservation, incremental JE payment, then delivery. The three states never share the same ore. */
public final class RefineryEntity extends BlockEntity implements OverclockWork, ExtendedMenuProvider<BlockPos> {
    static final long MB = FluidNetworks.DROPLETS_PER_MB;
    public static final int ENERGY = 16_000_000, PRICE = 10_000;
    public enum Status {
        OFFLINE("Not formed"), IDLE("Ready for ore"), POWER("Needs power"), OUTPUT("No output"),
        RUNNING("Running"), WAIT("Waiting for supplies"), RECIPE("No recipe here"), FULL("Output full"),
        REDSTONE("Stopped by redstone"), DELIVERY("Sending products"), MODULE("Module destination full"),
        BATCH("Needs more ore"), DISABLED("Machines disabled");
        public final String label;
        Status(String label) { this.label = label; }
    }
    public enum Route { OFF, QIO, QUANTUM }

    // Preserve the exact result rather than recomputing it after a recipe, port or accelerator change.
    record Job(ItemStack product, int quantity, int level, int cost, int duration, int progress) {
        static final Codec<Job> CODEC = RecordCodecBuilder.create(b -> b.group(
                ItemStack.CODEC.fieldOf("product").forGetter(Job::product),
                Codec.intRange(1, 65536).fieldOf("count").forGetter(Job::quantity),
                Codec.intRange(1, 5).fieldOf("level").forGetter(Job::level),
                Codec.intRange(PRICE, PRICE * 64).fieldOf("cost").forGetter(Job::cost),
                Codec.intRange(1, 200).fieldOf("duration").forGetter(Job::duration),
                Codec.intRange(0, 200).fieldOf("progress").forGetter(Job::progress)
        ).apply(b, Job::new));
        int debit() { return cost * (progress + 1) / duration - cost * progress / duration; }
        boolean complete() { return progress >= duration; }
        Job advance() { return new Job(product, quantity, level, cost, duration, progress + 1); }
        @Nullable Job deliver(int n) {
            return n >= quantity ? null : new Job(product, quantity - n, level, cost, duration, progress);
        }
    }
    record Settings(int maximum, boolean fallback, int signal, List<Long> tanks, java.util.Optional<Job> job) {
        static final Codec<Settings> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.intRange(1, 5).fieldOf("level").forGetter(Settings::maximum),
                Codec.BOOL.fieldOf("fallback").forGetter(Settings::fallback),
                Codec.intRange(0, 2).fieldOf("signal").forGetter(Settings::signal),
                Codec.LONG.listOf(4, 4).fieldOf("tanks").forGetter(Settings::tanks),
                Job.CODEC.optionalFieldOf("job").forGetter(Settings::job)
        ).apply(b, Settings::new));
    }

    public static int capacity(int i) {
        return switch (i) {
            case 0, 1 -> 600_000;
            case 2 -> 120_000;
            case 3 -> 3_000_000;
            default -> throw new IndexOutOfBoundsException();
        };
    }
    final SimpleContainer ore = new SimpleContainer(9) {
        @Override public void setChanged() { super.setChanged(); wake(); }
    };
    final long[] tanks = new long[4];
    final RefineryPorts ports = new RefineryPorts(this);
    final SimpleEnergyStorage energy = new SimpleEnergyStorage(ENERGY, 1_000_000, 0, this::wake);
    int maximum = 5, signal, frequency, nextSlot;
    long processed, produced, spent;
    boolean fallback, formed;
    @Nullable Job job;
    Route route = Route.OFF;
    Status status = Status.OFFLINE;
    RefineryLayout layout;
    @Nullable UUID owner;
    private long surveyAt, outputAt;
    private int turn;
    private boolean ticking;
    private @Nullable Status warning;
    private long warningAt, quietSince;

    RefineryEntity(BlockPos pos, BlockState state) {
        super(Juganism.refineryType, pos, state);
        layout = new RefineryLayout(pos, state.getValue(HORIZONTAL_FACING));
    }

    void initialize(ServerPlayer actor, int tier) {
        if (owner != null || !Juganism.canModify(actor, actor.level(), worldPosition, Direction.UP, ItemStack.EMPTY)) return;
        owner = actor.getUUID();
        maximum = Math.clamp(tier, 1, 5);
        wake();
    }

    boolean open(ServerPlayer actor, BlockPos part) {
        initialize(actor, maximum);
        if (!permits(actor)) return false;
        if (!formed) form(actor.level());
        if (!worldPosition.equals(part) && (!formed || !layout.positions.contains(part))) return false;
        actor.openMenu(this);
        return true;
    }
    boolean permits(ServerPlayer actor) {
        return !isRemoved() && actor.isAlive() && !actor.isSpectator() && actor.level() == level
                && actor.getUUID().equals(owner) && Juganism.canModify(actor, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }

    void wake() {
        if (isRemoved() || !(level instanceof ServerLevel world)) return;
        setChanged();
        if (!ticking) world.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    void invalidateLayout() {
        if (level instanceof ServerLevel world && formed) layout.unlink(world);
        formed = false;
        surveyAt = 0;
        status = Status.OFFLINE;
    }

    @Override public void setRemoved() {
        invalidateLayout();
        super.setRemoved();
    }

    boolean form(ServerLevel world) {
        Direction front = getBlockState().getValue(HORIZONTAL_FACING);
        if (layout.front != front) {
            invalidateLayout();
            layout = new RefineryLayout(worldPosition, front);
        }
        // A healthy frame keeps its positions, expected states and port links between surveys.
        boolean valid = layout.check(world, this);
        if (formed && !valid) layout.unlink(world);
        formed = valid;
        surveyAt = world.getGameTime() + 20;
        if (!formed) status = Status.OFFLINE;
        else if (status == Status.OFFLINE) status = Status.IDLE;
        return formed;
    }

    boolean ready(ServerLevel world) {
        if (isRemoved() || level != world || !formed || !JugcraftConfig.isFeatureEnabled("machines")
                || !layout.loaded(world) || layout.front != getBlockState().getValue(HORIZONTAL_FACING)) return false;
        return owner == null || LandRegistry.mayBuildFor(owner, world, worldPosition);
    }

    private boolean linked() { return layout.module && route != Route.OFF && owner != null; }

    // Prefer a complete high-tier batch anywhere in the queue before considering a lower one.
    private Status start(ServerLevel world) {
        if (ore.isEmpty()) return Status.IDLE;
        boolean found = false, enough = false;
        int minimum = fallback ? Math.min(2, maximum) : maximum;
        for (int tier = maximum; tier >= minimum; tier--) {
            for (int k = 0; k < 9; k++) {
                int slot = (nextSlot + k) % 9;
                var stack = ore.getItem(slot);
                if (stack.isEmpty()) continue;
                var recipe = RefineryRecipes.recipe(world, stack, tier);
                if (recipe == null) continue;
                found = true;
                if (stack.getCount() < recipe.input()) continue;
                enough = true;
                int count = recipe.batches(stack.getCount(), tanks);
                if (count == 0) continue;
                int take = count * recipe.input();
                var plan = new Job(new ItemStack(recipe.output()), recipe.amount() * count, tier, PRICE * take,
                        RefineryRecipes.ticks(tier, layout.accelerators), 0);
                if (energy.getAmount() < plan.debit()) return Status.POWER;
                for (int i = 0; i < 4; i++) tanks[i] -= recipe.dose(i) * MB * count;
                job = plan;
                stack.shrink(take);
                nextSlot = (slot + 1) % 9;
                ore.setChanged();
                return Status.RUNNING;
            }
        }
        return !found ? Status.RECIPE : !enough ? Status.BATCH : Status.WAIT;
    }

    private static final class Product extends SingleVariantStorage<ItemVariant> {
        Product(ItemVariant key, int n) { variant = key; amount = n; }
        @Override protected ItemVariant getBlankVariant() { return ItemVariant.blank(); }
        @Override protected long getCapacity(ItemVariant variant) { return 65536; }
    }

    private Status deliver(ServerLevel world) {
        var key = ItemVariant.of(job.product);
        int remaining = job.quantity;
        if (linked()) {
            if (route == Route.QIO) {
                var drives = QioStorage.get(world).open(new QioStorage.Channel(owner, frequency));
                remaining -= (int)drives.insert(key, remaining);
            } else {
                var store = QuantumStore.get(world);
                if ((store.active(owner) & (1 << frequency)) != 0) {
                    var link = store.peek(new QuantumStore.Key(owner, frequency));
                    try (var tx = Transaction.openOuter()) {
                        remaining -= (int)link.items.insert(key, remaining, tx);
                        tx.commit();
                    }
                }
            }
        }
        var port = layout.output;
        if (remaining > 0 && port != null && world.getBlockState(port).is(RefineryBlock.Part.OUTPUT_PORT.block())
                && ClaimTransfers.allowed(world, worldPosition, port)
                && (owner == null || LandRegistry.mayBuildFor(owner, world, port))) {
            var source = new Product(key, remaining);
            for (var side : Direction.values()) {
                if (layout.positions.contains(port.relative(side))) continue;
                remaining -= (int)ItemNetworks.pushSorted(world, port, side, source, worldPosition,
                        key, -1, turn, remaining);
                if (remaining == 0) break;
            }
            turn++;
        }
        int sent = job.quantity - remaining;
        if (sent > 0) {
            produced += sent;
            job = job.deliver(sent);
            setChanged();
        }
        if (remaining == 0) return Status.IDLE;
        return linked() && port == null ? Status.MODULE : Status.FULL;
    }

    /** Extra work only advances a reserved batch. Delivery and structure checks stay on their real clock. */
    @Override public int accelerate(ServerLevel world, int limit) {
        if (ticking || job == null || job.complete() || !ready(world) || status != Status.RUNNING
                || signal != 0 && world.hasNeighborSignal(worldPosition) != (signal == 1)) return 0;
        int before = job.progress;
        int to = Math.min(job.duration, before + limit);
        long budget = energy.getAmount() + job.cost * before / job.duration;
        // Largest p with floor(cost * p / duration) <= available.
        to = (int)Math.min(to, ((budget + 1) * job.duration - 1) / job.cost);
        if (to <= before) return 0;
        int debit = job.cost * to / job.duration - job.cost * before / job.duration;
        energy.setAmount(energy.getAmount() - debit);
        spent += debit;
        job = new Job(job.product, job.quantity, job.level, job.cost, job.duration, to);
        if (job.complete()) processed += job.cost / PRICE;
        setChanged();
        return to - before;
    }

    private Status work(ServerLevel world, long now) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) return Status.DISABLED;
        if (now >= surveyAt) form(world);
        if (!ready(world)) {
            if (formed) invalidateLayout();
            return Status.OFFLINE;
        }
        if (signal != 0 && world.hasNeighborSignal(worldPosition) != (signal == 1)) return Status.REDSTONE;
        if (layout.output == null && !linked()) return Status.OUTPUT;
        if (job == null) {
            var result = start(world);
            if (result != Status.RUNNING) return result;
        }
        if (!job.complete()) {
            int debit = job.debit();
            if (energy.getAmount() < debit) return Status.POWER;
            energy.setAmount(energy.getAmount() - debit);
            spent += debit;
            job = job.advance();
            setChanged();
            if (!job.complete()) return Status.RUNNING;
            processed += job.cost / PRICE;
        }
        if (now < outputAt) return status == Status.FULL || status == Status.MODULE ? status : Status.DELIVERY;
        outputAt = now + 10;
        return deliver(world);
    }

    void tick(ServerLevel world) {
        if (ticking || isRemoved()) return;
        ticking = true;
        try {
            long now = world.getGameTime();
            status = work(world, now);
            boolean active = status == Status.RUNNING;
            if (!isRemoved() && active != getBlockState().getValue(LIT))
                world.setBlock(worldPosition, getBlockState().setValue(LIT, active), Block.UPDATE_CLIENTS);
            notifyOwner(world, now);
            int delay = switch (status) {
                case RUNNING, DELIVERY -> 1;
                case FULL, MODULE -> 10;
                case IDLE -> ore.isEmpty() ? 20 : 1;
                case OFFLINE, DISABLED -> 20;
                default -> 5;
            };
            if (!isRemoved()) world.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
        } finally { ticking = false; }
    }

    private void notifyOwner(ServerLevel world, long now) {
        if (status != Status.WAIT && status != Status.FULL && status != Status.MODULE) {
            if (now - quietSince >= 100) warning = null;
            return;
        }
        quietSince = now;
        if (warning != status) {
            warning = status;
            warningAt = now + 60;
        } else if (now >= warningAt && owner != null) {
            var player = world.getServer().getPlayerList().getPlayer(owner);
            if (player != null) player.sendOverlayMessage(Component.literal("Refinery " + worldPosition.toShortString()
                    + "   " + (warning == Status.WAIT ? "Supply tanks for x" + maximum : warning.label)));
            warningAt = Long.MAX_VALUE;
        }
    }

    private Settings settings() {
        return new Settings(maximum, fallback, signal, Arrays.stream(tanks).boxed().toList(), java.util.Optional.ofNullable(job));
    }

    private void restore(Settings settings) {
        maximum = settings.maximum;
        fallback = settings.fallback;
        signal = settings.signal;
        for (int i = 0; i < 4; i++) tanks[i] = Math.clamp(settings.tanks.get(i), 0L, capacity(i) * MB);
        job = settings.job.orElse(null);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        ContainerHelper.saveAllItems(out, ore.getItems());
        out.putLong("je", energy.getAmount());
        out.store("settings", Settings.CODEC, settings());
        out.putInt("frequency", frequency);
        out.putInt("route", route.ordinal());
        out.putLong("processed", processed);
        out.putLong("produced", produced);
        out.putLong("spent", spent);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        ContainerHelper.loadAllItems(in, ore.getItems());
        energy.setAmount(in.getLongOr("je", 0));
        in.read("settings", Settings.CODEC).ifPresent(this::restore);
        frequency = Math.clamp(in.getIntOr("frequency", 0), 0, 15);
        route = Route.values()[Math.clamp(in.getIntOr("route", 0), 0, 2)];
        processed = in.getLongOr("processed", 0);
        produced = in.getLongOr("produced", 0);
        spent = in.getLongOr("spent", 0);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        // An unused build can be recovered as plain parts. Never pack authority over someone else's channel.
        if (job != null || Arrays.stream(tanks).anyMatch(v -> v > 0) || !ore.isEmpty() || energy.getAmount() > 0)
            builder.set(Juganism.refinerySettings, settings());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        if (!ore.isEmpty()) builder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(ore.getItems()));
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var settings = components.get(Juganism.refinerySettings);
        if (settings != null) restore(settings);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(ore.getItems());
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer actor) { return worldPosition; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return player instanceof ServerPlayer actor && permits(actor) ? new RefineryMenu(id, inventory, worldPosition, this) : null;
    }
}
