package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Inhabitants arrive with their native structure. Freight and trade state travel in ordinary inventory stacks. */
public final class FrontierNeighbors {
    private FrontierNeighbors() {}

    public static Item GAUGE;
    public static Item CRATE;
    private static final BlockPos WEST_QUAY = new BlockPos(-239, -49, 96);
    private static final String RESIDENT = "jugcraft_frontier_neighbor";
    private static final Map<ServerLevel, Set<Entity>> PENDING_POSTS = new HashMap<>();

    private static AttachmentType<Unit> FREIGHT_UNIFORM;

    /** Existing yards record jobs as server-side tags. Only posted goblins send this visual to tracking players. */
    public static String freightRole(String speciesId) {
        return switch (speciesId) {
            case "landscape_garch" -> "riveter";
            case "landscape_goblo" -> "trader";
            case "landscape_gob" -> "pilot";
            default -> "";
        };
    }

    public static boolean hasFreightUniform(Entity worker) {
        return worker.hasAttached(FREIGHT_UNIFORM);
    }

    public static void register() {
        GoblinHarborStructure.register();
        FREIGHT_UNIFORM = AttachmentRegistry.<Unit>builder().syncWith(Unit.STREAM_CODEC, AttachmentSyncPredicate.all())
                .buildAndRegister(Jugcraft.id("frontier_freight_uniform"));
        GoblinIronworks.register();
        GAUGE = freightItem("goblin_pressure_gauge");
        CRATE = freightItem("sealed_airfreight_crate");
        ServerEntityEvents.ENTITY_LOAD.register((worker, level) -> {
            if (!worker.entityTags().contains(RESIDENT)) return;
            String role = freightRole(BuiltInRegistries.ENTITY_TYPE.getKey(worker.getType()).getPath());
            if (!role.isEmpty() && worker.entityTags().contains("jugcraft_frontier_" + role))
                worker.setAttached(FREIGHT_UNIFORM, Unit.INSTANCE);
            PENDING_POSTS.computeIfAbsent(level, ignored -> new LinkedHashSet<>()).add(worker);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((worker, level) -> {
            var pending = PENDING_POSTS.get(level);
            if (pending != null && pending.remove(worker) && pending.isEmpty()) PENDING_POSTS.remove(level);
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            var pending = PENDING_POSTS.get(level);
            if (pending == null) return;
            pending.removeIf(worker -> {
                if (!level.isPositionEntityTicking(worker.blockPosition())) return false;
                clearObstructedPost(level, worker);
                return true;
            });
            if (pending.isEmpty()) PENDING_POSTS.remove(level);
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!entity.entityTags().contains(RESIDENT)) return InteractionResult.PASS;
            if (player.isSpectator()) return InteractionResult.FAIL;
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer customer) serve(customer, entity);
            return InteractionResult.SUCCESS;
        });
    }

    /** Other structures can place farmland or a path through the posted worker during the same worldgen step. */
    static void clearObstructedPost(ServerLevel level, Entity worker) {
        var post = worker.blockPosition();
        if (canStand(level, worker, post)) return;
        for (var nearby : BlockPos.withinManhattan(post, 4)) {
            if (Math.abs(post.getY() - nearby.getY()) > 1) continue;
            if (!canStand(level, worker, nearby)) continue;
            for (var direction : Direction.Plane.HORIZONTAL) {
                if (canStand(level, worker, nearby.relative(direction))) {
                    worker.snapTo(Vec3.atBottomCenterOf(nearby));
                    return;
                }
            }
        }
    }

    private static boolean canStand(ServerLevel level, Entity worker, BlockPos feet) {
        if (!level.isLoaded(feet)) return false;
        var floor = feet.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) return false;
        // Reserve the headroom a visitor needs as well as the smaller goblin hitbox.
        var center = Vec3.atBottomCenterOf(feet);
        double radius = Math.max(.3, worker.getBbWidth() / 2);
        var standing = new AABB(center.x - radius, center.y, center.z - radius,
                center.x + radius, center.y + Math.max(1.8, worker.getBbHeight()), center.z + radius);
        return !level.getBlockCollisions(worker, standing).iterator().hasNext() && !level.containsAnyLiquid(standing);
    }

    private static Item freightItem(String id) {
        var key = ResourceKey.create(Registries.ITEM, Jugcraft.id(id));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)));
    }

    // Paperwork is accepted on every shift. Each worker also offers a different service during their watch.
    static int shift(long clock) {
        return (int) (Math.floorMod(clock, 24000L) / 8000L);
    }

    static void serve(ServerPlayer player, Entity worker) {
        var roles = worker.entityTags();
        var held = player.getMainHandItem();
        var level = player.level();
        int watch = shift(level.getOverworldClockTime());
        if (roles.contains("jugcraft_frontier_riveter")) {
            if (held.is(Items.COPPER_INGOT)) exchange(player, 1, new ItemStack(GAUGE), "Take this replacement gauge to the pilot.");
            else if (watch == 0 && held.is(Items.IRON_INGOT)) exchange(player, 1, new ItemStack(Items.IRON_CHAIN, 2), "Two lengths, cut to measure.");
            else say(player, "Bring one copper ingot for the pilot’s gauge. On the morning watch I cut two chains for an iron ingot.");
        } else if (roles.contains("jugcraft_frontier_pilot")) {
            if (held.is(GAUGE)) exchange(player, 1, new ItemStack(CRATE), "Gauge fitted. Deliver the sealed crate to the salvage trader on the ground.");
            else if (watch == 2 && held.is(Items.PAPER)) exchange(player, 1, new ItemStack(Items.FEATHER), "A windsock feather for your logbook.");
            else say(player, "I sign for the riveter’s pressure gauges. I also swap a sheet of paper for a flight feather on night watch.");
        } else if (roles.contains("jugcraft_frontier_trader")) {
            if (held.is(CRATE)) exchange(player, 1, new ItemStack(Items.FIREWORK_ROCKET, 3), "Freight received. Three flight rockets for the run.");
            else if (watch == 1 && held.is(Items.RAW_COPPER) && held.getCount() >= 4)
                exchange(player, 4, new ItemStack(Items.LANTERN), "One freshly repaired lantern.");
            else say(player, "The riveter starts the freight run. Bring me the pilot’s sealed crate for three rockets. On the afternoon watch I repair a lantern for four raw copper.");
        } else if (roles.contains("jugcraft_frontier_bridgewright")) {
            if (held.is(Items.ROOTED_DIRT) && held.getCount() >= 3) {
                boolean cherry = Math.floorMod(Math.floorDiv(level.getOverworldClockTime(), 24000L), 2L) == 1;
                exchange(player, 3, new ItemStack(cherry ? Items.CHERRY_SAPLING : Items.FLOWERING_AZALEA),
                        cherry ? "Your cherry graft is ready to plant." : "Your flowering azalea is ready to plant.");
            } else say(player, "Bring three rooted dirt for a nursery graft. The daily cutting alternates between flowering azalea and cherry.");
        } else if (roles.contains("jugcraft_frontier_star_reader")) {
            if (!held.is(Items.COMPASS)) {
                say(player, "Bring a compass to chart a return course to my observatory. Crouch when handing it over for a bearing to West Gate Harbour.");
                return;
            }
            var destination = worker.blockPosition();
            String label = "Observatory Bearing";
            if (player.isShiftKeyDown()) {
                var town = TownState.get(level).origin();
                if (town == null || WesternDistrict.populatedInstallation(level) == null) {
                    say(player, "The western quay has yet to be surveyed. Stand upright for a bearing back here.");
                    return;
                }
                destination = town.offset(WEST_QUAY);
                label = "West Gate Harbour Bearing";
            }
            var chart = held.copyWithCount(1);
            chart.set(DataComponents.CUSTOM_NAME, Component.literal(label));
            chart.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), destination)), false));
            exchange(player, 1, chart, "Course marked at " + destination.toShortString() + ".");
        }
    }

    private static void exchange(ServerPlayer player, int count, ItemStack reward, String line) {
        player.getMainHandItem().shrink(count);
        player.getInventory().placeItemBackInInventory(reward, Prediction.SERVER_ONLY);
        say(player, line);
    }

    private static void say(ServerPlayer player, String line) {
        player.sendSystemMessage(Component.literal(line));
    }
}
