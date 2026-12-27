package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import io.github.jimbozoomer.jugcraft.client.BlackpineAtlasScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class BlackpineAtlasClientTests implements FabricClientGameTest {
    static void click(ClientGameTestContext c,String name) {
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b->b.visible && b.active && (name.equals("Progress")?b.getMessage().getString().startsWith("Progress "):b.getMessage().getString().equals(name))).findFirst()
            .orElseThrow(()->new AssertionError("Missing "+name)).onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0)));
    }

    @Override public void runTest(ClientGameTestContext c) {
        var data=BlackpineAtlas.contents();
        if(data.stops().size()!=8 || data.goods().size()!=120 || data.goals().size()!=21)throw new AssertionError("Incomplete guide");
        int scale=c.computeOnClient(mc->mc.options.guiScale().get());
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            c.runOnClient(mc->{
                for(var page:data.goods()){
                    if(BuiltInRegistries.ITEM.getValue(Identifier.parse(page.icon())).getDefaultInstance().isEmpty())throw new AssertionError(page.icon());
                    for(var id:page.cells())if(!id.isEmpty() && BuiltInRegistries.ITEM.getValue(Identifier.parse(id)).getDefaultInstance().isEmpty())
                        throw new AssertionError("Unknown ingredient "+id);
                }
            });
            var host=session.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 9.57 146.79 10.86 156 20");
            session.getConnection().waitForChunksRender();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("fill -4 146 -4 21 146 21 minecraft:stripped_spruce_wood");
            host.runCommand("fill -4 147 1 21 152 1 minecraft:green_terracotta");
            c.getInput().pressKey(o->o.keyToggleGui);
            int fov=c.computeOnClient(mc->mc.options.fov().get());
            c.runOnClient(mc->mc.options.fov().set(39));
            var pos=new BlockPos(8,147,8);
            for(int i=0;i<8;i++){
                int n=i;
                host.runOnServer(s->s.overworld().setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("blackpine_atlas"))
                    .defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH).setValue(BlackpineAtlas.PAGE,n)));
                c.waitTicks(5);
                session.getConnection().waitForChunksRender();
                c.takeScreenshot("paper_"+data.stops().get(i).trail());
            }
            c.getInput().pressKey(o->o.keyToggleGui);
            host.runCommand("gamemode creative @p");
            host.runCommand("advancement grant @p only jugcraft:long_night/houses theatre");
            host.runCommand("execute as @p run krampus book");
            QuestReview.chart(c,"blackpine");
            c.takeScreenshot("atlas_long_night");
            QuestReview.node(c,"theatre");
            c.waitFor(mc->mc.gui.screen() instanceof BlackpineAtlasScreen);
            c.waitTicks(3);
            c.takeScreenshot("atlas_travel");
            click(c,"View item");
            click(c,"Landmark");
            click(c,"Back");
            click(c,"Back");
            click(c,"How to enter");
            click(c,"Back");
            click(c,"Finds");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("Aurora Concert"));
            click(c,"Aurora Concert Globe");
            c.waitTicks(3);
            c.takeScreenshot("atlas_recipe");
            click(c,"Midnight Star");
            click(c,"Back");
            c.runOnClient(mc->{mc.options.guiScale().set(4);mc.resizeGui();});
            c.waitTicks(4);
            c.takeScreenshot("atlas_compact");
            click(c,"Progress");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("Four Houses"));
            click(c,"The Four Houses");
            c.waitTicks(3);
            c.takeScreenshot("atlas_progress");
            QuestReview.back(c);
            QuestReview.chart(c,"blackpine");
            QuestReview.node(c,"finds");
            QuestReview.chart(c,"blackpine_finds");
            QuestReview.node(c,"jugcraft:krampus_aurora_globe");
            c.waitFor(mc->mc.gui.screen() instanceof BlackpineAtlasScreen);
            QuestReview.back(c);
            QuestReview.chart(c,"blackpine_finds");
            c.runOnClient(mc->{mc.gui.setScreen(null);mc.options.fov().set(fov);mc.options.guiScale().set(scale);mc.resizeGui();});
        }
    }
}
