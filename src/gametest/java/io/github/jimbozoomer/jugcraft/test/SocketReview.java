package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.test.UtilityReview.*;

public final class SocketReview implements FabricClientGameTest {
    private static void map(ClientGameTestContext c,String query) {
        press(c,"Factory lines");
        c.waitFor(mc->mc.gui.screen() instanceof FactoryScreen && mc.gui.screen().children().stream()
                .anyMatch(w->w instanceof Button b && b.visible && b.getMessage().getString().contains("Port map")));
        if(!query.isEmpty()) c.runOnClient(mc->mc.gui.screen().children().stream()
                .filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue(query));
        press(c,"Port map");
        c.waitForScreen(FactoryMapScreen.class);
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -12 129 -12 12 129 12 polished_andesite");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            w.getConnection().waitForChunksRender();
            server.runOnServer(s->{
                var l=s.overworld();
                var p=s.getPlayerList().getPlayers().getFirst();
                var b=IndustrialForms.BRINE_CONCENTRATOR;
                var state=b.defaultBlockState().setValue(MachineBlock.FACING,Direction.SOUTH);
                l.setBlock(P,state,Block.UPDATE_ALL);
                b.setPlacedBy(l,P,state,null,ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FactoryDiagnostics.DEBUGGER));
                var concentrator=(FormMachineBlockEntity)l.getBlockEntity(P);
                concentrator.togglePause();
                p.openMenu(concentrator);
            });
            c.waitForScreen(FormMachineScreen.class);
            c.waitTicks(8);
            map(c,"seawater");
            press(c,"Feed");
            shot(c,"socket_empty");
            server.runOnServer(s->{
                var storage=FluidStorage.SIDED.find(s.overworld(),P.north(2).above(),Direction.NORTH);
                try(var tx=Transaction.openOuter()) {
                    check(storage.insert(FluidVariant.of(PetroFluids.SEAWATER.source()),FluidConstants.BUCKET,tx)>0,"Prime the feed");
                    tx.commit();
                }
            });
            c.waitFor(mc->mc.player.containerMenu instanceof FormMachineMenu m && m.tankAmount(0)==1000);
            press(c,"Pin face");
            shot(c,"socket_filled");
            server.runOnServer(s->((FormMachineBlockEntity)s.overworld().getBlockEntity(P)).togglePause());
            c.waitFor(mc->mc.player.containerMenu instanceof FormMachineMenu m && m.tankAmount(0)==0 && m.tankReserved(1)>0);
            press(c,"Product");
            shot(c,"socket_reserved");
            press(c,"Back");
            press(c,"Done");
            c.waitForScreen(FormMachineScreen.class);
            close(c);
            server.runCommand("tp @p 1.85 130 -5.6 18 4");
            c.waitTicks(215);
            shot(c,"socket_world");
            server.runCommand("tp @p -6.5 130 3.5 180 20");
            c.waitTicks(8);
            server.runOnServer(s->{
                var l=s.overworld();
                var at=P.west(7);
                var b=JugcraftMachines.MACHINES.get(MachineKind.CHEMICAL_REACTOR);
                var state=b.defaultBlockState().setValue(MachineBlock.FACING,Direction.SOUTH);
                l.setBlock(at,state,Block.UPDATE_ALL);
                b.setPlacedBy(l,at,state,null,ItemStack.EMPTY);
                s.getPlayerList().getPlayers().getFirst().openMenu((MachineBlockEntity)l.getBlockEntity(at));
            });
            c.waitForScreen(MachineScreen.class);
            c.waitTicks(10);
            map(c,"");
            press(c,"Intake 3");
            press(c,"Pin face");
            shot(c,"socket_top");
            press(c,"Intake 1");
            press(c,"Other face");
            shot(c,"socket_shared");
            press(c,"Back");
            press(c,"Done");
            close(c);
        }
    }
}
