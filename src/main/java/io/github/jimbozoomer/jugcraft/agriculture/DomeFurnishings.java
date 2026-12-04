package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class DomeFurnishings {
    private DomeFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("dome_clock_full_moon",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock(p,new double[]{0,0,0,16,16,16},"full_moon"));
        ChristmasFurnishings.register("dome_clock_new_moon",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock(p,new double[]{0,0,0,16,16,16},"new_moon"));
        ChristmasFurnishings.register("dome_clock_lantern_star",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock(p,new double[]{0,0,0,16,16,16},"lantern_star"));
        ChristmasFurnishings.register("dome_clock_winter_crown",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock(p,new double[]{0,0,0,16,16,16},"winter_crown"));
        ChristmasFurnishings.register("dome_clock_harvest_moon",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock(p,new double[]{0,0,0,16,16,16},"harvest_moon"));
        ChristmasFurnishings.register("dome_clock_echo_comet",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.PatternClock(p,new double[]{0,0,0,16,16,16},"echo_comet"));
        ChristmasFurnishings.register("dome_plate",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_skin",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_seam",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_deck",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_stripe",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_vent",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_gauge",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0.5,16,16,16}));
        ChristmasFurnishings.register("dome_switches",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_grille",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_bearing",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0.5,16,16,16}));
        ChristmasFurnishings.register("dome_roundel",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0.5,16,16,16}));
        ChristmasFurnishings.register("dome_drum",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_tube",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,1.5,0,15,14.5,16}));
        ChristmasFurnishings.register("dome_collar",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_objective",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_eyepiece",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,1.5,0,14.5,14.5,16}));
        ChristmasFurnishings.register("dome_finder",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{5,0,0,11,9,16}));
        ChristmasFurnishings.register("dome_cradle",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,1,16,16,15}));
        ChristmasFurnishings.register("dome_axle",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,1,0,15,15,16}));
        ChristmasFurnishings.register("dome_weight",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_wheel",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0.5,0,15.5,15.5,16}));
        ChristmasFurnishings.register("dome_rack",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,6,16,14.5,16}));
        ChristmasFurnishings.register("dome_rail",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3.5,16,3.5,12.5}));
        ChristmasFurnishings.register("dome_motor",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,1,15,14,15}));
        ChristmasFurnishings.register("dome_console",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,1.5,15.5,16,14}));
        ChristmasFurnishings.register("dome_rheostat",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2,15,6,14}));
        ChristmasFurnishings.register("dome_relay",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2,15,16,14}));
        ChristmasFurnishings.register("dome_meter",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2,15,10,14}));
        ChristmasFurnishings.register("dome_ticker",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,0,15,8,14}));
        ChristmasFurnishings.register("dome_signal",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 12),new double[]{2,0,2,14,12,14}));
        ChristmasFurnishings.register("dome_lamp",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{4,0,2,12,12.5,13}));
        ChristmasFurnishings.register("dome_bulkhead",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{4,1,8.5,12,15,16}));
        ChristmasFurnishings.register("dome_bench",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,1,16,16,15}));
        ChristmasFurnishings.register("dome_seat",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,8.8,new double[]{2.5,0,3,13.5,15,13.5}));
        HomeInteriors.cabinet("dome_locker",Blocks.IRON_BLOCK);
        HomeInteriors.cabinet("dome_archive",Blocks.IRON_BLOCK);
        ChristmasFurnishings.register("dome_negative",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,13.5,16,16,16}));
        ChristmasFurnishings.register("dome_camera",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,0,15,15.5,14.5}));
        ChristmasFurnishings.register("dome_hood",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,2,1,15.5,16,15}));
        ChristmasFurnishings.register("dome_optics",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2,15,2.5,14}));
        ChristmasFurnishings.register("dome_log",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,0.5,15,2,13.5}));
        ChristmasFurnishings.register("dome_stencil",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("dome_poster",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,13.5,16,16,16}));
        ChristmasFurnishings.register("dome_board",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.Desk(p,new double[]{0,0,11.5,16,16,16}));
    }
}
