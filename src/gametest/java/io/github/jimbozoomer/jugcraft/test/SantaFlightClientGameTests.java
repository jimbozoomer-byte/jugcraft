package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.SantaFlight;
import io.github.jimbozoomer.jugcraft.agriculture.SantaSightings;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;

public final class SantaFlightClientGameTests implements FabricClientGameTest {
    record Cue(String name, double x, float volume) {}

    @Override public void runTest(ClientGameTestContext context) {
        try (var world=context.worldBuilder().adjustSettings(settings->{
            for (var p:settings.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) settings.setWorldType(p);
            settings.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("time set midnight");
            server.runCommand("tp @p 0 72 0 0 -24");
            // Snowy eaves frame the street at player height and give a scale reference.
            server.runCommand("fill -18 71 -2 18 71 26 minecraft:snow_block");
            for (int x:new int[]{-13,9}) {
                for (int z:new int[]{6,16}) {
                    server.runCommand("fill %d 72 %d %d 77 %d minecraft:spruce_planks".formatted(x,z,x+4,z+6));
                    server.runCommand("fill %d 73 %d %d 75 %d minecraft:shroomlight".formatted(x+1,z,x+3,z));
                    for (int i:new int[]{0,4}) {
                        server.runCommand("fill %d 72 %d %d 77 %d minecraft:stripped_dark_oak_log".formatted(x+i,z,x+i,z));
                    }
                    server.runCommand("fill %d 73 %d %d 75 %d minecraft:spruce_fence".formatted(x+2,z-1,x+2,z-1));
                    server.runCommand("fill %d 72 %d %d 72 %d minecraft:dark_oak_slab[type=top]".formatted(x,z-1,x+4,z-1));
                    server.runCommand("fill %d 76 %d %d 76 %d minecraft:spruce_leaves[persistent=true]".formatted(x,z-1,x+4,z-1));
                    server.runCommand("setblock %d 76 %d minecraft:red_wool".formatted(x+2,z-2));
                    server.runCommand("setblock %d 75 %d minecraft:lantern[hanging=true]".formatted(x+2,z-2));
                    for (int y=0;y<=2;y++) {
                        server.runCommand("fill %d %d %d %d %d %d minecraft:dark_oak_planks".formatted(x-1+y,78+y,z-1,x+5-y,78+y,z+7));
                        server.runCommand("fill %d %d %d %d %d %d minecraft:snow".formatted(x-1+y,79+y,z-1,x+5-y,79+y,z+7));
                    }
                }
            }
            world.getConnection().waitForChunksRender();
            context.getInput().pressKey(InputConstants.KEY_F1);
            context.waitTicks(30);
            var cues=new CopyOnWriteArrayList<Cue>();
            SoundEventListener listener=(sound,event,range)->{
                String name=sound.getIdentifier().toString();
                if (name.startsWith("jugcraft:santa.")) cues.add(new Cue(name,sound.getX(),sound.getVolume()));
            };
            boolean audio=context.computeOnClient(c->{
                c.getSoundManager().addListener(listener);
                return c.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK,1F))
                        != SoundEngine.PlayResult.NOT_STARTED;
            });
            try {
                var flight=server.computeOnServer(s->{
                    var p=s.getPlayerList().getPlayers().getFirst();
                    if (!SantaSightings.send(s.overworld(),p)) throw new AssertionError("No solo flight");
                    return s.overworld().getEntitiesOfClass(SantaFlight.class,new AABB(p.position(),p.position()).inflate(32)).getFirst();
                });
                for (int age:new int[]{60,164,286}) {
                    for (int waited=0; server.computeOnServer(s->flight.elapsed())<age; waited+=2) {
                        if (waited>600) throw new AssertionError("Flight clock stalled");
                        context.waitTicks(2);
                    }
                    server.runCommand("tick freeze");
                    var at=server.computeOnServer(s->flight.position().add(flight.offset(flight.elapsed())));
                    if (age==60) photograph(context,world,0,72,0,at.x,at.y,at.z,"santa_approach");
                    if (age==164) {
                        photograph(context,world,0,72,0,at.x-5,at.y-2,at.z,"santa_street");
                        photograph(context,world,at.x-9,at.y+2.2,at.z-10,at.x-6,at.y+1.7,at.z,"santa_team");
                        photograph(context,world,at.x-3.4,at.y+.87,at.z-3.4,at.x,at.y+2,at.z,"santa_driver");
                        photograph(context,world,at.x-18,at.y+3,at.z+9,at.x-7,at.y+2,at.z,"santa_reverse");
                        server.runCommand("tp @p 0 72 0 0 -24");
                        context.waitTicks(10);
                    }
                    if (age==286) photograph(context,world,0,72,0,at.x,at.y,at.z,"santa_departure");
                    server.runCommand("tick unfreeze");
                }
                context.waitTicks(96);
                if (!server.computeOnServer(s->flight.isRemoved())) throw new AssertionError("Flight did not finish");
                System.out.println("Santa sound engine active="+audio+" cues="+cues);
                if (audio) {
                    var bells=cues.stream().filter(c->c.name.endsWith("bells")).toList();
                    if (cues.stream().filter(c->c.name.endsWith("greeting")).count()!=1 || bells.size()<10
                            || bells.getFirst().x<=bells.getLast().x || bells.getLast().volume>=.49F)
                        throw new AssertionError("Expected moving, fading bells and one greeting");
                }
            } finally {
                context.runOnClient(c->c.getSoundManager().removeListener(listener));
            }
        }
    }
}
