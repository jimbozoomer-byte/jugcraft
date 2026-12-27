package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import io.github.jimbozoomer.jugcraft.season.SeasonalSnow;
import java.time.MonthDay;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** A real relight and a save/reopen on either side of a frozen river bank. */
public final class WinterCoverReview implements FabricClientGameTest {
    private static final BlockPos LAMP = new BlockPos(8, 85, 8);
    private static final BlockPos ORDINARY = LAMP.east();
    private static final BlockPos MILD = new BlockPos(8, 270, -8);
    private static final BlockPos FROZEN = MILD.east(16);

    @Override public void runTest(ClientGameTestContext context) {
        TestWorldSave save;
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            var host = world.getServer();
            host.runCommand("gamerule minecraft:random_tick_speed 0");
            host.runCommand("weather clear");
            host.runCommand("fill 4 84 4 12 84 12 minecraft:stone");
            host.runCommand("tp @p 8 85 11");
            host.runCommand("setblock 8 84 8 minecraft:glowstone");
            host.runCommand("setblock 9 85 8 minecraft:snow");
            host.runCommand("fillbiome 0 76 0 15 95 15 minecraft:desert");
            host.runCommand("fillbiome 0 260 -16 15 279 -1 minecraft:taiga");
            host.runCommand("fillbiome 16 260 -16 31 279 -1 minecraft:frozen_river");
            for (int x : new int[]{8, 24}) {
                host.runCommand("fill " + (x-1) + " 269 -9 " + (x+1) + " 270 -7 minecraft:stone");
                host.runCommand("setblock " + x + " 270 -8 minecraft:water");
            }
            context.waitTicks(40);
            host.runOnServer(server -> winter(server.overworld(), false));
            save = world.getWorldSave();
        }
        try (var world = save.open()) {
            context.waitTicks(35);
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                winter(level, true);
                JugcraftSeasons.setFixedDate(server, MonthDay.of(3, 15));
                tick(level, LAMP);
                tick(level, ORDINARY);
                if (!level.isEmptyBlock(LAMP) || !level.isEmptyBlock(ORDINARY))
                    throw new AssertionError("Spring should thaw cover and restore ordinary light melting");
                if (!level.getBlockState(FROZEN).is(Blocks.ICE)) throw new AssertionError("Spring removed existing ice");
            });
        }
    }

    private static void winter(ServerLevel level, boolean reopened) {
        JugcraftSeasons.setSnow(level.getServer(), true);
        JugcraftSeasons.setFixedDate(level.getServer(), MonthDay.of(3, 14));
        if (level.getBrightness(LightLayer.BLOCK, ORDINARY) < 12) throw new AssertionError("Lamp must be lit");
        level.setRainLevel(1);
        if (!reopened) level.tickPrecipitation(LAMP);
        level.tickPrecipitation(MILD);
        level.tickPrecipitation(FROZEN);
        level.setRainLevel(0);
        tick(level, LAMP);
        tick(level, ORDINARY);
        if (!level.getBlockState(LAMP).is(SeasonalSnow.BLOCK) || !level.getBlockState(ORDINARY).is(Blocks.SNOW))
            throw new AssertionError("Lost snow beside lamp, reopened=" + reopened + " " + level.getBlockState(LAMP) + " " + level.getBlockState(ORDINARY));
        if (!level.getBlockState(MILD).is(Blocks.WATER) || !level.getBlockState(FROZEN).is(Blocks.ICE))
            throw new AssertionError("Wrong side of the river froze, reopened=" + reopened);
    }

    private static void tick(ServerLevel level, BlockPos pos) {
        level.getBlockState(pos).randomTick(level, pos, level.getRandom());
    }
}
