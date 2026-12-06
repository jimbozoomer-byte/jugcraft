package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.academy.AcademyPracticals;
import net.minecraft.world.level.block.Blocks;

/** North-facing outlines are rotated on placement. See tools/home_practical.py. */
final class PracticalFurnishings {
    private PracticalFurnishings() {}

    static void register() {
        ChristmasFurnishings.register("college_lab_radiance",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{1,0,1.5,15,14,14.5},"radiance"));
        ChristmasFurnishings.register("college_manual_radiance",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"radiance"));
        ChristmasFurnishings.register("college_bench_radiance",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_radiance",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_beam_splitter",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3.5,15,8,12.5}));
        ChristmasFurnishings.register("college_sun_mirror",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,13,12}));
        ChristmasFurnishings.register("college_lux_steps",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 10),new double[]{2,0,4.5,14,10.5,11.5}));
        ChristmasFurnishings.register("college_iris_wheel",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,5,13,13,11}));
        ChristmasFurnishings.register("college_solar_orb",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 13),new double[]{3,0,3,13,11.5,13}));
        ChristmasFurnishings.register("college_phial_bank",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 6),new double[]{1,0,5.5,15,7,10.5}));
        ChristmasFurnishings.register("college_lab_ember",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{1,0,1.5,15,15,14.5},"ember"));
        ChristmasFurnishings.register("college_manual_ember",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"ember"));
        ChristmasFurnishings.register("college_bench_ember",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_ember",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_crucibles",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{1,0,3,14,4.5,14}));
        ChristmasFurnishings.register("college_heat_scale",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,5.5,15.5,7,10.5}));
        ChristmasFurnishings.register("college_char_samples",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,4,15.5,3.5,12}));
        ChristmasFurnishings.register("college_flame_guard",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,5.5,15.5,12,10.5}));
        ChristmasFurnishings.register("college_kiln_gloves",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,4.5,14.5,2,13.5}));
        ChristmasFurnishings.register("college_quench_pot",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,2.5,15.5,7,13.5}));
        ChristmasFurnishings.register("college_lab_rime",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{1,0,1.5,15,14,14.5},"rime"));
        ChristmasFurnishings.register("college_manual_rime",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"rime"));
        ChristmasFurnishings.register("college_bench_rime",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_rime",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_ice_core",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,13.5,12}));
        ChristmasFurnishings.register("college_frost_lens",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3.5,13,14,12.5}));
        ChristmasFurnishings.register("college_cold_box",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2.5,14.5,14,13}));
        ChristmasFurnishings.register("college_snow_gauge",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,15,12}));
        ChristmasFurnishings.register("college_frost_flower",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,4,13.5,14,12}));
        ChristmasFurnishings.register("college_ice_stack",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,5,15.5,5,11}));
        ChristmasFurnishings.register("college_lab_strata",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{0,0,1.5,16,14,14.5},"strata"));
        ChristmasFurnishings.register("college_manual_strata",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"strata"));
        ChristmasFurnishings.register("college_bench_strata",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_strata",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_arch_left",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3,16,12.5,13}));
        ChristmasFurnishings.register("college_arch_right",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,3,16,12.5,13}));
        ChristmasFurnishings.register("college_fault_model",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,3,15.5,10,13}));
        ChristmasFurnishings.register("college_plumb",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,6.5,13,14,9.5}));
        ChristmasFurnishings.register("college_geode",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,10,13}));
        ChristmasFurnishings.register("college_rock_sieve",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3,14.5,2,13}));
        ChristmasFurnishings.register("college_lab_tempest",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{1,0,1.5,15,15.5,14.5},"tempest"));
        ChristmasFurnishings.register("college_manual_tempest",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"tempest"));
        ChristmasFurnishings.register("college_bench_tempest",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_tempest",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_wind_cups",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,12.5,16}));
        ChristmasFurnishings.register("college_wind_sock",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,5.5,15.5,15,10.5}));
        ChristmasFurnishings.register("college_cloud_mobile",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,5,14,14.5,11}));
        ChristmasFurnishings.register("college_pressure",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,9,12}));
        ChristmasFurnishings.register("college_rain_glass",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{4,0,4,12,11.5,12}));
        ChristmasFurnishings.register("college_signal_flags",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,5.5,14.5,16,10.5}));
        ChristmasFurnishings.register("college_lab_verdance",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{1,0,1.5,15,12,14.5},"verdance"));
        ChristmasFurnishings.register("college_manual_verdance",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"verdance"));
        ChristmasFurnishings.register("college_bench_verdance",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_verdance",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_seedlings",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,3.5,14.5,6,12.5}));
        ChristmasFurnishings.register("college_press_leaf",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,2,14.5,5,12.5}));
        ChristmasFurnishings.register("college_root_glass",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2.5,0,6.5,13.5,13.5,9.5}));
        ChristmasFurnishings.register("college_fern_arch",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,5.5,15.5,14.5,9}));
        ChristmasFurnishings.register("college_rose_cloche",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,3.5,12.5,12.5,12.5}));
        ChristmasFurnishings.register("college_sprout_jars",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,5.5,15,7.5,10.5}));
        ChristmasFurnishings.register("college_lab_echo",Blocks.STONE,
                p -> new AcademyPracticals.Carillon(p,new double[]{1,0,1.5,15,15.5,14.5}));
        ChristmasFurnishings.register("college_manual_echo",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"echo"));
        ChristmasFurnishings.register("college_bench_echo",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_echo",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_note_low",Blocks.STONE,
                p -> new AcademyPracticals.Aid(p,new double[]{2.5,0,4.5,13.5,13,11.5},"note_low"));
        ChristmasFurnishings.register("college_note_mid",Blocks.STONE,
                p -> new AcademyPracticals.Aid(p,new double[]{2.5,0,4.5,13.5,13,11.5},"note_mid"));
        ChristmasFurnishings.register("college_note_high",Blocks.STONE,
                p -> new AcademyPracticals.Aid(p,new double[]{2.5,0,4.5,13.5,13,11.5},"note_high"));
        ChristmasFurnishings.register("college_wax_rolls",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,3.5,14,7,12.5}));
        ChristmasFurnishings.register("college_tuning_forks",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1.5,0,5.5,14.5,12.5,10.5}));
        ChristmasFurnishings.register("college_ear_trumpet",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3,0,4.5,14,9.5,11.5}));
        ChristmasFurnishings.register("college_lab_hollow",Blocks.STONE,
                p -> new AcademyPracticals.Instrument(p,new double[]{1,0,1.5,15,14,14.5},"hollow"));
        ChristmasFurnishings.register("college_manual_hollow",Blocks.DARK_OAK_PLANKS,
                p -> new AcademyPracticals.Aid(p,new double[]{3,0,0.5,12.5,2.5,14},"hollow"));
        ChristmasFurnishings.register("college_bench_hollow",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_medallion_hollow",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,16,16}));
        ChristmasFurnishings.register("college_shadow_screen",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{0.5,0,6,15.5,13,10}));
        ChristmasFurnishings.register("college_night_mask",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,4,12.5,14,12}));
        ChristmasFurnishings.register("college_night_moth",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{1,0,7,15,12,9}));
        ChristmasFurnishings.register("college_ink_well",Blocks.DARK_OAK_PLANKS,
                p -> new FacingDecorationBlock(p,new double[]{2,0,5,14,10.5,11}));
        ChristmasFurnishings.register("college_mirror_shards",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,14.5,13}));
        ChristmasFurnishings.register("college_veil",Blocks.STONE,
                p -> new FacingDecorationBlock(p,new double[]{3.5,0,4,12.5,12.5,12}));
    }
}
