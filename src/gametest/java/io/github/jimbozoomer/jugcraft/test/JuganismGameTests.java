package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import io.github.jimbozoomer.jugcraft.juganism.SorterEntity;
import io.github.jimbozoomer.jugcraft.juganism.SorterMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import io.github.jimbozoomer.jugcraft.juganism.FormulaMenu;
import io.github.jimbozoomer.jugcraft.juganism.FormulaEntity;
import io.github.jimbozoomer.jugcraft.juganism.CraftingFormula;
import io.github.jimbozoomer.jugcraft.juganism.EnergyCubeEntity;
import io.github.jimbozoomer.jugcraft.juganism.BinEntity;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.juganism.CombiningRecipe;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopRecipe;
import io.github.jimbozoomer.jugcraft.machine.MachineInput;
import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import io.github.jimbozoomer.jugcraft.juganism.TankEntity;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopMenu;
import io.github.jimbozoomer.jugcraft.juganism.SolarGeneratorEntity;
import io.github.jimbozoomer.jugcraft.juganism.SeparatorEntity;
import io.github.jimbozoomer.jugcraft.juganism.SeparatorMenu;
import io.github.jimbozoomer.jugcraft.juganism.GasProcessEntity;
import io.github.jimbozoomer.jugcraft.juganism.PumpEntity;
import io.github.jimbozoomer.jugcraft.juganism.PlenisherEntity;
import io.github.jimbozoomer.jugcraft.juganism.PlenisherMenu;
import io.github.jimbozoomer.jugcraft.juganism.LiquifierEntity;
import io.github.jimbozoomer.jugcraft.juganism.LiquifierMenu;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock;
import io.github.jimbozoomer.jugcraft.juganism.SlurryEntity;
import io.github.jimbozoomer.jugcraft.juganism.PersonalStorageEntity;
import io.github.jimbozoomer.jugcraft.juganism.EvaporationEntity;
import io.github.jimbozoomer.jugcraft.juganism.HeaterEntity;
import io.github.jimbozoomer.jugcraft.juganism.HeaterMenu;
import io.github.jimbozoomer.jugcraft.juganism.EvaporationValveEntity;
import io.github.jimbozoomer.jugcraft.juganism.DynamicTankEntity;
import io.github.jimbozoomer.jugcraft.juganism.InductionCellEntity;
import io.github.jimbozoomer.jugcraft.juganism.InductionPortEntity;
import io.github.jimbozoomer.jugcraft.juganism.SlurryMenu;
import io.github.jimbozoomer.jugcraft.juganism.GasProcessMenu;
import io.github.jimbozoomer.jugcraft.machine.JugcraftMachines;
import io.github.jimbozoomer.jugcraft.machine.MachineBlockEntity;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

public class JuganismGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(5, 2, 5);

    private static WorkshopEntity place(GameTestHelper h, BlockPos pos, Station station) {
        h.setBlock(pos, station.block);
        return (WorkshopEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    private static ItemStack item(String id, int count) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)), count);
        if (stack.isEmpty()) throw new AssertionError("Missing workshop item " + id);
        return stack;
    }

    // The supplied tree also lists these recipes. Keep Jugcraft's existing tables
    // and verify the winning recipes after all enabled data packs have loaded.
    @GameTest
    public void sharedMaterialRoutes(GameTestHelper h) {
        packAndUnpack(h, "steel_nugget", "steel_ingot");
        packAndUnpack(h, "steel_ingot", "steel_block");
        if (JugcraftConfig.isFeatureEnabled("fluorite")) packAndUnpack(h, "fluorite", "fluorite_block");
        heatMaterial(h, "iron_dust", new ItemStack(Items.IRON_INGOT), true);
        heatMaterial(h, "gold_dust", new ItemStack(Items.GOLD_INGOT), true);
        heatMaterial(h, "copper_dust", new ItemStack(Items.COPPER_INGOT), true);
        if (JugcraftConfig.isFeatureEnabled("tin")) {
            packAndUnpack(h, "bronze_nugget", "bronze_ingot");
            packAndUnpack(h, "bronze_ingot", "bronze_block");
            heatMaterial(h, "bronze_blend", item("bronze_ingot", 1), true);
        }
        for (String metal : List.of("lead", "tin", "uranium", "silver")) {
            if (!JugcraftConfig.isFeatureEnabled(metal)) continue;
            packAndUnpack(h, metal + "_nugget", metal + "_ingot");
            packAndUnpack(h, metal + "_ingot", metal + "_block");
            packAndUnpack(h, "raw_" + metal, "raw_" + metal + "_block");
            for (String input : List.of(metal + "_dust", "raw_" + metal, metal + "_ore", "deepslate_" + metal + "_ore"))
                heatMaterial(h, input, item(metal + "_ingot", 1), !metal.equals("uranium"));
        }
        h.succeed();
    }

    private static void packAndUnpack(GameTestHelper h, String unit, String block) {
        var level = h.getLevel();
        var recipes = level.recipeAccess();
        var grid = CraftingInput.of(3, 3, java.util.Collections.nCopies(9, item(unit, 1)));
        var packed = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow(
                () -> new AssertionError("Cannot pack " + unit)).value().assemble(grid);
        h.assertTrue(ItemStack.matches(packed, item(block, 1)), "Nine " + unit + " make one " + block);
        var single = CraftingInput.of(1, 1, List.of(packed));
        var unpacked = recipes.getRecipeFor(RecipeType.CRAFTING, single, level).orElseThrow(
                () -> new AssertionError("Cannot unpack " + block)).value().assemble(single);
        h.assertTrue(ItemStack.matches(unpacked, item(unit, 9)), "Recover nine " + unit + " from " + block);
    }

    private static void heatMaterial(GameTestHelper h, String source, ItemStack expected, boolean smeltable) {
        var level = h.getLevel();
        var input = new net.minecraft.world.item.crafting.SingleRecipeInput(item(source, 1));
        var blasted = level.recipeAccess().getRecipeFor(RecipeType.BLASTING, input, level).orElseThrow(
                () -> new AssertionError("Cannot blast " + source)).value().assemble(input);
        h.assertTrue(ItemStack.matches(blasted, expected), "Blast " + source + " into " + expected);
        if (smeltable) {
            var smelted = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).orElseThrow(
                    () -> new AssertionError("Cannot smelt " + source)).value().assemble(input);
            h.assertTrue(ItemStack.matches(smelted, expected), "Smelt " + source + " into " + expected);
        }
    }

    @GameTest
    public void wingsKeepWearAndEnchantments(GameTestHelper h) {
        var level = h.getLevel();
        var sheet = item("hdpe_sheet", 1);
        var alloy = item("atomic_alloy", 1);
        var donor = new ItemStack(Items.ELYTRA);
        donor.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Night flight"));
        donor.set(DataComponents.REPAIR_COST, 7);
        donor.setDamageValue(donor.getMaxDamage() / 2);
        var mending = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
        donor.enchant(mending, 1);
        var grid = CraftingInput.of(3, 3, List.of(alloy, sheet, alloy, sheet, donor, sheet, sheet, ItemStack.EMPTY, sheet));
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        var wings = recipe.assemble(grid);
        h.assertTrue(wings.is(item("hdpe_elytra", 1).getItem()) && wings.getMaxDamage() == 648 && wings.getDamageValue() == 324,
                "The reinforced pair keeps half its durability");
        h.assertTrue(wings.getHoverName().equals(donor.getHoverName()) && wings.get(DataComponents.REPAIR_COST) == 7
                && wings.getEnchantments().getLevel(mending) == 1, "Names, prior anvil use and Mending survive");
        h.assertTrue(LivingEntity.canGlideUsing(wings, EquipmentSlot.CHEST) && wings.isValidRepairItem(sheet)
                && !wings.isValidRepairItem(new ItemStack(Items.PHANTOM_MEMBRANE)), "Chest glider uses HDPE for repair");
        donor.setDamageValue(donor.getMaxDamage() - 1);
        var grounded = recipe.assemble(grid);
        h.assertTrue(grounded.nextDamageWillBreak() && !LivingEntity.canGlideUsing(grounded, EquipmentSlot.CHEST),
                "Upgrading grounded wings cannot repair them for free");
        h.succeed();
    }

    private static void reload(GameTestHelper h, WorkshopEntity unit) {
        var registries = h.getLevel().registryAccess();
        var saved = unit.saveWithoutMetadata(registries);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
    }

    @GameTest(structure = ROOM, maxTicks = 240)
    public void firstCircuitOnAdjacentPower(GameTestHelper h) {
        WorkshopEntity infuser = place(h, AT, Station.INFUSER);
        WorkshopEntity heat = place(h, AT.west(), Station.HEAT);
        heat.setItem(0, new ItemStack(Items.COAL));
        infuser.setItem(0, item("osmium_ingot", 1));
        infuser.setItem(2, new ItemStack(Items.REDSTONE, 2));
        h.runAfterDelay(40, () -> {
            h.assertTrue(infuser.progress() > 0, "Adjacent generator powers infusion: " + infuser.status());
            h.assertTrue(infuser.stored(Infusion.REDSTONE) == 20, "Two dust bank exactly 20 units");
            reload(h, heat);
            reload(h, infuser);
        });
        h.runAfterDelay(210, () -> {
            h.assertTrue(infuser.getItem(1).is(item("basic_circuit", 1).getItem()), "Existing basic circuit");
            h.assertTrue(infuser.getItem(0).isEmpty() && infuser.getItem(2).isEmpty() && infuser.stored(Infusion.REDSTONE) == 0,
                    "Inputs spent once");
            h.assertTrue(heat.energy().getAmount() + infuser.energy().getAmount() == 6_000, "16,000 generated, 10,000 paid");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 280)
    public void enrichmentWaitsForAllThreeAndOutputSpace(GameTestHelper h) {
        WorkshopEntity chamber = place(h, AT, Station.CHAMBER);
        chamber.energy().setAmount(10_000);
        chamber.setItem(0, item("raw_osmium", 2));
        h.runAfterDelay(6, () -> {
            h.assertTrue(chamber.status() == WorkshopEntity.Status.NEED_ITEM, "Wait for the third raw osmium");
            chamber.setItem(0, item("raw_osmium", 3));
            chamber.setItem(1, item("osmium_dust", 61));
        });
        h.runAfterDelay(12, () -> {
            h.assertTrue(chamber.status() == WorkshopEntity.Status.OUTPUT_FULL && chamber.energy().getAmount() == 10_000,
                    "Wait for four free spaces without spending");
            chamber.setItem(1, item("osmium_dust", 60));
        });
        h.runAfterDelay(225, () -> {
            h.assertTrue(chamber.getItem(0).isEmpty() && chamber.getItem(1).getCount() == 64, "Three raw yield four dust");
            h.assertTrue(chamber.energy().getAmount() == 0, "Exact power cost");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 260)
    public void powerReturnsThroughUniversalCable(GameTestHelper h) {
        WorkshopEntity heat = place(h, AT, Station.HEAT);
        WorkshopEntity consumer = place(h, AT.east(2), Station.CHAMBER);
        consumer.setItem(0, new ItemStack(Items.REDSTONE));
        consumer.energy().setAmount(500);
        heat.energy().setAmount(9_500);
        h.runAfterDelay(19, () -> {
            h.assertTrue(consumer.progress() == 10 && consumer.status() == WorkshopEntity.Status.NO_POWER,
                    "No cable, paid progress pauses at ten ticks");
            h.setBlock(AT.east(), Juganism.universalCable);
        });
        h.runAfterDelay(225, () -> {
            h.assertTrue(consumer.getItem(1).is(item("enriched_redstone", 1).getItem()), "Cable delivered power");
            h.assertTrue(heat.energy().getAmount() + consumer.energy().getAmount() == 0, "Energy conserved");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 270)
    public void compactElectronicsKeepTheAssemblerJobs(GameTestHelper h) {
        var level = h.getLevel();
        var table = level.getServer().getRecipeManager();
        var alloy = item("infused_alloy", 1);
        var circuit = item("basic_circuit", 1);
        var grid = CraftingInput.of(3, 2, List.of(alloy, new ItemStack(Items.CRAFTING_TABLE), alloy,
                circuit, item("steel_casing", 1), circuit));
        var assembly = table.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value().assemble(grid);
        h.assertTrue(assembly.is(item("jimta_assembly_table", 1).getItem()), "Workshop builds a compact electronics table");
        var swap = CraftingInput.of(2, 1, List.of(assembly, circuit));
        var integration = table.getRecipeFor(RecipeType.CRAFTING, swap, level).orElseThrow().value().assemble(swap);
        h.assertTrue(integration.is(item("jimta_integration_table", 1).getItem()), "Integration housing");
        var back = CraftingInput.of(1, 1, List.of(integration));
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, back, level).orElseThrow().value().assemble(back)
                .is(assembly.getItem()), "Removing the integration housing returns an Assembly Table");
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(1, 1, List.of(assembly)), level).isEmpty(),
                "Cannot restore the obsolete assembler");
        boolean batches = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("silicon") && io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("tin");
        for (var product : List.of(assembly, integration)) {
            var position = product == assembly ? AT : AT.east(2);
            var block = (io.github.jimbozoomer.jugcraft.machine.MachineBlock)net.minecraft.world.level.block.Block.byItem(product.getItem());
            h.assertTrue(block.kind() == MachineKind.CIRCUIT_ASSEMBLER, "Same processing backend");
            h.setBlock(position, block);
            if (batches) {
                var energy = (io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage)
                        EnergyStorage.SIDED.find(level, h.absolutePos(position), Direction.UP);
                energy.setAmount(20_000);
                var machine = h.getBlockEntity(position, MachineBlockEntity.class);
                machine.setItem(0, item("silicon", 1));
                machine.setItem(1, new ItemStack(Items.COPPER_INGOT));
                machine.setItem(2, item("tin_ingot", 1));
            }
        }
        if (!batches) {
            h.succeed();
            return;
        }
        h.runAfterDelay(224, () -> {
            for (var position : List.of(AT, AT.east(2))) {
                var machine = h.getBlockEntity(position, MachineBlockEntity.class);
                h.assertTrue(machine.getItem(3).is(circuit.getItem()) && machine.getItem(3).getCount() == 1,
                        "Either table runs the legacy raw batch");
            }
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void starterCraftsUseSuppliedLayouts(GameTestHelper h) {
        var i = new ItemStack(Items.IRON_INGOT);
        var c = new ItemStack(Items.COPPER_INGOT);
        var plank = new ItemStack(Items.OAK_PLANKS);
        var osmium = item("osmium_ingot", 1);
        var furnace = new ItemStack(Items.FURNACE);
        var r = new ItemStack(Items.REDSTONE);
        var table = h.getLevel().getServer().getRecipeManager();
        var heat = CraftingInput.of(3, 3, List.of(i,i,i,plank,osmium,plank,c,furnace,c));
        var infuser = CraftingInput.of(3, 3, List.of(i,furnace,i,r,osmium,r,i,furnace,i));
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, heat, h.getLevel()).orElseThrow()
                .value().assemble(heat).is(Station.HEAT.block.asItem()), "Heat Generator from stock parts");
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, infuser, h.getLevel()).orElseThrow()
                .value().assemble(infuser).is(Station.INFUSER.block.asItem()), "Infuser without a circuit");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 690)
    public void bothCircuitUpgradeRoutesReachTheSameUltimate(GameTestHelper h) {
        var infuser = place(h, AT, Station.INFUSER);
        var recipes = h.getLevel().getServer().getRecipeManager();
        var names = List.of("basic_circuit", "advanced_circuit", "elite_circuit", "ultimate_circuit");
        var alloys = List.of("infused_alloy", "reinforced_alloy", "atomic_alloy");
        var feeds = List.of(item("enriched_redstone", 1), item("enriched_diamond", 2),
                item("enriched_refined_obsidian", 3));
        for (int i = 0; i < 3; i++) {
            int tier = i;
            h.runAfterDelay(1 + i * 215, () -> {
                var input = tier == 0 ? item(names.get(0), 1) : infuser.removeItem(1, 1);
                h.assertTrue(input.is(item(names.get(tier), 1).getItem()), "Previous tier " + tier);
                var alloy = item(alloys.get(tier), 1);
                var grid = CraftingInput.of(3, 1, List.of(alloy, input, alloy));
                var crafted = recipes.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow()
                        .value().assemble(grid);
                h.assertTrue(crafted.is(item(names.get(tier + 1), 1).getItem()) && crafted.getCount() == 1,
                        "Alloys craft the next control circuit " + tier);
                infuser.setItem(0, input);
                infuser.setItem(2, feeds.get(tier));
                infuser.energy().setAmount(10_000);
            });
        }
        h.runAfterDelay(660, () -> {
            h.assertTrue(infuser.getItem(1).is(item("ultimate_circuit", 1).getItem())
                    && infuser.getItem(2).isEmpty(), "Final tier takes three enriched refined obsidian");
            h.assertTrue(infuser.stored(Infusion.REDSTONE) == 20 && infuser.stored(Infusion.DIAMOND) == 40
                    && infuser.stored(Infusion.OBSIDIAN) == 0, "Switching feed keeps each unspent balance");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 310)
    public void powerLossAndBlockedOutputPreservePaidFactoryWork(GameTestHelper h) {
        var unit = factory(h, Station.INFUSER, 4);
        h.runAfterDelay(15, () -> {
            unit.setItem(unit.inputSlot(8), new ItemStack(Items.COPPER_INGOT));
            unit.setItem(2, new ItemStack(Items.REDSTONE));
            unit.energy().setAmount(1000);
        });
        h.runAfterDelay(49, () -> {
            h.assertTrue(unit.progress(8) == 20 && unit.energy().getAmount() == 0, "Wakes and pauses at 20 ticks");
            reload(h, unit);
            unit.setItem(unit.outputSlot(8), new ItemStack(Items.DIRT));
            unit.energy().setAmount(9000);
        });
        h.runAfterDelay(78, () -> {
            h.assertTrue(unit.progress(8) == 20 && unit.energy().getAmount() == 9000, "Blocked output keeps paid work");
            unit.removeItem(unit.outputSlot(8), 1);
        });
        h.runAfterDelay(280, () -> {
            h.assertTrue(unit.getItem(unit.outputSlot(8)).is(item("infused_alloy", 1).getItem())
                    && unit.stored(Infusion.REDSTONE) == 0 && unit.energy().getAmount() == 0,
                    "Only the remaining cost was paid");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void redstoneMeterAndFeedStaySeparate(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var cell = place(h, AT, Station.INFUSER);
        var pos = cell.getBlockPos();
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        player.openMenu(cell);
        var menu = (WorkshopMenu)player.containerMenu;
        var dust = new ItemStack(Items.REDSTONE, 3);
        menu.setCarried(dust);
        int button = WorkshopMenu.ADD_POWER;
        h.assertTrue(menu.clickMenuButton(player, button) && cell.energy().getAmount() == 10_000
                && dust.getCount() == 2 && cell.stored(Infusion.REDSTONE) == 0, "Power goes to the JE meter only");
        cell.energy().setAmount(cell.energy().getCapacity() - 9_999);
        h.assertTrue(!menu.clickMenuButton(player, button) && dust.getCount() == 2, "Do not waste partial dust");
        cell.energy().setAmount(0);
        dust.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Saved sample"));
        h.assertTrue(!menu.clickMenuButton(player, button) && dust.getCount() == 2, "Personal item");
        menu.setCarried(new ItemStack(Items.REDSTONE_BLOCK));
        h.assertTrue(!menu.clickMenuButton(player, button) && cell.energy().getAmount() == 0, "Block too large");
        menu.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        var upgraded = factory(h, Station.INFUSER, 3);
        player.openMenu(upgraded);
        menu = (WorkshopMenu)player.containerMenu;
        menu.setCarried(new ItemStack(Items.REDSTONE_BLOCK));
        h.assertTrue(menu.clickMenuButton(player, button) && menu.getCarried().isEmpty()
                && upgraded.energy().getAmount() == 90_000, "Factory accepts the whole block");
        menu.setCarried(new ItemStack(Items.REDSTONE));
        player.snapTo(pos.getX() + 50, pos.getY(), pos.getZ(), 0, 0);
        h.assertTrue(!menu.clickMenuButton(player, button) && upgraded.energy().getAmount() == 90_000,
                "Stale click after moving away");
        player.closeContainer();
        h.succeed();
    }

    private static WorkshopEntity factory(GameTestHelper h, Station station, int tier) {
        h.setBlock(AT, station.tier(tier));
        return h.getBlockEntity(AT, WorkshopEntity.class);
    }

    @GameTest(structure = ROOM, maxTicks = 260)
    public void ultimateRunsNinePaidJobsAcrossReload(GameTestHelper h) {
        var unit = factory(h, Station.INFUSER, 4);
        unit.setItem(0, item("osmium_ingot", 9));
        unit.setItem(2, item("enriched_redstone", 3));
        unit.energy().setAmount(90_000);
        var viewer = TestPlayers.survivor(h);
        var pos = unit.getBlockPos();
        viewer.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        viewer.openMenu(unit);
        var menu = (WorkshopMenu)viewer.containerMenu;
        h.runAfterDelay(55, () -> {
            for (int i = 0; i < 9; i++) {
                h.assertTrue(unit.progress(i) > 0, "Paid work in lane " + i);
                h.assertTrue(menu.ticks(i) == 200 && menu.material(i) == Infusion.REDSTONE
                        && menu.required(i) == 20 && menu.progress(i) == unit.progress(i), "Infusion gauge " + i);
                h.assertTrue(unit.getItem(unit.inputSlot(i)).getCount() == 1, "One ingot in lane " + i);
            }
            viewer.closeContainer();
            reload(h, unit);
        });
        h.runAfterDelay(228, () -> {
            for (int i = 0; i < 9; i++) {
                var result = unit.getItem(unit.outputSlot(i));
                h.assertTrue(result.is(item("basic_circuit", 1).getItem()) && result.getCount() == 1, "Circuit in lane " + i);
                h.assertTrue(unit.getItem(unit.inputSlot(i)).isEmpty(), "Spent one input in lane " + i);
            }
            h.assertTrue(unit.stored(Infusion.REDSTONE) == 60 && unit.getItem(2).isEmpty(), "Spent exactly 180 of 240");
            h.assertTrue(unit.energy().getAmount() == 0, "Spent exactly 90,000 JE");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 250)
    public void autoSortPreservesThreeItemBatchesAndBlockedOutputs(GameTestHelper h) {
        var unit = factory(h, Station.CHAMBER, 1);
        unit.setItem(0, item("raw_osmium", 7));
        unit.setItem(unit.outputSlot(1), item("osmium_dust", 63));
        unit.energy().setAmount(23_000);
        h.runAfterDelay(222, () -> {
            h.assertTrue(unit.getItem(1).getCount() == 4 && unit.getItem(unit.outputSlot(2)).getCount() == 4,
                    "Two lanes make four dust each");
            h.assertTrue(unit.getItem(0).getCount() == 1 && unit.getItem(unit.outputSlot(1)).getCount() == 63,
                    "Leave the spare raw material and full output alone");
            h.assertTrue(unit.energy().getAmount() == 3_000, "No charge for blocked or partial batches");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 260)
    public void twoLanesCannotSpendTheSameRedstone(GameTestHelper h) {
        var unit = factory(h, Station.INFUSER, 1);
        // Start both lanes on the very first tick regardless of the sorting interval.
        unit.setItem(0, item("osmium_ingot", 1));
        unit.setItem(unit.inputSlot(1), item("osmium_ingot", 1));
        unit.setItem(2, new ItemStack(Items.REDSTONE, 2));
        unit.energy().setAmount(20_000);
        h.runAfterDelay(219, () -> {
            h.assertTrue(unit.getItem(1).getCount() == 1 && unit.energy().getAmount() == 10_000, "One paid job");
            h.assertTrue(unit.getItem(unit.inputSlot(1)).getCount() == 1 && unit.progress(1) == 0, "Other lane waits at zero");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 250)
    public void upgradeInPlaceKeepsWorkAndDoesNotScatterItems(GameTestHelper h) {
        var original = place(h, AT, Station.INFUSER);
        original.energy().setAmount(20_000);
        original.setItem(0, item("osmium_ingot", 1));
        original.setItem(1, item("basic_circuit", 63));
        original.setItem(2, new ItemStack(Items.REDSTONE, 64));
        var player = TestPlayers.survivor(h);
        var pos = original.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5), Direction.SOUTH, pos, false);
        h.runAfterDelay(60, () -> {
            long joules = original.energy().getAmount();
            int progress = original.progress();
            h.assertTrue(progress > 0, "Machine is partway through a circuit");
            var wrong = item("elite_tier_installer", 1);
            player.setItemInHand(hand, wrong);
            wrong.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
            h.assertTrue(!wrong.isEmpty() && h.getBlockEntity(AT, WorkshopEntity.class) == original, "No skipped tier");
            original.setItem(original.workshop.speedSlot(), item("juganism_speed_upgrade", 3));
            original.setItem(original.workshop.energySlot(), item("juganism_energy_upgrade", 5));
            for (int n = 1; n <= 4; n++) {
                ItemStack kit = new ItemStack(Juganism.INSTALLERS.get(n-1));
                player.setItemInHand(hand, kit);
                var use = kit.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
                var next = h.getBlockEntity(AT, WorkshopEntity.class);
                h.assertTrue(use.consumesAction() && kit.isEmpty() && next.workshop.tier == n, "Installed tier " + n + " once");
                h.assertTrue(next.progress() == progress && next.energy().getAmount() == joules, "Keep paid ticks and JE " + n);
                h.assertTrue(next.stored(Infusion.REDSTONE) == 20 && next.getItem(2).getCount() == 62
                        && next.getItem(1).getCount() == 63 && next.getItem(0).getCount() == 1, "Keep all slots " + n);
            }
            var upgraded = h.getBlockEntity(AT, WorkshopEntity.class);
            h.assertTrue(upgraded.removeItem(upgraded.workshop.speedSlot(), 8).getCount() == 3
                    && upgraded.removeItem(upgraded.workshop.energySlot(), 8).getCount() == 5
                    && upgraded.getItem(upgraded.inputSlot(1)).isEmpty(), "Upgrades stay clear of new lanes");
            h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(pos).inflate(1)).isEmpty(), "Did not also drop the inventory");
        });
        h.runAfterDelay(218, () -> {
            var done = h.getBlockEntity(AT, WorkshopEntity.class);
            h.assertTrue(done.getItem(1).getCount() == 64 && done.energy().getAmount() == 10_000, "Finish once at tier four");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void allFactoryGridsUseThePreviousTier(GameTestHelper h) {
        var table = h.getLevel().getServer().getRecipeManager();
        var alloys = List.of(new ItemStack(Items.REDSTONE), item("infused_alloy",1), item("reinforced_alloy",1), item("atomic_alloy",1));
        var metal = List.of(new ItemStack(Items.IRON_INGOT), item("osmium_ingot",1), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND));
        for (int i = 0; i < 4; i++) {
            var a = alloys.get(i);
            var c = item(Juganism.TIERS.get(i+1) + "_circuit", 1);
            var m = metal.get(i);
            for (var type : Station.values()) {
                if (type.fluidFuel()) continue;
                boolean kit = type == Station.HEAT;
                var center = kit ? new ItemStack(Items.OAK_PLANKS) : new ItemStack(type.tier(i));
                var grid = CraftingInput.of(3, 3, List.of(a,c,a,m,center,m,a,c,a));
                var expected = kit ? Juganism.INSTALLERS.get(i) : type.tier(i+1).asItem();
                var result = table.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().value().assemble(grid);
                h.assertTrue(result.is(expected) && result.getCount() == 1, "Expected " + expected + " got " + result);
            }
        }
        h.succeed();
    }

    private static EnergyCubeEntity cube(GameTestHelper h, int tier, Direction face) {
        h.setBlock(AT, Juganism.CUBES.get(tier - 1).defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, face));
        return h.getBlockEntity(AT, EnergyCubeEntity.class);
    }

    @GameTest(structure = ROOM)
    public void energyCubeRecipesKeepTwoTabletsAndPreviousCharge(GameTestHelper h) {
        var table = h.getLevel().recipeAccess();
        var alloys = List.of(new ItemStack(Items.REDSTONE), item("infused_alloy", 1),
                item("reinforced_alloy", 1), item("atomic_alloy", 1));
        var metal = List.of(new ItemStack(Items.IRON_INGOT), item("osmium_ingot", 1),
                new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND));
        var previous = item("steel_casing", 1);
        var g = new ItemStack(Items.GOLD_INGOT);
        var r = alloys.get(0);
        var b = alloys.get(1);
        var layout = CraftingInput.of(3, 3, List.of(r,g,r,b,g,b,r,g,r));
        var tablet = table.getRecipeFor(RecipeType.CRAFTING, layout, h.getLevel()).orElseThrow().value().assemble(layout);
        h.assertTrue(tablet.is(item("energy_tablet", 1).getItem()), "Supplied Energy Tablet recipe");
        Chargeable.setEnergy(tablet, 900_051);
        for (int i = 0; i < 4; i++) {
            var a = alloys.get(i);
            var m = metal.get(i);
            var grid = CraftingInput.of(3, 3, List.of(a,tablet,a,m,previous,m,a,tablet.copy(),a));
            var result = table.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().value().assemble(grid);
            h.assertTrue(result.is(Juganism.CUBES.get(i).asItem()) && result.getCount() == 1, "Cube tier " + (i + 1));
            h.assertTrue(Chargeable.energy(result) == 1_800_102L * (i + 1), "All charge survives tier " + (i + 1));
            h.assertTrue(Chargeable.energy(tablet) == 900_051, "Craft preview leaves ingredients alone");
            previous = result;
            if (i == 0) continue;
            var c = new ItemStack(Juganism.CABLES.get(i - 1));
            var ring = CraftingInput.of(3, 3, List.of(c,c,c,c,a,c,c,c,c));
            var batch = table.getRecipeFor(RecipeType.CRAFTING, ring, h.getLevel()).orElseThrow().value().assemble(ring);
            h.assertTrue(batch.is(Juganism.CABLES.get(i).asItem()) && batch.getCount() == 8, "Cable ring " + i);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void energySurvivesCubeMiningPlacementAndInstallers(GameTestHelper h) {
        var cell = cube(h, 1, Direction.UP);
        cell.energy().setAmount(3_499_997);
        var pos = cell.getBlockPos();
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var drops = net.minecraft.world.level.block.Block.getDrops(cell.getBlockState(), h.getLevel(), pos, cell,
                player, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && Chargeable.energy(drops.getFirst()) == 3_499_997, "Only one charged drop");
        h.setBlock(AT, Blocks.AIR);
        cell = cube(h, 1, Direction.UP);
        cell.applyComponentsFromItemStack(drops.getFirst());
        h.assertTrue(cell.energy().getAmount() == 3_499_997, "Placement restored energy");
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5), Direction.UP, pos, false);
        for (int n = 2; n <= 4; n++) {
            ItemStack kit = new ItemStack(Juganism.INSTALLERS.get(n-1));
            player.setItemInHand(hand, kit);
            kit.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
            var next = h.getBlockEntity(AT, EnergyCubeEntity.class);
            h.assertTrue(kit.isEmpty() && next.getBlockState().is(Juganism.CUBES.get(n-1)), "Single tier installed");
            h.assertTrue(next.energy().getAmount() == 3_499_997, "Charge retained " + n);
            h.assertTrue(EnergyStorage.SIDED.find(h.getLevel(), pos, Direction.UP).supportsExtraction(), "Preserve output");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void goldPortFeedsOneLineAndIgnoresWraparound(GameTestHelper h) {
        var cell = cube(h, 1, Direction.EAST);
        cell.energy().setAmount(40_003);
        var idle = place(h, AT.west(), Station.CHAMBER);
        for (BlockPos pos : List.of(AT.east(), AT.east().north(), AT.north()))
            h.setBlock(pos, Juganism.CABLES.getLast());
        var sink = place(h, AT.east(2), Station.INFUSER);
        var in = EnergyStorage.SIDED.find(h.getLevel(), cell.getBlockPos(), Direction.WEST);
        var out = EnergyStorage.SIDED.find(h.getLevel(), cell.getBlockPos(), Direction.EAST);
        h.assertTrue(in.supportsInsertion() && !in.supportsExtraction(), "Green port input");
        h.assertTrue(out.supportsExtraction() && !out.supportsInsertion(), "Gold port output");
        h.assertTrue(out.transferIdentity() == in.transferIdentity(), "One cell on both sides of a network");
        h.runAfterDelay(2, () -> {
            long received = sink.energy().getAmount();
            h.assertTrue(received > 0 && idle.energy().getAmount() == 0, "Only the gold output powers neighbors");
            h.assertTrue(cell.energy().getAmount() + received == 40_003, "No energy loop");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void compactAndExistingPowerTravelBothWays(GameTestHelper h) {
        // New generator -> legacy wire -> cube -> new wire -> pre-existing furnace.
        var heat = place(h, AT.west(2), Station.HEAT);
        heat.energy().setAmount(4000);
        var cell = cube(h, 1, Direction.EAST);
        h.setBlock(AT.west(), JugcraftMachines.COPPER_CABLE);
        h.setBlock(AT.east(), Juganism.universalCable);
        h.setBlock(AT.east(2), JugcraftMachines.MACHINES.get(MachineKind.ELECTRIC_FURNACE));
        var furnace = EnergyStorage.SIDED.find(h.getLevel(), h.absolutePos(AT.east(2)), Direction.WEST);
        // Existing coal generator -> new wire -> new chamber.
        var source = AT.north(3);
        h.setBlock(source, JugcraftMachines.MACHINES.get(MachineKind.COAL_GENERATOR));
        h.getBlockEntity(source, MachineBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
        h.setBlock(source.east(), Juganism.universalCable);
        var chamber = place(h, source.east(2), Station.CHAMBER);
        h.runAfterDelay(30, () -> {
            h.assertTrue(furnace != null && furnace.getAmount() > 0, "Older furnace receives cube output");
            h.assertTrue(furnace.getAmount() + cell.energy().getAmount() + heat.energy().getAmount() == 4000,
                    "Mixed cables conserve every JE");
            h.assertTrue(chamber.energy().getAmount() > 0, "Existing generator powers enrichment");
            h.succeed();
        });
    }

    private static void shell(GameTestHelper h, int width, int height, int depth) {
        for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) for (int z = 0; z < depth; z++) {
            int edges = (x == 0 || x == width - 1 ? 1 : 0) + (y == 0 || y == height - 1 ? 1 : 0)
                    + (z == 0 || z == depth - 1 ? 1 : 0);
            h.setBlock(AT.offset(x, y, z), edges == 0 ? Blocks.AIR : edges == 1 ? Juganism.structuralGlass : Juganism.dynamicTank);
        }
    }

    @GameTest(structure = ROOM)
    public void inductionPortsShareTransactionsRatesAndPhysicalCells(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("lithium")) { h.succeed(); return; }
        for (int x = 0; x < 4; x++) for (int z = 0; z < 4; z++) for (int y = 0; y < 3; y++) {
            int faces = (x == 0 || x == 3 ? 1 : 0) + (z == 0 || z == 3 ? 1 : 0) + (y == 1 ? 0 : 1);
            h.setBlock(AT.offset(x,y,z), faces == 0 ? Blocks.AIR : faces == 1
                    ? Juganism.structuralGlass : Juganism.inductionCasing);
        }
        var a = AT.offset(0,1,1);
        var b = AT.offset(0,1,2);
        var c = AT.offset(3,1,1);
        var d = AT.offset(3,1,2);
        for (var p : List.of(a,b,c,d)) h.setBlock(p, Juganism.inductionPort);
        var first = h.getBlockEntity(a, InductionPortEntity.class);
        var in = first.storage;
        var extra = h.getBlockEntity(b, InductionPortEntity.class).storage;
        var out = h.getBlockEntity(c, InductionPortEntity.class).storage;
        var other = h.getBlockEntity(d, InductionPortEntity.class).storage;
        h.setBlock(a.east(), Juganism.CELLS.getFirst());
        var cell = h.getBlockEntity(a.east(), InductionCellEntity.class);
        var stack = new ItemStack(Juganism.CELLS.getFirst());
        Chargeable.setEnergy(stack, 7_999_999_999L);
        cell.applyComponentsFromItemStack(stack);
        h.setBlock(c.west(), Juganism.CELLS.get(1));
        var second = h.getBlockEntity(c.west(), InductionCellEntity.class);
        h.assertTrue(in.getCapacity() == 0, "No provider");
        h.setBlock(b.east(), Juganism.PROVIDERS.getFirst());
        toggleInlet(h, c, Direction.EAST);
        toggleInlet(h, d, Direction.EAST);
        h.assertTrue(first.rate() == 256_000 && in.getCapacity() == 72_000_000_000L, "Add the two cell capacities");
        h.assertTrue(in.transferIdentity() == out.transferIdentity(), "Cables see one shared store");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(in.insert(100_000, tx) == 100_000 && out.insert(1, tx) == 0, "Input only");
            try (var sub = tx.openNested()) {
                h.assertTrue(extra.insert(Long.MAX_VALUE, sub) == 156_000, "Split across cells and ports");
                h.assertTrue(out.extract(Long.MAX_VALUE, sub) == 256_000, "Independent export budget");
            }
            h.assertTrue(second.stored() == 99_999 && out.getAmount() == 8_000_099_999L, "Nested rollback");
            h.assertTrue(extra.insert(200_000, tx) == 156_000 && in.extract(1, tx) == 0, "Import cap");
            h.assertTrue(out.extract(200_000, tx) == 200_000 && other.extract(70_000, tx) == 56_000, "Export cap");
            tx.commit();
        }
        h.setBlock(AT, Blocks.AIR);
        for (var port : List.of(in, extra, out, other)) h.assertTrue(port.getAmount() == 0, "Fail closed on damage");
        h.setBlock(AT, Juganism.inductionCasing);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(in.insert(1, tx) == 0 && out.extract(1, tx) == 0, "Repair cannot reset the rate");
        }
        h.assertTrue(in.getAmount() == 7_999_999_999L && cell.stored() == 7_999_744_000L, "Reformed balance");
        var drop = net.minecraft.world.level.block.Block.getDrops(cell.getBlockState(), h.getLevel(), cell.getBlockPos(),
                cell, TestPlayers.survivor(h), new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drop.size() == 1 && Chargeable.energy(drop.getFirst()) == cell.stored(), "64-bit charged drop");
        h.setBlock(a.east(), Blocks.AIR);
        h.assertTrue(in.getAmount() == 255_999, "Removed cell cannot be drained again through a port");
        h.setBlock(d.west(), Juganism.PROVIDERS.getLast());
        h.assertTrue(first.rate() == 131_328_000, "Providers add throughput");
        h.setBlock(c.east(), Juganism.CUBES.getFirst().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.EAST));
        h.runAfterDelay(6, () -> {
            var cube = h.getBlockEntity(c.east(), EnergyCubeEntity.class);
            long charge = cube.energy().getAmount();
            h.assertTrue(charge > 0 && charge + in.getAmount() == 255_999, "Real port output to an outside cube");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void inductionRecipesKeepChargeInCellsOnly(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("lithium")) { h.succeed(); return; }
        var tablet = item("energy_tablet", 1);
        var basic = new ItemStack(Juganism.CELLS.getFirst());
        var cube = new ItemStack(Juganism.CUBES.get(1));
        Chargeable.setEnergy(basic, 7_999_999_999L);
        Chargeable.setEnergy(tablet, 40);
        Chargeable.setEnergy(cube, 10_000_000);
        var grid = CraftingInput.of(3,3,List.of(tablet,basic,tablet,basic,cube,basic,tablet,basic,tablet));
        var table = h.getLevel().recipeAccess();
        var result = table.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().value().assemble(grid);
        h.assertTrue(result.is(Juganism.CELLS.get(1).asItem()) && Chargeable.energy(result) == 32_010_000_156L,
                "Cell upgrade combines four charged cells, four tablets and a cube once");
        var empty = ItemStack.EMPTY;
        var steel = item("steel_ingot", 1);
        var casing = CraftingInput.of(3,3,List.of(empty,steel,empty,steel,tablet,steel,empty,steel,empty));
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, casing, h.getLevel()).isEmpty(), "Reject charged tablet");
        Chargeable.setEnergy(tablet, 0);
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, casing, h.getLevel()).isPresent(), "Empty tablet works");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dynamicTankSharesOnlyOneCopyBetweenValves(GameTestHelper h) {
        shell(h, 3, 3, 3);
        var a = AT.offset(0, 1, 1);
        var b = AT.offset(2, 1, 1);
        h.setBlock(a, Juganism.dynamicValve);
        h.setBlock(b, Juganism.dynamicValve);
        var left = h.getBlockEntity(a, DynamicTankEntity.class);
        var right = h.getBlockEntity(b, DynamicTankEntity.class);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var gas = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        long capacity = 27 * 350_000L * mb;
        h.assertTrue(left.port.getCapacity() == capacity, "3 x 3 x 3 tank uses full outside volume");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(right.port.insert(water, capacity + 1, tx) == capacity, "Fill to the liquid limit");
            h.assertTrue(left.port.extract(water, 37, tx) == 37, "Other port sees provisional insertion");
        }
        h.assertTrue(left.port.getAmount() == 0 && right.port.getAmount() == 0, "Shared rollback");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(left.port.insert(water, 382 * mb + 9, tx) == 382 * mb + 9, "Charge once");
            h.assertTrue(right.port.insert(gas, mb, tx) == 0, "No mixing");
            tx.commit();
        }
        h.setBlock(AT, Blocks.AIR);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(right.port.extract(water, mb, tx) == 0 && left.port.getCapacity() == 0, "Open corner closes ports");
            tx.commit();
        }
        h.setBlock(AT, Juganism.structuralGlass);
        h.assertTrue(right.port.getCapacity() == 0, "Glass cannot form an edge");
        h.setBlock(AT, Juganism.dynamicTank);
        h.assertTrue(right.port.getAmount() == 382 * mb + 9, "Repair preserves the fluid");
        var player = TestPlayers.survivor(h);
        int charged = 0;
        for (var cell : List.of(left, right)) {
            var drop = net.minecraft.world.level.block.Block.getDrops(cell.getBlockState(), h.getLevel(), cell.getBlockPos(),
                    cell, player, new ItemStack(Items.DIAMOND_PICKAXE)).getFirst();
            if (drop.has(JugcraftFluids.STORED_FLUID)) {
                charged++;
                h.assertTrue(drop.getMaxStackSize() == 1, "Only the full valve is unstackable");
                h.assertTrue(drop.get(JugcraftFluids.STORED_FLUID).amount() == 382*mb+9, "Full contents on primary valve");
                var site = cell == left ? a : b;
                h.setBlock(site, Blocks.AIR);
                h.setBlock(site, Juganism.dynamicValve);
                h.getBlockEntity(site, DynamicTankEntity.class).applyComponentsFromItemStack(drop);
            }
        }
        h.assertTrue(new ItemStack(Juganism.dynamicValve).getMaxStackSize() >= 2, "Both freshly crafted valves fit");
        h.assertTrue(charged == 1 && h.getBlockEntity(a, DynamicTankEntity.class).port.getAmount() == 382*mb+9,
                "Only one valve carries the inventory");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dynamicTankResizesWithoutMultiplyingOrVoidingGas(GameTestHelper h) {
        shell(h, 4, 4, 3);
        var pos = AT.offset(1, 1, 0);
        h.setBlock(pos, Juganism.dynamicValve);
        var valve = h.getBlockEntity(pos, DynamicTankEntity.class);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        long full = 48 * 16_000_000L * mb;
        var gas = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(valve.port.insert(gas, full + 1, tx) == full, "Long chemical capacity");
            tx.commit();
        }
        var saved = valve.saveWithoutMetadata(h.getLevel().registryAccess());
        for (var p : BlockPos.betweenClosed(AT, AT.offset(3, 3, 2))) h.setBlock(p.immutable(), Blocks.AIR);
        shell(h, 3, 3, 3);
        h.setBlock(pos, Juganism.dynamicValve);
        var smaller = h.getBlockEntity(pos, DynamicTankEntity.class);
        smaller.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
        h.assertTrue(smaller.port.getAmount() == full && valve.port.getAmount() == 0, "Restored once with no truncation");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(smaller.port.insert(gas, mb, tx) == 0, "Cannot fill above new limit");
            h.assertTrue(smaller.port.extract(gas, full - 1, tx) == full - 1, "Excess remains drainable");
            tx.commit();
        }
        h.assertTrue(smaller.port.getAmount() == 1 && smaller.port.getCapacity() == 27 * 16_000_000L * mb, "New limit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void personalStorageKeepsItsOwnerAndHasOneDrop(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var visitor = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        for (var player : List.of(owner, visitor)) player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var level = h.getLevel();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        for (var block : List.of(Juganism.personalBarrel, Juganism.personalChest)) {
            var stack = new ItemStack(block);
            owner.setItemInHand(hand, stack);
            stack.use(level, owner, hand);
            var menu = (net.minecraft.world.inventory.ChestMenu)owner.containerMenu;
            int key = owner.getInventory().getSelectedSlot();
            h.assertTrue(menu.getRowCount() == 6 && menu.stillValid(owner), "Handheld six-row menu");
            h.assertTrue(!menu.getSlot(0).mayPlace(stack) && !menu.getSlot(0).mayPlace(new ItemStack(Blocks.SHULKER_BOX))
                    && menu.quickMoveStack(owner, 81 + key).isEmpty(), "Cannot pack container into itself");
            menu.clicked(0, key, net.minecraft.world.inventory.ContainerInput.SWAP, owner);
            h.assertTrue(owner.getItemInHand(hand) == stack && !menu.getSlot(0).hasItem(), "Reject hotbar swap");
            menu.getSlot(54).set(new ItemStack(Items.DIAMOND, 7));
            h.assertTrue(menu.quickMoveStack(owner, 54).getCount() == 7, "Shift-click into carried storage");
            menu.getSlot(53).set(new ItemStack(Items.IRON_INGOT, 19));
            owner.closeContainer();
            h.setBlock(AT, block);
            var cell = h.getBlockEntity(AT, PersonalStorageEntity.class);
            cell.applyComponentsFromItemStack(stack);
            block.setPlacedBy(level, pos, cell.getBlockState(), visitor, stack);
            owner.setItemInHand(hand, ItemStack.EMPTY);
            h.assertTrue(cell.getItem(0).getCount() == 7 && cell.getItem(53).getCount() == 19, "Both rows restored");
            var saved = cell.saveWithoutMetadata(level.registryAccess());
            cell.clearContent();
            cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            h.assertTrue(!cell.canOpen(visitor) && cell.canOpen(owner) && cell.getSlotsForFace(Direction.DOWN).length == 0,
                    "Owner lock and private slots survive reload and placement by someone else");
            owner.openMenu(cell);
            h.assertTrue(cell.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN),
                    "Opening storage should lift its lid");
            owner.closeContainer();
            var drops = net.minecraft.world.level.block.Block.getDrops(cell.getBlockState(), level, pos, cell, owner,
                    new ItemStack(Items.DIAMOND_PICKAXE));
            h.assertTrue(drops.size() == 1 && owner.getUUID().equals(drops.getFirst().get(Juganism.personalOwner)),
                    "One drop carries owner");
            h.setBlock(AT, Blocks.AIR);
            h.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(pos)).isEmpty(), "No extra loose contents");
            var parcel = drops.getFirst();
            visitor.setItemInHand(hand, parcel);
            h.assertTrue(parcel.use(level, visitor, hand) == net.minecraft.world.InteractionResult.FAIL,
                    "Visitor cannot unpack the drop");
            visitor.setItemInHand(hand, ItemStack.EMPTY);
            owner.setItemInHand(hand, parcel);
            parcel.use(level, owner, hand);
            h.assertTrue(owner.containerMenu.getSlot(0).getItem().getCount() == 7
                    && owner.containerMenu.getSlot(53).getItem().getCount() == 19, "Mined items returned exactly once");
            owner.setItemInHand(hand, ItemStack.EMPTY);
            h.assertTrue(!owner.containerMenu.stillValid(owner), "Losing the held item must close its menu");
            owner.closeContainer();
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void viewersShareOneOutputAndOneSortingMode(GameTestHelper h) {
        var unit = factory(h, Station.INFUSER, 1);
        var first = TestPlayers.survivor(h);
        var second = TestPlayers.survivor(h);
        var pos = unit.getBlockPos();
        for (var player : List.of(first, second)) {
            player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5, 0, 0);
            player.openMenu(unit);
        }
        var left = (WorkshopMenu) first.containerMenu;
        var right = (WorkshopMenu) second.containerMenu;
        h.assertTrue(left.clickMenuButton(first, 0) && !right.autoSort(), "Both menus read one sort setting");
        unit.setItem(1, item("basic_circuit", 3));
        h.assertTrue(left.quickMoveStack(first, 1).getCount() == 3 && right.quickMoveStack(second, 1).isEmpty(),
                "Only one viewer takes the stack");
        var circuit = item("basic_circuit", 1).getItem();
        h.assertTrue(first.getInventory().countItem(circuit) == 3 && second.getInventory().countItem(circuit) == 0
                && unit.getItem(1).isEmpty(), "Exactly three circuits leave the machine");
        first.closeContainer();
        second.closeContainer();
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void chargepadChargesAStandingSurvivorFromTheJEGrid(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        h.setBlock(AT, Juganism.chargepad);
        var pos = h.absolutePos(AT);
        var pad = h.getBlockEntity(AT, io.github.jimbozoomer.jugcraft.juganism.ChargepadBlock.Pad.class);
        var port = EnergyStorage.SIDED.find(h.getLevel(), pos, Direction.DOWN);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.insert(2_000_000, tx) == 1_024_000, "Chargepad transfer limit");
            tx.commit();
        }
        var main = item("energy_tablet", 1);
        var other = item("energy_tablet", 1);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, main);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, other);
        player.snapTo(pos.getX()+.5, pos.getY()+.0625, pos.getZ()+.5, 0, 0);
        player.setOnGround(true);
        h.runAfterDelay(6, () -> {
            h.assertTrue(Chargeable.energy(main) == 1_000_000 && Chargeable.energy(other) == 24_000
                    && pad.energy().getAmount() == 0, "Selected hand first and no free JE, found " + Chargeable.energy(main) + ", "
                    + Chargeable.energy(other) + ", " + pad.energy().getAmount() + " at " + player.position() + " target " + pos);
            pad.energy().setAmount(1_000_000);
        });
        h.runAfterDelay(13, () -> {
            h.assertTrue(Chargeable.energy(other) == 1_000_000 && pad.energy().getAmount() == 24_000,
                    "Standing still charges offhand when power returns");
            var saved = pad.saveWithoutMetadata(h.getLevel().registryAccess());
            pad.energy().setAmount(0);
            pad.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            h.assertTrue(pad.energy().getAmount() == 24_000, "Spare charge survives reload");
        });
        h.runAfterDelay(29, () -> {
            h.assertTrue(!pad.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
                    && pad.energy().getAmount() == 24_000, "Full inventory stops the charging light and power use");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void tabletTransfersOnlyWhatFits(GameTestHelper h) {
        var source = place(h, AT, Station.HEAT);
        source.energy().setAmount(130_000);
        var player = TestPlayers.survivor(h);
        var pos = source.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5), Direction.SOUTH, pos, false);
        var tablet = item("energy_tablet", 1);
        player.setItemInHand(hand, tablet);
        Chargeable.setEnergy(tablet, 999_990);
        tablet.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
        h.assertTrue(source.energy().getAmount() == 129_990 && Chargeable.energy(tablet) == 1_000_000, "Ten JE top-up");
        var sink = place(h, AT, Station.INFUSER);
        tablet.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
        h.assertTrue(sink.energy().getAmount() == 20_000 && Chargeable.energy(tablet) == 980_000, "Infuser fills once");
        var gas = processor(h, AT, false);
        tablet.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
        h.assertTrue(gas.energy().getAmount() == 80_000 && Chargeable.energy(tablet) == 900_000, "Fill gas infuser");
        var rotary = processor(h, AT, true);
        tablet.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
        h.assertTrue(rotary.energy().getAmount() == 20_000 && Chargeable.energy(tablet) == 880_000, "Fill rotary");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 450)
    public void cropsPowerTheWorkshop(GameTestHelper h) {
        var crusher = place(h, AT, Station.CRUSHER);
        crusher.energy().setAmount(10_000);
        crusher.setItem(0, new ItemStack(Items.WHEAT));
        var bio = place(h, AT.east(3), Station.BIO);
        h.runAfterDelay(209, () -> {
            var result = crusher.removeItem(1, 2);
            h.assertTrue(result.is(item("bio_fuel", 1).getItem()) && result.getCount() == 2, "Wheat yields two Bio Fuel");
            bio.setItem(0, result);
        });
        h.runAfterDelay(269, () -> {
            h.assertTrue(bio.energy().getAmount() > 0 && bio.getItem(0).getCount() == 1, "One fuel started");
            reload(h, bio);
            bio.removeItem(0, 1);
        });
        h.runAfterDelay(420, () -> {
            h.assertTrue(bio.energy().getAmount() == 70_000, "One Bio Fuel pays exactly 200 ticks, even over reload");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 75)
    public void ethylenePaysAcrossReloadAndFullBuffers(GameTestHelper h) {
        var burner = place(h, AT, Station.GAS);
        var large = place(h, AT.east(3), Station.GAS);
        var hydrogen = place(h, AT.south(3), Station.GAS);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var ethylene = FluidVariant.of(PetroFluids.ETHYLENE.fluid());
        var gas = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        burner.energy().setAmount(159_999);
        try (var tx = Transaction.openOuter()) {
            var a = FluidStorage.SIDED.find(h.getLevel(), burner.getBlockPos(), Direction.WEST);
            var b = FluidStorage.SIDED.find(h.getLevel(), large.getBlockPos(), Direction.WEST);
            var c = FluidStorage.SIDED.find(h.getLevel(), hydrogen.getBlockPos(), Direction.WEST);
            h.assertTrue(a.insert(ethylene, mb, tx) == mb && b.insert(ethylene, 16_000 * mb, tx) == 16_000 * mb
                    && c.insert(gas, 2 * mb, tx) == 2 * mb, "Accept the supplied gases");
            tx.commit();
        }
        h.runAfterDelay(6, () -> {
            h.assertTrue(large.energy().getAmount() == 160_000, "A full tank can supply the entire generator buffer");
            h.assertTrue(hydrogen.energy().getAmount() == SeparatorEntity.POWER, "Water splitting cannot earn net JE");
            h.assertTrue(burner.energy().getAmount() == 160_000, "One JE of room");
            reload(h, burner);
            burner.energy().setAmount(0);
        });
        h.runAfterDelay(15, () -> {
            h.assertTrue(burner.energy().getAmount() > 0 && burner.energy().getAmount() < 10_000,
                    "Last mB runs at a single burn tick per tick");
            reload(h, burner);
        });
        h.runAfterDelay(52, () -> {
            h.assertTrue(burner.energy().getAmount() == 40 * 705 - 1, "All remaining JE survive both saves");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 45)
    public void liquidAndGasFuelsRespectThePreviousYields(GameTestHelper h) {
        var gas = place(h, AT, Station.GAS);
        var bio = place(h, AT.east(3), Station.BIO);
        var pipe = FluidStorage.SIDED.find(h.getLevel(), gas.getBlockPos(), Direction.WEST);
        var inlet = FluidStorage.SIDED.find(h.getLevel(), bio.getBlockPos(), Direction.EAST);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var methane = FluidVariant.of(PetroFluids.METHANE.fluid());
        var ethanol = FluidVariant.of(PetroFluids.BIOETHANOL.source());
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(pipe.insert(ethanol, mb, tx) == 0 && inlet.insert(methane, mb, tx) == 0, "Reject mismatched fuel");
            h.assertTrue(pipe.insert(methane, mb, tx) == mb, "Can simulate methane");
        }
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(pipe.insert(methane, 9*mb, tx) == 9*mb, "Methane pipe");
            h.assertTrue(inlet.insert(ethanol, 11*mb, tx) == 11*mb, "Bioethanol pipe");
            tx.commit();
        }
        h.runAfterDelay(5, () -> {
            reload(h, gas);
            reload(h, bio);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(gas.energy().getAmount() == 9*448, "Keep partial mB JE across reload");
            h.assertTrue(bio.energy().getAmount() == 11*192, "Retain bioethanol conversion");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void tankReturnWaitsAndLeavesExcessInTheContainer(GameTestHelper h) {
        var bio = place(h, AT, Station.BIO);
        var tank = new ItemStack(JugcraftFluids.INSULATED_FLUID_TANK);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(FluidVariant.of(PetroFluids.CLEAN_BIOGAS.fluid()), 20_000*mb));
        bio.setItem(0, tank);
        bio.setItem(1, new ItemStack(Items.STONE));
        h.runAfterDelay(5, () -> {
            h.assertTrue(bio.energy().getAmount() == 0 && !bio.getItem(0).isEmpty(), "Blocked tank stays intact");
            bio.removeItem(1, 1);
        });
        h.runAfterDelay(10, () -> {
            var excess = bio.getItem(1).get(JugcraftFluids.STORED_FLUID);
            h.assertTrue(bio.getItem(0).isEmpty() && excess != null && excess.amount() == 4_000*mb,
                    "Only 16 buckets moved into the tank");
            h.assertTrue(bio.energy().getAmount() > 0, "Clean biogas powers Bio Generator");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void arrayRequiresClearanceAndBreaksFromEitherWing(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+3.5, 180, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(pos.getX()+.5, pos.getY(), pos.getZ()+.5), Direction.UP, pos.below(), false);
        var stack = new ItemStack(Juganism.advancedSolar);
        player.setItemInHand(hand, stack);
        var wing = AT.above(2).west().north();
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(wing, Blocks.BRICKS);
        var use = new net.minecraft.world.item.context.UseOnContext(player, hand, hit);
        stack.useOn(use);
        h.assertTrue(!stack.isEmpty() && h.getBlockState(wing).is(Blocks.BRICKS) && !h.getBlockState(AT).is(Juganism.advancedSolar),
                "Blocked placement preserves the item and the build");
        h.setBlock(wing, Blocks.AIR);
        stack.useOn(use);
        h.assertTrue(stack.isEmpty() && h.getBlockState(wing).is(Juganism.advancedSolar), "Placed array with one item");
        var panel = h.getBlockEntity(AT, io.github.jimbozoomer.jugcraft.juganism.SolarGeneratorEntity.class);
        h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(wing)) == null, "Only the base ticks");
        h.setTime(6000);
        h.runAfterDelay(25, () -> {
            h.assertTrue(panel.energy().getAmount() > 0, "Open panels collect sunlight");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                h.setBlock(AT.offset(x,3,z), Blocks.STONE);
        });
        final long[] shaded = new long[1];
        h.runAfterDelay(48, () -> shaded[0] = panel.energy().getAmount());
        h.runAfterDelay(56, () -> {
            h.assertTrue(panel.energy().getAmount() == shaded[0], "A roof stops generation");
            h.destroyBlock(wing);
            h.assertTrue(!h.getBlockState(AT).is(Juganism.advancedSolar), "Removing the wing removes the base");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                h.assertTrue(!h.getBlockState(AT.offset(x,2,z)).is(Juganism.advancedSolar), "No floating wing");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void solarCellsPowerAProcessorWithoutFuel(GameTestHelper h) {
        h.setTime(6000);
        var furnace = place(h, AT, Station.SMELTER);
        h.setBlock(AT.above(), Juganism.solar);
        h.runAfterDelay(9, () -> {
            h.assertTrue(furnace.energy().getAmount() > 0, "Basic solar supplies the machine below");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void osmiumLivesInOverworldRockAndDropsTheStarterMaterial(GameTestHelper h) {
        var world = h.getLevel();
        var features = world.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        var biomes = world.registryAccess().lookupOrThrow(Registries.BIOME);
        // A flat GameTest world can have a different Overworld biome set than a normal save.
        // Chromite uses the same machines switch and Overworld selector. Check the actual registry, including exclusions.
        var chromite = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, Jugcraft.id("ore_chromite"))).value();
        h.assertTrue(biomes.listElements().anyMatch(b -> b.value().getGenerationSettings().hasFeature(chromite)),
                "Expected an Overworld ore biome");
        var nether = biomes.getOrThrow(Biomes.NETHER_WASTES).value().getGenerationSettings();
        var start = h.absolutePos(AT.above(2));
        var rocks = BlockPos.betweenClosed(start.offset(-3,-3,-3), start.offset(3,3,3));
        for (String band : List.of("upper", "middle", "small")) {
            var key = ResourceKey.create(Registries.PLACED_FEATURE, Jugcraft.id("ore_osmium_" + band));
            var vein = features.getOrThrow(key).value();
            h.assertTrue(!nether.hasFeature(vein) && biomes.listElements().allMatch(b -> {
                var settings = b.value().getGenerationSettings();
                return settings.hasFeature(chromite) == settings.hasFeature(vein);
            }), "Overworld placement " + band);
            for (boolean deep : new boolean[]{false, true}) {
                var stone = deep ? Blocks.DEEPSLATE : Blocks.STONE;
                for (BlockPos pos : rocks) world.setBlock(pos, stone.defaultBlockState(), 2);
                var random = RandomSource.create(1492L);
                boolean generated = false;
                for (int n = 0; n < 8 && !generated; n++)
                    generated = vein.feature().value().place(world, world.getChunkSource().getGenerator(), random, start);
                h.assertTrue(generated, "Native vein placed in " + stone);
                var expected = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(deep ? "deepslate_osmium_ore" : "osmium_ore"));
                boolean found = false;
                for (BlockPos pos : rocks) {
                    var state = world.getBlockState(pos);
                    if (!state.is(expected)) continue;
                    found = true;
                    var drops = net.minecraft.world.level.block.Block.getDrops(state, world, pos, null,
                            null, new ItemStack(Items.IRON_PICKAXE));
                    h.assertTrue(drops.size() == 1 && drops.getFirst().is(item("raw_osmium", 1).getItem()), "Raw osmium drop");
                    break;
                }
                h.assertTrue(found, "Native replacement uses " + expected);
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 270)
    public void hoppersSupplyBothInputsAndCollectOnlyFinishedCircuits(GameTestHelper h) {
        var shop = place(h, AT, Station.INFUSER);
        shop.energy().setAmount(20_000);
        var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING_HOPPER;
        h.setBlock(AT.above(), Blocks.HOPPER.defaultBlockState().setValue(facing, Direction.DOWN));
        h.setBlock(AT.east(), Blocks.HOPPER.defaultBlockState().setValue(facing, Direction.WEST));
        h.setBlock(AT.below(), Blocks.HOPPER);
        var top = h.getBlockEntity(AT.above(), net.minecraft.world.level.block.entity.HopperBlockEntity.class);
        var side = h.getBlockEntity(AT.east(), net.minecraft.world.level.block.entity.HopperBlockEntity.class);
        var bottom = h.getBlockEntity(AT.below(), net.minecraft.world.level.block.entity.HopperBlockEntity.class);
        top.setItem(0, item("osmium_ingot", 1));
        side.setItem(0, new ItemStack(Items.REDSTONE, 2));
        h.runAfterDelay(246, () -> {
            h.assertTrue(bottom.getItem(0).is(item("basic_circuit", 1).getItem()) && bottom.getItem(0).getCount() == 1,
                    "A single finished circuit can leave through the bottom");
            h.assertTrue(shop.energy().getAmount() == 10_000 && top.isEmpty() && side.isEmpty(), "Exactly one paid batch");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void upgradesCraftFromCoreDustAndUseOnlyTheirOwnSlots(GameTestHelper h) {
        var unit = place(h, AT, Station.INFUSER);
        var player = TestPlayers.survivor(h);
        var pos = unit.getBlockPos();
        player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        player.openMenu(unit);
        var menu = (WorkshopMenu) player.containerMenu;
        var table = h.getLevel().getServer().getRecipeManager();
        var glass = new ItemStack(Items.GLASS);
        var alloy = item("infused_alloy", 1);
        var air = ItemStack.EMPTY;
        for (boolean speed : List.of(true, false)) {
            var dust = item(speed ? "osmium_dust" : "gold_dust", 1);
            var grid = CraftingInput.of(3, 3, List.of(air,glass,air,alloy,dust,alloy,air,glass,air));
            var module = table.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().value().assemble(grid);
            int dest = speed ? unit.workshop.speedSlot() : unit.workshop.energySlot();
            h.assertTrue(module.is(item(speed ? "juganism_speed_upgrade" : "juganism_energy_upgrade", 1).getItem())
                    && module.getMaxStackSize() == 8, "Supplied upgrade recipe and limit");
            h.assertTrue(!unit.canPlaceItemThroughFace(dest, module, null)
                    && !unit.canTakeItemThroughFace(dest, module, Direction.DOWN), "Hoppers cannot change upgrades");
            int start = unit.getContainerSize();
            menu.getSlot(start).set(module.copyWithCount(8));
            menu.quickMoveStack(player, start);
            menu.getSlot(start).set(module.copy());
            h.assertTrue(unit.getItem(dest).getCount() == 8 && menu.quickMoveStack(player, start).isEmpty()
                    && menu.getSlot(start).getItem().getCount() == 1, "Shift-click respects the eight-upgrade limit");
        }
        h.assertTrue(menu.usage() == 500 && menu.capacity() == 200_000, "Full upgrade stats reach both viewers");
        player.closeContainer();
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 70)
    public void factoryUpgradesShareRatesAndConserveSurplusOnRemoval(GameTestHelper h) {
        var unit = factory(h, Station.CRUSHER, 1);
        unit.setItem(unit.workshop.speedSlot(), item("juganism_speed_upgrade", 8));
        unit.setItem(unit.workshop.energySlot(), item("juganism_energy_upgrade", 8));
        unit.energy().setAmount(600_000);
        unit.setItem(0, item("osmium_ingot", 1));
        unit.setItem(unit.inputSlot(1), new ItemStack(Items.GOLD_INGOT));
        unit.setItem(unit.inputSlot(2), new ItemStack(Items.OBSIDIAN));
        h.runAfterDelay(9, () -> {
            h.assertTrue(unit.progress() > 0 && unit.getItem(1).isEmpty(), "A real twenty-tick job");
            reload(h, unit);
        });
        h.runAfterDelay(24, () -> {
            h.assertTrue(unit.getItem(1).is(item("osmium_dust", 1).getItem())
                    && unit.getItem(unit.outputSlot(1)).is(item("gold_dust", 1).getItem())
                    && unit.getItem(unit.outputSlot(2)).getCount() == 4, "All three lanes complete");
            h.assertTrue(unit.energy().getAmount() == 570_000, "Three lanes at 500 JE/t for twenty ticks");
            unit.removeItem(unit.workshop.energySlot(), 8);
            reload(h, unit);
            h.assertTrue(unit.energy().getAmount() == 570_000 && unit.energy().getCapacity() == 570_000,
                    "Saved surplus remains spendable with no room to insert more JE");
            unit.setItem(0, item("osmium_ingot", 1));
        });
        h.runAfterDelay(49, () -> {
            h.assertTrue(unit.energy().getAmount() == 470_000 && unit.getItem(1).getCount() == 2,
                    "Speed alone consumes 5,000 JE/t, once per working lane");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void acceleratedJobKeepsOnlyItsPaidWork(GameTestHelper h) {
        var unit = place(h, AT, Station.INFUSER);
        unit.setItem(unit.workshop.energySlot(), item("juganism_energy_upgrade", 8));
        unit.energy().setAmount(100);
        unit.setItem(0, item("osmium_ingot", 1));
        unit.setItem(2, new ItemStack(Items.REDSTONE, 2));
        h.runAfterDelay(30, () -> {
            h.assertTrue(unit.progress() == 20 && unit.energy().getAmount() == 0, "Energy alone costs five JE/t");
            unit.setItem(unit.workshop.speedSlot(), item("juganism_speed_upgrade", 8));
            reload(h, unit);
            unit.energy().setAmount(8_999);
        });
        h.runAfterDelay(55, () -> {
            h.assertTrue(unit.progress() == 190 && unit.energy().getAmount() == 499
                    && unit.getItem(1).isEmpty(), "Changing speed preserves percentage, no free completion");
            unit.energy().setAmount(500);
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(unit.getItem(1).getCount() == 1 && unit.energy().getAmount() == 0
                    && unit.stored(Infusion.REDSTONE) == 0, "The last payment produces one circuit");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void liquidAndChemicalTanksKeepTheirContentsAcrossUpgrades(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        for (boolean gas : List.of(false, true)) {
            var tiers = gas ? Juganism.CHEMICAL_TANKS : Juganism.FLUID_TANKS;
            var resource = gas ? oxygen : water;
            long initial = (gas ? 64_000 : 32_000) * mb;
            var a = new ItemStack(Items.REDSTONE);
            var metal = gas ? item("osmium_ingot", 1) : new ItemStack(Items.IRON_INGOT);
            var basic = CraftingInput.of(3, 3, List.of(a,metal,a,metal,ItemStack.EMPTY,metal,a,metal,a));
            var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, basic, level).orElseThrow();
            h.assertTrue(recipe.value().assemble(basic).is(tiers.getFirst().asItem()), "Correct starter tank");
            h.setBlock(AT, tiers.getFirst());
            var port = FluidStorage.SIDED.find(level, pos, Direction.UP);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(port.insert(gas ? water : oxygen, initial, tx) == 0, "Reject wrong family");
                h.assertTrue(port.insert(resource, initial + mb, tx) == initial, "Stop at capacity");
                tx.commit();
            }
            var tank = h.getBlockEntity(AT, TankEntity.class);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(port.extract(resource, initial, tx) == initial, "Simulated empty");
            }
            h.assertTrue(tank.storage.amount == initial && tank.getBlockState().getAnalogOutputSignal(level, pos, Direction.DOWN) == 15,
                    "Rollback restores contents and comparator");
            var drops = net.minecraft.world.level.block.Block.getDrops(tank.getBlockState(), level, pos, tank, player,
                    new ItemStack(Items.DIAMOND_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.getFirst().get(JugcraftFluids.STORED_FLUID).amount() == initial, "Packed tank");
            var b = item("infused_alloy", 1);
            var grid = CraftingInput.of(3, 3, List.of(b,metal,b,metal,drops.getFirst(),metal,b,metal,b));
            var result = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                    .orElseThrow().value().assemble(grid);
            h.assertTrue(result.is(tiers.get(1).asItem()), "Advanced tank recipe");
            h.setBlock(AT, tiers.get(1));
            h.getBlockEntity(AT, TankEntity.class).applyComponentsFromItemStack(result);
            for (int i = 2; i < 4; i++) {
                var kit = new ItemStack(Juganism.INSTALLERS.get(i));
                player.setItemInHand(hand, kit);
                kit.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
                tank = h.getBlockEntity(AT, TankEntity.class);
                h.assertTrue(kit.isEmpty() && tank.getBlockState().is(tiers.get(i)), "Changed tank tier " + i);
                h.assertTrue(tank.storage.amount == initial && tank.storage.variant.equals(resource), "Paid contents survive tier " + i);
            }
            long max = mb * (gas ? 8_192_000 : 256_000);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(tank.storage.insert(resource, max, tx) == max - initial, "Ultimate capacity");
                tx.commit();
            }
            var saved = tank.saveWithoutMetadata(level.registryAccess());
            tank.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            h.assertTrue(tank.storage.amount == max && tank.storage.variant.equals(resource), "Ultimate reload");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 65)
    public void automaticTankOutputWaitsForSpaceAndRedstone(GameTestHelper h) {
        var level = h.getLevel();
        var state = Juganism.FLUID_TANKS.getFirst().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true);
        h.setBlock(AT, state);
        h.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
        h.setBlock(AT.below(), Juganism.FLUID_TANKS.getFirst());
        var upper = h.getBlockEntity(AT, TankEntity.class);
        var lower = h.getBlockEntity(AT.below(), TankEntity.class);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        try (var tx = Transaction.openOuter()) {
            upper.storage.insert(water, 3000 * mb, tx);
            lower.storage.insert(water, 31500 * mb, tx);
            tx.commit();
        }
        h.runAfterDelay(12, () -> {
            h.assertTrue(upper.storage.amount == 3000 * mb, "Redstone locks output");
            h.setBlock(AT.east(), Blocks.AIR);
        });
        h.runAfterDelay(26, () -> {
            h.assertTrue(upper.storage.amount == 2500 * mb && lower.storage.amount == 32000 * mb, "Only available space");
            try (var tx = Transaction.openOuter()) {
                lower.storage.extract(water, 5000 * mb, tx);
                tx.commit();
            }
        });
        h.runAfterDelay(48, () -> {
            h.assertTrue(upper.storage.amount == 0 && lower.storage.amount == 29500 * mb, "Finish without overflow");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void binKeepsComponentsAndCountAcrossEveryUpgrade(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        var sample = item("osmium_ingot", 1);
        sample.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Moon stock"));
        var key = ItemVariant.of(sample);
        h.setBlock(AT, Juganism.BINS.getFirst());
        var port = ItemStorage.SIDED.find(level, pos, Direction.UP);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.insert(ItemVariant.of(Items.SHULKER_BOX), 1, tx) == 0, "Cannot nest portable storage");
            h.assertTrue(port.insert(key, 5_000, tx) == 4_096, "Basic capacity");
            h.assertTrue(port.insert(ItemVariant.of(sample.getItem()), 1, tx) == 0, "No mixed contents");
            tx.commit();
        }
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.extract(key, 1_100, tx) == 1_100, "Simulate a partial transfer");
            h.assertTrue(port.insert(ItemVariant.of(sample.getItem()), 1, tx) == 0, "Labels must match too");
        }
        var bin = h.getBlockEntity(AT, BinEntity.class);
        h.assertTrue(bin.count() == 4_096, "Rollback preserves count");
        var drops = net.minecraft.world.level.block.Block.getDrops(bin.getBlockState(), level, pos, bin, player,
                new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().get(Juganism.binContents).count() == 4096, "One packed drop");
        var stone = new ItemStack(Items.COBBLESTONE);
        var alloy = item("infused_alloy", 1);
        var grid = CraftingInput.of(3, 3, List.of(stone, item("advanced_circuit", 1), stone, alloy, drops.getFirst(),
                alloy, stone, stone, stone));
        var result = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .orElseThrow().value().assemble(grid);
        h.assertTrue(result.is(Juganism.BINS.get(1).asItem()), "Advanced Bin craft");
        h.setBlock(AT, Juganism.BINS.get(1));
        h.getBlockEntity(AT, BinEntity.class).applyComponentsFromItemStack(result);
        for (int i = 2; i < 4; i++) {
            var kit = new ItemStack(Juganism.INSTALLERS.get(i));
            player.setItemInHand(hand, kit);
            kit.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
            bin = h.getBlockEntity(AT, BinEntity.class);
            h.assertTrue(kit.isEmpty() && bin.getBlockState().is(Juganism.BINS.get(i)), "Changed bin tier " + i);
            h.assertTrue(bin.count() == 4_096 && key.matches(bin.sample()), "All named ingots survived tier " + i);
        }
        var ultimate = ItemStorage.SIDED.find(level, pos, Direction.DOWN);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(ultimate.insert(key, 300_000, tx) == 262_144 - 4_096, "Ultimate capacity beyond short range");
            tx.commit();
        }
        var save = bin.saveWithoutMetadata(level.registryAccess());
        bin.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save));
        h.assertTrue(bin.count() == 262_144 && key.matches(bin.sample()), "Large count round trip");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void binReceivesFromHopperAndExportsOnlyIntoFreeSpace(GameTestHelper h) {
        var state = Juganism.BINS.getFirst().defaultBlockState();
        var pos = h.absolutePos(AT);
        h.setBlock(AT.below(), Blocks.BARREL);
        h.setBlock(AT, state);
        h.setBlock(AT.above(), Blocks.HOPPER);
        var hopper = h.getBlockEntity(AT.above(), net.minecraft.world.level.block.entity.HopperBlockEntity.class);
        hopper.setItem(0, new ItemStack(Items.COPPER_INGOT, 3));
        var barrel = h.getBlockEntity(AT.below(), net.minecraft.world.level.block.entity.BarrelBlockEntity.class);
        for (int i = 1; i < barrel.getContainerSize(); i++) barrel.setItem(i, new ItemStack(Items.STONE, 64));
        barrel.setItem(0, new ItemStack(Items.COPPER_INGOT, 63));
        var bin = h.getBlockEntity(AT, BinEntity.class);
        h.runAfterDelay(36, () -> {
            h.assertTrue(bin.count() == 3 && hopper.isEmpty(), "Bin receives real hopper transfers");
            h.setBlock(AT, state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true));
            h.getLevel().scheduleTick(pos, state.getBlock(), 1);
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(bin.count() == 2 && barrel.getItem(0).getCount() == 64, "No loss when the barrel fills");
            barrel.removeItem(0, 8);
        });
        h.runAfterDelay(82, () -> {
            h.assertTrue(bin.count() == 0 && barrel.getItem(0).getCount() == 58, "A blocked output recovers");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 96)
    public void windTowerChecksSkyHeightAndTheWholeMast(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+3.5, 180, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(pos.getX()+.5, pos.getY(), pos.getZ()+.5), Direction.UP, pos.below(), false);
        var stack = new ItemStack(Juganism.wind);
        player.setItemInHand(hand, stack);
        var hub = AT.above(4);
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(hub, Blocks.BRICKS);
        var use = new net.minecraft.world.item.context.UseOnContext(player, hand, hit);
        stack.useOn(use);
        h.assertTrue(!stack.isEmpty() && h.getBlockState(hub).is(Blocks.BRICKS) && !h.getBlockState(AT).is(Juganism.wind),
                "Do not overwrite the roof");
        h.setBlock(hub, Blocks.AIR);
        stack.useOn(use);
        h.assertTrue(stack.isEmpty() && h.getBlockState(hub).is(Juganism.wind), "Tower placed with one item");
        var tower = h.getBlockEntity(AT, SolarGeneratorEntity.class);
        h.assertTrue(level.getBlockEntity(h.absolutePos(hub)) == null, "Only the foot has a ticker");
        h.assertTrue(SolarGeneratorEntity.windOutput(level, 24) == 60
                && SolarGeneratorEntity.windOutput(level, 150) > 60
                && SolarGeneratorEntity.windOutput(level, level.getMaxY()) == 480, "Height curve");
        long[] energy = new long[1];
        h.runAfterDelay(20, () -> {
            h.assertTrue(tower.energy().getAmount() > 0, "Open wind tower generates");
            h.setBlock(hub.above(), Blocks.STONE);
        });
        h.runAfterDelay(45, () -> energy[0] = tower.energy().getAmount());
        h.runAfterDelay(54, () -> {
            h.assertTrue(tower.energy().getAmount() == energy[0], "Roof stops generation");
            h.setBlock(hub.above(), Blocks.AIR);
        });
        h.runAfterDelay(82, () -> {
            h.assertTrue(tower.energy().getAmount() > energy[0], "An open hub restarts");
            h.setBlock(AT.above(2), Blocks.AIR);
            for (int i = 0; i < 5; i++) h.assertTrue(!h.getBlockState(AT.above(i)).is(Juganism.wind), "Stray part " + i);
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void solarRecipeRequiresADrainedTablet(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var tablet = item("energy_tablet", 1);
        var cell = item("solar_cell", 1);
        var alloy = item("infused_alloy", 1);
        var osmium = item("osmium_ingot", 1);
        Chargeable.setEnergy(tablet, 1);
        var grid = CraftingInput.of(3, 3, List.of(cell, cell, cell, alloy, new ItemStack(Items.IRON_INGOT), alloy,
                osmium, tablet, osmium));
        h.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).isEmpty()
                && Chargeable.energy(tablet) == 1, "Even one JE must survive a solar recipe preview");
        Chargeable.setEnergy(tablet, 0);
        var result = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value().assemble(grid);
        h.assertTrue(result.is(Juganism.solar.asItem()), "Drained tablet makes a Solar Generator");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void chargedWindRecipeSuppliesItsTabletsBeforeGenerating(GameTestHelper h) {
        var level = h.getLevel();
        var tablet = item("energy_tablet", 1);
        Chargeable.setEnergy(tablet, 104_000);
        var osmium = item("osmium_ingot", 1);
        var grid = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, osmium, ItemStack.EMPTY,
                osmium, item("infused_alloy", 1), osmium, tablet, item("basic_circuit", 1), tablet.copy()));
        var result = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .orElseThrow().value().assemble(grid);
        h.assertTrue(result.is(Juganism.wind.asItem()) && Chargeable.energy(result) == 208_000, "Inherit both tablets");
        h.setBlock(AT, Juganism.wind);
        var tower = h.getBlockEntity(AT, SolarGeneratorEntity.class);
        tower.applyComponentsFromItemStack(result);
        var saved = tower.saveWithoutMetadata(level.registryAccess());
        tower.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        h.assertTrue(tower.energy().getAmount() == 208_000, "Preserve starter charge above normal limit");
        var machine = place(h, AT.east(), Station.SMELTER);
        h.runAfterDelay(32, () -> {
            h.assertTrue(tower.energy().getAmount() + machine.energy().getAmount() == 208_000
                    && machine.energy().getAmount() > 8000 && tower.energy().getCapacity() == 200_000,
                    "Export surplus, no extra JE without hub");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void eachCrushingEnrichmentAndInjectionInputHasOneResult(GameTestHelper h) {
        var manager = h.getLevel().getServer().getRecipeManager();
        var seen = new java.util.HashMap<String, String>();
        int total = 0;
        for (var holder : manager.getRecipes()) {
            if (!(holder.value() instanceof WorkshopRecipe row) || (row.getType() != WorkshopRecipe.CRUSHING
                    && row.getType() != WorkshopRecipe.ENRICHING && row.getType() != WorkshopRecipe.INJECTING)) continue;
            total++;
            var items = row.input().items().toList();
            h.assertTrue(!items.isEmpty() && !row.output().create().isEmpty(), "Resolve " + holder.id());
            for (var input : items) {
                var key = row.getType() + "/" + BuiltInRegistries.ITEM.getKey(input.value());
                String previous = seen.put(key, holder.id().toString());
                h.assertTrue(previous == null, key + " occurs in " + previous + " and " + holder.id());
            }
        }
        int expected = 437 + 54; // Network materials other than silicon
        if (JugcraftConfig.isFeatureEnabled("silicon")) expected += 2;
        if (JugcraftConfig.isFeatureEnabled("tin")) expected += 12;
        if (JugcraftConfig.isFeatureEnabled("lead")) expected += 10;
        if (JugcraftConfig.isFeatureEnabled("silver")) expected += 11;
        if (JugcraftConfig.isFeatureEnabled("uranium")) expected += 12;
        if (JugcraftConfig.isFeatureEnabled("fluorite")) expected += 3;
        if (JugcraftConfig.isFeatureEnabled("sulfur")) expected += 2;
        h.assertTrue(total == expected, "Expected " + expected + " enabled Crusher, Enrichment and Injection jobs, got " + total);
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 86)
    public void injectionFactoryUsesThreeIndependentGasSupplies(GameTestHelper h) {
        var unit = factory(h, Station.INJECTOR, 1);
        accelerated(unit);
        unit.energy().setAmount(240_000);
        unit.setItem(unit.inputSlot(0), new ItemStack(Items.DEAD_FIRE_CORAL_BLOCK));
        unit.setItem(unit.inputSlot(1), new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("copper_block"))));
        unit.setItem(unit.inputSlot(2), new ItemStack(Items.IRON_ORE));
        unit.setItem(2, new ItemStack(Items.FLINT, 20));
        var pipe = FluidStorage.SIDED.find(h.getLevel(), unit.getBlockPos(), Direction.NORTH);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(pipe.insert(FluidVariant.of(PetroFluids.WATER_VAPOR.fluid()), 1000*mb, tx) == 1000*mb
                    && pipe.insert(FluidVariant.of(PetroFluids.HYDROGEN_CHLORIDE.fluid()), 200*mb, tx) == 200*mb,
                    "One tube connection can supply separate jobs");
            tx.commit();
        }
        h.runAfterDelay(9, () -> reload(h, unit));
        h.runAfterDelay(40, () -> {
            h.assertTrue(unit.getItem(unit.outputSlot(0)).is(Items.FIRE_CORAL_BLOCK)
                    && unit.getItem(unit.outputSlot(1)).is(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("exposed_copper")))
                    && unit.getItem(unit.outputSlot(2)).getCount() == 4, "Restore coral, weather copper and inject iron");
            h.assertTrue(unit.getItem(2).isEmpty() && unit.stored(Infusion.WATER_VAPOR) == 0
                    && unit.stored(Infusion.HYDROGEN_CHLORIDE) == 0 && unit.stored(Infusion.OXYGEN) == 0
                    && unit.energy().getAmount() == 0, "Charge the right source for each lane");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void workshopRetainsLocalIngredientChoices(GameTestHelper h) {
        var level = h.getLevel();
        if (JugcraftConfig.isFeatureEnabled("salt")) {
            var grid = CraftingInput.of(2, 2, java.util.Collections.nCopies(4, item("salt", 1)));
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level);
            h.assertFalse(recipe.isPresent() && recipe.get().value().assemble(grid).is(item("salt_block", 1).getItem()),
                    "Four salt must never unpack into nine");
            var block = new net.minecraft.world.item.crafting.SingleRecipeInput(item("salt_block", 1));
            h.assertTrue(level.recipeAccess().getRecipeFor(WorkshopRecipe.ENRICHING, block, level).isEmpty(),
                    "The crafting grid recovers all nine salt");
        }
        var crusher = place(h, AT, Station.CRUSHER);
        accelerated(crusher);
        crusher.setItem(0, new ItemStack(Items.POISONOUS_POTATO));
        h.runAfterDelay(28, () -> {
            h.assertTrue(crusher.getItem(0).isEmpty() && ItemStack.matches(crusher.getItem(1), item("jimta_grin_powder", 1)),
                    "One poisonous potato still makes one Grin Powder in the workshop");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 94)
    public void netheriteScrapRouteAndDyeRecovery(GameTestHelper h) {
        var crusher = place(h, AT, Station.CRUSHER);
        var chamber = place(h, AT.east(2), Station.CHAMBER);
        var unit = place(h, AT.south(2), Station.INFUSER);
        accelerated(crusher);
        accelerated(chamber);
        accelerated(unit);
        crusher.setItem(0, new ItemStack(Items.ANCIENT_DEBRIS));
        chamber.setItem(0, new ItemStack(Items.DEEPSLATE_LAPIS_ORE));
        h.runAfterDelay(27, () -> {
            var scrap = crusher.removeItem(1, 3);
            h.assertTrue(scrap.is(item("dirty_netherite_scrap", 1).getItem()) && scrap.getCount() == 3, "Three dirty scrap");
            var lapis = chamber.removeItem(1, 12);
            h.assertTrue(lapis.is(Items.LAPIS_LAZULI) && lapis.getCount() == 12, "Lapis from deepslate");
            chamber.setItem(0, scrap);
        });
        h.runAfterDelay(54, () -> {
            var cleaned = chamber.removeItem(1, 1);
            h.assertTrue(cleaned.is(Items.NETHERITE_SCRAP), "Clean a scrap");
            cleaned.grow(3);
            unit.setItem(0, cleaned);
            unit.setItem(2, item("gold_dust", 4));
        });
        h.runAfterDelay(81, () -> {
            h.assertTrue(unit.getItem(1).is(item("netherite_dust", 1).getItem()) && unit.getItem(0).isEmpty()
                    && unit.stored(Infusion.GOLD) == 0 && unit.getItem(2).isEmpty(), "Four scrap plus 40 gold");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void allCombiningAndSawingInputsResolve(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getServer().getRecipeManager();
        int saws = 0, extras = 0, guaranteed = 0, pairs = 0;
        for (var holder : manager.getRecipes()) {
            if (!holder.id().identifier().toString().startsWith("jugcraft:juganism/")) continue;
            if (holder.value() instanceof CombiningRecipe row) {
                if (row.station() == Station.COMBINER) pairs++;
                var first = new ItemStack(row.main().items().findFirst().orElseThrow(), row.count());
                var second = new ItemStack(row.extra().ingredient().items().findFirst().orElseThrow(), row.extra().count());
                var stacks = new java.util.ArrayList<>(List.of(first, second));
                row.third().ifPresent(part -> stacks.add(new ItemStack(
                        part.ingredient().items().findFirst().orElseThrow(), part.count())));
                var input = new MachineInput(stacks);
                h.assertTrue(manager.getRecipeFor(row.getType(), input, level).orElseThrow().id().equals(holder.id())
                        && !row.assemble(input).isEmpty(), "Unambiguous pair " + holder.id());
                second.shrink(1);
                h.assertTrue(!row.matches(input, level), "Require full extra stack " + holder.id());
            } else if (holder.value() instanceof WorkshopRecipe row && row.getType() == WorkshopRecipe.SAWING) {
                saws++;
                h.assertTrue(row.input().items().findAny().isPresent() && !row.output().create().isEmpty(),
                        "Saw input and result resolve " + holder.id());
                if (row.secondary.isPresent()) {
                    extras++;
                    if (row.secondary.get().chance() == 1) guaranteed++;
                    h.assertTrue(!row.secondary.get().result().create().isEmpty(), "Resolve salvage " + holder.id());
                }
            }
        }
        int enabled = 74;
        for (String metal : List.of("tin", "lead", "uranium", "silver", "fluorite"))
            if (JugcraftConfig.isFeatureEnabled(metal)) enabled += 2;
        h.assertTrue(pairs == enabled, "Expected " + enabled + " combining recipes, loaded " + pairs);
        boolean food = JugcraftConfig.isFeatureEnabled("agriculture");
        int cuts = food ? 136 : 124;
        int drops = food ? 92 : 84;
        int certain = food ? 54 : 46;
        h.assertTrue(saws == cuts && extras == drops && guaranteed == certain,
                "Expected " + cuts + " saw recipes, " + drops + " extras, " + certain + " guaranteed. Got "
                        + saws + "/" + extras + "/" + guaranteed);
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 92)
    public void combinerChangesPartnerAndResumesPaidWork(GameTestHelper h) {
        var unit = place(h, AT, Station.COMBINER);
        accelerated(unit);
        var iron = new ItemStack(Items.RAW_IRON, 7);
        var rock = new ItemStack(Items.COBBLESTONE);
        h.assertTrue(unit.canPlaceItemThroughFace(0, iron, Direction.UP)
                && unit.canPlaceItemThroughFace(2, rock, Direction.NORTH)
                && !unit.canPlaceItemThroughFace(2, iron, Direction.NORTH)
                && !unit.canPlaceItemThroughFace(0, rock, Direction.UP), "Split hopper inputs");
        unit.setItem(0, iron);
        unit.setItem(2, rock);
        h.runAfterDelay(6, () -> {
            h.assertTrue(unit.status() == WorkshopEntity.Status.NEED_ITEM && unit.energy().getAmount() == 100_000,
                    "Need eight raw iron to start");
            iron.grow(1);
        });
        h.runAfterDelay(13, () -> {
            h.assertTrue(unit.progress() > 0 && rock.getCount() == 1, "Extra stays in slot until completion");
            unit.setItem(2, new ItemStack(Items.COBBLED_DEEPSLATE));
        });
        h.runAfterDelay(16, () -> {
            h.assertTrue(unit.progress() > 0 && unit.progress() < 50, "Different output resets paid work");
            unit.removeItemNoUpdate(2);
            reload(h, unit);
        });
        h.runAfterDelay(24, () -> {
            h.assertTrue(unit.status() == WorkshopEntity.Status.NEED_CHARGE && unit.progress() > 0,
                    "Incomplete pair waits across a save");
            unit.setItem(2, new ItemStack(Items.COBBLED_DEEPSLATE));
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(unit.getItem(1).is(Items.DEEPSLATE_IRON_ORE) && unit.getItem(0).isEmpty()
                    && unit.getItem(2).isEmpty(), "Selected the right ore and consumed each stack once");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 66)
    public void combiningLanesShareOnlyAvailableExtraItems(GameTestHelper h) {
        var unit = factory(h, Station.COMBINER, 1);
        accelerated(unit);
        unit.setItem(0, new ItemStack(Items.DYE.pick(DyeColor.BLACK)));
        unit.setItem(unit.inputSlot(1), new ItemStack(Items.DYE.pick(DyeColor.BLACK)));
        unit.setItem(2, new ItemStack(Items.DYE.pick(DyeColor.WHITE), 3));
        h.runAfterDelay(9, () -> reload(h, unit));
        h.runAfterDelay(26, () -> {
            h.assertTrue(unit.getItem(1).is(Items.DYE.pick(DyeColor.LIGHT_GRAY)) && unit.getItem(1).getCount() == 6
                    && unit.getItem(2).getCount() == 1 && unit.progress(1) == 0 && unit.energy().getAmount() == 90_000,
                    "Three white dye fund just one two-dye job");
            unit.setItem(2, new ItemStack(Items.DYE.pick(DyeColor.WHITE), 2));
        });
        h.runAfterDelay(51, () -> {
            h.assertTrue(unit.getItem(unit.outputSlot(1)).getCount() == 6 && unit.getItem(2).isEmpty()
                    && unit.energy().getAmount() == 80_000, "Other lane uses its own pair");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void combinerQuickMoveDistinguishesDyes(GameTestHelper h) {
        var unit = place(h, AT, Station.COMBINER);
        accelerated(unit);
        var player = TestPlayers.survivor(h);
        var pos = unit.getBlockPos();
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        player.openMenu(unit);
        var menu = (WorkshopMenu) player.containerMenu;
        int start = unit.getContainerSize();
        for (var dye : List.of(Items.DYE.pick(DyeColor.BLUE), Items.DYE.pick(DyeColor.RED))) {
            menu.getSlot(start).set(new ItemStack(dye));
            menu.quickMoveStack(player, start);
        }
        h.assertTrue(unit.getItem(0).is(Items.DYE.pick(DyeColor.BLUE)) && unit.getItem(2).is(Items.DYE.pick(DyeColor.RED)),
                "Red is also a primary item but pairs with blue as a secondary");
        player.closeContainer();
        h.runAfterDelay(25, () -> {
            h.assertTrue(unit.getItem(1).is(Items.DYE.pick(DyeColor.PURPLE)) && unit.getItem(1).getCount() == 4,
                    "Blue plus red yields four purple");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 75)
    public void sawmillWaitsForBothSlotsAndExtractsBelow(GameTestHelper h) {
        var unit = place(h, AT, Station.SAWMILL);
        accelerated(unit);
        unit.setItem(0, new ItemStack(Items.BOOKSHELF));
        unit.setItem(2, new ItemStack(Items.BOOK, 62));
        h.runAfterDelay(8, () -> {
            h.assertTrue(unit.status() == WorkshopEntity.Status.OUTPUT_FULL && unit.energy().getAmount() == 100_000,
                    "Leave enough space for all three books");
            unit.setItem(2, new ItemStack(Items.BOOK, 61));
        });
        h.runAfterDelay(20, () -> reload(h, unit));
        h.runAfterDelay(35, () -> {
            h.assertTrue(unit.getItem(1).is(Items.OAK_PLANKS) && unit.getItem(1).getCount() == 6
                    && unit.getItem(2).getCount() == 64 && unit.getItem(0).isEmpty(), "Six planks and three books");
            h.assertTrue(unit.getSlotsForFace(Direction.DOWN).length == 2
                    && unit.canTakeItemThroughFace(2, unit.getItem(2), Direction.DOWN)
                    && !unit.canTakeItemThroughFace(2, unit.getItem(2), Direction.NORTH)
                    && !unit.canPlaceItem(2, new ItemStack(Items.BOOK)), "Second slot only exports below");
            unit.setItem(0, new ItemStack(Items.CHEST));
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(unit.getItem(1).getCount() == 14 && unit.getItem(2).getCount() == 64
                    && unit.energy().getAmount() == 80_000, "Single-output job ignores full salvage slot");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 62)
    public void sawingFactorySkipsJammedLanesBeforeRolling(GameTestHelper h) {
        var unit = factory(h, Station.SAWMILL, 4);
        accelerated(unit);
        for (int i = 1; i < 8; i++) unit.setItem(unit.outputSlot(i) + 1, item("sawdust", 64));
        unit.setItem(0, new ItemStack(Items.OAK_LOG, 2));
        h.runAfterDelay(14, () -> reload(h, unit));
        h.runAfterDelay(37, () -> {
            h.assertTrue(unit.getItem(1).getCount() == 6 && unit.getItem(unit.outputSlot(8)).getCount() == 6,
                    "Two logs run on the two free lanes");
            h.assertTrue(unit.getItem(unit.outputSlot(1) + 1).getCount() == 64
                    && unit.getSlotsForFace(Direction.DOWN).length == 18
                    && unit.energy().getAmount() == 80_000, "No blocked sawdust rolls and all outputs visible");
            h.succeed();
        });
    }

    private static void accelerated(WorkshopEntity unit) {
        if (unit.workshop.station.usesChemicalUpgrades())
            unit.setItem(unit.workshop.chemicalSlot(), item("juganism_chemical_upgrade", 8));
        unit.setItem(unit.workshop.speedSlot(), item("juganism_speed_upgrade", 8));
        unit.setItem(unit.workshop.energySlot(), item("juganism_energy_upgrade", 8));
        unit.energy().setAmount(100_000);
    }

    @GameTest(structure = ROOM, maxTicks = 65)
    public void compressionKeepsOsmiumCreditAndRespectsOtherMachines(GameTestHelper h) {
        var unit = place(h, AT, Station.COMPRESSOR);
        var infuser = place(h, AT.east(2), Station.INFUSER);
        accelerated(unit);
        var ingot = item("osmium_ingot", 1);
        h.assertTrue(infuser.canPlaceItem(0, ingot) && !infuser.canPlaceItem(2, ingot)
                && !unit.canPlaceItem(0, ingot) && unit.canPlaceItem(2, ingot)
                && !unit.canPlaceItem(2, new ItemStack(Items.REDSTONE)), "Each station owns its feed list");
        var player = TestPlayers.survivor(h);
        var pos = unit.getBlockPos();
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        player.openMenu(unit);
        var menu = (WorkshopMenu) player.containerMenu;
        int start = unit.getContainerSize();
        menu.getSlot(start).set(item("osmium_block", 1));
        menu.quickMoveStack(player, start);
        menu.getSlot(start).set(new ItemStack(Items.GLOWSTONE_DUST));
        menu.quickMoveStack(player, start);
        h.assertTrue(unit.getItem(0).is(Items.GLOWSTONE_DUST)
                && unit.getItem(2).is(item("osmium_block", 1).getItem()), "Shift-click routes both inputs");
        player.closeContainer();
        h.runAfterDelay(8, () -> reload(h, unit));
        h.runAfterDelay(24, () -> {
            h.assertTrue(unit.getItem(1).is(item("refined_glowstone_ingot", 1).getItem())
                    && unit.stored(Infusion.OSMIUM) == 1600, "One of nine compressions after reload");
            unit.removeItemNoUpdate(1);
            unit.setItem(0, item("refined_obsidian_dust", 1));
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(unit.getItem(1).is(item("refined_obsidian_ingot", 1).getItem())
                    && unit.stored(Infusion.OSMIUM) == 1400 && unit.energy().getAmount() == 60_000,
                    "Shared credit goes to second material");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 70)
    public void nineCompressionsUseOneBlockAndRoundTripDust(GameTestHelper h) {
        var unit = factory(h, Station.COMPRESSOR, 4);
        var crusher = place(h, AT.east(2), Station.CRUSHER);
        accelerated(unit);
        unit.energy().setAmount(190_000);
        accelerated(crusher);
        unit.setItem(0, new ItemStack(Items.GLOWSTONE_DUST, 9));
        unit.setItem(2, item("osmium_block", 1));
        h.runAfterDelay(34, () -> {
            for (int i = 0; i < 9; i++) {
                var result = unit.getItem(unit.outputSlot(i));
                h.assertTrue(result.is(item("refined_glowstone_ingot", 1).getItem()) && result.getCount() == 1,
                        "A single ingot in lane " + i);
            }
            h.assertTrue(unit.stored(Infusion.OSMIUM) == 0 && unit.energy().getAmount() == 10_000,
                    "Nine separate reservations spent exactly once");
            crusher.setItem(0, unit.removeItemNoUpdate(1));
        });
        h.runAfterDelay(59, () -> {
            h.assertTrue(crusher.getItem(1).is(Items.GLOWSTONE_DUST)
                    && crusher.getItem(1).getCount() == 1, "Recycle only the dust");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 128)
    public void oreTriplesThroughFlintClumpsDirtyDustAndSmelting(GameTestHelper h) {
        var chamber = place(h, AT, Station.PURIFIER);
        var crusher = place(h, AT.east(2), Station.CRUSHER);
        var enrichment = place(h, AT.east(4), Station.CHAMBER);
        var furnace = place(h, AT.east(6), Station.SMELTER);
        for (var machine : List.of(chamber, crusher, enrichment, furnace)) accelerated(machine);
        h.assertTrue(chamber.canPlaceItem(2, new ItemStack(Items.FLINT))
                && !chamber.canPlaceItem(2, new ItemStack(Items.REDSTONE)), "Only flint supplies oxygen");
        chamber.setItem(0, new ItemStack(Items.IRON_ORE));
        chamber.setItem(2, new ItemStack(Items.FLINT, 21));
        chamber.setItem(1, new ItemStack(Items.STONE, 64));
        h.runAfterDelay(5, () -> {
            h.assertTrue(chamber.getItem(2).getCount() == 21 && chamber.energy().getAmount() == 100_000,
                    "Blocked output preserves flint and power");
            chamber.removeItem(1, 64);
        });
        h.runAfterDelay(29, () -> {
            var clumps = chamber.removeItem(1, 64);
            h.assertTrue(clumps.is(item("iron_clump", 1).getItem()) && clumps.getCount() == 3
                    && chamber.getItem(2).getCount() == 1, "One ore and twenty flint produce three clumps");
            crusher.setItem(0, clumps);
        });
        h.runAfterDelay(53, () -> {
            var dirty = crusher.removeItem(1, 64);
            h.assertTrue(dirty.is(item("dirty_iron_dust", 1).getItem()), "Crush the clump");
            enrichment.setItem(0, dirty);
        });
        h.runAfterDelay(77, () -> {
            var dust = enrichment.removeItem(1, 64);
            h.assertTrue(dust.is(item("iron_dust", 1).getItem()), "Recover ordinary iron dust");
            furnace.setItem(0, dust);
        });
        h.runAfterDelay(101, () -> {
            h.assertTrue(furnace.getItem(1).is(Items.IRON_INGOT), "Smelt clean iron dust");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 145)
    public void saltAndPipedGasFundFourShardsThroughSmelting(GameTestHelper h) {
        var injector = place(h, AT, Station.INJECTOR);
        var purifier = place(h, AT.east(), Station.PURIFIER);
        var crusher = place(h, AT.east(2), Station.CRUSHER);
        var enrichment = place(h, AT.east(3), Station.CHAMBER);
        var furnace = place(h, AT.east(4), Station.SMELTER);
        var chain = List.of(injector, purifier, crusher, enrichment, furnace);
        chain.forEach(JuganismGameTests::accelerated);
        injector.setItem(0, new ItemStack(Items.IRON_ORE));
        injector.setItem(2, item("salt", 64));
        var inlet = FluidStorage.SIDED.find(h.getLevel(), injector.getBlockPos(), Direction.NORTH);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var gas = FluidVariant.of(PetroFluids.HYDROGEN_CHLORIDE.fluid());
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(inlet.insert(FluidVariant.of(PetroFluids.HYDROGEN.fluid()), 100*mb, tx) == 0, "Reject hydrogen");
            h.assertTrue(inlet.insert(FluidVariant.of(PetroFluids.OXYGEN.fluid()), 200*mb, tx) == 200*mb, "Separate oxygen bank");
            tx.commit();
        }
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(inlet.insert(gas, 1_200*mb, tx) == 1_000*mb, "Injection buffer");
        }
        h.runAfterDelay(5, () -> {
            h.assertTrue(injector.stored(Infusion.HYDROGEN_CHLORIDE) == 128 && injector.getItem(2).isEmpty()
                    && injector.stored(Infusion.OXYGEN) == 200 && injector.energy().getAmount() == 100_000,
                    "Oxygen cannot substitute for missing hydrogen chloride");
            reload(h, injector);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(inlet.insert(gas, 72*mb, tx) == 72*mb, "Finish one job with piped gas");
                tx.commit();
            }
        });
        var expected = List.of("iron_shard", "iron_clump", "dirty_iron_dust", "iron_dust");
        for (int i = 0; i < 4; i++) {
            final int stage = i;
            h.runAfterDelay(30 + 24*i, () -> {
                var result = chain.get(stage).removeItem(1, 64);
                h.assertTrue(result.is(item(expected.get(stage), 1).getItem()) && result.getCount() == (stage == 0 ? 4 : 1),
                        "Correct batch at " + expected.get(stage));
                // Settle one shard through the entire chain. The other three remain in the purifier.
                chain.get(stage + 1).setItem(0, result);
                if (stage == 0) purifier.setItem(2, new ItemStack(Items.FLINT, 20));
            });
        }
        h.runAfterDelay(126, () -> {
            h.assertTrue(furnace.getItem(1).is(Items.IRON_INGOT) && purifier.getItem(0).getCount() == 3
                    && injector.stored(Infusion.HYDROGEN_CHLORIDE) == 0, "One ingot and three unspent shards");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 125)
    public void brineSaltWaitsForFullDoseAndSpace(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("salt")) { h.succeed(); return; }
        packAndUnpack(h, "salt", "salt_block");
        var cell = slurry(h, AT, Juganism.crystallizer);
        var feed = cell.port(Direction.WEST);
        var vapor = FluidVariant.of(PetroFluids.BRINE_VAPOR.fluid());
        long dose = 15 * FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(feed.insert(vapor, dose - 1, tx) == dose - 1, "Accept partial brine");
            tx.commit();
        }
        h.runAfterDelay(30, () -> {
            h.assertTrue(cell.getItem(2).isEmpty() && cell.energy().getAmount() == 400_000, "No partial salt");
            cell.setItem(2, item("salt", 64));
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(feed.insert(vapor, 1, tx) == 1, "Last droplet");
                tx.commit();
            }
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(feed.getAmount() == dose && cell.energy().getAmount() == 400_000, "Blocked output waits");
            cell.removeItem(2, 1);
        });
        h.runAfterDelay(95, () -> {
            h.assertTrue(ItemStack.matches(cell.getItem(2), item("salt", 64)) && feed.getAmount() == 0
                    && cell.energy().getAmount() == 320_000, "15 mB brine and 80,000 JE make one salt");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 235)
    public void onePelletReturnsEightBucketsOfFuel(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var injector = place(h, AT, Station.INJECTOR);
        accelerated(injector);
        var oxide = slurry(h, AT.east(3), Juganism.oxidizer);
        var inlet = FluidStorage.SIDED.find(h.getLevel(), injector.getBlockPos(), Direction.EAST);
        var fuel = FluidVariant.of(PetroFluids.GASES.get("fissile_fuel").fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        injector.setItem(0, item("plutonium_pellet", 1));
        try (var tx = Transaction.openOuter()) {
            var acid = FluidVariant.of(PetroFluids.HYDROGEN_CHLORIDE.fluid());
            h.assertTrue(inlet.insert(acid, 200 * mb, tx) == 200 * mb, "Fill injector");
            tx.commit();
        }
        h.runAfterDelay(10, () -> reload(h, injector));
        h.runAfterDelay(37, () -> {
            var pieces = injector.removeItem(1, 64);
            h.assertTrue(ItemStack.matches(pieces, item("reprocessed_fissile_fragment", 4))
                    && injector.getItem(0).isEmpty() && injector.stored(Infusion.HYDROGEN_CHLORIDE) == 0,
                    "Four fragments per pellet and 200 mB");
            h.assertTrue(oxide.canPlaceItem(2, pieces), "Oxidizer accepts fragments");
            oxide.setItem(2, pieces);
        });
        h.runAfterDelay(180, () -> {
            var port = oxide.port(Direction.EAST);
            h.assertTrue(oxide.getItem(2).isEmpty() && oxide.energy().getAmount() == 240_000, "Pay four oxidation cycles");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(port.extract(fuel, 9_000 * mb, tx) == 8_000 * mb, "Recover exactly eight buckets");
                tx.commit();
            }
            h.assertTrue(port.getAmount() == 0, "No duplicate recovery");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 75)
    public void injectionRequiresThreeRawOrOneRawBlock(GameTestHelper h) {
        var factory = factory(h, Station.INJECTOR, 1);
        accelerated(factory);
        factory.energy().setAmount(240_000);
        factory.setItem(0, new ItemStack(Items.RAW_IRON, 2));
        factory.setItem(factory.inputSlot(1), new ItemStack(Items.RAW_IRON_BLOCK));
        var inlet = FluidStorage.SIDED.find(h.getLevel(), factory.getBlockPos(), Direction.EAST);
        try (var tx = Transaction.openOuter()) {
            inlet.insert(FluidVariant.of(PetroFluids.HYDROGEN_CHLORIDE.fluid()), 600 * FluidNetworks.DROPLETS_PER_MB, tx);
            tx.commit();
        }
        h.runAfterDelay(25, () -> {
            h.assertTrue(factory.getItem(1).isEmpty() && factory.getItem(factory.outputSlot(1)).getCount() == 24
                    && factory.stored(Infusion.HYDROGEN_CHLORIDE) == 200, "Only the raw block is a complete job");
            factory.setItem(0, new ItemStack(Items.RAW_IRON, 3));
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(factory.getItem(1).getCount() == 8 && factory.stored(Infusion.HYDROGEN_CHLORIDE) == 0
                    && factory.energy().getAmount() == 80_000, "Eight more shards from three raw");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void chemicalUpgradePricesOnlyRemainingWork(GameTestHelper h) {
        var unit = place(h, AT, Station.PURIFIER);
        var type = unit.workshop;
        var speed = item("juganism_speed_upgrade", 8);
        var chemical = item("juganism_chemical_upgrade", 8);
        var empty = ItemStack.EMPTY;
        h.assertTrue(io.github.jimbozoomer.jugcraft.juganism.WorkshopUpgrades.required(200, speed, empty) == 2000
                && io.github.jimbozoomer.jugcraft.juganism.WorkshopUpgrades.required(200, empty, chemical) == 20
                && io.github.jimbozoomer.jugcraft.juganism.WorkshopUpgrades.required(200, speed, chemical) == 200,
                "CORE base usage curve");
        unit.setItem(type.speedSlot(), speed);
        unit.setItem(type.energySlot(), item("juganism_energy_upgrade", 8));
        unit.setItem(0, new ItemStack(Items.RAW_IRON));
        var side = FluidStorage.SIDED.find(h.getLevel(), unit.getBlockPos(), Direction.NORTH);
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(side.insert(oxygen, 2000*mb, tx) == 2000*mb, "Room for accelerated operation");
            tx.commit();
        }
        unit.energy().setAmount(20_000);
        h.runAfterDelay(16, () -> {
            h.assertTrue(unit.progress() == 100 && unit.energy().getAmount() == 0, "Halfway at 2,000 JE/t");
            unit.setItem(type.chemicalSlot(), chemical);
            reload(h, unit);
            h.assertTrue(unit.stored(Infusion.OXYGEN) == 2000 && unit.getItem(type.chemicalSlot()).getCount() == 8,
                    "Keep credit even after reducing capacity");
            unit.energy().setAmount(20_000);
        });
        h.runAfterDelay(36, () -> {
            h.assertTrue(unit.getItem(1).getCount() == 2 && unit.stored(Infusion.OXYGEN) == 900,
                    "1,000 mB before upgrade plus 100 after");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void oxygenTransactionsAndReservationsSurviveFactoryReload(GameTestHelper h) {
        var unit = factory(h, Station.PURIFIER, 1);
        accelerated(unit);
        unit.setItem(0, new ItemStack(Items.RAW_IRON, 3));
        var side = FluidStorage.SIDED.find(h.getLevel(), unit.getBlockPos(), Direction.NORTH);
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(side.insert(FluidVariant.of(PetroFluids.HYDROGEN.fluid()), 500*mb, tx) == 0, "Wrong gas");
            h.assertTrue(side.insert(oxygen, 6000*mb, tx) == 3000*mb, "Tank capacity");
        }
        h.assertTrue(unit.stored(Infusion.OXYGEN) == 0, "Simulated gas reverted");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(side.insert(oxygen, 200*mb+1, tx) == 200*mb, "Return fractional droplets");
            tx.commit();
        }
        h.runAfterDelay(9, () -> reload(h, unit));
        h.runAfterDelay(28, () -> {
            int clumps = 0;
            for (int i = 0; i < 3; i++) clumps += unit.getItem(unit.outputSlot(i)).getCount();
            h.assertTrue(clumps == 2 && unit.stored(Infusion.OXYGEN) == 0
                    && unit.energy().getAmount() == 60_000, "Only one lane paid after reload");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(side.insert(oxygen, 441*mb, tx) == 441*mb, "Refill active lanes");
                tx.commit();
            }
        });
        h.runAfterDelay(55, () -> {
            h.assertTrue(unit.energy().getAmount() == 0 && unit.status() == WorkshopEntity.Status.NO_POWER,
                    "Three full purification jobs require 120,000 JE");
            unit.energy().setAmount(20_000);
        });
        h.runAfterDelay(73, () -> {
            for (int i = 0; i < 3; i++)
                h.assertTrue(unit.getItem(unit.outputSlot(i)).getCount() == 2, "Two clumps per raw iron");
            h.assertTrue(unit.stored(Infusion.OXYGEN) == 41 && unit.energy().getAmount() == 0,
                    "The top-up pays exactly for the remaining work");
            h.succeed();
        });
    }

    private static GasProcessEntity processor(GameTestHelper h, BlockPos pos, boolean rotary) {
        h.setBlock(pos, (rotary ? Juganism.rotary : Juganism.chemicalInfuser).defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        return h.getBlockEntity(pos, GasProcessEntity.class);
    }

    @GameTest(structure = ROOM)
    public void gasMachinesRequireEmptyParts(GameTestHelper h) {
        var table = h.getLevel().getServer().getRecipeManager();
        var t = item("basic_chemical_tank", 1);
        var c = item("basic_circuit", 1);
        var a = item("infused_alloy", 1);
        var s = item("steel_casing", 1);
        var g = new ItemStack(Items.GLASS);
        var e = item("energy_tablet", 1);
        var f = item("basic_fluid_tank", 1);
        var mix = CraftingInput.of(3, 3, List.of(a,c,a,t,s,t.copy(),a,c,a));
        var rotary = CraftingInput.of(3, 3, List.of(g,c,g,t,e,f,g,c,g));
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, mix, h.getLevel()).orElseThrow()
                .value().assemble(mix).is(Juganism.chemicalInfuser.asItem()), "Supplied infuser layout");
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, rotary, h.getLevel()).orElseThrow()
                .value().assemble(rotary).is(Juganism.rotary.asItem()), "Supplied rotary layout");
        Chargeable.setEnergy(e, 100);
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, rotary, h.getLevel()).isEmpty(), "Preserve JE");
        t.set(JugcraftFluids.STORED_FLUID, new io.github.jimbozoomer.jugcraft.fluid.StoredFluid(
                FluidVariant.of(PetroFluids.HYDROGEN.fluid()), 1));
        h.assertTrue(table.getRecipeFor(RecipeType.CRAFTING, mix, h.getLevel()).isEmpty(), "Preserve gas droplets");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void rotaryKeepsHeatAndProcessChemicalsSeparate(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var middle = h.absolutePos(AT);
        player.snapTo(middle.getX()+.5, middle.getY(), middle.getZ()+1.5, 0, 0);
        var names = List.of("steam", "superheated_sodium", "hydrofluoric_acid", "uranium_oxide", "uranium_hexafluoride");
        var features = List.of("machines", "salt", "fluorite", "uranium", "uranium");
        long mb = FluidNetworks.DROPLETS_PER_MB;
        for (int index = 0; index < names.size(); index++) {
            String name = names.get(index);
            boolean enabled = JugcraftConfig.isFeatureEnabled(features.get(index));
            var cell = processor(h, AT.east(index - 2), true);
            var panel = (GasProcessMenu)cell.createMenu(10 + index, player.getInventory(), player);
            var vapor = FluidVariant.of(PetroFluids.GASES.get(name).fluid());
            var fluid = FluidVariant.of(PetroFluids.FLUIDS.get("liquid_" + name).source());
            var left = cell.port(Direction.WEST);
            var right = cell.port(Direction.EAST);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(right.insert(fluid, mb, tx) == (enabled ? mb : 0), name + " liquid feature gate");
            }
            h.assertTrue(panel.clickMenuButton(player, 0) && panel.condense(), "Select condensation");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(left.insert(vapor, 7*mb+1, tx) == (enabled ? 7*mb+1 : 0), name + " chemical feature gate");
                tx.commit();
            }
            if (!enabled) continue;
            cell.energy().setAmount(350);
            h.runAfterDelay(18, () -> {
                h.assertTrue(right.getResource().equals(fluid) && right.getAmount() == 7*mb
                        && left.getAmount() == 1 && cell.energy().getAmount() == 0, name + " exact condensation");
                h.assertTrue(panel.clickMenuButton(player, 0) && !panel.condense(), "Vaporize");
                cell.energy().setAmount(350);
            });
            h.runAfterDelay(36, () -> h.assertTrue(left.getResource().equals(vapor) && left.getAmount() == 7*mb+1
                    && right.getAmount() == 0 && cell.energy().getAmount() == 0, name + " round trip"));
        }
        h.runAfterDelay(38, h::succeed);
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void rotaryReversesWithoutLosingGasOrWater(GameTestHelper h) {
        var cell = processor(h, AT, true);
        var pos = cell.getBlockPos();
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (GasProcessMenu)cell.createMenu(12, player.getInventory(), player);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var liquid = cell.port(Direction.EAST);
        var gas = cell.port(Direction.WEST);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var vapor = FluidVariant.of(PetroFluids.WATER_VAPOR.fluid());
        h.assertTrue(cell.port(Direction.UP) == null, "No phantom third port");
        cell.setItem(0, item("juganism_speed_upgrade", 5));
        cell.energy().setAmount(5001);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(liquid.insert(water, 701*mb, tx) == 701*mb, "Simulation");
        }
        h.assertTrue(liquid.getAmount() == 0, "Simulation rolled back");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(gas.insert(vapor, mb, tx) == 0 && liquid.insert(vapor, mb, tx) == 0, "Side and mode restrictions");
            h.assertTrue(liquid.insert(water, 333*mb+1, tx) == 333*mb+1, "Liquid on right");
            tx.commit();
        }
        h.runAfterDelay(10, () -> {
            h.assertTrue(gas.getResource().equals(vapor) && gas.getAmount() == 100*mb && liquid.getAmount() == 233*mb+1
                    && cell.energy().getAmount() == 1, "Pause at exact power limit");
            h.assertTrue(!menu.clickMenuButton(player, 1) && menu.clickMenuButton(player, 0) && menu.condense(), "Reverse");
            var saved = cell.saveWithoutMetadata(h.getLevel().registryAccess());
            menu.clickMenuButton(player, 0);
            cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            h.assertTrue(menu.condense() && gas.getAmount() == 100*mb && cell.energy().getAmount() == 1, "Reload both ports and mode");
            cell.energy().setAmount(6000);
        });
        h.runAfterDelay(23, () -> {
            h.assertTrue(liquid.getResource().equals(water) && liquid.getAmount() == 333*mb+1
                    && gas.getAmount() == 0 && cell.energy().getAmount() == 1000, "All droplets returned at 50 JE per mB");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void infuserChecksPartnersChargesAndBlocksOnDifferentProduct(GameTestHelper h) {
        var cell = processor(h, AT, false);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var left = cell.port(Direction.WEST);
        var right = cell.port(Direction.EAST);
        var out = cell.port(Direction.UP);
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        var dioxide = FluidVariant.of(PetroFluids.SULFUR_DIOXIDE.fluid());
        var trioxide = FluidVariant.of(PetroFluids.SULFUR_TRIOXIDE.fluid());
        var water = FluidVariant.of(PetroFluids.WATER_VAPOR.fluid());
        var acid = FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid());
        cell.energy().setAmount(8000);
        cell.setItem(0, item("juganism_speed_upgrade", 3));
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(out.insert(oxygen, mb, tx) == 0 && right.insert(dioxide, 16*mb, tx) == 16*mb, "Fill right first");
            h.assertTrue(left.insert(trioxide, mb, tx) == 0 && left.insert(oxygen, 8*mb, tx) == 8*mb, "Compatible partner");
            tx.commit();
        }
        h.runAfterDelay(5, () -> {
            h.assertTrue(out.getAmount() == 16*mb && out.getResource().equals(trioxide) && cell.energy().getAmount() == 6400,
                    "SO3 precise ratio");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(out.extract(trioxide, 15*mb, tx) == 15*mb && left.insert(trioxide, 15*mb, tx) == 15*mb
                        && right.insert(water, 15*mb, tx) == 15*mb, "Queue acid vapor");
                tx.commit();
            }
        });
        h.runAfterDelay(12, () -> {
            h.assertTrue(left.getAmount() == 15*mb && right.getAmount() == 15*mb && cell.energy().getAmount() == 6400,
                    "No loss when old product blocks the outlet");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(out.extract(trioxide, mb, tx) == mb, "Clear blocked outlet");
                tx.commit();
            }
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(out.getAmount() == 15*mb && out.getResource().equals(acid) && left.getAmount() == 0
                    && right.getAmount() == 0 && cell.energy().getAmount() == 3400, "Unblocked acid process resumes");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 90)
    public void infuserFeedsInjectorThroughTube(GameTestHelper h) {
        var cell = processor(h, AT, false);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        cell.energy().setAmount(40_000);
        cell.setItem(0, item("juganism_speed_upgrade", 5));
        var injector = place(h, AT.south(2), Station.INJECTOR);
        h.setBlock(AT.south(), Juganism.TUBES.getFirst());
        try (var tx = Transaction.openOuter()) {
            cell.port(Direction.WEST).insert(FluidVariant.of(PetroFluids.HYDROGEN.fluid()), 200*mb, tx);
            cell.port(Direction.EAST).insert(FluidVariant.of(PetroFluids.CHLORINE.fluid()), 200*mb, tx);
            tx.commit();
        }
        toggleInlet(h, AT.south(), Direction.NORTH);
        h.runAfterDelay(60, () -> {
            h.assertTrue(injector.stored(Infusion.HYDROGEN_CHLORIDE) == 200 && cell.port(Direction.UP).getAmount() == 0
                    && cell.energy().getAmount() == 0, "One ore worth of infuser gas delivered");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 165)
    public void soupKeepsBowlAndCanteenOnlyUsesMissingHunger(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        h.setBlock(AT, Juganism.liquifier);
        var unit = h.getBlockEntity(AT, LiquifierEntity.class);
        var menu = (LiquifierMenu)unit.createMenu(19, player.getInventory(), player);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var tagged = new ItemStack(Items.BREAD);
        tagged.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keepsake"));
        h.assertTrue(!menu.getSlot(2).mayPlace(tagged) && LiquifierEntity.yieldMb(new ItemStack(Items.BREAD)) == 250
                && !menu.getSlot(3).mayPlace(new ItemStack(Items.BOWL)), "Process ordinary food only");
        h.assertTrue(unit.getSlotsForFace(Direction.UP)[0] == 2 && unit.getSlotsForFace(Direction.DOWN)[0] == 3
                && unit.getSlotsForFace(Direction.EAST).length == 0, "Reserve the canteen and upgrades for players");
        unit.setItem(2, new ItemStack(Items.MUSHROOM_STEW));
        unit.setItem(3, new ItemStack(Items.BOWL, 64));
        unit.energy().setAmount(10_000);
        h.runAfterDelay(10, () -> {
            h.assertTrue(menu.status() == LiquifierEntity.Status.RETURN_FULL && menu.energy() == 10_000,
                    "No paid work with nowhere to put the bowl");
            unit.setItem(3, ItemStack.EMPTY);
        });
        h.runAfterDelay(72, () -> {
            h.assertTrue(menu.progress() == 500 && unit.energy().getAmount() == 0 && unit.output().getAmount() == 0,
                    "Halfway through without producing paste");
            var saved = unit.saveWithoutMetadata(h.getLevel().registryAccess());
            unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            unit.energy().setAmount(10_000);
        });
        h.runAfterDelay(135, () -> {
            h.assertTrue(unit.output().getAmount() == 300 * mb && unit.energy().getAmount() == 0
                    && unit.getItem(2).isEmpty() && unit.getItem(3).is(Items.BOWL), "One bowl and six points for 20k JE");
            h.assertTrue(!unit.output().supportsInsertion() && unit.output().getResource().getFluid()
                    == PetroFluids.NUTRITIONAL_PASTE.source(), "Paste only");
            if (JugcraftConfig.isFeatureEnabled("tin")) unit.setItem(4, new ItemStack(Juganism.canteen));
        });
        h.runAfterDelay(148, () -> {
            if (JugcraftConfig.isFeatureEnabled("tin")) {
                var flask = unit.getItem(4);
                var hunger = player.getFoodData();
                h.assertTrue(unit.output().getAmount() == 0 && flask.get(JugcraftFluids.STORED_FLUID).amount() == 300 * mb,
                        "All three fill ticks conserve paste");
                hunger.setFoodLevel(18);
                flask.finishUsingItem(h.getLevel(), player);
                flask.finishUsingItem(h.getLevel(), player);
                h.assertTrue(hunger.getFoodLevel() == 20 && flask.get(JugcraftFluids.STORED_FLUID).amount() == 200 * mb,
                        "Drinking twice at two points short consumes just 100 mB");
                hunger.setFoodLevel(10);
                flask.finishUsingItem(h.getLevel(), player);
                h.assertTrue(hunger.getFoodLevel() == 14 && !flask.has(JugcraftFluids.STORED_FLUID)
                        && flask.is(Juganism.canteen), "Last partial meal keeps the empty canteen");
            }
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 48)
    public void liquifierRoutesPasteAndReturnsEmptyHoneyBottle(GameTestHelper h) {
        h.setBlock(AT, Juganism.liquifier);
        var unit = h.getBlockEntity(AT, LiquifierEntity.class);
        var out = h.getBlockState(AT).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        var back = FluidStorage.SIDED.find(h.getLevel(), h.absolutePos(AT), out);
        h.assertTrue(back == unit.output() && FluidStorage.SIDED.find(h.getLevel(), h.absolutePos(AT), out.getOpposite()) == null,
                "Paste exits at the rear");
        unit.setItem(0, item("juganism_speed_upgrade", 8));
        unit.setItem(1, item("juganism_energy_upgrade", 8));
        unit.setItem(2, new ItemStack(Items.HONEY_BOTTLE, 2));
        unit.energy().setAmount(20_000);
        h.runAfterDelay(26, () -> {
            h.assertTrue(unit.getItem(3).is(Items.GLASS_BOTTLE) && unit.getItem(2).getCount() == 1
                    && unit.output().getAmount() == 300L * FluidNetworks.DROPLETS_PER_MB, "One batch returns exactly one glass bottle");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void binRecipesConserveCountsAndClearCardsSelectively(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var bin = new ItemStack(Juganism.BINS.getFirst());
        var name = net.minecraft.core.component.DataComponents.CUSTOM_NAME;
        bin.set(name, net.minecraft.network.chat.Component.literal("North barn"));
        var apples = new ItemStack(Items.APPLE, 17);
        var packedGrid = CraftingInput.of(3, 1, List.of(apples, bin, apples));
        var pack = recipes.getRecipeFor(RecipeType.CRAFTING, packedGrid, level).orElseThrow().value();
        var filled = pack.assemble(packedGrid);
        h.assertTrue(!bin.has(Juganism.binContents) && filled.get(Juganism.binContents).count() == 2
                && pack.getRemainingItems(packedGrid).stream().allMatch(ItemStack::isEmpty),
                "Preview leaves inputs intact and adds one item per occupied slot");
        filled.set(Juganism.binContents, new BinEntity.Contents(ItemVariant.of(apples), 4095));
        var tight = CraftingInput.of(3, 1, List.of(apples, filled, apples));
        var full = pack.assemble(tight);
        h.assertTrue(full.get(Juganism.binContents).count() == 4096
                && pack.getRemainingItems(tight).stream().mapToInt(ItemStack::getCount).sum() == 1,
                "When one fits, the other stays in the grid");
        var labelled = apples.copy();
        labelled.set(name, net.minecraft.network.chat.Component.literal("Pie"));
        h.assertTrue(!pack.matches(CraftingInput.of(2, 1, List.of(filled, labelled)), level)
                && !pack.matches(CraftingInput.of(2, 1, List.of(bin, new ItemStack(Items.SHULKER_BOX))), level)
                && !pack.matches(CraftingInput.of(2, 1, List.of(full, apples)), level), "Reject different labels, nesting and overflow");
        var grid = CraftingInput.of(1, 1, List.of(full));
        var take = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        h.assertTrue(take.assemble(grid).getCount() == 64 && take.getRemainingItems(grid).getFirst()
                .get(Juganism.binContents).count() == 4032, "Unpack one stack exactly once");
        full.set(Juganism.binContents, new BinEntity.Contents(ItemVariant.of(apples), 3));
        grid = CraftingInput.of(1, 1, List.of(full));
        h.assertTrue(take.assemble(grid).getCount() == 3 && ItemStack.matches(take.getRemainingItems(grid).getFirst(), bin),
                "Last partial stack returns the original named bin");
        var formula = new ItemStack(Juganism.craftingFormula);
        formula.set(name, net.minecraft.network.chat.Component.literal("North barn"));
        var blank = formula.copy();
        formula.set(Juganism.formulaData, new io.github.jimbozoomer.jugcraft.juganism.CraftingFormula(
                java.util.Collections.nCopies(9, Jugcraft.id("osmium_ingot")), Jugcraft.id("example")));
        var erase = CraftingInput.of(1, 1, List.of(formula));
        var clear = recipes.getRecipeFor(RecipeType.CRAFTING, erase, level).orElseThrow().value();
        h.assertTrue(ItemStack.matches(blank, clear.assemble(erase)) && !clear.matches(grid, level)
                && !clear.matches(CraftingInput.of(1, 1, List.of(blank)), level),
                "Clear only settings, preserving the label and ignoring cargo");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void independentMufflingLevels(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("lead")) { h.succeed(); return; }
        var pos = h.absolutePos(AT);
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(AT, Juganism.alarm);
        h.setBlock(AT.west(), Blocks.REDSTONE_BLOCK);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                Direction.UP, pos, false);
        var upgrades = item("juganism_muffling_upgrade", 5);
        player.setItemInHand(hand, upgrades);
        var setting = io.github.jimbozoomer.jugcraft.juganism.MufflingUpgrade.LEVEL;
        for (int i = 1; i <= 5; i++) {
            h.getBlockState(AT).useItemOn(upgrades, level, player, hand, hit);
            h.assertTrue(h.getBlockState(AT).getValue(setting) == Math.min(i, 4)
                    && upgrades.getCount() == 5 - Math.min(i, 4), "Bound muffling upgrade consumption");
        }
        h.assertTrue(h.getBlockState(AT).getLightEmission() == 15, "Silent alarm stays lit");
        player.setItemInHand(hand, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        h.getBlockState(AT).useWithoutItem(level, player, hit);
        h.assertTrue(h.getBlockState(AT).getValue(setting) == 3
                && player.getInventory().countItem(upgrades.getItem()) == 1, "Return one upgrade");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void alarmRequiresPowerAndItsMount(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("lead")) { h.succeed(); return; }
        var pos = h.absolutePos(AT);
        var level = h.getLevel();
        var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(AT, Juganism.alarm);
        h.assertTrue(!h.getBlockState(AT).getValue(lit), "Quiet on an unpowered floor");
        h.setBlock(AT.west(), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(5, () -> {
            h.assertTrue(h.getBlockState(AT).getValue(lit) && h.getBlockState(AT).getLightEmission() == 15
                    && level.getBlockTicks().hasScheduledTick(pos, Juganism.alarm), "Illuminated, repeat scheduled");
            h.setBlock(AT.west(), Blocks.AIR);
        });
        h.runAfterDelay(38, () -> {
            h.assertTrue(!h.getBlockState(AT).getValue(lit) && !level.getBlockTicks().hasScheduledTick(pos, Juganism.alarm),
                    "Power removed, repeat stopped");
            h.setBlock(AT.below(), Blocks.AIR);
            h.assertTrue(h.getBlockState(AT).isAir(), "Removing support breaks the signal");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 145)
    public void plenisherFillsTwoCellPoolAndStopsAtTheWall(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("tin")) { h.succeed(); return; }
        var at = AT.above();
        var pos = h.absolutePos(at);
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        for (var cell : java.util.List.of(AT, AT.east())) {
            h.setBlock(cell.below(), Blocks.STONE);
            h.setBlock(cell.north(), Blocks.STONE);
            h.setBlock(cell.south(), Blocks.STONE);
        }
        h.setBlock(AT.west(), Blocks.STONE);
        h.setBlock(AT.east(2), Blocks.OAK_SLAB);
        h.setBlock(at, Juganism.plenisher);
        var unit = h.getBlockEntity(at, PlenisherEntity.class);
        var menu = (PlenisherMenu)unit.createMenu(38, player.getInventory(), player);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long bucket = 1000L * FluidNetworks.DROPLETS_PER_MB;
        var port = FluidStorage.SIDED.find(h.getLevel(), pos, Direction.UP);
        h.assertTrue(port == unit.tank() && FluidStorage.SIDED.find(h.getLevel(), pos, Direction.DOWN) == null, "Intake above");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.insert(FluidVariant.of(PetroFluids.HEAVY_WATER.source()), bucket, tx) == 0
                    && port.insert(water, bucket * 3, tx) == bucket * 3, "Liquids restricted to ordinary water or lava");
            tx.commit();
        }
        unit.energy().setAmount(10_000);
        h.runAfterDelay(15, () -> {
            h.assertTrue(menu.status() == PlenisherEntity.Status.PROTECTED && menu.energy() == 10_000,
                    "No owner cannot place a source");
            Juganism.plenisher.setPlacedBy(h.getLevel(), pos, h.getBlockState(at), player, ItemStack.EMPTY);
            h.setBlock(at.west(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(31, () -> {
            h.assertTrue(menu.status() == PlenisherEntity.Status.PAUSED && menu.energy() == 10_000, "Redstone pauses filling");
            h.setBlock(at.west(), Blocks.AIR);
        });
        h.runAfterDelay(92, () -> {
            h.assertTrue(menu.status() == PlenisherEntity.Status.DONE && menu.filled() == 2
                    && unit.tank().getAmount() == bucket && menu.energy() == 6000
                    && h.getBlockState(AT).getFluidState().isSource() && h.getBlockState(AT.east()).getFluidState().isSource()
                    && !h.getBlockState(AT.east(2)).getFluidState().isSource(), "Two placements, no waterlogging");
            var saved = unit.saveWithoutMetadata(h.getLevel().registryAccess());
            unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            h.setBlock(AT.east(), Blocks.AIR);
        });
        h.runAfterDelay(106, () -> {
            h.assertTrue(menu.energy() == 6000 && menu.clickMenuButton(player, 0), "A completed scan waits for Rescan after reload");
        });
        h.runAfterDelay(134, () -> {
            h.assertTrue(unit.tank().getAmount() == 0 && menu.filled() == 1 && menu.energy() == 4000
                    && h.getBlockState(AT.east()).getFluidState().isSource(), "Rescan traverses the existing source without charge");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 40)
    public void plenisherChecksPermissionAgainBeforeFinishing(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("tin")) { h.succeed(); return; }
        var player = TestPlayers.survivor(h);
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        h.setBlock(AT, Juganism.plenisher);
        Juganism.plenisher.setPlacedBy(h.getLevel(), pos, h.getBlockState(AT), player, ItemStack.EMPTY);
        var unit = h.getBlockEntity(AT, PlenisherEntity.class);
        long bucket = 1000L * FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            unit.tank().insert(FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA), bucket, tx);
            tx.commit();
        }
        unit.energy().setAmount(10_000);
        var level = h.getLevel();
        var land = io.github.jimbozoomer.jugcraft.finance.LandRegistry.get(level.getServer());
        var book = io.github.jimbozoomer.jugcraft.finance.Ledger.get(level.getServer()).book();
        long key = io.github.jimbozoomer.jugcraft.finance.LandRegistry.keyOf(pos);
        var menu = (PlenisherMenu)unit.createMenu(39, player.getInventory(), player);
        h.runAfterDelay(10, () -> {
            h.assertTrue(menu.progress() > 0, "Cycle started before a change in land ownership");
            land.assign(book, key, book.account(owner.getUUID(), "PlenisherClaim"), 0);
        });
        h.runAfterDelay(24, () -> {
            try {
                h.assertTrue(menu.status() == PlenisherEntity.Status.PROTECTED && h.getBlockState(AT.below()).isAir()
                        && unit.tank().getAmount() == bucket, "New claim prevents a lava placement even after work started");
                h.succeed();
            } finally { land.abandon(owner, book, key, true, 0); }
        });
    }

    @GameTest(structure = ROOM, maxTicks = 105)
    public void pumpFeedsSeparatorAndPersistsPaidWork(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        h.setBlock(AT.below(), Blocks.WATER);
        h.setBlock(AT, Juganism.pump);
        Juganism.pump.setPlacedBy(h.getLevel(), pos, h.getBlockState(AT), player, ItemStack.EMPTY);
        var pump = h.getBlockEntity(AT, PumpEntity.class);
        h.setBlock(AT.above(), Juganism.separator);
        var split = h.getBlockEntity(AT.above(), SeparatorEntity.class);
        var top = FluidStorage.SIDED.find(h.getLevel(), pos, Direction.UP);
        h.assertTrue(top != null && !top.supportsInsertion() && FluidStorage.SIDED.find(h.getLevel(), pos, Direction.DOWN) == null,
                "Top outlet only");
        pump.energy().setAmount(1000);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        h.runAfterDelay(17, () -> {
            h.assertTrue(pump.energy().getAmount() == 0 && pump.output().getAmount() == 0, "Part of a cycle never mints a bucket");
            var saved = pump.saveWithoutMetadata(h.getLevel().registryAccess());
            pump.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            h.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
            pump.energy().setAmount(900);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(pump.energy().getAmount() == 900, "Redstone pauses the cycle");
            h.setBlock(AT.east(), Blocks.AIR);
        });
        h.runAfterDelay(73, () -> {
            h.assertTrue(split.port(Direction.DOWN).getAmount() == 1000*mb && pump.output().getAmount() == 0,
                    "Complete paid cycle ejects one bucket to the separator above");
            h.assertTrue(h.getBlockState(AT.below()).is(Blocks.WATER) && pump.energy().getAmount() == 0,
                    "Renewable water source and exact 1900 JE charge");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void finitePumpSourcesRequireAuthorityAndSpace(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        h.setBlock(AT, Juganism.pump);
        h.setBlock(AT.below(), Blocks.LAVA);
        var pump = h.getBlockEntity(AT, PumpEntity.class);
        pump.energy().setAmount(40_000);
        h.runAfterDelay(25, () -> {
            h.assertTrue(h.getBlockState(AT.below()).is(Blocks.LAVA) && pump.energy().getAmount() == 40_000,
                    "Missing owner cannot destroy a finite source");
            Juganism.pump.setPlacedBy(h.getLevel(), pos, h.getBlockState(AT), player, ItemStack.EMPTY);
        });
        h.runAfterDelay(56, () -> {
            h.assertTrue(h.getBlockState(AT.below()).isAir() && pump.output().getAmount() == 1000L*FluidNetworks.DROPLETS_PER_MB
                    && pump.energy().getAmount() == 38_100, "One source gives one bucket");
            h.setBlock(AT.below(), Blocks.WATER);
        });
        h.runAfterDelay(82, () -> {
            h.assertTrue(pump.energy().getAmount() == 38_100 && pump.output().getResource().getFluid()
                    == net.minecraft.world.level.material.Fluids.LAVA, "Water never overwrites stored lava");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 95)
    public void upgradedPumpStopsAtCapacityAndSkipsWaterloggedBuilds(GameTestHelper h) {
        h.setBlock(AT, Juganism.pump);
        h.setBlock(AT.below(), Blocks.OAK_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true));
        var pump = h.getBlockEntity(AT, PumpEntity.class);
        pump.setItem(0, item("juganism_speed_upgrade", 8));
        pump.setItem(1, item("juganism_energy_upgrade", 8));
        pump.energy().setAmount(100_000);
        h.runAfterDelay(12, () -> {
            h.assertTrue(pump.energy().getAmount() == 100_000 && pump.output().getAmount() == 0, "No waterlogged intake");
            h.setBlock(AT.below(), Blocks.WATER);
        });
        h.runAfterDelay(51, () -> {
            h.assertTrue(pump.energy().getAmount() == 90_000 && pump.output().getAmount() == 10_000L*FluidNetworks.DROPLETS_PER_MB,
                    "Upgraded pump charges only for ten buckets");
            h.succeed();
        });
    }

    private static SeparatorEntity separator(GameTestHelper h) {
        h.setBlock(AT, Juganism.separator.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        return h.getBlockEntity(AT, SeparatorEntity.class);
    }

    @GameTest(structure = ROOM, maxTicks = 122)
    public void separatorFeedsPurificationAndStoresTheHydrogen(GameTestHelper h) {
        var split = separator(h);
        var at = split.getBlockPos();
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var intake = FluidStorage.SIDED.find(h.getLevel(), at, Direction.UP);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var hydrogen = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        h.setBlock(AT.west(2), JugcraftFluids.INSULATED_FLUID_TANK);
        var tank = FluidStorage.SIDED.find(h.getLevel(), at.west(2), Direction.EAST);
        h.setBlock(AT.east(), Juganism.TUBES.getFirst());
        h.setBlock(AT.west(), Juganism.TUBES.getFirst());
        var purifier = place(h, AT.east(2), Station.PURIFIER);
        accelerated(purifier);
        purifier.setItem(0, new ItemStack(Items.RAW_IRON));
        split.setItem(0, item("juganism_speed_upgrade", 2));
        split.energy().setAmount(80_000);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(split.port(Direction.EAST).insert(water, 400*mb, tx) == 0, "Gas ports reject water");
            h.assertTrue(intake.insert(hydrogen, 400*mb, tx) == 0, "Liquid inlet rejects gas");
            h.assertTrue(intake.insert(water, 400*mb, tx) == 400*mb, "Fill separator");
            tx.commit();
        }
        toggleInlet(h, AT.east(), Direction.WEST);
        toggleInlet(h, AT.west(), Direction.EAST);
        h.runAfterDelay(93, () -> {
            h.assertTrue(split.energy().getAmount() == 0 && split.port(Direction.UP).getAmount() == 0, "200 paid splits");
            h.assertTrue(purifier.getItem(1).getCount() == 2 && purifier.stored(Infusion.OXYGEN) == 0,
                    "Tube delivered enough oxygen for two clumps");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(tank.extract(hydrogen, 500*mb, tx) == 400*mb, "Left outlet stores hydrogen");
            }
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void separatorStopsAtomicallyAndPersistsOutletPolicy(GameTestHelper h) {
        var cell = separator(h);
        var player = TestPlayers.survivor(h);
        var pos = cell.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (SeparatorMenu)cell.createMenu(11, player.getInventory(), player);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var input = cell.port(Direction.UP);
        var first = cell.port(Direction.WEST);
        var second = cell.port(Direction.EAST);
        cell.setItem(0, item("juganism_speed_upgrade", 8));
        cell.setItem(1, item("juganism_energy_upgrade", 8));
        cell.energy().setAmount(880_000);
        try (var tx = Transaction.openOuter()) {
            input.insert(FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER), 4000*mb, tx);
            tx.commit();
        }
        h.runAfterDelay(10, () -> {
            h.assertTrue(first.getAmount() == 2400*mb && second.getAmount() == 1200*mb
                    && input.getAmount() == 1600*mb && cell.energy().getAmount() == 400_000,
                    "One blocked outlet stops both without charging JE");
            h.assertTrue(!menu.clickMenuButton(player, 9) && menu.clickMenuButton(player, 0), "Select excess only on left");
            var saved = cell.saveWithoutMetadata(h.getLevel().registryAccess());
            cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            h.assertTrue(input.getAmount() == 1600*mb && cell.energy().getAmount() == 400_000, "Reload power and liquid");
        });
        h.runAfterDelay(32, () -> {
            h.assertTrue(first.getAmount() == 2160*mb && second.getAmount() == 2000*mb
                    && input.getAmount() == 0 && cell.energy().getAmount() == 80_000, "Vent above 90% only");
            h.assertTrue(menu.clickMenuButton(player, 0), "Explicit void toggle");
        });
        h.runAfterDelay(38, () -> {
            h.assertTrue(first.getAmount() == 0 && second.getAmount() == 2000*mb, "Isolated vent");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 35)
    public void brineYieldsSodiumAndChlorineOnlyWithSaltEnabled(GameTestHelper h) {
        var cell = separator(h);
        var brine = FluidVariant.of(PetroFluids.BRINE.source());
        boolean salt = JugcraftConfig.isFeatureEnabled("salt");
        long mb = FluidNetworks.DROPLETS_PER_MB;
        cell.energy().setAmount(4000);
        try (var tx = Transaction.openOuter()) {
            long accepted = cell.port(Direction.NORTH).insert(brine, 103*mb, tx);
            h.assertTrue(accepted == (salt ? 103*mb : 0), "Respect salt switch");
            tx.commit();
        }
        h.runAfterDelay(20, () -> {
            if (salt) {
                h.assertTrue(cell.port(Direction.NORTH).getAmount() == 3*mb && cell.energy().getAmount() == 0, "Exact brine cost");
                try (var tx = Transaction.openOuter()) {
                    h.assertTrue(cell.port(Direction.WEST).extract(FluidVariant.of(PetroFluids.SODIUM.fluid()), 20*mb, tx) == 10*mb
                            && cell.port(Direction.EAST).extract(FluidVariant.of(PetroFluids.CHLORINE.fluid()), 20*mb, tx) == 10*mb,
                            "One of each gas per 10 mB");
                }
            } else h.assertTrue(cell.energy().getAmount() == 4000, "Disabled brine cannot cost JE");
            h.succeed();
        });
    }

    private static void toggleInlet(GameTestHelper h, BlockPos line, Direction side) {
        toggleInlet(h, TestPlayers.survivor(h), line, side);
    }

    private static void toggleInlet(GameTestHelper h, ServerPlayer player, BlockPos line, Direction side) {
        var pos = h.absolutePos(line);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var tool = item("configurator", 1);
        player.setItemInHand(hand, tool);
        var hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(pos).relative(side, .4), Direction.SOUTH, pos, false);
        h.assertTrue(tool.useOn(new net.minecraft.world.item.context.UseOnContext(player, hand, hit)).consumesAction(),
                "Select inlet arm from the side");
    }

    @GameTest(structure = "jugcraft-test:workshop_stack", maxTicks = 390)
    public void oneOreToFourIngotsOnACompleteLine(GameTestHelper h) {
        // Run independent stacks in the same room. A tag pointing to another metal
        // must fail even if the line still delivers the right number of ingots.
        var player = TestPlayers.survivor(h);
        checkOreLine(h, player, new BlockPos(1, 1, 1), new ItemStack(Items.IRON_ORE), new ItemStack(Items.IRON_INGOT));
        checkOreLine(h, player, new BlockPos(1, 1, 4), new ItemStack(Items.DEEPSLATE_GOLD_ORE), new ItemStack(Items.GOLD_INGOT));
        checkOreLine(h, player, new BlockPos(1, 1, 7), new ItemStack(Items.COPPER_ORE), new ItemStack(Items.COPPER_INGOT));
        checkOreLine(h, player, new BlockPos(6, 1, 1), item("deepslate_osmium_ore", 1), item("osmium_ingot", 1));
        if (JugcraftConfig.isFeatureEnabled("tin"))
            checkOreLine(h, player, new BlockPos(6, 1, 4), item("tin_ore", 1), item("tin_ingot", 1));
        if (JugcraftConfig.isFeatureEnabled("lead"))
            checkOreLine(h, player, new BlockPos(6, 1, 7), item("deepslate_lead_ore", 1), item("lead_ingot", 1));
        h.runAfterDelay(332, h::succeed);
    }

    @GameTest(structure = "jugcraft-test:workshop_stack", maxTicks = 600)
    public void sharedSilverOreEntersTheMMLine(GameTestHelper h) {
        var ore = item("silver_ore", 1);
        if (!JugcraftConfig.isFeatureEnabled("silver")) {
            h.assertTrue(!io.github.jimbozoomer.jugcraft.juganism.RefineryRecipes.accepts(ore), "Disabled silver");
            h.succeed();
            return;
        }
        var player = TestPlayers.survivor(h);
        var ingot = item("silver_ingot", 1);
        checkOreLine(h, player, new BlockPos(6, 1, 1), ore, ingot, true);
        checkOreLine(h, player, new BlockPos(6, 1, 4), item("deepslate_silver_ore", 1), ingot);
        var raw = io.github.jimbozoomer.jugcraft.juganism.RefineryRecipes.recipe(h.getLevel(), item("raw_silver", 3), 5);
        var block = io.github.jimbozoomer.jugcraft.juganism.RefineryRecipes.recipe(h.getLevel(), item("raw_silver_block", 1), 5);
        h.assertTrue(raw.input() == 3 && raw.amount() == 10 && block.input() == 1 && block.amount() == 30
                && raw.output() == ingot.getItem() && block.output() == ingot.getItem(), "Silver refinery batches");
        h.runAfterDelay(552, h::succeed);
    }

    @GameTest(structure = "jugcraft-test:workshop_stack", maxTicks = 600)
    public void ironGoldCopperThroughTheSlurryLine(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        checkOreLine(h, player, new BlockPos(6, 1, 1), new ItemStack(Items.DEEPSLATE_IRON_ORE), new ItemStack(Items.IRON_INGOT), true);
        checkOreLine(h, player, new BlockPos(6, 1, 4), new ItemStack(Items.GOLD_ORE), new ItemStack(Items.GOLD_INGOT), true);
        checkOreLine(h, player, new BlockPos(6, 1, 7), new ItemStack(Items.COPPER_ORE), new ItemStack(Items.COPPER_INGOT), true);
        h.runAfterDelay(552, h::succeed);
    }

    @GameTest(structure = "jugcraft-test:workshop_stack", maxTicks = 1550)
    public void ironSlurryLineResumesAfterWaterOutage(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var base = new BlockPos(6, 1, 4);
        checkOreLine(h, player, base, new ItemStack(Items.IRON_ORE), new ItemStack(Items.IRON_INGOT), true);
        var head = base.above(12);
        var chamber = h.getBlockEntity(head.west(4), SlurryEntity.class);
        var washer = h.getBlockEntity(head.west(2), SlurryEntity.class);
        var crystals = h.getBlockEntity(head, SlurryEntity.class);
        var pipe = head.west(2).north();
        h.setBlock(pipe.north(), Juganism.FLUID_TANKS.getFirst());
        h.setBlock(pipe.below(), Blocks.REDSTONE_BLOCK);
        h.setBlock(pipe, Juganism.PIPES.get(1));
        toggleInlet(h, player, pipe, Direction.NORTH);
        var reserve = h.getBlockEntity(pipe.north(), TankEntity.class);
        long mb = FluidNetworks.DROPLETS_PER_MB;

        // Reuse the warm line after the first ore and its accounting checks at ticks 500 and 550.
        // The chamber still has 320,000 JE. Each of the other stages will finish with 100,000 JE.
        h.runAfterDelay(560, () -> {
            washer.energy().setAmount(washer.energy().getAmount() + 500_000);
            crystals.energy().setAmount(1_300_000);
            var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
            var acid = FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid());
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(chamber.port(Direction.WEST).insert(acid, 600*mb + 1, tx) == 600*mb + 1, "Three acid doses");
                h.assertTrue(washer.port(Direction.UP).insert(water, 5_000*mb + 3, tx) == 5_000*mb + 3, "Water for one ore");
                h.assertTrue(reserve.storage.insert(water, 10_000*mb, tx) == 10_000*mb, "Two doses behind the shutoff");
                for (int i = 1; i <= 5; i++) {
                    var pos = base.above(2*i);
                    var unit = h.getBlockEntity(pos, WorkshopEntity.class);
                    long charge = switch (unit.workshop.station) {
                        case INJECTOR -> 1_300_000;
                        case PURIFIER -> 700_000;
                        default -> 100_000;
                    };
                    unit.energy().setAmount(unit.energy().getAmount() + charge);
                    if (i < 4) continue;
                    var tank = h.getBlockEntity(pos.east(2), TankEntity.class);
                    var gas = i == 4 ? PetroFluids.OXYGEN : PetroFluids.HYDROGEN_CHLORIDE;
                    long dose = 3_000*mb + 7;
                    h.assertTrue(tank.storage.insert(FluidVariant.of(gas.fluid()), dose, tx) == dose, "Supply " + gas.id());
                }
                tx.commit();
            }
            chamber.setItem(2, new ItemStack(Items.DEEPSLATE_IRON_ORE, 3));
        });

        // Two observations span multiple inlet and transporter cycles. Restore only the water pipe.
        h.runAfterDelay(950, () -> checkIronStock(h, base, 5));
        h.runAfterDelay(1000, () -> {
            checkIronStock(h, base, 5);
            h.setBlock(pipe.below(), Blocks.AIR);
        });
        h.runAfterDelay(1500, () -> {
            checkIronStock(h, base, 15);
            h.succeed();
        });
    }

    private static void checkIronStock(GameTestHelper h, BlockPos base, int newIngots) {
        int pending = 15 - newIngots;
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var head = base.above(12);
        var chamber = h.getBlockEntity(head.west(4), SlurryEntity.class);
        var washer = h.getBlockEntity(head.west(2), SlurryEntity.class);
        var reserve = h.getBlockEntity(head.west(2).north(2), TankEntity.class);
        var crystals = h.getBlockEntity(head, SlurryEntity.class);
        var bin = h.getBlockEntity(base, BinEntity.class);
        h.assertTrue(bin.sample().is(Items.IRON_INGOT) && bin.count() == 5 + newIngots,
                "Expected " + (5 + newIngots) + " iron ingots including the first batch, got " + bin.count());
        h.assertTrue(chamber.getItem(2).isEmpty() && chamber.energy().getAmount() == 80_000
                && chamber.port(Direction.WEST).amount == 1 && chamber.port(Direction.EAST).amount == 0,
                "Dissolve all three ores once and keep the last acid droplet");
        var dirty = washer.port(Direction.WEST);
        h.assertTrue(dirty.amount == pending * 200 * mb && (pending == 0
                || dirty.variant.equals(FluidVariant.of(PetroFluids.GASES.get("dirty_iron_slurry").fluid()))),
                "Unwashed iron waits in the washer, got " + dirty.amount + " droplets");
        h.assertTrue(reserve.storage.amount == pending * 1_000 * mb && washer.port(Direction.UP).amount == 3
                && washer.port(Direction.EAST).amount == 0 && washer.energy().getAmount() == 100_000 + pending * 40_000,
                "Washing uses 5 mB water and 200 JE per mB of slurry, preserving fractional water");
        h.assertTrue(crystals.getItem(2).isEmpty() && crystals.port(Direction.WEST).amount == 0
                && crystals.energy().getAmount() == 100_000 + pending * 80_000, "Only crystallize washed slurry");
        for (int i = 1; i <= 5; i++) {
            var pos = base.above(2*i);
            var unit = h.getBlockEntity(pos, WorkshopEntity.class);
            var station = unit.workshop.station;
            for (int lane = 0; lane < unit.workshop.lanes; lane++) {
                h.assertTrue(unit.getItem(unit.inputSlot(lane)).isEmpty() && unit.getItem(unit.outputSlot(lane)).isEmpty()
                        && unit.progress(lane) == 0, "No intermediate item or work at " + station + " lane " + lane);
            }
            int price = switch (station) {
                case INJECTOR -> 80_000;
                case PURIFIER -> 40_000;
                default -> 10_000;
            };
            int expected = 100_000 + pending * price;
            h.assertTrue(unit.energy().getAmount() == expected,
                    station + " expected " + expected + " JE, got " + unit.energy().getAmount());
            if (i >= 4) {
                var tank = h.getBlockEntity(pos.east(2), TankEntity.class);
                h.assertTrue(tank.storage.amount == 7 && unit.stored(station.gasFeed()) == pending * 200,
                        "Only whole mB enter " + station + " and each ingot uses 200 mB");
            }
        }
    }

    @GameTest(structure = "jugcraft-test:workshop_stack", maxTicks = 600)
    public void uraniumThroughTheSlurryLine(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var player = TestPlayers.survivor(h);
        checkOreLine(h, player, new BlockPos(6, 1, 1), item("deepslate_uranium_ore", 1), item("uranium_ingot", 1), true);
        h.runAfterDelay(552, h::succeed);
    }

    @GameTest(structure = "jugcraft-test:workshop_stack", maxTicks = 600)
    public void osmiumTinLeadThroughTheSlurryLine(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        checkOreLine(h, player, new BlockPos(6, 1, 1), item("osmium_ore", 1), item("osmium_ingot", 1), true);
        if (JugcraftConfig.isFeatureEnabled("tin"))
            checkOreLine(h, player, new BlockPos(6, 1, 4), item("deepslate_tin_ore", 1), item("tin_ingot", 1), true);
        if (JugcraftConfig.isFeatureEnabled("lead"))
            checkOreLine(h, player, new BlockPos(6, 1, 7), item("lead_ore", 1), item("lead_ingot", 1), true);
        h.runAfterDelay(552, h::succeed);
    }

    @GameTest(structure = ROOM, maxTicks = 120)
    public void oxidizerFeedsInfuserThroughAPressurizedTube(GameTestHelper h) {
        var cell = slurry(h, AT, Juganism.oxidizer);
        var mixer = place(h, AT.east(2), Station.INFUSER);
        accelerated(mixer);
        mixer.setItem(0, new ItemStack(Items.CLAY_BALL));
        h.setBlock(AT.east(), Juganism.TUBES.getFirst());
        toggleInlet(h, AT.east(), Direction.WEST);
        cell.setItem(2, item("bio_fuel", 2));
        h.runAfterDelay(83, () -> {
            h.assertTrue(cell.energy().getAmount() == 320_000 && cell.getItem(2).isEmpty(), "Two oxidation cycles");
            h.assertTrue(mixer.getItem(1).is(Items.SLIME_BALL) && mixer.getItem(0).isEmpty()
                    && mixer.stored(Infusion.BIO) == 0, "Both bio charges were delivered exactly once");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 90)
    public void infuserDistinguishesRecipesByCharge(GameTestHelper h) {
        var soil = place(h, AT, Station.INFUSER);
        accelerated(soil);
        soil.setItem(0, new ItemStack(Items.DIRT, 2));
        soil.setItem(2, new ItemStack(Items.RED_MUSHROOM));
        var metal = place(h, AT.east(2), Station.INFUSER);
        accelerated(metal);
        boolean tin = JugcraftConfig.isFeatureEnabled("tin");
        metal.setItem(0, new ItemStack(Items.COPPER_INGOT, tin ? 4 : 1));
        if (tin) metal.setItem(2, item("tin_dust", 1));
        h.runAfterDelay(8, () -> {
            reload(h, soil);
            soil.setItem(2, item("bio_fuel", 2));
            metal.setItem(2, new ItemStack(Items.REDSTONE));
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(soil.removeItem(1, 1).is(Items.MYCELIUM), "Reload and changing charge preserve the fungi job");
            if (tin) {
                var result = metal.removeItem(1, 4);
                h.assertTrue(result.getCount() == 4 && result.is(item("bronze_ingot", 1).getItem()), "3 copper and tin give 4 bronze");
            }
        });
        h.runAfterDelay(52, () -> {
            h.assertTrue(soil.getItem(1).is(Items.PODZOL) && soil.getItem(0).isEmpty(), "Bio selects podzol");
            h.assertTrue(metal.getItem(1).is(item("infused_alloy", 1).getItem())
                    && metal.getItem(0).isEmpty(), "Redstone selects infused alloy");
            h.succeed();
        });
    }

    private static final BlockPos TOWER = AT.offset(-1, 0, 1);
    private static final BlockPos TOWER_VALVE = TOWER.east();

    private static EvaporationEntity tower(GameTestHelper h) {
        return tower(h, true);
    }

    private static EvaporationEntity tower(GameTestHelper h, boolean solar) {
        h.setTime(6000);
        for (int dx = -1; dx <= 2; dx++) for (int dz = -3; dz <= 0; dz++) for (int dy = -1; dy <= 1; dy++) {
            boolean corner = (dx == -1 || dx == 2) && (dz == 0 || dz == -3);
            var p = TOWER.offset(dx, dy, dz);
            if (dy >= 0 && dx >= 0 && dx <= 1 && dz < 0 && dz > -3) h.setBlock(p, Blocks.AIR);
            else if (solar && corner && dy == 1) {
                var state = Juganism.advancedSolar.defaultBlockState();
                h.setBlock(p, state);
                Juganism.advancedSolar.setPlacedBy(h.getLevel(), h.absolutePos(p), state, null, new ItemStack(Juganism.advancedSolar));
            } else h.setBlock(p, Juganism.evaporationBlock);
        }
        h.setBlock(TOWER_VALVE, Juganism.evaporationValve);
        h.setBlock(TOWER.north(3), Juganism.structuralGlass);
        h.setBlock(TOWER, Juganism.evaporationController.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        return h.getBlockEntity(TOWER, EvaporationEntity.class);
    }

    @GameTest(structure = ROOM, maxTicks = 250)
    public void fuelwoodHeatCrossesConductorAndStopsWhenBroken(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("salt")) { h.succeed(); return; }
        var plant = tower(h, false);
        var valve = h.getBlockEntity(TOWER_VALVE, EvaporationValveEntity.class).port;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var at = TOWER_VALVE.south(3);
        h.setBlock(at, Juganism.fuelwoodHeater);
        var heater = h.getBlockEntity(at, HeaterEntity.class);
        h.setBlock(at.north(), Juganism.CONDUCTORS.get(0));
        h.setBlock(at.north(2), Juganism.CONDUCTORS.get(1));
        heater.setItem(0, new ItemStack(Items.COAL));
        long[] held = {0};
        h.runAfterDelay(25, () -> {
            h.assertTrue(heater.burn() == 0 && !heater.getItem(0).isEmpty(), "Do not ignite at a dry tower");
            h.assertTrue(plant.height() == 3 && plant.activePanels() == 0, "No panels");
            try (var tx = Transaction.openOuter()) {
                long amount = 700_000L * FluidNetworks.DROPLETS_PER_MB;
                h.assertTrue(valve.insert(water, amount, tx) == amount, "Supply a large batch");
                tx.commit();
            }
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(heater.targets() == 1 && heater.delivered() > 0 && plant.temperature() > 310
                    && plant.outputAmount() > 0 && heater.burn() > 0, "Heat flows through two tiers without sunlight");
            h.setBlock(at.north(), Blocks.AIR);
        });
        h.runAfterDelay(112, () -> {
            h.assertTrue(heater.targets() == 0 && heater.delivered() == 0, "Cut a cached route");
            held[0] = heater.burn();
        });
        h.runAfterDelay(143, () -> {
            h.assertTrue(heater.burn() == held[0], "Save the remaining fuel ticks");
            h.setBlock(at.north(), Juganism.CONDUCTORS.get(3));
        });
        h.runAfterDelay(180, () -> {
            h.assertTrue(heater.burn() < held[0] && heater.targets() == 1, "A new line resumes heating");
            h.setBlock(at.east(), Blocks.REDSTONE_BLOCK);
            held[0] = heater.burn();
        });
        h.runAfterDelay(196, () -> {
            h.assertTrue(heater.burn() == held[0] && heater.used() == 0, "Redstone stops fuel consumption");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 160)
    public void resistiveHeaterSettingSurvivesReloadAndPowersValve(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("salt") || !JugcraftConfig.isFeatureEnabled("tin")) {
            h.succeed();
            return;
        }
        var plant = tower(h, false);
        var valve = h.getBlockEntity(TOWER_VALVE, EvaporationValveEntity.class).port;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var at = TOWER_VALVE.south();
        h.setBlock(at, Juganism.resistiveHeater);
        var heater = h.getBlockEntity(at, HeaterEntity.class);
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(at);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (HeaterMenu)heater.createMenu(15, player.getInventory(), player);
        h.assertTrue(menu.electric() && !menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 10),
                "No forged adjustments");
        h.assertTrue(menu.clickMenuButton(player, 8) && heater.setting() == 1100, "100 + 1000 JE/t");
        heater.energy().setAmount(412_345);
        h.assertTrue(menu.clickMenuButton(player, 1) && heater.energy().getAmount() == 412_345, "No loss on downshift");
        var regs = h.getLevel().registryAccess();
        var saved = heater.saveWithFullMetadata(regs);
        h.setBlock(at, Blocks.AIR);
        h.setBlock(at, Juganism.resistiveHeater);
        var restored = h.getBlockEntity(at, HeaterEntity.class);
        restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        h.runAfterDelay(25, () -> {
            h.assertTrue(restored.energy().getAmount() == 412_345 && restored.setting() == 100, "Restore idle and overfull");
            try (var tx = Transaction.openOuter()) {
                long amount = 700_000L * FluidNetworks.DROPLETS_PER_MB;
                h.assertTrue(valve.insert(water, amount, tx) == amount, "Fill plant");
                tx.commit();
            }
        });
        h.runAfterDelay(110, () -> {
            h.assertTrue(restored.used() == 100 && restored.delivered() > 0 && plant.outputAmount() > 0,
                    "Direct heater supplies four dozen ticks of heat");
            h.assertTrue(restored.energy().getAmount() % 100 == 45, "Spend the selected JE");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 530)
    public void thermalPlantWaterThroughToLithiumDust(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("salt")) { h.succeed(); return; }
        var plant = tower(h);
        var valve = h.getBlockEntity(TOWER_VALVE, EvaporationValveEntity.class).port;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var brine = FluidVariant.of(PetroFluids.BRINE.source());
        var lithium = FluidVariant.of(PetroFluids.LITHIUM.source());
        var vapor = FluidVariant.of(PetroFluids.GASES.get("lithium_vapor").fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        h.runAfterDelay(25, () -> {
            h.assertTrue(plant.height() == 3 && plant.inputLimit() == 768000*mb && plant.activePanels() == 4,
                    "4x4x3 tower, four exposed panels: " + plant.status() + " " + plant.activePanels());
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.insert(water, 10000*mb, tx) == 10000*mb, "Accept 10 buckets");
                h.assertTrue(valve.insert(brine, mb, tx) == 0 && valve.extract(water, mb, tx) == 0, "No mixing or backflow");
                tx.commit();
            }
        });
        h.runAfterDelay(265, () -> {
            h.assertTrue(plant.outputAmount() == 1000*mb && plant.feedAmount() == 0,
                    "10 buckets of water produce one of brine: " + plant.outputAmount()/mb + " " + plant.status());
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.extract(brine, 1000*mb, tx) == 1000*mb, "One bucket brine");
                if (JugcraftConfig.isFeatureEnabled("lithium"))
                    h.assertTrue(valve.insert(brine, 1000*mb, tx) == 1000*mb, "Brine is a valid second feed");
                else h.assertTrue(valve.insert(brine, mb, tx) == 0, "Respect lithium switch");
                tx.commit();
            }
        });
        var rotary = processor(h, AT.east(4), true);
        rotary.setItem(0, item("juganism_speed_upgrade", 5));
        rotary.energy().setAmount(5000);
        var crystal = slurry(h, AT.east(4).south(2), Juganism.crystallizer);
        if (!JugcraftConfig.isFeatureEnabled("lithium")) { h.runAfterDelay(270, h::succeed); return; }
        h.runAfterDelay(310, () -> {
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.extract(lithium, 101*mb, tx) == 100*mb && plant.feedAmount() == 0,
                        "One bucket of brine yields 100 mB of lithium");
                h.assertTrue(rotary.port(Direction.EAST).insert(lithium, 100*mb, tx) == 100*mb, "Rotary liquid input");
                tx.commit();
            }
        });
        h.runAfterDelay(340, () -> {
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(rotary.port(Direction.WEST).extract(vapor, 101*mb, tx) == 100*mb, "100 mB vapor, 5000 JE");
                h.assertTrue(crystal.port(Direction.WEST).insert(vapor, 100*mb, tx) == 100*mb, "Crystallizer accepts vapor");
                tx.commit();
            }
        });
        h.runAfterDelay(375, () -> {
            h.assertTrue(crystal.getItem(2).is(item("lithium_dust", 1).getItem())
                    && crystal.getItem(2).getCount() == 1 && rotary.energy().getAmount() == 0, "One lithium dust");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 240)
    public void thermalPlantLocksOnDamageAndKeepsBothLiquids(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("salt")) { h.succeed(); return; }
        var plant = tower(h);
        var valve = h.getBlockEntity(TOWER_VALVE, EvaporationValveEntity.class).port;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        h.runAfterDelay(10, () -> {
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.insert(water, 800000*mb, tx) == 768000*mb, "Limit by tower height");
            }
            h.assertTrue(plant.feedAmount() == 0, "Cancelled transfer leaves an empty tank");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.insert(water, 300000*mb+7, tx) == 300000*mb+7, "Keep sub-mB quantities");
                tx.commit();
            }
        });
        long[] held = new long[2];
        h.runAfterDelay(85, () -> {
            held[0] = plant.feedAmount();
            held[1] = plant.outputAmount();
            h.assertTrue(held[1] > 0 && held[0] + 10*held[1] == 300000*mb+7, "Balanced tower");
            h.setBlock(TOWER.north(3), Blocks.AIR);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.insert(water, mb, tx) == 0, "Old pipe view closes at once");
            }
        });
        h.runAfterDelay(105, () -> {
            h.assertTrue(plant.height() == 0 && plant.feedAmount() == held[0] && plant.outputAmount() == held[1],
                    "Broken wall stops production");
            h.setBlock(TOWER.south(), Blocks.REDSTONE_BLOCK);
            h.setBlock(TOWER.north(3), Juganism.structuralGlass);
            for (int dx = -2; dx <= 3; dx++) for (int dz = -4; dz <= 1; dz++)
                h.setBlock(TOWER.offset(dx,4,dz), Blocks.STONE);
        });
        h.runAfterDelay(155, () -> {
            h.assertTrue(plant.height() == 3 && plant.activePanels() == 0 && plant.status() == EvaporationEntity.State.PAUSED
                    && plant.feedAmount() == held[0], "Reform under cover and pause");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.extract(water, 7, tx) == 7, "Drain residue while paused");
            }
            var regs = h.getLevel().registryAccess();
            var saved = plant.saveWithoutMetadata(regs);
            plant.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
            var drop = net.minecraft.world.level.block.Block.getDrops(plant.getBlockState(), h.getLevel(), plant.getBlockPos(),
                    plant, TestPlayers.survivor(h), new ItemStack(Items.DIAMOND_PICKAXE)).getFirst();
            h.setBlock(TOWER, Blocks.AIR);
            h.setBlock(TOWER, Juganism.evaporationController);
            var placed = h.getBlockEntity(TOWER, EvaporationEntity.class);
            placed.applyComponentsFromItemStack(drop);
            h.assertTrue(placed.feedAmount() == held[0] && placed.outputAmount() == held[1], "Save and carry both liquids");
        });
        h.runAfterDelay(162, () -> {
            var controller = Juganism.evaporationController.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            h.setBlock(TOWER, controller);
            var large = new ItemStack(Juganism.evaporationController);
            large.set(Juganism.evaporationFeed, new StoredFluid(water, 900000*mb));
            h.getBlockEntity(TOWER, EvaporationEntity.class).applyComponentsFromItemStack(large);
        });
        h.runAfterDelay(176, () -> {
            var placed = h.getBlockEntity(TOWER, EvaporationEntity.class);
            h.assertTrue(placed.height() == 3 && placed.feedAmount() == 900000*mb, "Smaller tower keeps the entire feed: " + placed.height() + " " + placed.feedAmount() + " " + placed.status());
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(valve.extract(water, 900000*mb, tx) == 900000*mb, "Overfill drains");
                tx.commit();
            }
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void pigmentsTravelFromFlowerThroughMixerToNamedBanner(GameTestHelper h) {
        var extractor = slurry(h, AT, Juganism.pigmentExtractor);
        var painter = slurry(h, AT.east(4), Juganism.paintingMachine);
        var middle = AT.east(2);
        h.setBlock(middle, Juganism.pigmentMixer.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var mixer = h.getBlockEntity(middle, GasProcessEntity.class);
        mixer.setItem(0, item("juganism_speed_upgrade", 8));
        mixer.energy().setAmount(25_600);
        extractor.setItem(2, new ItemStack(Items.CORNFLOWER));
        var blue = FluidVariant.of(PetroFluids.GASES.get("pigment_blue").fluid());
        var red = FluidVariant.of(PetroFluids.GASES.get("pigment_red").fluid());
        var purple = FluidVariant.of(PetroFluids.GASES.get("pigment_purple").fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var banner = new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("minecraft:white_banner")));
        var layers = new net.minecraft.world.level.block.entity.BannerPatternLayers.Builder().addIfRegistered(
                h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN),
                net.minecraft.world.level.block.entity.BannerPatterns.CROSS, net.minecraft.world.item.DyeColor.YELLOW).build();
        h.assertTrue(!layers.layers().isEmpty(), "Pattern present");
        var name = net.minecraft.network.chat.Component.literal("Ranch flag");
        banner.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, name);
        banner.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, layers);
        var target = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("minecraft:purple_banner"));
        painter.setItem(2, banner);
        painter.setItem(3, new ItemStack(target));
        h.runAfterDelay(18, () -> {
            var dye = extractor.port(Direction.EAST);
            h.assertTrue(dye.amount == 768*mb && extractor.getItem(2).isEmpty(), "One cornflower gives three dye portions");
            h.assertTrue(extractor.port(Direction.WEST) == null && painter.port(Direction.EAST) == null, "Fixed color ports");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(mixer.port(Direction.WEST).insert(FluidVariant.of(PetroFluids.HYDROGEN.fluid()), mb, tx) == 0,
                        "No chemical recipes in pigment mixer");
                h.assertTrue(dye.extract(blue, 128*mb, tx) == 128*mb
                        && mixer.port(Direction.WEST).insert(red, 128*mb, tx) == 128*mb
                        && mixer.port(Direction.EAST).insert(blue, 128*mb, tx) == 128*mb, "Accept the reverse order");
                tx.commit();
            }
        });
        h.runAfterDelay(35, () -> {
            var out = mixer.port(Direction.UP);
            h.assertTrue(out.getAmount() == 256*mb && mixer.energy().getAmount() == 0, "Two pigments per 200 JE");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(out.extract(purple, 256*mb, tx) == 256*mb
                        && painter.port(Direction.WEST).insert(purple, 256*mb, tx) == 256*mb, "Move mixed color");
                tx.commit();
            }
        });
        h.runAfterDelay(42, () -> {
            h.assertTrue(painter.energy().getAmount() == 400_000 && painter.port(Direction.WEST).amount == 256*mb,
                    "A plain banner cannot stack with a patterned banner");
            painter.removeItem(3, 1);
        });
        h.runAfterDelay(71, () -> {
            var result = painter.getItem(3);
            h.assertTrue(result.is(target) && layers.equals(result.get(net.minecraft.core.component.DataComponents.BANNER_PATTERNS))
                    && name.equals(result.getHoverName()), "Recolor the base without erasing patterns or names");
            h.assertTrue(painter.port(Direction.WEST).amount == 0 && painter.energy().getAmount() == 380_000
                    && painter.getItem(2).isEmpty(), "Debit pigment and energy once");
            painter.setItem(2, painter.removeItem(3, 1));
            try (var tx = Transaction.openOuter()) {
                painter.port(Direction.WEST).insert(purple, 256*mb, tx);
                tx.commit();
            }
        });
        h.runAfterDelay(82, () -> {
            h.assertTrue(painter.energy().getAmount() == 380_000 && painter.port(Direction.WEST).amount == 256*mb,
                    "Never repaint the current color");
            h.succeed();
        });
    }

    private static SlurryEntity slurry(GameTestHelper h, BlockPos pos, SlurryBlock block) {
        h.setBlock(pos, block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var cell = h.getBlockEntity(pos, SlurryEntity.class);
        cell.setItem(0, item("juganism_speed_upgrade", 8));
        cell.setItem(1, item("juganism_energy_upgrade", 8));
        cell.energy().setAmount(400_000);
        return cell;
    }

    @GameTest(structure = ROOM, maxTicks = 135)
    public void reactionChamberMakesPolymerFromBioFuel(GameTestHelper h) {
        var cube = cube(h, 4, Direction.EAST);
        cube.energy().setAmount(300_000);
        var cell = slurry(h, AT.east(), Juganism.reactionChamber);
        cell.energy().setAmount(0);
        var player = TestPlayers.survivor(h);
        var pos = cell.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (SlurryMenu)cell.createMenu(6, player.getInventory(), player);
        var gas = cell.port(Direction.WEST);
        var liquid = cell.port(Direction.NORTH);
        var out = cell.port(Direction.EAST);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        var hydrogen = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        var ethene = FluidVariant.of(PetroFluids.ETHYLENE.fluid());
        var condensed = FluidVariant.of(PetroFluids.LIQUID_ETHENE.source());
        var rotary = processor(h, AT.east(3), true);
        var panel = (GasProcessMenu)rotary.createMenu(9, player.getInventory(), player);
        h.assertTrue(panel.clickMenuButton(player, 0) && panel.condense(), "Select liquid output");
        rotary.setItem(0, item("juganism_speed_upgrade", 5));
        rotary.energy().setAmount(2500);
        h.assertTrue(!menu.getSlot(3).mayPlace(item("bio_fuel", 1)) && cell.port(Direction.UP) == null,
                "Output rejects insertion, top is for items");
        menu.getSlot(4).set(item("bio_fuel", 2));
        h.assertTrue(menu.quickMoveStack(player, 4).getCount() == 2, "Two bio fuel enter ingredient slot");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(gas.insert(water, mb, tx) == 0 && liquid.insert(hydrogen, mb, tx) == 0, "Separate feeds");
            h.assertTrue(gas.insert(hydrogen, 100*mb, tx) == 100*mb && liquid.insert(water, 10*mb, tx) == 10*mb, "Feed");
            tx.commit();
        }
        h.runAfterDelay(6, () -> {
            h.assertTrue(menu.progress() > 0 && menu.progress() < 1000, "In flight");
            var saved = cell.saveWithoutMetadata(h.getLevel().registryAccess());
            cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(cell.getItem(2).isEmpty() && cell.getItem(3).is(item("substrate", 1).getItem())
                    && gas.amount == 0 && liquid.amount == 0 && out.amount == 100*mb, "Substrate and ethylene together");
            h.assertTrue(cell.energy().getAmount() + cube.energy().getAmount() == 299_500, "One payment after reload");
            try (var tx = Transaction.openOuter()) {
                var rotaryIn = rotary.port(Direction.WEST);
                h.assertTrue(out.extract(ethene, 50*mb, tx) == 50*mb && rotaryIn.insert(ethene, 50*mb, tx) == 50*mb,
                        "Move half the gas");
                tx.commit();
            }
            cell.setItem(2, cell.removeItem(3, 1));
        });
        h.runAfterDelay(42, () -> {
            var rotaryOut = rotary.port(Direction.EAST);
            h.assertTrue(rotaryOut.getAmount() == 50*mb && rotary.energy().getAmount() == 0, "One to one condensation");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(rotaryOut.extract(condensed, 50*mb, tx) == 50*mb && liquid.insert(condensed, 50*mb, tx) == 50*mb
                        && gas.insert(oxygen, 10*mb, tx) == 10*mb, "Supply liquid ethene and oxygen");
                tx.commit();
            }
        });
        h.runAfterDelay(81, () -> {
            h.assertTrue(cell.getItem(3).is(item("hdpe_pellets", 1).getItem()) && cell.getItem(3).getCount() == 1
                    && out.amount == 50*mb && gas.amount == 0 && liquid.amount == 0, "Existing polymer and spare ethylene");
            h.assertTrue(cell.energy().getAmount() + cube.energy().getAmount() == 239_200,
                    "Six upgraded ticks at 10,050 JE/t");
            h.assertTrue(cell.canTakeItemThroughFace(3, cell.getItem(3), Direction.DOWN), "Extract pellet underneath");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 220)
    public void reactionChamberChecksBothOutletsBeforeSpending(GameTestHelper h) {
        var cube = cube(h, 4, Direction.EAST);
        cube.energy().setAmount(300_000);
        var cell = slurry(h, AT.east(), Juganism.reactionChamber);
        cell.energy().setAmount(0);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var gas = cell.port(Direction.WEST);
        var liquid = cell.port(Direction.NORTH);
        var out = cell.port(Direction.EAST);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var ethene = FluidVariant.of(PetroFluids.ETHYLENE.fluid());
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        cell.setItem(2, item("substrate", 1));
        cell.setItem(3, item("substrate", 57));
        try (var tx = Transaction.openOuter()) {
            gas.insert(ethene, 100*mb+1, tx);
            liquid.insert(water, 200*mb+3, tx);
            tx.commit();
        }
        h.runAfterDelay(18, () -> {
            h.assertTrue(cube.energy().getAmount() + cell.energy().getAmount() == 300_000 && gas.amount == 100*mb+1,
                    "Need room for eight, not one");
            cell.removeItem(3, 1);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(cell.getItem(3).getCount() == 64 && gas.amount == 1 && liquid.amount == 3 && out.amount == 10*mb,
                    "Exact outputs and residue");
            try (var tx = Transaction.openOuter()) {
                gas.extract(ethene, 1, tx);
                gas.insert(oxygen, 25*mb, tx);
                liquid.insert(water, 25*mb, tx);
                tx.commit();
            }
            cell.setItem(2, item("sawdust", 8));
        });
        h.runAfterDelay(110, () -> {
            h.assertTrue(cube.energy().getAmount() + cell.energy().getAmount() == 218_000 && gas.amount == 25*mb,
                    "Incompatible gas blocks gasification before first payment");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(out.extract(oxygen, 10*mb, tx) == 10*mb, "Drain oxygen");
                tx.commit();
            }
        });
        h.runAfterDelay(144, () -> {
            h.assertTrue(cell.getItem(3).getCount() == 64 && cell.getItem(2).isEmpty() && out.amount == 25*mb
                    && out.variant.equals(FluidVariant.of(PetroFluids.HYDROGEN.fluid())), "Gas-only batch leaves items alone");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void sulfurDosesMustFit(GameTestHelper h) {
        var cell = slurry(h, AT, Juganism.dissolution);
        var player = TestPlayers.survivor(h);
        var pos = cell.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (SlurryMenu)cell.createMenu(6, player.getInventory(), player);
        var inlet = cell.port(Direction.WEST);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var dust = item("sulfur_dust", 8);
        menu.setCarried(dust);
        if (!JugcraftConfig.isFeatureEnabled("sulfur")) {
            h.assertTrue(!menu.clickMenuButton(player, SlurryMenu.ADD_SULFUR) && dust.getCount() == 8, "Sulfur disabled");
            h.succeed();
            return;
        }
        dust.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keep"));
        h.assertTrue(!menu.clickMenuButton(player, SlurryMenu.ADD_SULFUR) && inlet.getAmount() == 0, "Keep named dust");
        dust.remove(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        h.assertTrue(menu.clickMenuButton(player, SlurryMenu.ADD_ONE_SULFUR) && dust.getCount() == 7
                && inlet.getAmount() == 2*mb, "Use one dust");
        var acid = FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid());
        try (var tx = Transaction.openOuter()) {
            long supply = inlet.getCapacity() - 8 * mb - 1;
            h.assertTrue(inlet.insert(acid, supply, tx) == supply, "Leave 6 mB plus a droplet");
            tx.commit();
        }
        h.assertTrue(menu.clickMenuButton(player, SlurryMenu.ADD_SULFUR) && dust.getCount() == 4
                && !menu.clickMenuButton(player, SlurryMenu.ADD_ONE_SULFUR)
                && inlet.getAmount() == inlet.getCapacity() - 1, "Only three whole doses fit");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void dissolvingRawMaterialPaysOnlyForWholeBatches(GameTestHelper h) {
        var cell = slurry(h, AT, Juganism.dissolution);
        var player = TestPlayers.survivor(h);
        var pos = cell.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (SlurryMenu)cell.createMenu(6, player.getInventory(), player);
        var inlet = cell.port(Direction.WEST);
        var output = cell.port(Direction.EAST);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var acid = FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid());
        var iron = FluidVariant.of(PetroFluids.GASES.get("dirty_iron_slurry").fluid());
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(inlet.insert(iron, mb, tx) == 0 && output.insert(iron, mb, tx) == 0, "Input and output separation");
            h.assertTrue(inlet.insert(acid, 800*mb+7, tx) == 800*mb+7, "Accept acid and partial mB");
            tx.commit();
        }
        h.assertTrue(cell.canPlaceItemThroughFace(2, new ItemStack(Items.RAW_IRON), Direction.UP)
                && !cell.canPlaceItemThroughFace(2, new ItemStack(Items.RAW_IRON), Direction.DOWN)
                && !cell.canPlaceItemThroughFace(0, item("juganism_speed_upgrade", 1), Direction.UP), "Only feed from above");
        menu.getSlot(3).set(new ItemStack(Items.DIRT));
        h.assertTrue(menu.quickMoveStack(player, 3).isEmpty(), "Reject dirt");
        menu.getSlot(3).set(new ItemStack(Items.RAW_IRON, 2));
        h.assertTrue(menu.quickMoveStack(player, 3).getCount() == 2, "Two raw iron");
        h.runAfterDelay(5, () -> {
            h.assertTrue(cell.energy().getAmount() == 400_000 && menu.status() == SlurryEntity.Status.MORE,
                    "Wait for a complete batch");
            cell.setItem(2, new ItemStack(Items.RAW_IRON, 3));
            cell.energy().setAmount(40_000);
        });
        h.runAfterDelay(19, () -> {
            h.assertTrue(cell.energy().getAmount() == 0 && menu.progress() == 500 && inlet.amount == 800*mb+7,
                    "Pause with all inputs and half of work paid");
            var saved = cell.saveWithoutMetadata(h.getLevel().registryAccess());
            cell.setItem(2, ItemStack.EMPTY);
            cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
            h.assertTrue(menu.progress() == 500 && cell.getItem(2).getCount() == 3, "Restore job");
            cell.energy().setAmount(300_000);
        });
        h.runAfterDelay(32, () -> {
            h.assertTrue(output.variant.equals(iron) && output.amount == 2000*mb && inlet.amount == 600*mb+7
                    && cell.getItem(2).isEmpty() && cell.energy().getAmount() == 260_000, "Three raw iron yield");
            cell.setItem(2, new ItemStack(Items.RAW_GOLD_BLOCK));
        });
        h.runAfterDelay(38, () -> {
            h.assertTrue(menu.status() == SlurryEntity.Status.DRAIN && cell.energy().getAmount() == 260_000,
                    "Do not mix metals or charge before the outlet clears");
            cell.setItem(2, new ItemStack(Items.RAW_IRON_BLOCK));
        });
        h.runAfterDelay(61, () -> {
            h.assertTrue(output.amount == 8000*mb && inlet.amount == 200*mb+7 && cell.energy().getAmount() == 180_000,
                    "One raw storage block adds 6,000 mB and needs 400 mB of acid");
            cell.setItem(2, new ItemStack(Items.IRON_ORE));
        });
        h.runAfterDelay(71, () -> {
            h.assertTrue(menu.progress() > 0, "Started ore");
            cell.setItem(2, new ItemStack(Items.GOLD_ORE));
        });
        h.runAfterDelay(74, () -> {
            h.assertTrue(menu.progress() == 0 && output.amount == 8000*mb, "No progress transfer on metal change");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 54)
    public void washerAndCrystallizerKeepResiduesWhenBlocked(GameTestHelper h) {
        var washer = slurry(h, AT, Juganism.washer);
        var crystal = slurry(h, AT.east(2), Juganism.crystallizer);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var dirty = FluidVariant.of(PetroFluids.GASES.get("dirty_iron_slurry").fluid());
        var clean = FluidVariant.of(PetroFluids.GASES.get("clean_iron_slurry").fluid());
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var feed = washer.port(Direction.WEST);
        var inlet = crystal.port(Direction.WEST);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(washer.port(Direction.UP).insert(dirty, mb, tx) == 0 && feed.insert(water, mb, tx) == 0
                    && inlet.insert(dirty, mb, tx) == 0, "Only correct inputs");
            h.assertTrue(washer.port(Direction.NORTH).insert(water, 509*mb, tx) == 509*mb, "Rear water feed");
            feed.insert(dirty, 200*mb+5, tx);
            inlet.insert(clean, 200*mb+3, tx);
            tx.commit();
        }
        crystal.setItem(2, item("iron_crystal", 64));
        h.runAfterDelay(6, () -> {
            h.assertTrue(crystal.energy().getAmount() == 400_000 && inlet.amount == 200*mb+3,
                    "Full crystal output does not take slurry or JE");
            h.assertTrue(washer.energy().getAmount() == 379_800 && washer.port(Direction.UP).amount == 4*mb
                    && feed.amount == 99*mb+5 && washer.port(Direction.EAST).amount == 101*mb, "Water-limited wash");
            crystal.setItem(2, item("iron_crystal", 63));
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(inlet.amount == 3 && crystal.getItem(2).getCount() == 64
                    && crystal.energy().getAmount() == 320_000, "One crystal without rounding away the last droplets");
            h.succeed();
        });
    }

    private static void oreHead(GameTestHelper h, ServerPlayer player, BlockPos pos, ItemStack ore) {
        var crystals = slurry(h, pos, Juganism.crystallizer);
        var washer = slurry(h, pos.west(2), Juganism.washer);
        var chamber = slurry(h, pos.west(4), Juganism.dissolution);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            var acid = FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid());
            var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
            h.assertTrue(chamber.port(Direction.WEST).insert(acid, 200*mb, tx) == 200*mb, "Acid dose");
            h.assertTrue(washer.port(Direction.UP).insert(water, 5000*mb, tx) == 5000*mb, "Water dose");
            tx.commit();
        }
        for (var pipe : List.of(pos.west(), pos.west(3))) {
            h.setBlock(pipe, Juganism.TUBES.getFirst());
            toggleInlet(h, player, pipe, Direction.WEST);
        }
        h.setBlock(pos.below(), Juganism.TRANSPORTERS.getLast());
        toggleInlet(h, player, pos.below(), Direction.UP);
        chamber.setItem(2, ore);
        h.runAfterDelay(500, () -> {
            h.assertTrue(chamber.energy().getAmount() == 320_000 && chamber.getItem(2).isEmpty(), "One dissolve");
            h.assertTrue(washer.energy().getAmount() == 200_000 && washer.port(Direction.UP).amount == 0, "1,000 washes");
            h.assertTrue(crystals.energy().getAmount() == 0 && crystals.getItem(2).isEmpty(), "Five crystals exported");
            for (var machine : List.of(chamber, washer, crystals)) {
                var right = machine.port(Direction.EAST);
                h.assertTrue(machine.port(Direction.WEST).amount == 0 && (right == null || right.amount == 0), "Exact slurry yield");
            }
        });
    }

    private static void checkOreLine(GameTestHelper h, ServerPlayer player, BlockPos base, ItemStack ore, ItemStack ingot) {
        checkOreLine(h, player, base, ore, ingot, false);
    }

    private static void checkOreLine(GameTestHelper h, ServerPlayer player, BlockPos base, ItemStack ore, ItemStack ingot, boolean five) {
        var stations = List.of(Station.SMELTER, Station.CHAMBER, Station.CRUSHER, Station.PURIFIER, Station.INJECTOR);
        var units = new java.util.ArrayList<WorkshopEntity>();
        h.setBlock(base, Juganism.BINS.getFirst());
        var bin = h.getBlockEntity(base, BinEntity.class);
        for (int i = 0; i < stations.size(); i++) {
            var pos = base.above(2*i + 2);
            h.setBlock(pos, stations.get(i).tier(2));
            var unit = h.getBlockEntity(pos, WorkshopEntity.class);
            accelerated(unit);
            unit.energy().setAmount(five && i == 4 ? 400_000 : 200_000);
            units.add(unit);
            h.setBlock(pos.below(), Juganism.TRANSPORTERS.getLast());
            toggleInlet(h, player, pos.below(), Direction.UP);
            if (i < 3) continue;
            h.setBlock(pos.east(2), Juganism.CHEMICAL_TANKS.getFirst());
            h.setBlock(pos.east(), Juganism.TUBES.getFirst());
            var gas = i == 3 ? PetroFluids.OXYGEN : PetroFluids.HYDROGEN_CHLORIDE;
            var source = h.getBlockEntity(pos.east(2), TankEntity.class);
            try (var tx = Transaction.openOuter()) {
                long needed = FluidNetworks.DROPLETS_PER_MB * (five ? 1000 : i == 3 ? 800 : 200);
                h.assertTrue(source.storage.insert(FluidVariant.of(gas.fluid()), needed, tx) == needed, "Charge " + gas.id());
                tx.commit();
            }
            toggleInlet(h, player, pos.east(), Direction.EAST);
        }
        if (five) oreHead(h, player, base.above(12), ore);
        else units.getLast().setItem(0, ore);
        h.runAfterDelay(five ? 550 : 330, () -> {
            int ingots = five ? 5 : 4;
            h.assertTrue(bin.count() == ingots && bin.sample().is(ingot.getItem()),
                     "Expected " + ingots + " " + ingot.getItem() + ", got " + bin.count() + " of " + bin.sample());
            for (int i = 0; i < units.size(); i++) {
                var unit = units.get(i);
                for (int lane = 0; lane < 5; lane++) {
                    h.assertTrue(unit.getItem(unit.inputSlot(lane)).isEmpty()
                            && unit.getItem(unit.outputSlot(lane)).isEmpty(), "Line must clear at " + stations.get(i));
                }
                int spent = switch (stations.get(i)) {
                    case PURIFIER -> 40_000 * ingots;
                    case INJECTOR -> five ? 400_000 : 80_000;
                    default -> 10_000 * ingots;
                };
                h.assertTrue(unit.energy().getAmount() == (five && i == 4 ? 400_000 : 200_000) - spent, "JE paid at " + stations.get(i));
                if (i >= 3) {
                    var tank = h.getBlockEntity(base.above(2*i + 2).east(2), TankEntity.class);
                    h.assertTrue(tank.storage.amount == 0 && unit.stored(stations.get(i).gasFeed()) == 0, "Exact gas charge");
                }
            }
        });
    }

    @GameTest(structure = ROOM, maxTicks = 98)
    public void configuredTransporterRespectsPowerAndFullBins(GameTestHelper h) {
        var unit = factory(h, Station.CRUSHER, 1);
        unit.setItem(unit.inputSlot(0), new ItemStack(Items.IRON_INGOT, 4));
        unit.setItem(unit.outputSlot(0), new ItemStack(Items.COPPER_INGOT, 19));
        var line = AT.below();
        h.setBlock(line, Juganism.TRANSPORTERS.getLast());
        h.setBlock(line.east(), Juganism.TRANSPORTERS.get(1));
        h.setBlock(line.east(2), Juganism.BINS.getFirst());
        var bin = h.getBlockEntity(line.east(2), BinEntity.class);
        var inlet = ItemStorage.SIDED.find(h.getLevel(), bin.getBlockPos(), Direction.WEST);
        var copper = ItemVariant.of(Items.COPPER_INGOT);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(inlet.insert(copper, 4093, tx) == 4093, "Fill all but three spots");
            tx.commit();
        }
        h.setBlock(line.north(), Blocks.REDSTONE_BLOCK);
        toggleInlet(h, line, Direction.UP);
        h.runAfterDelay(18, () -> {
            h.assertTrue(bin.count() == 4093, "Powered inlet must pause");
            h.setBlock(line.north(), Blocks.AIR);
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(bin.count() == 4096 && unit.getItem(unit.outputSlot(0)).getCount() == 16,
                    "Transport exactly the space available");
            toggleInlet(h, line, Direction.UP);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(inlet.extract(copper, 16, tx) == 16, "Make room");
                tx.commit();
            }
        });
        h.runAfterDelay(64, () -> {
            h.assertTrue(bin.count() == 4080, "Selecting the same arm disables extraction");
            toggleInlet(h, line, Direction.UP);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(bin.count() == 4096 && unit.getItem(unit.outputSlot(0)).isEmpty(), "Resume after clearing");
            // Iron now has a crushing job. The unpowered factory can sort the inputs across all three lanes.
            int iron = 0;
            for (int i = 0; i < unit.workshop.lanes; i++) {
                var input = unit.getItem(unit.inputSlot(i));
                h.assertTrue(input.is(Items.IRON_INGOT), "Auto-sort split the iron across usable lanes");
                iron += input.getCount();
            }
            h.assertTrue(iron == 4, "Never draw factory inputs");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 25)
    public void pipeArmsMatchTheMediumEvenWhenPortsAreEmpty(GameTestHelper h) {
        separator(h);
        var east = net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST;
        var west = net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST;
        var south = net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH;
        var north = net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH;
        h.setBlock(AT.west(), Juganism.PIPES.getFirst());
        h.setBlock(AT.east(), Juganism.TUBES.getFirst());
        h.setBlock(AT.north(), Juganism.PIPES.getFirst());
        h.setBlock(AT.south(), Juganism.TUBES.getFirst());
        h.setBlock(AT.east(2), Juganism.FLUID_TANKS.getFirst());
        h.setBlock(AT.west(2), Juganism.CHEMICAL_TANKS.getFirst());
        h.runAfterDelay(5, () -> {
            h.assertTrue(!h.getBlockState(AT.west()).getValue(east) && h.getBlockState(AT.east()).getValue(west),
                    "Only tubes should connect to the separator outlets");
            h.assertTrue(h.getBlockState(AT.north()).getValue(south) && !h.getBlockState(AT.south()).getValue(north),
                    "Only mechanical pipes should connect to the water inlet");
            h.assertTrue(!h.getBlockState(AT.east()).getValue(east) && !h.getBlockState(AT.west()).getValue(west),
                    "Hide arms to incompatible empty tanks");
            h.setBlock(AT.east(2), Juganism.CHEMICAL_TANKS.getFirst());
            h.setBlock(AT.west(2), Juganism.FLUID_TANKS.getFirst());
        });
        h.runAfterDelay(12, () -> {
            h.assertTrue(h.getBlockState(AT.east()).getValue(east) && h.getBlockState(AT.west()).getValue(west),
                    "Expose both arms when compatible tanks replace them");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 58)
    public void mechanicalPipesAndPressurizedTubesKeepSeparateContents(GameTestHelper h) {
        var level = h.getLevel();
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var gas = FluidVariant.of(PetroFluids.METHANE.fluid());
        var liquid = FluidVariant.of(PetroFluids.BIOETHANOL.source());
        for (int i = 0; i < 4; i++) {
            var pos = AT.south(i * 2);
            h.setBlock(pos, JugcraftFluids.INSULATED_FLUID_TANK);
            h.setBlock(pos.east(3), JugcraftFluids.INSULATED_FLUID_TANK);
            var lines = i % 2 == 0 ? Juganism.TUBES : Juganism.PIPES;
            h.setBlock(pos.east(), lines.get(i));
            h.setBlock(pos.east(2), lines.get(3-i));
            var source = FluidStorage.SIDED.find(level, h.absolutePos(pos), Direction.EAST);
            var sink = FluidStorage.SIDED.find(level, h.absolutePos(pos.east(3)), Direction.WEST);
            var kind = i < 2 ? gas : liquid;
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(source.insert(kind, 1537*mb, tx) == 1537*mb, "Seed tank");
                tx.commit();
            }
            toggleInlet(h, pos.east(), Direction.WEST);
            final boolean compatible = i == 0 || i == 3;
            h.runAfterDelay(48, () -> {
                try (var tx = Transaction.openOuter()) {
                    long sent = sink.extract(kind, 2000*mb, tx);
                    long left = source.extract(kind, 2000*mb, tx);
                    h.assertTrue(sent == (compatible ? 1537*mb : 0) && sent+left == 1537*mb,
                            "Separate fluids and gases, no loss at " + pos + " moved " + sent/mb);
                }
            });
        }
        h.runAfterDelay(50, h::succeed);
    }

    private FormulaMenu formulaMenu(GameTestHelper h, ServerPlayer player, FormulaEntity machine) {
        var pos = machine.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        machine.setItem(2, new ItemStack(Juganism.craftingFormula));
        machine.energy().setAmount(40_000);
        return (FormulaMenu)machine.createMenu(21, player.getInventory(), player);
    }

    @GameTest(structure = ROOM, maxTicks = 140)
    public void formulaWaitsForContainersAndRestoresPaidWork(GameTestHelper h) {
        h.setBlock(AT, Juganism.assemblicator);
        var machine = h.getBlockEntity(AT, FormulaEntity.class);
        var player = TestPlayers.survivor(h);
        var menu = formulaMenu(h, player, machine);
        h.assertTrue(!menu.clickMenuButton(player, 23) && !menu.clickMenuButton(player, FormulaMenu.RECORD)
                && !menu.clickMenuButton(player, FormulaMenu.ONCE), "Reject invalid command and empty card");
        int i = FormulaEntity.GRID;
        for (var item : List.of(Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET,
                Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT))
            machine.setItem(i++, new ItemStack(item));
        h.assertTrue(menu.clickMenuButton(player, FormulaMenu.RECORD) && menu.pattern() != null
                && !menu.clickMenuButton(player, FormulaMenu.RECORD), "Encode one reusable card");
        for (i = 31; i < 36; i++) machine.setItem(i, new ItemStack(Items.STONE, 64));
        h.assertTrue(menu.clickMenuButton(player, FormulaMenu.ONCE), "Queue a single cake");
        h.runAfterDelay(8, () -> {
            h.assertTrue(menu.status() == FormulaEntity.Status.FULL_OUTPUT && menu.energy() == 40000
                    && machine.getItem(3).is(Items.MILK_BUCKET), "No work until the returned buckets fit");
            machine.setItem(31, new ItemStack(Items.BUCKET, 13));
        });
        h.runAfterDelay(24, () -> {
            var regs = h.getLevel().registryAccess();
            var saved = machine.saveWithoutMetadata(regs);
            machine.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
            h.assertTrue(menu.progress() > 0 && menu.mode() == 1 && menu.pattern() != null, "Resume paid cake");
            h.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(46, () -> {
            h.assertTrue(menu.status() == FormulaEntity.Status.PAUSED && machine.getItem(30).isEmpty(), "Pause work");
            h.setBlock(AT.east(), Blocks.AIR);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(menu.mode() == 0 && machine.getItem(30).is(Items.CAKE) && machine.getItem(31).getCount() == 16
                    && menu.energy() == 36000 && machine.getItem(3).isEmpty(), "One cake and all three containers");
            h.assertTrue(menu.clickMenuButton(player, FormulaMenu.ERASE) && menu.pattern() == null
                    && machine.getItem(2).is(Juganism.craftingFormula), "Erase cleanly without losing the formula");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 120)
    public void formulaFillsRepeatedInputsFromStockAndChecksRecipeIdentity(GameTestHelper h) {
        h.setBlock(AT, Juganism.assemblicator);
        var machine = h.getBlockEntity(AT, FormulaEntity.class);
        var player = TestPlayers.survivor(h);
        var menu = formulaMenu(h, player, machine);
        for (int slot : List.of(3,4,6,7)) machine.setItem(slot, new ItemStack(Items.OAK_PLANKS));
        var named = new ItemStack(Items.OAK_PLANKS);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keep"));
        machine.setItem(3, named);
        h.assertTrue(!menu.clickMenuButton(player, FormulaMenu.RECORD), "No loss of components");
        machine.setItem(3, new ItemStack(Items.OAK_PLANKS));
        h.assertTrue(menu.clickMenuButton(player, FormulaMenu.RECORD), "Record crafting table");
        var correct = menu.pattern();
        var card = machine.removeItem(2, 1);
        var bad = card.copy();
        bad.set(Juganism.formulaData, new CraftingFormula(correct.grid(), Jugcraft.id("no_such_job")));
        machine.setItem(2, bad);
        h.assertTrue(!menu.clickMenuButton(player, FormulaMenu.AUTO), "A removed recipe cannot run");
        machine.setItem(2, card);
        machine.setItem(0, item("juganism_speed_upgrade", 8));
        machine.setItem(1, item("juganism_energy_upgrade", 8));
        machine.setItem(12, new ItemStack(Items.OAK_PLANKS, 3));
        machine.setItem(13, named);
        h.assertTrue(menu.clickMenuButton(player, FormulaMenu.AUTO), "Start auto crafting");
        h.runAfterDelay(18, () -> {
            h.assertTrue(menu.status() == FormulaEntity.Status.MISSING && machine.getItem(30).is(Items.CRAFTING_TABLE)
                    && machine.getItem(30).getCount() == 1 && menu.energy() == 36000 && machine.getItem(12).getCount() == 3,
                    "Never spend one plank twice or consume a named plank");
            machine.setItem(14, new ItemStack(Items.OAK_PLANKS, 5));
        });
        h.runAfterDelay(39, () -> {
            h.assertTrue(machine.getItem(30).getCount() == 3 && machine.getItem(12).isEmpty() && machine.getItem(14).isEmpty()
                    && !machine.getItem(13).isEmpty() && menu.energy() == 28000, "Repeat two batches from stock");
            machine.removeItem(2, 1);
            machine.setItem(12, new ItemStack(Items.OAK_PLANKS, 4));
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(menu.mode() == 0 && menu.pattern() == null && machine.getItem(30).getCount() == 3,
                    "Pulling the card stops automatic work");
            h.succeed();
        });
    }

    private SorterMenu sorter(GameTestHelper h, ServerPlayer player) {
        h.setBlock(AT.west(), Blocks.BARREL);
        h.setBlock(AT, Juganism.sorter.defaultBlockState().setValue(FACING, Direction.EAST));
        var sorter = h.getBlockEntity(AT, SorterEntity.class);
        var pos = sorter.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (SorterMenu)sorter.createMenu(71, player.getInventory(), player);
        menu.setCarried(new ItemStack(Items.APPLE, 4));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        menu.clicked(0, 0, ContainerInput.THROW, player);
        menu.clicked(0, 0, ContainerInput.SWAP, player);
        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().getCount() == 4 && menu.getSlot(0).getItem().getCount() == 1
                && !menu.getSlot(1).hasItem() && !menu.getSlot(0).mayPickup(player), "Samples never transfer or duplicate");
        menu.setCarried(ItemStack.EMPTY);
        h.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 99), "Invalid controls");
        return menu;
    }

    @GameTest(structure = ROOM, maxTicks = 140)
    public void sorterSingleRoundRobinPauseAndEject(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = sorter(h, player);
        h.setBlock(AT.east(), Juganism.TRANSPORTERS.getLast());
        var src = h.getBlockEntity(AT.west(), BarrelBlockEntity.class);
        src.setItem(0, new ItemStack(Items.IRON_INGOT, 12));
        src.setItem(1, new ItemStack(Items.APPLE, 4));
        var n = AT.east().north();
        var s = AT.east().south();
        h.setBlock(n, Blocks.BARREL);
        h.setBlock(s, Blocks.BARREL);
        h.setBlock(AT.above(), Blocks.REDSTONE_BLOCK);
        h.assertTrue(menu.clickMenuButton(player, SorterMenu.ROUND) && menu.clickMenuButton(player, SorterMenu.SINGLE),
                "Select single item and round robin");
        h.runAfterDelay(15, () -> {
            h.assertTrue(src.getItem(1).getCount() == 4, "Redstone stops transfer");
            var block = h.getBlockEntity(AT, SorterEntity.class);
            var regs = h.getLevel().registryAccess();
            var tag = block.saveWithoutMetadata(regs);
            block.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, tag));
            h.assertTrue(menu.roundRobin() && menu.single() && menu.getSlot(0).getItem().is(Items.APPLE),
                    "Saved filter and controls");
            h.setBlock(AT.above(), Blocks.AIR);
        });
        h.runAfterDelay(31, () -> h.assertTrue(src.getItem(1).getCount() >= 2 && src.getItem(1).getCount() <= 3,
                "One item per pulse"));
        h.runAfterDelay(72, () -> {
            h.assertTrue(src.getItem(0).getCount() == 12 && src.getItem(1).isEmpty()
                    && h.getBlockEntity(n, BarrelBlockEntity.class).countItem(Items.APPLE) == 2
                    && h.getBlockEntity(s, BarrelBlockEntity.class).countItem(Items.APPLE) == 2, "Split evenly, withhold iron");
            menu.clicked(0, 1, ContainerInput.PICKUP, player);
            h.assertTrue(!menu.getSlot(0).hasItem() && menu.getCarried().isEmpty(), "Clear without creating a real sample");
            menu.clickMenuButton(player, SorterMenu.SINGLE);
            menu.clickMenuButton(player, SorterMenu.EJECT);
        });
        h.runAfterDelay(98, () -> {
            h.assertTrue(src.isEmpty() && h.getBlockEntity(n, BarrelBlockEntity.class).countItem(Items.IRON_INGOT)
                    + h.getBlockEntity(s, BarrelBlockEntity.class).countItem(Items.IRON_INGOT) == 12, "Eject remainder");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void sorterRespectsRouteColorAndClosedOutlet(GameTestHelper h) {
        var pipe = io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialTransport.BLOCKS.get("jimta_pipe_gold_item");
        if (pipe == null) { h.succeed(); return; }
        var player = TestPlayers.survivor(h);
        var menu = sorter(h, player);
        var src = h.getBlockEntity(AT.west(), BarrelBlockEntity.class);
        src.setItem(0, new ItemStack(Items.APPLE, 5));
        src.setItem(1, new ItemStack(Items.CARROT, 6));
        h.setBlock(AT.east(), pipe);
        h.setBlock(AT.east(2), Blocks.BARREL);
        var out = h.getBlockEntity(AT.east(2), BarrelBlockEntity.class);
        var face = h.getBlockEntity(AT.east(),
                io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments.Node.class);
        int west = Direction.WEST.ordinal();
        face.attachments().lenses[west] = 19; // white only
        face.changed();
        menu.clickMenuButton(player, SorterMenu.EJECT);
        menu.clickMenuButton(player, SorterEntity.SIZE); // white fallback
        menu.clickMenuButton(player, 0);
        menu.clickMenuButton(player, 0); // orange
        h.runAfterDelay(28, () -> {
            h.assertTrue(menu.color(0) == 1 && menu.color(SorterEntity.SIZE) == 0
                    && out.countItem(Items.CARROT) == 6 && src.countItem(Items.APPLE) == 5,
                    "Filtered stacks cannot escape by the white fallback");
            face.attachments().lenses[west] = 20;
            face.attachments().mask = 1 << west;
            face.changed();
        });
        h.runAfterDelay(48, () -> {
            h.assertTrue(src.countItem(Items.APPLE) == 5, "Plug closes orange too");
            face.attachments().mask = 0;
            face.changed();
        });
        h.runAfterDelay(72, () -> {
            h.assertTrue(src.isEmpty() && out.countItem(Items.APPLE) == 5, "Filter opens only for matching color");
            h.succeed();
        });
    }

    private long pushEast(GameTestHelper h, BlockPos from, int budget) {
        var world = h.getLevel();
        var pos = h.absolutePos(from);
        var source = ItemStorage.SIDED.find(world, pos, Direction.EAST);
        return io.github.jimbozoomer.jugcraft.logistics.ItemNetworks.push(world, pos, Direction.EAST, source, budget,
                java.util.Set.of(pos));
    }

    @GameTest(structure = ROOM)
    public void restrictiveBranchDoesNotThrottleMainRoute(GameTestHelper h) {
        h.setBlock(AT.west(), Blocks.BARREL);
        var source = h.getBlockEntity(AT.west(), BarrelBlockEntity.class);
        source.setItem(0, new ItemStack(Items.POTATO, 64));
        h.setBlock(AT, Juganism.TRANSPORTERS.getLast());
        h.setBlock(AT.north(), Juganism.restrictiveTransporter);
        h.setBlock(AT.north(2), Blocks.BARREL);
        h.setBlock(AT.south(), Juganism.TRANSPORTERS.getLast());
        h.setBlock(AT.south(2), Blocks.BARREL);
        var normal = h.getBlockEntity(AT.south(2), BarrelBlockEntity.class);
        var overflow = h.getBlockEntity(AT.north(2), BarrelBlockEntity.class);
        h.assertTrue(pushEast(h, AT.west(), 34) == 34 && normal.countItem(Items.POTATO) == 34
                && overflow.isEmpty(), "Basic overflow never throttles an Ultimate main line");
        for (int i = 1; i < normal.getContainerSize(); i++) normal.setItem(i, new ItemStack(Items.STONE, 64));
        normal.setItem(0, new ItemStack(Items.POTATO, 62));
        h.assertTrue(pushEast(h, AT.west(), 30) == 3 && normal.countItem(Items.POTATO) == 64
                && overflow.countItem(Items.POTATO) == 1 && source.countItem(Items.POTATO) == 27,
                "Fill remaining space first, then meter the overflow");
        normal.removeItem(0, 12);
        h.assertTrue(pushEast(h, AT.west(), 10) == 10 && overflow.countItem(Items.POTATO) == 1,
                "Return to primary without waiting for a block change");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void diversionModesGateBothDirectionsAndPersist(GameTestHelper h) {
        h.setBlock(AT.west(), Blocks.BARREL);
        h.getBlockEntity(AT.west(), BarrelBlockEntity.class).setItem(0, new ItemStack(Items.APPLE, 10));
        h.setBlock(AT, Juganism.diversionTransporter);
        h.setBlock(AT.south(), Blocks.BARREL);
        h.setBlock(AT.north(), Blocks.BARREL);
        var player = TestPlayers.survivor(h);
        player.setShiftKeyDown(true);
        toggleInlet(h, player, AT, Direction.NORTH);
        toggleInlet(h, player, AT, Direction.SOUTH);
        toggleInlet(h, player, AT, Direction.SOUTH);
        var south = h.getBlockEntity(AT.south(), BarrelBlockEntity.class);
        var north = h.getBlockEntity(AT.north(), BarrelBlockEntity.class);
        var gate = h.getBlockEntity(AT, io.github.jimbozoomer.jugcraft.juganism.DiversionEntity.class);
        var regs = h.getLevel().registryAccess();
        var saved = gate.saveWithoutMetadata(regs);
        toggleInlet(h, player, AT, Direction.SOUTH);
        gate.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        h.assertTrue(pushEast(h, AT.west(), 10) == 1 && south.countItem(Items.APPLE) == 1 && north.isEmpty(),
                "Unpowered branch after restoring face modes");
        h.setBlock(AT.above(), Blocks.REDSTONE_BLOCK);
        h.assertTrue(pushEast(h, AT.west(), 10) == 1 && north.countItem(Items.APPLE) == 1
                && south.countItem(Items.APPLE) == 1, "Power inverts cached path");
        toggleInlet(h, player, AT, Direction.WEST);
        toggleInlet(h, player, AT, Direction.WEST);
        h.assertTrue(pushEast(h, AT.west(), 10) == 0, "Closed intake rejects even the direct neighbor");
        h.setBlock(AT.above(), Blocks.AIR);
        h.assertTrue(pushEast(h, AT.west(), 10) == 1 && south.countItem(Items.APPLE) == 2, "Reopen on power loss");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sorterChecksClaimOnSourceAndDestination(GameTestHelper h) {
        var level = h.getLevel();
        var sorter = h.absolutePos(AT);
        var other = sorter.east(16);
        h.assertTrue(level.hasChunkAt(other), "Adjacent chunk loaded");
        h.setBlock(AT.west(), Blocks.BARREL);
        h.setBlock(AT.east(), Blocks.BARREL);
        var source = h.getBlockEntity(AT.west(), BarrelBlockEntity.class);
        source.setItem(0, new ItemStack(Items.APPLE, 4));
        var storage = ItemStorage.SIDED.find(level, sorter.west(), Direction.EAST);
        var fruit = ItemVariant.of(Items.APPLE);
        try (var claim = new NativeTestClaim(h, other)) {
            h.assertTrue(io.github.jimbozoomer.jugcraft.logistics.ItemNetworks.pushSorted(level, sorter, Direction.EAST,
                    storage, other, fruit, -1, 0, 4) == 0 && source.countItem(Items.APPLE) == 4,
                    "A filter cannot bridge a protected source");
        }
        h.assertTrue(io.github.jimbozoomer.jugcraft.logistics.ItemNetworks.pushSorted(level, sorter, Direction.EAST,
                storage, sorter.west(), fruit, -1, 0, 4) == 4 && source.isEmpty(), "Valid direct delivery");
        h.succeed();
    }

    private static void fieldUse(GameTestHelper h, ServerPlayer player, ItemStack stack, BlockPos at, boolean sneak) {
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, stack);
        player.setShiftKeyDown(sneak);
        var pos = h.absolutePos(at);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        var result = net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker()
                .interact(player, h.getLevel(), hand, hit);
        h.assertTrue(result == net.minecraft.world.InteractionResult.SUCCESS, "Tool interaction " + stack + " " + result);
        player.setShiftKeyDown(false);
    }

    @GameTest(structure = ROOM)
    public void cardRestoresOnlySorterRulesAndReaderBillsOnlyValidTargets(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = sorter(h, player);
        var card = item("configuration_card", 1);
        var barrel = h.getBlockEntity(AT.west(), BarrelBlockEntity.class);
        barrel.setItem(0, new ItemStack(Items.APPLE, 12));
        menu.clickMenuButton(player, SorterMenu.ROUND);
        menu.clickMenuButton(player, SorterMenu.SINGLE);
        menu.clickMenuButton(player, 0);
        fieldUse(h, player, card, AT, true);
        h.assertTrue(!card.getComponentsPatch().isEmpty(), "Configuration encoded");
        var erase = CraftingInput.of(1, 1, List.of(card));
        var blank = h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, erase, h.getLevel())
                .orElseThrow().value().assemble(erase);
        h.assertTrue(blank.is(card.getItem()) && blank.getComponentsPatch().isEmpty(), "Clear configuration without changing the original");
        fieldUse(h, player, card, AT.west(), false);
        menu.clicked(0, 1, ContainerInput.PICKUP, player);
        menu.clickMenuButton(player, SorterMenu.ROUND);
        h.assertTrue(!menu.getSlot(0).hasItem() && !menu.roundRobin(), "Clear original settings");
        fieldUse(h, player, card.copy(), AT, false);
        h.assertTrue(menu.getSlot(0).getItem().is(Items.APPLE) && menu.color(0) == 0 && menu.single()
                && menu.roundRobin() && !menu.eject() && barrel.getItem(0).getCount() == 12,
                "Copy sample identities, colors and flags without touching stock");
        var reader = item("network_reader", 1);
        h.assertTrue(Chargeable.capacity(reader) == 60000, "Reader battery");
        Chargeable.setEnergy(reader, 799);
        fieldUse(h, player, reader, AT.west(), false);
        h.assertTrue(Chargeable.energy(reader) == 799, "No JE for an unsupported target");
        h.setBlock(AT.east(), Juganism.CABLES.getFirst());
        h.setBlock(AT.east(2), Juganism.CABLES.getLast());
        fieldUse(h, player, reader, AT.east(), false);
        h.assertTrue(Chargeable.energy(reader) == 399, "Mixed line billed once");
        fieldUse(h, player, reader, AT.east(), false);
        h.assertTrue(Chargeable.energy(reader) == 399, "Insufficient JE is never spent");
        fieldUse(h, player, item("dictionary", 1), AT.west(), false);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dropperTwoViewersCannotClaimSameLiquid(GameTestHelper h) {
        var machine = separator(h);
        var pos = machine.getBlockPos();
        var a = TestPlayers.survivor(h);
        var b = TestPlayers.survivor(h);
        for (var player : java.util.List.of(a,b)) player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var left = (SeparatorMenu)machine.createMenu(3, a.getInventory(), a);
        var right = (SeparatorMenu)machine.createMenu(5, b.getInventory(), b);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        try (var tx = Transaction.openOuter()) {
            machine.port(Direction.UP).insert(water, 97, tx);
            tx.commit();
        }
        left.setCarried(item("gauge_dropper", 1));
        right.setCarried(item("gauge_dropper", 1));
        h.assertTrue(left.clickMenuButton(a, SeparatorMenu.DRAW) && !right.clickMenuButton(b, SeparatorMenu.DRAW)
                && !right.getCarried().has(JugcraftFluids.STORED_FLUID), "Second viewer sees the committed extraction");
        h.assertTrue(left.clickMenuButton(a, SeparatorMenu.FILL) && !left.getCarried().has(JugcraftFluids.STORED_FLUID)
                && right.clickMenuButton(b, SeparatorMenu.DRAW)
                && right.getCarried().get(JugcraftFluids.STORED_FLUID).amount() == 97, "Only the returned droplets move");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dropperPreservesFractionsAndHonorsGaugeRestrictions(GameTestHelper h) {
        var machine = separator(h);
        var pos = machine.getBlockPos();
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = (SeparatorMenu)machine.createMenu(3, player.getInventory(), player);
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        var feed = machine.port(Direction.UP);
        try (var tx = Transaction.openOuter()) {
            feed.insert(water, 19_000*mb + 3, tx);
            tx.commit();
        }
        var tool = item("gauge_dropper", 1);
        menu.setCarried(new ItemStack(Items.STICK));
        h.assertTrue(!menu.clickMenuButton(player, SeparatorMenu.DRAW), "Other cursor items cannot draw");
        menu.setCarried(tool);
        h.assertTrue(menu.clickMenuButton(player, SeparatorMenu.DRAW) && feed.getAmount() == 3_000*mb+3
                && tool.get(JugcraftFluids.STORED_FLUID).amount() == 16_000*mb, "Dropper capacity and remainder");
        h.assertTrue(!menu.clickMenuButton(player, SeparatorMenu.FILL+1) && !menu.clickMenuButton(player, SeparatorMenu.FILL+3),
                "Reject product and nonexistent gauges");
        try (var tx = Transaction.openOuter()) {
            feed.insert(water, 12_000*mb, tx);
            tx.commit();
        }
        h.assertTrue(menu.clickMenuButton(player, SeparatorMenu.FILL) && feed.getAmount() == 24_000*mb
                && tool.get(JugcraftFluids.STORED_FLUID).amount() == 7_000*mb+3, "Only transfer available space");
        player.snapTo(pos.getX()+40, pos.getY(), pos.getZ(), 0, 0);
        h.assertTrue(!menu.clickMenuButton(player, SeparatorMenu.DRAW) && feed.getAmount() == 24_000*mb, "Reject stale menu");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 135)
    public void filteredPumpSplitsHeavyWaterAndCondensesGas(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("tin")) { h.succeed(); return; }
        long mb = FluidNetworks.DROPLETS_PER_MB;
        h.setBlock(AT.below(), Blocks.WATER);
        h.setBlock(AT, Juganism.pump);
        var pump = h.getBlockEntity(AT, PumpEntity.class);
        var player = TestPlayers.survivor(h);
        var screen = (io.github.jimbozoomer.jugcraft.juganism.PumpMenu)pump.createMenu(5, player.getInventory(), player);
        var filter = item("juganism_filter_upgrade", 1);
        h.assertTrue(screen.getSlot(2).mayPlace(filter) && !screen.getSlot(1).mayPlace(filter)
                && !screen.getSlot(2).mayPlace(new ItemStack(Items.PAPER)), "Dedicated electric pump filter slot");
        pump.setItem(2, filter);
        pump.energy().setAmount(1900);
        var rotary = processor(h, AT.east(2), true);
        var pos = rotary.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var panel = (GasProcessMenu)rotary.createMenu(13, player.getInventory(), player);
        h.assertTrue(panel.clickMenuButton(player, 0) && panel.condense(), "Prepare gas to liquid mode");
        h.runAfterDelay(12, () -> {
            var regs = h.getLevel().registryAccess();
            var snapshot = pump.saveWithoutMetadata(regs);
            pump.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, snapshot));
        });
        h.runAfterDelay(27, () -> {
            h.assertTrue(pump.output().getAmount() == 10*mb && screen.kind() == 3 && screen.filter()
                    && pump.energy().getAmount() == 0 && h.getBlockState(AT.below()).is(Blocks.WATER), "Filter yields 10 mB");
            pump.removeItem(2, 1);
            pump.energy().setAmount(100);
        });
        h.runAfterDelay(38, () -> {
            h.assertTrue(screen.status() == PumpEntity.Status.MISMATCH && screen.amount() == 10
                    && screen.energy() == 100, "No mixing or power loss after removing filter");
            pump.energy().setAmount(0);
            h.setBlock(AT.above(), Juganism.separator.defaultBlockState().setValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            h.getBlockEntity(AT.above(), SeparatorEntity.class).energy().setAmount(3999);
        });
        h.runAfterDelay(59, () -> {
            var split = h.getBlockEntity(AT.above(), SeparatorEntity.class);
            var left = split.port(Direction.WEST);
            var right = split.port(Direction.EAST);
            h.assertTrue(split.port(Direction.DOWN).getAmount() == 2*mb && split.energy().getAmount() == 799
                    && left.getResource().equals(FluidVariant.of(PetroFluids.DEUTERIUM.fluid()))
                    && left.getAmount() == 8*mb && right.getAmount() == 4*mb, "Pay 800 JE per complete split");
            split.energy().setAmount(800);
        });
        h.runAfterDelay(69, () -> {
            var split = h.getBlockEntity(AT.above(), SeparatorEntity.class);
            var left = split.port(Direction.WEST);
            var d = FluidVariant.of(PetroFluids.DEUTERIUM.fluid());
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(left.extract(d, 10*mb, tx) == 10*mb && rotary.port(Direction.WEST).insert(d, 10*mb, tx) == 10*mb,
                        "Move five batches to the rotary machine");
                tx.commit();
            }
            rotary.energy().setAmount(500);
        });
        h.runAfterDelay(90, () -> {
            var liquid = rotary.port(Direction.EAST);
            h.assertTrue(liquid.getResource().equals(FluidVariant.of(PetroFluids.FLUIDS.get("liquid_deuterium").source()))
                    && liquid.getAmount() == 10*mb && rotary.energy().getAmount() == 0, "Reversible 1 to 1 condensation");
            h.assertTrue(panel.clickMenuButton(player, 0), "Switch back to vapor");
            rotary.energy().setAmount(500);
        });
        h.runAfterDelay(114, () -> {
            h.assertTrue(rotary.port(Direction.WEST).getAmount() == 10*mb && rotary.port(Direction.EAST).getAmount() == 0
                    && rotary.energy().getAmount() == 0, "Round-trip without extra gas");
            h.succeed();
        });
    }
}
