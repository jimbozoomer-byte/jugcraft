package io.github.jimbozoomer.jugcraft.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Small, keyboard-accessible controls shared by the survey and timing panels. */
final class RaceButton extends Button {
    private final int accent;
    private final BooleanSupplier selected;

    RaceButton(int x,int y,int w,int h,String label,int accent,BooleanSupplier selected,Runnable click) {
        super(x,y,w,h,Component.literal(label),b->click.run(),DEFAULT_NARRATION);
        this.accent=accent;
        this.selected=selected;
    }

    @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int x=getX(),y=getY(),w=getWidth(),h=getHeight();
        boolean focus=active && isHoveredOrFocused();
        boolean chosen=active && selected.getAsBoolean();
        int ink=!active?0xff76909f:chosen?0xff071925:focus?accent:0xffedf9ff;
        int fill=!active?0xff11232f:chosen?accent:focus?0xff21475b:0xff1b3647;
        g.fill(x,y,x+w,y+h,fill);
        g.outline(x,y,w,h,focus?0xffffffff:chosen?accent:active?0xff527183:0xff293f4d);
        var font=Minecraft.getInstance().font;
        String text=font.plainSubstrByWidth(getMessage().getString(),w-4);
        g.text(font,text,x+(w-font.width(text))/2,y+(h-8)/2,ink,false);
    }
}
