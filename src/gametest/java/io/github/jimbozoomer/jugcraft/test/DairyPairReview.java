package io.github.jimbozoomer.jugcraft.test;

import java.io.IOException;
import java.nio.file.*;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.inventory.*;

/** Run one pair, copy its closed disposable world and run a fresh pair with
 * -Ddairy.resume=true. The second client collects through its live barrel menu. */
public final class DairyPairReview extends PairedClients implements FabricClientGameTest {
    private static void aboard(ClientGameTestContext c){
        c.waitFor(mc->mc.level!=null && Port.at(mc.level)==Port.ORBIT && mc.level.players().size()==2,2400);
    }
    private static void elapsed(ClientGameTestContext c,int ticks){
        long start=c.computeOnClient(mc->mc.level.getGameTime());
        c.waitFor(mc->mc.level!=null && mc.level.getGameTime()>=start+ticks,ticks*3);
    }
    // Fabric's world builder always clears the old save. Reuse its dedicated runner
    // directly for the second half, only inside a marked, disposable copy.
    private static final Path MARK=Path.of("world",".dairy-pair");
    private static net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext reopen(ClientGameTestContext c){
        try{
            check(!Files.isSymbolicLink(MARK.getParent()) && Files.isRegularFile(MARK)
                    && !Files.readString(MARK).equals(Path.of("").toRealPath().toString()),"Copy the closed dairy fixture first");
        }catch(IOException e){throw new AssertionError(e);}
        var dedicated=net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil.start(c,loopback());
        return new net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl(c,dedicated);
    }
    @Override public void runTest(ClientGameTestContext c){
        boolean resume=Boolean.getBoolean("dairy.resume");
        boolean build=Boolean.getBoolean("dairy.build");
        if(Boolean.getBoolean("pair.peer")){
            try{join(c);}catch(IOException ex){throw new AssertionError(ex);}
            aboard(c);
            mark("aboard","both visible");
            if(resume){
                c.waitFor(mc->mc.player!=null && mc.player.containerMenu instanceof ChestMenu,18000);
                c.waitTicks(5);
                c.takeScreenshot("orbital_harvest");
                c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,0,0,ContainerInput.QUICK_MOVE,mc.player));
                c.waitTicks(20);
                mark("collected","yes");
            }
            var done=Path.of(System.getProperty("pair.review"),"done");
            c.waitFor(mc->Files.exists(done) || mc.level==null,24000);
            check(Files.exists(done),"Host disconnected before the dairy check finished");
            leave(c);
            return;
        }
        try(var w=resume ? reopen(c) : server(c);var connection=w.connect()){
            connection.waitForChunksRender();
            invite(c,w);
            w.runOnServer(s->{
                for(var p:s.getPlayerList().getPlayers())WayfarerReview.dress(p);
                if(build && !resume)BuiltOrbitalFarm.build(s);
                else OrbitalFarm.board(s,resume);
            });
            aboard(c);
            waitFor(c,"aboard");
            if(resume){
                elapsed(c,5200);
                w.runOnServer(OrbitalFarm::open);
                waitFor(c,"collected");
                w.runOnServer(OrbitalFarm::collected);
            }else{
                if(build){
                    // Accelerate only crop random ticks. Air, fuel, animal growth,
                    // hoppers, aging and the two bulkheads use normal game ticks.
                    w.runCommand("gamerule minecraft:random_tick_speed 256");
                    w.runOnServer(BuiltOrbitalFarm::raise);
                    elapsed(c,2400);
                    w.runOnServer(BuiltOrbitalFarm::cycle);
                    elapsed(c,100);
                    w.runOnServer(BuiltOrbitalFarm::cross);
                    elapsed(c,100);
                    w.runOnServer(BuiltOrbitalFarm::back);
                    elapsed(c,100);
                    w.runCommand("gamerule minecraft:random_tick_speed 3");
                    w.runOnServer(BuiltOrbitalFarm::supply);
                }else w.runOnServer(OrbitalFarm::supply);
                elapsed(c,1800);
                c.takeScreenshot("orbital_herd");
                w.runOnServer(OrbitalFarm::depart);
                c.waitTicks(720);
                w.runOnServer(OrbitalFarm::unloaded);
            }
            mark("done",resume ? "two wheels collected" : "station unloaded");
            waitFor(c,"left");
        }
        if(!resume)try{
            Files.writeString(MARK,Path.of("").toRealPath().toString(),StandardOpenOption.CREATE_NEW);
        }catch(IOException e){throw new AssertionError(e);}
    }
}
