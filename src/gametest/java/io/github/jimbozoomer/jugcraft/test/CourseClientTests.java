package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.RaceBoardScreen;
import io.github.jimbozoomer.jugcraft.client.RaceEditorScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonInfo;
import io.github.jimbozoomer.jugcraft.snowmobile.RaceBook;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Survey an existing ice surface with actual use clicks, drive it twice, then read a linked sign. */
public final class CourseClientTests implements FabricClientGameTest {
    private static final String CMD="execute as @p at @s run icerace ";

    private static void press(ClientGameTestContext c,String text) {
        c.runOnClient(mc->{
            var button=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.active && b.getMessage().getString().equals(text)).findFirst().orElseThrow();
            button.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
        });
        c.waitTicks(5);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(s->{
            for (var p:s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                s.getPlayerList().op(new NameAndId(p.getGameProfile()));
                p.getInventory().clearContent();
                p.getInventory().setSelectedSlot(0);
            });
            host.runCommand("gamemode creative @a");
            host.runCommand("tp @p 0.5 201 -6 0 0");
            host.runCommand("time set day");
            host.runCommand("weather clear");
            c.waitTicks(20);
            world.getConnection().waitForChunksRender();
            host.runCommand("fill -16 200 -14 16 200 51 snow_block");
            host.runCommand("fill -4 200 -14 4 200 51 packed_ice");
            for (int side:new int[]{-5,5}) {
                host.runCommand("fill "+side+" 201 -14 "+side+" 201 51 spruce_slab");
                for (int z=-8;z<=32;z+=8) {
                    host.runCommand("setblock "+side+" 201 "+z+" spruce_log");
                    host.runCommand("setblock "+side+" 202 "+z+" lantern");
                }
            }
            host.runCommand(CMD+"create test_lane");
            host.runCommand(CMD+"sprint test_lane");
            c.waitTicks(12);
            c.waitFor(mc->mc.player.getMainHandItem().getHoverName().getString().contains("Survey Wand"),100);
            for (int z:new int[]{0,10,20}) for (double x:new double[]{4.5,-3.5}) {
                host.runCommand("tp @p "+x+" 201 "+(z+.5)+" 0 90");
                c.waitTicks(8);
                c.getInput().pressKey(o->o.keyUse);
                c.waitTicks(6);
            }
            host.runCommand("tp @p 0.5 201 10.5 0 -80");
            c.waitTicks(10);
            c.getInput().pressKey(o->o.keyUse);
            c.waitFor(mc->mc.gui.screen() instanceof RaceEditorScreen,100);
            press(c,"H −0.5");
            c.waitFor(mc->mc.gui.screen() instanceof RaceEditorScreen,100);
            press(c,"Left edge");
            host.runCommand("tp @p 3.5 201 10.5 0 90");
            c.waitTicks(10);
            c.getInput().pressKey(o->o.keyUse);
            c.waitTicks(8);
            host.runCommand("tp @p 0.5 201 10.5 0 0");
            host.runCommand(CMD+"editor test_lane");
            c.waitFor(mc->mc.gui.screen() instanceof RaceEditorScreen,100);
            c.waitTicks(6);
            c.takeScreenshot("course_editor");
            press(c,"Publish");
            press(c,"Confirm");
            host.runOnServer(s->{
                var json=RaceBook.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,RaceBook.get(s)).getOrThrow().getAsJsonObject();
                var gate=json.getAsJsonObject("editions").getAsJsonObject("test_lane@1").getAsJsonArray("gates").get(1).getAsJsonObject();
                if (gate.get("height").getAsDouble()!=2 || Math.abs(gate.getAsJsonArray("left").get(0).getAsDouble()-3.5)>1e-5
                        || Math.abs(gate.getAsJsonArray("right").get(0).getAsDouble()+3.5)>1e-5)
                    throw new AssertionError("Changing the left edge must retain the right edge and edited clearance");
            });
            host.runCommand(CMD+"show test_lane");
            host.runCommand("fill -16 207 8 16 207 12 blue_ice");
            host.runCommand("fill -16 206 8 16 206 12 spruce_planks");
            host.runCommand("tp @p 0.5 201 -8 0 -7");
            c.waitTicks(45);
            c.getInput().pressKey(o->o.keyToggleGui);
            c.waitTicks(8);
            c.takeScreenshot("course_survey");
            c.getInput().pressKey(o->o.keyToggleGui);
            host.runCommand(CMD+"hide");
            host.runCommand("clear @p");
            var types=new java.util.ArrayList<>(java.util.List.of("minecraft:oak_boat","minecraft:oak_chest_boat","jugcraft:ice_racing_boat_100cc"));
            if (io.github.jimbozoomer.jugcraft.nouveau.NouveauBoat.TYPE!=null) types.add("jugcraft:nouveau_archwood_boat");
            for (String type:types) {
                host.runCommand("tp @p 0.5 201 -8 0 0");
                host.runCommand("summon "+type+" 0.5 201 -8 {Rotation:[0f,0f]}");
                host.runCommand("ride @p mount @e[type="+type+",limit=1]");
                c.waitFor(mc->mc.player.isPassenger(),100);
                c.waitTicks(8);
                c.getInput().holdKey(o->o.keyUp);
                c.waitFor(mc->mc.player.getZ()>22,320);
                c.getInput().releaseKey(o->o.keyUp);
                c.waitTicks(8);
                host.runOnServer(s->{
                    var book=RaceBook.get(s);
                    String category=switch(type) {
                        case "minecraft:oak_boat" -> "Boat";
                        case "minecraft:oak_chest_boat" -> "Chest boat";
                        case "jugcraft:ice_racing_boat_100cc" -> "100 cc";
                        default -> "Other";
                    };
                    var rows=book.scores("test_lane@1",category);
                    if (rows.size()!=1 || rows.getFirst().time()<=0) throw new AssertionError("Missing surveyed "+category+" finish");
                });
                // Clear this test boat before the next run so parked boats cannot clog the finish.
                host.runOnServer(s->{
                    var p=s.getPlayerList().getPlayers().getFirst();
                    var boat=p.getVehicle();
                    p.stopRiding();
                    if (boat!=null) boat.discard();
                });
                c.waitFor(mc->!mc.player.isPassenger(),80);
                c.waitTicks(6);
            }
            host.runCommand("setblock 0 201 -5 oak_sign[rotation=8]");
            host.runCommand("tp @p 0.5 201 -7.5 0 20");
            c.waitTicks(12);
            host.runCommand(CMD+"bind test_lane");
            host.runCommand("gamemode survival @p");
            c.waitTicks(6);
            c.getInput().pressKey(o->o.keyUse);
            c.waitFor(mc->mc.gui.screen() instanceof RaceBoardScreen,100);
            c.waitTicks(6);
            c.takeScreenshot("course_board");
            press(c,"100 cc");
            c.runOnClient(mc->mc.gui.setScreen(null));
            // A second route shares the exact start. Never silently pick one alphabetically.
            host.runCommand("gamemode creative @p");
            host.runCommand(CMD+"create second");
            host.runCommand(CMD+"sprint second");
            for (int z:new int[]{0,10}) for (double x:new double[]{4.5,-3.5}) {
                host.runCommand("tp @p "+x+" 201 "+(z+.5)+" 0 90");
                c.waitTicks(8);
                c.getInput().pressKey(o->o.keyUse);
                c.waitTicks(6);
            }
            host.runCommand(CMD+"publish second");
            for (int pass=0;pass<2;pass++) {
                if (pass==1) host.runCommand(CMD+"select second");
                host.runCommand("tp @p 0.5 201 -8 0 0");
                host.runCommand("summon jugcraft:ice_racing_boat_50cc 0.5 201 -8");
                host.runCommand("execute at @p run ride @p mount @e[type=jugcraft:ice_racing_boat_50cc,sort=nearest,distance=..3,limit=1]");
                c.waitFor(mc->mc.player.isPassenger(),100);
                c.waitTicks(8);
                c.getInput().holdKey(o->o.keyUp);
                c.waitFor(mc->mc.player.getZ()>22,320);
                c.getInput().releaseKey(o->o.keyUp);
                c.waitTicks(8);
                final int expected=pass;
                host.runOnServer(s->{
                    var book=RaceBook.get(s);
                    if (!book.scores("test_lane@1","50 cc").isEmpty() || book.scores("second@1","50 cc").size()!=expected)
                        throw new AssertionError("Shared start assigned to the wrong course");
                });
                // Clear this test boat before the next run so parked boats cannot clog the finish.
                host.runOnServer(s->{
                    var p=s.getPlayerList().getPlayers().getFirst();
                    var boat=p.getVehicle();
                    p.stopRiding();
                    if (boat!=null) boat.discard();
                });
                c.waitFor(mc->!mc.player.isPassenger(),80);
                c.waitTicks(6);
            }
            host.runCommand(CMD+"auto");
            host.runCommand(CMD+"edit test_lane");
            host.runCommand(CMD+"bounds test_lane false");
            host.runCommand(CMD+"publish test_lane");
            host.runOnServer(s->{
                var book=RaceBook.get(s);
                if (book.scores("test_lane@1","Boat").size()!=1 || !book.scores("test_lane@2","Boat").isEmpty())
                    throw new AssertionError("New edition must preserve old standings separately");
            });
            host.runCommand(CMD+"board test_lane 1");
            c.waitFor(mc->mc.gui.screen() instanceof RaceBoardScreen,100);
            c.runOnClient(mc->mc.gui.setScreen(null));
        } finally {
            c.getInput().releaseKey(o->o.keyUp);
        }
    }
}
