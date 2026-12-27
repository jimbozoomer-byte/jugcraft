package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.CatalogButton;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;

public class CreativeCatalogClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().create()) {
            world.getServer().runCommand("gamemode creative @a");
            c.waitTicks(10);
            c.getInput().pressKey(o -> o.keyInventory);
            c.waitForScreen(CreativeModeInventoryScreen.class);
            c.runOnClient(mc -> ((FabricCreativeModeInventoryScreen) mc.gui.screen()).setSelectedTab(
                    CreativeModeTabs.allTabs().stream().filter(t -> t.getType()==CreativeModeTab.Type.SEARCH).findFirst().orElseThrow()));
            c.waitTicks(4);
            choose(c,"Winter");
            c.waitTicks(4);
            c.takeScreenshot("creative_winter");
            choose(c,"Furniture");
            c.getInput().typeChars("sofa cherry");
            c.waitTicks(4);
            c.takeScreenshot("creative_sofa");
            c.runOnClient(mc -> {
                var screen = (CreativeModeInventoryScreen) mc.gui.screen();
                if (screen.getMenu().items.stream().noneMatch(s -> s.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id("crafted_cherry_couch")))))
                    throw new AssertionError("A two-word synonym search should find Cherry Couch");
            });
            choose(c,"Food");
            c.runOnClient(mc -> {
                var screen = (CreativeModeInventoryScreen) mc.gui.screen();
                if (!screen.getMenu().items.isEmpty()) throw new AssertionError("Food filter should hide couches");
            });
            choose(c,"All");
            c.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }

    private static void choose(ClientGameTestContext c,String title) {
        c.runOnClient(mc -> {
            var screen = (CreativeModeInventoryScreen) mc.gui.screen();
            var button = screen.children().stream().filter(CatalogButton.class::isInstance).map(CatalogButton.class::cast)
                    .filter(b -> b.visible && b.getMessage().getString().equals(title)).findFirst().orElseThrow();
            var click = new MouseButtonEvent(button.getX()+5,button.getY()+7,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
            screen.mouseClicked(click,false);
            screen.mouseReleased(click);
        });
    }
}
