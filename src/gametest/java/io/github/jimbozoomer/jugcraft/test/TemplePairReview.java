package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.space.TempleVisit;
import java.io.IOException;
import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.phys.BlockHitResult;

/** Two private clients recover silk from the same wreck. One repairs
 * the shade. Reopen a closed copy with -Dtemple.resume=true and check
 * the second visitor can still earn the miniature by supplying a spare.
 * The fixture supplies suits, viewpoint and hotbar selection. */
public final class TemplePairReview extends PairedClients implements FabricClientGameTest {
    private static TestDedicatedServerContext reopen(ClientGameTestContext c){
        var dedicated=net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil.start(c,loopback());
        return new net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl(c,dedicated);
    }
    private static void click(ClientGameTestContext c,int i){
        String id="aim"+i;
        waitFor(c,id);
        long q;
        try{q=Long.parseLong(Files.readString(Path.of(System.getProperty("pair.review"),id)));}
        catch(IOException e){throw new AssertionError(e);}
        c.waitTicks(16);
        // Returning players can have the town bulletin open over the
        // world. Dismiss that particular screen as a player would.
        if(c.computeOnClient(mc->mc.gui.screen()!=null &&
                mc.gui.screen().getClass().getSimpleName().equals("TownDispatchScreen"))){
            c.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
            c.waitForScreen(null);
        }
        c.runOnClient(mc->System.out.println("[temple view] step "+i+" expected "+net.minecraft.core.BlockPos.of(q)
                +" from "+mc.player.getEyePosition()+" hit "+(mc.hitResult instanceof BlockHitResult b ? b.getBlockPos() : mc.hitResult)+" screen "+mc.gui.screen()));
        c.waitFor(mc->mc.gui.screen()==null && mc.hitResult instanceof BlockHitResult hit
            && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().asLong()==q,300);
        c.waitTicks(6);
        c.getInput().holdKey(o->o.keyUse);
        c.waitTicks(1);
        c.getInput().releaseKey(o->o.keyUse);
        c.waitTicks(10);
        if(i>=2)c.takeScreenshot("claim"+i);
        mark("used"+i,"ok");
    }
    @Override public void runTest(ClientGameTestContext c){
        boolean resume=Boolean.getBoolean("temple.resume");
        int first=resume?3:0,last=resume?5:2;
        if(Boolean.getBoolean("pair.peer")){
            try{join(c);}catch(IOException e){throw new AssertionError(e);}
            for(int i=first;i<=last;i++)if(TempleVisit.peer(i))click(c,i);
            waitFor(c,"done");
            c.waitTicks(25);
            c.takeScreenshot("peer");
            leave(c);
            return;
        }
        try(var w=resume?reopen(c):server(c);var connection=w.connect()){
            connection.waitForChunksRender();
            invite(c,w);
            w.runOnServer(s->{
                for(var p:s.getPlayerList().getPlayers())WayfarerReview.dress(p);
                TempleVisit.start(s,resume);
            });
            c.waitTicks(80);
            for(int i=first;i<=last;i++){
                int step=i;
                long target=w.computeOnServer(s->TempleVisit.aim(s,step));
                mark("aim"+i,Long.toString(target));
                if(!TempleVisit.peer(i))click(c,i);
                waitFor(c,"used"+i);
                c.waitTicks(5);
                w.runOnServer(s->TempleVisit.inspect(s,step));
            }
            w.runOnServer(s->TempleVisit.finish(s,resume));
            c.waitTicks(25);
            c.takeScreenshot("shared");
            mark("done","ok");
            waitFor(c,"left");
        }
    }
}
