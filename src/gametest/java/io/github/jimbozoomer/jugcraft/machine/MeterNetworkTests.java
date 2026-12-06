package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.netty.buffer.Unpooled;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Count delivered updates on a real connection, passing every packet to the actual panel.
 * No instrumentation in the shipped mod. Payload sizes exclude framing and compression. */
public final class MeterNetworkTests implements FabricClientGameTest {
    public static final BlockPos PUMP=new BlockPos(47,96,36);

    public static final class Packets {
        public int count,full,bytes,initial,changes;
        @SuppressWarnings("unchecked")
        public void listen(){
            var id=LineMeter.Update.ID;
            var previous=(ClientPlayNetworking.PlayPayloadHandler<LineMeter.Update>)ClientPlayNetworking.unregisterReceiver(id.id());
            if(previous==null)throw new AssertionError("Missing meter receiver");
            if(!ClientPlayNetworking.registerReceiver(id,(update,ctx)->{
                var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),ctx.player().registryAccess());
                try {
                    LineMeter.Update.CODEC.encode(buf,update);
                    bytes+=buf.readableBytes();
                    if(update.pos()!=null){full++;initial+=buf.readableBytes();}
                    if(update.station() instanceof LineStation.Changed)changes++;
                    count++;
                }finally{buf.release();}
                previous.receive(update,ctx);
            }))throw new AssertionError("Could not wrap the receiver");
        }
        public String report(){return "frames="+count+" full="+full+" bodyBytes="+bytes+" openingBytes="+initial+" tankChanges="+changes;}
    }

    public static void install(MinecraftServer s){
        var l=s.overworld();
        var p=PUMP;
        for(int x=-3;x<=3;x++)for(int z=-3;z<=4;z++)l.setBlockAndUpdate(p.offset(x,-1,z),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(p.below(2),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(p.below(),Blocks.WATER.defaultBlockState());
        l.setBlockAndUpdate(p,JugcraftFluids.ELECTRIC_PUMP.defaultBlockState());
        for(int y=0;y<8;y++)l.setBlockAndUpdate(p.east().above(y),JugcraftFluids.GLASS_TANK.defaultBlockState());
        l.setBlockAndUpdate(p.west(),JugcraftMachines.MACHINES.get(MachineKind.BATTERY_BOX)
                .defaultBlockState().setValue(MachineBlock.FACING,Direction.EAST));
        var battery=(MachineBlockEntity)l.getBlockEntity(p.west());
        ((SimpleEnergyStorage)battery.energyFor(null)).setAmount(300000);
        int i=0;
        for(var v:s.getPlayerList().getPlayers()){
            v.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            v.teleportTo(l,p.getX()+.25+i++,p.getY(),p.getZ()+2.5,Set.of(),180,25,true);
        }
    }
    public static void open(ServerPlayer player,BlockPos target){
        var hit=new BlockHitResult(Vec3.atCenterOf(target).add(0,0,.5),Direction.SOUTH,target,false);
        if(!LineMeter.useStation(player,hit) || !(player.containerMenu instanceof LineMeter))
            throw new AssertionError("Could not open the installed station");
    }
    public static int watchers(MinecraftServer s,BlockPos p){return LineDispatch.observers(s.overworld(),p);}

    public static void measured(ClientGameTestContext c,Packets packets,int count,String name){
        c.waitFor(mc->packets.count>=count && mc.player.containerMenu instanceof LineMeter meter &&
                meter.latest()!=null && !meter.latest().gauges().isEmpty(),500);
        c.runOnClient(mc->{
            mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);
            System.out.println("METER_NETWORK "+name+" "+packets.report());
        });
        c.waitTicks(4);
        c.takeScreenshot("meter_"+name);
    }
    public static void close(ClientGameTestContext c,Packets packets){
        c.runOnClient(mc->mc.player.closeContainer());
        c.waitFor(mc->!(mc.player.containerMenu instanceof LineMeter));
        c.waitTicks(15);
        int settled=c.computeOnClient(mc->packets.count);
        c.waitTicks(35);
        if(c.computeOnClient(mc->packets.count)!=settled)throw new AssertionError("Packets after closing panel");
    }

    // The disposable dedicated world is flat. Request just one distant chunk, then
    // install the source without neighbor notifications that could load its receiver.
    private static void checkUnloaded(ServerPlayer player) {
        var level=player.level();
        var source=new BlockPos(16015,96,16008);
        var chunk=level.getChunkAt(source);
        var outside=source.east();
        if(level.hasChunkAt(outside))throw new AssertionError("Unloaded branch fixture already loaded");
        var old=chunk.getBlockState(source);
        try {
            chunk.setBlockState(source,JugcraftFluids.ELECTRIC_PUMP.defaultBlockState(),0);
            if(level.hasChunkAt(outside))throw new AssertionError("Fixture crossed the boundary");
            var result=PipeWalk.read(player,source,Direction.EAST,1);
            if(!result.partial() || level.hasChunkAt(outside))throw new AssertionError("Survey crossed the boundary");
            System.out.println("METER_NETWORK unloaded branch stayed unloaded");
        } finally {chunk.setBlockState(source,old,0);}
    }

    @Override public void runTest(ClientGameTestContext c){
        Properties settings=new Properties();
        settings.setProperty("server-ip","127.0.0.1");
        settings.setProperty("view-distance","4");
        settings.setProperty("simulation-distance","4");
        try(var server=c.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).createServer(settings);var conn=server.connect()){
            conn.waitForChunksRender();
            var packets=new Packets();
            c.runOnClient(mc->packets.listen());
            server.runOnServer(MeterNetworkTests::install);
            c.waitTicks(12);
            for(var p:new BlockPos[]{PUMP,PUMP.east()}){
                int target=c.computeOnClient(mc->packets.count)+5;
                server.runOnServer(s->open(s.getPlayerList().getPlayers().getFirst(),p));
                measured(c,packets,target,p.equals(PUMP)?"pump":"tank");
                server.waitFor(s->watchers(s,p)==1,80);
                close(c,packets);
                server.waitFor(s->watchers(s,p)==0,80);
            }
            if(c.computeOnClient(mc->packets.changes)==0)throw new AssertionError("Expected a partial tank row");
            server.runOnServer(s->checkUnloaded(s.getPlayerList().getPlayers().getFirst()));
            c.runOnClient(mc->{if(packets.full!=2)throw new AssertionError(packets.report());});
        }
    }
}
