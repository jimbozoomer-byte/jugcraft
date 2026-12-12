package io.github.jimbozoomer.jugcraft.test;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import java.util.function.IntUnaryOperator;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Opt-in loopback fixtures. Never register them in the ordinary single-client suite. */
abstract class PairedClients {
    private static final Path ROOT=Path.of(System.getProperty("pair.review"));

    static void mark(String key,String value){
        try{
            Path next=ROOT.resolve(key+".tmp");
            Files.writeString(next,value,StandardOpenOption.CREATE_NEW);
            Files.move(next,ROOT.resolve(key),StandardCopyOption.ATOMIC_MOVE);
        }catch(IOException e){throw new IllegalStateException("Cannot publish "+key,e);}
    }

    static void waitFor(ClientGameTestContext c,String key){
        c.waitFor(mc->Files.exists(ROOT.resolve(key)),4200);
    }

    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}

    static Properties loopback(){
        check(!Files.exists(ROOT.resolve("port")),"Give the pair a fresh shared directory");
        Properties props=new Properties();
        props.setProperty("server-ip","127.0.0.1");
        props.setProperty("online-mode","false");
        props.setProperty("max-players","2");
        props.setProperty("view-distance","4");
        props.setProperty("simulation-distance","4");
        return props;
    }

    static TestDedicatedServerContext server(ClientGameTestContext c){
        var props=loopback();
        return c.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).createServer(props);
    }

    static void invite(ClientGameTestContext c,TestDedicatedServerContext w){
        w.runOnServer(s->s.getPlayerList().getWhiteList().add(new UserWhiteListEntry(NameAndId.createOffline("EchoPeer"))));
        InProcessServerConfigs.beforeAdditionalClient(w);
        mark("port",""+w.computeOnServer(MinecraftServer::getPort));
        waitFor(c,"connected");
    }

    static void join(ClientGameTestContext c)throws IOException{join(c,IntUnaryOperator.identity());}

    static void join(ClientGameTestContext c,IntUnaryOperator relay)throws IOException{
        waitFor(c,"port");
        String address="127.0.0.1:"+relay.applyAsInt(Integer.parseInt(Files.readString(ROOT.resolve("port"))));
        c.runOnClient(mc->ConnectScreen.startConnecting(new TitleScreen(),mc,ServerAddress.parseString(address),
                new ServerData("Local test",address,ServerData.Type.OTHER),false,null));
        c.waitFor(mc->mc.level!=null && mc.player!=null,2400);
        c.waitTicks(40);
        mark("connected","yes");
    }

    static void leave(ClientGameTestContext c){
        c.runOnClient(mc->{mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());});
        c.waitFor(mc->mc.level==null,600);
        mark("left","yes");
    }
}
