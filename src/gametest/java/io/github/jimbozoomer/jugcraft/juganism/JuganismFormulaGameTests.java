package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

import static io.github.jimbozoomer.jugcraft.juganism.FormulaEntity.*;

public final class JuganismFormulaGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(4, 3, 4);

    private record Bench(FormulaEntity machine, ServerPlayer player, FormulaMenu menu) {
        void press(GameTestHelper h, int button) {
            h.assertTrue(menu.clickMenuButton(player, button), "Rejected formula button " + button);
        }

        void record(GameTestHelper h, Item... inputs) {
            for (int i = 0; i < inputs.length; i++) machine.setItem(GRID + i, new ItemStack(inputs[i]));
            press(h, FormulaMenu.RECORD);
            for (int i = GRID; i < STOCK; i++) machine.removeItem(i, 1);
        }

        void pickaxe(GameTestHelper h) {
            record(h, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT,
                    Items.AIR, Items.STICK, Items.AIR, Items.AIR, Items.STICK, Items.AIR);
        }

        long store(GameTestHelper h, ItemStack item, long amount) {
            var port = ItemStorage.SIDED.find(h.getLevel(), machine.getBlockPos(), Direction.UP);
            if (port == null) throw new AssertionError("Missing upper supply port");
            try (var tx = Transaction.openOuter()) {
                long n = port.insert(ItemVariant.of(item), amount, tx);
                tx.commit();
                return n;
            }
        }

        int count(Item item) {
            int n = 0;
            for (int i = STOCK; i < OUT; i++) if (machine.getItem(i).is(item)) n += machine.getItem(i).getCount();
            return n;
        }

        void shift(int index) {
            menu.clicked(END + index, 0, ContainerInput.QUICK_MOVE, player);
        }
    }

    private static Bench bench(GameTestHelper h) {
        h.setBlock(AT, Juganism.assemblicator);
        var machine = h.getBlockEntity(AT, FormulaEntity.class);
        var player = TestPlayers.survivor(h);
        var pos = machine.getBlockPos();
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        machine.setItem(CARD, new ItemStack(Juganism.craftingFormula));
        machine.energy().setAmount(40_000);
        return new Bench(machine, player, new FormulaMenu(21, player.getInventory(), machine));
    }

    @GameTest(structure = ROOM)
    public void onlyCompleteIngredientGroupsAcceptDeliveries(GameTestHelper h) {
        var b = bench(h);
        var iron = new ItemStack(Items.IRON_INGOT);
        var wood = new ItemStack(Items.STICK);
        h.assertTrue(!b.menu.stockControl() && b.machine.canPlaceItemThroughFace(STOCK, wood, Direction.NORTH),
                "Keep existing builds unrestricted by default");
        b.press(h, FormulaMenu.STOCK_CONTROL);
        h.assertTrue(!b.menu.stockReady() && b.store(h, wood, 1) == 0, "Blank card must close the supply slots");
        b.pickaxe(h);
        h.assertTrue(b.menu.stockReady() && b.menu.reservation(STOCK).is(Items.IRON_INGOT)
                && b.menu.reservation(STOCK + 3).is(Items.STICK) && b.menu.reservation(OUT - 1).isEmpty(),
                "Use only three complete repeats of the 3 iron and 2 sticks");
        var named = wood.copy();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        h.assertTrue(b.store(h, named, 1) == 0 && b.store(h, new ItemStack(Items.DIRT), 1) == 0
                && !b.machine.canPlaceItemThroughFace(STOCK, iron, Direction.DOWN), "Reject decorated, wrong and bottom inputs");
        h.assertTrue(b.store(h, wood, 2_000) == 6 * 64 && b.store(h, wood, 1) == 0
                && b.store(h, iron, 2_000) == 9 * 64, "A stick flood cannot steal the iron slots");
        b.press(h, FormulaMenu.STOCK_CONTROL);
        h.assertTrue(b.store(h, wood, 200) == 3 * 64, "Free all remaining space when stock control is off");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void hopperAndShiftClickReserveRepeatsAndProtectOldStacks(GameTestHelper h) {
        var b = bench(h);
        b.pickaxe(h);
        b.machine.setItem(STOCK, new ItemStack(Items.STICK, 20));
        b.press(h, FormulaMenu.STOCK_CONTROL);
        b.player.getInventory().setItem(9, new ItemStack(Items.STICK, 2));
        b.player.getInventory().setItem(10, new ItemStack(Items.DIRT, 7));
        b.shift(0);
        b.shift(1);
        h.assertTrue(b.player.getInventory().getItem(9).isEmpty() && b.player.getInventory().getItem(10).getCount() == 7
                && b.machine.getItem(STOCK).getCount() == 20 && b.machine.getItem(STOCK + 3).getCount() == 2,
                "Shift-click must skip old stacks even when the item would merge");
        h.setBlock(AT.above(), Blocks.HOPPER);
        var hopper = h.getBlockEntity(AT.above(), HopperBlockEntity.class);
        hopper.setItem(0, new ItemStack(Items.DIRT));
        hopper.setItem(1, new ItemStack(Items.IRON_INGOT, 3));
        b.press(h, FormulaMenu.ONCE);
        h.runAfterDelay(85, () -> {
            h.assertTrue(hopper.getItem(0).is(Items.DIRT) && hopper.getItem(1).isEmpty()
                    && b.machine.getItem(OUT).is(Items.IRON_PICKAXE) && b.menu.energy() == 36_000,
                    "The hopper and shift-click together supplied exactly one pickaxe");
            h.assertTrue(b.count(Items.IRON_INGOT) == 0 && b.count(Items.STICK) == 20
                    && b.machine.getItem(STOCK).getCount() == 20, "Crafting must leave old off-pattern stacks alone");
            b.menu.clicked(STOCK, 0, ContainerInput.QUICK_MOVE, b.player);
            h.assertTrue(b.machine.getItem(STOCK).isEmpty() && b.player.getInventory().countItem(Items.STICK) == 20,
                    "Off-pattern supplies remain removable");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void savedControlFollowsCurrentFormulaAndRejectsStaleCards(GameTestHelper h) {
        var b = bench(h);
        b.pickaxe(h);
        b.press(h, FormulaMenu.STOCK_CONTROL);
        var regs = h.getLevel().registryAccess();
        var saved = b.machine.saveWithoutMetadata(regs);
        b.press(h, FormulaMenu.STOCK_CONTROL);
        b.machine.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        var iron = new ItemStack(Items.IRON_INGOT);
        h.runAfterDelay(3, () -> {
            h.assertTrue(b.menu.stockControl() && b.menu.stockReady() && b.store(h, iron, 1) == 1,
                    "Remember reserved supply slots even for an idle machine");
            var card = b.machine.removeItem(CARD, 1);
            h.assertTrue(b.store(h, iron, 1) == 0, "Removing a formula immediately closes the ports");
            var invalid = card.copy();
            invalid.set(Juganism.formulaData, new CraftingFormula(card.get(Juganism.formulaData).grid(), Jugcraft.id("missing_job")));
            b.machine.setItem(CARD, invalid);
            h.assertTrue(b.store(h, iron, 1) == 0, "Do not let a stale job authorize the new card");
        });
        h.runAfterDelay(7, () -> {
            h.assertTrue(!b.menu.stockReady() && b.store(h, iron, 1) == 0, "Unknown recipe must stay closed");
            b.press(h, FormulaMenu.ERASE);
            h.assertTrue(b.menu.stockControl() && b.store(h, iron, 1) == 0, "Erasing cannot silently open the machine");
            b.record(h, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.AIR, Items.OAK_PLANKS, Items.OAK_PLANKS);
            h.assertTrue(b.store(h, new ItemStack(Items.OAK_PLANKS), 4) == 4 && b.store(h, iron, 1) == 0
                    && b.count(Items.IRON_INGOT) == 1, "Use the replacement pattern and preserve the old iron");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void reservedCakeSuppliesWaitForRemainderSpace(GameTestHelper h) {
        var b = bench(h);
        b.record(h, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET,
                Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT);
        b.press(h, FormulaMenu.STOCK_CONTROL);
        h.assertTrue(b.store(h, new ItemStack(Items.MILK_BUCKET), 3) == 3
                && b.store(h, new ItemStack(Items.SUGAR), 2) == 2
                && b.store(h, new ItemStack(Items.EGG), 1) == 1
                && b.store(h, new ItemStack(Items.WHEAT), 3) == 3, "All nine formula cells supplied");
        for (int i = OUT + 1; i < END; i++) b.machine.setItem(i, new ItemStack(Items.STONE, 64));
        b.press(h, FormulaMenu.ONCE);
        h.runAfterDelay(7, () -> {
            h.assertTrue(b.menu.status() == Status.FULL_OUTPUT && b.menu.energy() == 40_000
                    && b.count(Items.MILK_BUCKET) == 3, "No work until all remainders fit");
            b.machine.setItem(OUT + 1, new ItemStack(Items.BUCKET, 13));
        });
        h.runAfterDelay(58, () -> {
            h.assertTrue(b.machine.getItem(OUT).is(Items.CAKE) && b.machine.getItem(OUT + 1).is(Items.BUCKET)
                    && b.machine.getItem(OUT + 1).getCount() == 16 && b.menu.energy() == 36_000,
                    "One cake and three empty buckets at the ordinary cost");
            for (int i = STOCK; i < OUT; i++) h.assertTrue(b.machine.getItem(i).isEmpty(), "Consume one complete set");
            h.succeed();
        });
    }
}
