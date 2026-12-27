package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.space.Spaceflight;
import io.github.jimbozoomer.jugcraft.space.Suit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Server checks use at most two temporary FULL tickets. Never synchronously generate a landing. */
final class JumpLanding {
    private static final TicketType TICKET = new TicketType(220, TicketType.FLAG_LOADING);
    private static final Map<UUID, JumpLanding> ACTIVE = new HashMap<>();
    private static final List<BlockPos> COLUMNS = columns();
    private static List<BlockPos> columns() {
        var result = new ArrayList<BlockPos>();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++)
            if (x * x + z * z <= 16) result.add(new BlockPos(x, 0, z));
        result.sort(Comparator.comparingDouble(BlockPos.ZERO::distSqr));
        return List.copyOf(result);
    }

    static void register() {
        Registry.register(BuiltInRegistries.TICKET_TYPE, Jugcraft.id("quantum_landing"), TICKET);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (var search : List.copyOf(ACTIVE.values())) {
                var owner = server.getPlayerList().getPlayer(search.owner);
                if (owner == null || !(owner.containerMenu instanceof JumpMenu m) || m.search != search
                        || server.getTickCount() - search.opened >= 210) search.release();
            }
        });
    }

    private final UUID owner;
    final ServerLevel target;
    final BlockPos requested;
    private final ChunkPos chunk;
    private final boolean surface;
    int opened;
    private int checked;
    boolean exhausted;

    private JumpLanding(ServerPlayer player, ServerLevel target, BlockPos at, boolean surface) {
        owner = player.getUUID();
        this.target = target;
        requested = at;
        chunk = ChunkPos.containing(at);
        this.surface = surface;
        opened = target.getServer().getTickCount();
    }

    static @Nullable JumpLanding open(ServerPlayer player, ServerLevel target, BlockPos at, boolean surface) {
        if (ACTIVE.size() >= 2 || ACTIVE.containsKey(player.getUUID())) return null;
        var search = new JumpLanding(player, target, at, surface);
        ACTIVE.put(search.owner, search);
        search.hold();
        return search;
    }

    boolean live() { return ACTIVE.get(owner) == this; }
    void refresh() { opened = target.getServer().getTickCount(); hold(); }
    void hold() { target.getChunkSource().addTicketWithRadius(TICKET, chunk, 0); }
    void release() {
        if (!ACTIVE.remove(owner, this)) return;
        for (var other : ACTIVE.values()) if (target == other.target && chunk.equals(other.chunk)) return;
        target.getChunkSource().removeTicketWithRadius(TICKET, chunk, 0);
    }

    private static boolean listed(String option, ResourceKey<Level> dimension) {
        var id = dimension.identifier().toString();
        for (var entry : JugcraftConfig.textOption("juganism.quantum_" + option).split(","))
            if (entry.strip().equals(id)) return true;
        return false;
    }

    static boolean allowed(ServerLevel from, ServerLevel to, boolean gate) {
        String mode = JugcraftConfig.textOption("juganism.quantum_travel");
        if (listed("blocked", from.dimension()) || listed("blocked", to.dimension())) return false;
        if (gate) return mode.equals("all") || mode.equals("gates");
        return mode.equals("all") && listed("coordinates", from.dimension()) && listed("coordinates", to.dimension());
    }

    static boolean prepared(ServerPlayer player, ServerLevel to) {
        return !Spaceflight.vacuum(to) || player.isCreative()
                || Suit.sealed(player) && Suit.air(player.getItemBySlot(EquipmentSlot.CHEST)) >= 120;
    }

    static boolean inside(ServerLevel level, BlockPos at) {
        return at.getY() > level.getMinY() && at.getY() < level.getMaxY()
                && (!level.dimensionType().hasCeiling() || at.getY() + 1 < level.getMinY() + level.dimensionType().logicalHeight())
                && level.isInWorldBounds(at) && level.getWorldBorder().isWithinBounds(at);
    }

    private static boolean access(ServerPlayer actor, ServerLevel level, BlockPos pos) {
        for (int i = -1; i <= 1; i++)
            if (!Juganism.canModify(actor, level, pos.above(i), Direction.UP, ItemStack.EMPTY)) return false;
        return true;
    }

    static boolean safe(ServerPlayer player, ServerLevel level, BlockPos at, boolean gate) {
        if (!inside(level, at) || level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null
                || !level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) return false;
        var below = at.below();
        var floor = level.getBlockState(below);
        if (gate) {
            if (!floor.is(Juganism.teleporter)) return false;
        } else if (floor.isAir() || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS)
                || floor.is(Blocks.POWDER_SNOW) || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)
                || floor.is(Juganism.teleporter) || !floor.getFluidState().isEmpty()
                || !floor.isFaceSturdy(level, below, Direction.UP)) return false;
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(at));
        return level.getWorldBorder().isWithinBounds(box) && access(player, level, at)
                && level.noCollision(player, box) && level.isUnobstructed(player, net.minecraft.world.phys.shapes.Shapes.create(box));
    }

    // Exact requested height first, then alternate up/down. Surface skips fluids and the Nether roof.
    @Nullable BlockPos step(ServerPlayer player) {
        if (!live() || exhausted || target.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null) return null;
        boolean ceiling = target.dimensionType().hasCeiling();
        int count = surface ? ceiling ? Math.min(256, target.dimensionType().logicalHeight()) : 1 : 65;
        int maximum = COLUMNS.size() * count;
        for (int budget = 256; budget > 0 && checked < maximum; budget--) {
            int index = checked++;
            var offset = COLUMNS.get(surface ? index / count : index % COLUMNS.size());
            int x = requested.getX() + offset.getX(), z = requested.getZ() + offset.getZ();
            if (target.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) continue;
            int n = index / COLUMNS.size();
            int y = !surface ? requested.getY() + ((n & 1) == 1 ? (n + 1) / 2 : -n / 2)
                    : ceiling ? target.getMinY() + target.dimensionType().logicalHeight() - 2 - index % count
                    : target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var at = new BlockPos(x, y, z);
            if (safe(player, target, at, false)) return at;
        }
        exhausted = checked == maximum;
        return null;
    }
}
