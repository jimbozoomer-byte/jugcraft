package io.github.jimbozoomer.jugcraft.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Jugs: the town's credit, a whole number per player kept by the server (data/jugcraft_jugs.dat in the Overworld).
 * There is no Jug item: players see and spend their Jugs at the town's shops and send them to each other at its ATMs.
 * Only the server changes a balance, and never below zero or above {@link TownShops#maxBalance}.
 */
public final class Jugs {
	private Jugs() {
	}

	public static Data data(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(Data.TYPE);
	}

	public static long balance(MinecraftServer server, UUID player) {
		return data(server).balance(player);
	}

	/** Adds Jugs (capped at the maximum balance); returns the new balance. */
	public static long add(MinecraftServer server, UUID player, long amount) {
		return data(server).add(player, amount);
	}

	/** Takes Jugs if the player has that many; false (and nothing taken) otherwise. */
	public static boolean take(MinecraftServer server, UUID player, long amount) {
		return data(server).take(player, amount);
	}

	/**
	 * Moves Jugs from one player to another; false if the amount is not positive, the sender lacks it, they are the same
	 * player, or the recipient's balance would pass the maximum.
	 */
	public static boolean transfer(MinecraftServer server, UUID from, UUID to, long amount) {
		Data data = data(server);
		if (amount <= 0 || from.equals(to) || data.balance(from) < amount
				|| data.balance(to) + amount > TownShops.get().maxBalance) {
			return false;
		}
		data.take(from, amount);
		data.add(to, amount);
		return true;
	}

	public static final class Data extends SavedData {
		public static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).fieldOf("balances").forGetter(d -> d.balances),
                Codec.unboundedMap(Codec.STRING, TownCommissions.Delivery.CODEC).optionalFieldOf("civic", Map.of()).forGetter(d -> d.civic),
                MarketDirectory.DeliveryNews.CODEC.listOf().optionalFieldOf("market_news",java.util.List.of()).forGetter(d->d.marketNews),
                ApartmentBook.CODEC.optionalFieldOf("apartments").forGetter(d -> java.util.Optional.of(d.apartments)),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC,net.minecraft.core.BlockPos.CODEC.listOf()).optionalFieldOf("reclaim_locations",Map.of()).forGetter(d->d.reclaimLocations),
                WesternTradeBook.CODEC.optionalFieldOf("western_business").forGetter(d -> java.util.Optional.of(d.business)),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING).optionalFieldOf("grave_payments", Map.of()).forGetter(d -> d.gravePayments))
				.apply(i, Data::new));
		static final SavedDataType<Data> TYPE = new SavedDataType<>(Jugcraft.id("jugs"), Data::new, CODEC, null);

		private final Map<UUID, Long> balances = new HashMap<>();
        final Map<String, TownCommissions.Delivery> civic = new HashMap<>();
        final java.util.List<MarketDirectory.DeliveryNews> marketNews = new java.util.ArrayList<>();
        final ApartmentBook apartments;
        final WesternTradeBook business;
        // One recent receipt per payer, saved in the same record as the debit.
        private final Map<UUID,String> gravePayments = new HashMap<>();

        public boolean paidForGrave(UUID owner, UUID receipt) {
            return receipt.toString().equals(gravePayments.get(owner));
        }

        public boolean payForGrave(UUID owner, UUID receipt, long fee) {
            if (paidForGrave(owner, receipt)) return true;
            if (!take(owner, fee)) return false;
            gravePayments.put(owner, receipt.toString());
            setDirty();
            return true;
        }
        final Map<UUID,java.util.List<net.minecraft.core.BlockPos>> reclaimLocations = new HashMap<>();

		Data() {
			apartments = new ApartmentBook();
            business = new WesternTradeBook();
		}

		Data(Map<UUID, Long> saved, Map<String, TownCommissions.Delivery> civic, java.util.List<MarketDirectory.DeliveryNews> news, java.util.Optional<ApartmentBook> apartments,
                Map<UUID,java.util.List<net.minecraft.core.BlockPos>> reclaimLocations, java.util.Optional<WesternTradeBook> business, Map<UUID,String> gravePayments) {
            this.gravePayments.putAll(gravePayments);
            this.marketNews.addAll(news.stream().limit(6).toList());
            this.business = business.orElseGet(WesternTradeBook::new);
            this.reclaimLocations.putAll(reclaimLocations);
            this.apartments = apartments.orElseGet(ApartmentBook::new);
            this.civic.putAll(civic);
			saved.forEach((player, balance) -> {
				if (balance > 0) {
					balances.put(player, Math.min(balance, TownShops.get().maxBalance));
				}
			});
		}

		public long balance(UUID player) {
			return balances.getOrDefault(player, 0L);
		}

		/** Every balance, read-only (the Exchange's money supply and rich list). */
		public Map<UUID, Long> balances() {
			return java.util.Collections.unmodifiableMap(balances);
		}

		public long add(UUID player, long amount) {
			if (amount <= 0) {
				return balance(player);
			}
			long next = Math.min(TownShops.get().maxBalance, balance(player) + amount);
			balances.put(player, next);
			setDirty();
			return next;
		}

		public boolean take(UUID player, long amount) {
			long have = balance(player);
			if (amount <= 0 || have < amount) {
				return false;
			}
			if (have == amount) {
				balances.remove(player);
			} else {
				balances.put(player, have - amount);
			}
			setDirty();
			return true;
		}
	}
}
