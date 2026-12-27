package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import static io.github.jimbozoomer.jugcraft.client.BookArt.*;

/** Available on Contents without changing the reader's chapter or shortcut bindings. */
final class GuideControls extends Screen {
    private record Topic(String title,String icon,List<String> lines) {}
    private static final List<Topic> TOPICS=List.of(
        new Topic("Tree map","minecraft:compass",List.of(
            "Tab and arrows","Switch between the chapter list and the map. Arrows select a chapter or nearby item. Enter opens it.",
            "Ctrl + F","Search chapter and item titles across all trees. Press Enter to jump to the match.",
            "Space","Trace the selected branch. Press again to clear the trace.",
            "Home and + / -","Fit the whole tree or zoom in and out. Backspace returns to the previous tree. H shows map help.")),
        new Topic("Reading","minecraft:book",List.of(
            "Tab or Shift + Tab","Move through controls. Press Enter or Space to use a button.",
            "Left and Right","Turn through chapters. Page Up and Page Down scroll a reading.",
            "Alt + Left or Right","Go back or forward through visited readings, including the topic and scroll position. Opening a different link starts a new trail.",
            "Backspace","Return to the previous reading or map. F6 refreshes the main guide.")),
        new Topic("Search","minecraft:spyglass",List.of(
            "Ctrl + F","Select the search box in Search guides, Find items or the recipe browser. Type to replace the query.",
            "Up and Down","Preview a result while typing. Page Up and Page Down turn through matches.",
            "Enter","In Search guides, open the result. In Find items, enter the notes. In the recipe browser, focus the main action and check it before pressing again.")),
        new Topic("Find items","minecraft:raw_gold",List.of(
            "F6","Switch between the result and its notes. In the notes, use Up and Down to move through text and links.",
            "Page Up or Page Down","Scroll the notes when reading. Home and End jump to the first and last entry.",
            "Left or Backspace","Left returns to the item. Backspace outside a search box returns to the previous screen.")),
        new Topic("Projects","minecraft:crafting_table",List.of(
            "Quest paths","Select a step on the map and press Enter to view its requirements. Pin it to track it while you play.",
            "First builds","Page Up and Page Down turn the right page. Home and End jump to the first and last sheet. Choose a material to find sources.",
            "Build list","Use F6 to switch sides. Page Up and Page Down browse the active list. Backspace outside text fields goes back.")),
        new Topic("Stamps","minecraft:map",List.of(
            "Arrow keys","Move through your prints. Home and End jump to the first and last stamp.",
            "Tab","Move to the title controls or View path. Earn a print by finishing all objectives on its path.",
            "Backspace","Return to your quests. Your worn title stays equipped until you remove it or select another.")));
    private final Screen parent;
    private int page,x,y,w,h,l,r,span;
    private ComposerScroll text;
    GuideControls(Screen parent){super(Component.literal("Keyboard controls"));this.parent=parent;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    private void turn(int i){page=Math.clamp(i,0,TOPICS.size()-1);rebuildWidgets();}
    @Override protected void init(){
        AtlasArt.prepare();
        w=Math.min(width-12,620);h=Math.min(height-12,360);
        x=(width-w)/2;y=(height-h)/2;l=x+18;r=x+w/2+14;span=w/2-33;
        int step=(h-85)/TOPICS.size();
        for(int i=0;i<TOPICS.size();i++){
            int n=i;
            var t=TOPICS.get(i);
            var b=addRenderableWidget(new Tab(l,y+44+i*step,span,step-2,Component.literal(t.title),Component.empty(),
                    t.icon,page==i,true,unused->turn(n)));
            if(page==i)setFocused(b);
        }
        addRenderableWidget(new Tab(l,y+h-35,span,18,Component.literal(parent instanceof GuideAtlas ? "Back to map" : "Back to contents"),Component.empty(),"",false,true,b->onClose()));
        text=addRenderableWidget(new ComposerScroll(minecraft,r,y+44,span,h-82,unused->{}));
        int at=0, lineNumber=0;
        for(String line:TOPICS.get(page).lines) {
            boolean heading=lineNumber++%2==0;
            var p=new Paragraph(Component.literal(line),font,span-10,heading?0xff80e5ec:0xffe2e7f1);
            p.setX(r);
            at+=text.add(p,at).getHeight()+(heading?1:9);
        }
        text.arrange(0);
        for(int sign:new int[]{-1,1}){
            String name=sign<0?"Up":"Down";
            var button=addRenderableWidget(new Tab(sign<0?r:r+span/2+1,y+h-35,span/2-1,18,
                    Component.literal(name),Component.empty(),"",false,true,b->scroll(sign)));
            button.setTooltip(Tooltip.create(Component.literal("Page "+name)));
        }
    }
    private void scroll(int sign){text.setScrollAmount(text.scrollAmount()+sign*(text.getHeight()-14));}
    @Override public boolean keyPressed(KeyEvent e){
        switch(e.input()){
            case InputConstants.KEY_LEFT -> turn(page-1);
            case InputConstants.KEY_RIGHT -> turn(page+1);
            case InputConstants.KEY_PAGEUP -> scroll(-1);
            case InputConstants.KEY_PAGEDOWN -> scroll(1);
            case InputConstants.KEY_BACKSPACE -> onClose();
            default -> {return super.keyPressed(e);}
        }
        return true;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        FieldTrees.panel(parent,g,width,height,x,y,w,h,35,40);
        g.text(font,fit(font,"Keyboard controls",span),l,y+14,0xffe2e7f1,false);
        g.text(font,TOPICS.get(page).title,r,y+14,0xff80e5ec,false);
    }
}
