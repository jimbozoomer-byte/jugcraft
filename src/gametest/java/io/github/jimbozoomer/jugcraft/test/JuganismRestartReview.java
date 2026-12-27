package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import io.github.jimbozoomer.jugcraft.juganism.JuganismMinerLibraryGameTests;
import io.github.jimbozoomer.jugcraft.juganism.JuganismQioGameTests;
import io.github.jimbozoomer.jugcraft.juganism.JuganismQuantumGameTests;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopRestartFixture;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopRestartChecks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Opt-in, two processes. The save phase also runs against the original four-family workshop. */
public final class JuganismRestartReview implements FabricClientGameTest {
    private static final String MARKER = ".juganism-restart-fixture";
    private static final BlockPos AT = new BlockPos(8, 80, 8);

    @Override public void runTest(ClientGameTestContext context) {
        try {
            switch (System.getProperty("jugcraft.review.juganismRestart", "")) {
                case "" -> {}
                case "save" -> save(context);
                case "resume" -> resume(context);
                default -> throw new IllegalArgumentException("Expected save or resume");
            }
        } catch (IOException error) {
            throw new AssertionError(error);
        }
    }

    private static WorkshopEntity factory(ServerLevel level) {
        if (!(level.getBlockEntity(AT) instanceof WorkshopEntity unit)
                || !level.getBlockState(AT).is(Station.INFUSER.tier(4)))
            throw new AssertionError("Missing Ultimate Infusing Factory");
        return unit;
    }

    private static ItemStack item(String name, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)), count);
    }

    private static void audit(WorkshopEntity unit, boolean done) {
        if (unit.energy().getAmount() != 7 || unit.stored(Infusion.REDSTONE) != (done ? 60 : 240)
                || !unit.getItem(2).isEmpty())
            throw new AssertionError("Unexpected workshop balance " + unit.energy().getAmount()
                    + " JE, " + unit.stored(Infusion.REDSTONE) + " redstone");
        for (int i = 0; i < 9; i++) {
            var input = unit.getItem(unit.inputSlot(i));
            var output = unit.getItem(unit.outputSlot(i));
            var present = done ? output : input;
            if (unit.progress(i) != (done ? 0 : 5) || !(done ? input : output).isEmpty()
                    || present.getCount() != 1 || !present.is(item(done ? "basic_circuit" : "osmium_ingot", 1).getItem()))
                throw new AssertionError("Incorrect work in lane " + i + " at " + unit.progress(i));
        }
    }

    private static void save(ClientGameTestContext context) throws IOException {
        Path directory;
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            directory = world.getWorldSave().getSaveDirectory();
            var host = world.getServer();
            host.runCommand("fill 5 79 5 11 79 12 minecraft:stone");
            host.runCommand("tp @p 8.5 80 11.5 180 20");
            context.waitTicks(20);
            host.runOnServer(server -> {
                var level = server.overworld();
                if (Boolean.getBoolean("jugcraft.review.minerRestart")) JuganismMinerLibraryGameTests.checkRestart(level, false);
                if (Boolean.getBoolean("jugcraft.review.qioRestart")) JuganismQioGameTests.saveNetwork(level);
                if (Boolean.getBoolean("jugcraft.review.quantumRestart")) JuganismQuantumGameTests.saveChannel(level);
                if (Boolean.getBoolean("jugcraft.review.workshopRestart")) WorkshopRestartFixture.save(level);
                if (Boolean.getBoolean("jugcraft.review.workshopControls")) WorkshopRestartChecks.save(level);
                level.setBlock(AT, Station.INFUSER.tier(4).defaultBlockState(), Block.UPDATE_ALL);
                var unit = factory(level);
                if (Boolean.getBoolean("jugcraft.review.fieldRestart")) WorkshopRestartFixture.storeKit(level, unit);
                for (int i = 0; i < 9; i++) unit.setItem(unit.inputSlot(i), item("osmium_ingot", 1));
                unit.setItem(2, item("enriched_redstone", 3));
                unit.energy().setAmount(2_257); // Exactly five paid ticks per lane and a remainder.
            });
            context.waitTicks(40);
            host.runOnServer(server -> audit(factory(server.overworld()), false));
        }
        Files.writeString(directory.resolve(MARKER), Long.toString(ProcessHandle.current().pid()),
                StandardOpenOption.CREATE_NEW);
    }

    private static void resume(ClientGameTestContext context) throws IOException {
        Path saves = context.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("saves"));
        Path dir;
        try (var folders = Files.list(saves)) {
            var marked = folders.filter(p -> Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)
                    && Files.isRegularFile(p.resolve(MARKER), LinkOption.NOFOLLOW_LINKS)).toList();
            if (marked.size() != 1) throw new AssertionError("Expected exactly one marked workshop test world");
            dir = marked.getFirst();
        }
        if (Long.parseLong(Files.readString(dir.resolve(MARKER))) == ProcessHandle.current().pid())
            throw new AssertionError("Resume in a separate process");
        context.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),
                () -> { throw new AssertionError("Failed to open the workshop fixture"); }));
        context.waitFor(mc -> mc.player != null && mc.getSingleplayerServer() != null, 2400);
        var server = context.computeOnClient(mc -> mc.getSingleplayerServer());
        var powered = server.submit(() -> {
            var unit = factory(server.overworld());
            audit(unit, false);
            if (Boolean.getBoolean("jugcraft.review.fieldRestart")) WorkshopRestartFixture.checkKit(server.overworld(), unit);
            if (Boolean.getBoolean("jugcraft.review.minerRestart")) JuganismMinerLibraryGameTests.checkRestart(server.overworld(), true);
            if (Boolean.getBoolean("jugcraft.review.qioRestart")) JuganismQioGameTests.resumeNetwork(server.overworld());
            if (Boolean.getBoolean("jugcraft.review.quantumRestart")) JuganismQuantumGameTests.resumeChannel(server.overworld());
            if (Boolean.getBoolean("jugcraft.review.workshopRestart")) WorkshopRestartFixture.resume(server.overworld());
            if (Boolean.getBoolean("jugcraft.review.workshopControls")) WorkshopRestartChecks.resume(server.overworld());
            unit.energy().setAmount(unit.energy().getAmount() + 87_750);
        });
        context.waitFor(mc -> powered.isDone(), 300);
        powered.join();
        context.waitTicks(245);
        var finished = server.submit(() -> {
            audit(factory(server.overworld()), true);
            if (Boolean.getBoolean("jugcraft.review.workshopRestart")) WorkshopRestartFixture.finish(server.overworld());
            if (Boolean.getBoolean("jugcraft.review.workshopControls")) WorkshopRestartChecks.finish(server.overworld());
        });
        context.waitFor(mc -> finished.isDone(), 300);
        finished.join();
        context.runOnClient(mc -> {
            // Disconnect the local player first, as Fabric does when closing a singleplayer test.
            mc.level.disconnect(net.minecraft.network.chat.Component.translatable("menu.savingLevel"));
            mc.disconnect(new TitleScreen(), false);
        });
        context.waitFor(mc -> server.isStopped() && !mc.hasSingleplayerServer()
                && mc.gui.screen() instanceof TitleScreen, 1200);
    }
}
