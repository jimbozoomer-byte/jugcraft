package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.*;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class ProjectReview implements FabricClientGameTest {
    private static List<Button> buttons(ContainerEventHandler root) {
        var found=new ArrayList<Button>();
        for (var w:root.children()) {
            if (w instanceof Button b && b.active && b.visible) found.add(b);
            if (w instanceof ContainerEventHandler nest) found.addAll(buttons(nest));
        }
        return found;
    }
    private static boolean has(Minecraft mc,String title) {
        return buttons(mc.gui.screen()).stream().anyMatch(b->b.getMessage().getString().equals(title));
    }
    private static void click(Minecraft mc,String title) {
        var all=buttons(mc.gui.screen());
        all.stream().filter(b->b.getMessage().getString().equals(title)).findFirst()
                .orElseThrow(()->new AssertionError("Expected "+title+" in "+mc.gui.screen()+" among "+
                        all.stream().map(b->b.getMessage().getString()).toList())).onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
    }
    private static void press(ClientGameTestContext c,String title) {
        c.waitFor(mc->has(mc,title),100);
        c.runOnClient(mc->click(mc,title));
    }
    private static void either(ClientGameTestContext c,String title,String shortTitle) {
        c.waitFor(mc->has(mc,title)||has(mc,shortTitle),100);
        c.runOnClient(mc->click(mc,has(mc,shortTitle)?shortTitle:title));
    }
    private static void shot(ClientGameTestContext c,String title) {
        c.runOnClient(mc->mc.gui.toastManager().clear());c.waitTicks(4);c.takeScreenshot("projects_"+title);
    }
    private static void back(ClientGameTestContext c) { c.runOnClient(mc->mc.gui.screen().onClose()); }
    private static Button row(Minecraft mc,String title,String small) {
        return mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.active && b.visible && List.of(title,small).contains(b.getMessage().getString()))
                .findFirst().orElse(null);
    }
    private static void checkReadings(Minecraft mc) {
        try (var reader=mc.getResourceManager().openAsReader(Jugcraft.id("encyclopedia/projects.json"))) {
            String route="technology";
            for (var entry:JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject p=entry.getAsJsonObject();
                String target=p.get("route").getAsString();
                if (!target.equals(route)) {click(mc,target.equals("magic")?"Magic":"Workshop");route=target;}
                String title=p.get("title").getAsString();
                String small=p.get("shortTitle").getAsString();
                for (int i=0;i<32 && row(mc,title,small)==null;i++) click(mc,">");
                row(mc,title,small).onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
                int n=0;
                for (var stop:p.getAsJsonArray("steps")) {
                    var s=stop.getAsJsonObject();
                    click(mc,++n+". "+s.get("title").getAsString());
                    String label=switch(s.get("read").getAsString().split("/")[0]) {
                        case "map" -> "Open map";
                        case "book" -> "Guide";
                        default -> has(mc,"Start here")?"Start here":"Read";
                    };
                    if (!has(mc,label)||!has(mc,"Recipes")) throw new AssertionError("Unavailable "+title+" "+s);
                }
            }
        } catch (java.io.IOException e) { throw new AssertionError(e); }
    }
    @Override public void runTest(ClientGameTestContext c) {
        try (var session=c.worldBuilder().adjustSettings(s->{
            for (var p:s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            session.getConnection().waitForChunksRender();
            session.getServer().runCommand("recipe give @p jugcraft:steel_foundry");
            c.runOnClient(mc->EncyclopediaClient.open(mc, EncyclopediaScreen.Back.GAME));
            c.waitFor(mc->EncyclopediaClient.navigator().received());
            c.runOnClient(mc->{
                var book=(EncyclopediaScreen)mc.gui.screen();
                book.showContents();
                var directory=new EncyclopediaRoutesScreen(book);
                mc.gui.setScreen(directory);directory.showRoute(0);
            });
            press(c,"Projects");shot(c,"bench");
            either(c,"Run a separate foundry","Steel foundry");press(c,"2. Leave room above");shot(c,"steel");
            press(c,"Factory jobs");
            c.waitFor(mc->mc.gui.screen() instanceof FactoryScreen && has(mc,"Plan"),160);
            shot(c,"jobs");back(c);
            press(c,"Open map");c.waitFor(mc->mc.gui.screen() instanceof EncyclopediaRoutesScreen m && m.mapShown());
            shot(c,"foundry_map");back(c);
            press(c,"Recipes");c.waitFor(mc->mc.gui.screen() instanceof BuildListScreen);c.waitTicks(12);
            shot(c,"recipe");back(c);
            press(c,"Pin goal");press(c,"Unpin goal");either(c,"A workshop without power","Hand tools");
            press(c,"Guide");c.waitFor(mc->mc.gui.screen() instanceof HandbookScreen);back(c);
            press(c,"Magic");either(c,"Write a reusable spell","Spell writing");press(c,"3. Compose a small test");
            press(c,"Start here");
            c.waitFor(mc->mc.gui.screen() instanceof EncyclopediaScreen b && b.page().equals("magic_start"));
            press(c,"Back to project");
            session.getServer().runCommand("give @p jugcraft:initiate_wand");
            c.waitTicks(20);
            c.runOnClient(mc->EncyclopediaClient.request());
            c.waitFor(mc->has(mc,"Read"),160);
            shot(c,"spell");press(c,"Read");
            c.waitFor(mc->mc.gui.screen() instanceof EncyclopediaScreen b && b.page().equals("spellcraft"));
            press(c,"Back to project");press(c,"Back");press(c,"Back");back(c);
            c.waitTicks(2);
            c.runOnClient(mc->{
                if (!(mc.gui.screen() instanceof EncyclopediaScreen book)) throw new AssertionError("Return ended on "+mc.gui.screen());
                book.showContents();
            });
            either(c,"Search all guides","Search guides");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                    .findFirst().orElseThrow().setValue("keep a tank topped up"));
            press(c,"Save");press(c,"Remove");press(c,"Open page");press(c,"4. Test the return");shot(c,"refill");
            // Start at the beginning for the complete link traversal.
            press(c,"Magic");press(c,"Workshop");
            c.runOnClient(ProjectReview::checkReadings);
            c.runOnClient(mc->mc.gui.setScreen(null));
        }
    }
}
