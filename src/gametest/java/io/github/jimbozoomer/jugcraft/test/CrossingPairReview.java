package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.space.CutVisit;
import java.io.IOException;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.inventory.*;

/** Give the two private clients a fresh shared pair.review folder. Repeat
 * with a copy of the closed lead save and -Dcut.resume=true to collect. */
public final class CrossingPairReview extends PairedClients implements FabricClientGameTest {
    private static TestDedicatedServerContext reopen(ClientGameTestContext c){
        var dedicated=net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil.start(c,loopback());
        return new net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl(c,dedicated);
    }
    private static void collect(ClientGameTestContext c,int slot,int count){
        c.waitFor(mc->mc.player!=null && mc.player.containerMenu instanceof ChestMenu
                && mc.player.containerMenu.getSlot(slot).getItem().getCount()==count,900);
        c.waitTicks(8);
        c.takeScreenshot("reopen");
        c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,ContainerInput.QUICK_MOVE,mc.player));
        c.waitFor(mc->mc.player.containerMenu.getSlot(slot).getItem().isEmpty(),400);
        c.runOnClient(mc->mc.player.closeContainer());
    }
    @Override public void runTest(ClientGameTestContext c){
        boolean resume=Boolean.getBoolean("cut.resume");
        boolean previous=Boolean.getBoolean("cut.previous");
        if(Boolean.getBoolean("pair.peer")){
            try{join(c);}catch(IOException e){throw new AssertionError(e);}
            waitFor(c,"ready");
            if(resume && !previous)collect(c,26,11);
            else {
                c.waitTicks(90);
                c.takeScreenshot("trail");
            }
            mark("peerDone","ok");
            waitFor(c,"done");
            leave(c);
            return;
        }
        try(var w=resume ? reopen(c) : server(c);var connection=w.connect()){
            connection.waitForChunksRender();
            invite(c,w);
            if(previous){
                check(resume,"Use a copy of the closed StudioPairReview save");
                w.runOnServer(io.github.jimbozoomer.jugcraft.space.StudioVisit::revisit);
                c.waitTicks(205); // Twelve frames at twelve server ticks each, plus chunk activation.
                w.runOnServer(io.github.jimbozoomer.jugcraft.space.StudioVisit::visitNewMarket);
                c.waitTicks(110);
                c.takeScreenshot("new_market");
                mark("ready","visit");
                waitFor(c,"peerDone");
                mark("done","ok");
                waitFor(c,"left");
                return;
            }
            w.runOnServer(s->{
                for(var p:s.getPlayerList().getPlayers())WayfarerReview.dress(p);
                CutVisit.arrive(s);
            });
            c.waitTicks(120);
            if(resume){
                w.runOnServer(CutVisit::reopenCargo);
                mark("ready","unload");
                collect(c,53,17);
                waitFor(c,"peerDone");
                c.waitTicks(15);
                w.runOnServer(CutVisit::recovered);
                w.runOnServer(CutVisit::bringHome);
            }else{
                w.runOnServer(CutVisit::load);
                mark("ready","drive");
                c.waitTicks(40);
                c.runOnClient(mc->mc.gui.setScreen(null));
                c.takeScreenshot("board");
                c.getInput().holdKey(o->o.keyUse);
                c.waitTicks(4);
                c.getInput().releaseKey(o->o.keyUse);
                c.waitFor(mc->mc.player!=null && mc.player.isPassenger(),240);
                c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
                c.getInput().holdKey(o->o.keyUp);
                c.waitTicks(48);
                c.takeScreenshot("drive");
                c.getInput().releaseKey(o->o.keyUp);
                c.getInput().holdKey(o->o.keyJump);
                c.waitTicks(6);
                c.getInput().releaseKey(o->o.keyJump);
                c.getInput().holdKey(o->o.keyShift);
                c.waitTicks(6);
                c.getInput().releaseKey(o->o.keyShift);
                c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
                waitFor(c,"peerDone");
                c.waitTicks(70);
                w.runOnServer(CutVisit::crossed);
                w.runOnServer(CutVisit::startCall);
                c.waitTicks(28);
                c.takeScreenshot("interrupted");
            }
            mark("done","ok");
            waitFor(c,"left");
        }
    }
}
