package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Compare a normal count, a depleted lock, a partly stocked lock and the longest possible label. */
public final class JuganismBinReview implements FabricClientGameTest {
    private static final BlockPos START = new BlockPos(8, 81, 9);

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 0 79 1 20 79 20 minecraft:polished_deepslate");
            server.runCommand("fill 0 80 8 20 86 8 minecraft:stone_bricks");
            server.runCommand("fill 0 83 8 20 83 8 minecraft:cut_copper");
            server.runCommand("fill 7 80 9 12 80 9 minecraft:polished_andesite");
            server.runCommand("setblock 7 81 9 minecraft:lantern");
            server.runCommand("setblock 12 81 9 minecraft:lantern");
            server.runCommand("tp @p 10 80 12.9 180 3");
            int[] count = {48, 0, 1200, 262144};
            server.runOnServer(serverWorld -> {
                var level = serverWorld.overworld();
                var items = new net.minecraft.world.item.Item[]{Items.IRON_INGOT, Items.COPPER_INGOT,
                        Items.REDSTONE, Items.GOLD_INGOT};
                for (int i = 0; i < count.length; i++) {
                    var pos = START.east(i);
                    level.setBlockAndUpdate(pos, Juganism.BINS.get(i).defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                    var bin = (BinEntity) level.getBlockEntity(pos);
                    try (var tx = Transaction.openOuter()) {
                        int amount = Math.max(count[i], 1);
                        if (bin.inventory.insert(ItemVariant.of(items[i]), amount, tx) != amount)
                            throw new AssertionError("Could not fill tier " + i);
                        tx.commit();
                    }
                    if (i > 0) bin.toggleLock();
                    if (count[i] == 0) bin.take();
                }
            });
            world.getConnection().waitForChunksRender();
            ctx.waitFor(mc -> {
                if (mc.level == null) return false;
                for (int i = 0; i < count.length; i++) {
                    if (!(mc.level.getBlockEntity(START.east(i)) instanceof BinEntity b)
                            || b.locked() != (i > 0) || b.count() != count[i] || b.label().isEmpty()) return false;
                }
                return true;
            }, 160);
            ctx.getInput().pressKey(options -> options.keyToggleGui);
            ctx.waitTicks(12);
            ctx.takeScreenshot("bin_locks");
            ctx.getInput().pressKey(options -> options.keyToggleGui);
        }
    }
}
