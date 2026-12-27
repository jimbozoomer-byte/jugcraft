package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * Search terms for registered workshop products. Adapted from the supplied recipe
 * viewer aliases, including the old Jugcraft station names players still know.
 * Never use these names for ingredient matching or actual recipe substitution.
 */
public final class WorkshopAliases {
    private WorkshopAliases() {}

    // These are search destinations only. Some old catalogs now span more than one station.
    private static final Map<String, List<String>> REPLACEMENTS = Map.ofEntries(
            Map.entry("coal_generator", List.of("heat_generator")),
            Map.entry("electric_furnace", List.of("energized_smelter")),
            Map.entry("crusher", List.of("juganism_crusher", "pulverizer")),
            Map.entry("circuit_assembler", List.of("metallurgic_infuser", "jimta_assembly_table", "jimta_integration_table")),
            Map.entry("bio_generator", List.of("juganism_bio_generator")),
            Map.entry("gas_burning_generator", List.of("juganism_gas_burning_generator")),
            Map.entry("chemical_infuser", List.of("juganism_chemical_infuser", "bulk_chemical_infuser")),
            Map.entry("chemical_oxidizer", List.of("juganism_chemical_oxidizer", "bulk_chemical_oxidizer")),
            Map.entry("acid_concentrator", List.of("brine_concentrator")),
            Map.entry("biogas_cleaner", List.of("gas_cleaning_rack")),
            Map.entry("digestate_separator", List.of("aluminate_filter_press")),
            Map.entry("chloride_dryer", List.of("alumina_calciner")),
            Map.entry("ptfe_sintering_oven", List.of("alumina_calciner")));
    private static final Map<String, List<String>> TERMS = terms();

    public static boolean retiredStation(Identifier key) {
        return key != null && key.getNamespace().equals(Jugcraft.MOD_ID) && REPLACEMENTS.containsKey(key.getPath());
    }

    public static List<String> of(Identifier key) {
        if (key == null || !key.getNamespace().equals(Jugcraft.MOD_ID)) return List.of();
        return TERMS.getOrDefault(key.getPath(), List.of());
    }

    private static Map<String, List<String>> terms() {
        var names = new HashMap<String, List<String>>();
        for (String tier : List.of("basic", "advanced", "elite", "ultimate")) {
            names.put(tier + "_circuit", List.of(tier + " control circuit"));
            names.put(tier + "_tier_installer", List.of("factory installer", "machine upgrade"));
            names.put(tier + "_energy_cube", List.of("energy storage", "battery", "item charger"));
            names.put(tier + "_induction_cell", List.of("induction matrix", "energy storage", "battery"));
            names.put(tier + "_induction_provider", List.of("induction matrix", "energy throughput"));
            names.put(tier + "_bin", List.of("drawer", "item storage"));
            names.put(tier + "_fluid_tank", List.of("fluid storage"));
            names.put(tier + "_chemical_tank", List.of("chemical storage", "gas storage", "slurry storage"));
            names.put(tier + "_universal_cable", List.of("energy transfer", "power cable"));
            names.put(tier + "_mechanical_pipe", List.of("fluid transfer", "fluid pipe"));
            names.put(tier + "_logistical_transporter", List.of("item transfer", "item pipe"));
            names.put(tier + "_pressurized_tube", List.of("gas transfer", "chemical transfer", "slurry transfer"));
            names.put(tier + "_thermodynamic_conductor", List.of("heat transfer"));
        }
        names.put("juganism_gas_burning_generator", List.of("ethene generator", "ethylene generator"));
        names.put("energized_smelter", List.of("smelting"));
        names.put("metallurgic_infuser", List.of("infusing"));
        names.put("juganism_crusher", List.of("crushing"));
        names.put("enrichment_chamber", List.of("enriching"));
        names.put("osmium_compressor", List.of("compressing"));
        names.put("combiner", List.of("combining"));
        names.put("purification_chamber", List.of("purifying"));
        names.put("chemical_injection_chamber", List.of("injecting"));
        names.put("precision_sawmill", List.of("sawing"));
        names.put("configurator", List.of("wrench", "diagnostic tool"));
        names.put("configuration_card", List.of("diagnostic tool"));
        names.put("network_reader", List.of("diagnostic tool"));
        names.put("juganism_anchor_upgrade", List.of("chunk loader", "augment"));
        names.put("dimensional_stabilizer", List.of("chunk loader"));
        names.put("juganism_muffling_upgrade", List.of("sound muffler", "augment"));
        names.put("juganism_speed_upgrade", List.of("overclocker", "augment"));
        names.put("juganism_energy_upgrade", List.of("energy storage", "augment"));
        names.put("juganism_stone_generator_upgrade", List.of("hole filler", "augment"));
        names.put("modification_station", List.of("unit installer", "module installer"));
        names.put("energy_tablet", List.of("energy storage", "battery"));
        names.put("crafting_formula", List.of("crafting pattern"));
        names.put("formulaic_assemblicator", List.of("auto crafter", "autocrafter"));
        names.put("fluidic_plenisher", List.of("fluid placer", "reverse pump"));
        names.put("oredictionificator", List.of("tag converter"));
        names.put("rotary_condensentrator", List.of("fluid to gas", "gas to fluid", "rotary decondensentrator"));
        names.put("quantum_entangloporter", List.of("ender tank", "tesseract", "item transfer", "energy transfer"));
        names.put("logistical_sorter", List.of("item transfer", "item filter"));
        names.put("restrictive_transporter", List.of("item transfer", "item pipe"));
        names.put("diversion_transporter", List.of("item transfer", "item pipe", "redstone control"));

        String qio = "quantum item orchestration";
        names.put("qio_autocrafter", List.of(qio, "auto crafter", "qio auto crafter"));
        names.put("qio_dashboard", List.of(qio, "qio crafting grid", "qio crafting terminal"));
        names.put("portable_qio_dashboard", List.of(qio, "wireless qio crafting grid", "wireless qio crafting terminal"));
        names.put("qio_redstone_adapter", List.of(qio, "qio level emitter"));
        names.put("qio_drive_array", List.of(qio, "qio drive bay"));
        names.put("qio_exporter", List.of(qio, "item transfer"));
        names.put("qio_importer", List.of(qio, "item transfer"));
        for (String size : List.of("base", "hyper_dense", "time_dilating", "supermassive"))
            names.put("qio_drive_" + size, List.of(qio, "item storage", "item cell", "item disk"));

        names.put("walkie_talkie", List.of("radio"));
        names.put("module_nutritional_injection_unit", List.of("auto feeder"));
        names.put("module_gravitational_modulating_unit", List.of("creative flight"));
        for (String piece : List.of("helmet", "bodyarmor", "pants", "boots"))
            names.put("mekasuit_" + piece, List.of("power armor"));
        for (String piece : List.of("mask", "gown", "pants", "boots"))
            names.put("juganism_hazmat_" + piece, List.of("radiation protection"));
        for (String runner : List.of("free_runners", "free_runners_armored"))
            names.put(runner, List.of("fall protection", "long fall boots", "step assist"));
        REPLACEMENTS.forEach((old, stations) -> {
            for (String station : stations) {
                var terms = new ArrayList<>(names.getOrDefault(station, List.of()));
                terms.add(old.replace('_', ' '));
                if (old.equals("chloride_dryer")) terms.add("chloride drying oven");
                names.put(station, List.copyOf(terms));
            }
        });
        return Map.copyOf(names);
    }
}
