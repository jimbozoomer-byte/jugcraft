package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class QuestReview implements FabricClientGameTest {
    static List<Button> buttons(ContainerEventHandler root) {
        var result=new ArrayList<Button>();
        for(var child:root.children()){
            if(child instanceof Button b && b.visible && b.active)result.add(b);
            if(child instanceof ContainerEventHandler group)result.addAll(buttons(group));
        }
        return result;
    }
    static Button find(Minecraft mc,String... labels) {
        if(mc.gui.screen()==null)return null;
        for(var b:buttons(mc.gui.screen())) for(var s:labels)
            if(b.getMessage().getString().startsWith(s))return b;
        return null;
    }
    static void await(ClientGameTestContext c,String... labels) {
        try { c.waitFor(mc->find(mc,labels)!=null,140); }
        catch(AssertionError e){throw new AssertionError("Expected "+List.of(labels)+" in "+
                c.computeOnClient(mc->buttons(mc.gui.screen()).stream().map(b->b.getMessage().getString()).toList()),e);}
    }
    static void press(ClientGameTestContext c,String... labels) {
        await(c,labels);
        c.runOnClient(mc->find(mc,labels).onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0)));
        c.waitTicks(6);
    }
    static void shot(ClientGameTestContext c,String name) {
        c.runOnClient(mc->{mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);});
        c.waitTicks(4);c.takeScreenshot("quests_"+name);
    }
    static void back(ClientGameTestContext c){c.runOnClient(mc->mc.gui.screen().onClose());c.waitTicks(4);}
    static void open(ClientGameTestContext c){
        c.runOnClient(mc->EncyclopediaClient.open(mc,EncyclopediaScreen.Back.GAME));
        c.waitFor(mc->EncyclopediaClient.navigator().received());
        chart(c,"start");
    }
    static void chart(ClientGameTestContext c,String id) {
        c.waitFor(mc -> mc.gui.screen() instanceof GuideAtlas a && a.currentTree().equals(id) && a.nodeCount()>0,120);
    }
    static void node(ClientGameTestContext c,String id) {
        c.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof GuideAtlas a) || !a.activate(id))
                throw new AssertionError("Missing guide node " + id + " on " + mc.gui.screen());
        });
        c.waitTicks(4);
    }
    static void step(ClientGameTestContext c,String id) {
        c.waitFor(mc->mc.gui.screen() instanceof EncyclopediaRoutesScreen route && id.equals(route.selectedStep()),100);
    }
    @Override public void runTest(ClientGameTestContext c){
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            session.getConnection().waitForChunksRender();
            var server=session.getServer();
            server.runCommand("advancement grant @p only jugcraft:long_night/houses theatre");
            open(c);shot(c,"home");
            node(c,"quests");chart(c,"quests_workshop");shot(c,"tree");
            node(c,"bronze");await(c,"Bronze Age ·");
            await(c,"Find   Bronze");shot(c,"bronze");
            press(c,"Read guide");back(c);await(c,"Find   Bronze");
            back(c);chart(c,"quests_workshop");
            c.runOnClient(mc->((GuideAtlas)mc.gui.screen()).open("quests_magic",""));
            chart(c,"quests_magic");shot(c,"magic");
            c.runOnClient(mc->((GuideAtlas)mc.gui.screen()).open("quests_hollow",""));
            chart(c,"quests_hollow");node(c,"long_night/houses");await(c,"The Four Houses ·");
            await(c,"Done   Glass Sugar Rose");press(c,"Pin quest");await(c,"Unpin");shot(c,"houses");
            press(c,"Read guide");c.waitFor(mc->mc.gui.screen() instanceof BlackpineAtlasScreen);back(c);
            server.runCommand("advancement grant @p only jugcraft:long_night/houses");
            await(c,"The Four Houses · Complete");shot(c,"complete");
            var houses=io.github.jimbozoomer.jugcraft.guide.FieldJournal.paths().stream()
                    .filter(p->p.title().equals("The four houses")).findFirst().orElseThrow();
            for(var goal:houses.goals())server.runCommand("advancement grant @p only jugcraft:"+goal.id());
            press(c,"Stamps");press(c,"Wear title");await(c,"Remove title");shot(c,"album");
            press(c,"Remove title");await(c,"Wear title");press(c,"Back to quests");
            server.runCommand("advancement revoke @p only jugcraft:long_night/houses theatre");
            await(c,"Find   Glass Sugar Rose");press(c,"Find   Glass Sugar Rose");back(c);
            await(c,"Unpin");back(c);back(c);
            open(c);node(c,"quests");chart(c,"quests_hollow");node(c,"long_night/houses");await(c,"Unpin");await(c,"Find   Glass Sugar Rose");
            press(c,"Unpin");await(c,"Pin quest");back(c);back(c);
            open(c);
            c.runOnClient(mc->((GuideAtlas)mc.gui.screen()).open("technology","steel_foundry"));
            chart(c,"technology");node(c,"steel_foundry");step(c,"steel_foundry");shot(c,"trace_steel");
            press(c,"Iron Plate ·");step(c,"iron_plate");shot(c,"trace_iron");
            c.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE);
            step(c,"steel_foundry");
            c.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
            step(c,"iron_plate");
            press(c,"Full map");chart(c,"technology");node(c,"iron_plate");step(c,"iron_plate");
            press(c,"Plan supplies");back(c);step(c,"iron_plate");back(c);
            c.runOnClient(mc->((GuideAtlas)mc.gui.screen()).open("magic","assayers_scale"));
            chart(c,"magic");node(c,"assayers_scale");step(c,"assayers_scale");
            shot(c,"trace_magic");back(c);chart(c,"magic");back(c);
        }
    }
}
