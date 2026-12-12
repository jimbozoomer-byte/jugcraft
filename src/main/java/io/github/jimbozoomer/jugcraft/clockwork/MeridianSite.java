package io.github.jimbozoomer.jugcraft.clockwork;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Shared first-visit construction for the two rooms beyond the market. */
final class MeridianSite {
    private final BlockPos center,seal;
    private final Supplier<Map<BlockPos,BlockState>> blueprint;
    private final Predicate<ServerPlayer> waiting;
    private final Consumer<ServerPlayer> arrive;
    private final Map<ServerLevel,Build> builds=new WeakHashMap<>();

    MeridianSite(BlockPos center,BlockPos seal,Supplier<Map<BlockPos,BlockState>> blueprint,
                 Predicate<ServerPlayer> waiting,Consumer<ServerPlayer> arrive) {
        if ((center.getX()&15)!=0 || (center.getZ()&15)!=0) throw new IllegalArgumentException("Align site to chunks");
        this.center=center;
        this.seal=seal;
        this.blueprint=blueprint;
        this.waiting=waiting;
        this.arrive=arrive;
    }

    // The first crossing is staged on the server thread. No writes until the whole footprint
    // is checked. Recheck each cell when writing so even a concurrent edit survives.
    void request(ServerPlayer p) {
        var world=p.level();
        if (!world.getWorldBorder().isWithinBounds(center.offset(-31,0,-31))
                || !world.getWorldBorder().isWithinBounds(center.offset(31,0,31))) {
            Hours.tell(p,"blocked");
        } else if (world.getBlockState(seal).is(Blocks.BEDROCK)) {
            arrive.accept(p);
        } else {
            builds.computeIfAbsent(world,w->new Build()).waiting.add(p.getUUID());
            Hours.tell(p,"winding");
        }
    }

    void advance(ServerLevel world) {
        var b=builds.get(world);
        if (b==null) return;
        var players=new ArrayList<ServerPlayer>();
        b.waiting.removeIf(id->{
            var p=world.getServer().getPlayerList().getPlayer(id);
            if (p==null || !waiting.test(p)) return true;
            players.add(p);
            return false;
        });
        if (players.isEmpty()) { builds.remove(world); return; }
        Boolean done=b.step(world);
        if (done==null) return;
        builds.remove(world);
        for (var p:players) {
            if (done) arrive.accept(p);
            else Hours.tell(p,"blocked");
        }
    }

    private final class Build {
        final Set<UUID> waiting=new HashSet<>();
        int chunk;
        boolean writing;
        final Map<BlockPos,BlockState> plan=blueprint.get();
        Iterator<Map.Entry<BlockPos,BlockState>> cells;
        // null means more work next tick. Loading one chunk at a time also bounds lighting work.
        Boolean step(ServerLevel w) {
            if (!w.getBlockState(seal).isAir()) return false;
            if (chunk<16) {
                w.getChunk(((center.getX()-32)>>4)+chunk%4,((center.getZ()-32)>>4)+chunk/4);
                chunk++;
                return null;
            }
            if (cells==null) {
                cells=plan.entrySet().iterator();
            }
            for (int budget=writing?224:1024;budget>0 && cells.hasNext();budget--) {
                var e=cells.next();
                var pos=e.getKey();
                if (pos.equals(seal) || Math.abs(pos.getX()-center.getX())>31 || Math.abs(pos.getZ()-center.getZ())>31)
                    throw new IllegalStateException("Meridian plan outside checked site "+pos);
                var old=w.getBlockState(pos);
                if (old.equals(e.getValue())) continue;
                if (!old.isAir()) return false;
                if (writing && !w.setBlock(e.getKey(),e.getValue(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
            }
            if (cells.hasNext()) return null;
            if (!writing) {
                writing=true;
                cells=plan.entrySet().iterator();
                return null;
            }
            return w.setBlockAndUpdate(seal,Blocks.BEDROCK.defaultBlockState());
        }
    }

}
