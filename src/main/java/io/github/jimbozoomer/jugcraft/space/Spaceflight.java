package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class Spaceflight {
    public static final ResourceKey<Level> ORBIT = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("orbit"));
    public static final ResourceKey<Level> MARS = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("mars"));
    public static final ResourceKey<Level> BELT = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("asteroid_belt"));
    public static final ResourceKey<Level> VENUS = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("venus"));
    public static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("moon"));
    private static final List<Item> inventory = new ArrayList<>();
    public static final Block PAD = metal("launch_plating");
    public static final Block HULL = metal("orbital_hull");
    public static final Block RIB = metal("orbital_rib");
    public static final Block WINDOW = block("orbital_glass", BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
            .strength(1.5F, 12).noOcclusion(), p -> new TransparentBlock(p) {});
    public static final Block LAMP = block("orbital_strip_light", metal().lightLevel(s -> 15), Block::new);
    public static final Block DUST = block("lunar_regolith", BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY)
            .mapColor(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.SAND), Block::new);
    public static final Block ROCK = block("lunar_basalt", BlockBehaviour.Properties.ofFullCopy(Blocks.BASALT), Block::new);
    public static final Block SELENITE = block("lunar_selenite", BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
            .lightLevel(s -> 11), Block::new, LunarChoir.Finder::new);
    public static final Item FUEL = item("orbital_fuel", Item::new);
    public static final Item CYLINDER = item("eva_air_cylinder", Suit.Cylinder::new);
    public static final Item AIR = item("eva_full_cylinder", Suit.Cylinder::new);
    public static final Item HELMET = suit("eva_helmet", EquipmentSlot.HEAD);
    public static final Item PACK = suit("eva_life_pack", EquipmentSlot.CHEST);
    public static final Item LEGS = suit("eva_trousers", EquipmentSlot.LEGS);
    public static final Item BOOTS = suit("eva_boots", EquipmentSlot.FEET);
    public static final Item CARD = item("wayfarer_berth_card", BerthCard::new);
    public static final Item KIT = item("wayfarer_lander", p -> new Lander.Kit(p.stacksTo(1)));
    public static EntityType<Lander> LANDER;
    public static MenuType<FlightMenu> CHART;

    static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.5F, 10);
    }

    private static Block metal(String name) {
        return block(name, metal(), Block::new);
    }

    static Block block(String name, BlockBehaviour.Properties props, Function<BlockBehaviour.Properties,Block> make) {
        return block(name,props,make,BlockItem::new);
    }

    static Block block(String name,BlockBehaviour.Properties props,Function<BlockBehaviour.Properties,Block> make,
                       java.util.function.BiFunction<Block,Item.Properties,BlockItem> placement) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, make.apply(props.setId(key)));
        item(name, p -> placement.apply(block, p.useBlockDescriptionPrefix()));
        return block;
    }

    static Item item(String name, Function<Item.Properties,Item> make) {
        var key = ResourceKey.create(Registries.ITEM, Jugcraft.id(name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, make.apply(new Item.Properties().setId(key)));
        inventory.add(item);
        return item;
    }

    private static Item suit(String name, EquipmentSlot slot) {
        var suit = Equippable.builder(slot).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Jugcraft.id("eva")))
                .setDamageOnHurt(false).build();
        return item(name, p -> new Suit(p.stacksTo(1).component(DataComponents.EQUIPPABLE, suit)));
    }

    public static boolean microgravity(Level level) {
        return level.dimension().equals(ORBIT) || level.dimension().equals(BELT);
    }

    public static boolean vacuum(Level level) {
        return microgravity(level) || level.dimension().equals(MOON) || level.dimension().equals(MARS) || level.dimension().equals(VENUS);
    }

    public static void register() {
        var key = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("wayfarer_lander"));
        LANDER = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(Lander::new, MobCategory.MISC)
                .sized(3.875F, 5.75F).clientTrackingRange(16).updateInterval(1).noLootTable().build(key));
        CHART = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("orbital_chart"),
                new MenuType<>(FlightMenu::new, FeatureFlags.DEFAULT_FLAGS));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(out -> inventory.forEach(i -> out.accept(i)));
        ServerTickEvents.END_SERVER_TICK.register(Suit::tick);
        Station.register();
        LunarChoir.register();
        LunarGrove.register();
        MoonTown.register();
        Mars.register();
        DriftBelt.register();
        OrchidFlotilla.register();
        FlightReading.register();
        FlightRescue.register();
    }

    private Spaceflight() {}
}
