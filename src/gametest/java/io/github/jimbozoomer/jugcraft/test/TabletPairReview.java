package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.concordance.equivalence.Assay;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import net.minecraft.server.level.ServerPlayer;
import io.github.jimbozoomer.jugcraft.client.AlchemyPatternScreen;
import io.github.jimbozoomer.jugcraft.concordance.assay.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.*;

/** Opt-in only. Start two isolated clients sharing a fresh pair.review directory. */
public final class TabletPairReview extends PairedClients implements FabricClientGameTest {
    private static void clickSlot(net.minecraft.client.Minecraft mc,int slot,int modifiers) {
        var screen=(AlchemyPatternScreen)mc.gui.screen();
        var s=mc.player.containerMenu.getSlot(slot);
        var mouse=new MouseButtonEvent((screen.width-318)/2+s.x+8,(screen.height-236)/2+s.y+8,
            new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,modifiers));
        check(screen.mouseClicked(mouse,false),"Unclaimed shift-click on slot "+slot);
        screen.mouseReleased(mouse);
    }

    // A single-use loopback relay. Schedule each read independently so a burst sees latency once.
    static int delay(int port){
        ServerSocket listener;
        try{listener=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"));}
        catch(IOException e){throw new UncheckedIOException(e);}
        Thread.startVirtualThread(()->{
            try(listener;var app=listener.accept();var server=new Socket("127.0.0.1",port)){
                app.setTcpNoDelay(true);server.setTcpNoDelay(true);
                Thread.startVirtualThread(()->pipe(app,server));
                pipe(server,app);
            }catch(IOException ignored){}
        });
        return listener.getLocalPort();
    }
    static void pipe(Socket from,Socket to){
        var worker=Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().factory());
        try{
            byte[] buf=new byte[32768];
            for(int n;(n=from.getInputStream().read(buf))!=-1;){
                byte[] bytes=java.util.Arrays.copyOf(buf,n);
                worker.schedule(()->{try{to.getOutputStream().write(bytes);}catch(IOException ignored){}},110,TimeUnit.MILLISECONDS);
            }
        }catch(IOException ignored){}finally{worker.shutdown();}
    }
    static Item stock(boolean peer){return peer?Items.TORCH:Items.COBBLESTONE;}
    static Item supply(boolean peer){return peer?Items.COBBLESTONE:Items.TORCH;}
    static long initial(boolean peer){return peer?2000000:1500000;}
    static int batches(boolean peer){return peer?6:4;}
    static void prepare(ServerPlayer p,boolean peer){
        p.getInventory().clearContent();Assaying.setBalance(p,initial(peer));
        for(var item:new Item[]{Items.TORCH,Items.COBBLESTONE,Items.STONE,Items.GLASS})AlchemyPatterns.learn(p,new ItemStack(item));
        for(int i=0;i<batches(peer);i++)p.getInventory().setItem(i,new ItemStack(supply(peer),64));
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new AlchemyPatternMenu(id,inv),Component.literal("Transmutation Tablet")));
    }
    static int find(AlchemyPatternMenu m,Item item,boolean ghost){
        for(var s:m.slots)if(s.index>=2 && (s.index>=AlchemyPatternMenu.GHOST_START)==ghost && s.getItem().is(item))return s.index;
        return -1;
    }
    static void search(net.minecraft.client.Minecraft mc,String text){
        var screen=(AlchemyPatternScreen)mc.gui.screen();
        var box=(EditBox)screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();
        box.setValue(text);screen.setFocused(null);
    }
    static void act(ClientGameTestContext c,boolean peer){
        c.waitForScreen(AlchemyPatternScreen.class);c.runOnClient(mc->{mc.options.guiScale().set(2);mc.resizeGui();});c.waitTicks(25);
        c.clickScreenButton("screen.jugcraft.pattern.quick_off");
        String term=peer?"torch":"cobblestone";
        c.runOnClient(mc->search(mc,term));
        c.waitTicks(25);
        for(int i=0;i<batches(peer);){
            // Two withdrawals and two distinct dissolves in one tick, then filter changes.
            // Close during the last request, before the acknowledgement can arrive.
            final int count=i==0?2:1, end=i+count;
            c.runOnClient(mc->{
                var m=(AlchemyPatternMenu)mc.player.containerMenu;
                int target=find(m,stock(peer),true);
                int[] sources=m.slots.stream().filter(slot->slot.index>=2 && slot.index<AlchemyPatternMenu.GHOST_START
                        &&slot.getItem().is(supply(peer))).mapToInt(slot->slot.index).limit(count).toArray();
                check(target>=0&&sources.length==count,"Missing expected slot on round "+end);
                for(int src:sources){
                    clickSlot(mc,target,InputConstants.MOD_SHIFT);
                    clickSlot(mc,src,InputConstants.MOD_SHIFT);
                }
                search(mc,end%2==0?term.substring(0,4):term);
                if(end==batches(peer))mc.player.closeContainer();
            });
            if(end<batches(peer)){
                c.waitFor(mc->mc.player.getInventory().countItem(stock(peer))==64*end
                        &&mc.player.getInventory().countItem(supply(peer))==64*(batches(peer)-end),300);
                c.waitTicks(12);
            }
            i=end;
        }
        c.waitFor(mc->mc.player.containerMenu==mc.player.inventoryMenu&&mc.player.getInventory().countItem(stock(peer))==64*batches(peer)
                &&mc.player.getInventory().countItem(supply(peer))==0,300);
    }
    static long expected(boolean peer){
        int n=batches(peer);
        long cost=Assay.form(AlchemicalWorkshopBlockEntity.material(new ItemStack(stock(peer))),64);
        long gain=Assay.dissolve(AlchemicalWorkshopBlockEntity.material(new ItemStack(supply(peer))),64);
        return initial(peer)+n*(gain-cost);
    }
    static void reopened(ClientGameTestContext c,boolean peer){
        c.waitForScreen(AlchemyPatternScreen.class);
        c.waitFor(mc->mc.player.containerMenu instanceof AlchemyPatternMenu m&&m.balance()==expected(peer),300);
        c.runOnClient(mc->mc.player.closeContainer());
    }
    static void verify(ServerPlayer p,boolean peer){
        int n=batches(peer);
        long expected=expected(peer);
        check(p.containerMenu==p.inventoryMenu,"Delayed close did not arrive");
        check(p.getInventory().countItem(stock(peer))==64*n&&p.getInventory().countItem(supply(peer))==0,"Wrong item totals");
        check(Assaying.balance(p)==expected,"Wrong essence total "+Assaying.balance(p)+" expected "+expected);
        mark(peer?"peer-total":"lead-total",expected+" grains, "+(64*n)+" items");
    }
    @Override public void runTest(ClientGameTestContext c){
        if(Boolean.getBoolean("pair.peer")){
            try{
                join(c,TabletPairReview::delay);waitFor(c,"start");act(c,true);
                mark("acted","yes");reopened(c,true);mark("reopened","yes");waitFor(c,"done");leave(c);return;
            }catch(Exception e){throw new RuntimeException(e);}
        }
        try(var w=server(c);var conn=w.connect()){
            conn.waitForChunksRender();
            invite(c,w);
            w.runCommand("difficulty peaceful");
            w.runCommand("gamemode survival @a");
            w.runOnServer(s->{for(var p:s.getPlayerList().getPlayers())prepare(p,p.getScoreboardName().equals("EchoPeer"));});
            mark("start","yes");act(c,false);waitFor(c,"acted");c.waitTicks(20);
            w.runOnServer(s->{
                check(s.getPlayerList().getPlayerCount()==2,"Missing peer");
                for(var p:s.getPlayerList().getPlayers()){
                    verify(p,p.getScoreboardName().equals("EchoPeer"));
                    p.openMenu(new SimpleMenuProvider((id,inv,who)->new AlchemyPatternMenu(id,inv),Component.literal("Transmutation Tablet")));
                }
            });
            reopened(c,false);waitFor(c,"reopened");
            mark("done","yes");waitFor(c,"left");
        }
    }
}
