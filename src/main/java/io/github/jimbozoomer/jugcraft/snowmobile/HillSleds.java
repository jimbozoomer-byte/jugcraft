package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.Item;

public final class HillSleds {
    public enum Kind {
        RUNNER("red_runner_sled", .90, 1.80, .48, 1, .63, 8.5, .46, .012),
        TOBOGGAN("wooden_toboggan", .96, 2.70, .55, 2, .75, 4.1, .16, .006),
        KICKSLED("standing_kicksled", .89, 2.15, 1.02, 2, .56, 6.2, .32, .015);

        public final String id;
        public final double width, length, height, speedLimit, turnDegrees, grip, drag;
        public final int seats;

        Kind(String id, double width, double length, double height, int seats,
             double speedLimit, double turnDegrees, double grip, double drag) {
            this.id = id;
            this.width = width;
            this.length = length;
            this.height = height;
            this.seats = seats;
            this.speedLimit = speedLimit;
            this.turnDegrees = turnDegrees;
            this.grip = grip;
            this.drag = drag;
        }
    }

    public static EntityType<HillSled> RUNNER, TOBOGGAN, KICKSLED;
    public static Item RUNNER_ITEM, TOBOGGAN_ITEM, KICKSLED_ITEM;

    private HillSleds() {}

    static void register() {
        RUNNER = vehicle(Kind.RUNNER);
        TOBOGGAN = vehicle(Kind.TOBOGGAN);
        KICKSLED = vehicle(Kind.KICKSLED);
        RUNNER_ITEM = SnowVehicles.kit(Kind.RUNNER.id, RUNNER, HillSled::assign);
        TOBOGGAN_ITEM = SnowVehicles.kit(Kind.TOBOGGAN.id, TOBOGGAN, HillSled::assign);
        KICKSLED_ITEM = SnowVehicles.kit(Kind.KICKSLED.id, KICKSLED, HillSled::assign);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
            output.accept(RUNNER_ITEM);
            output.accept(TOBOGGAN_ITEM);
            output.accept(KICKSLED_ITEM);
        });
        var launch = Jugcraft.id("public_sled_launch");
        UseBlockCallback.EVENT.addPhaseOrdering(launch, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(launch, (player, level, hand, hit) -> {
            var item = player.getItemInHand(hand).getItem();
            if ((item != RUNNER_ITEM && item != TOBOGGAN_ITEM && item != KICKSLED_ITEM)
                    || !(level instanceof ServerLevel server) || hit.getDirection() != net.minecraft.core.Direction.UP
                    || !LanternHillRaces.isLaunchPad(server, hit.getBlockPos())) return InteractionResult.PASS;
            return item.useOn(new UseOnContext(player, hand, hit));
        });
    }

    private static EntityType<HillSled> vehicle(Kind kind) {
        var key = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id(kind.id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<HillSled>of(HillSled::new, MobCategory.MISC)
                        .sized((float)kind.width, (float)kind.height)
                        .clientTrackingRange(10).updateInterval(1).noLootTable().build(key));
    }
}

