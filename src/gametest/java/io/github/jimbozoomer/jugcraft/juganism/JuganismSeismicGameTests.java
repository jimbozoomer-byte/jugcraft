package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismSeismicGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    static SeismicEntity build(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var block = Juganism.seismicVibrator;
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));
        return (SeismicEntity)level.getBlockEntity(pos);
    }

    @GameTest(structure = ROOM)
    public void readerKeepsTabletCharge(GameTestHelper h) {
        var tablet = item("energy_tablet");
        Chargeable.charge(tablet, 20000);
        var steel = item("steel_ingot");
        var lapis = new ItemStack(Items.LAPIS_LAZULI);
        var reader = craft(h, steel, lapis, steel.copy(), steel.copy(), tablet, steel.copy(), steel.copy(), steel.copy(), steel.copy());
        h.assertTrue(reader.is(Juganism.seismicReader) && Chargeable.capacity(reader) == 12000
                && Chargeable.energy(reader) == 20000 && Chargeable.charge(reader, 1) == 0, "Keep surplus until spent");
        if (JugcraftConfig.isFeatureEnabled("tin")) {
            var tin = item("tin_ingot");
            var chip = item("basic_circuit");
            h.assertTrue(craft(h, tin, lapis, tin.copy(), chip, item("steel_casing"), chip.copy(), tin.copy(), tin.copy(), tin.copy())
                    .is(Juganism.seismicVibrator.asItem()), "Tin, lapis, casing and circuits");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void noFreeReadsOrDistantSignals(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(4, 2, 4));
        var rig = build(world, pos);
        var origin = pos.above(2);
        player.snapTo(Vec3.atBottomCenterOf(origin));
        var reader = item("seismic_reader");
        Chargeable.charge(reader, 249);
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, reader);
        reader.getItem().use(world, player, hand);
        h.assertTrue(Chargeable.energy(reader) == 249 && !SeismicEntity.hasSignal(player, origin), "No signal");
        rig.energy().setAmount(150);
        rig.pulse(world);
        rig.pulse(world);
        h.assertTrue(SeismicEntity.hasSignal(player, origin) && rig.energy().getAmount() == 100, "One pulse per tick");
        reader.getItem().use(world, player, hand);
        h.assertTrue(Chargeable.energy(reader) == 249 && !(player.containerMenu instanceof SeismicMenu), "Partial charge refused");
        Chargeable.charge(reader, 1);
        reader.getItem().use(world, player, hand);
        h.assertTrue(Chargeable.energy(reader) == 0 && player.containerMenu instanceof SeismicMenu menu
                && menu.origin.equals(origin), "One charge per reading");
        player.snapTo(Vec3.atBottomCenterOf(origin.east(16)));
        h.assertTrue(!SeismicEntity.hasSignal(player, origin.east(16)) && !player.containerMenu.stillValid(player), "Adjacent chunk");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void wakeSleepAndRemove(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(4, 2, 4));
        var rig = build(level, pos);
        h.runAfterDelay(3, () -> {
            h.assertTrue(!rig.running(), "Dry start");
            try (var rollback = Transaction.openOuter()) {
                rig.energy().insert(20000, rollback);
            }
            h.assertTrue(rig.energy().getAmount() == 0, "A simulated insertion must not run the rig");
            try (var charge = Transaction.openOuter()) {
                rig.energy().insert(249, charge);
                charge.commit();
            }
            h.runAfterDelay(2, () -> {
                h.assertTrue(rig.running() && level.getBlockState(pos).getValue(BlockStateProperties.LIT), "Wakes after charging");
                h.runAfterDelay(6, () -> {
                    h.assertTrue(!rig.running() && rig.energy().getAmount() == 49 && !level.getBlockState(pos).getValue(BlockStateProperties.LIT), "Sleep with remainder");
                    level.destroyBlock(pos.above(), true);
                    h.assertTrue(rig.isRemoved() && level.getBlockState(pos).isAir(), "Upper half removes both blocks");
                    h.succeed();
                });
            });
        });
    }
}
