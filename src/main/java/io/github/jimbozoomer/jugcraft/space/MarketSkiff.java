package io.github.jimbozoomer.jugcraft.space;

import java.util.List;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** One rider, two working paddles and a hold for the day's catch. */
public final class MarketSkiff {
    private static final ResourceKey<EntityType<?>> KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("bell_willow_market_skiff"));
    public static final EntityType<ChestBoat> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
            EntityType.Builder.<ChestBoat>of((type, world)->new ChestBoat(type, world, MarketSkiff::dropItem),
                    MobCategory.MISC).sized(1.375f, .5625f).clientTrackingRange(10).build(KEY));
    public static final Item ITEM = Spaceflight.item("bell_willow_market_skiff",
            properties->new BoatItem(TYPE, properties.stacksTo(1)));

    static void register() {}
    private static Item dropItem() { return ITEM; }

    record Order(Item goods, int count) {}
    private static final List<Order> ORDERS = List.of(new Order(Bellwater.MUSSEL,8),
            new Order(Bellwater.NACRE,4), new Order(Bellwater.CHOWDER.asItem(),2));
    static List<Order> orders() { return ORDERS; }

    static ChestBoat pilotedBy(ServerPlayer player) {
        return player.getVehicle() instanceof ChestBoat boat && boat.getType()==TYPE
                && boat.getFirstPassenger()==player ? boat : null;
    }

    static boolean landCatch(ServerPlayer player, InteractionHand hand) {
        var boat=pilotedBy(player);
        if (boat==null) return false;
        ItemStack sample = player.getItemInHand(hand);
        for (var order:ORDERS) {
            if (!sample.is(order.goods())) continue;
            int needed=order.count();
            // Count the entire hold first so a short load stays on board.
            if (boat.countItem(order.goods())<needed) {
                player.sendOverlayMessage(Component.translatable("bellwater.jugcraft.short_load",
                        needed, sample.getHoverName()));
                return true;
            }
            for (int slot=0;slot<boat.getContainerSize() && needed>0;slot++)
                if (boat.getItem(slot).is(order.goods()))
                    needed-=boat.removeItem(slot,needed).getCount();
            boat.setChanged();
            Milkglass.give(player,new ItemStack(Spaceflight.SELENITE));
            player.sendOverlayMessage(Component.translatable("bellwater.jugcraft.landed",
                    order.count(),sample.getHoverName()));
            return true;
        }
        return false;
    }
}
