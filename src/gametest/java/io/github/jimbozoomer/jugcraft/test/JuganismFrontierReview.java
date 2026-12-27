package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.FirstBuildsScreen;
import io.github.jimbozoomer.jugcraft.prospecting.OsmiumCheck;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;

/** Synthetic old town in a disposable normal world. No region files or live worlds are opened. */
public final class JuganismFrontierReview implements FabricClientGameTest {
    private static final int TOWN_RADIUS = 4;
    private static final int STEP = 50;

    // The setup uses the two known overworld block IDs, never a tag that packs can extend.
    private static List<BlockPos> ores(ServerLevel level, int cx, int cz, int low, int high) {
        var chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) throw new AssertionError("Unloaded survey chunk " + cx + ", " + cz);
        var stone = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("osmium_ore"));
        var deep = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("deepslate_osmium_ore"));
        if (stone == Blocks.AIR || deep == Blocks.AIR) throw new AssertionError("Osmium unavailable");
        var found = new ArrayList<BlockPos>();
        for (int bottom = low; bottom <= high; bottom += 16) {
            var section = chunk.getSection(level.getSectionIndex(bottom));
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(stone) || state.is(deep))) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                var state = section.getBlockState(x, y, z);
                if (state.is(stone) || state.is(deep)) found.add(new BlockPos((cx << 4) + x, bottom + y, (cz << 4) + z));
            }
        }
        return found;
    }

    private static BlockPos oldTown(ServerLevel level) {
        var spawn = level.getRespawnData().pos();
        int cx = spawn.getX() >> 4, cz = spawn.getZ() >> 4;
        var deep = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("deepslate_osmium_ore"));
        int removed = 0;
        for (int x = cx - TOWN_RADIUS; x <= cx + TOWN_RADIUS; x++) {
            for (int z = cz - TOWN_RADIUS; z <= cz + TOWN_RADIUS; z++) {
                level.getChunk(x, z); // Only the fixture prepares chunks. Field checks remain loaded-only.
                for (var pos : ores(level, x, z, level.getMinY(), level.getMaxY())) {
                    var host = level.getBlockState(pos).is(deep) ? Blocks.DEEPSLATE : Blocks.STONE;
                    if (!level.setBlock(pos, host.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE))
                        throw new AssertionError("Failed to restore host rock");
                    removed++;
                }
            }
        }
        if (removed == 0) throw new AssertionError("No natural osmium found in the old-town fixture");
        Jugcraft.LOGGER.info("JUGANISM frontier: replaced {} ore blocks in a 9x9 chunk town. Fresh ground begins 72 blocks east.", removed);
        return new BlockPos((cx << 4) + 8, 0, (cz << 4) + 8);
    }

    private static void visit(ServerPlayer player, BlockPos target) {
        var level = player.level();
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, target.getX(), target.getZ());
        player.teleportTo(level, target.getX() + 0.5, y + 0.1, target.getZ() + 0.5, Set.of(), -90, 0, true);
    }

    private static void press(ClientGameTestContext test, String label) {
        test.runOnClient(mc -> mc.gui.screen().children().stream()
                .filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.active && b.visible && label.equals(b.getMessage().getString())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing control " + label))
                .onPress(new MouseButtonInfo(0, 0)));
    }

    private static void harvest(ServerPlayer player, BlockPos town) {
        var level = player.level();
        var center = player.chunkPosition();
        var candidates = new ArrayList<BlockPos>();
        for (int cx = center.x() - 1; cx <= center.x() + 1; cx++) {
            if (cx <= (town.getX() >> 4) + TOWN_RADIUS) throw new AssertionError("Sample inside old terrain");
            for (int cz = center.z() - 1; cz <= center.z() + 1; cz++) {
                candidates.addAll(ores(level, cx, cz, -16, 15));
            }
        }
        // Verify an actual sampled column and three starter drops. The server harvest
        // path checks the tool and loot, not the time needed to dig a tunnel.
        candidates.removeIf(p -> (p.getX() & 1) != 0 || (p.getZ() & 1) != 0);
        candidates.sort(java.util.Comparator.comparingInt(p -> Math.abs(p.getY() - 12)));
        if (candidates.size() < 3) throw new AssertionError("Fewer than three sampled ore blocks");
        if (player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) throw new AssertionError("Expected survival");
        var raw = BuiltInRegistries.ITEM.getValue(Jugcraft.id("raw_osmium"));
        var pick = new ItemStack(Items.STONE_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        var drops = new java.util.HashSet<ItemEntity>();
        for (var pos : candidates.subList(0, 3)) {
            if (!player.hasCorrectToolForDrops(level.getBlockState(pos)) || !player.gameMode.destroyBlock(pos))
                throw new AssertionError("Survival stone pick failed to mine osmium");
            drops.addAll(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                    entity -> entity.getItem().is(raw)));
        }
        int count = drops.stream().mapToInt(item -> item.getItem().getCount()).sum();
        if (count != 3 || pick.getDamageValue() != 3) throw new AssertionError("Raw drops " + count + ", wear " + pick.getDamageValue());
        Jugcraft.LOGGER.info("JUGANISM frontier: harvested {} raw osmium with a survival stone pick at Y {}.", count,
                candidates.subList(0, 3).stream().map(BlockPos::getY).toList());
    }

    @Override public void runTest(ClientGameTestContext test) {
        try (var session = test.worldBuilder().adjustSettings(settings -> {
            settings.setWorldType(new WorldCreationUiState.WorldTypeEntry(settings.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
            settings.setSeed("10311012");
            settings.setGenerateStructures(false);
        }).create()) {
            var server = session.getServer();
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode survival @p");
            session.getConnection().waitForChunksRender();
            var town = server.computeOnServer(s -> oldTown(s.overworld()));
            int ready = 0;
            for (int distance = 0; distance <= STEP * 2; distance += STEP) {
                var target = town.east(distance);
                server.runOnServer(s -> visit(s.getPlayerList().getPlayers().getFirst(), target));
                int earliest = ready;
                server.waitFor(s -> s.getTickCount() >= earliest
                        && OsmiumCheck.sample(s.getPlayerList().getPlayers().getFirst(), 0).coverage() == 9, 400);
                test.waitFor(mc -> mc.player != null && mc.player.chunkPosition().x() == (target.getX() >> 4)
                        && mc.player.chunkPosition().z() == (target.getZ() >> 4));
                if (distance == 0) {
                    test.runOnClient(mc -> mc.gui.setScreen(new FirstBuildsScreen(mc.gui.screen())));
                    press(test, "Power");
                    press(test, "Look for osmium");
                }
                test.waitFor(mc -> mc.gui.screen() instanceof FirstBuildsScreen screen
                        && !screen.getNarrationMessage().getString().contains("Checked ")
                        && screen.children().stream().anyMatch(b -> b instanceof Button button && button.active
                        && button.visible && button.getMessage().getString().equals("Check for osmium")));
                var report = server.computeOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var result = OsmiumCheck.sample(player, 1);
                    long traveled = Math.round(Math.hypot(player.getX() - town.getX() - 0.5, player.getZ() - town.getZ() - 0.5));
                    if (traveled != target.getX() - town.getX() || result.coverage() != 9)
                        throw new AssertionError("Unexpected sample at " + traveled + " blocks " + result);
                    Jugcraft.LOGGER.info("JUGANISM frontier: {} horizontal blocks, checked {}/9, trace={}", traveled, result.coverage(), result.trace());
                    return result;
                });
                if (report.trace() != (distance == STEP * 2))
                    throw new AssertionError("Unexpected trace at " + distance + " blocks " + report);
                press(test, "Check for osmium");
                String expected = report.trace() ? "Osmium nearby" : "No trace in this sample";
                test.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains(expected)
                        && mc.gui.screen().getNarrationMessage().getString().contains("Checked 9 of 9 chunks"));
                ready = server.computeOnServer(s -> s.getTickCount() + OsmiumCheck.INTERVAL);
                test.waitTicks(4);
                if (distance != STEP) test.takeScreenshot("frontier_" + distance);
            }
            test.runOnClient(mc -> mc.gui.screen().onClose());
            server.runOnServer(s -> harvest(s.getPlayerList().getPlayers().getFirst(), town));
        }
    }
}
