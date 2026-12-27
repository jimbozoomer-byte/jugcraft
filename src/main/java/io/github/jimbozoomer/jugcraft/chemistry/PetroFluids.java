package io.github.jimbozoomer.jugcraft.chemistry;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * The petroleum fluids of the Chemistry branch's oil line (docs/branches/CHEMISTRY.md). Each is a real fluid with a
 * source and a flowing form, a liquid block and a bucket, so it works with Jugcraft's pumps, pipes and tanks and
 * with any other mod's through Fabric's fluid API. Names and flow come from FLUIDS in tools/petro.py.
 */
public final class PetroFluids {
	/** One fluid. Filled in by {@link #register}; the fluid classes read it once registration is done. */
	public static final class Entry {
		private final String id;
		private final int tickDelay;
		private final int slope;
		private final int dropOff;
		private final int color;
		private FlowingFluid source;
		private FlowingFluid flowing;
		private LiquidBlock block;
		private Item bucket;

		Entry(String id, int tickDelay, int slope, int dropOff, int color) {
			this.id = id;
			this.color = color;
			this.tickDelay = tickDelay;
			this.slope = slope;
			this.dropOff = dropOff;
		}

		public String id() {
			return id;
		}

		/** ARGB colour for tank gauges (the middle shade of its texture). */
		public int color() {
			return color;
		}

		public FlowingFluid source() {
			return source;
		}

		public FlowingFluid flowing() {
			return flowing;
		}

		public LiquidBlock block() {
			return block;
		}

		public Item bucket() {
			return bucket;
		}

		int tickDelay() {
			return tickDelay;
		}

		int slope() {
			return slope;
		}

		int dropOff() {
			return dropOff;
		}
	}

	/** A gas: a fluid with no block or bucket (see {@link GasFluid}), and its gauge colour. */
	public record Gas(String id, Fluid fluid, int color) {
	}

	public static final Map<String, Entry> FLUIDS = new LinkedHashMap<>();
	public static final Map<String, Gas> GASES = new LinkedHashMap<>();
	/** Liquid crude oil: from reservoirs and oil sand; refined into fuels. */
	public static Entry CRUDE_OIL;
	/** Distillation fractions: light naphtha (for gasoline), diesel, and heavy fuel oil (for cracking). */
	public static Entry NAPHTHA;
	public static Entry DIESEL;
	public static Entry HEAVY_FUEL_OIL;
	/** Reformed naphtha: high-octane gasoline. */
	public static Entry GASOLINE;
	/** Water thickened with sand and a gelling agent: what the fracking rig pumps down the well. */
	public static Entry FRACKING_FLUID;
	/** What comes back up a fracked well with the oil: dirty water, to be treated. */
	public static Entry FLOWBACK_WATER;
	/** Vacuum distillation of heavy fuel oil: lubricant (machine upkeep). */
	public static Entry LUBRICANT;
	/** The lightest fraction: refinery gas (fuel gas, and later plastics). */
	public static Gas REFINERY_GAS;
	/** Salt dissolved in water, for the electrolytic cell. */
	public static Entry BRINE;
	public static Entry LITHIUM;
	public static Entry LIQUID_ETHENE;
    public static Gas DEUTERIUM;
    public static Gas STEAM;
    public static Entry HEAVY_WATER;
    public static Entry NUTRITIONAL_PASTE;
	/** Sodium hydroxide solution from brine electrolysis: the base for digesting bauxite. */
	public static Entry LYE;
	/** Gases from brine electrolysis: chlorine (at the anode) and hydrogen (at the cathode). */
	public static Gas CHLORINE;
	public static Gas HYDROGEN;
	/** Sulfur burnt and absorbed in water: the acid for fertilizer and leaching. */
	public static Entry SULFURIC_ACID;
	public static Entry HYDROCHLORIC_ACID;
	public static Entry DIGESTATE;
	public static Gas RAW_BIOGAS;
	public static Gas CLEAN_BIOGAS;
	/** Nitrogen chemistry (batch 12): air separated into nitrogen and oxygen; ammonia from them and hydrogen. */
	public static Gas NITROGEN;
	public static Gas OXYGEN;
	public static Gas AMMONIA;
	/** The scarce third part of air (batch 13): a shielding gas. */
	public static Gas ARGON;
	/** Cracked out of naphtha and polymerized into synthetic rubber (batch 14). */
	public static Gas BUTADIENE;
	/** Chlorine joined to refinery gas, polymerized into PVC (batch 15). */
	public static Gas VINYL_CHLORIDE;
	/** Ammonia burnt in oxygen and absorbed in water (the Ostwald process). */
	public static Entry NITRIC_ACID;
	public static Entry ETHYLENE_DICHLORIDE;
	/** Vanadium leached into sulfuric acid (batch 17): the flow battery's electrolyte. */
	public static Entry VANADIUM_ELECTROLYTE;
	/** Crops fermented in the chemical reactor (batch 26): fuel for the gas turbine and the advanced engine. */
	public static Entry BIOETHANOL;
	public static Entry ANTIBIOTIC_BROTH;
	public static Entry ORGANIC_PROCESS_STOCK;
	public static Entry BEVERAGE_WASH;
	public static Entry REFINED_BEVERAGE_STOCK;
	/** Refinery upgrades (batch 29): hydrotreated diesel, gasoline blended with bioethanol, and the sour gas left over. */
	public static Entry PREMIUM_DIESEL;
	public static Entry PREMIUM_GASOLINE;
	public static Gas HYDROGEN_SULFIDE;
	/** Hydroponics (batch 33): fertilizer dissolved in water, for the hydroponic bay. */
	public static Entry NUTRIENT_SOLUTION;
	/** Batch 43: liquid fuels. */
	public static Entry KEROSENE;
	public static Entry LIQUID_OXYGEN;
	/** The starter gas and acid factory: hydrogen burnt in chlorine in the Chemical Infuser. */
	public static Gas HYDROGEN_CHLORIDE;
	/** The starter gas and acid factory: sulfur burnt in oxygen in the Chemical Oxidizer. */
	public static Gas SULFUR_DIOXIDE;
	/** Coal burnt in oxygen in the Chemical Oxidizer: the carbon feed of methanation. */
	public static Gas CARBON_DIOXIDE;
	/** Carbon dioxide and hydrogen over the Chemical Infuser's nickel bed: the Gas Burning Generator's second fuel. */
	public static Gas METHANE;
	public static Gas BIOGAS;
	public static Gas RAW_SYNGAS;
	public static Gas CARBON_MONOXIDE;
	public static Gas SULFUR_TRIOXIDE;

	public static Gas DIRTY_SYNTHESIS_GAS;

	public static Entry GRAIN_MASH;
	public static Entry ETHANOL_BROTH;
	public static Entry STILLAGE;
	public static Entry ALUMINATE_SLURRY;

	public static Gas FERMENTATION_EXHAUST;

	private PetroFluids() {
	}

	/** The entry for a petroleum fluid (source or flowing), or null for any other fluid. */
	public static @Nullable Entry of(Fluid fluid) {
		for (Entry entry : FLUIDS.values()) {
			if (fluid == entry.source || fluid == entry.flowing) {
				return entry;
			}
		}
		return null;
	}

	/** ARGB gauge colour for a petroleum fluid or gas, or 0 if it is neither. */
	public static int gaugeColor(Fluid fluid) {
		Entry entry = of(fluid);
		if (entry != null) {
			return entry.color();
		}
		for (Gas gas : GASES.values()) {
			if (gas.fluid() == fluid) {
				return gas.color();
			}
		}
		return 0;
	}

	public static Entry CONCENTRATED_SULFURIC_ACID;
	public static Entry CHLOROFORM;
	public static Gas HYDROGEN_FLUORIDE;
	public static Gas CHLORODIFLUOROMETHANE;
	public static Gas TETRAFLUOROETHYLENE;
	/** Vinyl acetate (docs/features/pvac-glue.md), polymerized into PVAc wood glue. */
	public static Gas VINYL_ACETATE;
	/** Methane and chlorine (docs/features/silicone.md), reacted over silicon into silicone rubber. */
	public static Gas METHYL_CHLORIDE;
	public static Gas SODIUM;
	public static Gas NUTRITIONAL_PASTE_VAPOR, NUTRIENT_SOLUTION_GAS, UNSTABLE_DIMENSIONAL_GAS, UU_MATTER;
	public static Gas WATER_VAPOR, SULFURIC_ACID_VAPOR, BRINE_VAPOR;

	public static Entry OXYGENATED_PROCESS_WATER;
	public static Entry HYDROGEN_PEROXIDE;
	public static Entry ELECTRONIC_SULFURIC_ACID;
	public static Entry TMAH_DEVELOPER;
	public static Entry SEMICONDUCTOR_PHOTORESIST;
	public static Entry SPENT_WAFER_MIXTURE;
	public static void register() {

		CRUDE_OIL = fluid("crude_oil", 20, 2, 2, 0xFF1E1711, MapColor.COLOR_BLACK);
		NAPHTHA = fluid("naphtha", 5, 4, 1, 0xFFBEAA64, MapColor.COLOR_YELLOW);
		DIESEL = fluid("diesel", 8, 3, 1, 0xFFAA6E19, MapColor.COLOR_ORANGE);
		HEAVY_FUEL_OIL = fluid("heavy_fuel_oil", 30, 2, 2, 0xFF261E12, MapColor.COLOR_BLACK);
		LUBRICANT = fluid("lubricant", 25, 2, 2, 0xFF8C7D28, MapColor.COLOR_YELLOW);
		GASOLINE = fluid("gasoline", 4, 4, 1, 0xFFC86446, MapColor.COLOR_RED);
		FRACKING_FLUID = fluid("fracking_fluid", 6, 3, 1, 0xFF8296A0, MapColor.COLOR_LIGHT_GRAY);
		FLOWBACK_WATER = fluid("flowback_water", 5, 4, 1, 0xFF645C48, MapColor.COLOR_BROWN);
		REFINERY_GAS = gas("refinery_gas", 0xFFB8C4D0);
		BRINE = fluid("brine", 5, 4, 1, 0xFFB4C8D2, MapColor.COLOR_LIGHT_BLUE);
		LYE = fluid("lye", 6, 4, 1, 0xFFDCDCC0, MapColor.SNOW);
		CHLORINE = gas("chlorine", 0xFFB4D25A);
		HYDROGEN = gas("hydrogen", 0xFFDCE6F0);
		SULFURIC_ACID = fluid("sulfuric_acid", 6, 4, 1, 0xFFD2C850, MapColor.COLOR_YELLOW);
		NITROGEN = gas("nitrogen", 0xFF96A8D6);
		OXYGEN = gas("oxygen", 0xFF78B4E0);
		AMMONIA = gas("ammonia", 0xFFB096D4);
		ARGON = gas("argon", 0xFFC8A0E6);
		BUTADIENE = gas("butadiene", 0xFFC8D0AA);
		VINYL_CHLORIDE = gas("vinyl_chloride", 0xFFD6DEB6);
		NITRIC_ACID = fluid("nitric_acid", 5, 4, 1, 0xFFE2D48C, MapColor.COLOR_YELLOW);
		VANADIUM_ELECTROLYTE = fluid("vanadium_electrolyte", 6, 4, 1, 0xFF2C3E96, MapColor.COLOR_BLUE);
		BIOETHANOL = fluid("bioethanol", 4, 4, 1, 0xFFE2D6A4, MapColor.SAND);
		PREMIUM_DIESEL = fluid("premium_diesel", 8, 3, 1, 0xFFE4C464, MapColor.GOLD);
		PREMIUM_GASOLINE = fluid("premium_gasoline", 4, 4, 1, 0xFFECA082, MapColor.COLOR_PINK);
		HYDROGEN_SULFIDE = gas("hydrogen_sulfide", 0xFFCCCC7E);
		NUTRIENT_SOLUTION = fluid("nutrient_solution", 5, 4, 1, 0xFF6EAA64, MapColor.COLOR_GREEN);
		KEROSENE = fluid("kerosene", 5, 4, 1, 0xFFE0E0C4, MapColor.SAND);
		LIQUID_OXYGEN = fluid("liquid_oxygen", 3, 4, 1, 0xFFA0C8EC, MapColor.COLOR_LIGHT_BLUE);
		HYDROCHLORIC_ACID = fluid("hydrochloric_acid", 5, 4, 1, 0xFFD2DCB4, MapColor.COLOR_LIGHT_GREEN);
		ETHYLENE_DICHLORIDE = fluid("ethylene_dichloride", 5, 4, 1, 0xFFCCD4A0, MapColor.COLOR_YELLOW);
		HYDROGEN_CHLORIDE = gas("hydrogen_chloride", 0xFFD4DCDA);
		SULFUR_DIOXIDE = gas("sulfur_dioxide", 0xFFDAD6B8);
		CARBON_DIOXIDE = gas("carbon_dioxide", 0xFFC4CAD4);
		METHANE = gas("methane", 0xFFAED4D0);
		BIOGAS = gas("biogas", 0xFFB8C2AA);
		RAW_SYNGAS = gas("raw_syngas", 0xFF9A9286);
		CARBON_MONOXIDE = gas("carbon_monoxide", 0xFFC2BED2);
		SULFUR_TRIOXIDE = gas("sulfur_trioxide", 0xFFE2DCBC);


		DIRTY_SYNTHESIS_GAS = gas("dirty_synthesis_gas", 0xFF625B4A);
		DIGESTATE = fluid("digestate", 12, 2, 2, 0xFF5D4E2F, MapColor.COLOR_BROWN);
		RAW_BIOGAS = gas("raw_biogas", 0xFF697446);
		CLEAN_BIOGAS = gas("clean_biogas", 0xFF76965E);

		GRAIN_MASH = fluid("grain_mash", 8, 3, 1, 0xFF77552B, MapColor.COLOR_BROWN);
		ETHANOL_BROTH = fluid("ethanol_broth", 8, 3, 1, 0xFF8B7240, MapColor.COLOR_BROWN);
		STILLAGE = fluid("stillage", 8, 3, 1, 0xFF5E452A, MapColor.COLOR_BROWN);
		ALUMINATE_SLURRY = fluid("aluminate_slurry", 8, 3, 1, 0xFF7D452E, MapColor.COLOR_BROWN);

		FERMENTATION_EXHAUST = gas("fermentation_exhaust", 0xFF928C76);

		SEAWATER = fluid("seawater", 8, 3, 1, 0xFF30687C, MapColor.COLOR_LIGHT_GRAY);
		MAGNESIUM_BRINE = fluid("magnesium_brine", 8, 3, 1, 0xFF5B7965, MapColor.COLOR_LIGHT_GRAY);
		MAGNESIUM_CHLORIDE_SOLUTION = fluid("magnesium_chloride_solution", 8, 3, 1, 0xFF77818B, MapColor.COLOR_LIGHT_GRAY);
		CRUDE_TITANIUM_CHLORIDE = fluid("crude_titanium_chloride", 8, 3, 1, 0xFF7D683B, MapColor.COLOR_LIGHT_GRAY);
		PURIFIED_TITANIUM_CHLORIDE = fluid("purified_titanium_chloride", 8, 3, 1, 0xFF6E8088, MapColor.COLOR_LIGHT_GRAY);
		SPENT_MINERAL_WASH = fluid("spent_mineral_wash", 8, 3, 1, 0xFF5A6948, MapColor.COLOR_LIGHT_GRAY);

		ETHYLENE = gas("ethylene", 0xFF648787);

		CONCENTRATED_SULFURIC_ACID = fluid("concentrated_sulfuric_acid", 8, 3, 1, 0xFF756E33, MapColor.COLOR_LIGHT_GRAY);
		CHLOROFORM = fluid("chloroform", 8, 3, 1, 0xFF567769, MapColor.COLOR_LIGHT_GRAY);
		HYDROGEN_FLUORIDE = gas("hydrogen_fluoride", 0xFF4E7B67);
		CHLORODIFLUOROMETHANE = gas("chlorodifluoromethane", 0xFF59708D);
		TETRAFLUOROETHYLENE = gas("tetrafluoroethylene", 0xFF69808A);
		VINYL_ACETATE = gas("vinyl_acetate", 0xFFD0D8CE);

		OXYGENATED_PROCESS_WATER = fluid("oxygenated_process_water", 8, 3, 1, 0xFF4C6E77, MapColor.COLOR_LIGHT_GRAY);
		HYDROGEN_PEROXIDE = fluid("hydrogen_peroxide", 8, 3, 1, 0xFF5C7B8B, MapColor.COLOR_LIGHT_GRAY);
		ELECTRONIC_SULFURIC_ACID = fluid("electronic_sulfuric_acid", 8, 3, 1, 0xFF757B51, MapColor.COLOR_LIGHT_GRAY);
		TMAH_DEVELOPER = fluid("tmah_developer", 8, 3, 1, 0xFF537763, MapColor.COLOR_LIGHT_GRAY);
		SEMICONDUCTOR_PHOTORESIST = fluid("semiconductor_photoresist", 8, 3, 1, 0xFF7D4C2C, MapColor.COLOR_LIGHT_GRAY);
		SPENT_WAFER_MIXTURE = fluid("spent_wafer_mixture", 8, 3, 1, 0xFF534E67, MapColor.COLOR_LIGHT_GRAY);

		PHOSPHATE_SLURRY = fluid("phosphate_slurry", 8, 3, 1, 0xFF5B573E, MapColor.COLOR_LIGHT_GRAY);
		PHOSPHORIC_ACID = fluid("phosphoric_acid", 8, 3, 1, 0xFF60786C, MapColor.COLOR_LIGHT_GRAY);

		SYNTHETIC_CRUDE = fluid("synthetic_crude", 8, 3, 1, 0xFF423927, MapColor.COLOR_LIGHT_GRAY);
		TREATED_PROCESS_WATER = fluid("treated_process_water", 8, 3, 1, 0xFF4C655F, MapColor.COLOR_LIGHT_GRAY);
		RECOVERY_CONCENTRATE = fluid("recovery_concentrate", 8, 3, 1, 0xFF524656, MapColor.COLOR_LIGHT_GRAY);
		LIQUID_METHANE = fluid("liquid_methane", 8, 3, 1, 0xFF48656D, MapColor.COLOR_LIGHT_GRAY);
		LIQUID_HYDROGEN = fluid("liquid_hydrogen", 8, 3, 1, 0xFF51607C, MapColor.COLOR_LIGHT_GRAY);
		HYDRAZINE = fluid("hydrazine", 8, 3, 1, 0xFF606749, MapColor.COLOR_LIGHT_GRAY);
		DINITROGEN_TETROXIDE = fluid("dinitrogen_tetroxide", 8, 3, 1, 0xFF734830, MapColor.COLOR_LIGHT_GRAY);
		// Hydrazine methylated with methyl chloride (docs/features/cola-and-mmh.md).
		MONOMETHYLHYDRAZINE = fluid("monomethylhydrazine", 8, 3, 1, 0xFF5A6A58, MapColor.COLOR_LIGHT_GRAY);
		METHYL_CHLORIDE = gas("methyl_chloride", 0xFF9ABA98);
		SODIUM = gas("sodium", 0xFFC6CCC8);
		WATER_VAPOR = gas("water_vapor", 0xFFBDDDEE);
		SULFURIC_ACID_VAPOR = gas("sulfuric_acid_vapor", 0xFFDACE6B);
		BRINE_VAPOR = gas("brine_vapor", 0xFFCCDBAB);
		gas("dirty_iron_slurry", 0xFF927663);
		gas("clean_iron_slurry", 0xFFAF8E77);
		gas("dirty_gold_slurry", 0xFFBEA059);
		gas("clean_gold_slurry", 0xFFF2CD67);
		gas("dirty_osmium_slurry", 0xFF316896);
		gas("clean_osmium_slurry", 0xFF1E79C3);
		gas("dirty_copper_slurry", 0xFF8E4925);
		gas("clean_copper_slurry", 0xFFAA4B19);
		gas("dirty_tin_slurry", 0xFFA59FA5);
		gas("clean_tin_slurry", 0xFFCCCCD9);
		gas("dirty_lead_slurry", 0xFF444245);
		gas("clean_lead_slurry", 0xFF3A404A);
		gas("infusion_bio", 0xFF70C77D);
		gas("infusion_carbon", 0xFF545262);
		gas("infusion_diamond", 0xFF57F3D4);
		gas("infusion_fungi", 0xFFBC80BD);
		gas("infusion_gold", 0xFFFDC03A);
		gas("infusion_redstone", 0xFFD32D36);
		gas("infusion_refined_obsidian", 0xFF8A61BA);
		gas("infusion_tin", 0xFFB7DAEA);
		// Append new fluids in the same order as tools/petro.py, preserving earlier registrations.
		ANTIBIOTIC_BROTH = fluid("antibiotic_broth", 5, 4, 1, 0xFF366D7F, MapColor.WATER);
		ORGANIC_PROCESS_STOCK = fluid("organic_process_stock", 5, 4, 1, 0xFF705231, MapColor.WOOD);
		BEVERAGE_WASH = fluid("beverage_wash", 5, 4, 1, 0xFF805627, MapColor.WOOD);
		REFINED_BEVERAGE_STOCK = fluid("refined_beverage_stock", 5, 4, 1, 0xFF9D7936, MapColor.SAND);
		LITHIUM = fluid("lithium", 5, 4, 1, 0xFFD3DDE9, MapColor.SNOW);
		gas("lithium_vapor", 0xFFDBE1ED);
		LIQUID_ETHENE = fluid("liquid_ethene", 5, 4, 1, 0xFFAEE2DF, MapColor.COLOR_CYAN);
		gas("pigment_black", 0xFF404040);
		gas("pigment_blue", 0xFF366BD0);
		gas("pigment_green", 0xFF59C15F);
		gas("pigment_cyan", 0xFF00F3D0);
		gas("pigment_dark_red", 0xFFC9071F);
		gas("pigment_purple", 0xFFA460D9);
		gas("pigment_orange", 0xFFFFA160);
		gas("pigment_light_gray", 0xFFCFCFCF);
		gas("pigment_gray", 0xFF7A7A7A);
		gas("pigment_light_blue", 0xFF559EFF);
		gas("pigment_lime", 0xFF75FF89);
		gas("pigment_aqua", 0xFF30FFF9);
		gas("pigment_red", 0xFFFF383C);
		gas("pigment_magenta", 0xFFD55ECB);
		gas("pigment_yellow", 0xFFFFDD4F);
		gas("pigment_white", 0xFFFFFFFF);
		gas("pigment_brown", 0xFFA17649);
		gas("pigment_pink", 0xFFFFBCC4);
        DEUTERIUM = gas("deuterium", 0xFF9EDAF6);
        STEAM = gas("steam", 0xFFE1E8EC);
        HEAVY_WATER = fluid("heavy_water", 5, 4, 1, 0xFF4D92BC, MapColor.COLOR_BLUE);
        fluid("liquid_deuterium", 5, 4, 1, 0xFF9EDAF6, MapColor.COLOR_LIGHT_BLUE);
        fluid("liquid_chlorine", 5, 4, 1, 0xFFBAD668, MapColor.COLOR_LIGHT_GREEN);
        fluid("liquid_hydrogen_chloride", 5, 4, 1, 0xFFD4DCDA, MapColor.COLOR_LIGHT_GRAY);
        fluid("liquid_sodium", 5, 4, 1, 0xFFC6CCC8, MapColor.COLOR_LIGHT_GRAY);
        fluid("liquid_sulfur_dioxide", 5, 4, 1, 0xFFD8D4B6, MapColor.SAND);
        fluid("liquid_sulfur_trioxide", 5, 4, 1, 0xFFE2DCBC, MapColor.SAND);
        NUTRITIONAL_PASTE = fluid("nutritional_paste", 8, 3, 2, 0xFFE8AC6E, MapColor.SAND);
        gas("dirty_uranium_slurry", 0xFF526243);
        gas("clean_uranium_slurry", 0xFF8F9B50);
        gas("uranium_oxide", 0xFF9A8647);
        gas("hydrofluoric_acid", 0xFFB1D9DF);
        gas("uranium_hexafluoride", 0xFFB6D68D);
        gas("fissile_fuel", 0xFFFFC62A);
        gas("nuclear_waste", 0xFF858B14);
        gas("spent_nuclear_waste", 0xFF615A35);
        gas("plutonium", 0xFF69ADB0);
        gas("polonium", 0xFF38CE7B);
        gas("antimatter", 0xFFCC6BF8);
        gas("tritium", 0xFFF2746E);
        gas("fusion_fuel", 0xFF9184F0);
        fluid("liquid_tritium", 5, 4, 1, 0xFFF2746E, MapColor.COLOR_RED);
        fluid("liquid_fusion_fuel", 5, 4, 1, 0xFF9184F0, MapColor.COLOR_PURPLE);
        gas("superheated_sodium", 0xFFFFA144);
        NUTRITIONAL_PASTE_VAPOR = gas("nutritional_paste_vapor", 0xFFBE9157);
        NUTRIENT_SOLUTION_GAS = gas("nutrient_solution_gas", 0xFF96D34C);
        UNSTABLE_DIMENSIONAL_GAS = gas("unstable_dimensional_gas", 0xFF9D6CDF);
        UU_MATTER = gas("uu_matter_gas", 0xFFE54FA2);
        gas("dirty_silver_slurry", 0xFF7C7A8C);
        gas("clean_silver_slurry", 0xFFCFDEF5);
        fluid("liquid_steam", 5, 4, 1, 0xFFE1E8EC, MapColor.COLOR_LIGHT_GRAY);
        fluid("liquid_superheated_sodium", 5, 4, 1, 0xFFFFA144, MapColor.COLOR_ORANGE);
        fluid("liquid_hydrofluoric_acid", 5, 4, 1, 0xFFB1D9DF, MapColor.COLOR_LIGHT_BLUE);
        fluid("liquid_uranium_oxide", 5, 4, 1, 0xFF9A8647, MapColor.SAND);
        fluid("liquid_uranium_hexafluoride", 5, 4, 1, 0xFFB6D68D, MapColor.COLOR_LIGHT_GREEN);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			for (Entry entry : FLUIDS.values()) {
				output.accept(entry.bucket());
			}
		});
	}

	public static Entry LIQUID_METHANE;
	public static Entry LIQUID_HYDROGEN;
	public static Entry HYDRAZINE;
	public static Entry DINITROGEN_TETROXIDE;
	public static Entry MONOMETHYLHYDRAZINE;
	public static Entry SYNTHETIC_CRUDE;
	public static Entry TREATED_PROCESS_WATER;
	public static Entry RECOVERY_CONCENTRATE;
	public static Entry PHOSPHATE_SLURRY;
	public static Entry PHOSPHORIC_ACID;
	public static Entry SEAWATER;
	public static Entry MAGNESIUM_BRINE;
	public static Entry MAGNESIUM_CHLORIDE_SOLUTION;
	public static Entry CRUDE_TITANIUM_CHLORIDE;
	public static Entry PURIFIED_TITANIUM_CHLORIDE;
	public static Entry SPENT_MINERAL_WASH;

	public static Gas ETHYLENE;

	private static Gas gas(String id, int color) {
		Gas gas = new Gas(id, Registry.register(BuiltInRegistries.FLUID, Jugcraft.id(id), new GasFluid()), color);
		GASES.put(id, gas);
		return gas;
	}

	/** Register an additional native liquid through the same pump, pipe, bucket and gauge implementation. */
	public static Entry registerOwnerLiquid(String id, int gauge) {
		if (FLUIDS.containsKey(id)) throw new IllegalStateException("Duplicate liquid " + id);
		return fluid(id, 5, 4, 1, gauge, MapColor.WATER);
	}

	/** Additional contained owner-library gas; shared pipes, cylinders and tank gauges. */
	public static Gas registerOwnerGas(String id, int color) {
		if (GASES.containsKey(id)) throw new IllegalStateException("Duplicate gas " + id);
		return gas(id, color);
	}

	private static Entry fluid(String id, int tickDelay, int slope, int dropOff, int gauge, MapColor color) {
		Entry entry = new Entry(id, tickDelay, slope, dropOff, gauge);
		entry.source = Registry.register(BuiltInRegistries.FLUID, Jugcraft.id(id), new OilFluid.Source(entry));
		entry.flowing = Registry.register(BuiltInRegistries.FLUID, Jugcraft.id("flowing_" + id), new OilFluid.Flowing(entry));
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, Jugcraft.id(id));
		entry.block = Registry.register(BuiltInRegistries.BLOCK, blockKey,
				new LiquidBlock(entry.source, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(color).setId(blockKey)) {
				});
		ResourceKey<Item> bucketKey = ResourceKey.create(Registries.ITEM, Jugcraft.id(id + "_bucket"));
		entry.bucket = Registry.register(BuiltInRegistries.ITEM, bucketKey,
				new BucketItem(entry.source, new Item.Properties().setId(bucketKey).stacksTo(1).craftRemainder(Items.BUCKET)));
		FLUIDS.put(id, entry);
		return entry;
	}
}
