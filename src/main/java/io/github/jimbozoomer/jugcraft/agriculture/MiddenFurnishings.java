package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.academy.AcademyMidden;
import io.github.jimbozoomer.jugcraft.academy.AcademySecrets;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

/** The forge and shelter use the same registration and facing rules as other College furniture. */
final class MiddenFurnishings {
    private MiddenFurnishings() {}

    private static final class Arch extends FacingDecorationBlock {
        Arch(Properties p) {
            super(p,new double[][]{{0,0,0,3,13,16},{13,0,0,16,13,16},{0,13,0,16,16,16},
                    {3,10,0,5,13,16},{11,10,0,13,13,16}});
        }
    }

    static void register() {
        ChristmasFurnishings.register("college_glass_hearth",Blocks.STONE,
                AcademyMidden.Hearth::new);
        ChristmasFurnishings.register("college_foot_bellows",Blocks.DARK_OAK_PLANKS,
                p -> new AcademySecrets.Story(p,new double[]{0,0,0.5,15,9,15.5},"arrange_hearth"));
        ChristmasFurnishings.register("college_star_mould",Blocks.STONE,
                p -> new AcademySecrets.Story(p,new double[]{1,0,2,15,5.5,14},"arrange_hearth"));
        ChristmasFurnishings.register("college_glass_guide",Blocks.DARK_OAK_PLANKS,
                p -> new AcademySecrets.Story(p,new double[]{0.5,0,2.5,15.5,1.5,14.5},"formula"));
        ChristmasFurnishings.register("college_kiln_arch",Blocks.STONE,
                Arch::new);
        ChristmasFurnishings.register("college_annealer",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_gathering_rods",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4.5,14.5,15.5,11.5}));
        ChristmasFurnishings.register("college_cullet",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,3.5,13}));
        ChristmasFurnishings.register("college_glass_scale",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,5,16,14,11}));
        ChristmasFurnishings.register("college_sand_bin",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,1.5,15.5,14,14.5}));
        ChristmasFurnishings.register("college_blanks",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,7,13}));
        ChristmasFurnishings.register("college_quench",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,1.5,15.5,10,14.5}));
        ChristmasFurnishings.register("college_furnace_tile",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_fire_flue",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,2.5,13.5,16,13.5}));
        ChristmasFurnishings.register("college_survey_map",Blocks.DARK_OAK_PLANKS,
                AcademyMidden.Chart::new);
        ChristmasFurnishings.register("college_quiet_wall",Blocks.STONE,
                p -> new AcademySecrets.Shelf(p,true));
        ChristmasFurnishings.register("college_lost_surveyor",Blocks.STONE,
                p -> new AcademySecrets.Story(p,new double[]{1,0,2,15,15,14},"surveyor"));
        ChristmasFurnishings.register("college_way_light",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 12),new double[]{2,0,2,14,13.5,14}));
        ChristmasFurnishings.register("college_travelling_cot",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,7,13}));
        ChristmasFurnishings.register("college_heavy_pack",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3.5,15,14,12.5}));
        ChristmasFurnishings.register("college_trail_stove",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 8),new double[]{2.5,0,2.5,13.5,9.5,13.5}));
        ChristmasFurnishings.register("college_field_kettle",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3.5,13,13,12.5}));
        ChristmasFurnishings.register("college_route_board",Blocks.DARK_OAK_PLANKS,
                p -> new AcademySecrets.Story(p,new double[]{1,0,3.5,15,14,12.5},"find_map"));
        ChristmasFurnishings.register("college_field_tea",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,5,13}));
        ChristmasFurnishings.register("college_sample_case",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,11,13}));
        ChristmasFurnishings.register("college_safety_rope",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,0.5,14,4,13}));
        ChristmasFurnishings.register("college_rations",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,5,13}));
        ChristmasFurnishings.register("college_bunk_locker",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,15.5}));
        ChristmasFurnishings.register("college_refuge_log",Blocks.DARK_OAK_PLANKS,
                p -> new AcademySecrets.Story(p,new double[]{0.5,0,2.5,15.5,1.5,14.5},"log"));
        ChristmasFurnishings.register("college_path_inlay",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_bottle_dawn",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3,0,2.5,13,15,13}));
        ChristmasFurnishings.register("college_bottle_tide",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3,0,2.5,13,14,13}));
        ChristmasFurnishings.register("college_bottle_dusk",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3,0,2.5,13,15.5,13}));
        ChristmasFurnishings.register("college_bottle_ember",Blocks.STONE,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3.5,0,3,12.5,13,12.5}));
        ChristmasFurnishings.register("college_cast_vessel",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_cast_dust",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_cast_star",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
    }
}
