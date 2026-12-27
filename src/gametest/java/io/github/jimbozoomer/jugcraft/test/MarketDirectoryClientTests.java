package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.GuideAtlas;

import io.github.jimbozoomer.jugcraft.client.MarketDirectoryScreen;
import io.github.jimbozoomer.jugcraft.town.TownState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;

public final class MarketDirectoryClientTests implements FabricClientGameTest {
    private static void click(ClientGameTestContext c,String label) {
        c.runOnClient(mc->{
            var button=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.visible && b.active && b.getMessage().getString().equals(label)).findFirst()
                .orElseThrow(()->new AssertionError("Missing button "+label));
            button.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
        });
    }

    @Override public void runTest(ClientGameTestContext c) {
        int scale=c.computeOnClient(mc->mc.options.guiScale().get());
        try (var world=c.worldBuilder().create()) {
            var host=world.getServer();
            var origin=new BlockPos(24000,110,-20000);
            host.runOnServer(s->TownState.get(s).place(origin));
            host.runCommand("execute as @p run neighbors 11");
            c.waitFor(mc->mc.gui.screen() instanceof MarketDirectoryScreen);
            c.waitTicks(10);
            c.takeScreenshot("directory");
            click(c,"Friends");
            click(c,"Find Freya Finch");
            if (!c.computeOnClient(mc->mc.gui.screen().getNarrationMessage().getString().contains("Freya Finch")))
                throw new AssertionError("Follow a neighbor");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("baker"));
            click(c,"Work");
            if (!c.computeOnClient(mc->mc.gui.screen().getNarrationMessage().getString().contains("Alaric Finch")))
                throw new AssertionError("Find by job");
            c.runOnClient(mc->{mc.options.guiScale().set(4);mc.resizeGui();});
            c.waitTicks(6);
            c.takeScreenshot("directory_compact");
            click(c,"News");
            c.waitTicks(3);
            c.takeScreenshot("directory_news");
            click(c,"Pin work post");
            c.waitTicks(6);
            c.takeScreenshot("directory_pin");
            host.runCommand("execute as @p run neighbors 16");
            c.waitFor(mc->mc.gui.screen() instanceof MarketDirectoryScreen);
            click(c,"Clear pin");
            for (String model:new String[]{"baker_book","gatehouse","orrery","pylon","directory"}) {
                host.runOnServer(s->{
                    var player=s.getPlayerList().getPlayers().getFirst();
                    var level=player.level();
                    var pos=player.blockPosition().above(4);
                    level.setBlockAndUpdate(pos.below(),net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
                    var id=io.github.jimbozoomer.jugcraft.Jugcraft.id("market_"+model);
                    var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(id);
                    level.setBlockAndUpdate(pos,block.defaultBlockState());
                    level.getBlockState(pos).useWithoutItem(level,player,new net.minecraft.world.phys.BlockHitResult(
                        net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false));
                });
                if (!model.equals("directory")) {
                    c.waitForScreen(GuideAtlas.class);
                    c.waitTicks(3);
                    c.takeScreenshot("study_"+model);
                    c.runOnClient(mc->{
                        var map=(GuideAtlas)mc.gui.screen();
                        if (!map.currentTree().equals("desk_study") || !map.activate("step_3"))
                            throw new AssertionError("Desk did not open all four study steps");
                    });
                    c.waitTicks(3);
                    c.takeScreenshot("study_"+model+"_second");
                    c.runOnClient(mc->{
                        if (!((GuideAtlas)mc.gui.screen()).activate("neighbors")) throw new AssertionError("Directory link missing");
                    });
                }
                c.waitFor(mc->mc.gui.screen() instanceof MarketDirectoryScreen);
                click(c,"×");
            }
            host.runOnServer(s->{
                if (s.overworld().hasChunkAt(origin.offset(41,1,88))) throw new AssertionError("Post lookup loaded the bakery");
            });
        } finally {
            c.runOnClient(mc->{mc.options.guiScale().set(scale);mc.resizeGui();});
        }
    }
}
