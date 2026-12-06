package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntitySpawnReason;

/** Compare the imported infant geometry and the new UV paintings at eye level. */
public final class NurseryClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("tp @p 8 249 8");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill 0 247 0 16 247 16 minecraft:spruce_planks");
            server.runCommand("fill 0 248 4 16 252 4 minecraft:white_terracotta");
            int old=c.computeOnClient(mc -> mc.options.fov().get());
            c.runOnClient(mc -> mc.options.fov().set(32));
            c.getInput().pressKey(o -> o.keyToggleGui);
            try {
                for (String id:List.of("wildlife_bird","wildlife_black_bear","wildlife_capybara")) {
                    boolean birds=id.equals("wildlife_bird");
                    var variants=Menagerie.SPECIES.get(id).variants();
                    var keys=new ArrayList<Integer>();
                    for(int i=0;i<variants.size();i++) if (birds || !variants.get(i).name().endsWith("_baby")) keys.add(i);
                    for(int start=0;start<keys.size();start+=4) {
                        var group=List.copyOf(keys.subList(start,Math.min(keys.size(),start+4)));
                        double spacing=birds?.56:1.35;
                        double distance=spacing*4.0;
                        server.runCommand(String.format(Locale.ROOT,"tp @p 8.0 %.3f %.3f 180 12",246.38+distance*.21+(birds?.12:.35),7+distance));
                        server.runOnServer(s -> {
                            var p=s.getPlayerList().getPlayers().getFirst();
                            for(var oldAnimal:p.level().getEntitiesOfClass(MenagerieAnimal.class,p.getBoundingBox().inflate(30))) oldAnimal.discard();
                            for(int i=0;i<group.size();i++) {
                                var animal=Menagerie.TYPES.get(id).create(p.level(),EntitySpawnReason.COMMAND);
                                float yaw=(i%2==0?-23:23);
                                animal.snapTo(8+(i-(group.size()-1)*.5)*spacing,248,7,yaw,0);
                                animal.setYHeadRot(yaw);
                                animal.setYBodyRot(yaw);
                                animal.variant(group.get(i));
                                animal.setBaby(true);
                                animal.setNoAi(true);
                                animal.setNoGravity(true);
                                animal.setPermanentlyInvulnerable(true);
                                p.level().addFreshEntity(animal);
                            }
                        });
                        world.getConnection().waitForChunksRender();
                        c.waitTicks(18);
                        c.runOnClient(mc -> {
                            int seen=0;
                            for(var e:mc.level.entitiesForRendering()) if(e instanceof MenagerieAnimal a && a.isBaby()) seen++;
                            if(seen!=group.size()) throw new AssertionError("Missing young "+id+" in gallery");
                        });
                        c.takeScreenshot("nursery_"+id+"_"+start);
                    }
                }
            } finally {
                c.runOnClient(mc -> mc.options.fov().set(old));
                c.getInput().pressKey(o -> o.keyToggleGui);
            }
        }
    }
}
