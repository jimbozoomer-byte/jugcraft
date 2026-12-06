package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class KettleFurnishings {
    private KettleFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("kettle_bakery",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.town.TavernFittings.Board(p,new double[]{0,0,12.5,16,16,16},true));
        ChristmasFurnishings.register("kettle_supper",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.town.TavernFittings.Board(p,new double[]{0,0,12.5,16,16,16},false));
        ChristmasFurnishings.register("kettle_sign",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0.5,6.5,16,15.5,9.5}));
        ChristmasFurnishings.register("kettle_bar",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("kettle_corner",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("kettle_back",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,8,16,16,16}));
        HomeInteriors.cabinet("kettle_drawer",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("kettle_seat",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,12.03,new double[]{2,0,2,14,12.5,14}));
        ChristmasFurnishings.register("kettle_booth",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,8.1,new double[]{0,0,1,16,16,16}));
        ChristmasFurnishings.register("kettle_table",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("kettle_runner",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,0,15,0.5,16}));
        ChristmasFurnishings.register("kettle_lamp",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 12),new double[]{3,0,3,13,11,13}));
        ChristmasFurnishings.register("kettle_pendant",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3,4.5,3,13,16,13}));
        ChristmasFurnishings.register("kettle_bell",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.town.TavernFittings.Bell(p,new double[]{4,0,4,12,5,12}));
        ChristmasFurnishings.register("kettle_keys",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,2,12.5,15.5,14,16}));
        ChristmasFurnishings.register("kettle_book",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3.5,15.5,8,12.5}));
        ChristmasFurnishings.register("kettle_kettle",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,4,13,10.5,12}));
        ChristmasFurnishings.register("kettle_pot",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,4,14,6.5,12}));
        ChristmasFurnishings.register("kettle_cups",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,5,14,6.5,11}));
        ChristmasFurnishings.register("kettle_sugar",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,4,13,4.5,12}));
        ChristmasFurnishings.register("kettle_napkins",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,7.5,14}));
        ChristmasFurnishings.register("kettle_scales",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,4.5,16,12,11.5}));
        ChristmasFurnishings.register("kettle_cover",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,5.5,14}));
        ChristmasFurnishings.register("kettle_tray",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3.5,13.5,1.5,12.5}));
    }
}
