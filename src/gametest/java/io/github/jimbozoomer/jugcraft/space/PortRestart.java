package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.MirrorBasin.*;
import static io.github.jimbozoomer.jugcraft.space.PortKeepsakes.*;
import static io.github.jimbozoomer.jugcraft.space.StudioTram.*;

/** Leave a car in transit, a recently wound clock and a beetle on the
 * outbound leg. Verify all three on the next launch of the copied world. */
final class PortRestart {
    private static void bed(ServerLevel w,BlockPos q){
        for(int x=-5;x<=5;x++){
            w.setBlockAndUpdate(q.offset(x,-1,0),Mars.CHALK.defaultBlockState());
            w.setBlockAndUpdate(q.offset(x,0,1),Mars.LAMP.defaultBlockState());
        }
        w.setBlockAndUpdate(q.below(),CHANNEL.defaultBlockState());
        w.setBlockAndUpdate(q.east(5),REED.defaultBlockState().setValue(AGE,3));
        w.setBlockAndUpdate(q.west(5),CACTUS.defaultBlockState().setValue(AGE,3));
        w.setBlockAndUpdate(q,BASIN.defaultBlockState().setValue(STAGE,CHARGED));
        w.setBlockAndUpdate(q.east(2),CLOCK.defaultBlockState());
    }
    static void run(ClientGameTestContext ctx,TestDedicatedServerContext server,BlockPos c,boolean resume){
        var q=c.offset(0,26,-6);
        server.runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            var w=s.getLevel(Spaceflight.MARS);
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(w,c.getX()+.5,c.getY()-8,c.getZ()-6.5,java.util.Set.of(),-90,3,true);
            if(!resume)bed(w,q);
        });
        ctx.waitTicks(70);
        if(!resume){
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                p.setGameMode(GameType.CREATIVE);
                call(p,bell(c,WEST));
                call(p,bell(c,EAST));
                p.setShiftKeyDown(true);
                MarsGameTests.touch(p,q.east(2));
                p.setShiftKeyDown(false);
                MirrorBasin.tide(w,q.below());
                p.setGameMode(GameType.SPECTATOR);
            });
            ctx.waitTicks(50);
            server.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                var car=w.getEntity(StudioTram.id(c));
                check(car!=null && car.getX()>c.getX()+WEST+1 && car.getX()<c.getX()+EAST,"Moving tram before restart");
                check(stage(w,q,AWAY) && w.getEntity(MirrorBeetle.id(q))!=null,"Beetle away before restart");
                check(((Movement)w.getBlockEntity(q.east(2))).start>=0,"Wound clock");
                System.out.println("[seam] closing with tram, timer and pollination active");
            });
            return;
        }
        ctx.waitTicks(530);
        server.runOnServer(s->{
            var w=s.getLevel(Spaceflight.MARS);
            var car=w.getEntity(StudioTram.id(c));
            check(car!=null && Math.abs(car.getX()-c.getX()-EAST-.5)<.01,"Car finished the crossing");
            check(w.getEntitiesOfClass(StudioTram.class,new AABB(c).inflate(44)).size()==1,"Single car");
            check(stage(w,q,RIPE) && w.getEntity(MirrorBeetle.id(q))==null,"One batch after interrupted flight");
            check(w.getBlockState(q.east(2)).getValue(HAND)>0,"Progress survived restart");
            System.out.println("[seam] crossing completed, one harvest, timer advanced");
        });
    }
}
