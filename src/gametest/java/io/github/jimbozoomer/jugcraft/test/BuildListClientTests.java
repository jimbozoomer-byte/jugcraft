package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class BuildListClientTests implements FabricClientGameTest {
    private void press(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.visible && b.active && (text.endsWith(" ") ? b.getMessage().getString().startsWith(text) : b.getMessage().getString().equals(text))).findFirst()
                .orElseThrow(() -> new AssertionError("Missing button " + text + " on " + mc.gui.screen()))
                .onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)));
    }
    private void openFactory(ClientGameTestContext c) {
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.visible && b.active && b.getMessage().getString().startsWith("Factory"))
                .findFirst().orElseThrow().onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0)));
    }
    private void await(ClientGameTestContext c, String text) {
        c.waitFor(mc -> mc.gui.screen().children().stream().anyMatch(w -> w instanceof Button b
                && b.visible && b.active && b.getMessage().getString().equals(text)));
    }
    private void find(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
    }
    private void shot(ClientGameTestContext c, String name) { c.waitTicks(4); c.takeScreenshot("build_" + name); }
    private void close(ClientGameTestContext c) { c.runOnClient(mc -> mc.gui.screen().onClose()); }

    private void label(ClientGameTestContext c,String prefix) {
        c.waitFor(mc->mc.gui.screen()!=null && mc.gui.screen().children().stream().anyMatch(w->w instanceof Button b
                && b.visible && b.getMessage().getString().startsWith(prefix)));
    }
    private void open(ClientGameTestContext c) {
        QuestReview.open(c);
        QuestReview.node(c,"build");
    }
    @Override public void runTest(ClientGameTestContext c) {
        try (var session = c.worldBuilder().adjustSettings(s -> {
            for (var p : s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            session.getConnection().waitForChunksRender();
            var host = session.getServer();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            c.runOnClient(mc->BuildListAllocationChecks.verify());
            host.runCommand("clear @p");
            for(String id:java.util.List.of("ladder","stick","oak_planks","crafting_table"))
                host.runCommand("recipe give @p minecraft:"+id);
            c.waitTicks(145);
            open(c);
            await(c,"Build a list");
            shot(c,"book");
            find(c,"ladder");
            press(c,"3 × Ladder");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).filter(w->w.getValue().equals("1")).findFirst().orElseThrow().setValue("10"));
            shot(c,"ladder");
            press(c,"Build a list");
            label(c,"Need 28  Stick");
            press(c,"› 28 Stick");
            find(c,"minecraft:stick");
            press(c,"4 × Stick");
            press(c,"Use this recipe");
            press(c,"› 14 ");
            find(c,"minecraft:oak_planks");
            press(c,"4 × Oak Planks");
            press(c,"Use this recipe");
            label(c,"Need 4  ");
            press(c,"Up");
            press(c,"Up");
            press(c,"Grid");
            shot(c,"grid");
            press(c,"Parts");
            openFactory(c);
            c.waitForScreen(FactoryPlanScreen.class);
            press(c,"Use stock");
            c.waitForScreen(FactoryStockScreen.class);
            find(c,"2");
            press(c,"Use available");
            shot(c,"assign");
            press(c,"Apply");
            press(c,"Balance");
            shot(c,"balance");
            press(c,"Back");
            c.waitForScreen(BuildListScreen.class);
            press(c,"Pin supplies");
            shot(c,"nested");
            close(c);
            c.runOnClient(mc->mc.gui.setScreen(null));
            host.runCommand("give @p minecraft:oak_log 2");
            c.waitTicks(25);
            shot(c,"hud");
            open(c);
            label(c,"Need 2  ");
            openFactory(c);
            c.waitForScreen(net.minecraft.client.gui.screens.ConfirmScreen.class);
            press(c,"Keep old order");
            c.waitForScreen(FactoryPlanScreen.class);
            press(c,"Back");
            openFactory(c);
            c.waitForScreen(net.minecraft.client.gui.screens.ConfirmScreen.class);
            press(c,"Use new list");
            c.waitForScreen(FactoryPlanScreen.class);
            shot(c,"new_order");
            press(c,"Back");
            host.runCommand("give @p minecraft:birch_planks 6");
            label(c,"Ready  ");
            shot(c,"packed");
            press(c,"Clear");
            await(c,"Yes");
            press(c,"Browse");
            find(c,"stick");
            press(c,"Makes");
            shot(c,"uses");
            while(!c.computeOnClient(mc->mc.gui.screen().children().stream().anyMatch(w->w instanceof Button b
                    && b.visible && b.getMessage().getString().equals("3 × Ladder"))))press(c,">");
            press(c,"3 × Ladder");
            press(c,"Replace list");
            await(c,"Replace now?");
            press(c,"Current list");
            press(c,"Unpin supplies");
            host.runCommand("recipe take @p minecraft:oak_planks");
            label(c,"Need 8  ");
            host.runCommand("recipe take @p minecraft:ladder");
            await(c,"Back to book");
            close(c);
            close(c);
            if (io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("machines")) {
                for (String id : java.util.List.of("juganism/energized_smelter", "juganism/factory/basic/smelting",
                        "jimtafacts_industry/jimta_electric_furnace_restore",
                        "jimtafacts_industry/jimta_electric_furnace_housing", "jimtafacts_industry/jimta_integration_table_housing"))
                    host.runCommand("recipe give @p jugcraft:" + id);
                c.waitTicks(12);
                c.runOnClient(mc -> BuildListAllocationChecks.verifyStations(mc.player));
            }
        }
    }
}
