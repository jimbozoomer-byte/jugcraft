package io.github.jimbozoomer.jugcraft.test;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static io.github.jimbozoomer.jugcraft.test.QuestReview.*;
import io.github.jimbozoomer.jugcraft.aquatic.*;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class AnglerReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            w.getConnection().waitForChunksRender();
            var server=w.getServer();
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var hook=new FishingHook(p,p.level(),0,0);
                var fish=new ItemStack(OwnerAquaculture.ITEMS.get("atlantic_cod"));
                fish.set(OwnerFishWeights.WEIGHT,41.25f);
                var result=new ObjectArrayList<ItemStack>();result.add(fish);
                OwnerAquaticFishing.caught(result,hook,new ItemStack(Items.FISHING_ROD),"",0);
                hook.discard();
                if(AnglerLog.book(p).catches().size()!=1)throw new AssertionError("Rod did not record catch");
            });
            open(c);press(c,"Angler");
            c.runOnClient(mc->{
                mc.gui.screen().keyPressed(new KeyEvent(KEY_F,0,MOD_CONTROL));
                ((EditBox)mc.gui.screen().getFocused()).setValue("Atlantic Cod");
            });
            await(c,"Atlantic Cod");
            press(c,"Atlantic Cod");shot(c,"catch");
            press(c,"Sources");press(c,"Angler");await(c,"Atlantic Cod");back(c);back(c);
            press(c,"Reset");press(c,"All fish");shot(c,"local");
            press(c,"Here");press(c,"Uncaught");await(c,"Atlantic Cod");
            c.runOnClient(mc->{
                if(find(mc,"Salmon")!=null)throw new AssertionError("Caught filter included missing fish");
            });
            press(c,"Reset");
            c.runOnClient(mc->{
                mc.gui.screen().keyPressed(new KeyEvent(KEY_F,0,MOD_CONTROL));
                ((EditBox)mc.gui.screen().getFocused()).setValue("frozen ocean");
            });
            await(c,"Atlantic Cod");shot(c,"coast");
            back(c);await(c,"Angler");
        }
    }
}
