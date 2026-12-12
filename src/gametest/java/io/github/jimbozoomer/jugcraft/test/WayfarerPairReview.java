package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.space.*;
import java.io.IOException;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Opt-in loopback pair. Both clients must see both riders after every dimension
 * change. Only supplies and boarding are staged. All flight commands use the GUI. */
public final class WayfarerPairReview extends PairedClients implements FabricClientGameTest {
    private static final BlockPos PAD_AT=new BlockPos(88,87,88);
    private static final Port[] TRIP={Port.ORBIT,Port.MOON,Port.MARS,Port.HOME};

    private static void board(ServerPlayer p,Lander ship) {
        p.setGameMode(GameType.SURVIVAL);
        WayfarerReview.dress(p);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        check(p.getVehicle()==ship,"Boarding");
    }
    private static void prepare(TestDedicatedServerContext w) {
        w.runOnServer(server->{
            var p=server.getPlayerList().getPlayerByName("MusicLead");
            var guest=server.getPlayerList().getPlayerByName("EchoPeer");
            check(server.getLevel(Port.ORBIT.key)!=null && server.getLevel(Port.MOON.key)!=null && server.getLevel(Port.MARS.key)!=null,"Missing flight worlds");
            var world=p.level();
            for (int x=-4;x<=4;x++) for (int z=-4;z<=4;z++)
                world.setBlockAndUpdate(PAD_AT.offset(x,0,z),PAD.defaultBlockState());
            p.teleportTo(88.5,88,92.5);
            guest.teleportTo(89.5,88,92.5);
        });
    }
    private static void place(TestDedicatedServerContext w) {
        w.runOnServer(server->{
            var p=server.getPlayerList().getPlayerByName("MusicLead");
            var world=p.level();
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(KIT));
            var hit=new BlockHitResult(Vec3.atCenterOf(PAD_AT),Direction.UP,PAD_AT,false);
            KIT.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
        });
    }
    private static void boardBoth(TestDedicatedServerContext w) {
        w.runOnServer(server->{
            var p=server.getPlayerList().getPlayerByName("MusicLead");
            var guest=server.getPlayerList().getPlayerByName("EchoPeer");
            var world=p.level();
            var ship=world.getEntitiesOfClass(Lander.class,new AABB(PAD_AT).inflate(4)).getFirst();
            board(p,ship);
            board(guest,ship);
            ship.openCustomInventoryScreen(p);
            var chart=(FlightMenu)p.containerMenu;
            chart.getSlot(0).set(new ItemStack(FUEL,TRIP.length));
            chart.getSlot(1).set(new ItemStack(HULL,17));
            p.closeContainer();
        });
    }

    private static void seePad(ClientGameTestContext c) {
        c.waitFor(mc->mc.player!=null && mc.level!=null && mc.player.blockPosition().closerThan(PAD_AT,6)
                && mc.level.getBlockState(PAD_AT).is(PAD) && mc.level.players().size()==2,1200);
    }
    private static void seeShip(ClientGameTestContext c) {
        c.waitFor(mc->!mc.level.getEntitiesOfClass(Lander.class,new AABB(PAD_AT).inflate(4)).isEmpty(),1200);
    }
    private static void seated(ClientGameTestContext c,Port port) {
        c.waitFor(mc->mc.level!=null && Port.at(mc.level)==port && mc.player!=null
                && mc.player.getVehicle() instanceof Lander ship && ship.getPassengers().size()==2
                && mc.gui.screen()==null,2400);
        c.waitTicks(15);
    }
    private static void chart(ClientGameTestContext c) {
        c.getInput().pressKey(o->o.keyInventory);
        c.waitFor(mc->mc.player.containerMenu instanceof FlightMenu,400);
        c.waitTicks(8);
    }
    private static void travel(ClientGameTestContext c,boolean guest) {
        c.waitTicks(12);
        c.runOnClient(mc->{
            // A new player can still be reading the town bulletin after boarding.
            if (mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.TownDispatchScreen news) news.onClose();
            // A second private window can lose focus and open the ordinary pause menu.
            if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.PauseScreen) mc.gui.setScreen(null);
        });
        seated(c,Port.HOME);
        mark(guest ? "guest-ready" : "pilot-ready","seated");
        waitFor(c,guest ? "pilot-ready" : "guest-ready");
        for (Port next:TRIP) {
            chart(c);
            if (guest) {
                c.waitFor(mc->mc.player.containerMenu instanceof FlightMenu m && m.target()==next && !m.ready(),600);
                WayfarerReview.click(c,55,202);
            } else {
                WayfarerReview.click(c,48,47+next.ordinal()*32);
                c.waitFor(mc->mc.player.containerMenu instanceof FlightMenu m && m.ready() && m.check()==Lander.Check.OK,600);
                WayfarerReview.click(c,55,202);
            }
            seated(c,next);
            c.takeScreenshot((guest ? "passenger_" : "pilot_")+next.name());
            mark((guest ? "guest-" : "pilot-")+next,"Both seats visible");
            waitFor(c,(guest ? "pilot-" : "guest-")+next);
            // Give landing assist time to touch down before opening the next chart.
            if (next!=Port.ORBIT) c.waitTicks(140);
        }
    }
    @Override public void runTest(ClientGameTestContext c) {
        if (Boolean.getBoolean("pair.peer")) {
            try { join(c); }
            catch (IOException e) { throw new IllegalStateException(e); }
            waitFor(c,"pad");
            seePad(c);
            mark("guest-at-pad","yes");
            seeShip(c);
            mark("guest-sees-ship","yes");
            waitFor(c,"boarded");
            travel(c,true);
            waitFor(c,"offers");
            c.waitFor(mc->mc.player.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu menu
                    && menu.getSlot(2).getItem().is(Mars.WAVE.asItem()),600);
            c.waitTicks(6);
            c.takeScreenshot("pending_trade");
            mark("preview","Eight tiles");
            c.waitFor(mc->mc.player.containerMenu==mc.player.inventoryMenu,600);
            mark("closed","Refund");
            waitFor(c,"done");
            leave(c);
            return;
        }
        try (var w=server(c);var connection=w.connect()) {
            connection.waitForChunksRender();
            invite(c,w);
            w.runCommand("difficulty peaceful");
            prepare(w);
            mark("pad","yes");
            seePad(c);
            waitFor(c,"guest-at-pad");
            place(w);
            seeShip(c);
            waitFor(c,"guest-sees-ship");
            boardBoth(w);
            mark("boarded","yes");
            travel(c,false);
            w.runOnServer(server->{
                var p=server.getPlayerList().getPlayerByName("MusicLead");
                var ship=(Lander)p.getVehicle();
                check(ship.pilot()==p && ship.guest()==server.getPlayerList().getPlayerByName("EchoPeer"),"Crew identities");
                check(ship.fuel()==0 && ship.blockPosition().equals(PAD_AT.above()),"Four paid flights to original berth");
                ship.openCustomInventoryScreen(p);
                var cargo=p.containerMenu.getSlot(1).getItem();
                check(cargo.is(HULL.asItem()) && cargo.getCount()==17,"Cargo survived four transfers");
                p.closeContainer();
            });
            // Stage an independent shore visit after checking the return berth.
            w.runOnServer(MarsVisit::arrive);
            c.waitFor(mc->mc.level!=null && mc.level.dimension().equals(Port.MARS.key),600);
            c.waitTicks(110);
            w.runOnServer(MarsVisit::trade);
            mark("offers","Open");
            waitFor(c,"preview");
            w.runOnServer(MarsVisit::drain);
            waitFor(c,"closed");
            w.runOnServer(MarsVisit::gallery);
            mark("done","Four flights, cargo intact, interrupted sale refunded, two complete murals");
            waitFor(c,"left");
        }
    }
}
