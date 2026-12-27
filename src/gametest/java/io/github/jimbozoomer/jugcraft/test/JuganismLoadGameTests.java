package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.machine.JugcraftMachines;
import io.github.jimbozoomer.jugcraft.machine.MachineBlockEntity;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import java.util.Arrays;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;

/**
 * Equal processing lanes, real server tickers, no viewers. Run alone with
 * -Djugcraft.juganismBench=true for timings. Never assert wall-clock thresholds.
 * Each sample times repeated machine updates within a game tick, excluding
 * refilling, block placement, transport, loading the world and client work.
 */
public final class JuganismLoadGameTests {
    private static final boolean MEASURE = Boolean.getBoolean("jugcraft.juganismBench");
    private static final int GROUPS = MEASURE ? 12 : 1;
    private static final int REPEAT = MEASURE ? 16 : 2;
    private static final int WARM = MEASURE ? 40 : 5;
    private static final int SAMPLES = MEASURE ? 80 : 65;
    private static final int PERIOD = WARM + SAMPLES;

    private record Unit(BlockEntity block, BlockEntityTicker<BlockEntity> ticker, SimpleEnergyStorage buffer) {
        void tick(ServerLevel world) {
            ticker.tick(world, block.getBlockPos(), block.getBlockState(), block);
        }
    }

    private static final class Bank {
        private final String name;
        private final Unit[] units;
        private final long[] times = new long[SAMPLES];
        private final int lanes;

        Bank(GameTestHelper h, String name, int x, Block block, int lanes) {
            this.name = name;
            this.lanes = lanes;
            units = new Unit[GROUPS * 9 / lanes];
            for (int i = 0; i < units.length; i++) {
                var pos = new BlockPos(x + 2 * (i % 6), 2, 2 + 2 * (i / 6));
                h.setBlock(pos, block);
                var state = h.getBlockState(pos);
                var entity = h.getLevel().getBlockEntity(h.absolutePos(pos));
                var storage = entity instanceof WorkshopEntity w ? w.energy()
                        : (SimpleEnergyStorage)((MachineBlockEntity)entity).energyFor(null);
                @SuppressWarnings({"unchecked", "rawtypes"})
                BlockEntityTicker<BlockEntity> ticker = state.getTicker(h.getLevel(),
                        (net.minecraft.world.level.block.entity.BlockEntityType)entity.getType());
                units[i] = new Unit(entity, ticker, storage);
            }
        }

        void load() {
            for (Unit unit : units) for (int i = 0; i < lanes; i++) {
                var stack = new ItemStack(Items.SAND, 64);
                if (unit.block instanceof WorkshopEntity w) w.setItem(w.inputSlot(i), stack);
                else ((Container)unit.block).setItem(0, stack);
            }
        }

        void sample(ServerLevel level, int index, boolean loaded) {
            if (loaded) for (Unit unit : units) unit.buffer.setAmount(unit.buffer.getCapacity());
            long start = System.nanoTime();
            for (int repeat = 0; repeat < REPEAT; repeat++) for (Unit unit : units) unit.tick(level);
            long elapsed = System.nanoTime() - start;
            if (index >= WARM) times[index - WARM] = elapsed;
        }

        void report(GameTestHelper h, boolean loaded) {
            int count = 0;
            for (Unit unit : units) for (int i = 0; i < lanes; i++) {
                var out = unit.block instanceof WorkshopEntity w ? w.getItem(w.outputSlot(i))
                        : ((Container)unit.block).getItem(MachineKind.ELECTRIC_FURNACE.outputSlot());
                if (loaded) {
                    h.assertTrue(out.is(Items.GLASS) && out.getCount() >= REPEAT * PERIOD /
                            (unit.block instanceof WorkshopEntity ? 200 : MachineKind.ELECTRIC_FURNACE_TICKS),
                            "Every paid lane must work in " + name + ", got " + out);
                } else h.assertTrue(out.isEmpty(), "Idle machines must stay idle");
                count += out.getCount();
            }
            if (!MEASURE) return;
            Arrays.sort(times);
            System.out.printf(Locale.ROOT, "JUGANISM_LOAD bank=%s mode=%s machines=%d lanes=%d samples=%d "
                    + "median_us=%.2f p95_us=%.2f glass=%d%n", name, loaded ? "running" : "idle", units.length,
                    lanes * units.length, times.length, times[SAMPLES / 2] / (1000.0 * REPEAT),
                    times[(int)Math.ceil(SAMPLES * .95) - 1] / (1000.0 * REPEAT), count);
        }
    }

    @GameTest(structure = "jugcraft-test:tatterlace_arena", maxTicks = 280)
    public void compareEqualSmeltingLanes(GameTestHelper h) {
        Bank[] banks = {new Bank(h, "legacy", 2, JugcraftMachines.MACHINES.get(MachineKind.ELECTRIC_FURNACE), 1),
                new Bank(h, "energized", 16, Station.SMELTER.block, 1),
                new Bank(h, "ultimate", 30, Station.SMELTER.tier(4), 9)};
        for (int t = 0; t < PERIOD * 2; t++) {
            int tick = t;
            h.runAfterDelay(t + 2, () -> {
                boolean loaded = tick >= PERIOD;
                if (tick == PERIOD) for (var bank : banks) bank.load();
                // Rotate the first bank so a GC pause or tier compilation cannot systematically favor one.
                for (int k = 0; k < banks.length; k++)
                    banks[(tick + k) % banks.length].sample(h.getLevel(), tick % PERIOD, loaded);
                if (tick % PERIOD == PERIOD - 1) for (var bank : banks) bank.report(h, loaded);
            });
        }
        h.runAfterDelay(PERIOD * 2 + 3, h::succeed);
    }
}
