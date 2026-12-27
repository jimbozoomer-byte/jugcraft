package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismQuantumGameTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismNetworkGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6,3,6);

    private static NetworkMenu watch(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Juganism.networkTablet));
        return new NetworkMenu(1, player.getInventory(), null, InteractionHand.MAIN_HAND);
    }

    @GameTest(structure = ROOM)
    public void committedEnergyAndResourceFlowsOnly(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var source = place(world, h.absolutePos(AT), player);
        var menu = watch(player);
        var second = watch(player);
        var link = source.link();
        fill(source, false);
        try (var outer = Transaction.openOuter()) {
            try (var child = outer.openNested()) {
                link.power.insert(777, child);
                child.commit();
            }
        }
        menu.sample(player, false);
        h.assertTrue(menu.stock() == 0 && menu.input() == 0 && menu.output() == 0, "Rollback nested and simulated transfers");
        menu.removed(player);
        fill(source, true);
        second.sample(player, false);
        h.assertTrue(second.input() == 123456789 && second.stock() == 123456789 && second.active(0)
                && second.devices(0) == 1, "Another viewer still measures the same live channel");
        for (int tab = 1; tab <= 4; tab++) {
            second.clickMenuButton(player, NetworkMenu.TABS + tab);
            long expected = switch (tab) {
                case 1 -> 37;
                case 2 -> 2000 * QuantumStore.MB;
                case 3 -> 1000 * QuantumStore.MB;
                default -> 600;
            };
            h.assertTrue(second.stock() == expected && second.input() == 0, "Independent meter " + tab);
            try (var tx = Transaction.openOuter()) {
                switch (tab) {
                    case 1 -> link.items.extract(link.items.variant, 9, tx);
                    case 2 -> link.liquid.extract(link.liquid.variant, 9, tx);
                    case 3 -> link.gas.extract(link.gas.variant, 9, tx);
                }
                tx.commit();
            }
            second.sample(player, false);
            h.assertTrue(second.output() == (tab == 4 ? 0 : 9), "Track committed quantities exactly");
        }
        second.removed(player);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void byFamilyWithoutCountingSimulations(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var port = place(world, pos, player);
        var link = port.link();
        link.power.setAmount(10_000_000);
        var menu = watch(player);
        for (int i = 0; i < 5; i++) {
            var p = pos.east(i + 1);
            var machine = Juganism.CHARGERS.get(i);
            world.setBlockAndUpdate(p, machine.defaultBlockState());
            var node = (ChargerEntity)world.getBlockEntity(p);
            node.assign(player);
            node.configure(0, true, 0, Direction.SOUTH);
            node.join();
            if (i == 4) {
                node.dock(world, 3210);
                continue;
            }
            world.setBlockAndUpdate(p.south(), Juganism.CUBES.getLast().defaultBlockState().setValue(FACING, Direction.SOUTH));
            node.pulse(world);
        }
        try (var tx = Transaction.openOuter()) {
            link.power.extract(190, tx);
            tx.commit();
        }
        menu.sample(player, false);
        h.assertTrue(menu.amount(0) == 190 && menu.devices(0) == 1 && menu.amount(5) == 3210, "Separate direct debits");
        for (int i = 0; i < 4; i++) h.assertTrue(menu.amount(i + 1) == Juganism.CUBES.get(i).rate
                && menu.devices(i + 1) == 1, "Tier " + i + " counted once");
        h.assertTrue(menu.output() == 343400 && link.power.getAmount() == 10_000_000 - menu.output(), "Conserve energy");
        world.removeBlock(pos.east(), false);
        menu.sample(player, false);
        h.assertTrue(menu.output() == 0 && menu.devices(1) == 0, "No stale output or removed devices");
        menu.removed(player);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void viewingNeverCreatesLinksAndSelectionIsPersonal(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var other = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var source = place(world, pos, player);
        source.tune(15);
        source.link().power.setAmount(940);
        var console = pos.north();
        world.setBlockAndUpdate(console, Juganism.networkController.defaultBlockState());
        player.snapTo(Vec3.atBottomCenterOf(console.east()));
        var first = new NetworkMenu(1, player.getInventory(), console, null);
        h.assertTrue(first.clickMenuButton(player, 15) && first.stock() == 940 && first.active(15), "See own link");
        h.assertTrue(!first.clickMenuButton(other, 1) && !first.clickMenuButton(player, 21), "Reject wrong viewer and tab");
        world.removeBlock(console, false);
        h.assertTrue(!first.stillValid(player), "Console lost");
        first.removed(player);
        var next = watch(player);
        h.assertTrue(next.frequency() == 15 && next.stock() == 940, "Remember selection for connected player");
        var guest = watch(other);
        guest.clickMenuButton(other, 15);
        var store = QuantumStore.get(world);
        h.assertTrue(!guest.active(15) && guest.stock() == 0 && store.peek(new QuantumStore.Key(other.getUUID(), 15)) == null,
                "A guest sees no private content and read-only viewing creates no frequency");
        other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.assertTrue(!guest.stillValid(other), "Swapping out tablet invalidates screen");
        next.removed(player);
        guest.removed(other);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void controllerAndTabletConvertBothWays(GameTestHelper h) {
        var world = h.getLevel();
        var result = new ItemStack(Juganism.networkController);
        for (int i = 0; i < 2; i++) {
            var grid = CraftingInput.of(1,1,java.util.List.of(result));
            result = world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, world).orElseThrow().value().assemble(grid);
            h.assertTrue(result.getCount() == 1 && result.is(i == 0 ? Juganism.networkTablet : Juganism.networkController.asItem()),
                    "One to one conversion");
        }
        h.succeed();
    }
}
