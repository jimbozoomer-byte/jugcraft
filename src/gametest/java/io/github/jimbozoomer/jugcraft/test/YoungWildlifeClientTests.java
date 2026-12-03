package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.RecoveredWildlifeModel;
import io.github.jimbozoomer.jugcraft.client.RecoveredWildlifeRenderer;
import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EntitySpawnReason;

/** Alternate ages on one baked mesh, then inspect actual families on level ground. */
public final class YoungWildlifeClientTests implements FabricClientGameTest {
    private record Pose(float x,float y,float z,float rx,float ry,float rz,float sx,float sy,float sz,boolean visible) {
        Pose(ModelPart p) {
            this(p.x,p.y,p.z,p.xRot,p.yRot,p.zRot,p.xScale,p.yScale,p.zScale,p.visible);
            if (!Float.isFinite(x+y+z+rx+ry+rz+sx+sy+sz)) throw new AssertionError("Invalid animal pose");
        }
    }

    private static List<Pose> pose(RecoveredWildlifeModel model, RecoveredWildlifeRenderer.State state, boolean young) {
        state.isBaby = young;
        model.setupAnim(state);
        return model.root().getAllParts().stream().map(Pose::new).toList();
    }

    private static void checkAges() {
        var names = new HashSet<String>();
        for (var binding : RecoveredWildlifeModel.read("recovered/bindings").entrySet())
            for (var variant : binding.getValue().getAsJsonObject().getAsJsonObject("variants").entrySet())
                names.add(variant.getValue().getAsJsonObject().getAsJsonObject("baby").get("model").getAsString());
        int changed = 0;
        for (var name : names) {
            if (!name.startsWith("recovered/beasts_model") && !name.startsWith("recovered/caves_")) continue;
            var model = new RecoveredWildlifeModel(name);
            var state = new RecoveredWildlifeRenderer.State();
            var adult = pose(model,state,false);
            var young = pose(model,state,true);
            if (!young.equals(adult)) changed++;
            if (!young.equals(pose(model,state,true)) || !adult.equals(pose(model,state,false)))
                throw new AssertionError("Age leaked between animals on "+name);
            pose(model,state,true);
            var bone = model.root().createPartLookup();
            switch (name) {
                case "recovered/beasts_modelelephant" -> {
                    if (bone.apply("head").y != -10 || bone.apply("trunk1").xScale != .75f
                            || bone.apply("left_tusk").visible) throw new AssertionError("Elephant calf");
                }
                case "recovered/beasts_modelgazelle" -> {
                    if (bone.apply("hornR").xScale != .4f || bone.apply("head").xScale != 1.75f)
                        throw new AssertionError("Gazelle kid");
                }
                case "recovered/caves_candicornmodel" -> {
                    if (bone.apply("horn").visible || bone.apply("right_frontLeg").yScale != 1.5f)
                        throw new AssertionError("Candicorn foal");
                }
            }
        }
        if (changed < 56) throw new AssertionError("Only "+changed+" juvenile poses");
    }

    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc -> checkAges());
        try (var world = c.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 8 249 15 180 12");
            world.getConnection().waitForChunksRender();
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -12 246 -6 28 246 24 minecraft:moss_block");
            server.runCommand("fill -12 247 -5 28 256 -5 minecraft:smooth_sandstone");
            c.getInput().pressKey(o -> o.keyToggleGui);
            int old = c.computeOnClient(mc -> mc.options.fov().get());
            c.runOnClient(mc -> mc.options.fov().set(43));
            for (String id : List.of("beast_elephant","beast_gazelle","beast_moose","beast_maned_wolf",
                    "beast_rhinoceros","beast_grizzly_bear","beast_raccoon","beast_crocodile",
                    "beast_toucan","beast_tusklin","cavern_candicorn","beast_emu")) {
                var species = Menagerie.SPECIES.get(id);
                double gap = Math.max(1.05, Math.max(species.width()*1.42, species.height()*.88));
                double distance = Math.max(2.15,Math.max(gap*2.25,species.height()*2.22));
                // Tall ears and horns extend beyond the collision box.
                double crown = switch (id) {
                    case "beast_gazelle","beast_maned_wolf","cavern_candicorn" -> .55*species.height();
                    case "beast_moose","beast_emu" -> .24*species.height();
                    default -> 0;
                };
                distance += 1.45*crown;
                server.runOnServer(s -> {
                    var p = s.getPlayerList().getPlayers().getFirst();
                    for (var oldAnimal : p.level().getEntitiesOfClass(MenagerieAnimal.class,p.getBoundingBox().inflate(60)))
                        oldAnimal.discard();
                    for (int i=0;i<2;i++) {
                        var a = Menagerie.TYPES.get(id).create(p.level(),EntitySpawnReason.COMMAND);
                        a.snapTo(8.5+(i==0?.5:-.5)*gap,247,8.5+i*.32,28,0);
                        a.finalizeSpawn(p.level(),p.level().getCurrentDifficultyAt(a.blockPosition()),EntitySpawnReason.COMMAND,null);
                        a.variant(0);
                        a.setBaby(i==1);
                        a.setNoAi(true);
                        a.setNoGravity(true);
                        a.setPermanentlyInvulnerable(true);
                        a.setYHeadRot(28);
                        a.setYBodyRot(28);
                        p.level().addFreshEntity(a);
                    }
                });
                server.runCommand(String.format(Locale.ROOT,"tp @p 8.5 %f %f 180 10",
                        247+species.height()*.42+crown*.5+distance*.176-1.62,8.5+distance));
                c.waitTicks(20);
                c.runOnClient(mc -> {
                    var ages = new HashSet<Boolean>();
                    for (var e : mc.level.entitiesForRendering())
                        if (e instanceof MenagerieAnimal a && a.species().id().equals(id)) ages.add(a.isBaby());
                    if (ages.size()!=2) throw new AssertionError("Missing family for "+id);
                });
                c.takeScreenshot("family_"+id);
            }
            c.runOnClient(mc -> mc.options.fov().set(old));
            c.getInput().pressKey(o -> o.keyToggleGui);
        }
    }
}
