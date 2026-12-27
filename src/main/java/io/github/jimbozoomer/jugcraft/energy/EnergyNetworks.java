package io.github.jimbozoomer.jugcraft.energy;

import io.github.jimbozoomer.jugcraft.machine.LineDispatch;
import io.github.jimbozoomer.jugcraft.logistics.RouteChunks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Moves energy through connected cables. Networks are discovered by a bounded search
 * the first time a producer pushes into a cable, cached per level, and thrown away when
 * any cable in that level is placed, removed or has a neighbor change, so idle cables
 * cost nothing and topology changes are always picked up.
 */
public final class EnergyNetworks {
	/** Hard cap on cables in one network, so a huge cable mesh cannot stall a tick. */
	public static final int MAX_CABLES = 2048;

	private static final Map<Level, Map<BlockPos, Network>> CACHE = new WeakHashMap<>();

	private EnergyNetworks() {
	}

	/** Called by cables whenever the cable layout around them may have changed. */
	public static void invalidate(Level level) {
		CACHE.remove(level);
	}

	/**
	 * Pushes energy from {@code source} out of the given sides of {@code pos}: directly into
	 * adjacent storages, or through a cable network. Returns the JE actually moved.
	 */
	public static long pushToNeighbors(Level level, BlockPos pos, EnergyStorage source, long maxAmount, Iterable<Direction> sides) {
		long moved = 0;
		List<Network> visited = null;
		sidesLoop:
		for (var iterator = sides.iterator(); iterator.hasNext();) {
			Direction side = iterator.next();
			long before=moved;
			long budget = Math.min(maxAmount - moved, source.getAmount());
			if (budget <= 0) {
				break;
			}
			BlockPos neighbor = pos.relative(side);
            if (!level.hasChunkAt(neighbor)) continue;
            if (!ClaimTransfers.allowed(level, pos, neighbor) || !io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments.openEnergyEdge(level, pos, side)) continue;
			if (level.getBlockState(neighbor).getBlock() instanceof CableBlock) {
				// A loop can touch several output faces. Count it once per push, even at a chunk boundary.
				if (visited != null) {
					for (Network prior : visited) if (prior.cables.contains(neighbor)) continue sidesLoop;
				}
				Network network = network(level, neighbor);
				if (iterator.hasNext()) {
					if (visited == null) visited = new ArrayList<>(2);
					visited.add(network);
				}
				moved += network.distribute(level, pos, source, Math.min(budget, network.rate));
			} else {
				EnergyStorage target = EnergyStorage.SIDED.find(level, neighbor, side.getOpposite());
				if (target != null) {
					moved += move(source, target, budget);
				}
			}
			LineDispatch.sent(level,pos,side,LineDispatch.CHARGE,moved-before);
		}
		return moved;
	}

	/** Moves up to {@code maxAmount} between two storages; either the whole move commits or nothing changes. */
	public static long move(EnergyStorage from, EnergyStorage to, long maxAmount) {
		if (from.transferIdentity() == to.transferIdentity() || !from.supportsExtraction() || !to.supportsInsertion() || maxAmount <= 0) {
			return 0;
		}
		// Commit immediately when the receiver accepts the entire debit. A partial
		// acceptance rolls both ends back before retrying the smaller amount.
		long amount;
		try (Transaction transaction = Transaction.openOuter()) {
			long extracted = from.extract(maxAmount, transaction);
			if (extracted <= 0) return 0;
			amount = to.insert(extracted, transaction);
			if (amount == extracted) {
				transaction.commit();
				return amount;
			}
		}
		if (amount <= 0) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			long extracted = from.extract(amount, transaction);
			if (extracted != amount || to.insert(extracted, transaction) != extracted) {
				return 0;
			}
			transaction.commit();
			return extracted;
		}
	}

	/**
	 * The network through this cable as a terminal reads it: how many cables, the rate its slowest cable sets, and
	 * every face of a storage that touches it (one storage may touch it at several faces).
	 */
	public static View view(Level level, BlockPos cablePos) {
		Network network = network(level, cablePos);
		return new View(network.cables.size(), network.rate, List.copyOf(network.endpoints));
	}

	/** See {@link #view}. */
	public record View(int cables, long rate, List<Endpoint> endpoints) {
	}

	private static Network network(Level level, BlockPos cablePos) {
		Map<BlockPos, Network> networks = CACHE.computeIfAbsent(level, l -> new HashMap<>());
		Network cached = networks.get(cablePos);
		if (cached != null && cached.revision == LandRegistry.revision(level) && cached.chunks.matches(level)) {
			return cached;
		}
		Network network = Network.discover(level, cablePos);
        network.revision = LandRegistry.revision(level);
		for (BlockPos cable : network.cables) {
			networks.put(cable, network);
		}
		return network;
	}

	/** A connected set of cables and the storages touching them. */
	private static final class Network {
		private final Set<BlockPos> cables = new HashSet<>();
		private final List<Endpoint> endpoints = new ArrayList<>();
        private final List<BlockPos> observers = new ArrayList<>();
		// Every cable and endpoint plus missing neighbors. An edge can reopen
		// without a block update when the other half of a line loads.
		private final RouteChunks chunks = new RouteChunks();
		/** JE per push: the slowest cable tier in the network sets it. */
		private long rate = Long.MAX_VALUE;
        private long revision;

		static Network discover(Level level, BlockPos start) {
			Network network = new Network();
            if (!network.chunks.loaded(level, start) || !(level.getBlockState(start).getBlock() instanceof CableBlock first)
                    || !first.conducts(level.getBlockState(start))) { network.rate = 0; return network; }
			ArrayDeque<BlockPos> queue = new ArrayDeque<>();
			queue.add(start.immutable());
			network.cables.add(start.immutable());

			while (!queue.isEmpty()) {
				BlockPos cable = queue.poll();
				if (level.getBlockState(cable).getBlock() instanceof CableBlock block) {
					network.rate = Math.min(network.rate, block.transferRate(level.getBlockState(cable)));
                    if (block.observesTransfers()) network.observers.add(cable);
				}
				for (Direction direction : Direction.values()) {
					BlockPos next = cable.relative(direction).immutable();
					if (!network.chunks.loaded(level, next)) continue;
                    if (!ClaimTransfers.allowed(level, cable, next) || !io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments.openEnergyEdge(level, cable, direction)) continue;
					if (level.getBlockState(next).getBlock() instanceof CableBlock candidate) {
                        if (!candidate.conducts(level.getBlockState(next))) continue;
                        if (!network.cables.contains(next) && network.cables.size() >= MAX_CABLES) {
                            network.endpoints.clear(); network.observers.clear(); network.rate = 0; return network;
                        }
						if (network.cables.add(next)) {
							queue.add(next);
						}
					} else if (EnergyStorage.SIDED.find(level, next, direction.getOpposite()) != null) {
						network.endpoints.add(new Endpoint(next, direction.getOpposite()));
					}
				}
			}
			return network;
		}

		/** Splits energy evenly across every storage that can accept it (each counted once), except the source. */
		long distribute(Level level, BlockPos sourcePos, EnergyStorage source, long budget) {
			if (budget <= 0 || endpoints.isEmpty()) return 0;
			List<EnergyStorage> receivers = null;
			Set<Object> identities = null;
			Object sourceIdentity = source.transferIdentity();
			for (Endpoint endpoint : endpoints) {
				if (endpoint.pos.equals(sourcePos) || !ClaimTransfers.allowed(level, sourcePos, endpoint.pos)) continue;
				EnergyStorage storage = EnergyStorage.SIDED.find(level, endpoint.pos, endpoint.side);
				if (storage == null || !storage.supportsInsertion() || storage.getAmount() >= storage.getCapacity()) continue;
				Object identity = storage.transferIdentity();
				if (identity == sourceIdentity) continue;
				// Full networks are common at idle. Only allocate bookkeeping if there is work.
				if (receivers == null) {
					receivers = new ArrayList<>();
					identities = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
				}
				if (identities.add(identity)) receivers.add(storage);
			}
			if (receivers == null) return 0;

			long moved = 0;
			// Stable priority groups, each with one fair share and one bounded spill pass.
			List<EnergyStorage> group = new ArrayList<>();
			for (int priority = 1; priority >= -1 && moved < budget; priority--) {
				group.clear();
				for (EnergyStorage receiver : receivers) {
					if (Math.clamp(receiver.chargePriority(), -1, 1) == priority) group.add(receiver);
				}
				if (group.isEmpty()) continue;
				long share = Math.max(1, (budget - moved) / group.size());
				int ready = 0;
				for (int i = 0; i < group.size() && moved < budget; i++) {
					EnergyStorage receiver = group.get(i);
					long offer = Math.min(share, budget - moved);
					long accepted = move(source, receiver, offer);
					moved += accepted;
					// Compact in place. Full or throttled receivers cannot use another share.
					if (accepted == offer && moved < budget && receiver.getAmount() < receiver.getCapacity()) {
						group.set(ready++, receiver);
					}
				}
				for (int i = 0; i < ready && moved < budget; i++) {
					moved += move(source, group.get(i), Math.ceilDiv(budget - moved, ready - i));
				}
			}
			if (moved > 0) for (BlockPos pos : observers) {
                if (level.hasChunkAt(pos) && level.getBlockState(pos).getBlock() instanceof CableBlock block) block.onEnergyTransferred(level, pos, moved);
            }
			return moved;
		}
	}

	/** A storage's face touching a cable network: the storage's block and the side the cable meets. */
	public record Endpoint(BlockPos pos, Direction side) {
	}
}
