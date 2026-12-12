package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;

/** Two clients at one bench, with different selections, progress, prizes and return tickets. */
public final class WorkshopPairReview extends PairedClients implements FabricClientGameTest {
    private static void use(ServerPlayer p,BlockPos pos,boolean sneak){
        p.setShiftKeyDown(sneak);
        try{
            var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
            check(UseBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,hit).consumesAction(),
                    "Cannot use "+pos+" from "+p.position());
        }finally{p.setShiftKeyDown(false);}
    }
    private static void inspect(ClientGameTestContext c,boolean peer){
        int mask=peer?2:1;
        c.waitFor(mc->mc.player!=null&&Workshop.book(mc.player).paid()==mask,400);
        c.runOnClient(mc->{
            var book=Workshop.book(mc.player);
            check(book.made()==mask&&book.design()==(peer?1:0),"Mixed commissions");
            check(mc.player.getInventory().countItem(MeridianGameTests.item("tide_world"))==(peer?0:1),"Ocean ownership");
            check(mc.player.getInventory().countItem(MeridianGameTests.item("ember_world"))==(peer?1:0),"Ember ownership");
            for(var other:mc.level.players())if(other!=mc.player)
                check(Workshop.book(other).made()==0,"Another player's journal was sent to this client");
        });
        c.getInput().pressKey(InputConstants.KEY_F1);
        c.waitTicks(55);
        c.takeScreenshot(peer?"shared_ember":"shared_ocean");
        c.getInput().pressKey(InputConstants.KEY_F1);
    }
    @Override public void runTest(ClientGameTestContext c){
        if(Boolean.getBoolean("pair.peer")){
            try{join(c);}catch(Exception e){throw new RuntimeException(e);}
            waitFor(c,"assembled");inspect(c,true);mark("seen","yes");
            waitFor(c,"done");leave(c);return;
        }
        try(var w=server(c);var conn=w.connect()){
            conn.waitForChunksRender();
            invite(c,w);
            w.runCommand("gamemode creative @a");
            w.runOnServer(s->{
                for(var p:s.getPlayerList().getPlayers()){
                    MeridianGameTests.vision(p);
                    check(MeridianGameTests.watch(p),"Market entry");
                    p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                }
            });
            c.waitTicks(35);
            w.runCommand("execute in jugcraft:meridian run tp @a 16.5 65 6.6 180 24");
            c.waitTicks(6);
            w.runOnServer(s->s.getPlayerList().getPlayers().forEach(p->use(p,new BlockPos(16,65,4),true)));
            w.waitFor(s->s.getPlayerList().getPlayers().stream().allMatch(p->Hours.below(p.position())),350);
            w.runCommand("execute in jugcraft:meridian run tp @a 208.5 65 27 0 24");
            c.waitTicks(6);
            w.runOnServer(s->s.getPlayerList().getPlayers().forEach(p->use(p,new BlockPos(208,65,29),true)));
            w.waitFor(s->s.getPlayerList().getPlayers().stream().allMatch(p->Workshop.within(p.position())),350);
            w.runCommand("execute in jugcraft:meridian run tp MusicLead 399.8 65 18.8 -177 -16");
            w.runCommand("execute in jugcraft:meridian run tp EchoPeer 401.2 65 18.8 177 -16");
            c.waitTicks(18);
            w.runOnServer(s->{
                var lead=s.getPlayerList().getPlayerByName("MusicLead");
                var peer=s.getPlayerList().getPlayerByName("EchoPeer");
                var bench=Workshop.CENTER.above();
                use(lead,bench.east(),false);
                use(peer,bench.west(),false);
                use(peer,bench.east(),true);
                use(lead,bench,false);
                use(peer,bench,false);
                use(lead,bench,false);
            });
            mark("assembled","yes");inspect(c,false);waitFor(c,"seen");
            w.runCommand("execute as MusicLead at @s run meridian leave");
            w.waitFor(s->s.getPlayerList().getPlayerByName("MusicLead").level()==s.overworld(),240);
            w.runOnServer(s->{
                var peer=s.getPlayerList().getPlayerByName("EchoPeer");
                check(Workshop.within(peer.position())&&MeridianVisits.visiting(peer),"One departure ended both visits");
            });
            w.runCommand("execute as EchoPeer at @s run meridian leave");
            w.waitFor(s->s.overworld().players().size()==2,240);
            mark("done","yes");waitFor(c,"left");
        }
    }
}
