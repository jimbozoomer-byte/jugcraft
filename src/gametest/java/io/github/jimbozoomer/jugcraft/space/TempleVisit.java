package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.RiverWork.*;

public final class TempleVisit {
    private static ServerPlayer player(MinecraftServer s,boolean peer){
        return s.getPlayerList().getPlayerByName(peer?"EchoPeer":"MusicLead");
    }
    private static BlockPos town(MinecraftServer s){
        return MarsPyramidGameTests.town(s.getLevel(Spaceflight.MARS),1,77);
    }
    private static void go(ServerPlayer p,BlockPos q,float pitch){
        go(p,q,180,pitch);
    }
    private static void go(ServerPlayer p,BlockPos q,float yaw,float pitch){
        p.teleportTo(p.level().getServer().getLevel(Spaceflight.MARS),q.getX()+.5,q.getY(),q.getZ()+.5,Set.of(),yaw,pitch,true);
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void inventory(ServerPlayer p,int rolls,int gifts,int sails){
        var bag=p.getInventory();
        check(bag.countItem(ROLL)==rolls && bag.countItem(TempleOrrery.GIFTS[1].asItem())==gifts
                && bag.countItem(BridgeSail.CLOTH.asItem())==sails,
                p.getScoreboardName()+" inventory "+bag.countItem(ROLL)+" rolls, "
                +bag.countItem(TempleOrrery.GIFTS[1].asItem())+" gifts, "+bag.countItem(BridgeSail.CLOTH.asItem())+" sails");
    }
    public static void start(MinecraftServer s,boolean resume){
        var c=town(s);
        var w=s.getLevel(Spaceflight.MARS);
        for(int x=-8;x<=16;x+=8)for(int z=-32;z<=8;z+=8)w.getChunkAt(c.offset(x,0,z));
        for(boolean peer:new boolean[]{false,true})go(player(s,peer),c.offset(peer?-3:3,1,0),10);
        check(PortHistory.plan(w,c).regional(),"Saved port must keep its new streets");
        check(w.getBlockState(c.offset(EchoRooms.STALL)).getValue(MENDED)==resume,"Saved market repair");
        if(resume){
            check(w.getBlockState(c.offset(2,1,2)).is(Blocks.EMERALD_BLOCK),"Preserve building edit");
            inventory(player(s,false),1,1,0);
            inventory(player(s,true),2,0,0);
        }
    }
    public static boolean peer(int i){return i==1 || i==3 || i==4;}
    public static long aim(MinecraftServer s,int i){
        var c=town(s);
        var p=player(s,peer(i));
        go(player(s,!peer(i)),c.offset(3,1,1),10);
        if(i<2 || i==3){
            var q=c.offset(EchoRooms.BALES.get(2));
            go(p,q.south(2).below(),7);
            return q.asLong();
        }
        MarsFirstFlightGameTests.hold(p,ROLL);
        var q=c.offset(EchoRooms.STALL);
        go(p,q.north(3).below(2),0,-16);
        return q.asLong();
    }
    public static void inspect(MinecraftServer s,int step){
        var p=player(s,peer(step));
        var c=town(s);
        System.out.println("[temple pair] "+step+" "+p.getScoreboardName()+" at "+p.position()+" holding "+p.getMainHandItem()
            +" account "+GuildLedger.of(p.level()).flags(account(p,c)));
        switch(step){
            case 0,1,3 -> inventory(p,2,0,0);
            case 2,4 -> inventory(p,1,1,0);
            case 5 -> inventory(p,0,1,6);
            default -> throw new AssertionError(step);
        }
    }
    public static void finish(MinecraftServer s,boolean resume){
        var c=town(s);
        var w=s.getLevel(Spaceflight.MARS);
        check(w.getBlockState(c.offset(EchoRooms.STALL)).getValue(MENDED),"Visible patch");
        check(!w.getBlockState(TideArchive.seal(c)).getValue(TideArchive.ANSWERED),"Independent of the old archive");
        if(!resume)w.setBlockAndUpdate(c.offset(2,1,2),Blocks.EMERALD_BLOCK.defaultBlockState());
        go(player(s,false),c.offset(-7,1,-5),0,-8);
        go(player(s,true),c.offset(-5,1,-5),0,-8);
        System.out.println("[temple pair] Shared repair, individual salvage and wages verified. Reopened "+resume);
    }
}
