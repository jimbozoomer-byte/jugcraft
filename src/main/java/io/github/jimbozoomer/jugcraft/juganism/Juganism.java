package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.CableBlock;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.gear.JugcraftGear;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The CORE workshop shares its wires, storage and circuit items with the rest of Jugcraft. */
public final class Juganism {
    private Juganism() {}

    public enum Station {
        HEAT("heat_generator", ""), BIO("juganism_bio_generator", ""), GAS("juganism_gas_burning_generator", ""),
        INFUSER("metallurgic_infuser", "infusing"),
        CHAMBER("enrichment_chamber", "enriching"), SMELTER("energized_smelter", "smelting"),
        CRUSHER("juganism_crusher", "crushing"), PURIFIER("purification_chamber", "purifying"),
        COMPRESSOR("osmium_compressor", "compressing"),
        INJECTOR("chemical_injection_chamber", "injecting"),
        COMBINER("combiner", "combining"), SAWMILL("precision_sawmill", "sawing"),
        PLANTER("planting_station", "planting"), RECYCLER("recycler", "recycling"),
        REPLICATOR("replicator", "replicating"),
        LATHE("cnc_lathe", "lathing"), ROLLING_MILL("cnc_rolling_mill", "rolling_mill"),
        STAMPER("cnc_stamper", "stamping"), PRESSER("presser", "pressing");

        public final String id;
        public WorkshopBlock block;
        private final String process;
        private final WorkshopBlock[] tiers = new WorkshopBlock[5];

        Station(String id, String process) {
            this.id = id;
            this.process = process;
        }
        public boolean usesChemicalUpgrades() {
            return this == COMPRESSOR || this == PURIFIER || this == INJECTOR || this == PLANTER;
        }
        public boolean hasGasPort() { return this == INFUSER || this == COMPRESSOR || gasFeed() != Infusion.NONE; }
        public boolean sharedItems() { return this == COMBINER || this == STAMPER || this == PRESSER; }
        public boolean usesFeed() { return this == REPLICATOR || sharedItems() || this == INFUSER || this == COMPRESSOR || this == INJECTOR || this == PURIFIER; }
        public Infusion gasFeed() {
            return switch (this) {
                case REPLICATOR -> Infusion.UU;
                case PLANTER -> Infusion.NUTRIENT;
                case PURIFIER -> Infusion.OXYGEN;
                case INJECTOR -> Infusion.HYDROGEN_CHLORIDE;
                default -> Infusion.NONE;
            };
        }
        public boolean acceptsFeed(ItemStack stack) {
            // Solid UU-Matter is the compressor's workpiece. The extra 200 mB must come from a pipe.
            if (this == COMPRESSOR) return Infusion.of(stack) == Infusion.OSMIUM;
            return usesFeed() && acceptsMaterial(Infusion.of(stack));
        }
        public boolean acceptsMaterial(Infusion kind) {
            return switch (kind) {
                case NONE -> false;
                case UU -> this == REPLICATOR || this == COMPRESSOR;
                case ANTIMATTER -> this == COMPRESSOR;
                case NUTRIENT -> this == PLANTER;
                case OXYGEN -> this == PURIFIER || this == INJECTOR;
                case HYDROGEN_CHLORIDE, WATER_VAPOR -> this == INJECTOR;
                case OSMIUM -> this == COMPRESSOR;
                default -> this == INFUSER;
            };
        }
        public boolean twoOutputs() { return this == SAWMILL || this == PLANTER; }
        public int slots() { return this == PRESSER ? 4 : usesFeed() || twoOutputs() ? 3 : 2; }
        public boolean generator() { return process.isEmpty(); }
        public boolean fluidFuel() { return this == BIO || this == GAS; }
        /** CORE usage and storage defaults per lane, in JE/t and JE. */
        public int usage() {
            return switch (this) {
                case REPLICATOR -> Replication.POWER;
                case COMPRESSOR -> 100;
                case PURIFIER -> 200;
                case INJECTOR -> 400;
                default -> generator() ? 0 : 50;
            };
        }
        public int capacity() {
            return switch (this) {
                case REPLICATOR -> Replication.CAPACITY;
                case COMBINER -> 40_000;
                case PURIFIER, COMPRESSOR, PLANTER -> 80_000;
                case INJECTOR -> 160_000;
                default -> generator() ? 160_000 : 20_000;
            };
        }
        public WorkshopBlock tier(int tier) { return tiers[tier]; }
        String name(int tier) { return tier == 0 ? id : TIERS.get(tier) + "_" + process + "_factory"; }
    }

    public static final List<String> TIERS = List.of("single", "basic", "advanced", "elite", "ultimate");
    public static final List<WorkshopBlock> WORKSHOPS = new ArrayList<>();
    public static IndustrialPumpBlock industrialPump, digitalPump;
    static BlockEntityType<IndustrialPumpEntity> industrialPumpType;
    static DataComponentType<List<StoredFluid>> pumpStock;
    static DataComponentType<PumpSettings> pumpSettings;
    public static PetrogenicBlock rockSynthesizer, synthesisPlant;
    static BlockEntityType<PetrogenicEntity> petrogenicType;
    static DataComponentType<List<Integer>> petrogenicSettings;
    static Item hydroCondenser, magmaSynthesizer, sourceStabilizer;
    public static final List<EngineeringForge> FORGES = new ArrayList<>();
    static BlockEntityType<ForgeEntity> forgeType;
    static DataComponentType<List<Integer>> forgeSettings;
    public static final List<Item> INSTALLERS = new ArrayList<>();
    public static BlockEntityType<WorkshopEntity> entityType;
    public static CableBlock universalCable;
    static Item bioFuel, bioFuelBlock;
    static Item energyTablet, speedUpgrade, energyUpgrade, filterUpgrade, chemicalUpgrade, anchorUpgrade, stoneUpgrade, mufflingUpgrade;
    public static final List<BinBlock> BINS = new ArrayList<>();
    public static BlockEntityType<BinEntity> binType;
    public static final List<TankBlock> FLUID_TANKS = new ArrayList<>();
    public static final List<TankBlock> CHEMICAL_TANKS = new ArrayList<>();
    public static final List<TankBlock> MID_TANKS = new ArrayList<>();
    public static final List<TankBlock> MAX_TANKS = new ArrayList<>();
    public static BlockEntityType<TankEntity> tankType;
    public static InductionBlock inductionCasing;
    public static InductionBlock.Port inductionPort;
    public static final List<InductionBlock.Cell> CELLS = new ArrayList<>();
    public static final List<InductionBlock.Provider> PROVIDERS = new ArrayList<>();
    static BlockEntityType<InductionCellEntity> inductionCellType;
    static BlockEntityType<InductionPortEntity> inductionPortType;
    public static SteamBlock boilerCasing, pressureDisperser, superheatingElement, turbineCasing,
            rotationalComplex, electromagneticCoil, saturatingCondenser;
    public static SteamBlock.Valve boilerValve, turbineValve, turbineVent;
    public static SteamBlock.Rotor turbineRotor;
    public static Item turbineBlade;
    public static BlockEntityType<SteamBlock.Shaft> turbineRotorType;
    static BlockEntityType<SteamPlant> steamPlantType;
    static DataComponentType<SteamPlant.Contents> steamContents;
    private static List<Block> steamBlocks, fissionBlocks;
    public static FusionBlock fusionController, fusionFrame, fusionPort, reactorGlass, focusMatrix;
    public static Item hohlraum;
    public static BlockEntityType<FusionPlant> fusionType;
    public static DataComponentType<FusionPlant.Contents> fusionContents;
    public static ExtendedMenuType<FusionMenu, BlockPos> fusionMenu;
    public static SpsBlock spsCasing, spsPort, superchargedCoil;
    public static WorkshopLaser laser, amplifier, tractor;
    public static BlockEntityType<SpsPlant> spsType;
    public static BlockEntityType<WorkshopLaser.Cell> laserType;
    static DataComponentType<SpsPlant.Contents> spsContents;
    public static ExtendedMenuType<SpsMenu, BlockPos> spsMenu;
    public static FissionBlock fissionCasing, fissionPort, fissionAssembly, fissionControl;
    public static WasteBarrel wasteBarrel;
    public static RadioactivePort radioactivePort;
    static BlockEntityType<RadioactiveEntity> radioactiveType;
    public static ExtendedMenuType<RadioactiveMenu, BlockPos> radioactiveMenu;
    static BlockEntityType<FissionPlant> fissionType;
    public static ReactorLogic fusionLogic, fissionLogic;
    static BlockEntityType<ReactorLogic.Node> logicType;
    static BlockEntityType<WasteBarrel.Cell> wasteType;
    static DataComponentType<FissionPlant.Contents> fissionContents;
    public static ExtendedMenuType<FissionMenu, BlockPos> fissionMenu;
    public static EvaporationBlock evaporationBlock;
    public static EvaporationBlock.Controller evaporationController;
    public static EvaporationBlock.Valve evaporationValve;
    static BlockEntityType<EvaporationEntity> evaporationType;
    static BlockEntityType<EvaporationValveEntity> evaporationValveType;
    public static DataComponentType<StoredFluid> evaporationFeed, evaporationProduct;
    public static ExtendedMenuType<EvaporationMenu, BlockPos> evaporationMenu;
    public static ExtendedMenuType<SteamMenu, BlockPos> steamMenu;
    public static DynamicTankBlock dynamicTank, structuralGlass;
    public static DynamicTankBlock.Valve dynamicValve;
    static BlockEntityType<DynamicTankEntity> dynamicTankType;
    public static PersonalStorageBlock personalChest, personalBarrel;
    public static CardboardBoxBlock cardboardBox;
    static BlockEntityType<CardboardBoxBlock.Cell> cardboardBoxType;
    static DataComponentType<CardboardBoxBlock.Parcel> packedBlock;
    static BlockEntityType<PersonalStorageEntity> personalStorageType;
    public static DataComponentType<java.util.UUID> personalOwner;
    public static DataComponentType<BinEntity.Contents> binContents;
    public static final List<EnergyCubeBlock> CUBES = new ArrayList<>();
    public static final List<Block> TRANSPORTERS = new ArrayList<>();
    public static final List<Block> PIPES = new ArrayList<>();
    public static final List<Block> TUBES = new ArrayList<>();
    public static final List<CableBlock> CABLES = new ArrayList<>();
    private static final long[] CABLE_RATES = {8_000, 128_000, 1_024_000, 8_192_000};
    static BlockEntityType<EnergyCubeEntity> cubeType;
    static BlockEntityType<SolarGeneratorEntity> solarType;
    public static BlockEntityType<SolarGeneratorEntity> windType;
    public static SolarGeneratorBlock solar, advancedSolar, wind;
    public static SolarHeatBlock solarHeat;
    public static Item reflector, enrichedSilver;
    public static Block authorDoll, modelerDoll;
    public static BlockEntityType<SolarHeatEntity> solarHeatType;
    public static ExtendedMenuType<SolarHeatMenu, BlockPos> solarHeatMenu;
    static DataComponentType<SolarHeatEntity.Contents> solarHeatContents;
    public static LargeGeneratorBlock largeHeat, largeGas;
    public static WindTowerBlock largeWind;
    static WindTowerBlock.Mast windMast;
    public static BlockEntityType<LargeGeneratorEntity> windTowerType;
    public static BlockEntityType<LargeGeneratorEntity> largeGeneratorType;
    public static ExtendedMenuType<LargeGeneratorMenu, BlockPos> largeGeneratorMenu;
    public static final List<Block> CONDUCTORS = new ArrayList<>();
    public static HeaterBlock fuelwoodHeater, resistiveHeater;
    public static ExtendedMenuType<HeaterMenu, BlockPos> fuelwoodMenu, resistiveMenu;
    static BlockEntityType<HeaterEntity> heaterType;
    public static Item canteen;
    public static LiquifierBlock liquifier;
    public static final List<LiquifierBlock> LIQUIFIERS = new ArrayList<>();
    static BlockEntityType<LiquifierEntity> liquifierType;
    public static PlenisherBlock plenisher;
    public static ExtendedMenuType<PlenisherMenu, BlockPos> plenisherMenu;
    static BlockEntityType<PlenisherEntity> plenisherType;
    public static IndustrialAlarm alarm;
    public static net.minecraft.sounds.SoundEvent alarmSound;
    public static PumpBlock pump, ambientCollector;
    public static ExtendedMenuType<PumpMenu, BlockPos> pumpMenu;
    static BlockEntityType<PumpEntity> pumpType;
    public static WirelessBlock transmissionStation;
    public static Item connector;
    static BlockEntityType<TransmissionEntity> transmissionType;
    public static ExtendedMenuType<TransmissionMenu, BlockPos> transmissionMenu;
    static DataComponentType<net.minecraft.core.GlobalPos> connectorSource;
    static DataComponentType<io.github.jimbozoomer.jugcraft.fluid.StoredFluid> transmissionGas;
    static DataComponentType<Double> transmissionHeat;
    static DataComponentType<List<Integer>> transmissionRates;
    public static WirelessBlock wirelessCharger;
    static BlockEntityType<WirelessEntity> wirelessType;
    public static ExtendedMenuType<WirelessMenu, BlockPos> wirelessMenu;
    public static final List<QuantumCharger> CHARGERS = new ArrayList<>();
    static DataComponentType<Integer> chargerMode;
    static BlockEntityType<ChargerEntity> chargerType;
    public static ChargepadBlock chargepad;
    static BlockEntityType<ChargepadBlock.Pad> chargepadType;
    public static SlurryBlock dissolution, washer, crystallizer, oxidizer, reactionChamber, pigmentExtractor, paintingMachine, synthesizer, largeSynthesizer, fluidReplicator, chemicalReplicator;
    public static BlockEntityType<SlurryEntity> slurryType;
    public static final List<SlurryBlock> PROCESS_FACTORIES = new ArrayList<>();
    public static GasProcessBlock chemicalInfuser, rotary, pigmentMixer, centrifuge, activator;
    public static final List<GasProcessBlock> CENTRIFUGES = new ArrayList<>();
    public static BlockEntityType<GasProcessEntity> gasProcessType;
    public static Block restrictiveTransporter, diversionTransporter;
    static BlockEntityType<DiversionEntity> diversionType;
    static final java.util.EnumMap<RefineryBlock.Part, RefineryBlock> refinery =
            new java.util.EnumMap<>(RefineryBlock.Part.class);
    public static ExtendedMenuType<RefineryMenu, BlockPos> refineryMenu;
    static BlockEntityType<RefineryEntity> refineryType;
    static DataComponentType<RefineryEntity.Settings> refinerySettings;
    static final java.util.EnumMap<OverclockBlock.Tier, OverclockBlock> clocks =
            new java.util.EnumMap<>(OverclockBlock.Tier.class);
    static BlockEntityType<OverclockEntity> clockType;
    static DataComponentType<OverclockEntity.Settings> clockSettings;
    public static ExtendedMenuType<OverclockMenu, BlockPos> clockMenu;
    public static BlueprintBuilderBlock blueprintBuilder;
    public static ExtendedMenuType<BlueprintBuilderMenu, BlockPos> blueprintBuilderMenu;
    public static BlockEntityType<BlueprintBuilderEntity> blueprintBuilderType;
    public static ConstructorBlock constructor;
    public static ExtendedMenuType<ConstructorMenu, BlockPos> constructorMenu;
    public static BlockEntityType<ConstructorEntity> constructorType;
    static DataComponentType<java.util.Map<String, List<Integer>>> constructionPlan;
    public static CrafterBlock crafter;
    public static ExtendedMenuType<CrafterMenu, BlockPos> crafterMenu;
    public static BlockEntityType<CrafterEntity> crafterType;
    public static UpgradeControllerBlock upgradeController;
    public static ExtendedMenuType<UpgradeControllerMenu, BlockPos> upgradeControllerMenu;
    public static BlockEntityType<UpgradeControllerEntity> upgradeControllerType;
    static DataComponentType<java.util.Map<String, List<Integer>>> controllerSettings;
    public static DistributorBlock distributor;
    public static ExtendedMenuType<DistributorMenu, BlockPos> distributorMenu;
    public static BlockEntityType<DistributorEntity> distributorType;
    static DataComponentType<List<Integer>> distribution;
    public static LogisticalSorter sorter;
    public static ExtendedMenuType<SorterMenu, BlockPos> sorterMenu;
    static BlockEntityType<SorterEntity> sorterType;
    public static FormulaBlock assemblicator;
    public static Item craftingFormula;
    public static DataComponentType<CraftingFormula> formulaData;
    static DataComponentType<ConfigurationCard.Settings> configData;
    static BlockEntityType<FormulaEntity> formulaType;
    public static ExtendedMenuType<FormulaMenu, BlockPos> formulaMenu;
    public static SeparatorBlock separator, largeSeparator;
    public static final List<GasProcessBlock> LARGE_PROCESSORS = new ArrayList<>();
    static BlockEntityType<SeparatorEntity> separatorType;
    public static ExtendedMenuType<SeparatorMenu, BlockPos> separatorMenu;
    static int recipeGeneration;
    public static final java.util.Map<QioBlock.Kind, QioBlock> QIO = new java.util.EnumMap<>(QioBlock.Kind.class);
    public static NetworkController networkController;
    public static Item networkTablet, engineeringGuide;
    public static ExtendedMenuType<NetworkMenu, BlockPos> networkMenu;
    public static QuantumBlock entangloporter;
    public static BlockEntityType<QuantumEntity> entangloporterType;
    public static ExtendedMenuType<QuantumMenu, BlockPos> entangloporterMenu;
    public static OredictionificatorBlock oredictionificator;
    static BlockEntityType<OredictionificatorEntity> oreType;
    public static ExtendedMenuType<OredictionificatorMenu, BlockPos> oreMenu;
    public static SecurityDesk securityDesk;
    public static ExtendedMenuType<SecurityMenu, java.util.List<String>> securityMenu;
    public static StabilizerBlock stabilizer;
    static BlockEntityType<StabilizerBlock.Controller> stabilizerType;
    public static ExtendedMenuType<StabilizerMenu, BlockPos> stabilizerMenu;
    public static DigitalMinerBlock digitalMiner, quantumMiner;
    public static Item minerCompanion;
    static DataComponentType<MinerPlan> minerPlan, savedPlan;
    static DataComponentType<Integer> minerRevision;
    static DataComponentType<java.util.List<Long>> minerVisits;
    static DataComponentType<net.minecraft.core.GlobalPos> minerTarget;
    public static ExtendedMenuType<DigitalMinerMenu, BlockPos> quantumMinerMenu;
    public static ExtendedMenuType<CompanionMenu, BlockPos> companionMenu;
    public static BlockEntityType<DigitalMinerEntity> minerType;
    public static ExtendedMenuType<DigitalMinerMenu, BlockPos> minerMenu;
    public static Item robit;
    public static ModificationStation modificationStation;
    public static BlockEntityType<ModificationStation.Bench> modificationType;
    public static ExtendedMenuType<ModificationMenu, BlockPos> modificationMenu;
    public static SeismicBlock seismicVibrator;
    public static Item seismicReader, atomicDisassembler;
    public static BlockEntityType<SeismicEntity> seismicType;
    public static ExtendedMenuType<SeismicMenu, BlockPos> seismicMenu;
    public static Block teleporterFrame;
    public static TeleporterBlock teleporter;
    public static Item portableTeleporter, quantumPortableTeleporter;
    public static ExtendedMenuType<JumpMenu, Integer> jumpMenu;
    static DataComponentType<JumpItem.Memory> jumpMemory;
    public static BlockEntityType<TeleporterEntity> teleporterType;
    public static ExtendedMenuType<TeleporterMenu, Integer> teleporterMenu;
    static DataComponentType<Integer> teleporterFrequency;

    public static BlockEntityType<QioEntity> qioType;
    public static ExtendedMenuType<QioMenu, Integer> qioMenu;
    static DataComponentType<java.util.UUID> qioSerial;
    static DataComponentType<Integer> qioFrequency;
    public static Item portableDashboard;

    private static final List<Item> supplies = new ArrayList<>();

    public static void register() {
        Hdpe.register();
        WorkshopBalloon.register();
        supplies.add(JugcraftRegistry.item("walkie_talkie", WalkieTalkie::new));
        WalkieTalkie.register();
        supplies.add(ObsidianTntBlock.register().asItem());
        WorkshopTickets.register();
        WorkshopRecipe.register();
        WorkshopTools.register();
        CombiningRecipe.register();
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) {
                recipeGeneration++;
                CombiningRecipe.invalidate();
                WorkshopEntity.invalidateInfusions();
            }
        });
        supplies.add(JugcraftRegistry.block("osmium_ore", Blocks.IRON_ORE).asItem());
        supplies.add(JugcraftRegistry.block("deepslate_osmium_ore", Blocks.DEEPSLATE_IRON_ORE).asItem());
        supplies.add(JugcraftRegistry.block("raw_osmium_block", Blocks.RAW_IRON_BLOCK).asItem());
        supplies.add(JugcraftRegistry.block("osmium_block", Blocks.IRON_BLOCK).asItem());
        supplies.add(JugcraftRegistry.block("charcoal_block", Blocks.COAL_BLOCK).asItem());
        supplies.add(JugcraftRegistry.block("steel_casing", Blocks.IRON_BLOCK).asItem());
        for (String name : List.of("raw_osmium", "osmium_ingot", "osmium_nugget", "osmium_dust", "enriched_iron",
                "steel_dust", "enriched_redstone", "enriched_carbon", "diamond_dust", "enriched_diamond",
                "dirty_netherite_scrap", "dye_base", "substrate", "hdpe_sheet", "hdpe_rod", "hdpe_stick",
                "yellow_cake_uranium", "reprocessed_fissile_fragment", "plutonium_pellet", "polonium_pellet", "antimatter_pellet",
                "lithium_dust", "charcoal_dust", "enriched_tin", "enriched_gold", "coal_dust", "emerald_dust", "lapis_lazuli_dust", "fluorite_dust", "netherite_dust", "quartz_dust",
                "obsidian_dust", "refined_obsidian_dust", "enriched_refined_obsidian",
                "infused_alloy", "reinforced_alloy", "atomic_alloy", "elite_circuit", "ultimate_circuit")) {
            supplies.add(JugcraftRegistry.item(name));
        }
        supplies.add(JugcraftRegistry.block("refined_glowstone_block", Blocks.GLOWSTONE).asItem());
        supplies.add(JugcraftRegistry.block("refined_obsidian_block", Blocks.NETHERITE_BLOCK).asItem());
        for (var metal : List.of("refined_glowstone", "refined_obsidian")) {
            supplies.add(JugcraftRegistry.item(metal + "_ingot"));
            supplies.add(JugcraftRegistry.item(metal + "_nugget"));
        }
        for (var metal : List.of("osmium", "iron", "gold", "copper", "tin", "lead", "uranium", "silver")) {
            supplies.add(JugcraftRegistry.item(metal + "_crystal"));
            supplies.add(JugcraftRegistry.item(metal + "_shard"));
            supplies.add(JugcraftRegistry.item(metal + "_clump"));
            supplies.add(JugcraftRegistry.item("dirty_" + metal + "_dust"));
        }
        speedUpgrade = JugcraftRegistry.item("juganism_speed_upgrade", p -> new WorkshopUpgrades.Module(p, true));
        energyUpgrade = JugcraftRegistry.item("juganism_energy_upgrade", p -> new WorkshopUpgrades.Module(p, false));
        filterUpgrade = JugcraftRegistry.item("juganism_filter_upgrade", props -> new Item(props.stacksTo(1)));
        chemicalUpgrade = JugcraftRegistry.item("juganism_chemical_upgrade", WorkshopUpgrades.Chemical::new);
        anchorUpgrade = JugcraftRegistry.item("juganism_anchor_upgrade", p -> new WorkshopUpgrades.Single(p,
                "Keep a working Digital Miner chunk active while you are in the dimension."));
        stoneUpgrade = JugcraftRegistry.item("juganism_stone_generator_upgrade", p -> new WorkshopUpgrades.Single(p,
                "Replace mined ore with stone or cobblestone in a Digital Miner."));
        mufflingUpgrade = JugcraftRegistry.item("juganism_muffling_upgrade", MufflingUpgrade::new);
        supplies.add(mufflingUpgrade);
        supplies.add(anchorUpgrade);
        supplies.add(stoneUpgrade);
        supplies.add(chemicalUpgrade);
        supplies.add(filterUpgrade);
        supplies.add(speedUpgrade);
        supplies.add(energyUpgrade);
        bioFuel = JugcraftRegistry.item("bio_fuel");
        supplies.add(bioFuel);
        supplies.add(JugcraftRegistry.item("scrap"));
        supplies.add(JugcraftRegistry.item("scrap_box"));
        supplies.add(JugcraftRegistry.item("empty_crystal"));
        supplies.add(JugcraftRegistry.item("uu_matter"));
        enrichedSilver = JugcraftRegistry.item("enriched_silver");
        authorDoll = doll("author_doll");
        modelerDoll = doll("modeler_doll");
        supplies.add(JugcraftRegistry.item("advanced_electrolysis_core"));
        reflector = JugcraftRegistry.item("reflector", p -> new Item(p.durability(250)));
        bioFuelBlock = JugcraftRegistry.block("bio_fuel_block", Blocks.HAY_BLOCK).asItem();
        supplies.add(bioFuelBlock);
        Infusion.bind();
        supplies.add(JugcraftRegistry.item("electrolytic_core"));
        energyTablet = JugcraftRegistry.item("energy_tablet", EnergyItems.Tablet::new);
        supplies.add(energyTablet);
        supplies.add(JugcraftRegistry.item("electric_bow", ElectricBow::new));
        supplies.add(JugcraftRegistry.item("flamethrower", Flamethrower::new));
        registerSteam();
        registerFission();
        registerSps();
        registerFusion();
        logicType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("reactor_logic"),
                FabricBlockEntityTypeBuilder.create(ReactorLogic.Node::new, fissionLogic, fusionLogic).build());
        robit = RobitEntity.register();
        supplies.add(robit);
        registerStabilizer();
        registerForges();
        registerPetrogenic();
        registerPumps();
        registerChargers();
        String oreId = "oredictionificator";
        oredictionificator = register(oreId, new OredictionificatorBlock(deviceProperties(oreId)));
        supplies.add(oredictionificator.asItem());
        oreType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(oreId),
                FabricBlockEntityTypeBuilder.create(OredictionificatorEntity::new, oredictionificator).build());
        oreMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(oreId),
                new ExtendedMenuType<>((sync, inv, pos) -> new OredictionificatorMenu(sync, inv, null),
                        BlockPos.STREAM_CODEC.cast()));
        securityDesk = register("security_desk", new SecurityDesk(deviceProperties("security_desk")));
        supplies.add(securityDesk.asItem());
        securityMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("security_desk"),
                new ExtendedMenuType<>((sync, inv, names) -> new SecurityMenu(sync, inv, names, null),
                        net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(SecurityMenu.NAMES)));
        registerDigitalMiner();
        registerSeismic();
        MekaEquipment.register();
        registerModificationStation();
        registerTeleporters();
        supplies.add(JugcraftRegistry.item("free_runners_armored",
                p -> new WorkshopGear.Runners(p, JugcraftGear.WORKSHOP_STEEL)));
        supplies.add(JugcraftRegistry.item("jetpack", p -> new WorkshopGear.Pack(p, JugcraftGear.SCUBA_ARMOR)));
        supplies.add(JugcraftRegistry.item("jetpack_armored", p -> new WorkshopGear.Pack(p, JugcraftGear.WORKSHOP_STEEL)));
        registerQio();
        registerEntangloporter();
        inductionCasing = register("induction_casing", new InductionBlock(deviceProperties("induction_casing")));
        inductionPort = register("induction_port", new InductionBlock.Port(deviceProperties("induction_port")));
        inductionPortType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("induction_port"),
                FabricBlockEntityTypeBuilder.create(InductionPortEntity::new, inductionPort).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof InductionPortEntity port ? port.storage : null, inductionPort);
        for (int tier = 1; tier <= 4; tier++) {
            String cellId = TIERS.get(tier) + "_induction_cell";
            String providerId = TIERS.get(tier) + "_induction_provider";
            var cell = new InductionBlock.Cell(deviceProperties(cellId), tier);
            Registry.register(BuiltInRegistries.BLOCK, blockKey(cellId), cell);
            JugcraftRegistry.item(cellId, props -> new EnergyItems.Cell(cell, props));
            CELLS.add(cell);
            PROVIDERS.add(register(providerId, new InductionBlock.Provider(deviceProperties(providerId), tier)));
        }
        inductionCellType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("induction_cell"),
                FabricBlockEntityTypeBuilder.create(InductionCellEntity::new, CELLS.toArray(Block[]::new)).build());

        evaporationFeed = storedFluid("evaporation_feed");
        evaporationProduct = storedFluid("evaporation_product");
        String controllerId = "thermal_evaporation_controller", valveId = "thermal_evaporation_valve";
        evaporationBlock = register("thermal_evaporation_block", new EvaporationBlock(deviceProperties("thermal_evaporation_block")));
        evaporationValve = register(valveId, new EvaporationBlock.Valve(deviceProperties(valveId)));
        evaporationController = new EvaporationBlock.Controller(deviceProperties(controllerId)
                .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 6 : 0));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(controllerId), evaporationController);
        JugcraftRegistry.item(controllerId, props -> new EvaporationBlock.Portable(evaporationController, props));
        evaporationType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(controllerId),
                FabricBlockEntityTypeBuilder.create(EvaporationEntity::new, evaporationController).build());
        evaporationValveType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(valveId),
                FabricBlockEntityTypeBuilder.create(EvaporationValveEntity::new, evaporationValve).build());
        evaporationMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(controllerId),
                new ExtendedMenuType<>((sync, inventory, pos) -> new EvaporationMenu(sync, inventory), BlockPos.STREAM_CODEC.cast()));
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> entity instanceof EvaporationValveEntity valve ? valve.port : null,
                evaporationValve);
        dynamicTank = register("dynamic_tank", new DynamicTankBlock(deviceProperties("dynamic_tank")));
        structuralGlass = register("structural_glass", new DynamicTankBlock(deviceProperties("structural_glass")
                .sound(SoundType.GLASS).isViewBlocking((state, level, pos, box) -> false)
                .isSuffocating((state, level, pos) -> false)));
        dynamicValve = new DynamicTankBlock.Valve(deviceProperties("dynamic_valve"));
        Registry.register(BuiltInRegistries.BLOCK, blockKey("dynamic_valve"), dynamicValve);
        JugcraftRegistry.item("dynamic_valve", properties -> new DynamicTankBlock.PortableValve(dynamicValve, properties));
        dynamicTankType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("dynamic_valve"),
                FabricBlockEntityTypeBuilder.create(DynamicTankEntity::new, dynamicValve).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> entity instanceof DynamicTankEntity valve ? valve.port : null,
                dynamicValve);
        personalOwner = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("personal_owner"),
                DataComponentType.<java.util.UUID>builder().persistent(net.minecraft.core.UUIDUtil.CODEC)
                        .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC).build());
        personalChest = personal("personal_chest", new PersonalStorageBlock(deviceProperties("personal_chest")));
        personalBarrel = personal("personal_barrel", new PersonalStorageBlock.Barrel(deviceProperties("personal_barrel")));
        personalStorageType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("personal_storage"),
                FabricBlockEntityTypeBuilder.create(PersonalStorageEntity::new, personalChest, personalBarrel).build());
        packedBlock = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("packed_block"),
                DataComponentType.<CardboardBoxBlock.Parcel>builder().persistent(CardboardBoxBlock.Parcel.CODEC).build());
        cardboardBox = Registry.register(BuiltInRegistries.BLOCK, blockKey("cardboard_box"),
                new CardboardBoxBlock(BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.BAMBOO_WOOD)
                        .pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).noOcclusion()
                        .setId(blockKey("cardboard_box"))));
        supplies.add(JugcraftRegistry.item("cardboard_box", props -> new CardboardBoxBlock.Box(cardboardBox, props)));
        cardboardBoxType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("cardboard_box"),
                FabricBlockEntityTypeBuilder.create(CardboardBoxBlock.Cell::new, cardboardBox).build());
        binContents = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("bin_contents"),
                DataComponentType.<BinEntity.Contents>builder().persistent(BinEntity.Contents.CODEC)
                        .networkSynchronized(BinEntity.Contents.STREAM).build());
        EnergyCubeRecipe.register();
        UtilityRecipe.register();
        supplies.add(JugcraftRegistry.item("solar_cell"));
        supplies.add(JugcraftRegistry.item("configurator", Transport.Configurator::new));
        largeGenerators();
        solar = register("solar_generator", new SolarGeneratorBlock(deviceProperties("solar_generator")));
        advancedSolar = register("advanced_solar_generator",
                new SolarGeneratorBlock.Advanced(deviceProperties("advanced_solar_generator")));
        wind = register("wind_generator", new SolarGeneratorBlock.Wind(deviceProperties("wind_generator")));
        windType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_wind"),
                FabricBlockEntityTypeBuilder.create(SolarGeneratorEntity::new, wind).build());
        solarType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_solar"),
                FabricBlockEntityTypeBuilder.create(SolarGeneratorEntity::new, solar, advancedSolar).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof SolarGeneratorEntity panel ? panel.energy() : null, solar, advancedSolar, wind);
        for (int tier = 1; tier < TIERS.size(); tier++) {
            String cable = TIERS.get(tier) + "_universal_cable";
            CABLES.add(register(cable, new CableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(0.5F).sound(SoundType.COPPER).noOcclusion().setId(blockKey(cable)), CABLE_RATES[tier - 1])));
            String name = TIERS.get(tier) + "_energy_cube";
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().setId(blockKey(name));
            var cube = Registry.register(BuiltInRegistries.BLOCK, blockKey(name), new EnergyCubeBlock(props, tier));
            JugcraftRegistry.item(name, properties -> new EnergyItems.Cube(cube, properties));
            CUBES.add(cube);
            String binName = TIERS.get(tier) + "_bin";
            var bin = Registry.register(BuiltInRegistries.BLOCK, blockKey(binName), new BinBlock(deviceProperties(binName), tier));
            JugcraftRegistry.item(binName, properties -> new BinBlock.Portable(bin, properties));
            BINS.add(bin);
            for (TankBlock.Size size : TankBlock.Size.values()) {
                String id = TIERS.get(tier) + switch (size) {
                    case GAS -> "_chemical_tank";
                    case LIQUID -> "_fluid_tank";
                    case MID -> "_mid_chemical_tank";
                    case MAX -> "_max_chemical_tank";
                };
                var properties = deviceProperties(id);
                TankBlock tank = switch (size) {
                    case MID -> new LargeTankBlock(properties, tier, size);
                    case MAX -> new LargeTankBlock.Max(properties, tier);
                    default -> new TankBlock(properties, tier, size);
                };
                Registry.register(BuiltInRegistries.BLOCK, blockKey(id), tank);
                JugcraftRegistry.item(id, options -> new TankBlock.Portable(tank, options));
                size.tiers().add(tank);
            }
            String items = TIERS.get(tier) + "_logistical_transporter";
            String liquid = TIERS.get(tier) + "_mechanical_pipe";
            String gas = TIERS.get(tier) + "_pressurized_tube";
            TRANSPORTERS.add(register(items, new Transport.Conveyor(lineProperties(items), tier)));
            PIPES.add(register(liquid, new MechanicalPipe(lineProperties(liquid), tier)));
            TUBES.add(register(gas, new Transport.Pipe(lineProperties(gas), tier, true)));
            String heat = TIERS.get(tier) + "_thermodynamic_conductor";
            CONDUCTORS.add(register(heat, new HeatConductor(lineProperties(heat), tier)));
        }
        universalCable = CABLES.getFirst();
        Block[] tanks = java.util.stream.Stream.of(FLUID_TANKS, CHEMICAL_TANKS, MID_TANKS, MAX_TANKS)
                .flatMap(List::stream).toArray(Block[]::new);
        tankType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_tank"),
                FabricBlockEntityTypeBuilder.create(TankEntity::new, tanks).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> {
                    if (entity instanceof TankEntity tank) return tank.storage;
                    if (state.getBlock() instanceof LargeTankBlock shell) {
                        var base = shell.controller(state, pos);
                        if (level.getBlockEntity(base) instanceof TankEntity tank && tank.getBlockState().is(shell)
                                && io.github.jimbozoomer.jugcraft.finance.ClaimTransfers.allowed(level, pos, base))
                            return tank.storage;
                    }
                    return null;
                }, tanks);
        Block[] bins = BINS.toArray(Block[]::new);
        binType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_bin"),
                FabricBlockEntityTypeBuilder.create(BinEntity::new, bins).build());
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof BinEntity bin ? bin.inventory : null, bins);
        Block[] cubes = CUBES.toArray(Block[]::new);
        cubeType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_energy_cube"),
                FabricBlockEntityTypeBuilder.create(EnergyCubeEntity::new, cubes).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof EnergyCubeEntity cube ? cube.port(side) : null, cubes);
        for (int tier = 0; tier < TIERS.size(); tier++) {
            if (tier > 0) {
                int target = tier;
                Item installer = JugcraftRegistry.item(TIERS.get(tier) + "_tier_installer",
                        properties -> new TierInstaller(properties, target));
                INSTALLERS.add(installer);
                supplies.add(installer);
            }
            for (Station station : Station.values()) {
                if (station.generator() && tier > 0) continue;
                String id = station.name(tier);
                var props = BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).noOcclusion().setId(blockKey(id));
                WorkshopBlock block = register(id, WorkshopMotor.create(props, station, tier));
                station.tiers[tier] = block;
                if (tier == 0) station.block = block;
                WORKSHOPS.add(block);
                block.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(id),
                        new ExtendedMenuType<>((sync, inventory, pos) -> new WorkshopMenu(block, sync, inventory),
                                BlockPos.STREAM_CODEC.cast()));
            }
        }
        String resistive = "resistive_heater";
        String fuelwood = "fuelwood_heater";
        resistiveHeater = register(resistive, new HeaterBlock.Resistive(deviceProperties(resistive)));
        fuelwoodHeater = register(fuelwood, new HeaterBlock(deviceProperties(fuelwood)));
        heaterType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_heater"),
                FabricBlockEntityTypeBuilder.create(HeaterEntity::new, resistiveHeater, fuelwoodHeater).build());
        resistiveMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(resistive),
                new ExtendedMenuType<>((sync, inventory, pos) -> new HeaterMenu(sync, inventory, null, true),
                        BlockPos.STREAM_CODEC.cast()));
        fuelwoodMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(fuelwood),
                new ExtendedMenuType<>((sync, inventory, pos) -> new HeaterMenu(sync, inventory, null, false),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof HeaterEntity heater ? heater.energy() : null, resistiveHeater);
        for (int tier = 0; tier <= 4; tier++) {
            String id = tier == 0 ? "nutritional_liquifier" : TIERS.get(tier) + "_liquifying_factory";
            var unit = register(id, new LiquifierBlock(deviceProperties(id), tier));
            unit.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(id),
                    new ExtendedMenuType<>((sync, inventory, pos) -> new LiquifierMenu(unit, sync, inventory),
                            BlockPos.STREAM_CODEC.cast()));
            LIQUIFIERS.add(unit);
        }
        liquifier = LIQUIFIERS.getFirst();
        var foodBlocks = LIQUIFIERS.toArray(Block[]::new);
        liquifierType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("nutritional_liquifier"),
                FabricBlockEntityTypeBuilder.create(LiquifierEntity::new, foodBlocks).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof LiquifierEntity unit ? unit.energy() : null, foodBlocks);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> entity instanceof LiquifierEntity unit && side == unit.outlet()
                        ? unit.output() : null, foodBlocks);
        String plenisherId = "fluidic_plenisher";
        plenisher = register(plenisherId, new PlenisherBlock(deviceProperties(plenisherId)));
        plenisherType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(plenisherId),
                FabricBlockEntityTypeBuilder.create(PlenisherEntity::new, plenisher).build());
        plenisherMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(plenisherId),
                new ExtendedMenuType<>((sync, inventory, pos) -> new PlenisherMenu(sync, inventory),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof PlenisherEntity unit ? unit.energy() : null, plenisher);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> entity instanceof PlenisherEntity unit && unit.allows(side)
                        ? unit.tank() : null, plenisher);
        var alarmId = Jugcraft.id("juganism.industrial_alarm");
        alarmSound = Registry.register(BuiltInRegistries.SOUND_EVENT, alarmId,
                net.minecraft.sounds.SoundEvent.createFixedRangeEvent(alarmId, 128));
        alarm = register("industrial_alarm", new IndustrialAlarm(deviceProperties("industrial_alarm")
                .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 15 : 0)));
        String pumpId = "juganism_electric_pump";
        pump = new PumpBlock(deviceProperties(pumpId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(pumpId), pump);
        JugcraftRegistry.item(pumpId, props -> new IndustrialPumpBlock.Portable(pump, props));
        String collectorId = "ambient_gas_collector";
        ambientCollector = new PumpBlock(deviceProperties(collectorId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(collectorId), ambientCollector);
        JugcraftRegistry.item(collectorId, props -> new IndustrialPumpBlock.Portable(ambientCollector, props));
        pumpType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(pumpId),
                FabricBlockEntityTypeBuilder.create(PumpEntity::new, pump, ambientCollector).build());
        pumpMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(pumpId),
                new ExtendedMenuType<>((sync, inventory, pos) -> new PumpMenu(sync, inventory),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof PumpEntity unit ? unit.energy() : null, pump, ambientCollector);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> entity instanceof PumpEntity unit && unit.outlet() == side
                        ? unit.output() : null, pump, ambientCollector);
        chargepad = register("chargepad", new ChargepadBlock(deviceProperties("chargepad")));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_LEVEL_TICK.register(ChargepadBlock::chargePlayers);
        chargepadType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("chargepad"),
                FabricBlockEntityTypeBuilder.create(ChargepadBlock.Pad::new, chargepad).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ChargepadBlock.Pad pad ? pad.energy() : null, chargepad);
        chemicalInfuser = gasMachine("juganism_chemical_infuser", GasProcessBlock.Kind.INFUSING);
        rotary = gasMachine("rotary_condensentrator", GasProcessBlock.Kind.ROTARY);
        pigmentMixer = gasMachine("pigment_mixer", GasProcessBlock.Kind.MIXING);
        centrifuge = gasMachine("isotopic_centrifuge", GasProcessBlock.Kind.CENTRIFUGING);
        activator = gasMachine("solar_neutron_activator", GasProcessBlock.Kind.ACTIVATING);
        CENTRIFUGES.add(centrifuge);
        for (int tier = 1; tier <= 4; tier++)
            CENTRIFUGES.add(gasMachine(TIERS.get(tier) + "_centrifuging_factory", GasProcessBlock.Kind.CENTRIFUGING, tier));
        LARGE_PROCESSORS.add(gasMachine("large_chemical_infuser", GasProcessBlock.Kind.INFUSING));
        LARGE_PROCESSORS.add(gasMachine("large_rotary_condensentrator", GasProcessBlock.Kind.ROTARY));
        LARGE_PROCESSORS.add(gasMachine("large_pigment_mixer", GasProcessBlock.Kind.MIXING));
        LARGE_PROCESSORS.add(gasMachine("large_solar_neutron_activator", GasProcessBlock.Kind.ACTIVATING));
        var gasBlocks = new ArrayList<Block>(CENTRIFUGES);
        for (var block : LARGE_PROCESSORS) if (!block.solar) gasBlocks.add(block);
        gasBlocks.addAll(List.of(chemicalInfuser, rotary, pigmentMixer));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                LargeMachine.resolve(level, pos, state, entity) instanceof GasProcessEntity cell
                        ? cell.energy() : null, gasBlocks.toArray(Block[]::new));
        gasBlocks.add(activator);
        for (var block : LARGE_PROCESSORS) if (block.solar) gasBlocks.add(block);
        var gasMachines = gasBlocks.toArray(Block[]::new);
        gasProcessType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_gas_process"),
                FabricBlockEntityTypeBuilder.create(GasProcessEntity::new, gasMachines).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> LargeMachine.resolve(level, pos, state, entity) instanceof GasProcessEntity cell
                        ? cell.port(side) : null,
                gasMachines);
        pigmentExtractor = slurryMachine("pigment_extractor", SlurryBlock.Step.EXTRACTING);
        paintingMachine = slurryMachine("painting_machine", SlurryBlock.Step.PAINTING);
        fluidReplicator = slurryMachine("fluid_replicator", SlurryBlock.Step.REPLICATE_LIQUID);
        chemicalReplicator = slurryMachine("chemical_replicator", SlurryBlock.Step.REPLICATE_GAS);
        synthesizer = slurryMachine("antiprotonic_nucleosynthesizer", SlurryBlock.Step.NUCLEOSYNTHESIZING);
        largeSynthesizer = slurryMachine("large_antiprotonic_nucleosynthesizer", SlurryBlock.Step.NUCLEOSYNTHESIZING);
        reactionChamber = slurryMachine("pressurized_reaction_chamber", SlurryBlock.Step.REACTING);
        oxidizer = slurryMachine("juganism_chemical_oxidizer", SlurryBlock.Step.OXIDIZING);
        dissolution = slurryMachine("juganism_chemical_dissolution_chamber", SlurryBlock.Step.DISSOLVING);
        washer = slurryMachine("chemical_washer", SlurryBlock.Step.WASHING);
        crystallizer = slurryMachine("chemical_crystallizer", SlurryBlock.Step.CRYSTALLIZING);
        processFactories("dissolving", dissolution);
        processFactories("washing", washer);
        processFactories("crystallizing", crystallizer);
        processFactories("oxidizing", oxidizer);
        processFactories("pressurised_reacting", reactionChamber);
        processFactories("pigment_extracting", pigmentExtractor);
        processFactories("painting", paintingMachine);
        var processes = new ArrayList<>(List.of(dissolution, washer, crystallizer, oxidizer, reactionChamber,
                pigmentExtractor, paintingMachine, synthesizer, largeSynthesizer, fluidReplicator, chemicalReplicator));
        processes.addAll(PROCESS_FACTORIES);
        Block[] slurryMachines = processes.toArray(Block[]::new);
        slurryType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_slurry"),
                FabricBlockEntityTypeBuilder.create(SlurryEntity::new, slurryMachines).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                LargeMachine.resolve(level, pos, state, entity) instanceof SlurryEntity cell
                        ? cell.energy() : null, slurryMachines);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> LargeMachine.resolve(level, pos, state, entity) instanceof SlurryEntity cell
                        ? cell.port(side) : null,
                slurryMachines);
        formulaData = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("crafting_formula"),
                DataComponentType.<CraftingFormula>builder().persistent(CraftingFormula.CODEC)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(CraftingFormula.CODEC)).build());
        craftingFormula = JugcraftRegistry.item("crafting_formula", CraftingFormula.Card::new);
        supplies.add(craftingFormula);
        canteen = JugcraftRegistry.item("canteen", Canteen::new);
        supplies.add(JugcraftRegistry.item("hdpe_elytra", properties -> new Item(properties
                .durability(648).rarity(Rarity.RARE)
                .component(DataComponents.GLIDER, Unit.INSTANCE)
                .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                        .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                        .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Jugcraft.id("hdpe_elytra")))
                        .setDamageOnHurt(false).build())
                .repairable(BuiltInRegistries.ITEM.getValue(Jugcraft.id("hdpe_sheet"))))));
        supplies.add(JugcraftRegistry.item("gauge_dropper", GaugeDropper::new));
        var cardCodec = ConfigurationCard.Settings.CODEC;
        configData = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("configuration_card"),
                DataComponentType.<ConfigurationCard.Settings>builder().persistent(cardCodec)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(cardCodec)).build());
        supplies.add(JugcraftRegistry.item("configuration_card", ConfigurationCard::new));
        supplies.add(JugcraftRegistry.item("dictionary", FieldTools.Dictionary::new));
        supplies.add(JugcraftRegistry.item("network_reader", FieldTools.Reader::new));
        FieldTools.register();
        ConfiguratorMenu.register();
        EnergyCubeMenu.register();
        ReactorLogicMenu.register();
        String restrictive = "restrictive_transporter", diversion = "diversion_transporter";
        restrictiveTransporter = register(restrictive, new Transport.Restrictive(lineProperties(restrictive)));
        diversionTransporter = register(diversion, new Transport.Diversion(lineProperties(diversion)));
        diversionType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(diversion),
                FabricBlockEntityTypeBuilder.create(DiversionEntity::new, diversionTransporter).build());
        String distributorId = "precision_logistical_distributor";
        distribution = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("distribution"),
                DataComponentType.<List<Integer>>builder().persistent(DistributorEntity.SETTINGS).build());
        distributor = new DistributorBlock(deviceProperties(distributorId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(distributorId), distributor);
        supplies.add(JugcraftRegistry.item(distributorId, properties ->
                new DistributorBlock.Packed(distributor, properties)));
        distributorType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(distributorId),
                FabricBlockEntityTypeBuilder.create(DistributorEntity::new, distributor).build());
        distributorMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(distributorId),
                new ExtendedMenuType<>((sync, inv, pos) -> new DistributorMenu(sync, inv, pos, null),
                        BlockPos.STREAM_CODEC.cast()));
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof DistributorEntity unit ? unit.inlet(side) : null, distributor);
        registerRefinery();
        registerClocks();
        String builderId = "blueprint_builder";
        blueprintBuilder = new BlueprintBuilderBlock(deviceProperties(builderId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(builderId), blueprintBuilder);
        supplies.add(JugcraftRegistry.item(builderId, properties -> new EnergyItems.Builder(blueprintBuilder, properties)));
        blueprintBuilderType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(builderId),
                FabricBlockEntityTypeBuilder.create(BlueprintBuilderEntity::new, blueprintBuilder).build());
        blueprintBuilderMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(builderId),
                new ExtendedMenuType<>((sync, inv, pos) -> new BlueprintBuilderMenu(sync, inv, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof BlueprintBuilderEntity unit ? unit.energy : null, blueprintBuilder);
        String constructorId = "precision_multiblock_constructor";
        constructionPlan = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("construction_plan"),
                DataComponentType.<java.util.Map<String, List<Integer>>>builder()
                        .persistent(ConstructorEntity.SETTINGS).build());
        constructor = new ConstructorBlock(deviceProperties(constructorId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(constructorId), constructor);
        supplies.add(JugcraftRegistry.item(constructorId, properties ->
                new DistributorBlock.Packed(constructor, properties)));
        constructorType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(constructorId),
                FabricBlockEntityTypeBuilder.create(ConstructorEntity::new, constructor).build());
        constructorMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(constructorId),
                new ExtendedMenuType<>((sync, inv, pos) -> new ConstructorMenu(sync, inv, pos, null),
                        BlockPos.STREAM_CODEC.cast()));
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ConstructorEntity unit && unit.accepts(side) ? unit.inlet(side) : null, constructor);
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ConstructorEntity unit ? unit.energy : null, constructor);
        String controlId = "precision_upgrade_controller";
        controllerSettings = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("upgrade_controller"),
                DataComponentType.<java.util.Map<String, List<Integer>>>builder()
                        .persistent(UpgradeControllerEntity.SETTINGS).build());
        upgradeController = new UpgradeControllerBlock(deviceProperties(controlId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(controlId), upgradeController);
        supplies.add(JugcraftRegistry.item(controlId, properties ->
                new DistributorBlock.Packed(upgradeController, properties)));
        upgradeControllerType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(controlId),
                FabricBlockEntityTypeBuilder.create(UpgradeControllerEntity::new, upgradeController).build());
        upgradeControllerMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(controlId),
                new ExtendedMenuType<>((sync, inv, pos) -> new UpgradeControllerMenu(sync, inv, pos, null),
                        BlockPos.STREAM_CODEC.cast()));
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof UpgradeControllerEntity unit ? unit.vault : null, upgradeController);
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof UpgradeControllerEntity unit ? unit.energy : null, upgradeController);
        String sorterId = "logistical_sorter";
        sorter = register(sorterId, new LogisticalSorter(deviceProperties(sorterId)));
        sorterType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(sorterId),
                FabricBlockEntityTypeBuilder.create(SorterEntity::new, sorter).build());
        sorterMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(sorterId),
                new ExtendedMenuType<>((sync, inventory, pos) -> new SorterMenu(sync, inventory, null),
                        BlockPos.STREAM_CODEC.cast()));
        String formulaId = "formulaic_assemblicator";
        assemblicator = register(formulaId, new FormulaBlock(deviceProperties(formulaId)));
        formulaType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(formulaId),
                FabricBlockEntityTypeBuilder.create(FormulaEntity::new, assemblicator).build());
        formulaMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(formulaId),
                new ExtendedMenuType<>((sync, inventory, pos) -> new FormulaMenu(sync, inventory, null),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof FormulaEntity cell ? cell.energy() : null, assemblicator);
        String separatorId = "juganism_electrolytic_separator";
        separator = register(separatorId, new SeparatorBlock(deviceProperties(separatorId)));
        String largeId = "large_electrolytic_separator";
        largeSeparator = register(largeId, new LargeMachine.Separator(deviceProperties(largeId)));
        separatorType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(separatorId),
                FabricBlockEntityTypeBuilder.create(SeparatorEntity::new, separator, largeSeparator).build());
        separatorMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(separatorId),
                new ExtendedMenuType<>((sync, inventory, pos) -> new SeparatorMenu(sync, inventory),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                LargeMachine.resolve(level, pos, state, entity) instanceof SeparatorEntity cell
                        ? cell.energy() : null,
                separator, largeSeparator);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> LargeMachine.resolve(level, pos, state, entity) instanceof SeparatorEntity cell
                        ? cell.port(side) : null,
                separator, largeSeparator);
        Block[] blocks = WORKSHOPS.toArray(Block[]::new);
        entityType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_workshop"),
                FabricBlockEntityTypeBuilder.create(WorkshopEntity::new, blocks).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof WorkshopEntity workshop && workshop.ports.energy(side) ? workshop.energy() : null, blocks);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> entity instanceof WorkshopEntity workshop && workshop.ports.pipe(side) ? workshop.tank : null,
                Station.BIO.block, Station.GAS.block);
        for (Station station : Station.values()) {
            if (station.hasGasPort())
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
                        (level, pos, state, entity, side) -> entity instanceof WorkshopEntity workshop && workshop.ports.pipe(side) ? workshop.inlet : null,
                        station.tiers);
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            WORKSHOPS.forEach(entries::accept);
            entries.accept(restrictiveTransporter);
            entries.accept(diversionTransporter);
            entries.accept(sorter);
            entries.accept(assemblicator);
            entries.accept(separator);
            entries.accept(pump);
            entries.accept(ambientCollector);
            if (JugcraftConfig.isFeatureEnabled("lead")) entries.accept(alarm);
            if (JugcraftConfig.isFeatureEnabled("tin")) entries.accept(plenisher);
            LIQUIFIERS.forEach(entries::accept);
            if (JugcraftConfig.isFeatureEnabled("tin")) entries.accept(canteen);
            entries.accept(fuelwoodHeater);
            entries.accept(resistiveHeater);
            entries.accept(chargepad);
            MekaEquipment.creative(entries::accept);
            entries.accept(chemicalInfuser);
            entries.accept(rotary);
            entries.accept(oxidizer);
            entries.accept(reactionChamber);
            entries.accept(pigmentExtractor);
            PROCESS_FACTORIES.forEach(entries::accept);
            entries.accept(pigmentMixer);
            CENTRIFUGES.forEach(entries::accept);
            entries.accept(activator);
            entries.accept(largeSeparator);
            LARGE_PROCESSORS.forEach(entries::accept);
            entries.accept(paintingMachine);
            entries.accept(fluidReplicator);
            if (JugcraftConfig.isFeatureEnabled("uranium")) {
                entries.accept(synthesizer);
                entries.accept(largeSynthesizer);
                entries.accept(chemicalReplicator);
            }
            entries.accept(dissolution);
            entries.accept(washer);
            entries.accept(crystallizer);
            entries.accept(solar);
            entries.accept(advancedSolar);
            entries.accept(wind);
            if (JugcraftConfig.isFeatureEnabled("silver")) {
                entries.accept(enrichedSilver);
                entries.accept(reflector);
            }
            entries.accept(modelerDoll);
            if (JugcraftConfig.isFeatureEnabled("uranium")) entries.accept(authorDoll);
            if (SolarHeatEntity.enabled()) entries.accept(solarHeat);
            entries.accept(largeHeat);
            entries.accept(largeGas);
            if (JugcraftConfig.isFeatureEnabled("lithium")) entries.accept(largeWind);
            steamBlocks.forEach(entries::accept);
            entries.accept(laser);
            entries.accept(amplifier);
            entries.accept(tractor);
            if (JugcraftConfig.isFeatureEnabled("uranium")) {
                fissionBlocks.forEach(entries::accept);
                entries.accept(spsCasing);
                entries.accept(spsPort);
                entries.accept(superchargedCoil);
                entries.accept(hohlraum);
                if (JugcraftConfig.isFeatureEnabled("lithium")) {
                    entries.accept(fusionFrame);
                    entries.accept(fusionController);
                    entries.accept(reactorGlass);
                    entries.accept(fusionPort);
                    entries.accept(fusionLogic);
                    entries.accept(focusMatrix);
                }
            }
            CABLES.forEach(entries::accept);
            CUBES.forEach(entries::accept);
            BINS.forEach(entries::accept);
            entries.accept(inductionCasing);
            entries.accept(inductionPort);
            CELLS.forEach(entries::accept);
            PROVIDERS.forEach(entries::accept);
            entries.accept(evaporationBlock);
            entries.accept(evaporationValve);
            entries.accept(evaporationController);
            entries.accept(dynamicTank);
            entries.accept(dynamicValve);
            entries.accept(structuralGlass);
            entries.accept(personalChest);
            entries.accept(personalBarrel);
            FLUID_TANKS.forEach(entries::accept);
            CHEMICAL_TANKS.forEach(entries::accept);
            MID_TANKS.forEach(entries::accept);
            MAX_TANKS.forEach(entries::accept);
            TRANSPORTERS.forEach(entries::accept);
            PIPES.forEach(entries::accept);
            TUBES.forEach(entries::accept);
            CONDUCTORS.forEach(entries::accept);
            supplies.forEach(entries::accept);
        });
    }

    static boolean canModify(Player player, Level level, BlockPos pos, Direction face, ItemStack stack) {
        return level instanceof ServerLevel server && JugcraftConfig.isFeatureEnabled("machines")
                && player.mayBuild() && player.mayUseItemAt(pos, face, stack) && server.mayInteract(player, pos)
                && LandRegistry.mayBuild(player, level, pos) && !TownProtection.denies(player, level, pos);
    }

    private static GasProcessBlock gasMachine(String name, GasProcessBlock.Kind kind) {
        return gasMachine(name, kind, 0);
    }

    private static GasProcessBlock gasMachine(String name, GasProcessBlock.Kind kind, int tier) {
        var block = register(name, name.startsWith("large_") ? new LargeMachine.Gas(deviceProperties(name), kind) : switch (kind) {
            case CENTRIFUGING, ACTIVATING -> new ProcessColumn(deviceProperties(name), kind, tier);
            default -> new GasProcessBlock(deviceProperties(name), kind);
        });
        block.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((sync, inventory, pos) -> new GasProcessMenu(block, sync, inventory),
                        BlockPos.STREAM_CODEC.cast()));
        return block;
    }

    private static SlurryBlock slurryMachine(String name, SlurryBlock.Step step) {
        return slurryMachine(name, step, 0);
    }

    private static void processFactories(String name, SlurryBlock single) {
        for (int tier = 1; tier <= 4; tier++)
            PROCESS_FACTORIES.add(slurryMachine(TIERS.get(tier) + "_" + name + "_factory", single.step, tier));
    }

    static @org.jspecify.annotations.Nullable SlurryBlock processUpgrade(SlurryBlock from, int tier) {
        if (tier != from.tier + 1) return null;
        for (var machine : PROCESS_FACTORIES) if (machine.step == from.step && machine.tier == tier) return machine;
        return null;
    }

    private static SlurryBlock slurryMachine(String name, SlurryBlock.Step step, int tier) {
        var block = register(name, name.equals("large_antiprotonic_nucleosynthesizer")
                ? new LargeMachine.Synthesizer(deviceProperties(name)) : new SlurryBlock(deviceProperties(name), step, tier));
        block.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((sync, inventory, pos) -> new SlurryMenu(block, sync, inventory),
                        BlockPos.STREAM_CODEC.cast()));
        return block;
    }

    private static void registerEntangloporter() {
        String controller = "quantum_network_controller";
        networkController = register(controller, new NetworkController(deviceProperties(controller)));
        networkTablet = JugcraftRegistry.item("quantum_network_tablet", NetworkController.Tablet::new);
        supplies.add(networkController.asItem());
        supplies.add(networkTablet);
        engineeringGuide = JugcraftRegistry.item("juganism_engineering_guide", EngineeringGuide::new);
        supplies.add(engineeringGuide);
        networkMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(controller),
                new ExtendedMenuType<>((id, inventory, pos) -> new NetworkMenu(id, inventory, null, null),
                        BlockPos.STREAM_CODEC.cast()));
        String name = "quantum_entangloporter";
        entangloporter = register(name, new QuantumBlock(deviceProperties(name)));
        supplies.add(entangloporter.asItem());
        entangloporterType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(name),
                FabricBlockEntityTypeBuilder.create(QuantumEntity::new, entangloporter).build());
        entangloporterMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((id, inventory, pos) -> new QuantumMenu(id, inventory, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof QuantumEntity port ? port.energy(side) : null, entangloporter);
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof QuantumEntity port ? port.inventory(side) : null, entangloporter);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof QuantumEntity port ? port.fluids(side) : null, entangloporter);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof QuantumEntity port) port.join(level);
            else if (entity instanceof ChargerEntity charger) charger.join();
            else if (entity instanceof RadioactiveEntity radio) radio.join(level);
            else if (entity instanceof IndustrialPumpEntity pump) pump.join(level);
            else if (entity instanceof DigitalMinerEntity miner && miner.quantum != null) miner.quantum.join(level);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof QuantumEntity port) port.leave();
            else if (entity instanceof ChargerEntity charger) charger.connection.leave();
            else if (entity instanceof RadioactiveEntity radio) radio.leave();
            else if (entity instanceof IndustrialPumpEntity pump) pump.connection.leave();
            else if (entity instanceof DigitalMinerEntity miner && miner.quantum != null) miner.quantum.connection.leave();
        });
    }

    private static void registerStabilizer() {
        String name = "dimensional_stabilizer";
        stabilizer = register(name, new StabilizerBlock(deviceProperties(name)));
        supplies.add(stabilizer.asItem());
        stabilizerType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(name),
                FabricBlockEntityTypeBuilder.create(StabilizerBlock.Controller::new, stabilizer).build());
        stabilizerMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((sync, inv, pos) -> new StabilizerMenu(sync, inv, pos, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof StabilizerBlock.Controller controller ? controller.energy : null, stabilizer);
    }

    private static void registerDigitalMiner() {
        minerVisits = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("miner_visits"),
                DataComponentType.<java.util.List<Long>>builder().persistent(MinerRelocation.VISITS).build());
        minerRevision = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("miner_revision"),
                DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT).build());
        MinerEdit.register();
        minerPlan = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("miner_plan"),
                DataComponentType.<MinerPlan>builder().persistent(MinerPlan.CODEC).build());
        savedPlan = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("saved_miner_plan"),
                DataComponentType.<MinerPlan>builder().persistent(MinerPlan.CODEC).build());
        minerTarget = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("miner_target"),
                DataComponentType.<net.minecraft.core.GlobalPos>builder().persistent(net.minecraft.core.GlobalPos.CODEC).build());
        digitalMiner = newMiner("digital_miner", false);
        quantumMiner = newMiner("quantum_digital_miner", true);
        minerCompanion = JugcraftRegistry.item("digital_miner_surveyor", MinerCompanion::new);
        supplies.add(minerCompanion);
        companionMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("digital_miner_surveyor"),
                new ExtendedMenuType<>((id, inv, pos) -> new CompanionMenu(id, inv, null, null), BlockPos.STREAM_CODEC.cast()));
        quantumMinerMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("quantum_digital_miner"),
                new ExtendedMenuType<>((sync, inv, pos) -> new DigitalMinerMenu(sync, inv, null, true), BlockPos.STREAM_CODEC.cast()));
        minerType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("digital_miner"),
                FabricBlockEntityTypeBuilder.create(DigitalMinerEntity::new, digitalMiner, quantumMiner).build());
        minerMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("digital_miner"),
                new ExtendedMenuType<>((sync, inv, pos) -> new DigitalMinerMenu(sync, inv, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            var miner = DigitalMinerBlock.master(state, level, pos);
            return miner == null || miner.quantum != null && !DigitalMinerBlock.powerPort(state, side) ? null : miner.energy();
        }, digitalMiner, quantumMiner);
    }

    private static DigitalMinerBlock newMiner(String name, boolean quantum) {
        var block = new DigitalMinerBlock(deviceProperties(name), quantum);
        Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
        supplies.add(JugcraftRegistry.item(name, props -> new PackedMiner(block, props)));
        return block;
    }

    private static void registerModificationStation() {
        String name = "modification_station";
        modificationStation = register(name, new ModificationStation(deviceProperties(name)));
        supplies.add(modificationStation.asItem());
        modificationType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(name),
                FabricBlockEntityTypeBuilder.create(ModificationStation.Bench::new, modificationStation).build());
        modificationMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>(ModificationMenu::new, BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ModificationStation.Bench bench ? bench.energy() : null, modificationStation);
    }

    private static void registerSeismic() {
        seismicVibrator = register("seismic_vibrator", new SeismicBlock(deviceProperties("seismic_vibrator")));
        seismicReader = JugcraftRegistry.item("seismic_reader", SeismicBlock.Reader::new);
        supplies.add(seismicVibrator.asItem());
        supplies.add(seismicReader);
        atomicDisassembler = JugcraftRegistry.item("atomic_disassembler", AtomicDisassembler::new);
        supplies.add(atomicDisassembler);
        seismicType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("seismic_vibrator"),
                FabricBlockEntityTypeBuilder.create(SeismicEntity::new, seismicVibrator).build());
        seismicMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("seismic_reader"),
                new ExtendedMenuType<>(SeismicMenu::new, BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof SeismicEntity rig ? rig.energy() : null, seismicVibrator);
    }

    private static void registerTeleporters() {
        supplies.add(JugcraftRegistry.item("teleportation_core"));
        teleporterFrequency = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("teleporter_frequency"),
                DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 15))
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());
        teleporterFrame = register("teleporter_frame", new Block(deviceProperties("teleporter_frame")));
        teleporter = register("teleporter", new TeleporterBlock(deviceProperties("teleporter")));
        portableTeleporter = JugcraftRegistry.item("portable_teleporter", TeleporterBlock.Remote::new);
        supplies.add(teleporterFrame.asItem());
        supplies.add(teleporter.asItem());
        supplies.add(portableTeleporter);
        jumpMemory = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("jump_memory"),
                DataComponentType.<JumpItem.Memory>builder().persistent(JumpItem.Memory.CODEC)
                        .networkSynchronized(JumpItem.Memory.STREAM).build());
        quantumPortableTeleporter = JugcraftRegistry.item("quantum_portable_teleporter", JumpItem::new);
        supplies.add(quantumPortableTeleporter);
        jumpMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("quantum_portable_teleporter"),
                new ExtendedMenuType<>((id, inventory, mode) -> new JumpMenu(id, inventory, mode),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT.cast()));
        JumpMenu.register();
        teleporterType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("teleporter"),
                FabricBlockEntityTypeBuilder.create(TeleporterEntity::new, teleporter).build());
        teleporterMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("teleporter"),
                new ExtendedMenuType<>((id, inventory, mode) -> new TeleporterMenu(id, inventory, null, mode),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof TeleporterEntity gate ? gate.energy() : null, teleporter);
        TeleporterEntity.register();
    }

    private static void registerQio() {
        qioFrequency = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("qio_frequency"),
                DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 15))
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());
        portableDashboard = JugcraftRegistry.item("portable_qio_dashboard", PortableDashboard::new);
        supplies.add(portableDashboard);
        qioSerial = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("qio_serial"),
                DataComponentType.<java.util.UUID>builder().persistent(net.minecraft.core.UUIDUtil.CODEC)
                        .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC).build());
        for (var tier : QioDrive.Tier.values()) {
            String name = "qio_drive_" + tier.name().toLowerCase(java.util.Locale.ROOT);
            supplies.add(JugcraftRegistry.item(name, properties -> new QioDrive(properties, tier)));
        }
        for (var kind : QioBlock.Kind.values()) {
            QioBlock block = register(kind.id, new QioBlock(deviceProperties(kind.id), kind));
            QIO.put(kind, block);
            supplies.add(block.asItem());
        }
        qioType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("qio"),
                FabricBlockEntityTypeBuilder.create(QioEntity::new, QIO.values().toArray(Block[]::new)).build());
        qioMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("qio"),
                new ExtendedMenuType<>((id, inventory, kind) -> new QioMenu(id, inventory, QioBlock.Kind.values()[kind], null),
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT.cast()));
        QioMenu.register();
        String crafterId = "qio_autocrafter";
        crafter = new CrafterBlock(deviceProperties(crafterId));
        Registry.register(BuiltInRegistries.BLOCK, blockKey(crafterId), crafter);
        supplies.add(JugcraftRegistry.item(crafterId, properties ->
                new DistributorBlock.Packed(crafter, properties)));
        crafterType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(crafterId),
                FabricBlockEntityTypeBuilder.create(CrafterEntity::new, crafter).build());
        crafterMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(crafterId),
                new ExtendedMenuType<>((sync, inv, pos) -> new CrafterMenu(sync, inv, pos, null),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof CrafterEntity unit ? unit.energy : null, crafter);
        CrafterMenu.register();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof QioEntity qio) qio.join(level);
            if (entity instanceof CrafterEntity unit && unit.active() != null) {
                // During chunk loading the block entity can arrive before its block tick queue.
                // A server task waits until the chunk has finished registering its tick containers.
                var server = level.getServer();
                server.schedule(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
                    if (!unit.isRemoved() && level.hasChunkAt(unit.getBlockPos()) && unit.active() != null)
                        unit.wake();
                }));
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof QioEntity qio) qio.leave(level);
        });
    }

    private static void registerFusion() {
        var id = Jugcraft.id("fusion_plant");
        fusionMenu = Registry.register(BuiltInRegistries.MENU, id,
                new ExtendedMenuType<>((sync, inventory, pos) -> new FusionMenu(sync, inventory, null), BlockPos.STREAM_CODEC.cast()));
        var codec = FusionPlant.Contents.CODEC;
        fusionContents = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<FusionPlant.Contents>builder().persistent(codec)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(codec)).build());
        hohlraum = JugcraftRegistry.item("hohlraum");
        fusionFrame = register("fusion_reactor_frame", new FusionBlock(deviceProperties("fusion_reactor_frame")));
        fusionController = register("fusion_reactor_controller", new FusionBlock.Control(deviceProperties("fusion_reactor_controller")
                .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 12 : 0)));
        fusionPort = register("fusion_reactor_port", new FusionBlock.Port(deviceProperties("fusion_reactor_port")));
        fusionLogic = register("fusion_reactor_logic_adapter", new ReactorLogic(deviceProperties("fusion_reactor_logic_adapter"), true));
        reactorGlass = register("reactor_glass", new FusionBlock(deviceProperties("reactor_glass")
                .sound(SoundType.GLASS).isViewBlocking((state, level, pos, box) -> false).isSuffocating((state, level, pos) -> false)));
        focusMatrix = register("laser_focus_matrix", new FusionBlock.Node(deviceProperties("laser_focus_matrix")
                .sound(SoundType.GLASS).isViewBlocking((state, level, pos, box) -> false).isSuffocating((state, level, pos) -> false)));
        fusionType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
                FabricBlockEntityTypeBuilder.create(FusionPlant::new, fusionController, fusionPort, focusMatrix).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof FusionPlant plant ? plant.pipes : null, fusionPort);
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof FusionPlant plant ? plant.power : null, fusionPort);
    }

    private static void registerSps() {
        spsMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("sps_plant"),
                new ExtendedMenuType<>((sync, inventory, pos) -> new SpsMenu(sync, inventory), BlockPos.STREAM_CODEC.cast()));
        var codec = SpsPlant.Contents.CODEC;
        spsContents = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("sps_plant"),
                DataComponentType.<SpsPlant.Contents>builder().persistent(codec)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(codec)).build());
        spsCasing = register("sps_casing", new SpsBlock(deviceProperties("sps_casing")));
        spsPort = register("sps_port", new SpsBlock.Port(deviceProperties("sps_port")));
        superchargedCoil = register("supercharged_coil", new SpsBlock.Coil(deviceProperties("supercharged_coil")));
        laser = light("laser", WorkshopLaser.Kind.EMITTER);
        amplifier = light("laser_amplifier", WorkshopLaser.Kind.AMPLIFIER);
        tractor = light("laser_tractor_beam", WorkshopLaser.Kind.TRACTOR);
        spsType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("sps_plant"),
                FabricBlockEntityTypeBuilder.create(SpsPlant::new, spsPort).build());
        laserType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("laser"),
                FabricBlockEntityTypeBuilder.create(WorkshopLaser.Cell::new, laser, amplifier, tractor).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof SpsPlant plant ? plant.port : null, spsPort);
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof SpsPlant plant ? plant.power : null, spsPort);
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof WorkshopLaser.Cell cell && side != state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING)
                        ? cell.energy : null, laser);
    }

    private static WorkshopLaser light(String name, WorkshopLaser.Kind kind) {
        var block = new WorkshopLaser(deviceProperties(name), kind);
        Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
        JugcraftRegistry.item(name, props -> new WorkshopLaser.Portable(block, props));
        return block;
    }

    private static void registerFission() {
        fissionMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("fission_plant"),
                new ExtendedMenuType<>((sync, inventory, pos) -> new FissionMenu(sync, inventory), BlockPos.STREAM_CODEC.cast()));
        var codec = FissionPlant.Contents.CODEC;
        fissionContents = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("fission_plant"),
                DataComponentType.<FissionPlant.Contents>builder().persistent(codec)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(codec)).build());
        fissionCasing = fissionPart("fission_reactor_casing");
        fissionAssembly = fissionPart("fission_fuel_assembly");
        fissionControl = fissionPart("fission_control_rod_assembly");
        fissionLogic = register("fission_reactor_logic_adapter", new ReactorLogic(deviceProperties("fission_reactor_logic_adapter"), false));
        fissionPort = register("fission_reactor_port", new FissionBlock.Port(deviceProperties("fission_reactor_port")));
        wasteBarrel = register("radioactive_waste_barrel", new WasteBarrel(deviceProperties("radioactive_waste_barrel")));
        String radio = "radioactive_quantum_entangloporter";
        radioactivePort = register(radio, new RadioactivePort(deviceProperties(radio).strength(5, 3_600_000)));
        radioactiveType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(radio),
                FabricBlockEntityTypeBuilder.create(RadioactiveEntity::new, radioactivePort).build());
        radioactiveMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(radio),
                new ExtendedMenuType<>((sync, inventory, pos) -> new RadioactiveMenu(sync, inventory, null),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof RadioactiveEntity node ? node.energy : null, radioactivePort);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof RadioactiveEntity node ? node.port(side) : null, radioactivePort);
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register(RadioactivePort::allowBreak);
        fissionBlocks = List.of(fissionCasing, fissionPort, fissionLogic, fissionAssembly, fissionControl, wasteBarrel, radioactivePort);
        fissionType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("fission_plant"),
                FabricBlockEntityTypeBuilder.create(FissionPlant::new, fissionPort).build());
        wasteType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("radioactive_waste_barrel"),
                FabricBlockEntityTypeBuilder.create(WasteBarrel.Cell::new, wasteBarrel).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof FissionPlant plant ? plant.port : null, fissionPort);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof WasteBarrel.Cell barrel ? barrel.storage : null, wasteBarrel);
    }

    private static FissionBlock fissionPart(String name) { return register(name, new FissionBlock(deviceProperties(name))); }

    private static void registerSteam() {
        steamMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("steam_plant"),
                new ExtendedMenuType<>((sync, inventory, pos) -> new SteamMenu(sync, inventory), BlockPos.STREAM_CODEC.cast()));
        var codec = SteamPlant.Contents.CODEC;
        steamContents = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("steam_plant"),
                DataComponentType.<SteamPlant.Contents>builder().persistent(codec)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(codec)).build());
        boilerCasing = steamPart("boiler_casing");
        boilerValve = register("boiler_valve", new SteamBlock.BoilerValve(deviceProperties("boiler_valve")));
        pressureDisperser = steamPart("pressure_disperser");
        superheatingElement = register("superheating_element", new SteamBlock.Element(deviceProperties("superheating_element")));
        turbineCasing = steamPart("turbine_casing");
        turbineValve = register("turbine_valve", new SteamBlock.PowerValve(deviceProperties("turbine_valve")));
        turbineVent = register("turbine_vent", new SteamBlock.Valve(deviceProperties("turbine_vent")));
        turbineRotor = register("turbine_rotor", new SteamBlock.Rotor(deviceProperties("turbine_rotor")));
        rotationalComplex = steamPart("rotational_complex");
        electromagneticCoil = steamPart("electromagnetic_coil");
        saturatingCondenser = steamPart("saturating_condenser");
        turbineBlade = JugcraftRegistry.item("turbine_blade");
        supplies.add(turbineBlade);
        steamBlocks = List.of(boilerCasing, boilerValve, pressureDisperser, superheatingElement,
                turbineCasing, turbineValve, turbineVent, turbineRotor, rotationalComplex, electromagneticCoil, saturatingCondenser);
        turbineRotorType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("turbine_rotor"),
                FabricBlockEntityTypeBuilder.create(SteamBlock.Shaft::new, turbineRotor).build());
        steamPlantType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("steam_plant"),
                FabricBlockEntityTypeBuilder.create(SteamPlant::new, boilerValve, turbineValve, turbineVent).build());
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof SteamPlant plant ? plant.port : null, boilerValve, turbineValve, turbineVent);
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof SteamPlant plant ? plant.power : null, turbineValve);
    }

    private static SteamBlock steamPart(String name) { return register(name, new SteamBlock(deviceProperties(name))); }

    private static BlockBehaviour.Properties lineProperties(String name) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(.5F)
                .sound(SoundType.COPPER).noOcclusion().setId(blockKey(name));
    }

    private static IndustrialPumpBlock newPump(String name, boolean digital) {
        IndustrialPumpBlock block = digital ? new IndustrialPumpBlock.Digital(deviceProperties(name))
                : new IndustrialPumpBlock(deviceProperties(name), false);
        Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
        supplies.add(JugcraftRegistry.item(name, props -> new IndustrialPumpBlock.Portable(block, props)));
        block.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((sync, player, pos) -> new IndustrialPumpMenu(block, sync, player),
                        BlockPos.STREAM_CODEC.cast()));
        return block;
    }

    private static void registerClocks() {
        OverclockMenu.register();
        clockSettings = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("overclock_settings"),
                DataComponentType.<OverclockEntity.Settings>builder().persistent(OverclockEntity.Settings.CODEC).build());
        for (var tier : OverclockBlock.Tier.values()) {
            String name = tier.id();
            var props = deviceProperties(name);
            var block = tier.zone() ? new OverclockBlock.Zone(props) : new OverclockBlock(props, tier);
            clocks.put(tier, block);
            Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
            supplies.add(JugcraftRegistry.item(name, properties -> new DistributorBlock.Packed(block, properties)));
        }
        var blocks = clocks.values().toArray(Block[]::new);
        clockType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("time_overclocker"),
                FabricBlockEntityTypeBuilder.create(OverclockEntity::new, blocks).build());
        clockMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("time_overclocker"),
                new ExtendedMenuType<>((sync, inv, pos) -> new OverclockMenu(sync, inv, pos, null),
                        BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            if (state.hasProperty(DigitalMinerBlock.PART) && !DigitalMinerBlock.powerPort(state, side)) return null;
            var unit = OverclockBlock.master(level, pos, state);
            return unit == null || !io.github.jimbozoomer.jugcraft.finance.ClaimTransfers.allowed(
                    level, pos, unit.getBlockPos()) ? null : unit.energy;
        }, blocks);
    }

    private static void registerRefinery() {
        refinerySettings = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("refinery_settings"),
                DataComponentType.<RefineryEntity.Settings>builder().persistent(RefineryEntity.Settings.CODEC).build());
        for (var part : RefineryBlock.Part.values()) {
            String name = part.id();
            var block = part.create(deviceProperties(name));
            refinery.put(part, block);
            if (part == RefineryBlock.Part.CONTROLLER) {
                Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
                supplies.add(JugcraftRegistry.item(name, props -> new DistributorBlock.Packed(block, props)));
            } else {
                register(name, block);
                supplies.add(block.asItem());
            }
        }
        var id = Jugcraft.id(RefineryBlock.Part.CONTROLLER.id());
        refineryType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
                FabricBlockEntityTypeBuilder.create(RefineryEntity::new, RefineryBlock.Part.CONTROLLER.block()).build());
        refineryMenu = Registry.register(BuiltInRegistries.MENU, id,
                new ExtendedMenuType<>((sync, inv, pos) -> new RefineryMenu(sync, inv, pos, null),
                        BlockPos.STREAM_CODEC.cast()));
        var input = RefineryBlock.Part.INPUT_PORT.block();
        ItemStorage.SIDED.registerForBlocks((world, pos, state, entity, face) ->
                RefineryPorts.items(world, pos), input);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((world, pos, state, entity, face) ->
                RefineryPorts.fluids(world, pos), input);
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, entity, face) ->
                RefineryPorts.energy(world, pos), RefineryBlock.Part.ENERGY_PORT.block());
    }

    private static void registerTransmitter() {
        connectorSource = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("connector_source"),
                DataComponentType.<net.minecraft.core.GlobalPos>builder().persistent(net.minecraft.core.GlobalPos.CODEC).build());
        transmissionGas = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("transmission_gas"),
                DataComponentType.<io.github.jimbozoomer.jugcraft.fluid.StoredFluid>builder()
                        .persistent(io.github.jimbozoomer.jugcraft.fluid.StoredFluid.CODEC)
                        .networkSynchronized(io.github.jimbozoomer.jugcraft.fluid.StoredFluid.STREAM_CODEC).build());
        transmissionHeat = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("transmission_heat"),
                DataComponentType.<Double>builder().persistent(com.mojang.serialization.Codec.DOUBLE).build());
        transmissionRates = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("transmission_rates"),
                DataComponentType.<List<Integer>>builder().persistent(TransmissionEntity.RATES).build());
        String name = "wireless_transmission_station";
        transmissionStation = Registry.register(BuiltInRegistries.BLOCK, blockKey(name),
                new WirelessBlock.Transmitter(deviceProperties(name)));
        supplies.add(JugcraftRegistry.item(name, options -> new WirelessBlock.Portable(transmissionStation, options)));
        connector = JugcraftRegistry.item("connector", ConnectorItem::new);
        supplies.add(connector);
        transmissionType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(name),
                FabricBlockEntityTypeBuilder.create(TransmissionEntity::new, transmissionStation).build());
        transmissionMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((sync, player, pos) -> new TransmissionMenu(sync, player, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof TransmissionEntity station ? station.input : null, transmissionStation);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof TransmissionEntity station ? station.tanks : null, transmissionStation);
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(ConnectorItem::connect);
    }

    private static void registerChargers() {
        registerTransmitter();
        String wireless = "wireless_charging_station";
        wirelessCharger = Registry.register(BuiltInRegistries.BLOCK, blockKey(wireless),
                new WirelessBlock(deviceProperties(wireless)));
        supplies.add(JugcraftRegistry.item(wireless, options -> new WirelessBlock.Portable(wirelessCharger, options)));
        wirelessType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(wireless),
                FabricBlockEntityTypeBuilder.create(WirelessEntity::new, wirelessCharger).build());
        wirelessMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(wireless),
                new ExtendedMenuType<>((sync, player, pos) -> new WirelessMenu(sync, player, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof WirelessEntity station ? station.energy : null, wirelessCharger);
        chargerMode = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("charger_mode"),
                DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 7)).build());
        for (String prefix : List.of("basic", "advanced", "elite", "ultimate", "")) {
            boolean pad = prefix.isEmpty();
            String name = pad ? "quantum_chargepad" : prefix + "_quantum_energy_receiver";
            var props = deviceProperties(name);
            QuantumCharger block = pad ? new QuantumCharger.Pad(props) : new QuantumCharger(props, CHARGERS.size() + 1);
            Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
            supplies.add(JugcraftRegistry.item(name, p -> new BlockItem(block, p.useBlockDescriptionPrefix().stacksTo(1))));
            block.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                    new ExtendedMenuType<>((sync, player, pos) -> new ChargerMenu(block, sync, player, null),
                            BlockPos.STREAM_CODEC.cast()));
            CHARGERS.add(block);
        }
        chargerType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("quantum_charger"),
                FabricBlockEntityTypeBuilder.create(ChargerEntity::new, CHARGERS.toArray(Block[]::new)).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ChargerEntity node ? node.port(side) : null, CHARGERS.getLast());
    }

    private static void registerPumps() {
        pumpSettings = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("pump_settings"),
                DataComponentType.<PumpSettings>builder().persistent(PumpSettings.CODEC).build());
        pumpStock = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("pump_stock"),
                DataComponentType.<List<StoredFluid>>builder().persistent(PumpStock.CODEC).build());
        industrialPump = newPump("quantum_fluid_pump", false);
        digitalPump = newPump("quantum_digital_pump", true);
        industrialPumpType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("industrial_pump"),
                FabricBlockEntityTypeBuilder.create(IndustrialPumpEntity::new, industrialPump, digitalPump).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            var pump = (IndustrialPumpBlock)state.getBlock();
            int socket = pump.socket(state, side);
            if (socket < 0 || pump.digital && socket == 2) return null;
            var controller = IndustrialPumpBlock.master(state, level, pos);
            return controller == null ? null : controller.energy();
        }, industrialPump, digitalPump);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            int port = ((IndustrialPumpBlock)state.getBlock()).socket(state, side);
            if (port < 0) return null;
            var controller = IndustrialPumpBlock.master(state, level, pos);
            return controller == null ? null : controller.outlet(port);
        }, industrialPump, digitalPump);
    }

    private static PetrogenicBlock stoneMaker(String name, boolean plant) {
        PetrogenicBlock block = plant ? new PetrogenicBlock.Plant(deviceProperties(name))
                : new PetrogenicBlock(deviceProperties(name), false);
        Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
        supplies.add(JugcraftRegistry.item(name, props -> new PetrogenicBlock.Portable(block, props)));
        block.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                new ExtendedMenuType<>((sync, player, pos) -> new PetrogenicMenu(block, sync, player),
                        BlockPos.STREAM_CODEC.cast()));
        return block;
    }

    private static void registerPetrogenic() {
        petrogenicSettings = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("petrogenic_settings"),
                DataComponentType.<List<Integer>>builder().persistent(PetrogenicEntity.SETTINGS).build());
        rockSynthesizer = stoneMaker("petrogenic_synthesizer", false);
        synthesisPlant = stoneMaker("petrogenic_synthesis_plant", true);
        hydroCondenser = JugcraftRegistry.item("hydro_condenser_upgrade", p -> new Item(p.stacksTo(4)));
        magmaSynthesizer = JugcraftRegistry.item("magma_synthesizer_upgrade", p -> new Item(p.stacksTo(4)));
        sourceStabilizer = JugcraftRegistry.item("source_stabilizer_upgrade", p -> new Item(p.stacksTo(1)));
        supplies.addAll(List.of(hydroCondenser, magmaSynthesizer, sourceStabilizer));
        petrogenicType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("petrogenic"),
                FabricBlockEntityTypeBuilder.create(PetrogenicEntity::new, rockSynthesizer, synthesisPlant).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            if (!((PetrogenicBlock)state.getBlock()).poweredFace(state, side)) return null;
            var controller = PetrogenicBlock.master(state, level, pos);
            return controller == null ? null : controller.energy;
        }, rockSynthesizer, synthesisPlant);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            int port = ((PetrogenicBlock)state.getBlock()).inlet(state, side);
            if (port < 0) return null;
            var controller = PetrogenicBlock.master(state, level, pos);
            return controller == null ? null : controller.inlet(port);
        }, rockSynthesizer, synthesisPlant);
    }

    private static void registerForges() {
        forgeSettings = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("forge_settings"),
                DataComponentType.<List<Integer>>builder().persistent(ForgeEntity.SETTINGS).build());
        for (String kind : List.of("alloy", "circuit")) {
            int lines = 1;
            for (String tier : List.of("", "basic", "advanced", "elite", "ultimate")) {
                String name = tier.isEmpty() ? kind + "_forge" : tier + "_" + kind + "_forge_factory";
                var forge = new EngineeringForge(deviceProperties(name), kind.equals("circuit"), lines);
                Registry.register(BuiltInRegistries.BLOCK, blockKey(name), forge);
                supplies.add(JugcraftRegistry.item(name, props -> new EngineeringForge.Portable(forge, props)));
                forge.menu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id(name),
                        new ExtendedMenuType<>((sync, inventory, pos) -> new ForgeMenu(forge, sync, inventory),
                                BlockPos.STREAM_CODEC.cast()));
                FORGES.add(forge);
                lines += 2;
            }
        }
        Block[] forges = FORGES.toArray(Block[]::new);
        forgeType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("engineering_forge"),
                FabricBlockEntityTypeBuilder.create(ForgeEntity::new, forges).build());
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ForgeEntity unit ? unit.energy : null, forges);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                entity instanceof ForgeEntity unit ? unit.inlet : null, forges);
    }

    private static LargeGeneratorBlock generator(LargeGeneratorBlock.Kind kind) {
        return register(kind.id, new LargeGeneratorBlock(deviceProperties(kind.id), kind));
    }

    private static void largeGenerators() {
        solarHeat = register("solar_heat_generator", new SolarHeatBlock(deviceProperties("solar_heat_generator")));
        var codec = SolarHeatEntity.Contents.CODEC;
        solarHeatContents = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("solar_heat"),
                DataComponentType.<SolarHeatEntity.Contents>builder().persistent(codec)
                        .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(codec)).build());
        solarHeatType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("solar_heat_generator"),
                FabricBlockEntityTypeBuilder.create(SolarHeatEntity::new, solarHeat).build());
        solarHeatMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("solar_heat_generator"),
                new ExtendedMenuType<>((sync, inv, pos) -> new SolarHeatMenu(sync, inv, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            if (!SolarHeatBlock.powerPort(state, side)) return null;
            return LargeMachine.resolve(level, pos, state, entity) instanceof SolarHeatEntity plant ? plant.energy : null;
        }, solarHeat);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            if (!(LargeMachine.resolve(level, pos, state, entity) instanceof SolarHeatEntity plant)) return null;
            return SolarHeatBlock.port(state, side, plant);
        }, solarHeat);
        largeHeat = generator(LargeGeneratorBlock.Kind.HEAT);
        largeGas = generator(LargeGeneratorBlock.Kind.GAS);
        String windId = LargeGeneratorBlock.Kind.WIND.id;
        largeWind = register(windId, new WindTowerBlock(deviceProperties(windId)));
        String mastId = "juganism_wind_mast";
        windMast = Registry.register(BuiltInRegistries.BLOCK, blockKey(mastId),
                new WindTowerBlock.Mast(deviceProperties(mastId).noLootTable()));
        windTowerType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(windId),
                FabricBlockEntityTypeBuilder.create(LargeGeneratorEntity::new, largeWind).build());
        largeGeneratorType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("juganism_large_generator"),
                FabricBlockEntityTypeBuilder.create(LargeGeneratorEntity::new, largeHeat, largeGas).build());
        largeGeneratorMenu = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("juganism_large_generator"),
                new ExtendedMenuType<>((sync, inv, pos) -> new LargeGeneratorMenu(sync, inv, null), BlockPos.STREAM_CODEC.cast()));
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            if (!(LargeMachine.resolve(level, pos, state, entity) instanceof LargeGeneratorEntity unit)) return null;
            return unit.machine.powerPort(state, pos, unit.getBlockPos(), side) ? unit.energy : null;
        }, largeHeat, largeGas, largeWind);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            if (!(LargeMachine.resolve(level, pos, state, entity) instanceof LargeGeneratorEntity unit)) return null;
            return unit.machine.fuelPort(state, pos, unit.getBlockPos(), side) ? unit.tank : null;
        }, largeHeat, largeGas);
    }

    private static BlockBehaviour.Properties deviceProperties(String name) {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).setId(blockKey(name));
    }

    static ResourceKey<Block> blockKey(String name) {
        return ResourceKey.create(Registries.BLOCK, Jugcraft.id(name));
    }

    private static PersonalStorageBlock personal(String name, PersonalStorageBlock block) {
        Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
        JugcraftRegistry.item(name, properties -> new PersonalStorageBlock.Portable(block, properties));
        return block;
    }

    private static DataComponentType<StoredFluid> storedFluid(String name) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id(name),
                DataComponentType.<StoredFluid>builder().persistent(StoredFluid.CODEC)
                        .networkSynchronized(StoredFluid.STREAM_CODEC).build());
    }

    private static Block doll(String name) {
        var props = BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).strength(0.5F)
                .noOcclusion().setId(blockKey(name));
        return register(name, new io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock(
                props, new double[]{4, 0, 4, 12, 14, 14.5}));
    }

    static <T extends Block> T register(String name, T block) {
        Registry.register(BuiltInRegistries.BLOCK, blockKey(name), block);
        JugcraftRegistry.item(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()));
        return block;
    }
}
