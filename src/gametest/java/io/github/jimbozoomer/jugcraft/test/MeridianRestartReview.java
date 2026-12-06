package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.clockwork.Clockwork;
import io.github.jimbozoomer.jugcraft.clockwork.ClockworkElf;
import io.github.jimbozoomer.jugcraft.clockwork.MeridianVisits;
import io.github.jimbozoomer.jugcraft.pharmacology.PsychedelicPharmacy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Opt-in pair of JVM runs in a disposable game directory. Never opens an unmarked save. */
final class MeridianRestartReview {
    private static final String FLAG="jugcraft.review.meridianRestart";
    private static final String MARKER=".meridian-restart-fixture";

    static boolean requested(ClientGameTestContext c) {
        String phase=System.getProperty(FLAG,"");
        if (phase.isEmpty()) return false;
        try {
            if (phase.equals("save")) save(c);
            else if (phase.equals("resume")) resume(c);
            else throw new IllegalArgumentException(FLAG);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return true;
    }

    private static void save(ClientGameTestContext c) throws IOException {
        Path path;
        try (var world=c.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            path=world.getWorldSave().getSaveDirectory();
            var host=world.getServer();
            host.runCommand("gamemode survival @p");
            host.runCommand("fill 5 84 5 11 84 11 minecraft:stone");
            host.runCommand("tp @p 8.5 85 8.5 41 12");
            c.waitTicks(18);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                MeridianGameTests.vision(p);
                if (!MeridianGameTests.watch(p)) throw new AssertionError("Crossing failed");
            });
            c.waitTicks(20);
            host.runCommand("execute in jugcraft:meridian run tp @a 26.5 65 16.5");
            c.waitTicks(12);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                var smith=p.level().getEntitiesOfClass(ClockworkElf.class,new AABB(0,60,0,32,90,32))
                        .stream().filter(e -> e.getType()==ClockworkElf.Shop.HOROLOGIST.type).findFirst().orElseThrow();
                smith.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                var menu=(MerchantMenu)p.containerMenu;
                menu.setSelectionHint(menu.getOffers().size()-1);
                menu.getSlot(0).set(new ItemStack(PsychedelicPharmacy.item("oneiric_imprint")));
                menu.getSlot(1).set(new ItemStack(Items.GOLD_INGOT,2));
                menu.quickMoveStack(p,2);
                p.closeContainer();
                if (!MeridianVisits.visiting(p) || p.getInventory().countItem(Clockwork.bearing)!=4)
                    throw new AssertionError("Expected a paid purchase inside the market");
            });
        }
        Files.writeString(path.resolve(MARKER),Long.toString(ProcessHandle.current().pid()),StandardOpenOption.CREATE_NEW);
    }

    private static void resume(ClientGameTestContext c) throws IOException {
        var saves=c.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("saves"));
        Path dir;
        try (var folders=Files.list(saves)) {
            var fixtures=folders.filter(f -> !Files.isSymbolicLink(f) && Files.isRegularFile(f.resolve(MARKER))).toList();
            if (fixtures.size()!=1) throw new AssertionError("Expected one marked test save");
            dir=fixtures.getFirst();
        }
        if (Long.parseLong(Files.readString(dir.resolve(MARKER)))==ProcessHandle.current().pid())
            throw new AssertionError("Use a fresh process for resume");
        c.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),
                () -> {throw new AssertionError("Could not reopen the fixture");}));
        c.waitFor(mc -> mc.player!=null && mc.getSingleplayerServer()!=null,2400);
        c.waitTicks(60);
        var server=c.computeOnClient(mc -> mc.getSingleplayerServer());
        var checked=server.submit(() -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            var history=MeridianVisits.record(p);
            if (p.level()!=server.overworld() || !p.blockPosition().equals(new BlockPos(8,85,8))
                    || history.trip().isPresent() || history.visits()!=1
                    || p.getInventory().countItem(Clockwork.bearing)!=4)
                throw new AssertionError("Expected exact return and one conserved purchase after reopening");
            return true;
        });
        c.waitFor(mc -> checked.isDone(),300);
        checked.join();
        c.runOnClient(mc -> mc.disconnect(new TitleScreen(),false));
        c.waitFor(mc -> server.isStopped() && !mc.hasSingleplayerServer(),1200);
        c.waitTicks(3);
    }
}
