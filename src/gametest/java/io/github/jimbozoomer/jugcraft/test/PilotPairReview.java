package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.space.PilotVisit;
import java.io.IOException;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;

/** Opt-in loopback test. One player buys while the other leaves payment on the counter. */
public final class PilotPairReview extends PairedClients implements FabricClientGameTest {
    private static void preview(ClientGameTestContext c){
        c.waitFor(mc->mc.player!=null && mc.player.containerMenu instanceof MerchantMenu menu
                && !menu.getSlot(2).getItem().isEmpty(),1200);
        c.waitTicks(6);
    }
    @Override public void runTest(ClientGameTestContext c){
        if(Boolean.getBoolean("pair.peer")){
            try{join(c);}catch(IOException e){throw new AssertionError(e);}
            waitFor(c,"offers");
            preview(c);
            c.takeScreenshot("pilot_counter");
            mark("preview","two figs");
            c.waitFor(mc->mc.player.containerMenu==mc.player.inventoryMenu,1200);
            mark("closed","dry");
            waitFor(c,"done");
            leave(c);
            return;
        }
        try(var w=server(c);var connection=w.connect()){
            connection.waitForChunksRender();
            invite(c,w);
            w.runOnServer(s->{
                for(var p:s.getPlayerList().getPlayers())WayfarerReview.dress(p);
                PilotVisit.arrive(s);
            });
            c.waitTicks(110);
            w.runOnServer(PilotVisit::shop);
            mark("offers","open");
            waitFor(c,"preview");
            preview(c);
            c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,2,0,ContainerInput.QUICK_MOVE,mc.player));
            c.waitTicks(18);
            w.runOnServer(PilotVisit::sold);
            c.waitTicks(115);
            w.runOnServer(PilotVisit::drain);
            waitFor(c,"closed");
            w.runOnServer(PilotVisit::obstacle);
            boolean approached=false,turned=false;
            for(int i=0;i<75;i++){
                double z=w.computeOnServer(PilotVisit::position);
                if(z>21.7)approached=true;
                if(approached && z<19.5){turned=true;break;}
                c.waitTicks(10);
            }
            check(turned,"Resume after flooding and turn at a player block");
            w.runOnServer(PilotVisit::visitShed);
            c.waitTicks(75);
            w.runOnServer(s->PilotVisit.competingMail(s,0));
            c.waitTicks(42);
            w.runOnServer(s->PilotVisit.competingMail(s,1));
            c.waitTicks(18);
            w.runOnServer(s->PilotVisit.competingMail(s,2));
            c.waitTicks(345);
            w.runOnServer(s->PilotVisit.competingMail(s,3));
            mark("done","Chart, refund, obstacle and competing parcel deliveries passed");
            waitFor(c,"left");
        }
    }
}
