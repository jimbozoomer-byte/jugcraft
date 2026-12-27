package io.github.jimbozoomer.jugcraft.space;

import java.nio.file.*;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.check;

/** Start an explicitly marked copy of the closed Twin Sails two-player fixture.
 * Check the pilot's new Belt records after another save and reopen. */
public final class DriftUpgradeReview implements FabricClientGameTest {
    private static void inspect(MinecraftServer server,boolean resume){
        var mars=server.getLevel(Spaceflight.MARS);
        var town=MarsPyramidGameTests.town(mars,1,77);
        check(PortHistory.plan(mars,town).regional(),"Original Martian port");
        check(mars.getBlockState(town.offset(2,1,2)).is(Blocks.EMERALD_BLOCK),"Two-player building edit");
        check(mars.getBlockState(town.offset(EchoRooms.STALL)).getValue(RiverWork.MENDED),"Repaired shade");
        check(!mars.getBlockState(TideArchive.seal(town)).getValue(TideArchive.ANSWERED),"Older archive progress");
        var belt=server.getLevel(Spaceflight.BELT);
        check(belt!=null,"Load the new dimension from a pre-Belt world");
        var c=DriftHarbor.center(belt.getSeed(),new BlockPos(384,0,-576));
        var pad=DriftHarbor.berth(belt.getSeed(),c);
        check(Port.BELT.approach(belt,pad)!=null,"Old-save pilots can use the harbor");
        var p=server.getPlayerList().getPlayers().getFirst();
        var cache=WreckLocker.site(c);belt.getChunkAt(cache);
        p.teleportTo(belt,cache.getX()+.5,cache.getY(),cache.getZ()+2.5,Set.of(),180,15,true);
        p.getInventory().setSelectedSlot(8);
        String claim="tow_manifest/"+c.asLong()+"/"+p.getUUID();
        var rack=c.offset(8,3,-8);
        belt.getChunkAt(rack);
        if(resume){
            check(GuildLedger.of(belt).flags(claim)==1,"Pilot's saved wreck claim");
            check(p.getInventory().countItem(DriftBelt.TALLY)==1,"Saved pilot cargo");
            check(belt.getBlockState(rack).is(DriftBelt.GARDEN),"Surviving root rack");
        }else{
            check(GuildLedger.of(belt).flags(claim)==0,"First landing");
        }
        ChoirGameTests.use(p,cache);
        check(p.getInventory().countItem(DriftBelt.TALLY)==1,"One receipt across both launches");
        System.out.println("[drift upgrade] Historic town, player edit, market contract, archive and Belt dock verified; resume="+resume);
    }

    @Override public void runTest(ClientGameTestContext ctx){
        if (!Files.isRegularFile(Path.of("world", ".drift-copy-marker"))) return;
        try{
            Path here=Path.of("world").toRealPath();
            Path mark=here.resolve(".drift-copy-marker");
            check(Files.isRegularFile(mark) && !Files.isSymbolicLink(here) &&
                    !Path.of(Files.readString(mark).strip()).toRealPath().equals(here),"Use a marked, closed copy");
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
        var props=new Properties();
        props.setProperty("server-ip","127.0.0.1");
        props.setProperty("server-port",System.getProperty("drift.port"));
        props.setProperty("view-distance","4");props.setProperty("simulation-distance","4");
        props.setProperty("online-mode","false");props.setProperty("spawn-protection","0");
        var dedicated=net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil.start(ctx,props);
        try(var server=new net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl(ctx,dedicated);
            var connection=server.connect()){
            connection.waitForChunksRender();
            server.runOnServer(s->inspect(s,Boolean.getBoolean("drift.resume")));
        }
    }
}
