package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class OrielFurnishings {
    private OrielFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("oriel_desk",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.Desk(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("oriel_counter",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        HomeInteriors.cabinet("oriel_drawers",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("oriel_case",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("oriel_mail",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("oriel_books",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("oriel_chair",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,8.8,new double[]{0.5,0,1,15.5,16,15}));
        ChristmasFurnishings.register("oriel_stool",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,8.8,new double[]{0.5,0,0.5,15.5,9,15.5}));
        ChristmasFurnishings.register("oriel_table",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("oriel_stand",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,1,15,16,15}));
        ChristmasFurnishings.register("oriel_screen",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,5,16,16,11}));
        ChristmasFurnishings.register("oriel_tile",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("oriel_runner",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,.54,16}));
        ChristmasFurnishings.register("oriel_cushion",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,3.7,new double[]{0.5,0,0.5,15.5,4,15.5}));
        ChristmasFurnishings.register("oriel_curtain",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0.5,11.5,16,16,15}));
        ChristmasFurnishings.register("oriel_sign",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{7,1,0,9,16,16}));
        ChristmasFurnishings.register("oriel_armillary",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,1.5,15,16,14.5}));
        ChristmasFurnishings.register("oriel_orrery",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,1,16,12.5,15.5}));
        ChristmasFurnishings.register("oriel_telescope",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,1.5,14,14.5,14}));
        ChristmasFurnishings.register("oriel_sextant",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3,14.5,15,13}));
        ChristmasFurnishings.register("oriel_quadrant",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,3,12.5,14.5,15,16}));
        ChristmasFurnishings.register("oriel_sundial",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,1,15,7.5,15}));
        ChristmasFurnishings.register("oriel_transit",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3,14.5,15,13}));
        ChristmasFurnishings.register("oriel_hourglass",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,14,13}));
        ChristmasFurnishings.register("oriel_chronometer",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3,14.5,14.5,13}));
        ChristmasFurnishings.register("oriel_globe",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,16,13}));
        ChristmasFurnishings.register("oriel_moon_model",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,13.5,13}));
        ChristmasFurnishings.register("oriel_comet",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,3,15.5,14,13}));
        ChristmasFurnishings.register("oriel_eclipse",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2.5,15.5,15.5,13}));
        ChristmasFurnishings.register("oriel_lens",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,11,13}));
        ChristmasFurnishings.register("oriel_meteor",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,1.5,14,9.5,14}));
        ChristmasFurnishings.register("oriel_balance",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3,16,15,13}));
        ChristmasFurnishings.register("oriel_almanac",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,1.5,15.5,2,13}));
        ChristmasFurnishings.register("oriel_folios",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,14.5,7,12.5}));
        ChristmasFurnishings.register("oriel_charts",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,1,11.5,7.5,14.5}));
        ChristmasFurnishings.register("oriel_ink",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4.5,0,4.5,15,15,11.5}));
        ChristmasFurnishings.register("oriel_seal",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,5,13.5,6,12.5}));
        ChristmasFurnishings.register("oriel_postbag",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4,14.5,13,11}));
        ChristmasFurnishings.register("oriel_tray",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,2,13}));
        ChristmasFurnishings.register("oriel_cards",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,2.5,15.5,1,13.5}));
        ChristmasFurnishings.register("oriel_tea",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,5.5,14}));
        ChristmasFurnishings.register("oriel_incense",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,6,14.5,7.5,10}));
        ChristmasFurnishings.register("oriel_vase",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4,14,15,12}));
        ChristmasFurnishings.register("oriel_bell",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.Bell(p,new double[]{3,0,3,13,6,13}));
        ChristmasFurnishings.register("oriel_lantern",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{4,0,4,12,14,12}));
        ChristmasFurnishings.register("oriel_sconce",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{3,3,6,13,14,16}));
        ChristmasFurnishings.register("oriel_cluster",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 12),new double[]{2,0,2,14,14,14}));
        ChristmasFurnishings.register("oriel_lamp",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{2,0,2,14,15.5,14}));
        ChristmasFurnishings.register("oriel_lightbox",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 10),new double[]{0,0,5.5,16,15,10.5}));
        ChristmasFurnishings.register("oriel_pendant",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 12),new double[]{3.5,0.5,6.5,12.5,16,9}));
        ChristmasFurnishings.register("oriel_mobile",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0.5,1,6,15.5,16,10}));
        ChristmasFurnishings.register("oriel_garland",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,7,14.5,16,15.5,15.5}));
        ChristmasFurnishings.register("oriel_phase_0",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_1",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_2",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_3",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_4",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_5",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_6",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
        ChristmasFurnishings.register("oriel_phase_7",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,1,13.5,15,15,16}));
    }
}
