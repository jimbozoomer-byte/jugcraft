package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.HorsemanSightings;
import io.github.jimbozoomer.jugcraft.agriculture.SantaFlight;
import io.github.jimbozoomer.jugcraft.agriculture.SantaSightings;
import java.time.LocalDate;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SantaFlightGameTests {
    @GameTest
    public void christmasAndTheFlightPath(GameTestHelper h) {
        var id = new UUID(12,25);
        var eve = LocalDate.of(2026,12,24);
        h.assertTrue(SantaSightings.due(-1,eve,id),"First winter visit");
        h.assertTrue(!SantaSightings.due(eve.toEpochDay(),eve,id),"No second visit today");
        h.assertTrue(SantaSightings.due(eve.toEpochDay(),eve.plusDays(1),id),"Christmas bonus");
        h.assertTrue(!SantaSightings.due(eve.plusDays(1).toEpochDay(),eve.plusDays(2),id),"Normal cooldown resumes");
        h.assertTrue(SantaSightings.night(13000) && !SantaSightings.night(23000),"Dusk to dawn");
        h.assertTrue(SantaFlight.DURATION==18*20,"Eighteen seconds");
        for (int yaw=0; yaw<360; yaw+=45) {
            var forward = SantaFlight.offset(yaw,SantaFlight.PASS);
            var start = SantaFlight.offset(yaw,0);
            h.assertTrue(start.normalize().dot(forward.normalize())>.85,"Arrives in front");
            h.assertTrue(SantaFlight.offset(yaw,360).length()>110,"Recedes into the distance");
            for (int t=0;t<=360;t++) {
                h.assertTrue(SantaFlight.offset(yaw,t).length()>=forward.length()-.001,"Greeting at closest pass");
            }
        }
        h.succeed();
    }

    private static ServerPlayer visitor(GameTestHelper h, Vec3 pos) {
        ServerPlayer p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.CREATIVE);
        p.snapTo(pos.x,pos.y,pos.z,0,0);
        return p;
    }

    @GameTest(structure="jugcraft-test:crowfield_plain",padding=8,skyAccess=true,maxTicks=620)
    public void neighboursShareOneVisitAndOnlyWitnessesAreCredited(GameTestHelper h) {
        var level=h.getLevel();
        Vec3 street=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(15,1,23)));
        var forced=new ArrayList<ChunkPos>();
        var center=ChunkPos.containing(BlockPos.containing(street));
        for (int x=center.x()-1;x<=center.x()+3;x++) for (int z=center.z()-1;z<=center.z()+4;z++) {
            if (level.setChunkForced(x,z,true)) forced.add(new ChunkPos(x,z));
        }
        awaitStreet(h,street,forced,0);
    }

    private void awaitStreet(GameTestHelper h, Vec3 street, ArrayList<ChunkPos> forced, int elapsed) {
        if (elapsed<180 && forced.stream().anyMatch(c->!h.getLevel().isPositionEntityTicking(new BlockPos(c.x()<<4,4,c.z()<<4)))) {
            h.runAfterDelay(5,()->awaitStreet(h,street,forced,elapsed+5));
            return;
        }
        checkNeighbours(h,street,forced);
    }

    private void checkNeighbours(GameTestHelper h, Vec3 street, ArrayList<ChunkPos> forced) {
        var level=h.getLevel();
        var a=visitor(h,street);
        var b=visitor(h,street.add(2,0,0));
        var far=visitor(h,street.add(51,0,-21));
        var behindWall=visitor(h,street.add(6,0,0));
        for (var p:level.players()) {
            if (p==a || p==b || p==far || p==behindWall)
                level.setBlockAndUpdate(p.blockPosition().below(),Blocks.STONE.defaultBlockState());
        }
        for (int y=0;y<=4;y++) level.setBlockAndUpdate(behindWall.blockPosition().south().above(y),Blocks.STONE.defaultBlockState());
        h.assertTrue(SantaSightings.send(level,a),"The outdoor player can start a pass");
        h.assertFalse(SantaSightings.send(level,b),"A neighbour shares it");
        var flights=level.getEntitiesOfClass(SantaFlight.class,new AABB(street,street).inflate(40));
        h.assertTrue(flights.size()==1 && !flights.getFirst().isPickable(),"One harmless marker");
        h.assertTrue(SantaSightings.seen(a)==-1,"No early credit");
        h.runAfterDelay(165,()->{
            h.assertTrue(SantaSightings.seen(a)>0 && SantaSightings.seen(a)==SantaSightings.seen(b),"Both witnesses credited");
            h.assertTrue(SantaSightings.seen(far)==-1,"Distant player still due");
            h.assertTrue(SantaSightings.seen(behindWall)==-1,"Obstructed player still due");
            h.assertTrue(HorsemanSightings.seen(a)==-1,"Independent Halloween history");
        });
        h.runAfterDelay(365,()->{
            h.assertTrue(flights.getFirst().isRemoved(),"No lingering sleigh");
            for (var c:forced) level.setChunkForced(c.x(),c.z(),false);
            h.succeed();
        });
    }
}
