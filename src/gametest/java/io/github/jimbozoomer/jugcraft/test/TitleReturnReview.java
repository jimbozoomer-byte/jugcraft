package io.github.jimbozoomer.jugcraft.test;

import com.mojang.authlib.GameProfile;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.JournalHonours;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * A real observing client tracks a second local identity on an embedded connection.
 * Exercise the renderer, tracking attachment visibility and a disk-backed logout.
 * A private stamp must stay private even while its title is public.
 */
public final class TitleReturnReview implements FabricClientGameTest {
    private static final UUID id=UUID.randomUUID();
    private static void join(MinecraftServer s,boolean reload){
        var profile=new GameProfile(id,"Mira");
        var cookie=CommonListenerCookie.createInitial(profile,false);
        var player=new ServerPlayer(s,s.overworld(),profile,cookie.clientInformation());
        if(reload){
            player.load(TagValueInput.create(ProblemReporter.DISCARDING,s.registryAccess(),s.getPlayerList().loadPlayerData(player.nameAndId()).orElseThrow()));
            if(!JournalHonours.worn(player).equals("root") || !JournalHonours.stamps(player).contains("root"))
                throw new AssertionError("Lost stamp or title");
        }
        player.snapTo(.5,99,4.5,180,0);
        var connection=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        s.getPlayerList().placeNewPlayer(connection,player,cookie);
    }
    private static void visible(ClientGameTestContext c,String name,boolean worn,boolean hidden){
        c.waitFor(mc->mc.level.players().stream().anyMatch(p->p.getUUID().equals(id)&&JournalHonours.worn(p).equals(worn?"root":"")),500);
        c.waitTicks(16);
        c.runOnClient(mc->{
            var p=mc.level.getPlayerByUUID(id);
            if(!JournalHonours.stamps(p).isEmpty()||!JournalHonours.stamps(mc.player).isEmpty())throw new AssertionError("Private album leaked");
            var state=mc.getEntityRenderDispatcher().getRenderer(p).createRenderState(p,0);
            if(hidden?state.nameTag!=null:state.nameTag==null||state.nameTag.getString().contains("Shaftwright")!=worn)
                throw new AssertionError(name+" unexpected rendered name "+state.nameTag+" (HUD hidden="+mc.gui.hud.isHidden()+")");
            mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);
        });
        c.waitTicks(4);c.takeScreenshot(name);
    }
    private static void hud(ClientGameTestContext c,boolean hidden){
        c.runOnClient(mc->{if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();});
    }
    @Override public void runTest(ClientGameTestContext c){
        // Earlier screenshot tests can leave F1 active, suppressing even normal player names.
        boolean previous=c.computeOnClient(mc->mc.gui.hud.isHidden());
        try(var w=c.worldBuilder().adjustSettings(a->{for(var p:a.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))a.setWorldType(p);a.setGenerateStructures(false);}).create()){
            hud(c,false);
            w.getConnection().waitForChunksRender();
            var s=w.getServer();
            s.runCommand("fill -8 98 -6 8 98 10 minecraft:spruce_planks");
            s.runCommand("fill -7 99 8 7 103 8 minecraft:stone_bricks");
            s.runCommand("time set noon");
            s.runCommand("tp @p 0.5 99 0.5 0 0");
            s.runOnServer(server->join(server,false));
            for(var g:FieldJournal.paths().getFirst().goals())s.runCommand("advancement grant Mira only jugcraft:"+g.id());
            s.runOnServer(server->{
                var p=server.getPlayerList().getPlayer(id);
                FieldJournal.snapshot(p);
                FieldJournal.edit(p,new FieldJournal.Edit("wear","root"));
            });
            visible(c,"worn",true,false);
            s.runOnServer(server->TestPlayers.leave(server.getPlayerList().getPlayer(id)));
            c.waitFor(mc->mc.level.getPlayerByUUID(id)==null,300);
            s.runOnServer(server->join(server,true));
            visible(c,"restored",true,false);
            s.runCommand("team add curtains");
            s.runCommand("team modify curtains nametagVisibility never");
            s.runCommand("team join curtains Mira");
            visible(c,"hidden",true,true);
            s.runCommand("team leave Mira");
            s.runOnServer(server->FieldJournal.edit(server.getPlayerList().getPlayer(id),new FieldJournal.Edit("wear","")));
            visible(c,"removed",false,false);
            s.runOnServer(server->TestPlayers.leave(server.getPlayerList().getPlayer(id)));
        } finally {
            hud(c,previous);
        }
    }
}
