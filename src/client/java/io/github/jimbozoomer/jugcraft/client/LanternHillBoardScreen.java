package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.snowmobile.HillSleds;
import io.github.jimbozoomer.jugcraft.snowmobile.LanternHillBoard;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A slate timing board. The race clock stays on the server while a visitor reads the snapshot. */
public final class LanternHillBoardScreen extends Screen {
    private static final int WOOD = 0xff674635, WOOD_EDGE = 0xff392b26, BRASS = 0xffd9ae68,
            CHALK = 0xfffff1d1, MUTED = 0xffa8bbb0, RULE = 0xff475851;
    private static final Component[] LINES = {Component.translatable("route.jugcraft.lantern_hill.hairpin"),
            Component.translatable("route.jugcraft.lantern_hill.tunnel")};
    private static final Component OPEN = Component.translatable("screen.jugcraft.lantern_hill.unclaimed");
    private final LanternHillBoard.View view;
    private final List<ItemStack> sleds = List.of(new ItemStack(HillSleds.RUNNER_ITEM),
            new ItemStack(HillSleds.TOBOGGAN_ITEM), new ItemStack(HillSleds.KICKSLED_ITEM));
    private int left, top, boardWidth, boardHeight, rowHeight;

    private LanternHillBoardScreen(LanternHillBoard.View view) {
        super(Component.translatable("block.jugcraft.lantern_hill_record_board"));
        this.view = view;
    }
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(LanternHillBoard.View.TYPE, (v,ctx) -> {
            var mc = ctx.client();
            if (mc.level != null && mc.player != null) mc.gui.setScreen(new LanternHillBoardScreen(v));
        });
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override protected void init() {
        boardWidth = Math.min(366,width-10);
        rowHeight = Math.min(34, Math.max(20,(height-62)/3));
        boardHeight = 50+3*rowHeight;
        left = (width-boardWidth)/2;
        top = (height-boardHeight)/2;
        addRenderableWidget(new Close(left+boardWidth-23,top+8));
    }
    @Override public Component getNarrationMessage() {
        var text = getTitle().copy();
        for (int row=0;row<3;row++) {
            text.append(". ").append(sleds.get(row).getHoverName());
            for (int col=0;col<2;col++) {
                var entry = view.cell(row,col);
                text.append(". ").append(LINES[col]).append(" ");
                if (entry.ticks() == 0) text.append(OPEN);
                else text.append(entry.time()).append(" ").append(entry.holder());
            }
        }
        return text;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xac111917);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial) {
        int right=left+boardWidth, bottom=top+boardHeight;
        g.fill(left+2,top+3,right+2,bottom+3,0x66090908);
        g.fill(left,top,right,bottom,WOOD_EDGE);
        g.fill(left+1,top+1,right-1,bottom-1,WOOD);
        g.fill(left+2,top+2,right-2,top+3,0xffa47850);
        g.fill(left+4,top+4,right-4,bottom-4,0xff1f302d);
        g.fill(left+5,top+5,right-5,top+29,0xff293c35);
        g.fill(left+5,top+28,right-5,top+29,BRASS);
        drawLamp(g,left+10,top+8);
        fitted(g,getTitle(),left+26,top+12,boardWidth-53,CHALK);
        int start=left+6, usable=boardWidth-12;
        int firstWidth = usable*37/100;
        int lastWidth = (usable-firstWidth)/2;
        int c1=start+firstWidth, c2=c1+lastWidth;
        int heading=top+34, y0=top+45;
        fitted(g,Component.translatable("screen.jugcraft.lantern_hill.sled"),start+6,heading,firstWidth-11,MUTED);
        g.fill(c1+4,heading+2,c1+7,heading+7,0xffd97860);
        g.fill(c2+4,heading+2,c2+7,heading+7,0xff76bac8);
        fitted(g,LINES[0],c1+10,heading,lastWidth-12,CHALK);
        fitted(g,LINES[1],c2+10,heading,lastWidth-12,CHALK);
        for (int row=0;row<3;row++) {
            int y=y0+row*rowHeight;
            if (row%2==0) g.fill(start,y,right-6,y+rowHeight,0xff283934);
            g.fill(start,y,right-6,y+1,RULE);
            int labelX=start+5;
            if (firstWidth>=85) {
                g.item(sleds.get(row),start+5,y+(rowHeight-16)/2);
                labelX+=20;
            }
            var words=font.split(sleds.get(row).getHoverName(), Math.max(16,c1-labelX-3));
            int count=Math.min(2,words.size());
            for (int line=0;line<count;line++) g.text(font,words.get(line),labelX,y+(rowHeight-count*9)/2+line*9,CHALK,false);
            for (int col=0;col<2;col++) {
                int x=col==0?c1:c2;
                g.fill(x,y,x+1,y+rowHeight,RULE);
                var record=view.cell(row,col);
                if (record.ticks()==0) fitted(g,OPEN,x+6,y+(rowHeight-8)/2,lastWidth-9,MUTED);
                else {
                    int textY=y+(rowHeight-19)/2;
                    g.text(font,record.time(),x+6,textY,BRASS,false);
                    fitted(g,Component.literal(record.holder()),x+6,textY+11,lastWidth-9,CHALK);
                }
            }
        }
        for (int x:new int[]{left+1,right-3}) for (int y:new int[]{top+1,bottom-3}) g.fill(x,y,x+2,y+2,BRASS);
        super.extractRenderState(g,mx,my,partial);
    }
    private void fitted(GuiGraphicsExtractor g,Component label,int x,int y,int space,int colour) {
        g.text(font,font.plainSubstrByWidth(label.getString(),Math.max(0,space)),x,y,colour,false);
    }
    private static void drawLamp(GuiGraphicsExtractor g,int x,int y) {
        g.outline(x+3,y,5,4,BRASS);
        g.fill(x,y+4,x+11,y+6,WOOD_EDGE);
        g.fill(x+1,y+6,x+10,y+12,BRASS);
        g.fill(x+3,y+6,x+8,y+11,0xffffdf89);
        g.fill(x+5,y+6,x+6,y+12,0xff795b3d);
        g.fill(x,y+12,x+11,y+14,WOOD_EDGE);
    }
    private final class Close extends Button {
        Close(int x,int y) { super(x,y,15,14,Component.translatable("gui.done"),b -> LanternHillBoardScreen.this.onClose(),DEFAULT_NARRATION); }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int x=getX(), y=getY(), colour=isHoveredOrFocused()?CHALK:BRASS;
            g.outline(x,y,getWidth(),getHeight(),isHoveredOrFocused()?BRASS:RULE);
            for (int i=0;i<5;i++) {
                g.fill(x+5+i,y+4+i,x+6+i,y+5+i,colour);
                g.fill(x+9-i,y+4+i,x+10-i,y+5+i,colour);
            }
        }
    }
}

