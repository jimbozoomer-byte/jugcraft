package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.blueprint.BuildSite;
import io.github.jimbozoomer.jugcraft.blueprint.SurveyStakeBlockEntity;
import io.github.jimbozoomer.jugcraft.drone.BuildJobs;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.lang.ref.WeakReference;
import java.util.UUID;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Places only plain building materials into empty survey cells. A live permit is never serialized. */
public final class BlueprintBuilderEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int CAPACITY = 10_240_000, COST = 5_000, RANGE = 8;
    public static final int MATERIALS = 18, BATTERY = MATERIALS, SPEED_SLOT = 19, ENERGY_SLOT = 20;
    static final int SLOTS = 21;
    private static final int[] INPUT = IntStream.range(0, MATERIALS).toArray();
    private static final int SCAN_BUDGET = 64;
    public enum Status {
        IDLE, BUILDING, PAUSED, NO_STAKE, WRONG_OWNER, TOO_LARGE, WET_PLAN, CHANGED, AWAY, PROTECTED,
        UNLOADED, OCCUPIED, HAND_BUILD, NEED_BLOCK, NEED_POWER, RESERVED, COMPLETE, QIO_OFFLINE
    }

    public final SimpleEnergyStorage energy = new SimpleEnergyStorage(CAPACITY, 25_600, 0, this::setChanged);
    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private @Nullable UUID owner;
    // Secondary sources are opt-in. Never carry a frequency on the dropped item.
    static final int LOCAL = -1, ADJACENT = -2;
    private int source = LOCAL, linked = LOCAL;
    private record Order(WeakReference<ServerPlayer> pilot, SurveyStakeBlockEntity stake, BuildSite site, Direction facing) {}
    private @Nullable Order order;
    private Status status = Status.IDLE;
    private int cursor, total;
    private @Nullable BlockPos aim, next;
    private ItemStack requested = ItemStack.EMPTY;
    private long lastShot = -1, earliest;
    private int speed = 3;
    private int launchInterval = 3;

    public static int interval(int speed) { return speed == 1 ? 20 : speed == 2 ? 10 : 3; }
    int speed() { return speed; }
    public int launchInterval() { return launchInterval; }
    int cost() { return COST - 250 * upgrades(ENERGY_SLOT); }
    int batch() { return 1 + upgrades(SPEED_SLOT); }
    private int upgrades(int slot) {
        return accepts(slot, getItem(slot)) ? Math.min(getItem(slot).getCount(), 8) : 0;
    }
    void cycleSpeed() {
        speed = speed % 3 + 1;
        setChanged();
    }

    BlueprintBuilderEntity(BlockPos pos, BlockState state) {
        super(Juganism.blueprintBuilderType, pos, state);
    }

    public Status status() { return status; }
    public int progress() { return cursor; }
    public int total() { return total; }
    public @Nullable BlockPos aim() { return aim; }
    public long lastShot() { return lastShot; }
    @Nullable BlockPos next() { return next; }
    ItemStack requested() { return requested; }

    boolean assign(ServerPlayer actor) {
        if (actor.isSpectator() || !actor.mayBuild()) return false;
        if (owner == null) {
            owner = actor.getUUID();
            setChanged();
        }
        return owner.equals(actor.getUUID());
    }

    @Override public boolean canOpen(Player player) {
        return player.getUUID().equals(owner) && super.canOpen(player);
    }

    int source() { return source; }

    boolean link(ServerPlayer actor, ItemStack dashboard) {
        if (order != null || !dashboard.is(Juganism.portableDashboard) || !canOpen(actor) || !stillValid(actor)
                || !(level instanceof ServerLevel world) || !allowed(world, actor, worldPosition, dashboard)) return false;
        int frequency = dashboard.getOrDefault(Juganism.qioFrequency, 0);
        if (frequency < 0 || frequency >= QioFrequencies.SIZE) return false;
        source = linked = frequency;
        setChanged();
        return true;
    }

    boolean cycleSource() {
        if (order != null) return false;
        source = source == LOCAL ? ADJACENT : source == ADJACENT ? linked : LOCAL;
        setChanged();
        return true;
    }

    private boolean allowed(ServerLevel world, ServerPlayer actor, BlockPos pos, ItemStack stack) {
        return world.isInWorldBounds(pos) && world.getWorldBorder().isWithinBounds(pos)
                && ClaimTransfers.allowed(world, worldPosition, pos)
                && Juganism.canModify(actor, world, pos, Direction.UP, stack);
    }

    /** A button can request a scan, never a placement. Repeated packets cannot accelerate scheduled ticks. */
    boolean control(ServerPlayer actor, boolean start) {
        if (!(level instanceof ServerLevel world) || !canOpen(actor) || !stillValid(actor)
                || !allowed(world, actor, worldPosition, ItemStack.EMPTY)) return false;
        if (!start) {
            if (order == null) return false;
            stop(world, Status.PAUSED);
            return true;
        }
        if (order != null || world.getGameTime() < earliest) return false;
        earliest = world.getGameTime() + 2;
        next = null;
        requested = ItemStack.EMPTY;
        cursor = total = 0;
        Direction front = getBlockState().getValue(HORIZONTAL_FACING);
        for (int n = 1; n <= RANGE; n++) {
            BlockPos pos = worldPosition.relative(front, n);
            if (!world.hasChunkAt(pos)) return stop(world, Status.UNLOADED);
            if (!(world.getBlockEntity(pos) instanceof SurveyStakeBlockEntity stake)) continue;
            if (!actor.getUUID().equals(stake.owner())) return stop(world, Status.WRONG_OWNER);
            if (!allowed(world, actor, pos, ItemStack.EMPTY)) return stop(world, Status.PROTECTED);
            var plan = stake.blueprint();
            if (plan == null) return stop(world, Status.NO_STAKE);
            if (plan.large()) return stop(world, Status.TOO_LARGE);
            BuildSite site = stake.site();
            if (site == null || site.size() == 0) return stop(world, Status.NO_STAKE);
            if (site.hasFluids()) return stop(world, Status.WET_PLAN);
            total = site.size();
            order = new Order(new WeakReference<>(actor), stake, site, front);
            status = Status.BUILDING;
            lamp(world, true);
            earliest = world.getGameTime() + interval(speed);
            world.scheduleTick(worldPosition, getBlockState().getBlock(), interval(speed));
            return true;
        }
        return stop(world, Status.NO_STAKE);
    }

    private void lamp(ServerLevel world, boolean lit) {
        BlockState state = getBlockState();
        if (state.getValue(LIT) != lit)
            world.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private boolean stop(ServerLevel world, Status reason) {
        status = reason;
        order = null;
        earliest = Math.min(earliest, world.getGameTime() + 2);
        lamp(world, false);
        return true;
    }

    void step(ServerLevel world) {
        Order job = order;
        if (job == null) {
            lamp(world, false);
            return;
        }
        if (world.getGameTime() < earliest) {
            world.scheduleTick(worldPosition, getBlockState().getBlock(), (int)(earliest - world.getGameTime()));
            return;
        }
        earliest = world.getGameTime() + interval(speed);
        ServerPlayer actor = job.pilot.get();
        BlockPos origin = job.stake.getBlockPos();
        if (actor == null || actor.hasDisconnected() || !actor.isAlive() || actor.isSpectator()
                || actor.level() != world || !worldPosition.closerToCenterThan(actor.position(), 64)
                || !actor.getUUID().equals(owner)) {
            stop(world, Status.AWAY);
        } else if (job.stake.finished(job.site)) {
            cursor = total;
            stop(world, Status.COMPLETE);
        } else if (!world.hasChunkAt(origin) || world.getBlockEntity(origin) != job.stake
                || job.stake.site() != job.site || !actor.getUUID().equals(job.stake.owner())
                || getBlockState().getValue(HORIZONTAL_FACING) != job.facing) {
            stop(world, Status.CHANGED);
        } else if (!allowed(world, actor, worldPosition, ItemStack.EMPTY)
                || !allowed(world, actor, origin, ItemStack.EMPTY)) {
            stop(world, Status.PROTECTED);
        } else {
            int before = cursor;
            int budget = Math.min(total, cursor + SCAN_BUDGET);
            int shots = batch();
            for (int n = 0; n < shots && order == job && cursor < budget; n++)
                advance(world, actor, job, budget);
            // A batch has one visible trajectory and one synchronization, even at full speed.
            if (lastShot == world.getGameTime() && cursor > before) {
                launchInterval = interval(speed);
                setChanged();
                BlockState state = getBlockState();
                world.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
            }
            if (order != null) {
                if (cursor == total) stop(world, Status.COMPLETE);
                else world.scheduleTick(worldPosition, getBlockState().getBlock(), interval(speed));
            }
        }
    }

    // Copy orientation and joins, never containers, machinery, fluids, maturity, or arbitrary saved properties.
    private static boolean structural(Block block) {
        Class<?> type = block.getClass();
        return type == Block.class || type == RotatedPillarBlock.class || type == TransparentBlock.class
                || type == SlabBlock.class || type == StairBlock.class || type == WallBlock.class
                || type == IronBarsBlock.class || type == FenceBlock.class;
    }

    static boolean accepts(int slot, ItemStack stack) {
        if (slot == BATTERY) return stack.getItem() instanceof EnergyItems.Tablet;
        if (slot == SPEED_SLOT) return stack.is(Juganism.speedUpgrade);
        if (slot == ENERGY_SLOT) return stack.is(Juganism.energyUpgrade);
        return stack.getItem() instanceof BlockItem item && item.getBlock().asItem() == item
                && structural(item.getBlock()) && stack.getComponentsPatch().isEmpty();
    }

    private void advance(ServerLevel world, ServerPlayer actor, Order job, int limit) {
        BuildSite site = job.site;
        while (cursor < limit) {
            BlockPos pos = site.blockPos(cursor);
            if (!world.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                stop(world, Status.UNLOADED);
                return;
            }
            BlockState there = world.getBlockState(pos);
            if (site.matches(there, cursor)) {
                cursor++;
                continue;
            }
            next = pos;
            BlockState wanted = site.state(cursor);
            int count = wanted.getOptionalValue(SLAB_TYPE).orElse(null) == SlabType.DOUBLE ? 2 : 1;
            requested = new ItemStack(wanted.getBlock(), count);
            if (!allowed(world, actor, pos, requested)) {
                stop(world, Status.PROTECTED);
                return;
            }
            if (!there.isAir()) {
                stop(world, Status.OCCUPIED);
                return;
            }
            if (!structural(wanted.getBlock()) || wanted.hasBlockEntity() || !wanted.getFluidState().isEmpty()
                    || SurveyStakeBlockEntity.handOnly(wanted)) {
                stop(world, Status.HAND_BUILD);
                return;
            }

            Supply supply = fromSlots(this, MATERIALS, site, count);
            if (supply == null && source == ADJACENT) supply = nearby(world, actor, site, count);
            if (supply == null && source >= 0) {
                // Reopen at point of use so removed drives, changed land access and offline arrays take effect.
                var view = QioStorage.get(world).open(new QioStorage.Channel(actor.getUUID(), source));
                if (view.size() == 0) {
                    stop(world, Status.QIO_OFFLINE);
                    return;
                }
                supply = fromNetwork(view, wanted.getBlock(), count);
                var tag = site.anyOf(cursor);
                if (supply == null && tag != null) {
                    // Probe the plan's tag, never enumerate the owner's entire drive catalog.
                    for (var choice : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                        supply = fromNetwork(view, choice.value(), count);
                        if (supply != null) break;
                    }
                }
            }
            if (supply == null) {
                stop(world, Status.NEED_BLOCK);
                return;
            }
            BlockState material = BuildJobs.like(wanted, ((BlockItem) supply.sample.getItem()).getBlock());
            if (material.hasBlockEntity() || !material.getFluidState().isEmpty()
                    || !material.canSurvive(world, pos) || !allowed(world, actor, pos, supply.sample)) {
                stop(world, Status.HAND_BUILD);
                return;
            }
            if (!world.isUnobstructed(Block.updateFromNeighbourShapes(material, world, pos),
                    pos, CollisionContext.empty())) {
                stop(world, Status.OCCUPIED);
                return;
            }
            ItemStack battery = getItem(BATTERY);
            int price = cost();
            long shortfall = Math.max(0, price - energy.getAmount());
            if (shortfall > 0 && (!accepts(BATTERY, battery) || Chargeable.energy(battery) < shortfall)) {
                stop(world, Status.NEED_POWER);
                return;
            }
            if (!job.stake.placeFromBuilder(world, site, cursor, actor.getUUID(), material)) {
                stop(world, Status.RESERVED);
                return;
            }
            supply.consume.run();
            if (shortfall > 0) Chargeable.drain(battery, shortfall);
            energy.setAmount(energy.getAmount() + shortfall - price);
            cursor++;
            next = null;
            requested = ItemStack.EMPTY;
            aim = pos;
            lastShot = world.getGameTime();
            return;
        }
        next = null;
        requested = ItemStack.EMPTY;
    }

    private record Supply(ItemStack sample, Runnable consume) {}

    private @Nullable Supply fromSlots(Container store, int slots, BuildSite site, int count) {
        for (int slot = 0; slot < slots; slot++) {
            ItemStack first = store.getItem(slot);
            if (!accepts(0, first)) continue;
            Block block = ((BlockItem) first.getItem()).getBlock();
            if (!site.matches(block.defaultBlockState(), cursor)) continue;
            ItemStack second = first;
            if (first.getCount() < count) {
                for (int i = slot + 1; i < slots; i++) {
                    if (ItemStack.isSameItemSameComponents(first, store.getItem(i))) {
                        second = store.getItem(i);
                        break;
                    }
                }
                if (second == first) continue;
            }
            ItemStack last = second;
            return new Supply(first, () -> {
                first.shrink(1);
                if (count == 2) last.shrink(1);
                if (store != this) store.setChanged();
            });
        }
        return null;
    }

    private @Nullable Supply nearby(ServerLevel world, ServerPlayer actor, BuildSite site, int count) {
        for (Direction side : Direction.values()) {
            BlockPos pos = worldPosition.relative(side);
            if (!world.hasChunkAt(pos) || !allowed(world, actor, pos, ItemStack.EMPTY)) continue;
            BlockState state = world.getBlockState(pos);
            boolean barrel = state.is(Blocks.BARREL);
            if (!barrel && !(state.is(Blocks.CHEST) && state.getValue(CHEST_TYPE) == ChestType.SINGLE)) continue;
            var entity = world.getBlockEntity(pos);
            if (!(entity instanceof BarrelBlockEntity || entity instanceof ChestBlockEntity)
                    || !(entity instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box)
                    || box.getLootTable() != null || !box.canOpen(actor)) continue;
            var stock = fromSlots(box, box.getContainerSize(), site, count);
            if (stock != null) return stock;
        }
        return null;
    }

    private static @Nullable Supply fromNetwork(QioStorage.View view, Block block, int count) {
        if (!structural(block)) return null;
        ItemStack plain = new ItemStack(block);
        if (!accepts(0, plain)) return null;
        var key = ItemVariant.of(plain);
        return view.amount(key) < count ? null : new Supply(plain, () -> view.extract(key, count));
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) { return INPUT; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot < MATERIALS && accepts(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return accepts(slot, stack); }
    @Override public int getContainerSize() { return SLOTS; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override protected BlueprintBuilderMenu createMenu(int sync, Inventory player) {
        return new BlueprintBuilderMenu(sync, player, this);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (input.getBooleanOr("builderVisual", false)) {
            launchInterval = Math.clamp(input.getIntOr("interval", 3), 3, 20);
            lastShot = input.getLongOr("shot", -1);
            aim = lastShot < 0 ? null : BlockPos.of(input.getLongOr("aim", 0));
            return;
        }
        order = null;
        status = Status.IDLE;
        cursor = total = 0;
        next = aim = null;
        requested = ItemStack.EMPTY;
        lastShot = -1;
        ContainerHelper.loadAllItems(input, items);
        energy.setAmount(input.getLongOr("je", 0));
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        speed = Math.clamp(input.getIntOr("speed", 3), 1, 3);
        linked = input.getIntOr("link", LOCAL);
        if (owner == null || linked < 0 || linked >= QioFrequencies.SIZE) linked = LOCAL;
        int selection = input.getIntOr("source", LOCAL);
        source = owner != null && (selection == linked || selection == ADJACENT) ? selection : LOCAL;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putLong("je", energy.getAmount());
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        if (linked >= 0) output.putInt("link", linked);
        output.putInt("source", source);
        output.putInt("speed", speed);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putBoolean("builderVisual", true);
        if (aim != null) {
            tag.putLong("aim", aim.asLong());
            tag.putInt("interval", launchInterval);
            tag.putLong("shot", lastShot);
        }
        return tag;
    }
}
