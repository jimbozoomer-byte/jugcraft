package io.github.jimbozoomer.jugcraft.test;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static io.github.jimbozoomer.jugcraft.test.QuestReview.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class MagicRecipeReview implements FabricClientGameTest {
    private boolean contains(net.minecraft.client.gui.components.events.ContainerEventHandler root,String text){
        for(var child:root.children()){
            if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getMessage().getString().contains(text))return true;
            if(child instanceof net.minecraft.client.gui.components.events.ContainerEventHandler group && contains(group,text))return true;
        }
        return false;
    }
    private void search(ClientGameTestContext c,String query){
        c.runOnClient(mc->{
            mc.gui.screen().keyPressed(new KeyEvent(KEY_F,0,MOD_CONTROL));
            ((EditBox)mc.gui.screen().getFocused()).setValue(query);
        });
        c.waitTicks(3);
    }
    @Override public void runTest(ClientGameTestContext c){
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            session.getConnection().waitForChunksRender();
            var server=session.getServer();
            server.runCommand("fill -1 100 -1 1 100 1 jugcraft:jugtania_livingrock");
            for(String p:java.util.List.of("-1 100 0","1 100 0","0 100 1"))
                server.runCommand("setblock "+p+" minecraft:lapis_block");
            server.runCommand("tp @a 0.5 101 0.5 0 90");
            c.waitTicks(20);
            open(c);press(c,"Magic recipes");await(c,"Find ");
            search(c,"terrasteel ingot");
            press(c,"Terrasteel Ingot");
            await(c,"Layout");shot(c,"plate_recipe");
            c.waitFor(mc->contains(mc.gui.screen(),"3 missing from pack"),60);
            server.runCommand("give @a jugcraft:jugtania_mana_diamond");
            c.waitFor(mc->contains(mc.gui.screen(),"2 missing from pack"),80);
            press(c,"Layout");shot(c,"plate");press(c,"Check");
            c.waitFor(mc->contains(mc.gui.screen(),"0, 100, -1") && contains(mc.gui.screen(),"Needs B"),60);
            shot(c,"repair");press(c,"Trace in world");await(c,"Stop tracing");press(c,"Hide");press(c,"Show equipment");back(c);
            search(c,"elven gateway core");
            press(c,"Layout");shot(c,"gate");press(c,"F   1");await(c,"Magic recipes");
            press(c,"Magic recipes");await(c,"Layout");back(c);back(c);back(c);
            search(c,"hephaestus forge");
            press(c,"Refresh");press(c,"Layout");shot(c,"floor");
            press(c,"Show equipment");shot(c,"stands");back(c);
            search(c,"scribe");
            shot(c,"scribes");
            press(c,"Clear");press(c,"All arts");await(c,"Nouveau");
            back(c);await(c,"Magic recipes");
            c.runOnClient(mc->mc.gui.setScreen(null));
            server.runCommand("fill -2 102 -7 2 102 -5 minecraft:spruce_planks");
            server.runCommand("gamemode survival @a");
            server.runCommand("tp @a 0.5 103 -4.5 0 40");
            c.waitTicks(14);shot(c,"trace");
            server.runCommand("setblock 0 100 -1 minecraft:lapis_block");
            server.runCommand("setblock 0 101 0 jugcraft:jugtania_terra_plate");
            c.waitTicks(9);shot(c,"matched");
            server.runCommand("tp @a 0.5 102 0.5 0 90");
            c.waitTicks(6);
            open(c);press(c,"Magic recipes");search(c,"terrasteel ingot");
            press(c,"Layout");press(c,"Check");
            c.waitFor(mc->contains(mc.gui.screen(),"Pattern matches"),60);
            c.waitTicks(90);
            press(c,"Hide");press(c,"Check");
            c.runOnClient(mc->{if(find(mc,"Stop tracing")!=null)throw new AssertionError("Complete outline did not clear");});
        }
    }
}
