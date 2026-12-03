package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.pharmacology.PsychedelicPharmacy;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Three permanent shopkeepers, each with a winding key, a specialty and a separate invoice per customer. */
public final class ClockworkElf extends PathfinderMob {
    public enum Shop {
        ASTRONOMER(Direction.WEST), HOROLOGIST(Direction.EAST), HOST(Direction.SOUTH);

        final Direction side;
        public EntityType<ClockworkElf> type;
        Shop(Direction side) { this.side=side; }
        public String id() { return "meridian_" + name().toLowerCase(Locale.ROOT); }
    }

    private ClockworkElf(EntityType<? extends ClockworkElf> type,Level level) {
        super(type,level);
        setPersistenceRequired();
        setNoGravity(true);
        setNoAi(true);
    }

    static void register() {
        for (Shop shop : Shop.values()) {
            var key = ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(shop.id()));
            shop.type = Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                    EntityType.Builder.<ClockworkElf>of(ClockworkElf::new,MobCategory.MISC)
                            .sized(.78F,1.62F).eyeHeight(1.16F).noLootTable().clientTrackingRange(5).build(key));
            FabricDefaultAttributeRegistry.register(shop.type,Mob.createMobAttributes().add(Attributes.MAX_HEALTH,30));
        }
    }

    // Loading terrain for the arrival pad does not make saved entities visible yet.
    // Coalesce simultaneous arrivals and wait for all three counters before looking up UUIDs.
    private static final java.util.Set<ServerLevel> pending = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    static void requestStaff(ServerLevel level) {
        pending.add(level);
    }

    static void staff(ServerLevel level) {
        if (!pending.contains(level)) return;
        for (Shop shop : Shop.values()) {
            var pos = MeridianMarket.CENTER.relative(shop.side,12).above();
            if (!level.isPositionEntityTicking(pos)
                    || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(pos).pack())) return;
        }
        pending.remove(level);
        for (Shop shop : Shop.values()) {
            UUID id = UUID.nameUUIDFromBytes(("jugcraft:"+shop.id()).getBytes(StandardCharsets.UTF_8));
            var pos = MeridianMarket.CENTER.relative(shop.side,12).above();
            var existing = level.getEntity(id);
            if (existing != null && !(existing instanceof ClockworkElf)) continue;
            var elf = existing instanceof ClockworkElf e ? e : shop.type.create(level,EntitySpawnReason.STRUCTURE);
            if (elf==null) continue;
            float yaw = shop.side.getOpposite().toYRot();
            elf.snapTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,yaw,0);
            elf.setYBodyRot(yaw);
            elf.setYHeadRot(yaw);
            if (existing==null) {
                elf.setUUID(id);
                if (!level.addFreshEntity(elf)) pending.add(level);
            }
        }
    }

    @Override public boolean hurtServer(ServerLevel level,net.minecraft.world.damagesource.DamageSource source,float amount) {
        return false;
    }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        Counter counter = new Counter(this,p);
        if (!counter.stillValid(p)) return InteractionResult.FAIL;
        counter.openTradingScreen(p,getDisplayName(),1);
        return InteractionResult.SUCCESS;
    }

    private Shop shop() {
        for (Shop s : Shop.values()) if (getType()==s.type) return s;
        throw new IllegalStateException("Unregistered Meridian trader");
    }

    static MerchantOffers stock(Shop shop) {
        var out = new MerchantOffers();
        switch (shop) {
            case ASTRONOMER -> {
                tiles(out,"enamel","star_tile","lapis_brick","moon_lens");
                gifts(out,"telescope","star_lantern","ledger","celestial_globe");
            }
            case HOROLOGIST -> {
                tiles(out,"brass_frame","cog_tile","dial_index","sun_lens");
                gifts(out,"hourglass","mantel_clock","watch_tray","workbench");
                out.add(new MerchantOffer(new ItemCost(PsychedelicPharmacy.item("oneiric_imprint"),1),
                        Optional.of(new ItemCost(Items.GOLD_INGOT,2)),new ItemStack(Clockwork.bearing,4),
                        Integer.MAX_VALUE,0,0));
            }
            case HOST -> {
                tiles(out,"rose_tile","ivory_brick","fluted_column");
                gifts(out,"tea_service","moon_blossom","bell","star_chair","prism_lamp");
            }
        }
        return out;
    }

    private static void tiles(MerchantOffers out,String... names) {
        for (String key : names) out.add(new MerchantOffer(new ItemCost(Items.AMETHYST_SHARD,2),
                new ItemStack(Clockwork.BLOCKS.get(key),8),Integer.MAX_VALUE,0,0));
    }

    private static void gifts(MerchantOffers out,String... names) {
        for (String key : names) out.add(new MerchantOffer(new ItemCost(Items.EMERALD,2),
                new ItemStack(Clockwork.BLOCKS.get(key)),Integer.MAX_VALUE,0,0));
    }

    // Vanilla's merchant slots own both payments, the result, shift-click and refunds on close.
    // The server constructs the complete offer list and never accepts prices from the client.
    // MerchantMenu casts its merchant to Entity for the shift-click sound. A detached vanilla
    // marker supplies the counter position without spawning, saving or synchronizing another mob.
    private static final class Counter extends Marker implements Merchant {
        private final ClockworkElf elf;
        private final MerchantOffers offers;
        private final ServerPlayer owner;
        private @Nullable Player customer;

        Counter(ClockworkElf elf,ServerPlayer p) {
            super(EntityTypes.MARKER,elf.level());
            setPos(elf.position());
            this.elf=elf;
            offers=stock(elf.shop());
            owner=p;
            customer=p;
        }

        @Override public boolean stillValid(Player p) {
            return p==owner && p==customer && elf.isAlive() && p.level()==elf.level()
                    && p.distanceToSqr(elf)<=36 && MeridianVisits.visiting(owner);
        }
        @Override public void setTradingPlayer(@Nullable Player player) { customer=player; }
        @Override public @Nullable Player getTradingPlayer() { return customer; }
        @Override public MerchantOffers getOffers() { return offers; }
        @Override public void overrideOffers(MerchantOffers ignored) {}
        @Override public void notifyTrade(MerchantOffer offer) {
            offer.increaseUses();
        }
        @Override public void notifyTradeUpdated(ItemStack stack) {}
        @Override public int getVillagerXp() { return 0; }
        @Override public void overrideXp(int xp) {}
        @Override public boolean showProgressBar() { return false; }
        @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.NOTE_BLOCK_CHIME.value(); }
        @Override public boolean isClientSide() { return false; }
    }
}
