package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.FluidWorkshopMenu;
import io.github.jimbozoomer.jugcraft.juganism.GaugeDropper;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Map the visible gauges to the same logical ports used by the server. */
abstract class GaugeScreen<T extends net.minecraft.world.inventory.AbstractContainerMenu> extends AbstractContainerScreen<T> {
    GaugeScreen(T menu, Inventory player, Component title, int width, int height) {
        super(menu, player, title, width, height);
    }

    abstract int[] gaugeCenters();
    int fillButton() { return FluidWorkshopMenu.FILL; }
    int firstGauge() { return 0; }
    int gaugeTop() { return 28; }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        double y = event.y() - topPos - gaugeTop();
        if (y >= 0 && y < 58 && (event.button() == 0 || event.button() == 1)
                && menu.getCarried().getItem() instanceof GaugeDropper && minecraft.gameMode != null) {
            int[] centers = gaugeCenters();
            for (int i = firstGauge(); i < centers.length; i++) {
                double dx = event.x() - leftPos - centers[i];
                if (dx >= -8 && dx < 8) {
                    int action = event.button() == 0 ? FluidWorkshopMenu.DRAW : fillButton();
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action + i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, twice);
    }
}
