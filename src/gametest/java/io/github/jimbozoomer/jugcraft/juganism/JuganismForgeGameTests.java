package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.juganism.EngineeringForge.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class JuganismForgeGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);
    private static ForgeEntity place(GameTestHelper h, int index, int x) {
        var pos = h.absolutePos(AT).east(x);
        var forge = Juganism.FORGES.get(index);
        h.getLevel().setBlockAndUpdate(pos, forge.defaultBlockState());
        return (ForgeEntity)h.getLevel().getBlockEntity(pos);
    }
    private static void run(GameTestHelper h, ForgeEntity unit, int ticks) {
        for (int i = 0; i < ticks; i++) unit.run(h.getLevel());
    }
    private static void reload(GameTestHelper h, ForgeEntity unit) {
        var reg = h.getLevel().registryAccess();
        var saved = unit.saveWithoutMetadata(reg);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void fromFirstInfuserToBothForges(GameTestHelper h) {
        var c = item("basic_circuit");
        var a = item("infused_alloy");
        var m = item("metallurgic_infuser");
        var s = item("steel_casing");
        var i = new ItemStack(Items.IRON_INGOT);
        var o = item("osmium_ingot");
        h.assertTrue(craft(h, i,s,i, c,m,c, i,a,i).is(Juganism.FORGES.get(0).asItem()), "Alloy Forge grid");
        h.assertTrue(craft(h, c,o,c, o,s,o, a,m,a).is(Juganism.FORGES.get(5).asItem()), "Circuit Forge grid");
        for (int family : new int[]{0, 5}) {
            var frame = new ItemStack(Juganism.FORGES.get(family));
            int tier = 0;
            for (String level : new String[]{"basic","advanced","elite","ultimate"}) {
                var cube = item(level + "_energy_cube");
                Chargeable.setEnergy(cube, 6_000);
                var circuit = item(level + "_circuit");
                var alloy = switch(tier) {
                    case 0 -> new ItemStack(Items.REDSTONE);
                    case 1 -> a;
                    case 2 -> item("reinforced_alloy");
                    default -> item("atomic_alloy");
                };
                var metal = switch(tier) {
                    case 0 -> i;
                    case 1 -> o;
                    case 2 -> new ItemStack(Items.GOLD_INGOT);
                    default -> new ItemStack(Items.DIAMOND);
                };
                frame = family == 0
                        ? craft(h, circuit,cube,circuit, circuit,frame,circuit, alloy,metal,alloy)
                        : craft(h, circuit,cube,circuit, alloy,frame,alloy, circuit,metal,circuit);
                tier++;
                h.assertTrue(frame.is(Juganism.FORGES.get(family + tier).asItem())
                        && Chargeable.energy(frame) == 6000L * tier, "Upgrade " + family + " / " + level);
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void completeAtomicBillAndBlockTiming(GameTestHelper h) {
        var unit = place(h, 0, 0);
        unit.energy.setAmount(80_000);
        unit.setItem(input(0), new ItemStack(Items.IRON_BLOCK));
        unit.setItem(0, new ItemStack(Items.REDSTONE_BLOCK));
        unit.setItem(1, item("diamond_dust").copyWithCount(18));
        unit.setItem(2, item("refined_obsidian_dust").copyWithCount(35));
        run(h, unit, 3);
        h.assertTrue(unit.balance(2) == 350 && unit.energy.getAmount() == 80_000 && unit.progress(0) == 0,
                "One short reservoir holds the entire chain before JE is spent");
        unit.setItem(2, item("refined_obsidian_dust"));
        run(h, unit, 200);
        unit.configure(1);
        reload(h, unit);
        unit.setItem(output(0), item("atomic_alloy").copyWithCount(56));
        run(h, unit, 20);
        h.assertTrue(unit.energy.getAmount() == 60_000 && unit.balance(0) == 90, "Blocked nine-piece output pauses");
        unit.setItem(output(0), ItemStack.EMPTY);
        run(h, unit, 399);
        h.assertTrue(unit.getItem(output(0)).isEmpty() && unit.balance(1) == 180, "Last tick not yet paid");
        run(h, unit, 1);
        var stack = unit.getItem(output(0));
        h.assertTrue(stack.is(item("atomic_alloy").getItem()) && stack.getCount() == 9
                && unit.energy.getAmount() == 20_000 && unit.balance(0) + unit.balance(1) + unit.balance(2) == 0,
                "Iron block finishes all three steps at prior target in 600 paid ticks");
        unit.setItem(input(0), new ItemStack(Items.IRON_INGOT));
        unit.setItem(0, new ItemStack(Items.REDSTONE));
        unit.setItem(output(0), ItemStack.EMPTY);
        run(h, unit, 100);
        h.assertTrue(unit.getItem(output(0)).is(item("infused_alloy").getItem()), "Next job follows new target");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void nineLinesShareOneBalance(GameTestHelper h) {
        var factory = place(h, 9, 0);
        factory.energy.setAmount(360_000);
        factory.setItem(input(0), item("osmium_ingot").copyWithCount(9));
        factory.setItem(0, new ItemStack(Items.REDSTONE_BLOCK, 2));
        for (int cell = 1; cell <= 3; cell++) factory.setItem(cell, new ItemStack(ForgeRecipes.alloy(cell), cell == 3 ? 16 : 18));
        factory.configure(0);
        run(h, factory, 200);
        int completed = 0;
        for (int i = 0; i < 9; i++) if (factory.getItem(output(i)).is(item("ultimate_circuit").getItem())) completed++;
        h.assertTrue(completed == 8 && factory.balance(0) == 20 && factory.balance(3) == 0
                && factory.energy.getAmount() == 200_000, "Only eight complete bills can run. The ninth must wait");
        factory.setItem(3, item("atomic_alloy").copyWithCount(2));
        run(h, factory, 200);
        for (int i = 0; i < 9; i++) h.assertTrue(factory.getItem(output(i)).getCount() == 1, "One per line");
        h.assertTrue(factory.energy.getAmount() == 180_000 && factory.balance(0) == 0, "All nine paid exactly once");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void keepContentsWhenMiningAndUpgrading(GameTestHelper h) {
        var world = h.getLevel();
        var unit = place(h, 5, 0);
        unit.configure(1);
        unit.energy.setAmount(65_000);
        unit.setItem(input(0), item("osmium_block").copyWithCount(2));
        unit.setItem(0, new ItemStack(Items.REDSTONE_BLOCK, 3));
        unit.setItem(MUFFLER, new ItemStack(Juganism.mufflingUpgrade, 2));
        unit.setItem(1, item("infused_alloy").copyWithCount(7));
        run(h, unit, 150);
        var pos = unit.getBlockPos();
        var drop = Block.getDrops(unit.getBlockState(), world, pos, unit, TestPlayers.survivor(h), ItemStack.EMPTY).getFirst();
        world.removeBlock(pos, false);
        var c = item("basic_circuit");
        var battery = item("basic_energy_cube");
        Chargeable.setEnergy(battery, 1_000_000);
        var r = new ItemStack(Items.REDSTONE);
        var result = craft(h, c,battery,c, r,drop,r, c,new ItemStack(Items.IRON_INGOT),c);
        h.assertTrue(result.has(Juganism.forgeSettings) && result.has(DataComponents.CONTAINER), "Portable settings and slots");
        unit = place(h, 6, 0);
        unit.applyComponentsFromItemStack(result);
        h.assertTrue(unit.energy.getAmount() == 1_050_000 && unit.balance(0) == 270 && unit.balance(1) == 7
                && unit.desired() == 1 && unit.getItem(MUFFLER).getCount() == 2 && unit.progress(0) > 0,
                "Charged cube, saved work, settings and hidden cells survive upgrade");
        run(h, unit, 249);
        h.assertTrue(unit.getItem(output(0)).isEmpty(), "Block batch takes 400 ticks");
        run(h, unit, 1);
        h.assertTrue(unit.getItem(output(0)).getCount() == 9 && unit.getItem(input(0)).getCount() == 1
                && unit.energy.getAmount() == 1_025_000 && unit.balance(0) == 90 && unit.balance(1) == 7,
                "One batch debited after transfer, including surplus JE");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void onlyPayForMissingStepsAndCommittedInfusions(GameTestHelper h) {
        var unit = place(h, 0, 0);
        var dust = item("diamond_dust");
        dust.set(DataComponents.CUSTOM_NAME, Component.literal("Display"));
        h.assertTrue(!unit.canPlaceItem(1, dust) && !unit.canPlaceItem(1, new ItemStack(Items.DIAMOND))
                && !unit.canPlaceItem(2, item("refined_obsidian_ingot")), "Reject named and unground feed");
        var port = FluidStorage.SIDED.find(h.getLevel(), unit.getBlockPos(), Direction.DOWN);
        var diamond = FluidVariant.of(PetroFluids.GASES.get("infusion_diamond").fluid());
        var carbon = FluidVariant.of(PetroFluids.GASES.get("infusion_carbon").fluid());
        long mb = FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.insert(diamond, 20 * mb + 1, tx) == 20 * mb, "Whole units only");
        }
        h.assertTrue(unit.balance(1) == 0, "Rollback restores the reservoir");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.insert(carbon, 20 * mb, tx) == 0 && port.insert(diamond, 20 * mb, tx) == 20 * mb,
                    "Only one of three supply gases");
            tx.commit();
        }
        var battery = item("energy_tablet");
        Chargeable.setEnergy(battery, 20_000);
        unit.setItem(POWER, battery);
        unit.setItem(2, item("enriched_refined_obsidian"));
        unit.setItem(input(0), item("infused_alloy"));
        run(h, unit, 200);
        h.assertTrue(unit.getItem(output(0)).is(item("atomic_alloy").getItem()) && unit.balance(2) == 40
                && unit.energy.getAmount() == 0 && Chargeable.energy(battery) == 0, "Skip the already completed step");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 200)
    public void sidedOutputAndScheduledWork(GameTestHelper h) {
        var unit = place(h, 0, 0);
        var pos = unit.getBlockPos();
        var world = h.getLevel();
        world.setBlockAndUpdate(pos.west(), Blocks.BARREL.defaultBlockState());
        unit.configure(1);
        unit.energy.setAmount(10_000);
        h.assertTrue(unit.canPlaceItemThroughFace(input(0), new ItemStack(Items.IRON_INGOT), Direction.EAST)
                && !unit.canPlaceItemThroughFace(input(0), new ItemStack(Items.IRON_INGOT), Direction.WEST)
                && unit.canPlaceItemThroughFace(0, new ItemStack(Items.REDSTONE), Direction.UP), "Default face roles");
        unit.setItem(0, new ItemStack(Items.REDSTONE));
        unit.setItem(input(0), new ItemStack(Items.IRON_INGOT));
        h.succeedWhen(() -> {
            var barrel = (net.minecraft.world.Container)world.getBlockEntity(pos.west());
            h.assertTrue(barrel.getItem(0).is(item("infused_alloy").getItem()) && unit.getItem(output(0)).isEmpty()
                    && !unit.getBlockState().getValue(LIT), "Eject to the barrel and stop ticking");
        });
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void laserMustAimAtRearAndRemainContinuous(GameTestHelper h) {
        var world = h.getLevel();
        var unit = place(h, 0, 0);
        var pos = unit.getBlockPos();
        long now = world.getGameTime();
        for (long tick = now - 4_799; tick < now; tick++) unit.illuminate(tick, 1);
        var source = pos.south(2);
        world.setBlockAndUpdate(source, Juganism.laser.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.NORTH));
        var emitter = (WorkshopLaser.Cell)world.getBlockEntity(source);
        emitter.energy.setAmount(40_000);
        emitter.send(world);
        h.assertTrue(unit.bonus(now) == 50 && unit.energy.getAmount() == 0 && emitter.energy.getAmount() == 30_000,
                "Rear beam supplies speed and spends exactly 10,000 JE");
        unit.configure(1);
        unit.energy.setAmount(10_000);
        unit.setItem(input(0), new ItemStack(Items.IRON_INGOT));
        unit.setItem(0, new ItemStack(Items.REDSTONE));
        run(h, unit, 66);
        h.assertTrue(unit.getItem(output(0)).isEmpty(), "Boost must not round a partial item up");
        run(h, unit, 1);
        h.assertTrue(unit.getItem(output(0)).getCount() == 1 && unit.energy.getAmount() == 3300,
                "50 percent faster, still paying per tick");
        h.assertTrue(unit.bonus(now + 2) == 0, "Beam lost");
        unit.illuminate(now + 2, 1);
        h.assertTrue(unit.bonus(now + 2) == 0, "Gap resets warmup");

        var twin = place(h, 0, 3);
        var relayPos = twin.getBlockPos().south(2);
        var direction = net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
        world.setBlockAndUpdate(relayPos, Juganism.amplifier.defaultBlockState().setValue(direction, Direction.NORTH));
        var relay = (WorkshopLaser.Cell)world.getBlockEntity(relayPos);
        relay.energy.setAmount(80_000);
        for (var side : new Direction[]{Direction.EAST, Direction.WEST}) {
            var at = relayPos.relative(side);
            world.setBlockAndUpdate(at, Juganism.laser.defaultBlockState().setValue(direction, side.getOpposite()));
            var laser = (WorkshopLaser.Cell)world.getBlockEntity(at);
            laser.energy.setAmount(10_000);
            laser.send(world);
        }
        for (long tick = now - 4_799; tick < now; tick++) twin.illuminate(tick, 2);
        relay.send(world);
        h.assertTrue(twin.bonus(now) == 100 && relay.energy.getAmount() == 80_000,
                "Two distinct live sources through an Amplifier");
        var side = twin.getBlockPos().north(2);
        world.setBlockAndUpdate(side, Juganism.laser.defaultBlockState().setValue(direction, Direction.SOUTH));
        var front = (WorkshopLaser.Cell)world.getBlockEntity(side);
        front.energy.setAmount(10_000);
        front.send(world);
        h.assertTrue(twin.energy.getAmount() == 10_000, "Front supplies ordinary power");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void forgedBillsForEveryTier(GameTestHelper h) {
        for (boolean circuit : new boolean[]{false, true}) {
            var unit = place(h, circuit ? 5 : 0, circuit ? 2 : 0);
            var recipes = ForgeRecipes.of(circuit);
            for (int tier = 1; tier <= unit.forge.tiers; tier++) {
                unit.configure(tier);
                unit.setItem(input(0), circuit ? item("osmium_ingot") : new ItemStack(Items.IRON_INGOT));
                unit.setItem(0, new ItemStack(Items.REDSTONE, circuit ? 2 : 1));
                for (int i = 1; i < tier; i++) unit.setItem(i, circuit ? new ItemStack(ForgeRecipes.alloy(i), 2) :
                        i == 1 ? item("diamond_dust").copyWithCount(2) : item("refined_obsidian_dust").copyWithCount(4));
                int ticks = circuit ? 200 : tier * 100;
                unit.energy.setAmount(ticks * 100L - 1);
                run(h, unit, ticks + 10);
                h.assertTrue(unit.energy.getAmount() == 99 && unit.getItem(output(0)).isEmpty(),
                        "One JE short prevents completion at tier " + tier);
                unit.energy.setAmount(100);
                run(h, unit, 1);
                h.assertTrue(unit.getItem(output(0)).is(recipes.output(tier)) && unit.getItem(output(0)).getCount() == 1,
                        "Correct target, tier " + tier);
                for (int i = 0; i < unit.forge.cells; i++)
                    h.assertTrue(unit.balance(i) == 0, "Exact cost for " + tier + " cell " + i);
                unit.setItem(output(0), ItemStack.EMPTY);
            }
        }
        h.succeed();
    }
}
