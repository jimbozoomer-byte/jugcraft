package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.ItemBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TypedEntityData;

/** Ragna's room sets and Mara's made-to-order portraits in the two lower-court shops. */
public final class WesternShowrooms {
    private WesternShowrooms() {}
    private static final int FURNITURE = 28, STUDIO = 29;

    enum Piece {
        DINING(FURNITURE, 240, "Oak dining nook", "One oak table, four matching chairs and a lantern."),
        READING(FURNITURE, 320, "Reading corner", "A dark-oak chair and side table, two bookcases and a candle."),
        ORIEL(FURNITURE, 450, "Builder’s bay window", "Cut stone, oak stairs and trim, glass panes and slab sills for a projecting window."),
        ARCADE(FURNITURE, 650, "Builder’s covered arcade", "Timber posts, masonry arches, roof tiles and lanterns for a shopfront."),
        CAMEO(STUDIO, 480, "Framed cameo", "A wall portrait of your own player skin, already set in its frame."),
        STATUE(STUDIO, 1250, "Gallery statue", "A freestanding likeness in iron armour, signed with your name."),
        PATRON(STUDIO, 3800, "Patron’s gallery commission", "A gilded statue, luminous portrait, polished plinth and two matching boulevard lamps.");

        final int post, price;
        final String title, description;
        Piece(int post, int price, String title, String description) {
            this.post = post;
            this.price = price;
            this.title = title;
            this.description = description;
        }

        ItemStack make(ServerPlayer owner) {
            return switch (this) {
                case DINING -> parcel(title, Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN), mod("crafted_oak_table", 1),
                    mod("crafted_oak_chair", 4), new ItemStack(Items.LANTERN));
                case READING -> parcel(title, Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN), mod("crafted_dark_oak_chair", 1),
                    mod("crafted_dark_oak_side_table", 1), new ItemStack(Items.BOOKSHELF, 2), new ItemStack(Items.CANDLE));
                case ORIEL -> parcel(title, Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY), new ItemStack(Items.STONE_BRICKS, 24),
                    new ItemStack(Items.OAK_STAIRS, 16), new ItemStack(Items.OAK_TRAPDOOR, 12),
                    new ItemStack(Items.GLASS_PANE, 24), new ItemStack(Items.SMOOTH_STONE_SLAB, 12));
                case ARCADE -> parcel(title, Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY), new ItemStack(Items.STRIPPED_SPRUCE_LOG, 24),
                    new ItemStack(Items.STONE_BRICK_STAIRS, 32), new ItemStack(Items.STONE_BRICKS, 32),
                    new ItemStack(Items.DEEPSLATE_TILE_STAIRS, 48), new ItemStack(Items.LANTERN, 4));
                case CAMEO -> commission(owner, true, false);
                case STATUE -> commission(owner, false, false);
                case PATRON -> parcel(title, Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW), commission(owner, false, true),
                    commission(owner, true, true), new ItemStack(Items.CHISELED_QUARTZ_BLOCK, 4), mod("victorian_opal_lamp_post", 2));
            };
        }
    }

    private static ItemStack mod(String id, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getOrThrow(net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.ITEM, Jugcraft.id(id))).value(), count);
    }

    private static ItemStack parcel(String title, Item box, ItemStack... contents) {
        var stack = new ItemStack(box);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(title));
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents)));
        return stack;
    }

    private static ItemStack commission(ServerPlayer player, boolean portrait, boolean gilded) {
        var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        var data = new CompoundTag();
        var stack = new ItemStack(portrait ? (gilded ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME) : Items.ARMOR_STAND);
        if (portrait) {
            data.store("Item", ItemStack.CODEC, ops, head);
        } else {
            var armour = new CompoundTag();
            armour.store("head", ItemStack.CODEC, ops, head);
            armour.store("chest", ItemStack.CODEC, ops, new ItemStack(gilded ? Items.GOLDEN_CHESTPLATE : Items.IRON_CHESTPLATE));
            armour.store("legs", ItemStack.CODEC, ops, new ItemStack(gilded ? Items.GOLDEN_LEGGINGS : Items.IRON_LEGGINGS));
            armour.store("feet", ItemStack.CODEC, ops, new ItemStack(gilded ? Items.GOLDEN_BOOTS : Items.IRON_BOOTS));
            data.put("equipment", armour);
            data.putBoolean("ShowArms", true);
        }
        var name = Component.literal(player.getGameProfile().name() + (portrait ? " · Framed Cameo" : " · Gallery Statue"));
        stack.set(DataComponents.CUSTOM_NAME, name);
        stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(
            portrait ? (gilded ? EntityTypes.GLOW_ITEM_FRAME : EntityTypes.ITEM_FRAME) : EntityTypes.ARMOR_STAND, data));
        return stack;
    }

    static void browse(WesternTrade.Counter counter) {
        var previews = new ArrayList<DialogBody>();
        for (var piece : Piece.values()) {
            if (piece.post != counter.keeper.civicPost) continue;
            var preview = ItemStackTemplate.fromNonEmptyStack(piece.make(counter.player));
            var caption = new PlainMessage(Component.literal(piece.description), 192);
            previews.add(new ItemBody(preview, Optional.of(caption), true, false, 24, 24));
            counter.add(piece.title + " · " + piece.price + " Jugs", () -> purchase(counter.player, piece));
        }
        counter.show(counter.keeper.civicPost == FURNITURE ? "Room sets and building kits" : "Made with your player likeness", 0, previews);
    }

    private static void purchase(ServerPlayer player, Piece piece) {
        var order = piece.make(player);
        if (!WinterGiftPost.fitsInventory(player, order)) {
            player.sendSystemMessage(Component.literal("Free one inventory slot for your order."));
            return;
        }
        if (!Jugs.take(player.level().getServer(), player.getUUID(), piece.price)) {
            player.sendSystemMessage(Component.literal("This order costs " + piece.price + " Jugs."));
            return;
        }
        player.getInventory().add(order);
        player.sendSystemMessage(Component.literal("Purchased " + piece.title + " for " + piece.price + " Jugs."));
    }
}
