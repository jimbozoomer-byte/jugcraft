package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Player gates use the loaded controller index. Never request a chunk to discover an endpoint. */
public final class TeleporterEntity extends BlockEntity implements ExtendedMenuProvider<Integer> {
    public static final long CAPACITY = 5_000_000;
    private record Channel(UUID owner, int number) {}
    private static final Map<Channel, Set<TeleporterEntity>> GATES = new HashMap<>();
    private static final Map<ServerPlayer, GlobalPos> ARRIVALS = new WeakHashMap<>();
    private final SimpleEnergyStorage power = new SimpleEnergyStorage(CAPACITY, CAPACITY, 0, this::setChanged);
    private Channel channel;

    TeleporterEntity(BlockPos pos, BlockState state) {
        super(Juganism.teleporterType, pos, state);
    }

    static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof TeleporterEntity gate) gate.join();
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof TeleporterEntity gate) gate.leave();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            GATES.clear();
            ARRIVALS.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(TeleporterEntity::checkFeet);
    }

    private void join() {
        if (channel != null && level instanceof ServerLevel && !isRemoved())
            GATES.computeIfAbsent(channel, key -> new LinkedHashSet<>()).add(this);
    }

    private void leave() {
        var set = GATES.get(channel);
        if (set != null && set.remove(this) && set.isEmpty()) GATES.remove(channel);
    }

    public SimpleEnergyStorage energy() { return power; }
    int frequency() { return channel == null ? 0 : channel.number(); }

    boolean assign(ServerPlayer player) {
        if (!Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
        if (channel == null) {
            channel = new Channel(player.getUUID(), 0);
            join();
            setChanged();
        }
        return channel.owner().equals(player.getUUID());
    }

    void tune(int number) {
        if (channel == null || number < 0 || number >= 16 || number == frequency()) return;
        leave();
        channel = new Channel(channel.owner(), number);
        join();
        setChanged();
    }

    boolean allows(Player player) {
        return channel != null && channel.owner().equals(player.getUUID()) && player.level() == level
                && Container.stillValidBlockEntity(this, player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }

    private boolean usable(ServerLevel world) {
        return channel != null && !isRemoved() && world.hasChunkAt(worldPosition)
                && world.getBlockEntity(worldPosition) == this && world.getWorldBorder().isWithinBounds(worldPosition)
                && LandRegistry.mayBuildFor(channel.owner(), world, worldPosition)
                && !TownProtection.shieldsBlock(world, worldPosition);
    }

    private boolean column(ServerLevel world, Direction side) {
        var foot = worldPosition.relative(side);
        if (!world.hasChunkAt(foot)) return false;
        for (int y = 0; y <= 3; y++)
            if (!world.getBlockState(foot.above(y)).is(Juganism.teleporterFrame)) return false;
        return true;
    }

    Direction.@Nullable Axis frame() {
        if (!(level instanceof ServerLevel world) || !usable(world)
                || !world.getBlockState(worldPosition.above(3)).is(Juganism.teleporterFrame)
                || !world.getBlockState(worldPosition.above()).isAir()
                || !world.getBlockState(worldPosition.above(2)).isAir()) return null;
        if (column(world, Direction.WEST) && column(world, Direction.EAST)) return Direction.Axis.X;
        if (column(world, Direction.NORTH) && column(world, Direction.SOUTH)) return Direction.Axis.Z;
        return null;
    }

    record Route(TeleporterEntity gate, long cost) {
        GlobalPos at() { return GlobalPos.of(gate.level.dimension(), gate.worldPosition); }
    }

    static void markArrival(ServerPlayer player, GlobalPos gate) { ARRIVALS.put(player, gate); }

    static int channels(ServerPlayer player) {
        int mask = 0;
        for (int i = 0; i < 16; i++) {
            var entries = GATES.get(new Channel(player.getUUID(), i));
            if (entries != null && !entries.isEmpty()) mask |= 1 << i;
        }
        return mask;
    }

    // Compare both positions in the dimension with the larger coordinate scale.
    static double distanceSquared(BlockPos from, double fromScale, BlockPos to, double toScale) {
        if (fromScale == toScale) return from.distSqr(to);
        double common = Math.max(fromScale, toScale);
        double dx = (from.getX() * fromScale - to.getX() * toScale) / common;
        double dz = (from.getZ() * fromScale - to.getZ() * toScale) / common;
        double dy = from.getY() - to.getY();
        return dx * dx + dy * dy + dz * dz;
    }

    static long price(double distanceSquared, boolean crossing) {
        return 1_000 + Math.round(10 * Math.sqrt(distanceSquared)) + (crossing ? 10_000 : 0);
    }

    static @Nullable Route nearest(ServerLevel origin, BlockPos at, UUID owner, int frequency,
                                   @Nullable TeleporterEntity source) {
        var set = GATES.get(new Channel(owner, frequency));
        if (set == null || !JugcraftConfig.isFeatureEnabled("machines")) return null;
        TeleporterEntity chosen = null;
        double distance = Double.MAX_VALUE;
        for (var gate : set) {
            if (gate == source || !(gate.level instanceof ServerLevel world)
                    || world.getServer() != origin.getServer() || gate.frame() == null) continue;
            if (chosen != null && chosen.level == origin && world != origin) continue;
            double next = distanceSquared(at, origin.dimensionType().coordinateScale(),
                    gate.worldPosition, world.dimensionType().coordinateScale());
            if (chosen == null || world == origin && chosen.level != origin || next < distance) {
                chosen = gate;
                distance = next;
            }
        }
        return chosen == null ? null : new Route(chosen, price(distance, chosen.level != origin));
    }

    @Nullable Route route() {
        if (frame() == null) return null;
        return nearest((ServerLevel)level, worldPosition, channel.owner(), channel.number(), this);
    }

    void showPortal(ServerLevel world) {
        var axis = frame();
        var target = axis == null ? null : nearest(world, worldPosition, channel.owner(), channel.number(), this);
        var state = getBlockState();
        var next = state.setValue(LIT, target != null && power.getAmount() >= target.cost());
        if (axis != null) next = next.setValue(HORIZONTAL_AXIS, axis);
        if (next != state) world.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
    }

    // Scale with the number of players, not an entity search at every machine.
    private static void checkFeet(MinecraftServer server) {
        if (GATES.isEmpty() || server.getTickCount() % 4 != 0 || !JugcraftConfig.isFeatureEnabled("machines")) return;
        for (var player : server.getPlayerList().getPlayers()) checkFoot(player);
    }

    static void checkFoot(ServerPlayer player) {
        var world = player.level();
        var foot = player.blockPosition().below();
        var arrival = ARRIVALS.get(player);
        if (arrival != null) {
            if (arrival.dimension().equals(world.dimension()) && arrival.pos().equals(foot)) return;
            ARRIVALS.remove(player);
        }
        if (!player.onGround() || player.isShiftKeyDown() || player.containerMenu != player.inventoryMenu
                || player.isOnPortalCooldown() || !world.hasChunkAt(foot)
                || !world.getBlockState(foot).is(Juganism.teleporter)
                || !(world.getBlockEntity(foot) instanceof TeleporterEntity source) || !source.allows(player)) return;
        var route = source.route();
        if (route != null && source.power.getAmount() >= route.cost()) travel(player, source, ItemStack.EMPTY, route);
    }

    /** Recompute the route and validate both sides at payment time, including portable menu clicks. */
    static boolean travel(ServerPlayer player, @Nullable TeleporterEntity source, ItemStack remote, Route quote) {
        if (quote == null || player.isPassenger() || player.isVehicle() || player.isSleeping() || player.isSpectator()
                || !player.isAlive() || player.isChangingDimension() || player.isOnPortalCooldown()) return false;
        var world = player.level();
        Route actual;
        if (source == null) {
            if (!remote.is(Juganism.portableTeleporter) || remote != player.getMainHandItem() && remote != player.getOffhandItem()
                    || Chargeable.energy(remote) < quote.cost()) return false;
            actual = nearest(world, player.blockPosition(), player.getUUID(),
                    remote.getOrDefault(Juganism.teleporterFrequency, 0), null);
        } else {
            if (!source.allows(player) || source.power.getAmount() < quote.cost()) return false;
            actual = source.route();
        }
        if (!quote.equals(actual)) return false;
        var endpoint = quote.gate();
        var destination = (ServerLevel)endpoint.level;
        var pos = endpoint.worldPosition.above();
        var spot = Vec3.atBottomCenterOf(pos);
        if (!Juganism.canModify(player, destination, pos.below(), Direction.UP, ItemStack.EMPTY)
                || !Juganism.canModify(player, destination, pos, Direction.UP, ItemStack.EMPTY)
                || !Juganism.canModify(player, destination, pos.above(), Direction.UP, ItemStack.EMPTY)
                || !destination.noCollision(player, player.getBoundingBox().move(spot.subtract(player.position())))) return false;
        var origin = player.blockPosition();
        if (!player.teleportTo(destination, spot.x, spot.y, spot.z, Set.of(), player.getYRot(), player.getXRot(), true))
            return false;
        if (source == null) {
            Chargeable.drain(remote, quote.cost());
            player.getInventory().setChanged();
        } else {
            source.power.setAmount(source.power.getAmount() - quote.cost());
            source.setChanged();
        }
        player.fallDistance = 0;
        player.setPortalCooldown(20);
        ARRIVALS.put(player, quote.at());
        float depart = .65F * (source == null ? 1 : MufflingUpgrade.volume(source.getBlockState()));
        float arrive = .65F * MufflingUpgrade.volume(endpoint.getBlockState());
        if (depart > 0) world.playSound(null, origin, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, depart, 1.1F);
        if (arrive > 0) destination.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, arrive, 1.1F);
        return true;
    }

    @Override public Component getDisplayName() { return Juganism.teleporter.getName(); }
    @Override public Integer getScreenOpeningData(ServerPlayer player) { return 0; }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return allows(player) ? new TeleporterMenu(id, inventory, this, 0) : null;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("je", power.getAmount());
        if (channel != null) {
            out.store("owner", UUIDUtil.CODEC, channel.owner());
            out.putInt("frequency", frequency());
        }
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        if (level instanceof ServerLevel) leave();
        channel = in.read("owner", UUIDUtil.CODEC)
                .map(id -> new Channel(id, Math.clamp(in.getIntOr("frequency", 0), 0, 15))).orElse(null);
        power.setAmount(Math.clamp(in.getLongOr("je", 0), 0L, CAPACITY));
        join();
    }
}
