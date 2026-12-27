package io.github.jimbozoomer.jugcraft.test;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static io.github.jimbozoomer.jugcraft.test.QuestReview.*;
import io.github.jimbozoomer.jugcraft.client.EncyclopediaScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Exercise the actual screen handlers including modified arrows and returning from a child. */
public final class GuideKeyboardReview implements FabricClientGameTest {
    private void key(ClientGameTestContext c,int key,int modifiers) {
        c.runOnClient(mc->{
            if(!mc.gui.screen().keyPressed(new KeyEvent(key,0,modifiers)))
                throw new AssertionError("Unhandled "+key+" in "+mc.gui.screen());
        });
        c.waitTicks(4);
    }

    private void page(ClientGameTestContext c,String id,int topic) {
        c.runOnClient(mc->{
            var b=(EncyclopediaScreen)mc.gui.screen();
            if(b.isHome() || !id.equals(b.page()) || b.section()!=topic)
                throw new AssertionError("Wanted "+id+" / "+topic+", got "+b.page()+" / "+b.section());
        });
    }

    @Override public void runTest(ClientGameTestContext c) {
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            session.getConnection().waitForChunksRender();
            open(c);
            node(c,"keys");
            key(c,KEY_RIGHT,0);
            shot(c,"shortcuts");
            key(c,KEY_BACKSPACE,0);
            node(c,"items");
            key(c,KEY_F,MOD_CONTROL);
            c.runOnClient(mc->((EditBox)mc.gui.screen().getFocused()).setValue("tin"));
            c.waitTicks(3);
            key(c,KEY_DOWN,0);
            key(c,KEY_RETURN,0);
            key(c,KEY_END,0);
            key(c,KEY_F6,0);
            back(c);
            chart(c,"start");
            c.runOnClient(mc->{
                var page=new EncyclopediaScreen(EncyclopediaScreen.Back.GAME);
                page.returnTo(mc.gui.screen());
                page.showTopic("route_technology",1);
                mc.gui.setScreen(page);
            });
            c.waitTicks(5);
            page(c,"route_technology",1);
            c.runOnClient(mc->((EncyclopediaScreen)mc.gui.screen()).showPage("discover"));
            c.waitTicks(5);
            key(c,KEY_LEFT,MOD_ALT);
            page(c,"route_technology",1);
            shot(c,"history");
            key(c,KEY_RIGHT,MOD_ALT);
            page(c,"discover",0);
            back(c);chart(c,"start");
            node(c,"quests");chart(c,"quests_workshop");
            key(c,KEY_RIGHT,0);key(c,KEY_RETURN,0);press(c,"Stamps");
            key(c,KEY_END,0);key(c,KEY_HOME,0);key(c,KEY_BACKSPACE,0);
            await(c,"Stamps");
        }
    }
}
