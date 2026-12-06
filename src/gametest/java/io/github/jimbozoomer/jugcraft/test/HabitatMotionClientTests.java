package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.*;
import io.github.jimbozoomer.jugcraft.menagerie.HabitatMotion.Pose;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Actual paired actors share each renderer. Left has the trigger, right is the control. */
public class HabitatMotionClientTests implements FabricClientGameTest {
    private static HabitatMotion cue(Minecraft mc,boolean left) {
        for(var e:mc.level.entitiesForRendering())if(e instanceof MenagerieAnimal a && (a.getX()<8)==left)return a.habitat();
        return null;
    }
    private static void pose(ClientGameTestContext c,Pose pose,int age) {
        try {
            c.waitFor(mc->cue(mc,true)!=null&&cue(mc,true).pose()==pose&&cue(mc,true).time(0)>=age,450);
        } catch(AssertionError problem) {
            c.takeScreenshot("habitat_failed_"+pose);
            c.runOnClient(mc->{
                for(var e:mc.level.entitiesForRendering())if(e instanceof MenagerieAnimal a)
                    System.out.println("Expected "+pose+" for "+a.species().id()+" at "+a.position()
                            +", saw "+(a.habitat()==null?"no client state":a.habitat().pose())
                            +" over "+mc.level.getBlockState(a.blockPosition().below()));
            });
            throw problem;
        }
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("weather clear");
            host.runCommand("time set noon");
            host.runCommand("gamerule minecraft:spawn_mobs false");
            host.runCommand("tp @p 8 249 14 180 15");
            host.runCommand("fill -10 246 -6 23 246 18 minecraft:stone");
            host.runCommand("fill -10 247 -6 23 247 18 minecraft:spruce_planks");
            host.runCommand("fill -8 248 0 23 255 0 minecraft:light_gray_terracotta");
            int old=c.computeOnClient(mc->mc.options.fov().get());
            c.runOnClient(mc->mc.options.fov().set(37));
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                for(String id:List.of("mole","ostrich","tortoise","komodo_dragon","duck","jellyfish","ray","anglerfish","great_white_shark")) {
                    boolean fish=Set.of("ray","anglerfish","great_white_shark").contains(id);
                    boolean big=Set.of("ostrich","komodo_dragon","great_white_shark").contains(id);
                    host.runCommand("fill -9 248 1 23 254 16 minecraft:air");
                    host.runCommand("fill -5 247 2 16 247 12 minecraft:spruce_planks");
                    host.runCommand("fill 0 247 2 7 247 12 minecraft:"+(id.equals("mole")?"grass_block":"sand"));
                    if(id.equals("komodo_dragon"))host.runCommand("fill 9 253 4 14 253 10 minecraft:spruce_planks");
                    if(fish || id.equals("jellyfish")) {
                        int start=fish?-5:8;
                        host.runCommand("fill "+start+" 248 4 16 250 10 minecraft:barrier");
                        host.runCommand("fill "+(start+1)+" 247 5 15 247 9 minecraft:sea_lantern");
                        host.runCommand("fill "+(start+1)+" 248 4 15 250 4 minecraft:white_concrete");
                        host.runCommand("fill "+(start+1)+" 248 5 15 250 9 minecraft:water");
                    }
                    host.runCommand("tp @p 8.0 "+(id.equals("great_white_shark")?"249.0 19.0":id.equals("ray")?"251.0 13.2":big?"249.4 16.0":fish?"248.5 13.2":"248.9 12.3")+" 180 "+(id.equals("ray")?"27":fish?"5":big?"12":"20"));
                    host.runOnServer(s->{
                        var l=s.overworld();
                        var oldActors=new ArrayList<MenagerieAnimal>();
                        for(var e:l.getAllEntities())if(e instanceof MenagerieAnimal a)oldActors.add(a);
                        oldActors.forEach(MenagerieAnimal::discard);
                        for(int i=0;i<2;i++) {
                            var a=Menagerie.TYPES.get("wildlife_"+id).create(l,EntitySpawnReason.COMMAND);
                            a.setUUID(new UUID(UUID.randomUUID().getMostSignificantBits(),i==0?190:40));
                            float yaw=fish?75:i==0?-52:52;
                            double x=8+(i-.5)*(big?4:3.3);
                            if(id.equals("anglerfish")&&i==0)x=7.8;
                            if(id.equals("great_white_shark"))x=i==0?6.65:12;
                            a.snapTo(x,248+(fish?1:id.equals("duck")&&i==0?.8:0),7,yaw,0);
                            a.setYHeadRot(yaw);a.setYBodyRot(yaw);
                            a.setNoAi(true);a.setNoGravity(true);a.setPermanentlyInvulnerable(true);
                            l.addFreshEntity(a);
                        }
                    });
                    world.getConnection().waitForChunksRender();
                    c.waitTicks(15);
                    if(fish&&!id.equals("ray")) {
                        for(int j=0;j<18;j++) {
                            host.runOnServer(s->{
                                for(var e:s.overworld().getAllEntities())if(e instanceof MenagerieAnimal a && a.getX()<8)
                                    a.snapTo(a.getX()-.15,a.getY(),a.getZ(),90,0);
                            });
                            c.waitTicks(1);
                        }
                        c.runOnClient(mc->{
                            if(cue(mc,true).fast(0)<.24f || cue(mc,false).fast(0)>.05f)throw new AssertionError("Speed blend "+cue(mc,true).fast(0));
                        });
                    } else {
                        Pose wanted=switch(id) {
                            case "mole" -> Pose.BURROW;
                            case "ostrich" -> Pose.BURY;
                            case "tortoise" -> Pose.DIG;
                            case "komodo_dragon" -> Pose.BASK;
                            case "duck" -> Pose.FLAP;
                            case "jellyfish" -> Pose.STRANDED;
                            default -> Pose.FIN;
                        };
                        pose(c,wanted,switch(id){case "mole" -> 22;case "ostrich" -> 16;case "ray" -> 54;default -> 8;});
                        c.runOnClient(mc->{
                            if(cue(mc,false)==null||cue(mc,false).pose()==wanted)throw new AssertionError("Control copied "+wanted);
                        });
                    }
                    c.takeScreenshot("habitat_"+id);
                    if(id.equals("mole")||id.equals("ostrich")) {
                        pose(c,Pose.NONE,2);
                        c.takeScreenshot("habitat_return_"+id);
                    }
                    if(id.equals("komodo_dragon")) {
                        host.runCommand("time set midnight");
                        pose(c,Pose.NONE,2);
                        host.runCommand("time set noon");
                    }
                }
            } finally {
                c.getInput().pressKey(o->o.keyToggleGui);
                c.runOnClient(mc->mc.options.fov().set(old));
            }
        }
    }
}
