package io.github.jimbozoomer.jugcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import io.github.jimbozoomer.jugcraft.grave.*;
import io.github.jimbozoomer.jugcraft.town.Jugs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;

public final class OfficePairReview extends PairedClients implements FabricClientGameTest {
    static void click(ClientGameTestContext c,int action){
        c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,action));
        c.waitTicks(10);
    }
    @Override public void runTest(ClientGameTestContext c){
        if(Boolean.getBoolean("pair.peer")){
            try{
                join(c);waitFor(c,"ledger");
                c.waitFor(mc->mc.player.containerMenu instanceof DeathLedger,600);
                c.runOnClient(mc->check(((DeathLedger)mc.player.containerMenu).view.rows().isEmpty(),"Peer saw another player's graves"));
                mark("private","yes");waitFor(c,"returned");leave(c);return;
            }catch(Exception e){throw new RuntimeException(e);}
        }
        try(var w=server(c);var conn=w.connect()){
            conn.waitForChunksRender();
            invite(c,w);
            w.runCommand("difficulty peaceful");
            w.runCommand("gamemode survival @a");
            w.runCommand("fill -10 84 -4 36 84 16 minecraft:stone");
            w.runCommand("execute in minecraft:the_nether run fill 1 85 1 9 90 9 minecraft:air");
            w.runCommand("execute in minecraft:the_nether run fill 1 84 1 9 84 9 minecraft:stone");
            w.runCommand("spawnpoint @a 5 85 6");
            for(int i=0;i<2;i++){
                w.runCommand(i==0?"tp MusicLead 8 85 6":"execute in minecraft:the_nether run tp MusicLead 5 85 5");
                c.waitTicks(20);
                w.runCommand("clear MusicLead");
                w.runCommand("give MusicLead minecraft:"+(i==0?"lapis_lazuli 17":"emerald 6"));
                w.runCommand("kill MusicLead");
                c.waitTicks(20);c.runOnClient(mc->mc.player.respawn());c.waitTicks(45);
            }
            w.runOnServer(s->{
                var p=s.getPlayerList().getPlayerByName("MusicLead");
                Jugs.add(s,p.getUUID(),100);
                var graves=GraveStore.get(s).owned(p.getUUID());
                check(graves.size()==2 && graves.stream().allMatch(GraveStore.Grave::marked),"Expected two physical graves "+graves);
            });
            String[] names={"MusicLead","EchoPeer"};
            for(int i=0;i<2;i++){
                w.runCommand("tp "+names[i]+" "+(24*i+.5)+" 85 6.5 180 0");
                w.runCommand("execute as "+names[i]+" at @s run jugcraft office place");
                w.runCommand("tp "+names[i]+" "+(24*i+.5)+" 85 3.5 180 0");
            }
            w.waitFor(s->s.getLevel(DeathsOffice.REALM).players().size()==2,450);
            w.runCommand("execute in jugcraft:deaths_office run tp MusicLead 0.5 65 2.5");
            w.runCommand("execute in jugcraft:deaths_office run tp EchoPeer 2.5 65 2.5");
            c.waitTicks(40);
            w.runOnServer(s->s.getPlayerList().getPlayers().forEach(DeathLedger::open));
            mark("ledger","yes");waitFor(c,"private");
            c.waitFor(mc->mc.player.containerMenu instanceof DeathLedger,600);
            click(c,DeathLedger.SELECT+1);click(c,DeathLedger.PAY);
            w.runOnServer(s->{
                var p=s.getPlayerList().getPlayerByName("MusicLead");
                check(p.getInventory().countItem(Items.LAPIS_LAZULI)==17 && GraveStore.get(s).owned(p.getUUID()).size()==1,"Oldest purchase");
                for(var visitor:s.getPlayerList().getPlayers())visitor.closeContainer();
            });
            w.runCommand("execute in jugcraft:deaths_office run tp @a 0.5 65 13.5");
            w.waitFor(s->s.overworld().players().size()==2,320);
            w.runOnServer(s->{
                for(int i=0;i<2;i++)check(s.getPlayerList().getPlayerByName(names[i]).blockPosition()
                    .closerThan(new BlockPos(i*24,85,3),4),"Shared the wrong exit");
            });
            w.runCommand("execute in minecraft:the_nether run tp MusicLead 5 85 5");
            c.waitTicks(25);
            w.runOnServer(s->{
                var p=s.getPlayerList().getPlayerByName("MusicLead");
                var g=GraveStore.get(s).owned(p.getUUID()).getFirst();
                check(p.level().getBlockState(g.location().pos()).is(DeathGraves.MARKER),"Other grave disappeared");
                DeathGraves.recover(p,g.id());
                check(p.getInventory().countItem(Items.EMERALD)==6 && GraveStore.get(s).owned(p.getUUID()).isEmpty(),"Free recovery failed");
            });
            mark("returned","yes");waitFor(c,"left");
        }
    }
}
