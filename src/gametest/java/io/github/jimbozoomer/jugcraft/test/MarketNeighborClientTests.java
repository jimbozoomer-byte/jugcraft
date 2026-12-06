package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.town.JugcraftTown;
import io.github.jimbozoomer.jugcraft.town.MarketNeighbors;
import io.github.jimbozoomer.jugcraft.town.TownData;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;

/** Render all the market neighbors on their actual working rigs, including repeated guard skins. */
public final class MarketNeighborClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        var fov=c.computeOnClient(mc->mc.options.fov().get());
        boolean hidden=c.computeOnClient(mc->mc.gui.hud.isHidden());
        try (var world=c.worldBuilder().create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("gamerule minecraft:spawn_mobs false");
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("tp @p 0.5 247.02 5.7 180 6");
            world.getConnection().waitForChunksRender();
            host.runCommand("fill -16 245 -9 16 246 12 smooth_sandstone");
            host.runCommand("fill -16 247 -2 16 254 -2 white_terracotta");
            c.runOnClient(mc->{
                mc.options.fov().set(35);
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            var people=new ArrayList<>(MarketNeighbors.ALL.values());
            if (people.size()!=39) throw new AssertionError("Expected all 39 named market residents");
            for (int i=0;i<people.size();i+=4) {
                var row=people.subList(i,Math.min(i+4,people.size()));
                int[] ids=host.computeOnServer(s->{
                    var w=s.overworld();
                    var p=s.getPlayerList().getPlayers().getFirst();
                    for (var old:w.getEntitiesOfClass(Townsfolk.class,p.getBoundingBox().inflate(14))) old.discard();
                    int[] result=new int[row.size()];
                    for (int j=0;j<row.size();j++) {
                        var person=row.get(j);
                        var spot=TownData.get().spots.get(person.slot());
                        if (!spot.name().equals(person.name()) || !spot.skin().equals(person.skin()))
                            throw new AssertionError("Changed original resident "+person);
                        var actor=JugcraftTown.TOWNSFOLK.create(w,EntitySpawnReason.EVENT);
                        double x=.5+(j-(row.size()-1)/2.0)*1.36;
                        actor.snapTo(x,247,.5,0,0);
                        actor.setUp(spot,BlockPos.containing(x,247,.5));
                        actor.setNoAi(true);
                        actor.setCustomNameVisible(false);
                        actor.setCustomName(null);
                        actor.setYHeadRot(0);
                        actor.setYBodyRot(0);
                        w.addFreshEntity(actor);
                        result[j]=actor.getId();
                    }
                    return result;
                });
                c.waitFor(mc->{
                    for (int j=0;j<ids.length;j++) {
                        if (!(mc.level.getEntity(ids[j]) instanceof Townsfolk t)
                                || !row.get(j).equals(MarketNeighbors.of(t))) return false;
                    }
                    return true;
                });
                c.waitTicks(12);
                WinterPreview.capture(c,"neighbors_"+i);
            }
        } finally {
            c.runOnClient(mc->{
                mc.options.fov().set(fov);
                if (mc.gui.hud.isHidden()!=hidden) mc.gui.hud.toggle();
            });
        }
    }
}
