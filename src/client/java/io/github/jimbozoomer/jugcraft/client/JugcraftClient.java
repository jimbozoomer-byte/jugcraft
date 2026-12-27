package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.BloodMoon;
import io.github.jimbozoomer.jugcraft.agriculture.ButterChurnBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.HarvestBellBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.HarvestMoon;
import io.github.jimbozoomer.jugcraft.agriculture.JugcraftAgriculture;
import io.github.jimbozoomer.jugcraft.agriculture.OpenCarvingPayload;
import io.github.jimbozoomer.jugcraft.agriculture.OpenEpitaphPayload;
import io.github.jimbozoomer.jugcraft.agriculture.QuernBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.Reindeer;
import io.github.jimbozoomer.jugcraft.agriculture.SpookyBurstPayload;
import io.github.jimbozoomer.jugcraft.client.arms.ArmsMotion;
import io.github.jimbozoomer.jugcraft.client.arms.FlailHeads;
import io.github.jimbozoomer.jugcraft.client.arms.TwoHandedInput;
import io.github.jimbozoomer.jugcraft.drone.DroneTerminalBlock;
import io.github.jimbozoomer.jugcraft.drone.JugcraftDrones;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.guide.EngineersHandbookItem;
import io.github.jimbozoomer.jugcraft.kinetic.JugcraftKinetics;
import io.github.jimbozoomer.jugcraft.logistics.JugcraftLogistics;
import io.github.jimbozoomer.jugcraft.machine.JugcraftMachines;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import io.github.jimbozoomer.jugcraft.prospecting.SurveyPayload;
import io.github.jimbozoomer.jugcraft.solar.JugcraftSolar;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.weapons.JugcraftWeapons;
import io.github.jimbozoomer.jugcraft.weapons.WeaponArtPayload;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/**
 * Client entrypoint: machine and Cooking Pot menus to their screens, the wind turbine and belt renderers,
 * the handbook to its book, ore surveys to the prospector screen, carved and giant pumpkins to their renderers and carving screen,
 * pumpkin boats to theirs, gravestones to the renderer of their engravings, and Halloween's night creatures,
 * thrown pumpkins and landing markers to theirs; the Harvest Moon's state to the pumpkins' sparks; the drone
 * depot's renderers (drones, pickup lift, control room screen) and terminal screen, and the server's season to
 * grass and foliage colours, the Party key to the Party screen, and the Encyclopedia key and inventory button to the
 * Encyclopedia; and the mesh item models the Runebound arms are drawn with (MeshItemModels).
 */
public final class JugcraftClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MachineRotors.register();
		ApartmentTourScreen.register();
		SnowVehicleRenderer.register();
        SnowcatRenderer.register();
        LanderRenderer.register();
        StudioTramRenderer.register();
		LunaryanRenderer.register();
		BellBelowRenderer.register();
		MarketSkiffRenderer.register();
		MartianRenderer.register();
		CanalChickenRenderer.register();
		MoonCowRenderer.register();
		PleiadianRenderer.register();
		ConvoyRenderer.register();
		JailerRenderer.register();
		DriftCrewRenderer.register();
        OrchidCrewRenderer.register();
		BellMothRenderer.register();
		SilverbeeRenderer.register();
		MirrorBeetleRenderer.register();
		PostBoatRenderer.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.space.Station.PANEL,PressureScreen::new);
        FlightGuide.register();
		SurveyScreen.register();
        FlightHud.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.space.Spaceflight.CHART,FlightScreen::new);
		HillSledRenderer.register();
		IceSkiffRenderer.register();
		WinterCourtRenderer.register();
		ClientPlayNetworking.registerGlobalReceiver(io.github.jimbozoomer.jugcraft.krampus.CourtWarning.TYPE,
			(payload,context) -> payload.draw(context.client().level));
		LanternHillBoardScreen.register();
		RaceBoardScreen.register();
        MarketDirectoryScreen.register();
        MerchantBoardScreen.register();
        BlackpineAtlasScreen.register();
        WinterFairScreen.register();
        TideAlmanacScreen.register();
        StationBoardScreen.register();
        StarfallScreen.register();
        FirstBuildsScreen.register();
        FactoryScreen.register();
        MagicRecipeScreen.register();
        RitualOutlines.register();
        AnglerScreen.register();
        LineMeterScreen.register();
        net.minecraft.client.gui.screens.MenuScreens.register(io.github.jimbozoomer.jugcraft.agriculture.StockRelay.MENU,StockRelayScreen::new);
        LineOutlines.register();
        MarketStudyScreen.register();
		RaceEditorScreen.register();
		RacePreviewRenderer.register();
		if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris")) {
			io.github.jimbozoomer.jugcraft.client.compat.GeckoIrisCompat.register();
		}
		io.github.jimbozoomer.jugcraft.client.update.JugcraftUpdates.register();
		JimtafactsClient.register();
		JimtaMimicClient.register();
		io.github.jimbozoomer.jugcraft.client.jimtafacts.JimtafactsWearables.register();
		io.github.jimbozoomer.jugcraft.client.jimtafacts.DigitalStorageClient.register();
		io.github.jimbozoomer.jugcraft.client.jimtafacts.DigitalEquipmentClient.register();
		io.github.jimbozoomer.jugcraft.client.jimtafacts.DigitalStorageRenderer.register();
        io.github.jimbozoomer.jugcraft.client.jimtafacts.CivilWorkshopRenderer.register();
        io.github.jimbozoomer.jugcraft.client.jimtafacts.WorkshopLaserRenderer.register();
        io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialRotorRenderer.register();
		io.github.jimbozoomer.jugcraft.client.jimtafacts.ComputerClient.register();
		WorkshopRobotRenderer.register();
		io.github.jimbozoomer.jugcraft.client.jimtafacts.JimtaSpellbooksClient.register();
		AcademyAtmosphere.register();
		MeshItemModels.register();
		StructureItemRenderers.register();
		new io.github.jimbozoomer.jugcraft.client.scary.ScaryClient().onInitializeClient();
		// Chima the lion cub (docs/features/chima.md).
		ModelLayerRegistry.registerModelLayer(io.github.jimbozoomer.jugcraft.client.chima.ChimaModel.LAYER,
				io.github.jimbozoomer.jugcraft.client.chima.ChimaModel::createLayer);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.creatures.chima.ChimaMod.CHIMA,
				io.github.jimbozoomer.jugcraft.client.chima.ChimaRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.distributorType,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientDistributorRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.minerType,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientMinerStatusRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.binType,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientBinRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.qioType,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientQioRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.tankType,
                context -> new GlassTankRenderer.Workshop());
        GlassTankRenderer.Workshop.registerColors();
        io.github.jimbozoomer.jugcraft.client.juganism.ConnectedGlassModel.register();
        io.github.jimbozoomer.jugcraft.client.juganism.WorkshopSounds.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientWindRenderer.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientWindTowerRenderer.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientSolarHeatRenderer.register();
        io.github.jimbozoomer.jugcraft.juganism.Hdpe.forEachColor((block, tint) ->
                net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(
                        net.minecraft.client.color.block.BlockTintSources.constant(tint)), block));
        io.github.jimbozoomer.jugcraft.client.juganism.ClientTurbineRenderer.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientPhaseEffects.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientProcessorRenderer.register();
        for (var factory : io.github.jimbozoomer.jugcraft.juganism.Juganism.PROCESS_FACTORIES)
            MenuScreens.register(factory.menu, io.github.jimbozoomer.jugcraft.client.juganism.ProcessFactoryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.dissolution.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.reactionChamber.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.pigmentExtractor.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.paintingMachine.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.largeSynthesizer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.synthesizer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.fluidReplicator.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.chemicalReplicator.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.oxidizer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.washer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.crystallizer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.steamMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SteamScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.fissionMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.FissionScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.fusionMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.FusionScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.spsMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SpsScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.evaporationMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.EvaporationScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.resistiveMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.HeaterScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.fuelwoodMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.HeaterScreen::new);
        for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.LIQUIFIERS)
            MenuScreens.register(machine.menu, io.github.jimbozoomer.jugcraft.client.juganism.LiquifierScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.plenisherMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.PlenisherScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.pumpMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.PumpScreen::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.teleporterType,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientTeleporterRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.seismicType,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientSeismicRenderer::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.entangloporterMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.QuantumScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.teleporterMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.TeleporterScreen::new);
        EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.WorkshopBalloon.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientBalloonRenderer::new);
        EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.RobitEntity.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientRobitRenderer::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.RobitEntity.MENU,
                io.github.jimbozoomer.jugcraft.client.juganism.RobitScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.radioactiveMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.RadioactiveScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.networkMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.NetworkScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.transmissionMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.TransmissionScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.solarHeatMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SolarHeatScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.largeGeneratorMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.LargeGeneratorScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.wirelessMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.WirelessScreen::new);
        for (var charger : io.github.jimbozoomer.jugcraft.juganism.Juganism.CHARGERS)
            MenuScreens.register(charger.menu, io.github.jimbozoomer.jugcraft.client.juganism.ChargerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.industrialPump.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.IndustrialPumpScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.digitalPump.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.IndustrialPumpScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.rockSynthesizer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.PetrogenicScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.synthesisPlant.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.PetrogenicScreen::new);
        for (var forge : io.github.jimbozoomer.jugcraft.juganism.Juganism.FORGES)
            MenuScreens.register(forge.menu, io.github.jimbozoomer.jugcraft.client.juganism.ForgeScreen::new);
        io.github.jimbozoomer.jugcraft.client.juganism.ClientEngineeringPreview.register();
        io.github.jimbozoomer.jugcraft.client.juganism.BuilderRenderer.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ConstructorRenderer.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientRefineryPreview.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.jumpMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.JumpScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.clockMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.OverclockScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.refineryMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.RefineryScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.blueprintBuilderMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.BlueprintBuilderScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.constructorMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.ConstructorScreen::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.blueprintBuilderType,
                io.github.jimbozoomer.jugcraft.client.juganism.BuilderRenderer::new);
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.constructorType,
                io.github.jimbozoomer.jugcraft.client.juganism.ConstructorRenderer::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.crafterMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.CrafterScreen::new);
        io.github.jimbozoomer.jugcraft.client.juganism.CrafterScreen.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientMekaBeam.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.ReactorLogicMenu.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.ReactorLogicScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.EnergyCubeMenu.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.EnergyCubeScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.ConfiguratorMenu.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.ConfiguratorScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.MagnetizerMenu.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.MagnetizerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.upgradeControllerMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.UpgradeControllerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.distributorMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.DistributorScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.oreMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.OredictionificatorScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.securityMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SecurityScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.stabilizerMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.StabilizerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.quantumMinerMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.DigitalMinerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.companionMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.CompanionScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.minerMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.DigitalMinerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.modificationMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.ModificationScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.seismicMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SeismicScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.qioMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.QioScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.sorterMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SorterScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.formulaMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.FormulaScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.separatorMenu,
                io.github.jimbozoomer.jugcraft.client.juganism.SeparatorScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.chemicalInfuser.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.pigmentMixer.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.rotary.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen::new);
        for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.CENTRIFUGES)
            MenuScreens.register(machine.menu, io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen::new);
        for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.LARGE_PROCESSORS)
            MenuScreens.register(machine.menu, io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.juganism.Juganism.activator.menu,
                io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen::new);
        for (var workshop : io.github.jimbozoomer.jugcraft.juganism.Juganism.WORKSHOPS) {
            MenuScreens.register(workshop.menu, io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen::new);
        }
		for (MachineKind kind : MachineKind.values()) {
			MenuScreens.register(JugcraftMachines.menuType(kind), MachineScreen::new);
		}
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.PlantInterior.SIGN_ENTITY, PlantSignRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.PlantInterior.STATUS_ENTITY, StatusScreenRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.PlantInterior.LIVE_PANEL_ENTITY, LivePanelRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.PlantInterior.LOCKER_ENTITY, LockerRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.PlantInterior.RACK_ENTITY, StorageRackRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.PlantInterior.ROLLER_ENTITY, RollerDoorRenderer::new);
		SpeedGateRenderer.register();
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.StorageTanks.PORT_ENTITY, StorageTankRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.StorageTanks.GATE_ENTITY, RailingGateRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.StorageTanks.HATCH_ENTITY, StorageTankHatchRenderer::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.machine.form.JugcraftForms.MENU, FormMachineScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.pharmacology.DreamStudies.MENU, DreamStudyScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.workshop.JugcraftWorkshop.MENU, WorkshopScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.storage.JugcraftStorage.STORAGE_CRATE_MENU, StorageCrateScreen::new);
		WorkshopScreen.registerOverlayCompatibility();
		MenuScreens.register(io.github.jimbozoomer.jugcraft.vehiclebay.VehicleBays.MENU, VehicleBayScreen::new);
		BlockEntityRenderers.register(io.github.jimbozoomer.jugcraft.vehiclebay.VehicleBays.ENTITY, VehicleBayRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.machine.form.IndustrialForms.ENTITY, FormMachineRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.workshop.JugcraftWorkshop.PRESS_ENTITY, FormMachineRenderer::new);
		MenuScreens.register(JugcraftAgriculture.COOKING_POT_MENU, CookingPotScreen::new);
        MenuScreens.register(JugcraftTools.CHARGING_STATION_MENU, ChargingStationScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.rocketry.JugcraftRocketry.ROCKET_PAD_MENU, RocketPadScreen::new);
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.rocketry.JugcraftRocketry.ZIPLINE_RIDER,
				net.minecraft.client.renderer.entity.NoopRenderer::new);
		BlockEntityRenderers.register(io.github.jimbozoomer.jugcraft.rocketry.JugcraftRocketry.ZIPLINE_ANCHOR_ENTITY, ZiplineRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.rocketry.JugcraftRocketry.COMBAT_ROCKET, ThrownItemRenderer::new);
		// The flying-microjets follow-up: a Microjet in flight shows as the round.
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.guns.JugcraftGuns.MICROJET, ThrownItemRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.lair.JugcraftLairs.MIST_GATE,
				net.minecraft.client.renderer.entity.NoopRenderer::new);
		VesperineClient.register();
		TatterlaceClient.register();
		YetiKingClient.register();
		CinderTyrantClient.register();
		LanternFenClient.register();
		MireHagClient.register();
		CryptLichClient.register();
		IronDreadnoughtClient.register();
		AlphaWerewolfClient.register();
		PumpkinKingClient.register();
		HessianHorsemanClient.register();
		CydonianSentinelClient.register();
		StormRocClient.register();
		GlassAbbotClient.register();
		AstrawandClient.register();
		BlockEntityRendererRegistry.register(JugcraftMachines.MACHINE_ENTITY, WindTurbineRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftKinetics.BELT_PULLEY_ENTITY, BeltRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftKinetics.SHAFT_ENTITY, KineticRotorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftLogistics.CONVEYOR_ENTITY, ConveyorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftTools.CHARGING_STATION_ENTITY, ChargingStationRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.powerline.JugcraftPowerLines.ANCHOR_ENTITY, context -> new LineRenderer());
		// Every MBS item shows a see-through copy of what it would place (the power lines' preview among them).
		MbsPreview.register();
        PoweredToolPreview.register();
		WallRunModel.register();
		io.github.jimbozoomer.jugcraft.nuclear.StorageTanks.openScreen = pos -> net.minecraft.client.Minecraft.getInstance().gui.setScreen(new StorageTankScreen(pos));
		WallRunOverlay.register();
		RocketPackClient.register();
		FinanceClient.register();
		BroomstickClient.register();
		io.github.jimbozoomer.jugcraft.client.pegasus.PegasusClient.register();
		// The horse breeds' layers and renderers, and the Pegasus's pack layer (docs/features/horse-breeds.md).
		io.github.jimbozoomer.jugcraft.client.horses.HorseBreedsClient.register();
		BalloonClient.register();
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.airship.JugcraftAirships.ZEPPELIN, ZeppelinRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.menagerie.PirateShips.SHIP, PirateShipRenderer::new);
		PirateShipRenderer.register();
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.menagerie.PirateShips.DECK, net.minecraft.client.renderer.entity.NoopRenderer::new);
		// The raider faction (batch 57): infantry in uniform, the walker and blimp in raider paint, and their bombs.
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.GRUNT, RaiderRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.GRENADIER, RaiderRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.OFFICER, RaiderRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.GUNNER, RaiderRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.WALKER, RaiderWalkerRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.BLIMP, RaiderBlimpRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.raiders.JugcraftRaiders.BOMB, ThrownItemRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(RaiderModel.LAYER, TownsfolkModel::createLayer);
		ZeppelinClient.register();
		AircraftClient.register();
        io.github.jimbozoomer.jugcraft.furniture.ArtisanFurniture.openEditor = pos -> net.minecraft.client.Minecraft.getInstance().gui.setScreen(new ArtisanScreen(pos));
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.furniture.ArtisanFurniture.ENTITY, DesignedFurnitureRenderer::new);
        ArtisanItemRenderer.register();
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.walker.JugcraftWalkers.DIESEL_WALKER, DieselWalkerRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.walker.JugcraftWalkers.ARMOURED_WALKER, ArmouredWalkerRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.walker.JugcraftWalkers.HOWITZER_WALKER, HowitzerWalkerRenderer::new);
		WalkerClient.register();
		WalkerCockpitClient.register();
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.landship.JugcraftLandships.LANDSHIP, LandshipRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.landship.JugcraftLandships.SHELL, ThrownItemRenderer::new);
		LandshipClient.register();
		// The trains (docs/features/trains.md): axle places in pixels, keep in step with tools/trains.py AXLES.
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.train.JugcraftTrains.LOCOMOTIVE, context -> new TrainRenderer<>(context,
				"train_locomotive", io.github.jimbozoomer.jugcraft.train.Locomotive.LENGTH, 22.0F, 8.0F, -8.0F, -22.0F));
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.train.JugcraftTrains.PASSENGER_CAR, context -> new TrainRenderer<>(context,
				"train_passenger_car", io.github.jimbozoomer.jugcraft.train.PassengerCar.LENGTH, 20.0F, 10.0F, -10.0F, -20.0F));
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.train.JugcraftTrains.CARGO_WAGON, context -> new TrainRenderer<>(context,
				"train_cargo_wagon", io.github.jimbozoomer.jugcraft.train.CargoWagon.LENGTH, 16.0F, -16.0F));
		TrainClient.register();
		RailBenderScreen.register();
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftArtillery.SIEGE_MORTAR, ArtilleryRenderers.Mortar::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftArtillery.HOWITZER, ArtilleryRenderers.Howitzer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftArtillery.FLAK_GUN, ArtilleryRenderers.Flak::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftArtillery.BALLOON, ArtilleryRenderers.Balloon::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftArtillery.HEAVY_SHELL, ThrownItemRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftArtillery.FLAK_SHELL, ThrownItemRenderer::new);
		for (var type : io.github.jimbozoomer.jugcraft.artillery.JugcraftTowerGuns.TYPES.values()) {
			EntityRendererRegistry.register(type, TowerGunRenderer::new);
		}
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.artillery.JugcraftTowerGuns.GREAT_SHELL, ThrownItemRenderer::new);
		ArtilleryClient.register();
		BlockEntityRenderers.register(io.github.jimbozoomer.jugcraft.building.Trenchworks.SEARCHLIGHT_ENTITY, SearchlightRenderer::new);
		ArmsMotion.load();
		FlailHeads.load();
		FlailHeads.register();
		TwoHandedInput.register();
		ClientPlayNetworking.registerGlobalReceiver(WeaponArtPayload.TYPE, (payload, context) -> ArmsMotion.receive(payload));
		EntityRendererRegistry.register(JugcraftWeapons.GRENADE, ThrownItemRenderer::new);
        EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialDynamite.THROWN,ThrownItemRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.weapons.JugcraftArms.THROWN_ARM,
				io.github.jimbozoomer.jugcraft.client.arms.ThrownArmRenderer::new);
		PetroFluidsClient.register();
		RocketPackLayer.register();
        OwnerBackpackWearable.register();
        OwnerWingsClient.register();
        OwnerZoom.register();
        WoodlandMechanisms.optics();
        BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.agriculture.WoodlandCamp.MECHANISM,WoodlandMechanisms::new);
        OwnerRibbitsClient.register();
        OwnerChatAnimation.register();
        OwnerThirdPerson.register();
        OwnerSupplementRenderer.register();OwnerRopeArrowRenderer.register();
        OwnerAmendmentRenderer.register();
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalRoyalWeapon.TYPE,BotanicalRoyalWeaponRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalPinkWither.TYPE,BotanicalPinkWitherRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalGaia.TYPE,BotanicalGaiaRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalTransport.CART,c->new net.minecraft.client.renderer.entity.MinecartRenderer(c,net.minecraft.client.model.geom.ModelLayers.MINECART));
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalThrownTools.TYPE,BotanicalThrownRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalEnderAir.TYPE,net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.CorporeaSpark.TYPE,net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalLightRide.TYPE,net.minecraft.client.renderer.entity.NoopRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalManaStorm.TYPE,net.minecraft.client.renderer.entity.NoopRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalBurst.TYPE,net.minecraft.client.renderer.entity.NoopRenderer::new);
        BotanicalMonocleClient.register();BotanicalWearables.register();BotanicalMovementClient.register();BotanicalWorkshopRenderer.register();BotanicalArmorRenderer.register();ArcaneForgeScreen.register();WildFoliaathRenderer.register();
        WildGongRenderer.register();
        WildSmallCreatureRenderer.register();
        WildDartRenderer.register();
        WildNagaRenderer.register();
        WildWroughtRenderer.register();
        WildFrostRenderer.register();
        WildBluffRenderer.register();
        WildElokosaRenderer.register();WildSunRenderer.register();WildEarthRenderer.register();
        WildParticle.register();
        io.github.jimbozoomer.jugcraft.wilds.WildGrottol.playTune=e->{if(e.getVehicle()!=null)net.minecraft.client.Minecraft.getInstance().getSoundManager().play(new net.minecraft.client.resources.sounds.EntityBoundSoundInstance(io.github.jimbozoomer.jugcraft.wilds.OwnerWilds.sound("music.black_pink"),net.minecraft.sounds.SoundSource.NEUTRAL,1,1,e.getVehicle(),e.getId()));};
        WildArmorRenderer.register();
        WildPlayerAnimations.register();
        WildFrozenVisuals.register();
        ArcaneWindRenderer.register();
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalRodEffect.TYPE,net.minecraft.client.renderer.entity.NoopRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalPixie.TYPE,BotanicalPixieRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.botany.BotanicalBolt.TYPE,net.minecraft.client.renderer.entity.NoopRenderer::new);
        OwnerSignDisplayRenderer.register();
        OwnerLecternEditScreen.register();
        io.github.jimbozoomer.jugcraft.client.aquatic.OwnerAquaticStationRenderer.register();
        io.github.jimbozoomer.jugcraft.aquatic.OwnerLandTurtles.TYPES.forEach((name,type)->net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type,c->new io.github.jimbozoomer.jugcraft.client.aquatic.OwnerTurtleRenderer(c,name)));
        io.github.jimbozoomer.jugcraft.aquatic.OwnerAquaculture.TYPES.forEach((name,type)->net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type,c->new io.github.jimbozoomer.jugcraft.client.aquatic.OwnerFishRenderer(c,io.github.jimbozoomer.jugcraft.aquatic.OwnerAquaculture.SPECIES.get(name).shape())));
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.aquatic.OwnerFishMount.TYPE,io.github.jimbozoomer.jugcraft.client.aquatic.OwnerFishMountRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.minecraft.world.entity.EntityTypes.FISHING_BOBBER,io.github.jimbozoomer.jugcraft.client.aquatic.OwnerFishingHookRenderer::new);
        ItemTooltipCallback.EVENT.register((stack,context,flag,lines)->{String weight=io.github.jimbozoomer.jugcraft.aquatic.OwnerFishWeights.description(stack);if(!weight.isEmpty())lines.add(net.minecraft.network.chat.Component.literal(weight).withStyle(net.minecraft.ChatFormatting.AQUA));});
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.menagerie.FloweryMooblooms.TYPE,FloweryMoobloomRenderer::new);
		HazmatLayer.register();
		UniformLayer.register();
		RadiationHud.register();
		RadiationNeedle.register();
        io.github.jimbozoomer.jugcraft.client.juganism.ClientMekaDraw.register();
        EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.juganism.MekaArrow.TYPE,
                io.github.jimbozoomer.jugcraft.client.juganism.ClientMekaArrowRenderer::new);
		GhostSheetLayer.register();
		CostumeLayer.register();
        HarvestCostumeLayer.register();
        ChristmasTreeLayer.register();
        FestiveWardrobeLayer.register();
        BoardGameScreen.register();
        PetInventoryScreen.register();
        TownDispatchScreen.register();
        BlockEntityRenderers.register(io.github.jimbozoomer.jugcraft.boardgames.BoardGames.ENTITY,BoardTableRenderer::new);
		FacePaintLayer.register();
		NutcrackerLayer.register();
        TownParadeLayer.register();
		GiftFleeceLayer.register();
		RetroTraderLayer.register();
		RetroTraderClient.register();
		BeardshyRenderer.register();
		WornModelLayer.register();
		BlockEntityRendererRegistry.register(JugcraftKinetics.HAND_CRANK_ENTITY, KineticRotorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftKinetics.ELECTRIC_MOTOR_ENTITY, KineticRotorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftKinetics.FLYWHEEL_ENTITY, KineticRotorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftFluids.TANK_ENTITY, GlassTankRenderer::new);
        BlockEntityRenderers.register(JugcraftFluids.PUMP_ENTITY,FactoryPumpRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftSolar.SOLAR_TRACKER_ENTITY, KineticRotorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftSolar.HELIOSTAT_ENTITY, KineticRotorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftKinetics.STEAM_ENGINE_ENTITY, KineticRotorRenderer::new);
		// An MBS's longer placing reach while in the main hand (placement/StructureReach.java), set at once on the
		// client too so the crosshair reaches as soon as the item is in the hand.
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player != null) {
				io.github.jimbozoomer.jugcraft.placement.StructureReach.update(client.player);
                PoweredToolPreview.tick(client);
			}
		});
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.getItem() instanceof net.minecraft.world.item.BlockItem placed
					&& placed.getBlock() instanceof io.github.jimbozoomer.jugcraft.machine.BulkHearth hearth) {
				String key = hearth.getDescriptionId();
				for (String suffix : new String[]{".site", ".rate"}) {
					lines.add(net.minecraft.network.chat.Component.translatable(key + suffix).withStyle(net.minecraft.ChatFormatting.GOLD));
				}
			}
			int side = io.github.jimbozoomer.jugcraft.placement.StructureReach.longestSide(stack, true);
			if (side > 0) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.jugcraft.structure_reach", 2 * side)
						.withStyle(net.minecraft.ChatFormatting.GRAY));
			}
			StoredFluid stored = stack.get(JugcraftFluids.STORED_FLUID);
			if (stored != null) {
				lines.add(stored.describe());
			}
			String plating = stack.get(io.github.jimbozoomer.jugcraft.machine.Electroplating.PLATING);
			if (plating != null) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.jugcraft.plating." + plating)
						.withStyle(net.minecraft.ChatFormatting.GOLD));
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.jugcraft.plating.repair")
						.withStyle(net.minecraft.ChatFormatting.GRAY));
			}
			// The hydroponic bay runs on nutrient solution only; piped water is refused (docs/features/hydroponics.md).
			var hydroponicBay = io.github.jimbozoomer.jugcraft.machine.JugcraftMachines.MACHINES
					.get(io.github.jimbozoomer.jugcraft.machine.MachineKind.HYDROPONIC_BAY);
			if (hydroponicBay != null && stack.is(hydroponicBay.asItem())) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.jugcraft.hydroponic_bay")
						.withStyle(net.minecraft.ChatFormatting.GRAY));
			}
		});
        io.github.jimbozoomer.jugcraft.juganism.WalkieTalkie.open = hand ->
                Minecraft.getInstance().gui.setScreen(new io.github.jimbozoomer.jugcraft.client.juganism.WalkieTalkieScreen(hand));
        io.github.jimbozoomer.jugcraft.juganism.EngineeringGuide.open = () ->
                GuideAtlas.show(null,"juganism");
		EngineersHandbookItem.openScreen = () -> GuideAtlas.show(null,"engineering");
		// Gear traits' descriptions show while Shift is held (gear/TraitTooltips.java, docs/features/trait-details.md).
		io.github.jimbozoomer.jugcraft.gear.TraitTooltips.details = () -> Minecraft.getInstance().hasShiftDown();
		SeasonColors.register();
		WoodColors.register();
		TreeLeafColors.register();
		OwnerBuildingColors.register();
		PartyClient.register();
		ConcordanceClient.register();
		GunsClient.register();
		EchoViewClient.register();
		DrugVisuals.register();
		StrainClient.register();
		DreamSenseClient.register();
		JugcraftKeyBindings.register();
		// The Jugcraft Encyclopedia: its key, its inventory button and its screen (Concordance Chunk A, A-04).
		EncyclopediaClient.register();
        BuildListScreen.register();
        CraftingChoicesClient.register();
		ClientPlayNetworking.registerGlobalReceiver(SurveyPayload.TYPE, (payload, context) -> {
			// Surveys finish seconds after the click: never replace a screen opened since (a chest, chat). The result is saved
			// on the scanner, which shows it again on Shift-use (Shift+Sprint for the advanced one).
			var client = Minecraft.getInstance();
			if (client.gui.screen() == null) client.gui.setScreen(new ProspectorScreen(payload));
			else if (client.player != null) client.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Survey complete: Shift-use the scanner to view it"));
		});
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CARVED_PUMPKIN_ENTITY, CarvedPumpkinRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GIANT_PUMPKIN_ENTITY, GiantPumpkinRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SCARECROW_ENTITY, ScarecrowRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GRAVESTONE_ENTITY, GravestoneRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HEADSTONE_ENTITY, HeadstoneRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GRAVEYARD_BUILDING_ENTITY, GraveyardBuildingRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(OpenEpitaphPayload.TYPE,
				(payload, context) -> Minecraft.getInstance().gui.setScreen(new EpitaphScreen(payload)));
		BlockEntityRendererRegistry.register(JugcraftAgriculture.STRING_LIGHT_HOOK_ENTITY, StringLightsRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HAUNTED_PORTRAIT_ENTITY, HauntedPortraitRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FLOATING_CANDLE_ENTITY, FloatingCandleRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PUMPKIN_CRATE_ENTITY, PumpkinCrateRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PRODUCE_DISPLAY_ENTITY, ProduceDisplayRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CHALKBOARD_SIGN_ENTITY, ChalkboardSignRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.QUERN_ENTITY,
				context -> new HandWorkedRenderer<QuernBlockEntity>(context, HandWorkedRenderer.STATION, HandWorkedRenderer.TURN));
		BlockEntityRendererRegistry.register(JugcraftAgriculture.BUTTER_CHURN_ENTITY,
				context -> new HandWorkedRenderer<ButterChurnBlockEntity>(context, HandWorkedRenderer.STATION, HandWorkedRenderer.PLUNGE));
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HARVEST_BELL_ENTITY,
				context -> new HandWorkedRenderer<HarvestBellBlockEntity>(context, HandWorkedRenderer.BELL, HandWorkedRenderer.SWING));
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HAY_PULLEY_ENTITY, HayPulleyRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PLANTER_ENTITY, PlanterRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PORCH_SWING_ENTITY, PorchSwingRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.TEA_KETTLE_ENTITY, TeaKettleRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CHOPPING_BLOCK_ENTITY, ChoppingBlockRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.BLANKET_LADDER_ENTITY, BlanketLadderRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.KNITTING_BASKET_ENTITY, KnittingBasketRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.COTTON_CANDY_CART_ENTITY, CottonCandyCartRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.POPCORN_WAGON_ENTITY, PopcornWagonRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.TICKET_BOOTH_ENTITY, TicketBoothRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.WHACK_A_ZOMBIE_ENTITY, WhackAZombieRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SHOOTING_GALLERY_ENTITY, ShootingGalleryRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GHOST_TRAIN_ENTITY, GhostTrainRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.HAUNTED_CAROUSEL, HauntedCarouselRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HAUNTED_MAILBOX_ENTITY, HauntedMailboxRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PUMPKIN_PATH_LIGHT_ENTITY, PumpkinPathLightRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SKELETON_ANIMAL_ENTITY, SkeletonAnimalRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.RISING_ZOMBIE_ENTITY, RisingZombieRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GARGOYLE_KNOCKER_ENTITY, GargoyleKnockerRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CRASHED_WITCH_ENTITY, CrashedWitchRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CANDY_CHUTE_ENTITY, CandyChuteRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CANDY_CORN_DISPENSER_ENTITY, CandyCornDispenserRenderer::new);
		ChristmasRailwayRenderer.register();
		StallNameplateRenderer.register();
		EntityRendererRegistry.register(Reindeer.TYPE, ReindeerRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.agriculture.SantaFlight.TYPE, SantaFlightRenderer::new);
		ChristmasGuardRenderer.register();
		ClockworkElfRenderer.register();
		ReverieClient.register();
		ConnectedRugModel.register();
		GingerbreadJoins.register();
		BlockEntityRendererRegistry.register(JugcraftAgriculture.ROCKING_CHAIR_ENTITY, RockingChairRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.LURKING_EYES_ENTITY, LurkingEyesRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SILHOUETTE_WINDOW_ENTITY, SilhouetteWindowRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GIANT_FAKE_SPIDER_ENTITY, GiantFakeSpiderRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HAUNTED_CHANDELIER_ENTITY, HauntedChandelierRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PIPE_ORGAN_ENTITY, PipeOrganRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SUIT_OF_ARMOR_ENTITY, SuitOfArmorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.DUST_SHEET_ENTITY, DustSheetRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPIRIT_MIRROR_ENTITY, SpiritMirrorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.TATTERED_CURTAINS_ENTITY, TatteredCurtainsRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CREEPY_DOLL_ENTITY, CreepyDollRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.TESLA_COIL_ENTITY, TeslaCoilRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.LAB_TABLE_ENTITY, LabTableRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPECIMEN_JAR_ENTITY, SpecimenJarRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SARCOPHAGUS_ENTITY, MummySarcophagusRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.RAVEN_PERCH_ENTITY, RavenRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.BLACK_CAT_ENTITY, BlackCatRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.INFLATABLE_ENTITY, InflatableRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PORCH_WITCH_ENTITY, PorchWitchRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.ORGAN_GRINDER_SKELETON_ENTITY, OrganGrinderSkeletonRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.ANIMATRONIC_WEREWOLF_ENTITY, AnimatronicWerewolfRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FLYING_CRANK_GHOST_ENTITY, FlyingCrankGhostRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CLOCKWORK_RAVEN_ENTITY, ClockworkRavenRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PUMPKIN_DRUMMER_ENTITY, PumpkinDrummerRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SHOW_CONTROLLER_ENTITY, ShowControllerRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.STEAM_TRACTION_ENGINE_ENTITY, SteamTractionEngineRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.WIND_CHIMES_ENTITY, BoneWindChimesRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.WEATHERVANE_ENTITY, WeathervaneRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPOOKY_SIGN_ENTITY, SpookySignRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GLOW_PAINT_ENTITY, GlowPaintRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.BRAZIER_ENTITY, WitchFireBrazierRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SHADOW_LAMP_ENTITY, ShadowPuppetLampRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FLOATING_HAT_ENTITY, FloatingWitchHatRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.JUMP_SCARE_ENTITY, JumpScareTrapRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.BOWLING_SCOREBOARD_ENTITY, BowlingScoreboardRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.DANCE_FLOOR_ENTITY, DanceFloorRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GHOST_BELL_ENTITY, GhostBellRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FLYING_EYEBALL_ENTITY, FlyingEyeballRenderer::new);
		// Halloween decorations batch 17, the Witch's Workshop.
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HORNED_SKULL_CAULDRON_ENTITY, HornedSkullCauldronRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CANDELABRUM_ENTITY, CandelabrumRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.ENCHANTED_BROOM_ENTITY, EnchantedBroomRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.DUSTPAN_ENTITY, DustpanRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SHOWCASE_ENTITY, ShowcaseRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.MOTH_CASE_ENTITY, MothCaseRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.ODDITY_JAR_ENTITY, OddityJarRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GIANT_HEART_ENTITY, GiantBeatingHeartRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPECIMEN_VESSEL_ENTITY, SpecimenVesselRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.COFFIN_WARDROBE_ENTITY, CoffinWardrobeRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SARCOPHAGUS_TOMB_ENTITY, SarcophagusRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.COLOSSAL_SKULL_ENTITY, ColossalSkullRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GARGOYLE_SENTINEL_ENTITY, GargoyleSentinelRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GARGOYLE_RAINSPOUT_ENTITY, GargoyleRainspoutRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.LIGHTNING_HARNESS_ENTITY, LightningHarnessRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CRAWLING_HAND_ENTITY, CrawlingHandRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SILK_COCOON_ENTITY, SilkCocoonRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.EGG_SAC_ENTITY, EggSacRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SILK_SPOOL_ENTITY, SilkSpoolRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.DINING_CHAIR_ENTITY, DiningChairRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.TABLE_SETTING_ENTITY, TableSettingRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.GRANDFATHER_CLOCK_ENTITY, GrandfatherClockRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.WITCHLIGHT_ENTITY, WitchlightRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SILHOUETTE_ENTITY, YardSilhouetteRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.MOON_LAMP_ENTITY, HarvestMoonLampRenderer::new);
		// Halloween decorations batch 20, Pumpkin Night.
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SINGING_PUMPKIN_ENTITY, SingingPumpkinRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HARVEST_EFFIGY_ENTITY, HarvestEffigyRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FARM_STAND_ENTITY, FarmStandRenderer::new);
		MenuScreens.register(JugcraftAgriculture.FARM_STAND_MENU, FarmStandScreen::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FORTUNE_TABLE_ENTITY, FortuneTellerTableRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.BONFIRE_ENTITY, HalloweenBonfireRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.WAX_POT_ENTITY, WaxPotRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.AURA_CANDLE_ENTITY, AuraCandleRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CIDER_PRESS_ENTITY, CiderPressRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CANNING_KETTLE_ENTITY, CanningKettleRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.PANTRY_SHELF_ENTITY, PantryShelfRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPICE_RACK_ENTITY, SpiceRackRenderer::new);
		ParticleProviderRegistry.getInstance().register(JugcraftAgriculture.FOG, FogParticle::provider);
		ParticleProviderRegistry.getInstance().register(JugcraftAgriculture.SNOWPETAL, net.minecraft.client.particle.FallingLeavesParticle.CherryProvider::new);
		ParticleProviderRegistry.getInstance().register(JugcraftAgriculture.ACADEMY_LEAF, AcademyLeafParticle::provider);
		ParticleProviderRegistry.getInstance().register(JugcraftAgriculture.SPOOKY_SPARK, SpookySparkParticle::provider);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SHOW_LAUNCHER_ENTITY, ShowLauncherRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.SPOOKY_ROCKET, context -> new ThrownItemRenderer<>(context, 1.0F, true));
		EntityRendererRegistry.register(JugcraftAgriculture.SKY_LANTERN, SkyLanternRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.FLYING_BROOMSTICK, BroomstickRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.WEREWOLF, WerewolfRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.SQUIRREL, SquirrelRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.PUMPKLING, PumpklingRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.gear.JugcraftGrapple.GRAPPLE_HOOK, GrappleHookRenderer::new);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.weapons.FieldChemistry.CHEMICAL_CLOUD,
				net.minecraft.client.renderer.entity.NoopRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.RESTLESS_SPIRIT, RestlessSpiritRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FEAST_TABLE_ENTITY, FeastTableRenderer::new);
		// The Farmhouse Kitchen: food on the stove's hob, in the skillet's pan and on the cutting board.
		BlockEntityRendererRegistry.register(JugcraftAgriculture.KITCHEN_STOVE_ENTITY, KitchenStoveRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SKILLET_ENTITY, SkilletRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CUTTING_BOARD_ENTITY, CuttingBoardRenderer::new);
		// Feasts and food displays: what is set on a plate, a platter or a serving tray.
		BlockEntityRendererRegistry.register(JugcraftAgriculture.FOOD_DISPLAY_ENTITY, ShowcaseRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.CANDY_KETTLE_ENTITY, CandyKettleRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPINNING_WHEEL_ENTITY, SpinningWheelRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.HEARTH_OVEN_ENTITY, HearthOvenRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.SPIRIT_BOARD_ENTITY, SpiritBoardRenderer::new);
		BlockEntityRendererRegistry.register(JugcraftAgriculture.OFRENDA_ENTITY, OfrendaRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(SpookyBurstPayload.TYPE, (payload, context) -> SpookyBursts.receive(payload));
		ModelLayerRegistry.registerModelLayer(WispModel.LAYER, WispModel::createLayer);
		ModelLayerRegistry.registerModelLayer(CrowModel.LAYER, CrowModel::createLayer);
		ModelLayerRegistry.registerModelLayer(HayGolemModel.LAYER, HayGolemModel::createLayer);
		ModelLayerRegistry.registerModelLayer(TurkeyModel.LAYER, TurkeyModel::createLayer);
		ModelLayerRegistry.registerModelLayer(HorsemanModel.LAYER, HorsemanModel::createLayer);
		ModelLayerRegistry.registerModelLayer(WerewolfModel.LAYER, WerewolfModel::createLayer);
		ModelLayerRegistry.registerModelLayer(SquirrelModel.LAYER, SquirrelModel::createLayer);
		ModelLayerRegistry.registerModelLayer(PumpklingModel.LAYER, PumpklingModel::createLayer);
		EntityRendererRegistry.register(JugcraftAgriculture.WILL_O_WISP, WispRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.CROW, CrowRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.HAY_GOLEM, HayGolemRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.TURKEY, TurkeyRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.HEADLESS_HORSEMAN, HorsemanRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.HORSEMAN_RIDER, HorsemanRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.FLYING_PUMPKIN, context -> new ThrownItemRenderer<>(context, 1.5F, false));
		EntityRendererRegistry.register(JugcraftAgriculture.FLAMING_PUMPKIN, context -> new ThrownItemRenderer<>(context, 1.5F, true));
		EntityRendererRegistry.register(JugcraftAgriculture.BOWLING_PUMPKIN, BowlingPumpkinRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.DOOR_WREATH, DoorWreathRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.TOILET_PAPER_ROLL, ThrownItemRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.TOSS_RING, ThrownItemRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.ROTTEN_TOMATO, ThrownItemRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.FERRIS_WHEEL, FerrisWheelRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.PINATA, PinataRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.HOT_AIR_BALLOON, HotAirBalloonRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.PIBAL, PibalRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.HAUNTED_HAYRIDE, HauntedHayrideRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.THROW_MARKER, ThrowMarkerRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.SEAT, SeatRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(HarvestMoon.Payload.TYPE, (payload, context) -> HarvestMoon.clientActive = payload.active());
		ClientPlayNetworking.registerGlobalReceiver(BloodMoon.Payload.TYPE, (payload, context) -> BloodMoon.clientActive = payload.active());
		EntityRendererRegistry.register(JugcraftAgriculture.PUMPKIN_BARGE, PumpkinBoatRenderer::new);
		EntityRendererRegistry.register(JugcraftAgriculture.PUMPKIN_RACER, PumpkinBoatRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(OpenCarvingPayload.TYPE,
				(payload, context) -> Minecraft.getInstance().gui.setScreen(new CarvingScreen(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ProspectorScreen.clearHistory();
            PoweredToolPreview.clear();
			HarvestMoon.clientActive = false;
			BloodMoon.clientActive = false;
			client.execute(CarvingTextures::clear);
		});
		BlockEntityRenderers.register(JugcraftDrones.TERMINAL_ENTITY, context -> new DroneDepotRenderer());
		DroneSounds.register();
		DieselSounds.register();
		SoundOcclusion.register();
		BlockEntityRenderers.register(JugcraftDrones.SCREEN_ENTITY, ControlScreenRenderer::new);
		BlockEntityRenderers.register(JugcraftDrones.HOLO_ENTITY, context -> new HoloMapRenderer());
		BlockEntityRenderers.register(io.github.jimbozoomer.jugcraft.blueprint.JugcraftBlueprints.STAKE_ENTITY, context -> new SurveyStakeRenderer());
		io.github.jimbozoomer.jugcraft.client.blueprint.ClientBlueprints.register();
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.tower.JugcraftTower.SEAT, net.minecraft.client.renderer.entity.NoopRenderer::new);
		// The walled town: townsfolk, the shop and ATM screens.
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(TownsfolkModel.LAYER, TownsfolkModel::createLayer);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(TownsfolkModel.SKINNABLE_LAYER, TownsfolkModel::createSkinnableLayer);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.town.JugcraftTown.TOWNSFOLK, TownsfolkRenderer::new);
        DeepsteadDwarfRenderer.register();
        EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.town.JugcraftTown.GUARD_MECHA, TownGuardMechaRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(StyxModel.LAYER, StyxModel::createLayer);
		EntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.styx.JugcraftStyx.WIZARD, StyxRenderer::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.town.JugcraftTown.SHOP_MENU, ShopScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.town.JugcraftTown.ATM_MENU, AtmScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.grave.DeathLedger.TYPE, DeathLedgerScreen::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
                io.github.jimbozoomer.jugcraft.grave.Reaper.TYPE, ReaperRenderer::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.town.JugcraftTown.COMMISSION_MENU, CommissionScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.town.WinterMarket.MENU, WinterMarketScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.town.guests.GuestService.MENU, GuestScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.control.JugcraftControl.CONTROLLER_MENU, LogicControllerScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialGateParameters.TYPE, io.github.jimbozoomer.jugcraft.client.jimtafacts.GateParametersScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.CompactReactor.MENU, CompactReactorScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.MatterWorkshops.MENU, MatterWorkshopScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopTables.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.WorkshopTableScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialLathe.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialLatheScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialContainment.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialContainmentScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialNuclearCharge.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialNuclearChargeScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialFluidServices.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialFluidServiceScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialTransformers.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialTransformerScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.PersonalWorkshops.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.PersonalWorkshopScreen::new);
        io.github.jimbozoomer.jugcraft.client.jimtafacts.PersonalSafeRenderer.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopEngines.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.WorkshopEngineScreen::new);
        io.github.jimbozoomer.jugcraft.client.jimtafacts.WorkshopEngineRenderer.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopChute.MENU, io.github.jimbozoomer.jugcraft.client.jimtafacts.WorkshopChuteScreen::new);
        io.github.jimbozoomer.jugcraft.client.jimtafacts.IndustrialBoatRenderer.register();
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat.MENU, IndustrialHeatScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryHeatExchanger.MENU, FactoryHeatScreen::new);
        MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryPlanning.MENU, FactoryPlannerScreen::new);
		MenuScreens.register(io.github.jimbozoomer.jugcraft.jimtafacts.industry.CivilWorkshops.MENU, CivilWorkshopScreen::new);
		BlockEntityRenderers.register(io.github.jimbozoomer.jugcraft.control.JugcraftControl.MONITOR_ENTITY, ControlMonitorRenderer::new);
		io.github.jimbozoomer.jugcraft.drone.GuideBooks.openScreen = book -> GuideAtlas.show(null,book);
		DroneTerminalBlock.openScreen = pos -> Minecraft.getInstance().gui.setScreen(new DroneTerminalScreen(pos));
		io.github.jimbozoomer.jugcraft.tower.TowerCoreBlock.openScreen = pos -> Minecraft.getInstance().gui.setScreen(new TowerScreen(pos));
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.JugcraftNuclear.EQUIPMENT_ENTITY, NuclearRenderer::new);
		BlockEntityRendererRegistry.register(io.github.jimbozoomer.jugcraft.nuclear.JugcraftNuclear.COOLING_TOWER_ENTITY, CoolingTowerRenderer::new);
		io.github.jimbozoomer.jugcraft.nuclear.EquipmentPlacement.openConsole = pos -> Minecraft.getInstance().gui.setScreen(new ReactorConsoleScreen(pos));
		io.github.jimbozoomer.jugcraft.nuclear.EquipmentPlacement.openShutdownPanel = pos -> Minecraft.getInstance().gui.setScreen(new RemoteShutdownScreen(pos));
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
				io.github.jimbozoomer.jugcraft.nuclear.JugcraftNuclear.COOLING_PLUME, CoolingPlumeParticle.Provider::new);
	}
}
