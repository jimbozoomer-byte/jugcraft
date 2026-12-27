package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.GripHare.message;

/** Only a one-use receipt travels on the item. The kit stays on the server and
 * can't be duplicated by copying the nest or edited through item components. */
final class GripNest extends Item {
    private static final String RECEIPT = "grip_kit";

    GripNest(Properties properties) { super(properties.stacksTo(1)); }

    @Override public boolean canFitInsideContainerItems() { return false; }

    private record Kit(UUID breeder, int age, float health, Optional<Component> name) {
        private static final Codec<Kit> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("breeder").forGetter(Kit::breeder),
                Codec.INT.fieldOf("age").forGetter(Kit::age),
                Codec.FLOAT.fieldOf("health").forGetter(Kit::health),
                ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(Kit::name)
        ).apply(i, Kit::new));
    }

    // Shared across dimensions. Keep only outstanding journeys, never a history
    // of breeders or spent receipts. A return trip issues a fresh random key.
    static final class Passage extends SavedData {
        private final Map<UUID, Kit> pending = new HashMap<>();
        static final Codec<Passage> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Kit.CODEC).xmap(map -> {
            Passage data = new Passage();
            data.pending.putAll(map);
            return data;
        }, data -> data.pending);
        static final SavedDataType<Passage> TYPE = new SavedDataType<>(
                Jugcraft.id("grip_hare_journeys"), Passage::new, CODEC, null);
        static Passage of(ServerLevel w) {
            return w.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
        }
    }

    static UUID receipt(ItemStack nest) {
        return nest.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                .read(RECEIPT, UUIDUtil.CODEC).orElse(null);
    }

    static InteractionResult pack(GripHare hare, ServerPlayer p, ItemStack held) {
        if (held.getCount() != 1 || !hare.isAlive() || p.level().getEntity(hare.getUUID()) != hare)
            return InteractionResult.FAIL;
        if (receipt(held) != null) {
            p.sendOverlayMessage(message("unpack"));
        } else if (!hare.isBaby() || !hare.bredBy(p)) {
            p.sendOverlayMessage(message("kit"));
        } else if (!hare.onGround() || hare.isPassenger() || hare.isVehicle() || hare.isLeashed()
                || hare.isAgeLocked() || hare.isOnFire() || !hare.getActiveEffects().isEmpty()) {
            p.sendOverlayMessage(message("busy"));
        } else {
            var journeys = Passage.of(p.level());
            UUID id = UUID.randomUUID();
            var kit = new Kit(p.getUUID(), hare.getAge(), hare.getHealth(), Optional.ofNullable(hare.getCustomName()));
            journeys.pending.put(id, kit);
            journeys.setDirty();
            CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> tag.store(RECEIPT, UUIDUtil.CODEC, id));
            held.set(DataComponents.ITEM_NAME, Component.translatable("item.jugcraft.grip_nest.occupied"));
            hare.discard();
            p.sendOverlayMessage(message("unpack"));
        }
        return InteractionResult.SUCCESS;
    }

    private void clear(ItemStack nest) {
        CustomData.update(DataComponents.CUSTOM_DATA, nest, tag -> tag.remove(RECEIPT));
        nest.set(DataComponents.ITEM_NAME, components().get(DataComponents.ITEM_NAME));
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var held = ctx.getItemInHand();
        UUID id = receipt(held);
        if (id == null) return InteractionResult.PASS;
        if (!(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var w = p.level();
        var floor = ctx.getClickedPos();
        if (!p.isAlive() || p.isSpectator() || w != ctx.getLevel() || held.getCount() != 1
                || p.getItemInHand(ctx.getHand()) != held || !p.isWithinBlockInteractionRange(floor, 0))
            return InteractionResult.FAIL;
        if (!ctx.isSecondaryUseActive()) {
            p.sendOverlayMessage(message("unpack"));
            return InteractionResult.SUCCESS;
        }
        var journeys = Passage.of(w);
        var kit = journeys.pending.get(id);
        if (kit == null) {
            clear(held);
            p.sendOverlayMessage(message("stale"));
        } else if (!p.getUUID().equals(kit.breeder())) {
            p.sendOverlayMessage(message("owner"));
        } else if (ctx.getClickedFace() != Direction.UP || !safe(w, p, floor)) {
            p.sendOverlayMessage(message("unsafe"));
        } else {
            var hare = DriftCrew.HARE.create(w, EntitySpawnReason.BUCKET);
            if (hare == null) return InteractionResult.FAIL;
            hare.fromNest(kit.breeder(), kit.age(), kit.health());
            kit.name().ifPresent(hare::setCustomName);
            hare.snapTo(Vec3.atBottomCenterOf(floor.above()), p.getYRot(), 0);
            // Reserve before spawn hooks run. Roll back on cancellation so the
            // original nest remains useful. Creative mode pays the same receipt.
            if (!journeys.pending.remove(id, kit)) return InteractionResult.FAIL;
            if (!w.addFreshEntity(hare)) {
                journeys.pending.put(id, kit);
                return InteractionResult.FAIL;
            }
            journeys.setDirty();
            clear(held);
            p.sendOverlayMessage(message("home"));
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean safe(ServerLevel w, ServerPlayer p, BlockPos floor) {
        var feet = floor.above();
        if (!w.hasChunkAt(floor) || !Authority.mayChange(w, p, floor) || !Authority.mayChange(w, p, feet)
                || !w.isEmptyBlock(feet)) return false;
        var block = w.getBlockState(floor);
        if (!block.isFaceSturdy(w, floor, Direction.UP) || !block.getFluidState().isEmpty()
                || block.is(Blocks.MAGMA_BLOCK) || block.is(Blocks.CACTUS)
                || block.is(Blocks.CAMPFIRE) || block.is(Blocks.SOUL_CAMPFIRE)) return false;
        var room = DriftCrew.HARE.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(feet));
        return w.getWorldBorder().isWithinBounds(room) && w.noCollision(null, room)
                && w.getEntities((Entity) null, room, e -> e instanceof LivingEntity && !e.isSpectator()).isEmpty();
    }
}
