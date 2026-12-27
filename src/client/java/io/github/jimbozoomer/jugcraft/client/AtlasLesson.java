package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** A selected lesson with the same clickable junctions as the map. */
final class AtlasLesson extends Screen {
    private final GuideAtlas atlas;
    private final GuideAtlas.Node node;
    private final List<String> paragraphs;
    private final @Nullable Identifier picture;
    private final List<FormattedCharSequence> lines=new ArrayList<>();
    private int left,top,w,h,body,foot,scroll,maxScroll;

    AtlasLesson(GuideAtlas atlas,String id,List<String> paragraphs,@Nullable Identifier picture) {
        super(Component.literal(atlas.tree().nodes.get(id).name));
        this.atlas=atlas;
        this.node=atlas.tree().nodes.get(id);
        this.paragraphs=paragraphs;
        this.picture=picture;
    }

    @Override public boolean isPauseScreen(){ return false; }
    @Override public void onClose(){ minecraft.gui.setScreen(atlas); }
    @Override public Component getNarrationMessage(){
        return title.copy().append(". ").append(String.join(" ",paragraphs));
    }
    @Override protected void init(){
        w=Math.min(296,width-18);
        lines.clear();
        for(var paragraph:paragraphs) {
            if(!lines.isEmpty()) lines.add(FormattedCharSequence.EMPTY);
            lines.addAll(font.split(Component.literal(paragraph),w-26));
        }
        h=Math.min(height-16,Math.max(133,85+lines.size()*11+(picture==null?0:100)));
        left=(width-w)/2;
        top=(height-h)/2;
        body=top+46;
        foot=top+h-27;
        if(picture!=null) body+=Math.min(100,(foot-body)/2);
        maxScroll=Math.max(0,lines.size()-(foot-body-3)/11);
        scroll=Math.min(scroll,maxScroll);
        int x=left+10;
        for(var n:node.parents) {
            addRenderableWidget(new Step(n,x));
            x+=24;
        }
        for(var n:node.children) {
            if(x+24>left+w-75) break;
            addRenderableWidget(new Step(n,x));
            x+=24;
        }
        addRenderableWidget(Button.builder(Component.literal("Map"),b->onClose())
                .bounds(left+w-64,foot,56,19).build());
        if(atlas.currentTree().equals("alchemy")) addRenderableWidget(Button.builder(
                Component.translatable("screen.jugcraft.alchemy.gem_controls"),b->minecraft.gui.setScreen(new GemAbilitiesScreen(this)))
                .bounds(left+w-175,foot,106,19).build());
    }

    private final class Step extends Button {
        final GuideAtlas.Node target;
        Step(GuideAtlas.Node n,int x) {
            super(x,foot-2,22,22,Component.literal(n.name),b->atlas.activate(n.id),DEFAULT_NARRATION);
            target=n;
            setTooltip(Tooltip.create(Component.literal(n.name)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int style=isHovered() || isFocused() ? AtlasArt.FOCUS : target.done ? AtlasArt.DONE : AtlasArt.NORMAL;
            AtlasArt.node(g,target.icon,getX()+11,getY()+11,11,target.shape,style,target.done);
        }
    }
    private void scrollBy(int n){scroll=Math.clamp(scroll+n,0,maxScroll);}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        scrollBy((int)Math.round(-3*dy)); return true;
    }
    @Override public boolean keyPressed(KeyEvent e){
        switch(e.key()) {
            case InputConstants.KEY_PAGEUP -> scrollBy(-Math.max(1,(foot-body)/11));
            case InputConstants.KEY_PAGEDOWN -> scrollBy(Math.max(1,(foot-body)/11));
            case InputConstants.KEY_DOWN -> scrollBy(1);
            case InputConstants.KEY_UP -> scrollBy(-1);
            case InputConstants.KEY_BACKSPACE -> onClose();
            default -> { return super.keyPressed(e); }
        }
        return true;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        atlas.backdrop(g);
        int right=left+w;
        g.fill(left-2,top-2,right+2,top+h+2,0xc60b1019);
        g.fill(left,top,right,top+h,0xf41d2532);
        g.outline(left,top,w,h,0xff758596);
        g.fill(left+1,top+41,right-1,foot-5,0xfe262e3d);
        AtlasArt.node(g,node.icon,left+23,top+21,15,node.shape,AtlasArt.FOCUS,node.done);
        g.text(font,BookArt.fit(font,atlas.tree().title,w-54),left+44,top+10,0xffb8cadb,false);
        g.text(font,BookArt.fit(font,title.getString(),w-54),left+44,top+23,0xfffff0d3,false);
        if(picture!=null) {
            int ph=body-top-50, pw=ph*16/9;
            g.blit(RenderPipelines.GUI_TEXTURED,picture,(width-pw)/2,top+44,0,0,pw,ph,512,288,512,288);
        }
        for(int i=scroll;i<lines.size();i++){
            int y=body+(i-scroll)*11;
            if(y+11>foot-3) break;
            g.text(font,lines.get(i),left+12,y,0xffe6eaf2,false);
        }
        if(maxScroll>0) {
            int range=foot-6-body;
            int length=Math.max(6,range*(lines.size()-maxScroll)/lines.size());
            int y=body+(range-length)*scroll/maxScroll;
            g.fill(right-6,y,right-4,y+length,0xff86d3dc);
        }
    }
}
