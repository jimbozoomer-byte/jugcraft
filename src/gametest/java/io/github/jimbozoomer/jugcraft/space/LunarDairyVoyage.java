package io.github.jimbozoomer.jugcraft.space;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Opt-in. Two separate processes must share one disposable save. Let the
 * real scheduler, hoppers, station and disk persistence handle both wheels. */
public final class LunarDairyVoyage implements FabricClientGameTest {
    private static final String MARK = ".jugcraft-dairy-voyage";
    static final BlockPos BASE = new BlockPos(1032,150,1032);

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    static Container at(ServerLevel level, int dy) {
        return (Container)level.getBlockEntity(BASE.above(dy));
    }

    static void build(ServerLevel w,boolean stock) {
        for (int x=-3;x<=3;x++) for (int z=-2;z<=4;z++) for (int y=-1;y<=9;y++) {
            boolean wall = Math.abs(x)==3 || z==-2 || z==4 || y==-1 || y==9;
            w.setBlockAndUpdate(BASE.offset(x,y,z),(wall ? HULL : Blocks.AIR).defaultBlockState());
        }
        var vent = BASE.offset(-3,2,1);
        w.setBlockAndUpdate(vent,Station.SUPPORT.defaultBlockState().setValue(LifeSupport.FACE,Direction.EAST));
        var unit = (LifeSupport.Unit)w.getBlockEntity(vent);
        unit.water.fill(Fluids.WATER,4000);
        unit.power.setAmount(24000);
        Block[] column = {Blocks.BARREL,Blocks.HOPPER,RACK,Blocks.HOPPER,PRESS,Blocks.HOPPER,VAT,Blocks.HOPPER};
        for (int i=0;i<column.length;i++) w.setBlockAndUpdate(BASE.above(i),column[i].defaultBlockState());
        w.setBlockAndUpdate(BASE.above(2).west(),LunarChoir.LIGHT.defaultBlockState());
        // Attach an empty second bay. Check the join and separate inventories after restart.
        w.setBlockAndUpdate(BASE.above(2).east(),RACK.defaultBlockState().setValue(AgingRack.RIGHT,true));
        var side = BASE.above(6).west();
        w.setBlockAndUpdate(side,Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING,Direction.EAST));
        ((Container)w.getBlockEntity(side)).setItem(0,new ItemStack(CULTURE));
        if(stock)at(w,7).setItem(0,new ItemStack(MILK,2));
    }

    private static void enter(ServerLevel w) {
        var p = w.getServer().getPlayerList().getPlayers().getFirst();
        p.teleportTo(w,BASE.getX()+.5,BASE.getY()+1,BASE.getZ()+3.5,Set.of(),180,-10,true);
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        var phase = System.getenv("JUGCRAFT_DAIRY_VOYAGE");
        if (phase == null || phase.isBlank()) return;
        try {
            if ("save".equals(phase)) save(ctx);
            else if ("resume".equals(phase)) resume(ctx);
            else throw new IllegalArgumentException("Expected save or resume");
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }

    private static void save(ClientGameTestContext ctx) throws IOException {
        Path dir;
        int remaining;
        try (var world=ctx.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var host=world.getServer();
            host.runCommand("gamemode creative @p");
            host.runOnServer(server -> {
                var w=server.getLevel(ORBIT);
                build(w,true);
                enter(w);
            });
            ctx.waitTicks(1800);
            remaining=host.computeOnServer(server -> {
                var w=server.getLevel(ORBIT);
                var unit=(LifeSupport.Unit)w.getBlockEntity(BASE.offset(-3,2,1));
                check(unit.air>0 && unit.seal==Atmosphere.Seal.CLOSED,"Powered sealed station");
                var bay=(Creamery)at(w,2);
                check(bay.batch()==Creamery.Batch.GOLD && bay.remaining()<120 && bay.remaining()>0,
                        "First wheel aging after normal vat and press ticks, got "+bay.batch());
                check(at(w,0).isEmpty(),"No early payout");
                System.out.println("[dairy-voyage] before unload remaining="+bay.remaining());
                return bay.remaining();
            });
            // Leave the dimension before closing. Wait for the station to unload.
            host.runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .teleportTo(server.overworld(),0,160,0,Set.of(),0,0,true));
            ctx.waitTicks(700);
            check(host.computeOnServer(server -> !server.getLevel(ORBIT).hasChunkAt(BASE)),"Station really unloaded");
            dir=world.getWorldSave().getSaveDirectory();
        }
        Files.writeString(dir.resolve(MARK),ProcessHandle.current().pid()+" "+remaining,StandardOpenOption.CREATE_NEW);
    }

    private static void resume(ClientGameTestContext ctx) throws IOException {
        Path dir;
        try (var saves=Files.list(Path.of("saves"))) {
            var found=saves.filter(p -> !Files.isSymbolicLink(p) && Files.isRegularFile(p.resolve(MARK))).toList();
            check(found.size()==1,"Use a single marked dairy save");
            dir=found.getFirst();
        }
        var before=Files.readString(dir.resolve(MARK)).split(" ");
        check(Long.parseLong(before[0])!=ProcessHandle.current().pid(),"Restart the test client");
        ctx.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),
                () -> { throw new AssertionError("Cannot reopen dairy"); }));
        ctx.waitFor(mc -> mc.player!=null && mc.getSingleplayerServer()!=null && mc.gui.screen()==null,2400);
        var server=ctx.computeOnClient(mc -> mc.getSingleplayerServer());
        var loaded=server.submit(() -> {
            var w=server.getLevel(ORBIT);
            enter(w);
            var bay=(Creamery)at(w,2);
            System.out.println("[dairy-voyage] after reload remaining="+bay.remaining());
            check(bay.batch()==Creamery.Batch.GOLD && bay.remaining()>0 && bay.remaining()<=Integer.parseInt(before[1]),
                    "Work survived unload and restart");
            check(w.getBlockState(BASE.above(2)).getValue(AgingRack.LEFT),"Joined state survived");
        });
        ctx.waitFor(mc -> loaded.isDone(),1200);
        loaded.join();
        ctx.waitTicks(5200);
        var finished=server.submit(() -> {
            var w=server.getLevel(ORBIT);
            check(at(w,0).countItem(AGED.asItem())==2,"Two finished wheels in barrel");
            check(at(w,5).countItem(TIN.asItem())==2 && at(w,5).countItem(CULTURE.asItem())==2,"Both cans and extra starters");
            check(at(w,6).countItem(CULTURE.asItem())==1,"Original starter retained");
            for(int i:new int[]{1,2,3,4,7}) check(at(w,i).isEmpty(),"No duplicate at "+i);
            check(((Container)w.getBlockEntity(BASE.above(2).east())).isEmpty(),"No cross-feed");
            System.out.println("[dairy-voyage] two wheels, two cans, two spare cultures and the retained mother");
        });
        ctx.waitFor(mc -> finished.isDone(),1200);
        finished.join();
        // Leave the remote station and let the dimension transition finish before
        // asking Fabric's test runner to drive the disconnect on its next tick.
        server.execute(() -> server.getPlayerList().getPlayers().getFirst()
                .teleportTo(server.overworld(),0,160,0,Set.of(),0,0,true));
        ctx.waitFor(mc -> mc.level!=null && mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
                && mc.player!=null && mc.gui.screen()==null,1200);
        ctx.waitTicks(80);
        ctx.runOnClient(mc -> {
            mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
            mc.disconnect(new TitleScreen(),false);
        });
        ctx.waitFor(mc -> server.isStopped() && !mc.hasSingleplayerServer() && mc.gui.screen() instanceof TitleScreen,1200);
    }
}
