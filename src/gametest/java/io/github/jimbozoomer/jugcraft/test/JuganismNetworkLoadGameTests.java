package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.EnergyCubeEntity;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Run alone with -Djugcraft.juganismBench=true for timings. Measure one pass of
 * simultaneous producers. World startup, placement and receiver resets are excluded. */
public final class JuganismNetworkLoadGameTests {
    private static final boolean MEASURE = Boolean.getBoolean("jugcraft.juganismBench");
    private static final int N = MEASURE ? 16 : 4;
    private static final int WARM = MEASURE ? 40 : 1;
    private static final int SAMPLES = MEASURE ? 80 : 2;
    private static final int REPEAT = MEASURE ? 8 : 1;
    private static final int OFFER = 160;
    private static final List<Direction> UP = List.of(Direction.UP);

    @GameTest(structure = "jugcraft-test:tatterlace_arena", maxTicks = 165)
    public void manyProducersShareAMesh(GameTestHelper h) {
        var world = h.getLevel();
        var receivers = new SimpleEnergyStorage[N];
        var points = new BlockPos[N];
        var origin = new BlockPos(3, 3, 3);
        var source = new SimpleEnergyStorage(1_000_000, 0, OFFER, () -> {});
        for (int i = 0; i < N; i++) {
            var start = origin.south(i);
            for (int x = 0; x < N; x++) h.setBlock(start.east(x), Juganism.CABLES.getFirst());
            points[i] = h.absolutePos(start.below());
            var end = start.east(N - 1).above();
            h.setBlock(end, Juganism.CUBES.getLast().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            receivers[i] = h.getBlockEntity(end, EnergyCubeEntity.class).energy();
        }
        var times = new long[2][SAMPLES];
        var bytes = new long[2][SAMPLES];
        var monitor = MEASURE && ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean m
                && m.isThreadAllocatedMemorySupported() && m.isThreadAllocatedMemoryEnabled() ? m : null;
        for (int i = 0; i < WARM + SAMPLES; i++) {
            int index = i;
            h.runAfterDelay(i + 2, () -> {
                // Alternate the first workload to spread warmup and collection costs.
                for (int j = 0; j < 2; j++) {
                    int mode = (index + j) % 2;
                    boolean full = mode == 1;
                    for (var cell : receivers) cell.setAmount(full ? cell.getCapacity() : 0);
                    source.setAmount(source.getCapacity());
                    long sent = 0;
                    long allocation = monitor == null ? 0 : monitor.getCurrentThreadAllocatedBytes();
                    long start = System.nanoTime();
                    for (int round = 0; round < REPEAT; round++)
                        for (var point : points) sent += EnergyNetworks.pushToNeighbors(world, point, source, OFFER, UP);
                    long time = System.nanoTime() - start;
                    if (index >= WARM) {
                        times[mode][index - WARM] = time;
                        bytes[mode][index - WARM] = monitor == null ? -REPEAT
                                : monitor.getCurrentThreadAllocatedBytes() - allocation;
                    }
                    long share = full ? 0 : REPEAT * OFFER;
                    h.assertTrue(sent == N * share && source.getAmount() == source.getCapacity() - sent,
                            "Exactly the paid energy leaves the producers");
                    for (var cell : receivers) h.assertTrue(cell.getAmount() == (full ? cell.getCapacity() : share),
                            "Every receiver gets an equal share and stays within its capacity");
                }
            });
        }
        h.runAfterDelay(WARM + SAMPLES + 3, () -> {
            var view = EnergyNetworks.view(world, points[0].above());
            h.assertTrue(view.cables() == N * N && view.endpoints().size() == N, "One continuous mesh");
            if (MEASURE) for (int k = 0; k < 2; k++) {
                Arrays.sort(times[k]);
                Arrays.sort(bytes[k]);
                System.out.printf(Locale.ROOT, "JUGANISM_MESH mode=%s cables=%d sources=%d cubes=%d samples=%d "
                        + "median_us=%.2f p95_us=%.2f median_bytes=%d%n", k == 1 ? "full" : "charging", N*N, N, N, SAMPLES,
                        times[k][SAMPLES / 2] / (1000.0 * REPEAT),
                        times[k][(int)Math.ceil(SAMPLES * .95) - 1] / (1000.0 * REPEAT),
                        bytes[k][SAMPLES / 2] / REPEAT);
            }
            h.succeed();
        });
    }
}
