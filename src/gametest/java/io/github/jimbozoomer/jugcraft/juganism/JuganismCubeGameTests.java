package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.EnergyCubeMenu.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismCubeGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos BASE = new BlockPos(4, 3, 6);

    private static EnergyCubeEntity place(GameTestHelper h, int index) {
        var pos = h.absolutePos(BASE.east(index));
        h.getLevel().setBlockAndUpdate(pos, Juganism.CUBES.get(index).defaultBlockState());
        return (EnergyCubeEntity)h.getLevel().getBlockEntity(pos);
    }

    private static ServerPlayer open(GameTestHelper h, EnergyCubeEntity cube) {
        var player = TestPlayers.survivor(h);
        var pos = cube.getBlockPos();
        player.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        player.getInventory().clearContent();
        var state = cube.getBlockState();
        ((EnergyCubeBlock)state.getBlock()).useWithoutItem(state, h.getLevel(), pos, player,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
        h.assertTrue(player.containerMenu instanceof EnergyCubeMenu && player.containerMenu.stillValid(player),
                "Use empty hand to inspect cube");
        return player;
    }

    @GameTest(structure = ROOM)
    public void inputAndOutputMetersRespectRolledBackTransfers(GameTestHelper h) {
        var world = h.getLevel();
        for (int i = 0; i < 4; i++) {
            var cube = place(h, i);
            long rate = Juganism.CUBES.get(i).rate;
            var out = cube.port(Direction.NORTH);
            long next = world.getGameTime() + 1;
            try (var tx = Transaction.openOuter()) {
                cube.port(Direction.EAST).insert(rate, tx);
            }
            h.assertTrue(cube.received(next) == 0 && cube.energy().getAmount() == 0, "Simulated fill");
            try (var tx = Transaction.openOuter()) {
                var in = cube.port(Direction.DOWN);
                h.assertTrue(in.insert(91, tx) == 91 && in.extract(1, tx) == 0 && out.insert(1, tx) == 0, "Direction");
                try (var nested = tx.openNested()) {
                    h.assertTrue(cube.port(Direction.UP).insert(rate, nested) == rate - 91
                            && out.extract(rate, nested) == rate, "Both directions have independent limits");
                }
                h.assertTrue(cube.port(Direction.WEST).insert(rate, tx) == rate - 91
                        && cube.port(Direction.SOUTH).insert(1, tx) == 0, "All inputs share one allowance");
                h.assertTrue(out.extract(rate, tx) == rate && out.extract(1, tx) == 0, "Output cap");
                tx.commit();
            }
            h.assertTrue(cube.received(next) == rate && cube.delivered(next) == rate && cube.energy().getAmount() == 0,
                    "Throughput when net change is zero");
            h.assertTrue(cube.received(next + 1) == 0 && cube.delivered(next + 1) == 0, "No stale rate");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void privateTraysShareOneLimitWithCablesAndReturnOnClose(GameTestHelper h) {
        var cube = place(h, 0);
        var a = open(h, cube);
        var b = open(h, cube);
        var one = (EnergyCubeMenu)a.containerMenu;
        var two = (EnergyCubeMenu)b.containerMenu;
        var tool = item("energy_tablet");
        a.getInventory().setItem(9, tool);
        h.assertTrue(!one.getSlot(CHARGE).mayPlace(new ItemStack(Items.STONE))
                && !one.quickMoveStack(a, 2).isEmpty() && one.getSlot(CHARGE).hasItem()
                && !one.getSlot(DRAIN).hasItem(), "Quick transfer defaults to charge");
        var battery = item("energy_tablet");
        Chargeable.setEnergy(battery, 10_000);
        one.getSlot(DRAIN).set(battery);
        two.getSlot(CHARGE).set(item("energy_tablet"));
        try (var tx = Transaction.openOuter()) {
            cube.port(Direction.DOWN).insert(1200, tx);
            cube.port(Direction.NORTH).extract(80, tx);
            tx.commit();
        }
        one.broadcastChanges();
        two.broadcastChanges();
        one.broadcastChanges();
        h.assertTrue(Chargeable.energy(battery) == 7200 && Chargeable.energy(one.getSlot(CHARGE).getItem()) == 3920
                && Chargeable.energy(two.getSlot(CHARGE).getItem()) == 0 && cube.energy().getAmount() == 0,
                "Cables and all four trays share both port limits");
        a.closeContainer();
        int found = 0;
        long saved = 0;
        for (int i = 0; i < a.getInventory().getContainerSize(); i++) {
            var stack = a.getInventory().getItem(i);
            found += stack.getCount();
            saved += Chargeable.energy(stack);
        }
        h.assertTrue(found == 2 && saved == 11120 && !one.getSlot(DRAIN).hasItem()
                && !one.getSlot(CHARGE).hasItem() && two.getSlot(CHARGE).hasItem(), "Two private items returned");
        b.closeContainer();
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void rotatePortAndRejectStaleMenus(GameTestHelper h) {
        var cube = place(h, 3);
        cube.energy().setAmount(255_123_456);
        var player = open(h, cube);
        var menu = (EnergyCubeMenu)player.containerMenu;
        h.assertTrue(menu.stored() == 255_123_456 && !menu.clickMenuButton(player, 6)
                && !menu.clickMenuButton(player, -1), "Large reserve and invalid face");
        for (int i = 0; i < SIDES.size(); i++) {
            h.assertTrue(menu.clickMenuButton(player, i) && menu.output() == i
                    && cube.getBlockState().getValue(FACING) == SIDES.get(i)
                    && cube.port(SIDES.get(i)).supportsExtraction()
                    && cube.port(SIDES.get(i).getOpposite()).supportsInsertion(), "Output side " + i);
        }
        menu.getSlot(CHARGE).set(item("energy_tablet"));
        h.getLevel().removeBlock(cube.getBlockPos(), false);
        var replacement = place(h, 3);
        menu.broadcastChanges();
        h.assertTrue(!menu.clickMenuButton(player, 2) && !menu.stillValid(player)
                && Chargeable.energy(menu.getSlot(CHARGE).getItem()) == 0
                && replacement.getBlockState().getValue(FACING) == Direction.NORTH, "Removed device rejected");
        player.closeContainer();
        h.succeed();
    }
}
