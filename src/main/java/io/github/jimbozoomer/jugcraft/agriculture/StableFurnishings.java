package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class StableFurnishings {
    private StableFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("stable_ledger",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.lineage.StableCare.Ledger(p,new double[]{1,0,1,15,8.5,15}));
        HomeInteriors.cabinet("stable_tack_locker",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("stable_grain_bin",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("stable_rug_chest",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("stable_groom_bench",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("stable_saddle_tree",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2.5,14,14,13.5}));
        ChristmasFurnishings.register("stable_halter",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,11,15.5,16,16}));
        ChristmasFurnishings.register("stable_reins",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,1,11,15.5,16,16}));
        ChristmasFurnishings.register("stable_panniers",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,1,16,9.5,13.5}));
        ChristmasFurnishings.register("stable_groom_box",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,9.5,13}));
        ChristmasFurnishings.register("stable_brushes",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,5,13,3,11}));
        ChristmasFurnishings.register("stable_oils",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,4,13,6.5,12}));
        ChristmasFurnishings.register("stable_silk_basket",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2,13.5,8.5,13.5}));
        ChristmasFurnishings.register("stable_distaff",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,16,12}));
        ChristmasFurnishings.register("stable_reel",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4,15.5,11,12}));
        ChristmasFurnishings.register("stable_water",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,3,13.5,12.5,13}));
        ChristmasFurnishings.register("stable_oats",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2.5,14,6.5,13.5}));
        ChristmasFurnishings.register("stable_treats",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,9,13}));
        ChristmasFurnishings.register("stable_hay_net",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,6.5,12.5,16,16}));
        ChristmasFurnishings.register("stable_salt",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,2.5,13,7,13}));
        ChristmasFurnishings.register("stable_manger",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,1.5,15.5,11,14.5}));
        ChristmasFurnishings.register("stable_lantern",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3,1,3,13,14,16}));
        ChristmasFurnishings.register("stable_shoe",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,2,13,14,14,16}));
        ChristmasFurnishings.register("stable_nameplate",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,2,14,15.5,14,16}));
        ChristmasFurnishings.register("stable_donkey",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,2,14,15.5,14,16}));
        ChristmasFurnishings.register("stable_llama",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,2,14,15.5,14,16}));
        ChristmasFurnishings.register("stable_camel",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,2,14,15.5,14,16}));
        ChristmasFurnishings.register("stable_rosettes",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,2,12,16,14.5,16}));
        ChristmasFurnishings.register("stable_cup",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4,14.5,13,12}));
        ChristmasFurnishings.register("stable_steps",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[][]{{1,0,1,15,7,15},{1,7,8,15,13,15}}));
        ChristmasFurnishings.register("stable_post",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{5,0,3.5,11,16,11}));
        ChristmasFurnishings.register("stable_rail",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3.5,16,11,12.5}));
        ChristmasFurnishings.register("stable_boots",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,14.5,12.5,13.5}));
        ChristmasFurnishings.register("stable_stall_front",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,6,16,16,10}));
        ChristmasFurnishings.register("stable_stall_grille",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,6.5,16,16,9.5}));
        ChristmasFurnishings.register("stable_bedding",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,1,16}));
        ChristmasFurnishings.register("stable_midnight_rail",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3.5,16,14.5,12.5}));
        ChristmasFurnishings.register("stable_midnight_roll",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3.5,15,6,12.5}));
        ChristmasFurnishings.register("stable_clover_rail",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3.5,16,14.5,12.5}));
        ChristmasFurnishings.register("stable_clover_roll",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3.5,15,6,12.5}));
        ChristmasFurnishings.register("stable_parade_rail",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3.5,16,14.5,12.5}));
        ChristmasFurnishings.register("stable_parade_roll",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3.5,15,6,12.5}));
    }
}
