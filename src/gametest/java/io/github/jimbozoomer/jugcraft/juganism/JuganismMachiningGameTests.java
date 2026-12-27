package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.place;

public final class JuganismMachiningGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static void run(GameTestHelper h, WorkshopEntity unit, int ticks) {
        for (int i = 0; i < ticks; i++) unit.tick(h.getLevel(), unit.getBlockState());
    }

    @GameTest(structure = ROOM)
    public void machiningGridsAndFactoryLanes(GameTestHelper h) {
        var r = new ItemStack(Items.REDSTONE);
        var c = item("basic_circuit");
        var casing = item("steel_casing");
        var robot = item("robit");
        var steel = item("steel_ingot");
        var piston = new ItemStack(Items.PISTON);
        var sticky = new ItemStack(Items.STICKY_PISTON);
        h.assertTrue(craft(h, r, c, r, robot, casing, robot, r, c, r).is(Station.LATHE.block.asItem()), "CNC Lathe");
        var charged = robot.copy();
        charged.set(JugcraftTools.ENERGY, 700L);
        h.assertTrue(craft(h, r, c, r, robot, casing, charged, r, c, r).isEmpty(), "Cannot consume charge");
        h.assertTrue(craft(h, r, c, r, steel, casing, steel, r, c, r).is(Station.ROLLING_MILL.block.asItem()), "Rolling mill");
        var stamper = craft(h, r, c, r, piston, casing, sticky, r, c, r);
        h.assertTrue(stamper.is(Station.STAMPER.block.asItem()), "Mixed pistons");
        var alloy = item("reinforced_alloy");
        var elite = item("elite_circuit");
        var press = craft(h, alloy, piston, alloy, elite, stamper, elite, alloy, sticky, alloy);
        h.assertTrue(press.is(Station.PRESSER.block.asItem()), "Stamper makes presser");
        var iron = new ItemStack(Items.IRON_INGOT);
        h.assertTrue(craft(h, r, c, r, iron, press, iron, r, c, r).is(Station.PRESSER.tier(1).asItem()), "Pressing factory");
        for (var station : new Station[]{Station.LATHE, Station.ROLLING_MILL, Station.STAMPER, Station.PRESSER}) {
            for (int tier = 0; tier <= 4; tier++) {
                var block = station.tier(tier);
                h.assertTrue(block.lanes == 1 + 2 * tier && block.inputs.length == block.lanes, "Lanes " + block);
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void turningAndRollingRespectCounts(GameTestHelper h) {
        var lathe = place(h, Station.LATHE, 1);
        lathe.energy().setAmount(20_000);
        lathe.setItem(0, item("steel_ingot"));
        lathe.setItem(lathe.inputSlot(1), item("hdpe_pellets").copyWithCount(3));
        run(h, lathe, 200);
        h.assertTrue(lathe.getItem(1).is(item("rebar").getItem()) && lathe.getItem(1).getCount() == 2
                && lathe.energy().getAmount() == 10_000 && lathe.progress(1) == 0, "Steel yield and partial HDPE");
        lathe.setItem(lathe.inputSlot(1), item("hdpe_pellets").copyWithCount(4));
        run(h, lathe, 200);
        h.assertTrue(lathe.getItem(lathe.outputSlot(1)).is(item("hdpe_rod").getItem())
                && lathe.energy().getAmount() == 0, "HDPE rod");
        var rolling = place(h, Station.ROLLING_MILL, 0);
        rolling.energy().setAmount(10_000);
        rolling.setItem(0, new ItemStack(Items.COPPER_INGOT));
        rolling.setItem(1, item("copper_wire").copyWithCount(63));
        run(h, rolling, 20);
        h.assertTrue(rolling.energy().getAmount() == 10_000, "No space for both wires");
        rolling.setItem(1, ItemStack.EMPTY);
        run(h, rolling, 199);
        rolling.accelerate(h.getLevel(), 400);
        h.assertTrue(rolling.getItem(1).is(item("copper_wire").getItem()) && rolling.getItem(1).getCount() == 2
                && rolling.energy().getAmount() == 0, "Copper wire");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void nineLanesShareOneReusableDie(GameTestHelper h) {
        var unit = place(h, Station.STAMPER, 4);
        unit.energy().setAmount(90_000);
        for (int i = 0; i < 9; i++) {
            unit.setItem(unit.inputSlot(i), new ItemStack(i % 2 == 0 ? Items.IRON_INGOT : Items.COPPER_INGOT));
        }
        var die = item("plate_die");
        h.assertTrue(unit.canPlaceItemThroughFace(2, die, Direction.WEST)
                && !unit.canPlaceItemThroughFace(2, item("beam_die"), Direction.WEST)
                && !unit.canPlaceItemThroughFace(2, die, Direction.UP), "Side only, matching dies");
        unit.setItem(2, die);
        run(h, unit, 145);
        unit.setItem(2, ItemStack.EMPTY);
        run(h, unit, 10);
        h.assertTrue(unit.progress(8) == 145 && unit.energy().getAmount() == 24_750, "Removing die pauses all lanes");
        unit.setItem(2, die);
        run(h, unit, 55);
        for (int i = 0; i < 9; i++) {
            var result = item(i % 2 == 0 ? "iron_plate" : "copper_plate");
            h.assertTrue(unit.getItem(unit.outputSlot(i)).is(result.getItem()), "Stamped plate " + i);
        }
        h.assertTrue(!unit.getItem(2).isEmpty() && unit.energy().getAmount() == 0, "Retain one die");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void changingDieCannotReusePaidProgress(GameTestHelper h) {
        var unit = place(h, Station.STAMPER, 0);
        unit.energy().setAmount(20_000);
        unit.setItem(0, item("steel_ingot"));
        unit.setItem(2, item("plate_die"));
        run(h, unit, 190);
        unit.setItem(2, item("rod_die"));
        run(h, unit, 10);
        h.assertTrue(unit.progress() == 10 && unit.getItem(1).isEmpty(), "Changed job starts fresh");
        run(h, unit, 190);
        h.assertTrue(unit.getItem(1).is(item("steel_shaft_blank").getItem())
                && unit.getItem(2).is(item("rod_die").getItem()), "Rod die retained");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void displayDollsUseSeparateGasAndSolid(GameTestHelper h) {
        var unit = place(h, Station.COMPRESSOR, 0);
        var uu = item("uu_matter").copyWithCount(64);
        var gas = FluidVariant.of(PetroFluids.UU_MATTER.fluid());
        unit.energy().setAmount(40_000);
        h.assertTrue(unit.canPlaceItemThroughFace(0, uu, Direction.UP)
                && !unit.canPlaceItemThroughFace(2, uu, Direction.EAST), "UU goes into the workpiece slot");
        h.assertTrue(insert(unit.inlet, FluidVariant.of(PetroFluids.OXYGEN.fluid()), 5) == 0, "Reject oxygen");
        unit.setItem(0, uu.copyWithCount(63));
        unit.setItem(2, item("osmium_ingot"));
        h.assertTrue(insert(unit.inlet, gas, 199) == 199, "Pipe gas");
        run(h, unit, 5);
        h.assertTrue(unit.progress() == 0 && unit.status() == WorkshopEntity.Status.NEED_ITEM, "Require the whole stack");
        unit.setItem(0, uu);
        run(h, unit, 5);
        h.assertTrue(unit.progress() == 0 && unit.energy().getAmount() == 40_000, "Do not use osmium");
        insert(unit.inlet, gas, 1);
        run(h, unit, 92);
        var regs = h.getLevel().registryAccess();
        var saved = unit.saveWithoutMetadata(regs);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        run(h, unit, 108);
        h.assertTrue(unit.getItem(1).is(Juganism.modelerDoll.asItem()) && unit.getItem(0).isEmpty()
                && unit.getItem(2).getCount() == 1 && unit.stored(Infusion.UU) == 0, "One display and no free copy");
        unit.setItem(1, ItemStack.EMPTY);
        unit.setItem(0, item("scrap").copyWithCount(64));
        run(h, unit, 200);
        h.assertTrue(unit.getItem(1).is(item("scrap_box").getItem()), "Osmium still packs scrap");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void competingDollLanesRespectUraniumAndCharge(GameTestHelper h) {
        var unit = place(h, Station.COMPRESSOR, 1);
        unit.energy().setAmount(60_000);
        boolean enabled = JugcraftConfig.isFeatureEnabled("uranium");
        var gas = FluidVariant.of(PetroFluids.UU_MATTER.fluid());
        var anti = FluidVariant.of(PetroFluids.GASES.get("antimatter").fluid());
        for (int i = 0; i < 3; i++) unit.setItem(unit.inputSlot(i), item("uu_matter").copyWithCount(64));
        h.assertTrue(insert(unit.inlet, anti, 200) == (enabled ? 200 : 0), "Respect uranium switch");
        if (!enabled) insert(unit.inlet, gas, 200);
        run(h, unit, 25);
        insert(unit.inlet, gas, 200);
        run(h, unit, 175);
        h.assertTrue(unit.getItem(1).is((enabled ? Juganism.authorDoll : Juganism.modelerDoll).asItem()),
                "Do not change the first job when the other gas arrives");
        run(h, unit, 25);
        h.assertTrue(unit.getItem(unit.outputSlot(1)).is(Juganism.modelerDoll.asItem())
                && unit.getItem(unit.inputSlot(2)).getCount() == 64
                && unit.getItem(unit.outputSlot(2)).isEmpty(), "Only two funded lanes");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void enrichedSilverBacking(GameTestHelper h) {
        var unit = place(h, Station.CHAMBER, 0);
        boolean enabled = JugcraftConfig.isFeatureEnabled("silver");
        h.assertTrue(unit.canPlaceItem(0, item("silver_dust")) == enabled, "Silver enrichment follows silver");
        if (enabled) {
            unit.setItem(0, item("silver_dust").copyWithCount(3));
            for (int i = 0; i < 3; i++) {
                unit.energy().setAmount(10_000);
                run(h, unit, 200);
            }
            var enriched = unit.getItem(1).copy();
            h.assertTrue(enriched.is(Juganism.enrichedSilver) && enriched.getCount() == 3, "Three enriched silver, got " + enriched + " " + unit.status());
            var press = place(h, Station.PRESSER, 0);
            press.energy().setAmount(10_000);
            press.setItem(0, new ItemStack(Items.GLASS_PANE, 3));
            press.setItem(2, enriched);
            press.setItem(3, item("hdpe_sheet").copyWithCount(3));
            run(h, press, 200);
            h.assertTrue(press.getItem(1).is(Juganism.reflector) && press.getItem(2).isEmpty(), "Alternative backing");
        }
        h.succeed();
    }

    private static boolean silver(GameTestHelper h, WorkshopEntity unit) {
        boolean enabled = JugcraftConfig.isFeatureEnabled("silver");
        h.assertTrue(unit.canPlaceItemThroughFace(0, new ItemStack(Items.GLASS_PANE), Direction.UP) == enabled,
                "Reflector availability follows silver");
        if (!enabled) h.succeed();
        return enabled;
    }

    @GameTest(structure = ROOM)
    public void reserveBothSharedInputsAndReload(GameTestHelper h) {
        var unit = place(h, Station.PRESSER, 1);
        if (!silver(h, unit)) return;
        unit.energy().setAmount(20_000);
        unit.setItem(0, new ItemStack(Items.GLASS_PANE, 3));
        unit.setItem(unit.inputSlot(1), new ItemStack(Items.GLASS_PANE, 3));
        unit.setItem(2, item("silver_ingot").copyWithCount(6));
        unit.setItem(3, item("hdpe_sheet").copyWithCount(3));
        run(h, unit, 100);
        h.assertTrue(unit.progress() == 100 && unit.progress(1) == 0 && unit.energy().getAmount() == 15_000,
                "Last three HDPE sheets pay for one lane only");
        var regs = h.getLevel().registryAccess();
        var saved = unit.saveWithoutMetadata(regs);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        run(h, unit, 100);
        h.assertTrue(unit.getItem(1).is(item("reflector").getItem()) && unit.getItem(2).getCount() == 3
                && unit.getItem(3).isEmpty() && unit.energy().getAmount() == 10_000, "Paid exactly once after reload");
        unit.setItem(3, item("hdpe_sheet").copyWithCount(3));
        run(h, unit, 200);
        h.assertTrue(unit.getItem(unit.outputSlot(1)).is(item("reflector").getItem())
                && unit.getItem(2).isEmpty() && unit.getItem(3).isEmpty() && unit.energy().getAmount() == 0, "Second lane");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void pressMenuAndHoppersSortMatchingStacks(GameTestHelper h) {
        var unit = place(h, Station.PRESSER, 0);
        if (!silver(h, unit)) return;
        var player = TestPlayers.survivor(h);
        var menu = (WorkshopMenu)unit.createMenu(1, player.getInventory());
        var sheet = item("hdpe_sheet");
        h.assertTrue(unit.canPlaceItemThroughFace(3, sheet, Direction.EAST)
                && !unit.canPlaceItemThroughFace(2, sheet, Direction.EAST)
                && !unit.canPlaceItemThroughFace(3, sheet, Direction.DOWN), "Directional inputs");
        int inventory = unit.workshop.slots;
        for (var stack : new ItemStack[]{sheet, item("silver_ingot"), new ItemStack(Items.GLASS_PANE)}) {
            menu.getSlot(inventory).set(stack.copyWithCount(3));
            h.assertTrue(menu.quickMoveStack(player, inventory).getCount() == 3, "Shift transfer " + stack);
        }
        h.assertTrue(unit.getItem(0).is(Items.GLASS_PANE) && unit.getItem(2).is(item("silver_ingot").getItem())
                && unit.getItem(3).is(sheet.getItem()) && menu.getSlot(inventory).getItem().isEmpty(), "Routed three stacks");
        h.assertTrue(!unit.canPlaceItem(3, new ItemStack(Items.GOLD_INGOT)), "Incompatible with current bill");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void upgradePresserWithLiveOrder(GameTestHelper h) {
        var unit = place(h, Station.PRESSER, 0);
        if (!silver(h, unit)) return;
        var pos = unit.getBlockPos();
        var player = TestPlayers.survivor(h);
        unit.energy().setAmount(10_000);
        unit.setItem(0, new ItemStack(Items.GLASS_PANE, 3));
        unit.setItem(2, item("silver_ingot").copyWithCount(3));
        unit.setItem(3, item("hdpe_sheet").copyWithCount(3));
        run(h, unit, 90);
        unit.setItem(unit.workshop.energySlot(), new ItemStack(Juganism.energyUpgrade));
        for (int tier = 1; tier <= 4; tier++) {
            var kit = (TierInstaller)Juganism.INSTALLERS.get(tier - 1);
            var stack = new ItemStack(kit);
            h.assertTrue(kit.install(stack, player, h.getLevel(), pos, Direction.UP) == InteractionResult.SUCCESS
                    && stack.isEmpty(), "Installer " + tier);
            unit = (WorkshopEntity)h.getLevel().getBlockEntity(pos);
            h.assertTrue(unit.workshop == Station.PRESSER.tier(tier) && unit.progress() == 90
                    && unit.getItem(2).getCount() == 3 && unit.getItem(3).getCount() == 3
                    && unit.getItem(unit.workshop.energySlot()).is(Juganism.energyUpgrade)
                    && unit.energy().getAmount() == 5500, "Order intact " + tier);
        }
        run(h, unit, 110);
        h.assertTrue(unit.getItem(1).is(item("reflector").getItem()), "Complete after four upgrades");
        h.succeed();
    }
}
