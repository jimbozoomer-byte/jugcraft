package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Shapes follow the north-facing furniture, rotated on placement. */
final class WorksFurnishings {
    private WorksFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("works_meter",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.PublicWorkshop.Meter(p,new double[]{0,0,0.5,16,16,16}));
        ChristmasFurnishings.register("works_lamp",Blocks.IRON_BLOCK,
                p -> new io.github.jimbozoomer.jugcraft.concordance.PublicWorkshop.InspectionLamp(p,new double[]{2,0,2,14,15.5,14}));
        ChristmasFurnishings.register("works_power",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.concordance.PublicWorkshop.Lesson(p,new double[]{0,0,12,16,16,16},"technology_start"));
        ChristmasFurnishings.register("works_magic",Blocks.DARK_OAK_PLANKS,
                p -> new io.github.jimbozoomer.jugcraft.concordance.PublicWorkshop.Lesson(p,new double[]{0,0,12,16,16,16},"magic_start"));
        ChristmasFurnishings.register("works_tile",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_arrow",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_return",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_porcelain",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_column",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,1.5,14.5,16,14.5}));
        ChristmasFurnishings.register("works_base",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_capital",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_frieze",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_rose",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 9),new double[]{0,0,1,16,16,15}));
        ChristmasFurnishings.register("works_lancet",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{0,0,1,16,16,15}));
        ChristmasFurnishings.register("works_transom",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{0,0,1,16,16,15}));
        ChristmasFurnishings.register("works_bullseye",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{2,2,9,14,14,16}));
        ChristmasFurnishings.register("works_globe",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 15),new double[]{3,1.5,3,13,16,13}));
        ChristmasFurnishings.register("works_paired",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{0.5,2,7.5,15.5,12,16}));
        ChristmasFurnishings.register("works_grate",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_bench",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        HomeInteriors.cabinet("works_drawer",Blocks.DARK_OAK_PLANKS);
        HomeInteriors.cabinet("works_cabinet",Blocks.DARK_OAK_PLANKS);
        ChristmasFurnishings.register("works_seat",Blocks.DARK_OAK_PLANKS,
                p -> new HomeInteriors.Chair(p,9.2,new double[]{2.5,0,2.5,13.5,10,13.5}));
        ChristmasFurnishings.register("works_desk",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("works_lectern",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2.5,14.5,15,13.5}));
        ChristmasFurnishings.register("works_board",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,13.5,16,16,16}));
        ChristmasFurnishings.register("works_winding",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,7,13}));
        ChristmasFurnishings.register("works_armature",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,10,13}));
        ChristmasFurnishings.register("works_flywheel",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,14.5,13}));
        ChristmasFurnishings.register("works_bearing",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,9.5,13}));
        ChristmasFurnishings.register("works_pulley",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,8.5,13}));
        ChristmasFurnishings.register("works_wire",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,9.5,13}));
        ChristmasFurnishings.register("works_insulators",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,9,13}));
        ChristmasFurnishings.register("works_disconnect",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{2,0,4,14,11,12}));
        ChristmasFurnishings.register("works_coil",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,13.5,13}));
        ChristmasFurnishings.register("works_capacitor",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,14,12}));
        ChristmasFurnishings.register("works_horseshoe",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,11,13}));
        ChristmasFurnishings.register("works_bridge",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,4,13}));
        ChristmasFurnishings.register("works_dial",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,10,13}));
        ChristmasFurnishings.register("works_electroscope",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,15,13}));
        ChristmasFurnishings.register("works_crystal",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,13,13}));
        ChristmasFurnishings.register("works_prism",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,8,13}));
        ChristmasFurnishings.register("works_lens",Blocks.IRON_BLOCK,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,12.5,13}));
        ChristmasFurnishings.register("works_samples",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,2.5,15,4,13}));
        ChristmasFurnishings.register("works_schematic",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,13.5,16,16,16}));
        ChristmasFurnishings.register("works_notebook",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,3.5,14,1.5,12.5}));
        ChristmasFurnishings.register("works_chalk",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,5.5,12.5,2.5,10.5}));
        HomeInteriors.cabinet("works_kit",Blocks.DARK_OAK_PLANKS);
    }
}
