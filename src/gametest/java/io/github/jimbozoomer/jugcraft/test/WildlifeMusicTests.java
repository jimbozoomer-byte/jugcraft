package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.RecoveredWildlifeModel;
import io.github.jimbozoomer.jugcraft.client.RecoveredWildlifeRenderer;
import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class WildlifeMusicTests implements FabricClientGameTest {
    private static final List<String> ANIMALS=List.of("beast_cockroach","beast_maned_wolf","beast_rain_frog",
            "cavern_gingerbread_man","cavern_gummy_bear","cavern_grottoceratops","cavern_relicheirus",
            "cavern_subterranodon","cavern_tremorsaurus","cavern_vallumraptor");

    private static List<List<Float>> pose(RecoveredWildlifeModel model,RecoveredWildlifeRenderer.State s,float blend) {
        s.musicBlend=blend;
        model.setupAnim(s);
        return model.root().getAllParts().stream().map(p -> List.of(p.x,p.y,p.z,p.xRot,p.yRot,p.zRot)).toList();
    }

    private static void checkRig(String id) {
        String name=id.substring(id.indexOf('_')+1).replace("_","");
        var model=new RecoveredWildlifeModel("recovered/"+(id.startsWith("beast_")?"beasts_model"+name:"caves_"+name+"model"));
        var s=new RecoveredWildlifeRenderer.State();
        s.ageInTicks=19;
        var rest=pose(model,s,0);
        var dance=pose(model,s,1);
        if (dance.equals(rest) || dance.equals(pose(model,s,.5f)) || !rest.equals(pose(model,s,0)))
            throw new AssertionError("Missing blend or leaked dance on "+id);
        s.walkAnimationSpeed=1;
        if (!pose(model,s,1).equals(pose(model,s,0))) throw new AssertionError("Dance overrode gait on "+id);
    }

    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc -> ANIMALS.forEach(WildlifeMusicTests::checkRig));
        try (var world=c.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 8 249 15 180 12");
            world.getConnection().waitForChunksRender();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("fill -12 246 -6 28 246 24 minecraft:moss_block");
            host.runCommand("fill -12 247 -5 28 260 -5 minecraft:smooth_sandstone");
            c.getInput().pressKey(o -> o.keyToggleGui);
            var box=new BlockPos(6,247,8);
            for (String id:ANIMALS) {
                var species=Menagerie.SPECIES.get(id);
                double distance=Math.max(1.18,Math.max(species.height()*1.55,species.width()*1.5));
                if (id.equals("cavern_subterranodon")) distance=6;
                host.runCommand(String.format(Locale.ROOT,"tp @p 8.9 %f %f 180 17",
                        247+species.height()*.52+distance*.306-1.62,8.5+distance));
                host.runOnServer(s -> {
                    var l=s.overworld();
                    for (var a:l.getEntitiesOfClass(MenagerieAnimal.class,new net.minecraft.world.phys.AABB(box).inflate(20))) a.discard();
                    l.setBlockAndUpdate(box,Blocks.JUKEBOX.defaultBlockState());
                    var a=Menagerie.TYPES.get(id).create(l,EntitySpawnReason.COMMAND);
                    a.snapTo(8.9,247,8.5,28,0);
                    a.finalizeSpawn(l,l.getCurrentDifficultyAt(a.blockPosition()),EntitySpawnReason.COMMAND,null);
                    a.variant(0);
                    a.setNoAi(true);
                    a.setPermanentlyInvulnerable(true);
                    a.setYHeadRot(28);
                    a.setYBodyRot(28);
                    l.addFreshEntity(a);
                });
                c.waitTicks(18);
                host.runOnServer(s -> ((JukeboxBlockEntity)s.overworld().getBlockEntity(box)).setTheItem(new ItemStack(Items.MUSIC_DISC_CAT)));
                c.waitTicks(25);
                checkListener(c,id,true);
                c.takeScreenshot("music_"+id);
                host.runOnServer(s -> ((JukeboxBlockEntity)s.overworld().getBlockEntity(box)).setTheItem(ItemStack.EMPTY));
                c.waitTicks(16);
                checkListener(c,id,false);
            }
            c.getInput().pressKey(o -> o.keyToggleGui);
        }
    }

    private static void checkListener(ClientGameTestContext c,String id,boolean playing) {
        c.runOnClient(mc -> {
            for (var e:mc.level.entitiesForRendering()) if (e instanceof MenagerieAnimal a && a.species().id().equals(id)) {
                if (a.musicBlend(1)!=(playing?1:0)) throw new AssertionError(id+" playing="+playing+" blend="+a.musicBlend(1)+" grounded="+a.onGround());
                return;
            }
            throw new AssertionError("Missing listener "+id);
        });
    }
}
