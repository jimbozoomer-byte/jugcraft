package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.FissionPlant.MB;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismFissionGameTests.gas;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismFusionGameTests.supply;
import static io.github.jimbozoomer.jugcraft.juganism.ReactorLogic.MODE;
import static io.github.jimbozoomer.jugcraft.juganism.ReactorLogic.Mode;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class JuganismLogicGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos BASE = new BlockPos(3, 1, 3), CENTER = new BlockPos(5, 4, 5);

    private static void click(ServerPlayer player, BlockPos at, boolean sneak, Mode expected) {
        var world = player.level();
        var state = world.getBlockState(at);
        player.snapTo(at.getX() - 1.5, at.getY(), at.getZ() + .5, -90, 0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        player.setShiftKeyDown(sneak);
        var hit = new BlockHitResult(Vec3.atCenterOf(at).add(-.5, 0, 0), Direction.WEST, at, false);
        var result = ((ReactorLogic)state.getBlock()).useWithoutItem(state, world, at, player, hit);
        player.setShiftKeyDown(false);
        if (!result.consumesAction() || world.getBlockState(at).getValue(MODE) != expected)
            throw new AssertionError("Expected " + expected + " after " + (sneak ? "changing" : "reading") + " the adapter");
    }

    private static void set(ServerLevel world, BlockPos at, Mode mode) {
        var state = world.getBlockState(at);
        world.removeBlock(at, false);
        world.setBlockAndUpdate(at, state.setValue(MODE, mode));
    }

    private static int signal(ServerLevel world, BlockPos pos) {
        return world.getSignal(pos, Direction.EAST); // receiver immediately west of the adapter
    }

    @GameTest(structure = ROOM)
    public void adapterControlsShowLivePowerAndRejectStaleRequests(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var at = base.offset(0, 2, 1);
        var rig = JuganismFissionGameTests.place(world, base);
        var player = TestPlayers.survivor(h);
        var main = rig.fuel().resolve();
        rig.fill(5, 5000);
        click(player, at, false, Mode.STOP);
        var menu = (ReactorLogicMenu)player.containerMenu;
        h.assertTrue(!menu.fusion && menu.signal() == 0 && menu.mode() == Mode.STOP, "Read the current input");
        h.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 5),
                "Ignore unrecognized commands");
        world.setBlockAndUpdate(at.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(menu.clickMenuButton(player, Mode.ACTIVATION.ordinal())
                && menu.mode() == Mode.ACTIVATION && menu.signal() == 15, "Show the live signal");
        main.tick(world);
        h.assertTrue(!main.enabled() && main.produced() == 0, "Choosing an input never presses Start");
        h.assertTrue(menu.clickMenuButton(player, Mode.DEPLETED.ordinal()) && menu.signal() < 0,
                "New monitor shows no data until the reactor publishes");
        main.tick(world);
        h.assertTrue(menu.clickMenuButton(player, Mode.DEPLETED.ordinal()) && menu.signal() == 0,
                "Full fuel supply leaves the monitor low");
        var other = TestPlayers.survivor(h);
        h.assertTrue(!menu.clickMenuButton(other, Mode.DISABLED.ordinal()), "Reject another viewer");
        world.removeBlock(at, false);
        world.setBlockAndUpdate(at, fissionLogic.defaultBlockState());
        h.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player, Mode.DISABLED.ordinal())
                && world.getBlockState(at).getValue(MODE) == Mode.STOP, "Cannot tune a replacement block");
        player.closeContainer();
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void oldStopActivationAndDisabled(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var at = base.offset(0, 2, 1);
        var rig = JuganismFissionGameTests.place(world, base);
        var player = TestPlayers.survivor(h);
        var main = rig.fuel().resolve();
        rig.fill(5, 5000);
        click(player, at, false, Mode.STOP);
        world.setBlockAndUpdate(at.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        main.toggle();
        main.tick(world);
        h.assertTrue(main.status() == FissionPlant.Status.REDSTONE && main.produced() == 0, "Existing stop input");
        click(player, at, true, Mode.ACTIVATION);
        main.tick(world);
        h.assertTrue(main.produced() == 1, "Powered and started");
        world.removeBlock(at.west(), false);
        main.tick(world);
        h.assertTrue(main.status() == FissionPlant.Status.REDSTONE, "Unpowered activation pauses operation");
        main.toggle();
        world.setBlockAndUpdate(at.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        main.tick(world);
        h.assertTrue(!main.enabled() && main.produced() == 0, "An external input cannot override manual stop");
        click(player, at, true, Mode.DISABLED);
        main.toggle();
        main.tick(world);
        h.assertTrue(main.produced() == 1 && signal(world, at) == 0, "Disabled ignores the signal and emits none");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void wasteThresholdDirectionAndTeardown(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var at = base.offset(0, 2, 1);
        var rig = JuganismFissionGameTests.place(world, base);
        set(world, at, Mode.THRESHOLD);
        world.setBlockAndUpdate(at.above(), fissionLogic.defaultBlockState());
        world.setBlockAndUpdate(at.west(), Blocks.REDSTONE_LAMP.defaultBlockState());
        var main = rig.fuel().resolve();
        var saved = new ItemStack(fissionPort);
        saved.set(fissionContents, new FissionPlant.Contents(2 * MB, 2000 * MB, 0, 14_400 * MB - 1, false));
        main.applyComponentsFromItemStack(saved);
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "One droplet below 90 percent stays low");
        main.toggle();
        main.tick(world);
        h.assertTrue(signal(world, at) == 15 && world.getBlockState(at.west()).getValue(LIT),
                "Waste alarm lights a real lamp outside the shell");
        h.assertTrue(!world.hasNeighborSignal(at.above()), "A monitor cannot power an adjacent stop input");
        main.tick(world);
        h.assertTrue(main.produced() == 1, "Warning does not stop an otherwise valid batch");
        main.toggle();
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(rig.waste().port.extract(gas("nuclear_waste"), 2 * MB, tx) == 2 * MB, "Drain through port");
            tx.commit();
        }
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "Drain clears a stopped plant's alarm");
        var player = TestPlayers.survivor(h);
        click(player, at, true, Mode.STOP);
        click(player, at, true, Mode.ACTIVATION);
        click(player, at, true, Mode.DISABLED);
        click(player, at, true, Mode.DEPLETED);
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "Empty tank is monitored even while off");
        var glass = base.offset(1, 2, 2);
        world.removeBlock(glass, false);
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "Broken frame disconnects the monitor");
        world.setBlockAndUpdate(glass, structuralGlass.defaultBlockState());
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "A repaired shell reevaluates its fuel");
        var restored = world.getBlockState(at);
        world.removeBlock(at, false);
        world.setBlockAndUpdate(at, restored);
        h.assertTrue(signal(world, at) == 0 && restored.getValue(MODE) == Mode.DEPLETED,
                "Only the mode survives replacement, no stale signal");
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "Restored monitor gets its reading from the assembled reactor");
        world.removeBlock(main.getBlockPos(), false);
        h.assertTrue(signal(world, at) == 0, "Removing the owner clears output even without another owner tick");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fuelPairsAndActualIgnition(GameTestHelper h) {
        if (!JuganismFusionGameTests.available()) { h.succeed(); return; }
        var world = h.getLevel();
        var center = h.absolutePos(CENTER);
        var rig = JuganismFusionGameTests.place(world, center);
        var at = center.west(2);
        var main = rig.main();
        set(world, at, Mode.DEPLETED);
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "An empty unstarted controller reports depletion");
        supply(rig, gas("fusion_fuel"), 1);
        supply(rig, gas("deuterium"), 1);
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "A single mixed mB cannot complete a deuterium pair");
        supply(rig, gas("tritium"), 1);
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "One whole split pair is enough");
        var player = TestPlayers.survivor(h);
        click(player, at, true, Mode.THRESHOLD);
        main.fit(player, new ItemStack(hohlraum));
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "Starter without laser charge");
        rig.light().energy.setAmount(FusionPlant.START);
        for (int i = 0; i < FusionPlant.START / WorkshopLaser.RATE; i++) rig.light().send(world);
        main.tick(world);
        h.assertTrue(signal(world, at) == 15 && !main.enabled(), "All ignition prerequisites, before pressing Start");
        rig.outlet().switchMode(world);
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "An outlet is required for ignition");
        rig.outlet().switchMode(world);
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "Outlet restored");
        main.toggle();
        main.tick(world);
        h.assertTrue(main.primed() && main.last() == 2 && signal(world, at) == 0, "Actual ignition clears readiness");
        set(world, at, Mode.DEPLETED);
        main.toggle();
        main.tick(world);
        h.assertTrue(signal(world, at) == 15, "Only one mixed mB left");
        supply(rig, gas("fusion_fuel"), 1);
        main.tick(world);
        h.assertTrue(signal(world, at) == 0, "Two mixed mB complete a pair");
        h.succeed();
    }
}
