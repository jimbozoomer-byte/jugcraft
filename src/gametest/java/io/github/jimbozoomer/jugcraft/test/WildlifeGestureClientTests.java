package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntitySpawnReason;

/** Exercise the real renderer, with two instances sharing the baked model. */
public final class WildlifeGestureClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("tp @p 8 249 8");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill 0 247 0 16 247 16 minecraft:spruce_planks");
            server.runCommand("fill 0 248 3 16 254 3 minecraft:white_terracotta");
            server.runCommand("fill 0 252 6 16 252 9 minecraft:light");
            int old=c.computeOnClient(mc -> mc.options.fov().get());
            c.runOnClient(mc -> mc.options.fov().set(32));
            c.getInput().pressKey(o -> o.keyToggleGui);
            try {
                for (String row:new String[]{"bear 3 taste","black_bear 3 taste","bear 3 sleep","black_bear 3 sleep",
                        "lion 3 sleep","tiger 3 sleep","capybara 2 sleep","rat 1.25 sleep","hippo 4 sleep",
                        "snake 1.5 sleep","hedgehog .92 hide","snail .9 hide","tortoise 1.8 hide",
                        "crab 1.3 hide","giant_isopod 1.45 hide","clam 1.08 hide"}) {
                    var fields=row.split(" ");
                    String id=fields[0],mode=fields[2];
                    double spacing=Double.parseDouble(fields[1]);
                    double distance=spacing*(spacing>=2?2.05:2.65);
                    boolean night=mode.equals("sleep");
                    server.runCommand("time set "+(night?"midnight":"noon"));
                    server.runCommand(String.format(Locale.ROOT,"tp @p 8 %.3f %.3f 180 17",246.38+distance*.31+spacing*.31,7+distance));
                    server.runOnServer(s -> {
                        var p=s.getPlayerList().getPlayers().getFirst();
                        for(var oldAnimal:p.level().getEntitiesOfClass(MenagerieAnimal.class,p.getBoundingBox().inflate(32))) oldAnimal.discard();
                        for(int i=0;i<2;i++) {
                            var animal=Menagerie.TYPES.get("wildlife_"+id).create(p.level(),EntitySpawnReason.COMMAND);
                            float yaw=i==0?-32:32;
                            if (id.equals("rat")) yaw+=110; // Face the curled side of the sleeping pose.
                            animal.snapTo(8+(i-.5)*spacing,248,7,yaw,0);
                            animal.setYHeadRot(yaw);
                            animal.setYBodyRot(yaw);
                            animal.setNoAi(true);
                            animal.setPermanentlyInvulnerable(true);
                            if (night && i==1 && !id.equals("snake") && !id.equals("hippo")) animal.setBaby(true);
                            if (id.equals("snake")) animal.variant(i);
                            p.level().addFreshEntity(animal);
                        }
                    });
                    world.getConnection().waitForChunksRender();
                    c.waitTicks(night?152:15);
                    if (mode.equals("taste")) server.runOnServer(s -> {
                        var p=s.getPlayerList().getPlayers().getFirst();
                        for(var a:p.level().getEntitiesOfClass(MenagerieAnimal.class,p.getBoundingBox().inflate(32)))
                            a.recoveredAction(a.getX()<8?"taste_honey":"taste_berries");
                    });
                    if (mode.equals("hide")) c.runOnClient(mc -> {
                        for(var e:mc.level.entitiesForRendering()) if(e instanceof MenagerieAnimal a && a.getX()<8) a.hurtTime=10;
                    });
                    c.waitTicks(26);
                    c.runOnClient(mc -> {
                        int seen=0;
                        for(var e:mc.level.entitiesForRendering()) if(e instanceof MenagerieAnimal a) {
                            seen++;
                            if (night && a.gestures().rest(0)<.99f) throw new AssertionError("Did not settle "+id+" age "+a.tickCount+" ground "+a.onGround()+" dark "+a.level().isDarkOutside()+" action "+a.recoveredActionTime(0)+" velocity "+a.getDeltaMovement()+" feet "+a.getY()+" aggression "+a.isAggressive()+" walk "+a.walkAnimation.speed()+" sit "+a.sitting()+" rest "+a.gestures().rest(0));
                            if (mode.equals("taste") && a.recoveredActionTime(0)<0) throw new AssertionError("Taste was lost");
                            if (mode.equals("hide") && (a.gestures().startled(0)>=0)!=(a.getX()<8))
                                throw new AssertionError("Startle leaked between "+id);
                        }
                        if(seen!=2) throw new AssertionError("Missing "+id);
                    });
                    c.takeScreenshot("gesture_"+id+"_"+mode);
                    if (night) {
                        server.runCommand("time set noon");
                        c.waitTicks(14);
                        c.runOnClient(mc -> {
                            for(var e:mc.level.entitiesForRendering()) if(e instanceof MenagerieAnimal a && a.gestures().rest(0)>0)
                                throw new AssertionError("Still asleep "+id);
                        });
                        c.takeScreenshot("gesture_"+id+"_awake");
                    }
                }
            } finally {
                c.runOnClient(mc -> mc.options.fov().set(old));
                c.getInput().pressKey(o -> o.keyToggleGui);
            }
        }
    }
}
