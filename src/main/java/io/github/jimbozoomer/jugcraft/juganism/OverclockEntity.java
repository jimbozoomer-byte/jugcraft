package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.Arrays;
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
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockTarget.Reason;

public final class OverclockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    record Settings(int speed, int mask, int redstone, int radius, int low, int high, boolean blacklist, List<String> filters) {
        static final Codec<Settings> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.intRange(16, 1024).fieldOf("speed").forGetter(Settings::speed),
                Codec.intRange(0, 63).fieldOf("mask").forGetter(Settings::mask),
                Codec.intRange(0, 2).fieldOf("signal").forGetter(Settings::redstone),
                Codec.intRange(1, 18).fieldOf("radius").forGetter(Settings::radius),
                Codec.intRange(-18, 18).fieldOf("low").forGetter(Settings::low),
                Codec.intRange(-18, 18).fieldOf("high").forGetter(Settings::high),
                Codec.BOOL.fieldOf("blacklist").forGetter(Settings::blacklist),
                Codec.string(1, 100).listOf(0, 64).fieldOf("filters").forGetter(Settings::filters)
        ).apply(b, Settings::new));
    }

    private static final Direction[] SIDES = Direction.values();
    final OverclockBlock.Tier tier;
    final @Nullable OverclockZone zone;
    final SimpleEnergyStorage energy;
    final SimpleContainer equipment = new SimpleContainer(1) {
        @Override public void setChanged() {
            super.setChanged();
            changed();
        }
    };
    @Nullable UUID owner;
    final Reason[] faces = new Reason[6];
    Reason status = Reason.EMPTY;
    int speed, maximum, mask, redstone, active, paid, offset;
    private int last = -1;
    private boolean ticking;
    boolean growing;

    OverclockEntity(BlockPos pos, BlockState state) {
        super(Juganism.clockType, pos, state);
        tier = ((OverclockBlock)state.getBlock()).tier;
        zone = tier.zone() ? new OverclockZone() : null;
        maximum = tier.speed;
        speed = tier.initial();
        energy = new SimpleEnergyStorage(tier.capacity, tier.capacity, 0, this::changed);
        Arrays.fill(faces, Reason.EMPTY);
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

    void wake() {
        if (!ticking && !isRemoved() && level instanceof ServerLevel world)
            world.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }
    void changed() { setChanged(); wake(); }

    private void charge(ServerLevel world) {
        var battery = equipment.getItem(0);
        long amount = Math.min(Chargeable.energy(battery), tier.capacity - energy.getAmount());
        if (amount > 0 && battery.getItem() instanceof EnergyItems.Reservoir && Chargeable.drain(battery, amount)) {
            energy.setAmount(energy.getAmount() + amount);
            setChanged();
        }
        if (zone != null && zone.running && zone.frequency >= 0 && energy.getAmount() < tier.capacity) {
            var link = QuantumStore.get(world).peek(new QuantumStore.Key(owner, zone.frequency));
            if (link != null && !link.sending)
                EnergyNetworks.move(link.power, energy, tier.capacity - energy.getAmount());
        }
    }

    private boolean frame(ServerLevel world) {
        var shape = OverclockBlock.Zone.SHELL.shape();
        var front = getBlockState().getValue(HORIZONTAL_FACING);
        for (int i = 1; i < shape.size(); i++) {
            var pos = shape.partPos(worldPosition, front, i);
            if (!world.hasChunkAt(pos)) return false;
            var state = world.getBlockState(pos);
            if (!state.is(tier.block()) || state.getValue(DigitalMinerBlock.PART) != i
                    || state.getValue(HORIZONTAL_FACING) != front) return false;
        }
        return true;
    }

    private Reason run(ServerLevel world) {
        var budget = OverclockBudget.get(world.getServer());
        maximum = zone == null ? Math.min(tier.speed, budget.speed) : budget.zoneSpeed;
        if (!JugcraftConfig.isFeatureEnabled("machines") || maximum < 16 || !budget.enabled) return Reason.DISABLED;
        if (owner == null || !LandRegistry.mayBuildFor(owner, world, worldPosition)
                || !ClaimTransfers.allowed(world, worldPosition, worldPosition)) return Reason.CLAIM;
        if (zone != null && !frame(world)) return Reason.FRAME;
        if (redstone != 0 && world.hasNeighborSignal(worldPosition) != (redstone == 1)) return Reason.STOP;
        charge(world);
        if (zone != null) {
            zone.beginRound();
            return zone.step(world, this, budget);
        }
        Reason reason = Reason.EMPTY;
        for (int i = 0; i < SIDES.length; i++) {
            var side = SIDES[(offset + i) % SIDES.length];
            var pos = worldPosition.relative(side);
            Reason result;
            if ((mask & 1 << side.ordinal()) != 0) result = Reason.OFF;
            else if (!world.hasChunkAt(pos)) result = Reason.UNLOADED;
            else result = OverclockTarget.serve(world, this, pos, world.getBlockState(pos), budget, Math.min(speed, maximum));
            faces[side.ordinal()] = result;
            if (result == Reason.ACTIVE) active++;
            else if (result != Reason.OFF && result != Reason.EMPTY
                    && (result != Reason.SKIP || reason == Reason.EMPTY)) reason = result;
        }
        offset = (offset + 1) % SIDES.length;
        return active > 0 ? Reason.ACTIVE : reason;
    }

    void tick(ServerLevel world) {
        int now = world.getServer().getTickCount();
        if (isRemoved() || ticking || last == now) return;
        last = now;
        ticking = true;
        try {
            paid = active = 0;
            growing = false;
            Arrays.fill(faces, Reason.EMPTY);
            status = run(world);
            var state = getBlockState();
            if (!isRemoved() && state.getValue(LIT) != (active > 0))
                world.setBlock(worldPosition, state.setValue(LIT, active > 0), Block.UPDATE_CLIENTS);
            // Growth odds are per tick, including misses. Poll parked machines less often.
            int delay = growing ? 1 : switch (status) {
                case ACTIVE, LIMIT, SEEK -> 1;
                case IDLE, DISABLED, FRAME, FILTER, CLAIM, EMPTY, SKIP, STOP -> 20;
                default -> 4;
            };
            if (!isRemoved()) world.scheduleTick(worldPosition, state.getBlock(), delay);
        } finally { ticking = false; }
    }

    private Settings settings() {
        return new Settings(speed, mask, redstone, zone == null ? 16 : zone.radius,
                zone == null ? -16 : zone.low, zone == null ? 16 : zone.high,
                zone != null && zone.blacklist,
                zone == null ? List.of() : zone.filters.stream().map(OverclockZone.Filter::text).toList());
    }
    private void restore(Settings s) {
        speed = Math.min(tier.speed, OverclockBudget.floor(s.speed));
        mask = s.mask;
        redstone = s.redstone;
        if (zone == null) return;
        zone.clear();
        zone.radius = s.radius;
        zone.low = Math.clamp(s.low, -s.radius, s.radius);
        zone.high = Math.clamp(s.high, zone.low, s.radius);
        zone.blacklist = s.blacklist;
        zone.filters.clear();
        for (String name : s.filters) {
            var entry = OverclockZone.Filter.parse(name);
            if (entry != null && !zone.filters.contains(entry)) zone.filters.add(entry);
        }
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        ContainerHelper.saveAllItems(out, equipment.getItems());
        out.putLong("je", energy.getAmount());
        out.store("clock", Settings.CODEC, settings());
        if (zone != null) {
            out.putInt("channel", zone.frequency);
            out.putBoolean("running", zone.running);
        }
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        ContainerHelper.loadAllItems(in, equipment.getItems());
        energy.setAmount(in.getLongOr("je", 0));
        in.read("clock", Settings.CODEC).ifPresent(this::restore);
        if (zone != null) {
            zone.frequency = Math.clamp(in.getIntOr("channel", -1), -1, 15);
            zone.running = owner != null && in.getBooleanOr("running", false);
        }
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.clockSettings, settings());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        if (!equipment.isEmpty()) builder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(equipment.getItems()));
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var panel = components.get(Juganism.clockSettings);
        if (panel != null) restore(panel);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(equipment.getItems());
    }
    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer actor) { return worldPosition; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return player instanceof ServerPlayer actor && permits(actor)
                ? new OverclockMenu(id, inventory, worldPosition, this) : null;
    }
}
