package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

/**
 * One private frequency, all twelve bays populated in every array. Default runs
 * verify stock and connectivity only. Run alone with -Djugcraft.juganismBench=true
 * for the cost of one simultaneous row of real QioEntity updates, excluding setup,
 * scheduled lamp changes, switching the active buses and auditing the ledger.
 */
public final class JuganismQioLoadGameTests {
    private static final boolean MEASURE = Boolean.getBoolean("jugcraft.juganismBench");
    private static final int ARRAYS = MEASURE ? 4 : 2, N = MEASURE ? 12 : 3;
    private static final int WARM = MEASURE ? 40 : 0, SAMPLES = MEASURE ? 80 : 2, REPEAT = MEASURE ? 8 : 2;
    private static final long STOCK = ARRAYS * QioEntity.BAYS * QioDrive.Tier.BASE.capacity;
    private static final ItemVariant IRON = ItemVariant.of(Items.IRON_INGOT);

    private static final class Row {
        final String name;
        final QioEntity[] nodes = new QioEntity[N];
        final long[] times = new long[SAMPLES], bytes = new long[SAMPLES];

        Row(String name) { this.name = name; }

        void run(GameTestHelper h, int index, com.sun.management.ThreadMXBean monitor) {
            var world = h.getLevel();
            int online = 0;
            long allocation = monitor == null ? 0 : monitor.getCurrentThreadAllocatedBytes();
            long start = MEASURE ? System.nanoTime() : 0;
            for (int pass = 0; pass < REPEAT; pass++)
                for (var node : nodes) if (node.update(world)) online++;
            if (MEASURE && index >= WARM) {
                times[index - WARM] = System.nanoTime() - start;
                bytes[index - WARM] = monitor == null ? -REPEAT : monitor.getCurrentThreadAllocatedBytes() - allocation;
            }
            h.assertTrue(online == N * REPEAT, name + " lost a mounted frequency");
        }

        void report() {
            Arrays.sort(times);
            Arrays.sort(bytes);
            System.out.printf(Locale.ROOT, "JUGANISM_QIO mode=%s arrays=%d drives=%d stock=%d nodes=%d samples=%d "
                            + "median_us=%.2f p95_us=%.2f median_bytes=%d%n",
                    name, ARRAYS, ARRAYS * QioEntity.BAYS, STOCK, N, SAMPLES,
                    times[SAMPLES / 2] / (1000.0 * REPEAT),
                    times[(int)Math.ceil(SAMPLES * .95) - 1] / (1000.0 * REPEAT), bytes[SAMPLES / 2] / REPEAT);
        }
    }

    private static QioEntity place(GameTestHelper h, ServerPlayer owner, int column, int z, Kind kind, Direction facing) {
        var pos = new BlockPos(3 + column, 3, z);
        h.setBlock(pos, Juganism.QIO.get(kind).defaultBlockState().setValue(FACING, facing));
        var node = h.getBlockEntity(pos, QioEntity.class);
        owner.snapTo(Vec3.atCenterOf(node.getBlockPos()).add(0, 0, -2));
        h.assertTrue(node.assign(owner), "Assign " + kind);
        return node;
    }

    private static BarrelBlockEntity barrel(GameTestHelper h, int column, int z) {
        var pos = new BlockPos(3 + column, 3, z);
        h.setBlock(pos, Blocks.BARREL);
        return h.getBlockEntity(pos, BarrelBlockEntity.class);
    }

    private static void audit(GameTestHelper h, QioStorage.Channel channel, long expected) {
        var view = QioStorage.get(h.getLevel()).open(channel);
        h.assertTrue(view.size() == ARRAYS * QioEntity.BAYS && view.capacity() == STOCK
                && view.used() == expected && view.amount(IRON) == expected, "Incorrect mounted stock, expected " + expected);
    }

    @GameTest(structure = "jugcraft-test:tatterlace_arena", maxTicks = 165)
    public void loadedArraysShareAnAuditedStock(GameTestHelper h) {
        ServerLevel world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var store = QioStorage.get(world);
        var racks = new QioEntity[ARRAYS];
        for (int i = 0; i < ARRAYS; i++) {
            racks[i] = place(h, owner, i, 3, Kind.ARRAY, Direction.NORTH);
            for (int bay = 0; bay < QioEntity.BAYS; bay++)
                h.assertTrue(racks[i].install(bay, JuganismQioGameTests.drive("base")), "Mount every bay");
        }
        var channel = racks[0].channel();
        h.assertTrue(store.open(channel).insert(IRON, STOCK) == STOCK, "Every drive starts full");
        var dashboards = new Row("dashboard");
        var paused = new Row("paused_export");
        var absent = new Row("absent_export");
        var blocked = new Row("blocked_export");
        var full = new Row("full_import");
        var exports = new Row("active_export");
        var imports = new Row("active_import");
        var steady = new Row[]{dashboards, paused, absent, blocked, full};
        var idle = new BarrelBlockEntity[N];
        var missing = new BarrelBlockEntity[N];
        var packed = new BarrelBlockEntity[N];
        var source = new BarrelBlockEntity[N];
        var buffer = new BarrelBlockEntity[N];
        for (int i = 0; i < N; i++) {
            dashboards.nodes[i] = place(h, owner, i, 4, Kind.DASHBOARD, Direction.NORTH);
            paused.nodes[i] = place(h, owner, i, 5, Kind.EXPORT, Direction.NORTH);
            paused.nodes[i].copyFilter(IRON.toStack());
            idle[i] = barrel(h, i, 6);
            absent.nodes[i] = place(h, owner, i, 7, Kind.EXPORT, Direction.NORTH);
            absent.nodes[i].copyFilter(new ItemStack(Items.COPPER_INGOT));
            absent.nodes[i].toggle();
            missing[i] = barrel(h, i, 8);
            blocked.nodes[i] = place(h, owner, i, 9, Kind.EXPORT, Direction.NORTH);
            blocked.nodes[i].copyFilter(IRON.toStack());
            blocked.nodes[i].toggle();
            packed[i] = barrel(h, i, 10);
            for (int slot = 0; slot < packed[i].getContainerSize(); slot++)
                packed[i].setItem(slot, new ItemStack(Items.STONE, 64));
            full.nodes[i] = place(h, owner, i, 11, Kind.IMPORT, Direction.NORTH);
            full.nodes[i].toggle();
            source[i] = barrel(h, i, 12);
            source[i].setItem(0, IRON.toStack(64));
            exports.nodes[i] = place(h, owner, i, 13, Kind.EXPORT, Direction.NORTH);
            exports.nodes[i].copyFilter(IRON.toStack());
            buffer[i] = barrel(h, i, 14);
            imports.nodes[i] = place(h, owner, i, 15, Kind.IMPORT, Direction.SOUTH);
        }
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 3, 2))));
        // The first live ledger may move between arrays. Only removing the last
        // one should extinguish every terminal, and no prior result may stick.
        for (int i = 0; i < ARRAYS; i++) {
            racks[i].tune(1);
            for (var row : steady) for (var node : row.nodes)
                h.assertTrue(node.update(world) == (i + 1 < ARRAYS), "Lost or stale access after retune");
        }
        for (var rack : racks) rack.tune(-1);
        audit(h, channel, STOCK);
        var monitor = MEASURE && ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean m
                && m.isThreadAllocatedMemorySupported() && m.isThreadAllocatedMemoryEnabled() ? m : null;
        for (int step = 0; step < WARM + SAMPLES; step++) {
            int index = step;
            h.runAfterDelay(index + 2, () -> {
                for (int j = 0; j < steady.length; j++) steady[(index + j) % steady.length].run(h, index, monitor);
                audit(h, channel, STOCK);
                for (int i = 0; i < N; i++) {
                    h.assertTrue(idle[i].isEmpty() && missing[i].isEmpty() && source[i].countItem(Items.IRON_INGOT) == 64
                            && packed[i].countItem(Items.STONE) == 64 * packed[i].getContainerSize(),
                            "Idle or blocked buses must leave all inventory unchanged");
                }
                // These pairs run only inside this callback. Their ordinary
                // scheduled ticks cannot change the starting stock between samples.
                for (var node : exports.nodes) node.toggle();
                exports.run(h, index, monitor);
                for (var node : exports.nodes) node.toggle();
                audit(h, channel, STOCK - 64L * N * REPEAT);
                for (var barrel : buffer) h.assertTrue(barrel.countItem(Items.IRON_INGOT) == 64 * REPEAT,
                        "Each exporter delivered its complete share");
                for (var node : imports.nodes) node.toggle();
                imports.run(h, index, monitor);
                for (var node : imports.nodes) node.toggle();
                audit(h, channel, STOCK);
                for (var barrel : buffer) h.assertTrue(barrel.isEmpty(), "Every exported stack returned once");
            });
        }
        h.runAfterDelay(WARM + SAMPLES + 3, () -> {
            audit(h, channel, STOCK);
            if (MEASURE) {
                for (var row : steady) row.report();
                exports.report();
                imports.report();
            }
            h.assertTrue(store.open(channel).extract(IRON, Long.MAX_VALUE) == STOCK, "Recover the exact original stock");
            for (var rack : racks) for (int i = 0; i < QioEntity.BAYS; i++) rack.eject(i);
            for (var node : dashboards.nodes) h.assertFalse(node.update(world), "No stale lamps after final eject");
            h.succeed();
        });
    }
}
