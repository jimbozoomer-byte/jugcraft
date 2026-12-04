package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class VesperFurnishings {
    private VesperFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("vesper_press_stolas_starflower",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_stolas_starflower",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_stolas_starflower",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{4,6,3.5,12,16,12}));
        ChristmasFurnishings.register("vesper_press_witchglass_orchid",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_witchglass_orchid",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_witchglass_orchid",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{3,5,2.5,13,16,13}));
        ChristmasFurnishings.register("vesper_press_ravenquill_lupine",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_ravenquill_lupine",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_ravenquill_lupine",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{5,4,4.5,11,16,11}));
        ChristmasFurnishings.register("vesper_press_eclipse_camellia",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_eclipse_camellia",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_eclipse_camellia",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{3,4,2.5,13,16,13}));
        ChristmasFurnishings.register("vesper_press_astral_verbena",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_astral_verbena",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_astral_verbena",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{4,6,3.5,12,16,12}));
        ChristmasFurnishings.register("vesper_press_inkvein_helleborine",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_inkvein_helleborine",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_inkvein_helleborine",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{4,4,3.5,12,16,12}));
        ChristmasFurnishings.register("vesper_press_violet_lanternbloom",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_violet_lanternbloom",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_violet_lanternbloom",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{5,5,4.5,11,16,11}));
        ChristmasFurnishings.register("vesper_press_amethyst_mourningbell",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,13.5,14,16,16}));
        ChristmasFurnishings.register("vesper_tile_amethyst_mourningbell",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_shade_amethyst_mourningbell",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{3,5,2.5,13,16,13}));
        ChristmasFurnishings.register("vesper_reader",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.styx.GardenLesson.Reader(p,new double[]{2.5,0,5,13.5,15,11}));
        ChristmasFurnishings.register("vesper_manual",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.styx.GardenLesson.Lectern(p,new double[]{1,0,2.5,15,11,13.5}));
        ChristmasFurnishings.register("vesper_arch",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 7),new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_pane",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 7),new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_skylight",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_star",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_vine",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_checker",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_column",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2.5,13.5,16,13.5}));
        ChristmasFurnishings.register("vesper_base",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_crown",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_trellis",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,7,16,16,9}));
        ChristmasFurnishings.register("vesper_climber",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,5.5,16,16,9}));
        ChristmasFurnishings.register("vesper_rail",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,6,16,16,10}));
        ChristmasFurnishings.register("vesper_gatepost",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_sconce",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{4.5,1,2.5,11.5,12,16}));
        ChristmasFurnishings.register("vesper_beacon",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3.5,0,3.5,12.5,14,12.5}));
        ChristmasFurnishings.register("vesper_bench",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        HomeInteriors.cabinet("vesper_drawer",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("vesper_cabinet",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("vesper_rack",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_desk",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_seat",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,9.2,new double[]{2,0,2,14,16,14}));
        ChristmasFurnishings.register("vesper_tea",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,13,16}));
        ChristmasFurnishings.register("vesper_stand",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_stool",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,6.2,new double[]{3,0,3,13,6.5,13}));
        ChristmasFurnishings.register("vesper_sink",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_grille",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_fountain",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("vesper_jet",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,12.5,13}));
        ChristmasFurnishings.register("vesper_basin",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,10,14}));
        ChristmasFurnishings.register("vesper_can",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4.5,16,10,11.5}));
        ChristmasFurnishings.register("vesper_mister",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,5,11.5,8.5,11}));
        ChristmasFurnishings.register("vesper_tools",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{5,0,5,11,11.5,11}));
        ChristmasFurnishings.register("vesper_pots",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,5,14.5,9.5,11}));
        ChristmasFurnishings.register("vesper_soil",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,10,13}));
        ChristmasFurnishings.register("vesper_seeds",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,5,15,8,11}));
        ChristmasFurnishings.register("vesper_tray",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,5,13}));
        ChristmasFurnishings.register("vesper_labels",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4.5,0,6,11.5,7,10}));
        ChristmasFurnishings.register("vesper_twine",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{5,0,5,13.5,5.5,11}));
        ChristmasFurnishings.register("vesper_basket",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2.5,14,11.5,13.5}));
        ChristmasFurnishings.register("vesper_cloche",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,16,13}));
        ChristmasFurnishings.register("vesper_terrarium",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,15.5,13}));
        ChristmasFurnishings.register("vesper_palm",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,1,15,15.5,15}));
        ChristmasFurnishings.register("vesper_ivy",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,6.5,13}));
        ChristmasFurnishings.register("vesper_citrus",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,15,13}));
        ChristmasFurnishings.register("vesper_topiary",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,15.5,12}));
        ChristmasFurnishings.register("vesper_lily",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,5,13}));
        ChristmasFurnishings.register("vesper_cactus",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,11.5,13}));
        ChristmasFurnishings.register("vesper_fern",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2.5,13.5,10,13.5}));
        ChristmasFurnishings.register("vesper_pressboard",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,3.5,14,7,12.5}));
        ChristmasFurnishings.register("vesper_loupe",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,4,12.5,11.5,12}));
        ChristmasFurnishings.register("vesper_journal",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3.5,14.5,1,12.5}));
        ChristmasFurnishings.register("vesper_palette",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,5,15,10,11}));
        ChristmasFurnishings.register("vesper_drying",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,3,7,15.5,16,9}));
        ChristmasFurnishings.register("vesper_fan",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,7,16,16,9}));
        ChristmasFurnishings.register("vesper_rain",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{5,0,5,11,9.5,11}));
        ChristmasFurnishings.register("vesper_dial",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,6.5,14}));
        ChristmasFurnishings.register("vesper_lunar",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.Desk(p,new double[]{2,0,2,14,8,14}));
    }
}
