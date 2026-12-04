package io.github.jimbozoomer.jugcraft.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Search filters live beside the slots, so the hotbar and the original tabs stay accessible. */
public final class CatalogButton extends AbstractWidget {
    private final BooleanSupplier selected;
    private final Runnable choose;
    private final ItemStack icon;

    public CatalogButton(int x, int y, int width, CreativeCatalog.Group group, BooleanSupplier selected, Runnable choose) {
        super(x,y,width,18,Component.literal(group.title));
        this.selected = selected;
        this.choose = choose;
        icon = new ItemStack(group.icon);
        setTooltip(Tooltip.create(Component.literal(group == CreativeCatalog.Group.ALL
                ? "Search everything. Try sofa, rug, fridge or words in any order."
                : "Search " + group.title + ". Choose All to clear the filter.")));
    }

    @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float tick) {
        var font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth();
        boolean on = selected.getAsBoolean();
        g.fill(x,y,x+w,y+18,0xff1c2028);
        g.fill(x+1,y+1,x+w-1,y+17,on ? 0xff285866 : isHoveredOrFocused() ? 0xff465160 : 0xff303742);
        if (on) g.fill(x,y+1,x+2,y+17,0xffffd884);
        int label = x+4;
        if (w >= 78) {
            g.item(icon,x+4,y+1);
            label = x+24;
        }
        g.text(font,getMessage(),label,y+5,on ? 0xffffdf98 : 0xfff2f3f5,false);
    }

    @Override public void onClick(MouseButtonEvent event, boolean doubleClick) { choose.run(); }
    @Override public boolean keyPressed(KeyEvent event) {
        if (!active || !visible || !event.isSelection()) return false;
        choose.run();
        return true;
    }
    @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
}
