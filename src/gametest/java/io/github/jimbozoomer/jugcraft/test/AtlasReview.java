package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.EncyclopediaClient;
import io.github.jimbozoomer.jugcraft.client.EncyclopediaScreen;
import io.github.jimbozoomer.jugcraft.client.GuideAtlas;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Follow the same map across server refresh, cursor zoom, discovery, guide and research screens. */
public final class AtlasReview implements FabricClientGameTest {
    private static void check(boolean value,String label) {
        if(!value) throw new AssertionError(label);
    }
    private static void capture(ClientGameTestContext test,String name) {
        test.waitTicks(5);
        test.takeScreenshot(name);
    }
    private static void press(GuideAtlas atlas,int key) {
        atlas.keyPressed(new KeyEvent(key,0,0));
    }
    private static void click(GuideAtlas atlas,double x,double y) {
        var event=new MouseButtonEvent(x,y,new MouseButtonInfo(0,0));
        atlas.mouseClicked(event,false);
        atlas.mouseReleased(event);
    }

    @Override public void runTest(ClientGameTestContext test) {
        try(var world=test.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList()) if(preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            var server=world.getServer();
            server.runCommand("time set day");
            server.runCommand("weather clear");
            server.runCommand("execute at @p run fill ~-9 ~-1 ~-8 ~9 ~-1 ~8 minecraft:spruce_planks");
            server.runCommand("execute at @p run fill ~-8 ~ ~6 ~8 ~5 ~6 minecraft:stone_bricks");
            server.runCommand("execute at @p run fill ~-2 ~1 ~6 ~2 ~3 ~6 minecraft:glass");
            for(int dx:new int[]{-7,-3,3,7})
                server.runCommand("execute at @p run fill ~"+dx+" ~ ~5 ~"+dx+" ~5 ~5 minecraft:dark_oak_log");
            server.runCommand("execute at @p run fill ~-6 ~ ~4 ~-4 ~1 ~4 minecraft:bookshelf");
            server.runCommand("execute at @p run fill ~1 ~ ~4 ~3 ~ ~4 minecraft:crafting_table");
            server.runCommand("execute at @p run setblock ~1 ~1 ~4 minecraft:lantern");
            server.runCommand("execute at @p run tp @p ~ ~ ~ 0 1");
            for(String item:new String[]{"jugcraft:basic_circuit","jugcraft:metallurgic_infuser","jugcraft:heat_generator",
                    "jugcraft:osmium_ingot","minecraft:redstone","minecraft:iron_ingot","minecraft:copper_ingot",
                    "minecraft:coal","minecraft:furnace","minecraft:amethyst_shard","minecraft:glowstone_dust","jugcraft:initiate_wand"})
                server.runCommand("give @p "+item);
            test.waitTicks(26);
            test.runOnClient(mc->{
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
                EncyclopediaClient.open(mc,EncyclopediaScreen.Back.GAME);
            });
            test.waitTicks(25);
            var map=test.computeOnClient(mc->(GuideAtlas)mc.gui.screen());
            test.runOnClient(mc->check(map.open("start",""),"Missing start"));
            capture(test,"home");
            test.runOnClient(mc->{
                // Collapse Technology. The first Magic chapter now occupies row seven.
                click(map,5,20+14*4+6);
                click(map,28,20+14*6+6);
                check(map.currentTree().equals("magic"),"Category toggle or entry failed");
                click(map,5,20+14*4+6);
                click(map,28,20+14*5+6);
                check(map.currentTree().equals("juganism"),"JUGANISM sidebar entry");
            });
            for(String id:new String[]{"juganism","juganism_start","technology","magic","quests_hollow","quests_workshop",
                    "projects_technology","space","space/farm","alchemy","exchange","first_builds","concordance_journal"}) {
                test.runOnClient(mc->{
                    check(map.open(id,""),"Missing "+id);
                    check(map.nodeCount()>0 && map.currentTree().equals(id),"Empty "+id);
                    System.out.println("ATLAS "+id+" "+map.nodeCount());
                });
                capture(test,id.replace('/','_'));
            }
            test.runOnClient(mc->{
                map.open("juganism","");
                click(map,Math.min(141,Math.max(102,map.width/4+4))-8,9);
                press(map,InputConstants.KEY_HOME);
            });
            capture(test,"overview");
            test.runOnClient(mc->{
                map.mouseScrolled(map.width*.35,map.height*.48,0,4);
                check(map.activate("First steps"),"No engineering branch");
                check(map.currentTree().equals("juganism_start"),"Wrong branch");
                check(map.activate("First steps/Your First Circuit"),"Circuit lesson");
            });
            capture(test,"circuit");
            test.runOnClient(mc->{
                mc.gui.screen().onClose();
                check(mc.gui.screen()==map,"Lost atlas on return from lesson");
                press(map,InputConstants.KEY_BACKSPACE);
                check(map.currentTree().equals("juganism"),"Lost return history");
            });
            capture(test,"return");
            test.runOnClient(mc->{
                map.keyPressed(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL));
                for(char key:"your first circuit".toCharArray()) map.charTyped(new CharacterEvent(key));
            });
            capture(test,"find");
            test.runOnClient(mc->{
                press(map,InputConstants.KEY_RETURN);
                check(map.currentTree().equals("juganism_start"),"Search did not jump to circuit");
            });
            capture(test,"match");
            test.runOnClient(mc->{
                map.open("quests_hollow","");
                check(map.activate("long_night/houses"),"Missing house quest");
            });
            capture(test,"quest");
            test.runOnClient(mc->{
                mc.gui.screen().onClose();
                check(mc.gui.screen()==map,"Quest did not restore the map");
                map.open("technology","metallurgic_infuser");
                map.mouseScrolled(map.width*.60,map.height*.5,0,1);
            });
            capture(test,"infuser");
            for(String id:new String[]{"juganism_power","juganism_automation","engineering","concordance","spells","drone_tower_manual"}) {
                test.runOnClient(mc->check(map.open(id,""),id));
                capture(test,id);
            }
            for(String[] lesson:new String[][]{{"drone_tower_manual","5"},{"exchange","4"},{"alchemy","3"},{"space/farm","aging"},{"spells","1.b"}}) {
                test.runOnClient(mc->{
                    check(map.open(lesson[0],""),lesson[0]);
                    check(map.activate(lesson[1]),"No lesson for "+lesson[0]);
                    check(mc.gui.screen()!=map,"Did not open "+lesson[0]);
                });
                capture(test,"lesson_"+lesson[0].replace('/','_'));
                test.runOnClient(mc->{
                    mc.gui.screen().onClose();
                    check(mc.gui.screen()==map,"No route back from "+lesson[0]);
                });
            }
            test.runOnClient(mc->{
                check(map.open("magic_ranks","initiate"),"Missing magic milestones");
                check(map.nodeCount()>=5,"Expected all five research stages");
                press(map,InputConstants.KEY_SPACE);
                press(map,InputConstants.KEY_F6);
            });
            capture(test,"magic_milestones");
            test.runOnClient(mc->{
                check(map.currentTree().equals("magic_ranks"),"Refresh changed the current chapter");
                press(map,InputConstants.KEY_SPACE);
                io.github.jimbozoomer.jugcraft.client.AtlasChecks.verify(map);
                map.onClose();
            });
        }
    }
}
