package io.github.jimbozoomer.jugcraft.logistics;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Moves items through connected item pipes, like the energy and fluid networks: pipes are passive,
 * pushers (extractors, machines set to eject) offer items, and the network hands them to the
 * inventories it touches. Items arrive instantly; the pushers limit the rate.
 *
 * <p>Routing: an item goes first to a sorter whose filter matches it, then to any other inventory,
 * taking turns between inventories so no single one fills first. Sorters whose filter does not match
 * refuse it. If nothing accepts an item, it stays where it was.
 *
 * <p>Networks are found by a bounded search, cached per level, and rebuilt when a pipe or its
 * neighbours change.
 */
public final class ItemNetworks {
	/** Hard cap on pipes in one network. */
	public static final int MAX_PIPES = 1024;

	private static final Map<Level, Map<BlockPos, Network>> CACHE = new WeakHashMap<>();

	private ItemNetworks() {
	}

	public static void invalidate(Level level) {
		CACHE.remove(level);
	}

	/**
	 * Pushes up to {@code maxItems} from {@code source} out of one side of {@code pos}: into a pipe
	 * network, or straight into an adjacent inventory. {@code exclude} lists inventories that must not
	 * receive (the one the items came from). Returns the number of items moved.
	 */
	public static long push(Level level, BlockPos pos, Direction side, Storage<ItemVariant> source, long maxItems, Set<BlockPos> exclude) {
		if (maxItems <= 0) {
			return 0;
		}
		BlockPos neighbor = pos.relative(side);
            if (!level.hasChunkAt(neighbor)) return 0;
            if (!ClaimTransfers.allowed(level, pos, neighbor) || !io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments.openEdge(level, pos, side)) return 0;
		if (level.getBlockState(neighbor).getBlock() instanceof ItemPipeBlock pipe) {
            if (!pipe.allowsTravel(level, neighbor, side.getOpposite())) return 0;
			return network(level, neighbor).distribute(level, source, maxItems, exclude, pos);
		}
		if (exclude.contains(neighbor)) {
			return 0;
		}
		Storage<ItemVariant> target = ItemStorage.SIDED.find(level, neighbor, side.getOpposite());
		return target == null ? 0 : StorageUtil.move(source, target, variant -> true, maxItems, null);
	}


    /** Restrict one push to a server-selected item. Route colors travel with the push, never the stack. */
    public static long pushSorted(Level level, BlockPos pos, Direction side, Storage<ItemVariant> source,
                                  BlockPos inventory, ItemVariant resource, int color, int turn, long limit) {
        return pushSorted(level, pos, side, source, inventory, resource, color, turn, limit, null);
    }

    /** Join all deliveries in one batch, including restrictive pipes and preferred inventories. */
    public static long pushSorted(Level level, BlockPos pos, Direction side, Storage<ItemVariant> source,
                                  BlockPos inventory, ItemVariant resource, int color, int turn, long limit,
                                  TransactionContext transaction) {
        return pushSorted(level, pos, side, source, inventory, resource, color, turn, limit, transaction, null);
    }

    /** Owner-bound devices must also authorize the pipes and destinations on each push.
     * Never cache a player's access or admit their private route to the shared topology. */
    public static long pushSorted(Level level, BlockPos pos, Direction side, Storage<ItemVariant> source,
                                  BlockPos inventory, ItemVariant resource, int color, int turn, long limit,
                                  TransactionContext transaction, Predicate<BlockPos> access) {
        BlockPos neighbor = pos.relative(side);
        if (limit <= 0 || resource.isBlank() || !level.hasChunkAt(neighbor) || !level.hasChunkAt(inventory)
                || !ClaimTransfers.allowed(level, pos, neighbor)
                || !ClaimTransfers.allowed(level, pos, inventory)
                || access != null && !access.test(neighbor)
                || !TransportAttachments.openEdge(level, pos, side)) return 0;
        int initial = TransportAttachments.routeAcross(level, pos, side, color);
        if (initial < -1) return 0;
        if (level.getBlockState(neighbor).getBlock() instanceof ItemPipeBlock pipe) {
            if (!pipe.allowsTravel(level, neighbor, side.getOpposite())) return 0;
            var route = network(level, neighbor);
            if (route.colored || initial != -1 || access != null && !route.permitted(access))
                route = Network.discover(level, neighbor, resource, initial, access);
            return route.distribute(level, source, limit, Set.of(inventory), pos, resource, turn, transaction, new Overflow());
        }
        var target = ItemStorage.SIDED.find(level, neighbor, side.getOpposite());
        if (target == null || target == source || inventory.equals(neighbor)) return 0;
        return StorageUtil.move(source, target, resource::equals, limit, transaction);
    }

	private static Network network(Level level, BlockPos pipePos) {
		Map<BlockPos, Network> networks = CACHE.computeIfAbsent(level, l -> new HashMap<>());
		Network cached = networks.get(pipePos);
		if (cached != null && cached.revision == LandRegistry.revision(level) && cached.chunks.matches(level)) {
			return cached;
		}
		Network network = Network.discover(level, pipePos);
        network.revision = LandRegistry.revision(level);
		// Directional fittings make reachability depend on the entry pipe.
		networks.put(pipePos.immutable(), network);
		if(!network.directed && !network.colored)for(var pipe:network.pipes)networks.put(pipe,network);
		return network;
	}

	private static final class Network {
		private final RouteChunks chunks = new RouteChunks();
		private final Set<BlockPos> pipes = new HashSet<>();
		private final List<Endpoint> endpoints = new ArrayList<>();
		private int turn;
        private long revision;
		private long rate = Long.MAX_VALUE;
        private long overflowRate = Long.MAX_VALUE;
		private boolean truncated;
		private boolean directed;
		private boolean colored;
		private BlockPos entry;

		static Network discover(Level level, BlockPos start) {
			return discover(level, start, null);
		}
		static Network discover(Level level, BlockPos start, ItemVariant resource) {
			return discover(level,start,resource,-1);
		}
        private boolean permitted(Predicate<BlockPos> access) {
            for (var pipe : pipes) if (!access.test(pipe)) return false;
            for (var endpoint : endpoints) if (!access.test(endpoint.pos)) return false;
            return true;
        }

        static Network discover(Level level, BlockPos start, ItemVariant resource, int initialColor) {
            return discover(level, start, resource, initialColor, null);
        }

        static Network discover(Level level, BlockPos start, ItemVariant resource, int initialColor,
                                Predicate<BlockPos> access) {
			Network network = new Network();
			network.entry = start.immutable();
			if(initialColor < -1)return network;
			ArrayDeque<Route> queue = new ArrayDeque<>();
            // Explore every ordinary path first. Once the primary queue drains, all
            // remaining destinations require crossing a restrictive segment.
            ArrayDeque<Route> overflow = new ArrayDeque<>();
            boolean secondary = false;
			Set<Route> visited = new HashSet<>();
			queue.add(new Route(start.immutable(), initialColor));
			visited.add(queue.peek());
			network.pipes.add(start.immutable());
			while (!queue.isEmpty() || !overflow.isEmpty()) {
                if (queue.isEmpty()) {
                    queue = overflow;
                    secondary = true;
                }
                Route route = queue.poll();
				BlockPos pipe = route.pos;
				if (!network.chunks.loaded(level, pipe)) continue;
				var own = level.getBlockState(pipe);
				if (!(own.getBlock() instanceof ItemPipeBlock current)) continue;
				if (secondary) network.overflowRate = Math.min(network.overflowRate, current.transferLimit());
                else network.rate = Math.min(network.rate, current.transferLimit());
				network.directed |= current.directionalRouting();
				network.colored |= current.coloredRouting()||TransportAttachments.colored(level,pipe);
				int color = resource == null ? -1 : current.routeColor(level, pipe, own, resource, route.color);
				if (color < -1) continue;
				for (Direction direction : Direction.values()) {
					BlockPos next = pipe.relative(direction).immutable();
                    if (!network.chunks.loaded(level, next) || !ClaimTransfers.allowed(level, pipe, next)
                            || access != null && !access.test(next)
                            || !TransportAttachments.openEdge(level, pipe, direction)) continue;
					var neighbor = level.getBlockState(next);
					if (!current.routesTo(own, direction, neighbor) || !current.allowsTravel(level, pipe, direction)) continue;
					int crossing=resource==null?color:TransportAttachments.routeAcross(level,pipe,direction,color);
					if(crossing < -1)continue;
					if (neighbor.getBlock() instanceof ItemPipeBlock nextPipe) {
						if (!current.joins(own, neighbor) || !nextPipe.joins(neighbor, own)
                                || !nextPipe.allowsTravel(level, next, direction.getOpposite())) continue;
						Route nextRoute = new Route(next, crossing);
						if (!visited.contains(nextRoute) && visited.size() >= MAX_PIPES) { network.truncated = true; return network; }
						if (visited.add(nextRoute)) {
							network.pipes.add(next);
							if (!secondary && nextPipe.overflowOnly()) overflow.add(nextRoute);
                            else queue.add(nextRoute);
						}
					} else if (ItemStorage.SIDED.find(level, next, direction.getOpposite()) != null) {
						network.endpoints.add(new Endpoint(next, direction.getOpposite(), current.prefersAdjacentInventory(), secondary));
					}
				}
			}
			return network;
		}

		long distribute(Level level, Storage<ItemVariant> source, long budget, Set<BlockPos> exclude, BlockPos pusher) {
			return distribute(level, source, budget, exclude, pusher, null, ++turn, null, new Overflow());
		}

        long distribute(Level level, Storage<ItemVariant> source, long budget, Set<BlockPos> exclude,
                        BlockPos pusher, ItemVariant only, int rotation, TransactionContext transaction, Overflow overflow) {
			if (truncated) return 0;
			budget = Math.min(budget, rate);
			List<Storage<ItemVariant>> sorters = new ArrayList<>();
			List<Storage<ItemVariant>> preferred = new ArrayList<>();
			List<Storage<ItemVariant>> others = new ArrayList<>();
            List<Storage<ItemVariant>> fallback = new ArrayList<>();
			// Put preferred endpoints first so an ordinary alias cannot hide their priority.
			for (Endpoint endpoint : endpoints.stream().sorted(java.util.Comparator.comparing(Endpoint::overflow)
                    .thenComparing(java.util.Comparator.comparing(Endpoint::preferred).reversed())).toList()) {
                if (!level.hasChunkAt(endpoint.pos)) continue;
                if (!ClaimTransfers.allowed(level, pusher, endpoint.pos)) continue;
				if (endpoint.pos.equals(pusher) || exclude.contains(endpoint.pos)) {
					continue;
				}
				Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, endpoint.pos, endpoint.side);
				if (storage == null || storage == source || !storage.supportsInsertion()
						|| sorters.contains(storage) || preferred.contains(storage) || others.contains(storage) || fallback.contains(storage)) {
					continue;
				}
				if (endpoint.overflow) fallback.add(storage);
                else if (level.getBlockState(endpoint.pos).getBlock() instanceof ItemSorterBlock) sorters.add(storage);
                else (endpoint.preferred ? preferred : others).add(storage);
			}
			if (sorters.isEmpty() && preferred.isEmpty() && others.isEmpty() && fallback.isEmpty()) {
				return 0;
			}
            Set<ItemVariant> resources;
            if (only != null) {
                resources = Set.of(only);
            } else {
                resources = new LinkedHashSet<>();
                int examined = 0;
                for (StorageView<ItemVariant> view : source.nonEmptyViews()) {
                    if (++examined > 4096) return 0;
                    resources.add(view.getResource());
                }
            }
            long moved = 0;
            boolean overflowOnly = sorters.isEmpty() && preferred.isEmpty() && others.isEmpty();
            if (colored && only == null) {
                int initial = -1;
                for (Direction direction : Direction.values()) if (pusher.relative(direction).equals(entry)) {
                    initial = TransportAttachments.routeAcross(level, pusher, direction, -1);
                    break;
                }
                if (initial < -1) return 0;
                // The route depends on the item. All routes still share this push's overflow allowance.
                for (ItemVariant resource : resources) {
                    var path = discover(level, entry, resource, initial);
                    moved += path.distribute(level, source, budget - moved, exclude, pusher, resource,
                            rotation, transaction, overflow);
                    if (moved >= budget || overflowOnly && overflow.sent >= overflowRate) break;
                }
                return moved;
            }
			for (ItemVariant resource : resources) {
				// Matching sorters first: they only accept what their filter allows.
				for (Storage<ItemVariant> sorter : sorters) {
					moved += StorageUtil.move(source, sorter, resource::equals, budget - moved, transaction);
					if (moved >= budget) {
						return moved;
					}
				}
				for(var target:preferred) {
					moved+=StorageUtil.move(source,target,resource::equals,budget-moved,transaction);
					if(moved>=budget)return moved;
				}
				for (int i = 0; i < others.size() && moved < budget; i++) {
					Storage<ItemVariant> target = others.get(Math.floorMod(rotation + i, others.size()));
					moved += StorageUtil.move(source, target, resource::equals, budget - moved, transaction);
				}
                for (int i = 0; i < fallback.size() && moved < budget && overflow.sent < overflowRate; i++) {
                    var target = fallback.get(Math.floorMod(rotation + i, fallback.size()));
                    long sent = StorageUtil.move(source, target, resource::equals,
                            Math.min(budget - moved, overflowRate - overflow.sent), transaction);
                    moved += sent;
                    overflow.sent += sent;
                }
				if (moved >= budget || overflowOnly && overflow.sent >= overflowRate) {
					return moved;
				}
			}
			return moved;
		}
	}

	private static final class Overflow { long sent; }
	private record Endpoint(BlockPos pos, Direction side, boolean preferred, boolean overflow) {
	}
	private record Route(BlockPos pos, int color) {}
}
