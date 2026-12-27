package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.client.FirstBuildsScreen;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import java.util.Objects;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;
import static io.github.jimbozoomer.jugcraft.space.MarsWorkshopGameTests.VENT;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Flat GameTest worlds can omit orbit. Require the dimension, real pressure
 * panel data and an actual cylinder transfer in a fresh survival world. */
public final class OrbitalRefillReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.NORMAL))settings.setWorldType(preset);
            settings.setSeed("42");
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        }).create()){
            var host=world.getServer();
            var trial=new MarsWorkshopGameTests();
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(45);
            ctx.runOnClient(mc->mc.gui.setScreen(null));
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var orbit=Objects.requireNonNull(server.getLevel(ORBIT),"Missing Wayfarer orbital dimension");
                trial.craftStationKit(p,p.blockPosition().north());
                trial.pressurize(orbit);
                p.inventoryMenu.sendAllDataToRemote();
            });
            ctx.waitFor(mc->mc.level!=null && mc.level.dimension().equals(ORBIT)
                    && mc.player!=null && mc.player.getMainHandItem().is(CYLINDER),400);
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(20);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var hit=new BlockHitResult(Vec3.atCenterOf(VENT).add(.5,0,0),Direction.EAST,VENT,false);
                p.level().getBlockState(VENT).useWithoutItem(p.level(),p,hit);
                check(p.containerMenu instanceof PressureMenu,"Open Station Life Support in orbit");
            });
            ctx.waitFor(mc->mc.gui.screen()!=null && mc.player.containerMenu instanceof PressureMenu menu
                    && menu.vacuum() && menu.safe() && menu.volume()==36 && menu.water()<=688 && menu.power()>0
                    && menu.spare()>=Suit.CAPACITY*Atmosphere.BREATH,160);
            ctx.runOnClient(mc->{
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            ctx.waitTicks(6);
            ctx.takeScreenshot("orbital_refill_ready");
            // Verify the optional industrial feed reaches the open screen via real menu sync.
            host.runOnServer(server->{
                var unit=(LifeSupport.Unit)server.getLevel(ORBIT).getBlockEntity(VENT);
                unit.oxygen.fill(io.github.jimbozoomer.jugcraft.chemistry.PetroFluids.OXYGEN.fluid(),1000);
                unit.setChanged();
            });
            ctx.waitFor(mc->mc.player.containerMenu instanceof PressureMenu menu
                    && menu.oxygen()>0 && menu.water()>0 && menu.safe(),80);
            ctx.waitTicks(24);
            ctx.takeScreenshot("orbital_refill_oxygen");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.closeContainer();
                trial.refill(p.level());
                p.inventoryMenu.sendAllDataToRemote();
            });
            ctx.waitFor(mc->mc.gui.screen()==null && mc.player.getMainHandItem().is(AIR),120);
            ctx.waitTicks(12);
            ctx.takeScreenshot("orbital_refill_cabin");

            // The air gauge, journal and supplies must fit together at the smallest supported scale.
            host.runOnServer(server -> FieldJournal.edit(server.getPlayerList().getPlayers().getFirst(),
                    new FieldJournal.Edit("pin", "long_night/houses")));
            ctx.runOnClient(mc -> mc.gui.setScreen(new FirstBuildsScreen(null)));
            ctx.waitTicks(4);
            ctx.clickScreenButton("Pin supplies");
            ctx.runOnClient(mc -> {
                if (!mc.gui.screen().getNarrationMessage().getString().contains("Supplies pinned"))
                    throw new AssertionError("Packing list pin");
                mc.gui.setScreen(null);
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            ctx.waitTicks(15);
            ctx.takeScreenshot("orbital_shopping");
        }
    }
}
