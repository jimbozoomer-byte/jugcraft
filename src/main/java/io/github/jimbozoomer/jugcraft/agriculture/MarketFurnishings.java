package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class MarketFurnishings {
    private MarketFurnishings() {}

    static void register() {
        HomeInteriors.marketDisplay("market_windowbox",Blocks.DARK_OAK_PLANKS,MarketDisplay.Style.FLOWERS);
        HomeInteriors.marketDisplay("market_trough",Blocks.IRON_BLOCK,MarketDisplay.Style.FLOWERS);
        ChristmasFurnishings.register("market_counter",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        HomeInteriors.cabinet("market_corner",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("market_pigeonholes",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("market_workbench",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_stool",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,9.2,new double[]{2,0,2,14,9.5,14}));
        ChristmasFurnishings.register("market_shelf",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,6,16,7,16}));
        ChristmasFurnishings.register("market_arch",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,1,16,16,16}));
        ChristmasFurnishings.register("market_tile",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_stripe",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,4,0,16,16,16}));
        ChristmasFurnishings.register("market_crest",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{6.5,1,0,9.5,15,16}));
        ChristmasFurnishings.register("market_lantern",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{4,1,4,12,16,12}));
        ChristmasFurnishings.register("market_sconce",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 12),new double[]{5,2,5,11,11,16}));
        ChristmasFurnishings.register("market_menu",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,14,14.5,16,16}));
        ChristmasFurnishings.register("market_print",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,14,14.5,16,16}));
        ChristmasFurnishings.register("market_ribbon",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,5,15.5,9.5,11}));
        ChristmasFurnishings.register("market_paper",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,4,13.5,16,12}));
        ChristmasFurnishings.register("market_parcel",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,5,12,14.5,11}));
        ChristmasFurnishings.register("market_buckets",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,11,13}));
        ChristmasFurnishings.register("market_can",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,4,14.5,9,12}));
        ChristmasFurnishings.register("market_mister",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,4,12,11.5,12}));
        ChristmasFurnishings.register("market_pots",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2,15,11.5,13.5}));
        ChristmasFurnishings.register("market_twine",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4.5,11.5,7,11.5}));
        ChristmasFurnishings.register("market_labels",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{5,0,5,11,10,11}));
        ChristmasFurnishings.register("market_seeds",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2,14.5,11,14}));
        ChristmasFurnishings.register("market_bulbs",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3,14.5,7,13}));
        ChristmasFurnishings.register("market_moss",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,6.5,14}));
        ChristmasFurnishings.register("market_fern",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,13.5,12.5}));
        ChristmasFurnishings.register("market_foxglove",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,14,13}));
        ChristmasFurnishings.register("market_lavender",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,14.5,14,13}));
        ChristmasFurnishings.register("market_roses",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,14,13}));
        ChristmasFurnishings.register("market_daisy",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,13,13}));
        ChristmasFurnishings.register("market_wreath",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,12,15,15,15.5}));
        ChristmasFurnishings.register("market_sprig",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4.5,1,7,11.5,16,9}));
        ChristmasFurnishings.register("market_dryer",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,4,12,16,15,15}));
        ChristmasFurnishings.register("market_bell",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.Bell(p,new double[]{4,0,4,12,5,12}));
        ChristmasFurnishings.register("market_fan",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4,14.5,15.5,12}));
        ChristmasFurnishings.register("market_delivery",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,15,13}));
        ChristmasFurnishings.register("market_terrarium",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,12,12}));
        HomeInteriors.marketDisplay("market_steps",Blocks.DARK_OAK_PLANKS,MarketDisplay.Style.STEPS);
        HomeInteriors.marketDisplay("market_tray",Blocks.DARK_OAK_PLANKS,MarketDisplay.Style.TRAY);
        ChristmasFurnishings.register("market_oak",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        HomeInteriors.cabinet("market_drawers",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("market_bin",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("market_block",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_seat",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,9.2,new double[]{2.5,0,3,13.5,16,13}));
        ChristmasFurnishings.register("market_table",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_floor",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_dado",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_shade",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,4,0,16,16,16}));
        ChristmasFurnishings.register("market_bread_sign",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{6.5,1,0,9.5,15,16}));
        ChristmasFurnishings.register("market_prices",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,14,14.5,16,16}));
        ChristmasFurnishings.register("market_pendant",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{4,1,4,12,16,12}));
        ChristmasFurnishings.register("market_oven",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_flue",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,16,13}));
        ChristmasFurnishings.register("market_dial",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3.5,4,7,12.5,12,16}));
        ChristmasFurnishings.register("market_timer",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,3,12.5,9.5,12.5}));
        ChristmasFurnishings.register("market_mixer",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,0.5,12.5,15,15.5}));
        ChristmasFurnishings.register("market_scale",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,4,16,12,12}));
        ChristmasFurnishings.register("market_sieve",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,3,16,3,13}));
        ChristmasFurnishings.register("market_pin",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,6.5,16,3,9.5}));
        ChristmasFurnishings.register("market_dough",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,2.5,15.5,3.5,13.5}));
        ChristmasFurnishings.register("market_bannetons",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2.5,13.5,9,13.5}));
        ChristmasFurnishings.register("market_covered",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,6.5,14}));
        ChristmasFurnishings.register("market_starter",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,9.5,12}));
        ChristmasFurnishings.register("market_crocks",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,2.5,15.5,10.5,13.5}));
        ChristmasFurnishings.register("market_tins",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2.5,13.5,4.5,13.5}));
        ChristmasFurnishings.register("market_rack",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,2,13.5}));
        ChristmasFurnishings.register("market_peel",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,14,13,16,16}));
        ChristmasFurnishings.register("market_whisks",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4.5,0,4.5,11.5,14.5,11.5}));
        ChristmasFurnishings.register("market_apron",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,14,13.5,15.5,15.5}));
        ChristmasFurnishings.register("market_mitts",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,3,13,15,14,16}));
        ChristmasFurnishings.register("market_bags",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,3.5,13.5,10,11}));
        ChristmasFurnishings.register("market_box",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2.5,14.5,7.5,13.5}));
        ChristmasFurnishings.register("market_tickets",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,3,13.5,16,12.5,16}));
        ChristmasFurnishings.register("market_till",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,1.5,14.5,12,13.5}));
        ChristmasFurnishings.register("market_weight",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,4.5,14,6,11.5}));
        ChristmasFurnishings.register("market_cloth",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,4.5,13.5,4,11.5}));
        ChristmasFurnishings.register("market_sack",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,9,14}));
        ChristmasFurnishings.register("market_rose_paper",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_grain_paper",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_wainscot",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_beam",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("market_lace",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,8,14.5,16,16,15.5}));
        ChristmasFurnishings.register("market_swag",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,10.5,13,16,15.5,16}));
        ChristmasFurnishings.register("market_ivy",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3.5,2,10.5,12.5,16,16}));
        ChristmasFurnishings.register("market_basket",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,16,13}));
        ChristmasFurnishings.register("market_crown",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,1,11,15,15,16}));
        ChristmasFurnishings.register("market_wheat",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,1,12.5,15,15,16}));
        ChristmasFurnishings.register("market_shade_light",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 15),new double[]{4,6,2,12,15,16}));
        ChristmasFurnishings.register("market_ledge",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,9,8,16,14,16}));
        ChristmasFurnishings.register("market_runner",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,0.5,16}));
        ChristmasFurnishings.register("market_green_runner",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,0.5,16}));
        ChristmasFurnishings.register("market_tea",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{5.5,0,5.5,10.5,14,10.5}));
        ChristmasFurnishings.register("market_book",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,4,13.5,2,12}));
        ChristmasFurnishings.register("market_napkins",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4.5,0,6,11.5,6.5,10}));
        ChristmasFurnishings.register("market_shakers",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{4,0,6,12,5,10}));
        ChristmasFurnishings.register("market_wall_rack",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,1,11.5,16,9.5,16}));
        ChristmasFurnishings.register("market_bread_clock",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
    }
}
