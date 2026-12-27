package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.space.StudioVisit;
import java.io.IOException;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Opt-in private multiplayer route from the two real archives to the tram. */
public final class StudioPairReview extends PairedClients implements FabricClientGameTest {
    private static void buy(ClientGameTestContext c,boolean peer){
        c.waitFor(mc->mc.player!=null && mc.player.containerMenu instanceof MerchantMenu m && !m.getOffers().isEmpty(),1200);
        c.runOnClient(mc->{
            var m=(MerchantMenu)mc.player.containerMenu;
            for(int i=0;i<m.getOffers().size();i++){
                if(!m.getOffers().get(i).getResult().is(StudioVisit.souvenir(peer)))continue;
                m.setSelectionHint(i);
                m.tryMoveItems(i);
                mc.player.connection.send(new ServerboundSelectTradePacket(i));
                return;
            }
            throw new AssertionError("Missing return offer");
        });
        c.waitFor(mc->mc.player.containerMenu.getSlot(2).getItem().is(StudioVisit.souvenir(peer)),240);
        c.waitTicks(8);
        c.takeScreenshot(peer ? "buy_ship" : "buy_clock");
        c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,2,0,ContainerInput.QUICK_MOVE,mc.player));
        c.waitFor(mc->mc.player.getInventory().countItem(StudioVisit.souvenir(peer))==1,240);
        c.runOnClient(mc->mc.player.closeContainer());
    }

    @Override public void runTest(ClientGameTestContext c){
        if(Boolean.getBoolean("pair.peer")){
            try{join(c);}catch(IOException e){throw new AssertionError(e);}
            waitFor(c,"outbound");
            c.waitFor(mc->mc.player!=null && mc.player.isPassenger(),600);
            c.waitTicks(27);
            c.takeScreenshot("second_seat");
            mark("riding","yes");
            waitFor(c,"counter");
            buy(c,true);
            mark("bought","ship");
            waitFor(c,"done");
            leave(c);
            return;
        }
        try(var w=server(c);var connection=w.connect()){
            connection.waitForChunksRender();
            invite(c,w);
            w.runOnServer(s->{
                for(var p:s.getPlayerList().getPlayers())WayfarerReview.dress(p);
                StudioVisit.shore(s);
            });
            c.waitTicks(35);
            w.runOnServer(StudioVisit::choir);
            c.waitTicks(35);
            w.runOnServer(StudioVisit::translate);
            c.waitTicks(75);
            c.takeScreenshot("shared_survey");
            w.runOnServer(StudioVisit::films);
            c.waitTicks(100);
            w.runOnServer(s->StudioVisit.board(s,true));
            c.waitTicks(87);
            w.runOnServer(StudioVisit::checkSeats);
            check(w.computeOnServer(StudioVisit::position)>-13,"Car left before meeting obstruction");
            c.waitTicks(155);
            w.runOnServer(s->{StudioVisit.arrived(s,-14);StudioVisit.board(s,false);});
            mark("outbound","both");
            waitFor(c,"riding");
            c.waitTicks(65);
            w.runOnServer(StudioVisit::checkSeats);
            c.takeScreenshot("two_riders");
            c.waitTicks(195);
            w.runOnServer(s->{StudioVisit.arrived(s,20);StudioVisit.recall(s);});
            c.waitTicks(230);
            w.runOnServer(StudioVisit::returned);
            w.runOnServer(io.github.jimbozoomer.jugcraft.space.PilotVisit::arrive);
            c.waitTicks(110);
            w.runOnServer(StudioVisit::counter);
            mark("counter","open");
            buy(c,false);
            waitFor(c,"bought");
            c.waitTicks(12);
            w.runOnServer(StudioVisit::paid);
            mark("done","Two seats, return call and purchases passed");
            waitFor(c,"left");
        }
    }
}
