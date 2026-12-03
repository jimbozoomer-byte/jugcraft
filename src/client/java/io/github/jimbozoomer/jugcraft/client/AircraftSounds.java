package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.aircraft.*;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.SoundSource;

/** Supplied engine recordings follow the aircraft and fade with its synchronized engine power. */
public final class AircraftSounds {
    private static final Map<Aircraft,Loop> ACTIVE=new IdentityHashMap<>();
    private static final IntLinkedOpenHashSet aircraftIds = new IntLinkedOpenHashSet();
    private static ClientLevel trackedLevel;
    private AircraftSounds(){}

    static void register() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (level == trackedLevel && entity instanceof Aircraft) aircraftIds.add(entity.getId());
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (level == trackedLevel && entity instanceof Aircraft) aircraftIds.remove(entity.getId());
        });
        ClientTickEvents.END_CLIENT_TICK.register(AircraftSounds::tick);
    }

    public static void tick(Minecraft c){
        ACTIVE.entrySet().removeIf(e->{var sound=e.getValue();if(e.getKey().isRemoved()||e.getKey().level()!=c.level){sound.finish();return true;}return sound.isStopped();});
        if (trackedLevel != c.level) {
            trackedLevel = c.level;
            aircraftIds.clear();
            // A new level can already contain aircraft before its first end-of-tick callback.
            if (trackedLevel != null) {
                for (var entity : trackedLevel.entitiesForRendering()) {
                    if (entity instanceof Aircraft) aircraftIds.add(entity.getId());
                }
            }
        }
        if (trackedLevel == null) return;
        var ids = aircraftIds.iterator();
        while (ids.hasNext()) {
            if (!(trackedLevel.getEntity(ids.nextInt()) instanceof Aircraft craft)) {
                ids.remove();
                continue;
            }
            if (craft.power() > .01 && !ACTIVE.containsKey(craft)) {
                var sound = new Loop(craft);
                ACTIVE.put(craft, sound);
                c.getSoundManager().play(sound);
            }
        }
    }
    private static final class Loop extends AbstractTickableSoundInstance {
        private final Aircraft craft;
        Loop(Aircraft a){super(JugcraftAircraft.SOUNDS.get(switch(a.spec().name()){case "warship"->"warship";case "bamboo_hopper"->"propeller_bamboo_hopper";case "quadrocopter"->"propeller_tiny";case "gyrodyne"->"woosh";default->"propeller";}),SoundSource.NEUTRAL,SoundInstance.createUnseededRandom());craft=a;looping=true;delay=0;volume=.45F*a.power();pitch=.5F+.5F*a.power();x=a.getX();y=a.getY();z=a.getZ();attenuation=Attenuation.LINEAR;position();}
        void finish(){stop();}
        private void position(){
            var player=Minecraft.getInstance().player;
            relative=player!=null&&player.getVehicle()==craft;
            x=relative?0:craft.getX();y=relative?0:craft.getY();z=relative?0:craft.getZ();
        }
        @Override public boolean canStartSilent(){return true;}
        @Override public void tick(){if(craft.isRemoved()||Minecraft.getInstance().level!=craft.level()||craft.power()<.005){stop();return;}position();volume=.45F*craft.power();pitch=.5F+.5F*craft.power();}
    }
}
