package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Server-only quote bound to the open menu, held stack, target and a short confirmation window. */
public final class JumpMenu extends AbstractContainerMenu {
    public static final int GATE = 0, COORDS = 1, RANDOM = 2, LAST = 3, CANCEL = 4, JUMP = 5;
    private static final int HOLD = 200, RANDOM_TRIES = 8, MIN = 1000, MAX = 8000;
    public enum State {
        IDLE("Choose a destination"), SCAN("Checking terrain"), READY("Safe landing"), POWER("Need more charge"),
        EMPTY("No loaded gate on this frequency"), BLOCKED("No access to this destination"),
        BORDER("Outside the world border"), HEIGHT("Outside build height"), WAIT("Try again shortly"),
        BUSY("Two other landings are being checked"), EXPIRED("Check expired"), CHANGED("Landing changed"),
        UNSAFE("No safe landing nearby"), FAILED("Jump failed"), GEAR("Bring a sealed suit and two minutes of air"),
        DISABLED("Travel disabled here"), LOADING("Loading destination"), COOLDOWN("Wait before jumping"),
        NONE("No previous destination"), TIMEOUT("Destination timed out"), NO_RANDOM("No safe random landing"),
        RIDING("Dismount and stand up");
        public final String label;
        State(String label) { this.label = label; }
    }

    /** Only checks accept coordinates. Payment accepts the number of an existing quote. */
    public record Action(int menu, int operation, int value, int x, int y, int z, boolean surface) implements CustomPacketPayload {
        static final Type<Action> TYPE = new Type<>(Jugcraft.id("quantum_jump"));
        static final StreamCodec<RegistryFriendlyByteBuf, Action> STREAM = new StreamCodec<>() {
            @Override public Action decode(RegistryFriendlyByteBuf in) {
                return new Action(in.readVarInt(), in.readUnsignedByte(), in.readInt(),
                        in.readInt(), in.readInt(), in.readInt(), in.readBoolean());
            }
            @Override public void encode(RegistryFriendlyByteBuf out, Action a) {
                out.writeVarInt(a.menu);
                out.writeByte(a.operation);
                out.writeInt(a.value);
                out.writeInt(a.x);
                out.writeInt(a.y);
                out.writeInt(a.z);
                out.writeBoolean(a.surface);
            }
        };
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register() {
        JumpLanding.register();
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.STREAM);
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (packet, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof JumpMenu menu && menu.containerId == packet.menu()
                    && menu.stillValid(player) && (packet.operation == CANCEL || packet.operation == JUMP
                        || RateGate.allow(player, "quantum_jump_check", 4))) menu.handle(player, packet);
        });
    }

    private final Player owner;
    private final InteractionHand hand;
    private final ItemStack remote;
    private final Level origin;
    private final SimpleContainerData fields = new SimpleContainerData(35);
    private final List<ResourceKey<Level>> worlds;
    @Nullable JumpLanding search;
    private @Nullable TeleporterEntity gate;
    private @Nullable GlobalPos quote;
    private int attempts, issued, serial, lastTick = -1;
    private BlockPos center = BlockPos.ZERO;

    JumpMenu(int id, Inventory inv, int mode) {
        super(Juganism.jumpMenu, id);
        owner = inv.player;
        hand = mode == 1 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        remote = owner.getItemInHand(hand);
        origin = owner.level();
        worlds = owner instanceof ServerPlayer server ? TeleporterMenu.ordered(server.level().getServer().levelKeys()) : List.of();
        addDataSlots(fields);
        if (owner instanceof ServerPlayer server) {
            for (int i = 0; i < Math.min(128, worlds.size()); i++) {
                var target = server.level().getServer().getLevel(worlds.get(i));
                if (target != null && JumpLanding.allowed(server.level(), target, false)) {
                    int key = 26 + i / 16;
                    fields.set(key, fields.get(key) | 1 << (i % 16));
                }
            }
            fields.set(34, 1);
            fields.set(1, remote.getOrDefault(Juganism.teleporterFrequency, 0));
            fields.set(2, TeleporterEntity.channels(server));
            var memory = remote.get(Juganism.jumpMemory);
            fields.set(16, memory == null ? -1 : worlds.indexOf(memory.at().dimension()));
            if (memory != null) {
                fields.set(17, memory.channel());
                setPos(18, memory.at().pos());
            }
            fields.set(24, server.isCreative() ? 1 : 0);
            put(4, (int)Math.min(1_000_000_000, Chargeable.energy(remote)));
        }
    }

    private void put(int key, int value) {
        fields.set(key, value & 65535);
        fields.set(key + 1, value >>> 16);
    }
    private int get(int key) { return fields.get(key) & 65535 | fields.get(key + 1) << 16; }
    private void setPos(int key, BlockPos p) { put(key, p.getX()); put(key + 2, p.getY()); put(key + 4, p.getZ()); }
    private BlockPos pos(int key) { return new BlockPos(get(key), get(key + 2), get(key + 4)); }
    public boolean synced() { return fields.get(34) != 0; }
    public boolean selectable(int index) {
        return index >= 0 && index < 128 && (fields.get(26 + index / 16) & (1 << index % 16)) != 0;
    }
    public State state() { return State.values()[fields.get(0)]; }
    public int channel() { return fields.get(1); }
    public boolean listed(int channel) { return (fields.get(2) & (1 << channel)) != 0; }
    public int mode() { return fields.get(3); }
    public int charge() { return get(4); }
    public int token() { return get(6); }
    public int dim() { return fields.get(8); }
    public BlockPos at() { return pos(9); }
    public int seconds() { return fields.get(15); }
    public int lastDimension() { return fields.get(16); }
    public int lastChannel() { return fields.get(17); }
    public BlockPos lastPosition() { return pos(18); }
    public int cost(int mode) {
        return fields.get(24) != 0 ? 0 : fare(mode);
    }
    private static int fare(int mode) {
        return switch (mode) {
            case GATE -> 10_000_000;
            case RANDOM -> 250_000_000;
            default -> 500_000_000;
        };
    }
    public int attempt() { return fields.get(25); }
    private void state(State value) { fields.set(0, value.ordinal()); }
    @Override public boolean stillValid(Player player) {
        return player == owner && player.level() == origin && player.isAlive() && !player.isSpectator()
                && JugcraftConfig.isFeatureEnabled("machines") && (!(player instanceof ServerPlayer actor)
                || !actor.hasDisconnected() && remote.is(Juganism.quantumPortableTeleporter) && player.getItemInHand(hand) == remote);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public void removed(Player player) {
        clear(State.IDLE);
        super.removed(player);
    }

    private void clear(State reason) {
        if (search != null) search.release();
        search = null;
        gate = null;
        quote = null;
        put(6, 0);
        fields.set(15, 0);
        state(reason);
    }

    void handle(ServerPlayer actor, Action a) {
        if (!stillValid(actor) || actor.containerMenu != this || a.menu != containerId) return;
        if (a.operation == JUMP) {
            if (quote != null && token() != 0 && a.value == token()) jump(actor);
            return;
        }
        clear(State.IDLE);
        if (a.operation == CANCEL) return;
        var origin = actor.level();
        int mode = a.operation, value = a.value;
        BlockPos requested = new BlockPos(a.x, a.y, a.z);
        boolean surface = a.surface;
        if (mode == LAST) {
            var memory = remote.get(Juganism.jumpMemory);
            if (memory == null) { state(State.NONE); return; }
            mode = memory.channel() < 0 ? COORDS : GATE;
            value = mode == GATE ? memory.channel() : worlds.indexOf(memory.at().dimension());
            requested = memory.at().pos();
            surface = false;
        }
        if (mode < GATE || mode > RANDOM) return;
        fields.set(3, mode);
        if (mode == GATE) {
            if (value < 0 || value >= 16) return;
            fields.set(1, value);
            remote.set(Juganism.teleporterFrequency, value);
            var route = TeleporterEntity.nearest(origin, actor.blockPosition(), actor.getUUID(), value, null);
            if (route == null) { state(State.EMPTY); return; }
            gate = route.gate();
            var dest = (ServerLevel)gate.getLevel();
            var feet = gate.getBlockPos().above();
            if (!permitted(actor, dest)) return;
            if (!JumpLanding.safe(actor, dest, feet, true)) { clear(State.BLOCKED); return; }
            offer(actor, dest, feet);
            return;
        }
        var dest = mode == RANDOM ? origin : value < 0 || value >= worlds.size() ? null
                : origin.getServer().getLevel(worlds.get(value));
        if (dest == null) { state(State.DISABLED); return; }
        if (!permitted(actor, dest)) return;
        if (mode == COORDS && !selectable(value)) { state(State.DISABLED); return; }
        center = actor.blockPosition();
        attempts = 0;
        if (mode == RANDOM) {
            if (!RateGate.allow(actor, "quantum_random", 160)) { state(State.WAIT); return; }
            random(actor);
        } else {
            if (surface) requested = new BlockPos(a.x, dest.getMinY() + 2, a.z);
            if (!JumpLanding.inside(dest, requested)) {
                state(requested.getY() <= dest.getMinY() || requested.getY() >= dest.getMaxY() ? State.HEIGHT : State.BORDER);
                return;
            }
            if (!RateGate.allow(actor, "quantum_coordinates", 20)) { state(State.WAIT); return; }
            begin(actor, dest, requested, surface);
        }
    }

    private boolean permitted(ServerPlayer actor, ServerLevel target) {
        if (!JumpLanding.allowed(actor.level(), target, mode() == GATE)) { clear(State.DISABLED); return false; }
        if (!JumpLanding.prepared(actor, target)) { clear(State.GEAR); return false; }
        if (!actor.canTeleport(actor.level(), target) || !actor.mayBuild()) { clear(State.BLOCKED); return false; }
        return true;
    }

    private void random(ServerPlayer player) {
        var level = player.level();
        var rng = player.getRandom();
        while (++attempts <= RANDOM_TRIES) {
            fields.set(25, attempts);
            double angle = rng.nextDouble() * (2 * Math.PI);
            double radius = Math.sqrt((MAX * MAX - MIN * MIN) * rng.nextDouble() + MIN * MIN);
            var pos = center.offset((int)Math.round(radius * Math.cos(angle)), 0, (int)Math.round(radius * Math.sin(angle)));
            if (!JumpLanding.inside(level, pos)) continue;
            begin(player, level, pos, true);
            return;
        }
        clear(State.NO_RANDOM);
    }

    private void begin(ServerPlayer actor, ServerLevel level, BlockPos at, boolean surface) {
        search = JumpLanding.open(actor, level, at, surface);
        state(search == null ? State.BUSY : State.LOADING);
    }

    private void offer(ServerPlayer actor, ServerLevel level, BlockPos feet) {
        quote = GlobalPos.of(level.dimension(), feet);
        setPos(9, feet);
        fields.set(8, worlds.indexOf(level.dimension()));
        fields.set(15, HOLD / 20);
        issued = level.getServer().getTickCount();
        if (search != null) search.refresh();
        put(6, ++serial);
        state(Chargeable.energy(remote) >= cost(mode()) ? State.READY : State.POWER);
    }

    private void poll(ServerPlayer actor) {
        var server = actor.level().getServer();
        int now = server.getTickCount();
        if (lastTick == now) return;
        lastTick = now;
        fields.set(24, actor.isCreative() ? 1 : 0);
        put(4, (int)Math.min(1_000_000_000, Chargeable.energy(remote)));
        if (now % 20 == 0) fields.set(2, TeleporterEntity.channels(actor));
        if (quote != null) {
            int left = HOLD - (now - issued);
            if (left <= 0 || search != null && !search.live()) { clear(State.EXPIRED); return; }
            fields.set(15, (left + 19) / 20);
            if (state() == State.POWER || state() == State.READY || state() == State.COOLDOWN || state() == State.RIDING)
                state(actor.isOnPortalCooldown() ? State.COOLDOWN : actor.isPassenger() || actor.isVehicle() || actor.isSleeping()
                        ? State.RIDING : charge() < cost(mode()) ? State.POWER : State.READY);
            return;
        }
        if (search == null) return;
        if (!search.live() || now - search.opened >= HOLD) { clear(State.TIMEOUT); return; }
        var target = search.target;
        if (!permitted(actor, target)) return;
        var spot = search.step(actor);
        if (spot != null && mode() == RANDOM) {
            double x = spot.getX() - center.getX(), z = spot.getZ() - center.getZ();
            if (x * x + z * z < MIN * MIN || x * x + z * z > MAX * MAX) {
                search.exhausted = true;
                spot = null;
            }
        }
        if (spot != null) { offer(actor, target, spot); return; }
        if (search.exhausted) {
            clear(State.UNSAFE);
            if (mode() == RANDOM) random(actor);
        } else if (target.hasChunkAt(search.requested)) state(State.SCAN);
    }

    @Override public void broadcastChanges() {
        if (owner instanceof ServerPlayer actor) {
            if (stillValid(actor)) poll(actor);
            else clear(State.CHANGED);
        }
        super.broadcastChanges();
    }

    private void jump(ServerPlayer actor) {
        var from = actor.level();
        var server = from.getServer();
        var destination = server.getLevel(quote.dimension());
        var feet = quote.pos();
        if (destination == null || server.getTickCount() - issued >= HOLD || search != null && !search.live()) {
            clear(State.EXPIRED);
            return;
        }
        if (!permitted(actor, destination)) return;
        if (actor.isPassenger() || actor.isVehicle() || actor.isSleeping()) { state(State.RIDING); return; }
        if (actor.isChangingDimension() || actor.isOnPortalCooldown()) { state(State.COOLDOWN); return; }
        int fare = actor.isCreative() ? 0 : fare(mode());
        if (Chargeable.energy(remote) < fare) { state(State.POWER); return; }
        int number = -1;
        if (mode() == GATE) {
            number = remote.getOrDefault(Juganism.teleporterFrequency, 0);
            var current = TeleporterEntity.nearest(from, actor.blockPosition(), actor.getUUID(), number, null);
            if (number != channel() || current == null || gate != current.gate()) { clear(State.CHANGED); return; }
        }
        if (!JumpLanding.safe(actor, destination, feet, gate != null)) { clear(State.CHANGED); return; }
        var start = actor.blockPosition();
        var spot = Vec3.atBottomCenterOf(feet);
        var address = new JumpItem.Memory(quote, number);
        // Dimension changes can close the menu inside teleportTo. Consume the quote before transferring.
        put(6, 0);
        quote = null;
        if (!actor.teleportTo(destination, spot.x, spot.y, spot.z, Set.of(), actor.getYRot(), actor.getXRot(), true)) {
            clear(State.FAILED);
            return;
        }
        if (fare > 0) Chargeable.drain(remote, fare);
        remote.set(Juganism.jumpMemory, address);
        actor.getInventory().setChanged();
        actor.fallDistance = 0;
        actor.setPortalCooldown(20);
        if (number >= 0) TeleporterEntity.markArrival(actor, GlobalPos.of(destination.dimension(), feet.below()));
        from.playSound(null, start, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .65F, 1.1F);
        destination.playSound(null, feet, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .65F, 1.1F);
        clear(State.IDLE);
        if (actor.containerMenu == this) actor.closeContainer();
    }
}
