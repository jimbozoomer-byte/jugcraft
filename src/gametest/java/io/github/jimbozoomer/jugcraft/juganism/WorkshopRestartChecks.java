package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.BLASTING;
import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.FARMING;

/** Optional two-process test of the workshop controls on an isolated floor above the old fixture. */
public final class WorkshopRestartChecks {
    private static final BlockPos INFUSER = new BlockPos(5, 86, 7);
    private static final BlockPos BIN = INFUSER.south(2), STORE = INFUSER.south(4);
    private static final BlockPos SORTER = BIN.east(4), FORMULA = STORE.east(4);

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static ItemStack sample() {
        var stack = new ItemStack(Items.IRON_INGOT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Spare parts"));
        return stack;
    }

    public static void save(ServerLevel level) {
        level.setBlockAndUpdate(INFUSER, Station.INFUSER.tier(0).defaultBlockState());
        var unit = (WorkshopEntity)level.getBlockEntity(INFUSER);
        for (int i = 0; i < 3; i++) unit.ports.cycleSignal();
        unit.setItem(0, JuganismGearGameTests.item("osmium_ingot").copyWithCount(2));
        unit.setItem(WorkshopEntity.FEED, new ItemStack(Items.REDSTONE, 4));
        unit.energy().setAmount(257);
        level.setBlockAndUpdate(INFUSER.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());

        level.setBlockAndUpdate(BIN, Juganism.BINS.getFirst().defaultBlockState());
        var bin = (BinEntity)level.getBlockEntity(BIN);
        check(bin.store(sample()) == 1, "Store named ingot");
        bin.toggleLock();
        check(ItemStack.matches(bin.take(), sample()), "Leave empty locked bin");

        level.setBlockAndUpdate(STORE, Blocks.BARREL.defaultBlockState());
        var store = (Container)level.getBlockEntity(STORE);
        var tool = new ItemStack(MekaEquipment.tool);
        for (int i = 0; i < 3; i++)
            check(BLASTING.change(level, tool, true) && FARMING.change(level, tool, true), "Fit tool");
        BLASTING.cycleArea(tool);
        FARMING.cycleArea(tool);
        FARMING.cycleArea(tool);
        Chargeable.setEnergy(tool, 4321);
        store.setItem(0, tool);

        level.setBlockAndUpdate(SORTER, Juganism.sorter.defaultBlockState());
        var sorter = (SorterEntity)level.getBlockEntity(SORTER);
        sorter.assign(0, new ItemStack(Items.OAK_LOG));
        sorter.control(SorterMenu.Edit.SCOPE.button(0));
        sorter.control(SorterMenu.Edit.SCOPE.button(0));
        for (int i = 0; i < 64 && !logs(sorter); i++) sorter.control(SorterMenu.Edit.NEXT_TAG.button(0));
        check(logs(sorter), "Find logs tag");
        var card = JuganismGearGameTests.item("configuration_card");
        ConfigurationCard.configure(card, sorter, true);
        store.setItem(1, card);

        level.setBlockAndUpdate(FORMULA, Juganism.assemblicator.defaultBlockState());
        var formula = (FormulaEntity)level.getBlockEntity(FORMULA);
        check(formula.control(FormulaMenu.STOCK_CONTROL), "Enable formula reservations");
        QioRestartChecks.save(level);
    }

    private static boolean logs(SorterEntity sorter) {
        var tags = sorter.settings().tags();
        return tags.size() == 1 && tags.getFirst().slot() == 0 && tags.getFirst().id().toString().equals("minecraft:logs");
    }

    public static void resume(ServerLevel level) {
        var bin = (BinEntity)level.getBlockEntity(BIN);
        check(bin.locked() && bin.count() == 0 && ItemStack.matches(bin.label(), sample()), "Keep label, no stock");
        check(bin.store(new ItemStack(Items.IRON_INGOT)) == 0 && bin.store(sample()) == 1,
                "Empty bin still distinguishes the named item");
        var store = (Container)level.getBlockEntity(STORE);
        var tool = store.getItem(0);
        check(BLASTING.count(tool) == 3 && FARMING.count(tool) == 3 && BLASTING.radius(tool) == 0
                && FARMING.radius(tool) == 1 && Chargeable.energy(tool) == 4321, "Keep tool settings and charge");
        var sorter = (SorterEntity)level.getBlockEntity(SORTER);
        check(logs(sorter), "Keep sorter tag");
        sorter.assign(0, ItemStack.EMPTY);
        check(!logs(sorter), "Remove saved rule");
        ConfigurationCard.configure(store.getItem(1), sorter, false);
        check(logs(sorter), "Restore tag from carried card");
        var formula = (FormulaEntity)level.getBlockEntity(FORMULA);
        var plank = new ItemStack(Items.OAK_PLANKS);
        check(!formula.canPlaceItem(FormulaEntity.STOCK, plank), "Blank pattern still blocks reserved slots");
        check(formula.control(FormulaMenu.STOCK_CONTROL) && formula.canPlaceItem(FormulaEntity.STOCK, plank),
                "Disabling reservations reopens slots");
        var unit = (WorkshopEntity)level.getBlockEntity(INFUSER);
        check(unit.progress() == 5 && unit.energy().getAmount() == 7 && unit.ports.pulseLanes() == 1,
                "Five ticks paid before closing");
        unit.energy().setAmount(19_757);
        QioRestartChecks.resume(level);
    }

    public static void finish(ServerLevel level) {
        var unit = (WorkshopEntity)level.getBlockEntity(INFUSER);
        check(unit.ports.pulsed() && unit.ports.pulseLanes() == 0 && unit.progress() == 0
                && unit.status() == WorkshopEntity.Status.NEED_PULSE && unit.energy().getAmount() == 10_007
                && unit.getItem(0).getCount() == 1 && unit.getItem(1).getCount() == 1
                && unit.getItem(1).is(JuganismGearGameTests.item("basic_circuit").getItem()),
                "Finish one job on held high, no duplicate payment or second batch");
        QioRestartChecks.finish(level);
    }
}
