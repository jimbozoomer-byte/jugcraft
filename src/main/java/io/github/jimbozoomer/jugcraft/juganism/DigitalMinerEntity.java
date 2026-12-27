package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.machine.OreDrilling;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class DigitalMinerEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int OUTPUTS = 27, BATTERY = OUTPUTS, STONE = BATTERY + 1, ANCHOR = STONE + 1, SIZE = ANCHOR + 1;
    public static final int CAPACITY = 50_000, RATE = 1000, SILK = 12, TICKS = 80;
    private static final int[] EXTRACT = IntStream.range(0, OUTPUTS).toArray();
    public enum Status { IDLE, SURVEY, DIGGING, NO_POWER, FULL, PAUSED, OWNER, COMPLETE, MISSING, SIGNAL, NEED_FILL, STORAGE, NO_FILTER, LOADING }
    final MinerSurvey survey = new MinerSurvey();
    private final SimpleEnergyStorage energy;
    private NonNullList<ItemStack> items;
    final QuantumMining quantum;
    @Nullable UUID owner;
    int revision;
    List<Long> visits = List.of();
    private @Nullable BlockState pending;
    private List<ItemStack> yields = List.of();
    int paid, mined, denied;
    boolean silk, enabled, cobble, anchored;
    private int renewed;
    private boolean requested;
    private @Nullable ChunkPos surveyChunk;
    private int loadingSince;
    Status status = Status.IDLE;

    DigitalMinerEntity(BlockPos pos, BlockState state) {
        super(Juganism.minerType, pos, state);
        quantum = ((DigitalMinerBlock)state.getBlock()).quantum ? new QuantumMining(this) : null;
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (quantum != null) survey.configure(MinerPlan.DEFAULT);
        int max = quantum == null ? CAPACITY : QuantumMining.RESERVE * 10;
        energy = new SimpleEnergyStorage(max, max, 0, this::setChanged, this::capacity);
    }
    public SimpleEnergyStorage energy() { return energy; }
    int capacity() { return quantum == null ? CAPACITY : quantum.capacity(); }
    int duration() { return quantum == null ? TICKS : quantum.rates().ticks(10); }
    int cost() { return quantum == null ? (silk ? RATE * SILK : RATE) : survey.plan.rate(quantum.rates()); }

    boolean ready() { return !enabled && survey.cursor() == 0 && pending == null; }

    boolean install(ServerLevel world, MinerPlan draft) {
        if (!ready()) return false;
        var plan = draft.clamp(world, quantum != null);
        if (quantum == null) {
            if (plan.rules().size() != 1 || (plan.flags() & ~MinerPlan.SILK) != 0
                    || plan.replacement() != Items.AIR || plan.input() >= 0 || plan.output() >= 0 || plan.power() >= 0)
                return false;
            var filter = plan.rules().getFirst();
            if (filter.fill().isPresent()) return false;
            if (!filter.equals(MinerPlan.ORES) && (!filter.group().isEmpty() || !(filter.item() instanceof BlockItem block)
                    || !OreDrilling.isOre(block.getBlock().defaultBlockState()))) return false;
            survey.radius = plan.radius();
            survey.low = plan.low();
            survey.high = plan.high();
            survey.sample = filter.item();
        } else {
            if (!plan.safeReplacements()) return false;
            survey.configure(plan);
            quantum.join(world);
        }
        silk = plan.on(MinerPlan.SILK);
        revision++;
        reset();
        setChanged();
        return true;
    }

    boolean remote(ServerPlayer player) {
        return owner != null && owner.equals(player.getUUID()) && !isRemoved() && level instanceof ServerLevel world
                && world.hasChunkAt(worldPosition) && world.getBlockEntity(worldPosition) == this
                && player.isAlive() && !player.isSpectator() && Juganism.canModify(player, world, worldPosition, Direction.UP, ItemStack.EMPTY)
                && ClaimTransfers.allowed(world, worldPosition, worldPosition);
    }

    void assign(ServerPlayer player) {
        if (owner != null) return;
        owner = player.getUUID();
        if (quantum == null) survey.defaults(player.level(), worldPosition);
        else survey.configure(MinerPlan.DEFAULT.clamp(player.level(), true));
        setChanged();
    }

    boolean permitted(ServerPlayer player) {
        if (level != player.level() || isRemoved() || !Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY))
            return false;
        assign(player);
        return owner.equals(player.getUUID());
    }

    @Override public boolean canOpen(Player player) {
        return player instanceof ServerPlayer server && super.canOpen(player) && permitted(server);
    }
    @Override public boolean stillValid(Player player) { return super.stillValid(player) && canOpen(player); }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> contents) { items = contents; }
    @Override public int getContainerSize() { return quantum == null ? SIZE : QuantumMining.SLOTS; }
    @Override public int[] getSlotsForFace(@Nullable Direction face) { return quantum == null ? EXTRACT : NO_PORT; }
    private static final int[] NO_PORT = {};
    @Override public boolean canPlaceItem(int i, ItemStack stack) {
        return switch (i) {
            case BATTERY -> stack.getItem() instanceof EnergyItems.Reservoir;
            case STONE -> stack.is(Juganism.stoneUpgrade);
            case ANCHOR -> stack.is(Juganism.anchorUpgrade);
            case QuantumMining.SPEED -> quantum != null && stack.is(Juganism.speedUpgrade);
            case QuantumMining.ECONOMY -> quantum != null && stack.is(Juganism.energyUpgrade);
            default -> {
                if (quantum == null || i < QuantumMining.FILLER || i >= QuantumMining.SLOTS) yield false;
                var expected = survey.plan.supply(i - QuantumMining.FILLER);
                yield expected != Items.AIR && stack.is(expected) && ItemStack.isSameItemSameComponents(stack,
                        expected.getDefaultInstance());
            }
        };
    }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, @Nullable Direction face) { return false; }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction face) { return i >= 0 && i < OUTPUTS; }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new DigitalMinerMenu(id, inv, this); }

    private void discardPlan() {
        pending = null;
        yields = List.of();
        paid = 0;
    }

    private void reset() {
        survey.reset();
        mined = denied = 0;
        discardPlan();
        if (level instanceof ServerLevel world) show(world, Status.IDLE);
        else status = Status.IDLE;
    }

    boolean control(ServerPlayer player, int command, ItemStack cursor) {
        if (!stillValid(player)) return false;
        return operate(player, command, cursor);
    }

    boolean operate(ServerPlayer player, int command, ItemStack cursor) {
        if (!remote(player) || !(level instanceof ServerLevel world)) return false;
        if (command == DigitalMinerMenu.START) {
            if (quantum != null && survey.plan.rules().isEmpty()) {
                show(world, Status.NO_FILTER);
                return false;
            }
            if (survey.done()) reset();
            enabled = !enabled;
            if (enabled) world.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            else {
                show(world, Status.PAUSED);
                anchor(world, false);
            }
        } else {
            if (enabled) return false;
            if (quantum != null && command != DigitalMinerMenu.RESET) {
                var plan = survey.plan;
                if (command == DigitalMinerMenu.SILK) return install(world, plan.settings(plan.flags() ^ MinerPlan.SILK, plan.replacement()));
                if (command == DigitalMinerMenu.SAMPLE) {
                    if (!cursor.isEmpty() && !(cursor.getItem() instanceof BlockItem)) return false;
                    return install(world, plan.filter(List.of()).append(cursor.isEmpty()
                            ? MinerPlan.ORES : new MinerPlan.Rule(cursor.getItem(), "")));
                }
                if (command < DigitalMinerMenu.ADJUST || command >= DigitalMinerMenu.ADJUST + 12) return false;
                int offset = command - DigitalMinerMenu.ADJUST;
                int change = switch (offset % 4) { case 0 -> -10; case 1 -> -1; case 2 -> 1; default -> 10; };
                return install(world, switch (offset / 4) {
                    case 0 -> plan.zone(plan.radius() + change, plan.low(), plan.high());
                    case 1 -> plan.zone(plan.radius(), Math.min(plan.low() + change, plan.high()), plan.high());
                    default -> plan.zone(plan.radius(), plan.low(), Math.max(plan.high() + change, plan.low()));
                });
            }
            if (command == DigitalMinerMenu.FILL) {
                if (!getItem(STONE).is(Juganism.stoneUpgrade)) return false;
                cobble = !cobble;
                setChanged();
                return true;
            }
            switch (command) {
                case DigitalMinerMenu.RESET -> {}
                case DigitalMinerMenu.SILK -> silk = !silk;
                case DigitalMinerMenu.SAMPLE -> {
                    if (!cursor.isEmpty() && (!(cursor.getItem() instanceof BlockItem block)
                            || !OreDrilling.isOre(block.getBlock().defaultBlockState()))) return false;
                    survey.sample = cursor.isEmpty() ? Items.AIR : cursor.getItem();
                }
                default -> {
                    if (command < DigitalMinerMenu.ADJUST || command >= DigitalMinerMenu.ADJUST + 12) return false;
                    int index = command - DigitalMinerMenu.ADJUST;
                    int change = switch (index % 4) { case 0 -> -10; case 1 -> -1; case 2 -> 1; default -> 10; };
                    switch (index / 4) {
                        case 0 -> survey.radius += change;
                        case 1 -> survey.low = Math.min(survey.high, survey.low + change);
                        case 2 -> survey.high = Math.max(survey.low, survey.high + change);
                    }
                    survey.clamp(world);
                }
            }
            reset();
            if (command != DigitalMinerMenu.RESET) revision++;
        }
        setChanged();
        return true;
    }

    public Status warning() {
        if (quantum == null) return Status.IDLE;
        return switch (status) {
            case NO_POWER, FULL, OWNER, MISSING, SIGNAL, NEED_FILL, STORAGE, NO_FILTER -> status;
            default -> Status.IDLE;
        };
    }

    // Never put the owner's plan, position history, loot rolls or inventory in a display packet.
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        if (quantum != null) tag.putString("panel", warning().name());
        return tag;
    }

    @Override public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return quantum == null ? null : ClientboundBlockEntityDataPacket.create(this);
    }

    private void show(ServerLevel world, Status next) {
        var previous = warning();
        status = next;
        var state = getBlockState();
        boolean lit = next == Status.DIGGING || next == Status.SURVEY;
        if (state.getValue(LIT) != lit) world.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
        else if (previous != warning()) world.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    private void anchor(ServerLevel world, boolean working) { anchor(world, working, false); }

    private boolean anchor(ServerLevel world, boolean working, boolean missing) {
        if (!working || !getItem(ANCHOR).is(Juganism.anchorUpgrade)) {
            if (anchored) WorkshopTickets.release(world, worldPosition);
            anchored = requested = false;
            surveyChunk = null;
            return false;
        }
        int now = world.getServer().getTickCount();
        BlockPos cursor = null;
        if (quantum != null && !survey.done() && (missing || surveyChunk != null)) {
            var next = survey.target(worldPosition);
            if (missing || ChunkPos.containing(next).equals(surveyChunk)) cursor = next;
        }
        var destination = cursor == null ? null : ChunkPos.containing(cursor);
        boolean same = java.util.Objects.equals(destination, surveyChunk);
        if (missing && same && status == Status.LOADING && now - loadingSince >= 200) {
            anchor(world, false);
            return false;
        }
        if (same && requested && now - renewed < 20) return anchored;
        if (missing && (!same || status != Status.LOADING)) loadingSince = now;
        requested = true;
        var center = ChunkPos.containing(worldPosition);
        var state = WorkshopTickets.renew(world, worldPosition, owner, java.util.Set.of(center), cursor);
        if (state != WorkshopTickets.Result.ACTIVE && anchored) WorkshopTickets.release(world, worldPosition);
        anchored = state == WorkshopTickets.Result.ACTIVE;
        surveyChunk = anchored ? destination : null;
        renewed = now;
        return anchored;
    }

    void step(ServerLevel world) {
        if (isRemoved()) return;
        if (!JugcraftConfig.isFeatureEnabled("machines")) {
            anchor(world, false);
            return;
        }
        if (quantum != null) {
            Status issue = !quantum.authorized(world, worldPosition) ? Status.OWNER : quantum.paused(world) ? Status.SIGNAL : null;
            if (issue != null) {
                if (enabled || survey.done()) {
                    show(world, issue);
                    anchor(world, false);
                    world.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
                }
                return;
            }
            boolean retry = quantum.exchange(world);
            if (!enabled && survey.done()) {
                show(world, Status.COMPLETE);
                if (retry) world.scheduleTick(worldPosition, getBlockState().getBlock(), 10);
                return;
            }
        }
        if (!enabled) {
            show(world, Status.PAUSED);
            anchor(world, false);
            return;
        }
        survey.clamp(world);
        Status next = process(world);
        if (next == Status.MISSING && quantum != null) {
            if (anchor(world, true, true)) next = Status.LOADING;
        } else anchor(world, next == Status.DIGGING || next == Status.SURVEY);
        if (quantum != null && next != status && (next == Status.COMPLETE || next == Status.FULL
                || next == Status.MISSING || next == Status.STORAGE || next == Status.NEED_FILL)) {
            var player = world.getServer().getPlayerList().getPlayer(owner);
            if (player != null) player.sendOverlayMessage(Component.literal("Quantum Miner at " + worldPosition.toShortString()
                    + " - " + next.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ')));
        }
        show(world, next);
        if (next == Status.COMPLETE) {
            enabled = false;
            if (quantum != null && survey.plan.on(MinerPlan.EXPORT))
                world.scheduleTick(worldPosition, getBlockState().getBlock(), 10);
            setChanged();
        } else {
            int delay = switch (next) {
                case DIGGING, SURVEY -> 1;
                case OWNER, MISSING -> 40;
                case LOADING -> 5;
                default -> 10;
            };
            world.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
        }
    }

    private void drawBattery() {
        ItemStack battery = items.get(BATTERY);
        if (!(battery.getItem() instanceof EnergyItems.Reservoir)) return;
        long amount = Math.min(Chargeable.energy(battery), capacity() - energy.getAmount());
        if (amount > 0 && Chargeable.drain(battery, amount)) {
            energy.setAmount(energy.getAmount() + amount);
            setChanged();
        }
    }

    private boolean allowed(ServerLevel world, ServerPlayer actor, BlockPos pos) {
        return ClaimTransfers.allowed(world, worldPosition, pos)
                && Juganism.canModify(actor, world, pos, Direction.UP, ItemStack.EMPTY)
                && Authority.mayChange(world, actor, pos);
    }

    private Status skip() {
        discardPlan();
        survey.advance();
        denied++;
        setChanged();
        return Status.SURVEY;
    }

    int supplyIndex() { return quantum == null ? 0 : survey.plan.supplyIndex(pending); }

    private Status process(ServerLevel world) {
        if (survey.done()) return Status.COMPLETE;
        if (quantum != null) {
            if (survey.plan.rules().isEmpty()) return Status.NO_FILTER;
            if (cost() > capacity()) return Status.STORAGE;
            quantum.power(world);
        }
        drawBattery();
        if (energy.getAmount() < cost()) return Status.NO_POWER;
        if (pending == null) {
            if (quantum != null && survey.cursor() == 0 && getItem(ANCHOR).is(Juganism.anchorUpgrade))
                survey.byChunk = true;
            boolean found = survey.seek(world, worldPosition);
            setChanged();
            if (survey.waiting) return Status.MISSING;
            if (!found) return survey.done() ? Status.COMPLETE : Status.SURVEY;
            var target = survey.target(worldPosition);
            var actor = Authority.answering(world, owner);
            if (actor == null) return Status.OWNER;
            var ore = world.getBlockState(target);
            if (ore.getDestroySpeed(world, target) < 0 || !allowed(world, actor, target)) return skip();
            var tool = new ItemStack(Items.NETHERITE_PICKAXE);
            if (ore.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(ore)) return skip();
            if (quantum != null && silk) tool.enchant(world.registryAccess().lookupOrThrow(
                    net.minecraft.core.registries.Registries.ENCHANTMENT)
                    .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
            yields = silk && quantum == null ? List.of(new ItemStack(ore.getBlock()))
                    : Block.getDrops(ore, world, target, null, actor, tool);
            if (yields.isEmpty() || yields.stream().anyMatch(ItemStack::isEmpty)) return skip();
            pending = ore;
        }
        BlockPos target = survey.target(worldPosition);
        if (world.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4) == null) return Status.MISSING;
        if (pending != world.getBlockState(target) || !survey.accepts(pending) || yields.isEmpty()) return skip();
        if (paid == 0 && !fits()) return Status.FULL;
        int supply = supplyIndex();
        if (quantum != null && !quantum.ready(world, supply)) return Status.NEED_FILL;
        if (paid < duration() - 1) {
            energy.setAmount(energy.getAmount() - cost());
            paid++;
            setChanged();
            return Status.DIGGING;
        }
        // Revalidate after the last interruption. Only then commit the block, final debit and drops.
        var actor = Authority.answering(world, owner);
        if (actor == null) return Status.OWNER;
        if (!allowed(world, actor, target) || pending != world.getBlockState(target)) return skip();
        var result = packed();
        if (result == null) return Status.FULL;
        var filler = quantum != null ? quantum.replacement(supply) : getItem(STONE).is(Juganism.stoneUpgrade)
                ? (cobble ? net.minecraft.world.level.block.Blocks.COBBLESTONE
                          : net.minecraft.world.level.block.Blocks.STONE).defaultBlockState()
                : OreDrilling.filler(pending);
        if (filler == pending || !world.setBlock(target, filler, Block.UPDATE_ALL)) return skip();
        if (quantum != null && quantum.needsBlock(supply)) removeItem(QuantumMining.FILLER + supply, 1);
        energy.setAmount(energy.getAmount() - cost());
        for (int i = 0; i < OUTPUTS; i++) items.set(i, result.getItem(i));
        mined++;
        discardPlan();
        survey.advance();
        setChanged();
        return survey.done() ? Status.COMPLETE : Status.SURVEY;
    }

    private boolean fits() {
        for (int i = 0; i < OUTPUTS; i++) if (items.get(i).isEmpty() && yields.size() == 1
                && yields.getFirst().getCount() <= yields.getFirst().getMaxStackSize()) return true;
        return packed() != null;
    }

    private @Nullable SimpleContainer packed() {
        var output = new SimpleContainer(OUTPUTS);
        for (int i = 0; i < OUTPUTS; i++) output.setItem(i, items.get(i).copy());
        for (var stack : yields) if (!output.addItem(stack.copy()).isEmpty()) return null;
        return output;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        if (!visits.isEmpty()) out.store("visits", MinerRelocation.VISITS, visits);
        out.putInt("revision", revision);
        out.putLong("je", energy.getAmount());
        out.putBoolean("enabled", enabled);
        out.putBoolean("silk", silk);
        if (cobble) out.putBoolean("cobble", true);
        out.putInt("mined", mined);
        out.putInt("denied", denied);
        survey.write(out);
        if (pending != null) {
            out.store("target", BlockState.CODEC, pending);
            out.store("products", ItemStack.CODEC.listOf(), yields);
            out.putInt("paid", paid);
        }
    }

    @Override protected void loadAdditional(ValueInput in) {
        String panel = in.getStringOr("panel", "");
        if (!panel.isEmpty()) {
            status = Status.IDLE;
            for (var s : Status.values()) if (s.name().equals(panel)) status = s;
            return;
        }
        super.loadAdditional(in);
        visits = in.read("visits", MinerRelocation.VISITS).orElse(List.of());
        revision = in.getIntOr("revision", 0);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        energy.setAmount(in.getLongOr("je", 0));
        enabled = owner != null && in.getBooleanOr("enabled", false);
        silk = in.getBooleanOr("silk", false);
        cobble = in.getBooleanOr("cobble", false);
        mined = in.getIntOr("mined", 0);
        denied = in.getIntOr("denied", 0);
        survey.read(in);
        if (quantum != null) silk = survey.plan.on(MinerPlan.SILK);
        pending = in.read("target", BlockState.CODEC).orElse(null);
        yields = in.read("products", ItemStack.CODEC.listOf()).orElse(List.of());
        paid = Math.clamp(in.getIntOr("paid", 0), 0, TICKS - 1);
        if (pending == null || yields.isEmpty()) discardPlan();
        status = enabled ? Status.SURVEY : survey.done() ? Status.COMPLETE : Status.PAUSED;
    }
}
