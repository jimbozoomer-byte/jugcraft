package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import io.github.jimbozoomer.jugcraft.krampus.WinterCourt;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

/** Observe genuine biome spawns and generated camp supplies with no commands that create mobs. */
public final class HollowPatrolClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(s->{
            s.setSeed("42");
            s.setGenerateStructures(true);
        }).create()) {
            var h=world.getServer();
            h.runCommand("gamemode creative @p");
            h.runCommand("execute in jugcraft:krampus_hollow run tp @a 900 100 920");
            h.runCommand("gamerule minecraft:spawn_mobs true");
            h.runCommand("gamerule minecraft:spawn_monsters true");
            h.runCommand("difficulty normal");
            // Fabric starts the fixture with mob spawning off. Refresh the chunk cache after
            // changing the test world's rules, just as a normal server does when loading them.
            h.runOnServer(s->s.updateMobSpawningFlags());
            c.waitTicks(65);
            h.runOnServer(s->{
                var w=s.getLevel(Krampus.HOLLOW);
                // Trees can occupy a candidate before the tent is tried. Look across the
                // clearing for a supplied barrel instead of pinning the test to one block.
                BarrelBlockEntity camp=null;
                search: for (int x=49;x<=66;x++) for (int z=49;z<=66;z++)
                    for (var entity:w.getChunk(x,z).getBlockEntities().values())
                        if (entity instanceof BarrelBlockEntity barrel)
                            for (int i=0;i<barrel.getContainerSize();i++)
                                if (barrel.getItem(i).is(Krampus.item("wayfinder"))) {
                                    camp=barrel;
                                    break search;
                                }
                if (camp==null) throw new AssertionError("No supplied camp at the seed 42 clearing");
                boolean marks=false,ribbon=false,compass=false;
                for (int i=0;i<camp.getContainerSize();i++) {
                    var item=camp.getItem(i);
                    marks|=item.is(Krampus.item("black_mark"));
                    ribbon|=item.is(Krampus.item("stolen_ribbon"));
                    compass|=item.is(Krampus.item("wayfinder"));
                }
                if (!marks || !ribbon || !compass) throw new AssertionError("Missing camp supplies");
            });
            for (int i=0;i<10;i++) {
                c.waitTicks(24);
                boolean observed=h.computeOnServer(s->{
                    var w=s.getLevel(Krampus.HOLLOW);
                    var p=s.getPlayerList().getPlayers().getFirst();
                    var elves=w.getEntitiesOfClass(WinterCourt.class,p.getBoundingBox().inflate(128),e->e.isAlive());
                    long leaders=elves.stream().filter(WinterCourt::isCaptain).count();
                    io.github.jimbozoomer.jugcraft.Jugcraft.LOGGER.info("Hollow clearing has {} elves including {} captains",elves.size(),leaders);
                    for (var captain:elves) {
                        if (!captain.isCaptain() || captain.tickCount<2) continue;
                        var newcomer=Krampus.ELF.create(w,EntitySpawnReason.NATURAL);
                        newcomer.snapTo(captain.position(),0,0);
                        if (newcomer.checkSpawnRules(w,EntitySpawnReason.NATURAL))
                            throw new AssertionError("A second pack can spawn on top of this one");
                        if (elves.stream().anyMatch(e->!e.isCaptain() && e.distanceToSqr(captain)<14*14)) return true;
                    }
                    return false;
                });
                if (observed) return;
            }
            throw new AssertionError("No natural captain with companions");
        }
    }
}
