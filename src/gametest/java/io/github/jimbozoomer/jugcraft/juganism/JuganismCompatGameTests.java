package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.place;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.supply;

public final class JuganismCompatGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static WorkshopEntity machine(GameTestHelper h, Station station) {
        var unit = place(h, station, 0);
        unit.energy().setAmount(100_000);
        return unit;
    }

    private static ItemStack produce(GameTestHelper h, WorkshopEntity unit, ItemStack raw, String id, int count) {
        unit.setItem(unit.inputSlot(0), raw);
        long power = unit.energy().getAmount();
        for (int i = 0; i < 200; i++) unit.tick(h.getLevel(), unit.getBlockState());
        var result = unit.removeItemNoUpdate(unit.outputSlot(0));
        h.assertTrue(result.is(item(id).getItem()) && result.getCount() == count,
                id + " expected " + count + ", got " + result);
        h.assertTrue(unit.getItem(unit.inputSlot(0)).isEmpty() && unit.energy().getAmount() < power,
                "Consume the material and energy");
        return result;
    }

    @GameTest(structure = ROOM)
    public void networkProcessorFromRawParts(GameTestHelper h) {
        var level = h.getLevel();
        var silica = new SingleRecipeInput(new ItemStack(Blocks.SAND));
        boolean enabled = JugcraftConfig.isFeatureEnabled("silicon");
        h.assertTrue(level.recipeAccess().getRecipeFor(WorkshopRecipe.CRUSHING, silica, level).isPresent() == enabled,
                "Respect the silicon feature");
        var certus = item("jimta_certus_quartz_crystal");
        var crusher = machine(h, Station.CRUSHER);
        var dust = produce(h, crusher, certus.copy(), "jimta_certus_quartz_dust", 1);
        if (!enabled) {
            h.assertTrue(level.recipeAccess().getRecipeFor(WorkshopRecipe.ENRICHING, new SingleRecipeInput(dust), level).isEmpty(),
                    "No silicon through enrichment");
            h.succeed();
            return;
        }
        produce(h, crusher, new ItemStack(Items.RED_SAND), "silicon", 1);
        var silicon = produce(h, machine(h, Station.CHAMBER), dust, "silicon", 2);
        var stamp = machine(h, Station.STAMPER);
        var siliconPress = item("jimta_silicon_press");
        stamp.setItem(2, siliconPress);
        var printed = produce(h, stamp, silicon.copyWithCount(1), "jimta_printed_silicon", 1);
        h.assertTrue(stamp.getItem(2).is(siliconPress.getItem()), "Keep the silicon press");
        var press = item("jimta_calculation_processor_press");
        stamp.setItem(2, press);
        var logic = produce(h, stamp, certus, "jimta_printed_calculation_processor", 1);
        h.assertTrue(stamp.getItem(2).is(press.getItem()), "Keep the calculation press");
        var presser = machine(h, Station.PRESSER);
        presser.setItem(2, new ItemStack(Items.REDSTONE));
        presser.setItem(3, printed);
        produce(h, presser, logic, "jimta_calculation_processor", 1);
        h.assertTrue(presser.getItem(2).isEmpty() && presser.getItem(3).isEmpty(), "Charge all three inputs once");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sameStationRemembersTheOtherTwoProcessorPatterns(GameTestHelper h) {
        var stamper = machine(h, Station.STAMPER);
        var diamond = new ItemStack(Items.DIAMOND);
        var gold = new ItemStack(Items.GOLD_INGOT);
        var engineering = item("jimta_engineering_processor_press");
        stamper.setItem(2, engineering);
        produce(h, stamper, diamond, "jimta_printed_engineering_processor", 1);
        var logic = item("jimta_logic_processor_press");
        stamper.setItem(2, logic);
        produce(h, stamper, gold, "jimta_printed_logic_processor", 1);
        h.assertTrue(stamper.getItem(2).is(logic.getItem()), "The last press should stay");
        if (JugcraftConfig.isFeatureEnabled("silicon")) {
            var presser = machine(h, Station.PRESSER);
            for (String name : new String[]{"engineering", "logic"}) {
                presser.setItem(2, new ItemStack(Items.REDSTONE));
                presser.setItem(3, item("jimta_printed_silicon"));
                produce(h, presser, item("jimta_printed_" + name + "_processor"), "jimta_" + name + "_processor", 1);
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void slicingAndSeedReturns(GameTestHelper h) {
        var level = h.getLevel();
        var input = new SingleRecipeInput(item("tomato_seeds"));
        var recipe = level.recipeAccess().getRecipeFor(WorkshopRecipe.PLANTING, input, level);
        var cut = level.recipeAccess().getRecipeFor(WorkshopRecipe.SAWING, new SingleRecipeInput(new ItemStack(Items.COD)), level);
        boolean agriculture = JugcraftConfig.isFeatureEnabled("agriculture");
        h.assertTrue(recipe.isPresent() == agriculture && cut.isPresent() == agriculture, "Farm switch");
        if (!agriculture) { h.succeed(); return; }
        var seed = recipe.orElseThrow().value().secondary.orElseThrow();
        h.assertTrue(seed.chance() == .95f && seed.result().create().is(item("tomato_seeds").getItem()), "95% seed return");
        var saw = machine(h, Station.SAWMILL);
        produce(h, saw, new ItemStack(Items.COD), "cod_slice", 2);
        h.assertTrue(saw.getItem(2).is(Items.BONE_MEAL) && saw.getItem(2).getCount() == 1, "Keep bone meal");
        var farm = machine(h, Station.PLANTER);
        h.assertTrue(supply(farm, 200) == 200, "One job's supply");
        produce(h, farm, item("tomato_seeds"), "tomato", 3);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void indoorArchwoodAndMagebloom(GameTestHelper h) {
        var level = h.getLevel();
        var tree = item("nouveau_blue_archwood_sapling");
        var input = new SingleRecipeInput(tree);
        boolean magic = JugcraftConfig.isFeatureEnabled("concordance");
        h.assertTrue(level.recipeAccess().getRecipeFor(WorkshopRecipe.PLANTING, input, level).isPresent() == magic,
                "Concordance switch");
        if (!magic) { h.succeed(); return; }
        var farm = machine(h, Station.PLANTER);
        h.assertTrue(supply(farm, 200) == 200, "Feed the archwood");
        produce(h, farm, tree, "nouveau_blue_archwood_log", 6);
        h.assertTrue(supply(farm, 200) == 200, "Refill the single lane");
        produce(h, farm, item("nouveau_magebloom_crop"), "nouveau_magebloom", 3);
        h.assertTrue(supply(farm, 200) == 200, "Refill the single lane");
        produce(h, farm, item("nouveau_sourceberry_bush"), "nouveau_sourceberry_bush", 3);
        h.assertTrue(farm.stored(Infusion.NUTRIENT) == 0, "Consumed exactly 600 mB");
        h.succeed();
    }
}
