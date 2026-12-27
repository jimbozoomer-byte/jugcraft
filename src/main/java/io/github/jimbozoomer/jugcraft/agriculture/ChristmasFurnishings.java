package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;

/** Stock for the owner's Christmas street and tabletop displays. All pieces are craftable year-round. */
public final class ChristmasFurnishings {
    private ChristmasFurnishings() {}

    public static void register() {
        candyPillar("solid_red_candy_cane_block", MapColor.COLOR_RED);
        candyPillar("solid_white_candy_cane_block", MapColor.SNOW);
        Fireside.register();
        ChristmasTreeCostume.register();
        SnowboundHarbour.register();
        ReindeerLivery.register();
        Reindeer.register();
        io.github.jimbozoomer.jugcraft.snowmobile.SnowFortKit.register();
        GingerbreadStorefront.register();
        registerParcelFir();
        register("giant_santa_hat",Blocks.WOOL.red(),p -> new GiantSantaHat(p.pushReaction(PushReaction.IMMOVEABLE)),
                GiantSantaHat.HatItem::new);
        SantaTable.register();
        CoquetteDecor.register();
        HomeInteriors.register();
        WoodlandCamp.install();
        Nightbloom.install();
        VillageSmithy.install();
        WalnutLibrary.install();
        PlaidRoom.install();
        CreamKitchen.install();
        OrchardYard.install();
        RoseGarden.install();
        RoseTea.install();
        CiderPatio.install();
        SnowyShopSign.install();
        FestiveWardrobe.register();
        WinterFair.register();
        Tideworks.register();
        RailwayFurnishings.register();
        StarfallFurnishings.register();
        BuildersYard.register();
        ChristmasGuards.register();
        register("top_hat_snowman", Blocks.SNOW_BLOCK, p -> new TallDecorationBlock(
                p, Block.box(2,0,2,14,16,14), Block.box(3,0,3,13,14,13)));
        register("gingerbread_bench", Blocks.SPRUCE_PLANKS, GingerbreadBench::new);
        register("candy_cane_hedgerow", Blocks.SPRUCE_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 5), new double[]{0,0,2,16,16,14}));
        register("lantern_hedge_post", Blocks.SPRUCE_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13), new double[]{5.2,0,5.2,10.8,15.7,10.8}));
        register("candy_cane_postbox", Blocks.SPRUCE_PLANKS,
                p -> new FacingDecorationBlock(p, new double[]{3.5,0,4,12.5,16,11.5}));
        register("evergreen_light_swag", Blocks.SPRUCE_LEAVES,
                p -> new LeafGarlandBlock(p.noCollision().lightLevel(s -> 6), 4, 0, 16));
        register("ribboned_table_fir", Blocks.SPRUCE_PLANKS,
                p -> new FacingDecorationBlock(p, new double[]{2,0,2,14,15.5,14}));
        register("copper_chamberstick", Blocks.COPPER_BLOCK.weathering().unaffected(),
                p -> new CandleCenterpieceBlock(p.lightLevel(CandleCenterpieceBlock::light), new double[]{4,0,4.6,12.2,16,11.4}));
        register("iced_gingerbread_plate", Blocks.TERRACOTTA,
                p -> new FacingDecorationBlock(p, new double[]{1,0,2,15,2,14}));
        register("red_bow_panel_wreath", Blocks.SPRUCE_LEAVES,
                p -> new WallDecorationBlock(p.noCollision(), 4.6, .8, 15.4));
        register("woven_yuletide_runner", Blocks.CARPET.red(),
                p -> new FacingDecorationBlock(p, new double[]{0,0,3,16,.35,13}));
        register("ribboned_parcel_stack", Blocks.WOOL.red(),
                p -> new FacingDecorationBlock(p, new double[]{.75,0,1.6,15.15,8.6,13.4}));
    }

    // Full building blocks share the original Candy Cavity pillar's placement,
    // strength and solid faces, including normal piston movement.
    private static void candyPillar(String name, MapColor color) {
        var id = Jugcraft.id(name);
        var key = ResourceKey.create(Registries.BLOCK, id);
        var block = Registry.register(BuiltInRegistries.BLOCK, key, new RotatedPillarBlock(
                Properties.of().strength(2).mapColor(color).setId(key)));
        var itemKey = ResourceKey.create(Registries.ITEM, id);
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(out -> out.accept(item));
    }

    static Block registerBlock(String name, Block material, Function<Properties, Block> factory) {
        var blockKey = ResourceKey.create(Registries.BLOCK, Jugcraft.id(name));
        var props = Properties.ofFullCopy(material).noOcclusion().strength(.65F)
                .pushReaction(PushReaction.POPPED).setId(blockKey);
        return Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(props));
    }

    private static void registerParcelFir() {
        String name = "starlight_parcel_fir";
        // Existing two-block trees keep their saved geometry and give back the same inventory item.
        var legacy = registerBlock(name, Blocks.SPRUCE_PLANKS, p -> new TallDecorationBlock(
                p.lightLevel(s -> 9), Block.box(0,0,0,16,16,16), Block.box(3,0,3,13,15.9,13)));
        var display = registerBlock(name+"_display", Blocks.SPRUCE_PLANKS,
                p -> new StarlightParcelFir(p.pushReaction(PushReaction.IMMOVEABLE).lightLevel(s -> 9)));
        var itemKey = ResourceKey.create(Registries.ITEM, Jugcraft.id(name));
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(display, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()) {
                    @Override public void registerBlocks(Map<Block,Item> blocks, Item item) {
                        super.registerBlocks(blocks,item);
                        blocks.put(legacy,item);
                    }
                });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.accept(item));
    }

    static void register(String name, Block material, Function<Properties, Block> factory) {
        register(name,material,factory,BlockItem::new);
    }

    static void register(String name, Block material, Function<Properties, Block> factory,
                         java.util.function.BiFunction<Block, Item.Properties, BlockItem> makeItem) {
        var block = registerBlock(name,material,factory);
        var itemKey = ResourceKey.create(Registries.ITEM, Jugcraft.id(name));
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey,
                makeItem.apply(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.accept(item));
    }
}

