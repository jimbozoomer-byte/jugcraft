package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.QuestReview.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class ItemSourcesReview implements FabricClientGameTest {
    private void search(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
        c.waitTicks(3);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            session.getConnection().waitForChunksRender();
            session.getServer().runCommand("recipe give @p minecraft:ladder");
            open(c);
            await(c,"Find items");shot(c,"directory");press(c,"Find items");
            search(c,"raw tin");await(c,"Raw Tin");shot(c,"seam");
            press(c,"Factory");press(c,"Done");await(c,"Raw Tin");
            search(c,"waning crescent");await(c,"Aurora Pines Specimen");shot(c,"moon");
            search(c,"glass sugar rose");await(c,"Blackpine Atlas");shot(c,"theatre");
            press(c,"Blackpine Atlas");back(c);await(c,"Glass Sugar Rose");
            search(c,"tomato seeds");await(c,"Tomato Seeds");press(c,"Tomato Seeds");shot(c,"tomato");
            search(c,"atlantic cod");await(c,"Atlantic Cod");press(c,"Atlantic Cod");press(c,"Angler");
            await(c,"Atlantic Cod");back(c);
            search(c,"no-such-material-123");
            c.runOnClient(mc->{if(find(mc,"Recipes")!=null)throw new AssertionError("Stale result");});
            search(c,"minecraft:ladder");press(c,"All items");await(c,"Ladder");
            press(c,"Recipes");press(c,"3 × Ladder");press(c,"Build a list");
            press(c,"Need 7  Stick");await(c,"Stick");shot(c,"supply");back(c);
            await(c,"Pin supplies");
        }
    }
}
