package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas.Page;
import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The Long Night. The page data lives in the jar. Only the reader's advancement counts cross the wire. */
public final class BlackpineAtlasScreen extends Screen {
    private static final int PINE=0xff30505b, GOLD=0xffedba64, PAPER=0xff202936,
        IVORY=0xfff4f6fa, INK=0xffeff3fa, MUTED=0xffbac6d7, BERRY=0xff83e9e9;
    private final BlackpineAtlas.Contents data=BlackpineAtlas.contents();
    private final BlackpineAtlas.Read personal;
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final Map<String,Page> goods=new HashMap<>();
    private final List<Page> matches=new ArrayList<>();
    private final ArrayList<Key> rows=new ArrayList<>(),slots=new ArrayList<>();
    private final Deque<Bookmark> history=new ArrayDeque<>();
    private record Bookmark(int tab,String query,Page page) {}
    private Page page;
    private int tab,first,capacity,paragraph,x,y,w,h,left,rx,rw,top,foot;
    private String query="";
    private EditBox search;
    private Key prev,next,trail,more,back,related;
    private int finished;

    private BlackpineAtlasScreen(BlackpineAtlas.Read personal) {
        super(Component.literal("The Long Night"));
        this.personal=personal;
        page=data.stops().get(personal.page());
        for(var p:data.goods())goods.put(p.icon(),p);
        for(int i=0;i<data.goals().size();i++)if(personal.counts().get(i)>=data.goals().get(i).count())finished++;
    }

    private Screen parent;

    static BlackpineAtlasScreen fromIndex(Screen parent, Page page, List<Integer> counts) {
        var screen = new BlackpineAtlasScreen(new BlackpineAtlas.Read(0, counts));
        screen.parent = parent;
        screen.tab = page.goal() != null ? 2 : screen.data.goods().contains(page) ? 1 : 0;
        screen.page = page;
        return screen;
    }

    @Override public void onClose() {
        if (parent != null) minecraft.gui.setScreen(parent);
        else super.onClose();
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BlackpineAtlas.Read.TYPE,(read,ctx)->{
            var mc=ctx.client();
            if(mc.level==null || mc.player==null)return;
            FieldJournalClient.readHollow(read.counts());
            GuideAtlas.show(null,"blackpine",BlackpineAtlas.contents().stops().get(read.page()).trail());
        });
    }

    @Override public boolean isPauseScreen() { return false; }
    private ItemStack icon(String id) {
        return icons.computeIfAbsent(id,k->BuiltInRegistries.ITEM.getValue(Identifier.parse(k)).getDefaultInstance());
    }
    private String title(Page p) {
        if(p.goal()!=null)return Component.translatable(p.title()).getString();
        return p.title().isEmpty()?icon(p.icon()).getHoverName().getString():p.title();
    }
    private String note(Page p) {
        return p.goal()==null?p.note():Component.translatable(p.note()).getString();
    }
    private List<Page> chapter() {
        return switch(tab){case 1->data.goods();case 2->data.goals();default->data.stops();};
    }
    private int progress(Page p) {return personal.counts().get(data.goals().indexOf(p));}
    private String group(Page p) {
        if(p.goal()==null)return p.group();
        int n=progress(p);
        return n<0?"Unavailable":n>=p.count()?"Complete":n+" / "+p.count()+" collected";
    }

    @Override protected void init() {
        AtlasArt.prepare();
        w=Math.min(506,width-8);
        h=Math.min(294,height-8);
        x=(width-w)/2;y=(height-h)/2;
        left=w<400?Math.max(100,w/3):164;
        rx=x+left+12;rw=x+w-10-rx;
        top=y+30;foot=y+h-24;
        capacity=Math.max(1,(foot-top-25)/22);
        rows.clear();slots.clear();
        key(x+w-24,y+5,17,17,"×",this::onClose);
        int span=(w-36)/3;
        String[] names={"Landmarks","Finds","Progress "+finished+"/"+data.goals().size()};
        for(int i=0;i<3;i++){
            int index=i;
            key(x+6+i*span,y+5,span-2,17,names[i],()->{
                if(tab==index)return;
                history.clear();
                jump(index,"",null);
            }).chapter=i;
        }
        search=addRenderableWidget(new EditBox(font,x+8,top+2,left-10,17,Component.literal("Search this chapter")));
        search.setHint(Component.literal("Search"));
        search.setMaxLength(48);
        search.setValue(query);
        search.setResponder(s->{query=s;paragraph=0;first=0;filter();});
        for(int i=0;i<capacity;i++){
            int slot=i;
            var row=key(x+7,top+24+i*22,left-8,21,"",()->{page=matches.get(first+slot);paragraph=0;refresh();});
            row.row=i;
            rows.add(row);
        }
        prev=key(x+7,foot,21,17,"<",()->turn(-1));
        next=key(x+left-22,foot,21,17,">",()->turn(1));
        back=key(rx,foot,45,17,"Back",()->{
            var previous=history.pop();
            jump(previous.tab,previous.query,previous.page);
        });
        trail=key(rx+48,foot,rw-48,17,"",()->{
            if(minecraft.player==null || page==null || page.trail().isEmpty())return;
            if(!minecraft.level.dimension().equals(Krampus.HOLLOW)){
                follow(goods.get("jugcraft:krampus_crossing_bell"));
                return;
            }
            minecraft.player.connection.sendCommand("krampus trail "+page.trail());
            minecraft.gui.setScreen(null);
        });
        related=key(rx+rw-69,top+27,69,15,"View item",()->{
            if(tab==1)data.stops().stream().filter(p->p.trail().equals(page.trail())).findFirst().ifPresent(this::follow);
            else follow(goods.get(page.icon()));
        });
        more=key(rx+rw-42,top+27,42,15,"More",()->{paragraph+=lines();refresh();});
        for(int i=0;i<9;i++){
            int cell=i;
            var slot=key(rx+i%3*19,foot-61+i/3*19,18,18,"",()->follow(goods.get(page.cells().get(cell))));
            slot.cell=i;slots.add(slot);
        }
        filter();
    }

    private Key key(int x,int y,int w,int h,String label,Runnable action) {
        return addRenderableWidget(new Key(x,y,w,h,label,action));
    }

    private void follow(Page target) {
        if(target==null || target==page)return;
        if(history.size()>=32)history.removeLast();
        history.push(new Bookmark(tab,query,page));
        jump(data.stops().contains(target)?0:1,"",target);
    }
    private void jump(int index,String text,Page target) {
        tab=index;query=text;first=paragraph=0;
        search.setValue(text);
        search.setFocused(false);
        page=target;
        filter();
    }
    private void filter() {
        String needle=query.strip().toLowerCase(Locale.ROOT);
        matches.clear();
        for(var p:chapter())if(needle.isEmpty() || (title(p)+" "+group(p)+" "+p.trail()+" "+note(p))
            .toLowerCase(Locale.ROOT).contains(needle))matches.add(p);
        if(!matches.contains(page))page=matches.isEmpty()?null:matches.getFirst();
        first=Math.max(0,matches.indexOf(page))/capacity*capacity;
        refresh();
    }
    private void turn(int delta) {
        int start=first+delta*capacity;
        if(start<0 || start>=matches.size())return;
        first=start;page=matches.get(first);paragraph=0;refresh();
    }
    private boolean recipe() {return page!=null && page.cells()!=null && !page.cells().isEmpty();}
    private int lines() {return Math.max(1,(foot-top-49-(recipe()?64:tab==0?15:0))/11);}
    private int textWidth() {return rw-6;}
    private void refresh() {
        prev.active=first>0;
        next.active=first+capacity<matches.size();
        back.visible=back.active=!history.isEmpty();
        trail.visible=trail.active=page!=null && !page.trail().isEmpty();
        if(trail.visible)trail.setMessage(Component.literal(minecraft.level.dimension().equals(Krampus.HOLLOW)
            ?"Trail to "+page.trail():"How to enter"));
        if(page!=null){
            int length=font.split(Component.literal(note(page)),textWidth()).size();
            if(paragraph>=length)paragraph=0;
            more.visible=more.active=length>lines();
            more.setMessage(Component.literal(paragraph+lines()>=length?"Top":"More"));
        }else more.visible=more.active=false;
        related.visible=related.active=page!=null && (tab==1?!page.trail().isEmpty():goods.containsKey(page.icon()));
        related.setMessage(Component.literal(tab==1?"Landmark":"View item"));
        related.setX(rx+rw-69-(more.visible?45:0));
        for(var row:rows){
            row.visible=row.active=first+row.row<matches.size();
            if(row.visible){
                var p=matches.get(first+row.row);
                row.setMessage(Component.literal(title(p)));
                row.setTooltip(Tooltip.create(Component.literal(title(p)+" • "+group(p))));
            }
        }
        for(var slot:slots){
            slot.visible=recipe();
            slot.active=false;
            slot.setTooltip(null);
            if(!slot.visible)continue;
            String id=page.cells().get(slot.cell);
            if(id.isEmpty())continue;
            slot.active=goods.containsKey(id) && goods.get(id)!=page;
            slot.setMessage(icon(id).getHoverName());
            slot.setTooltip(Tooltip.create(icon(id).getHoverName()));
        }
    }

    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return super.mouseScrolled(mx,my,dx,dy);
        if(mx>=rx && more.visible){
            paragraph=Math.max(0,paragraph+(dy>0?-lines():lines()));
            refresh();
        }else turn(dy>0?-1:1);
        return true;
    }

    private String fit(String text,int limit){
        return font.width(text)<=limit?text:font.plainSubstrByWidth(text,Math.max(0,limit-7))+"…";
    }
    private void label(GuiGraphicsExtractor g,String text,int a,int b,int color,int limit){
        g.text(font,fit(text,limit),a,b,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x99101621);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        FieldTrees.panel(parent,g,width,height,x,y,w,h,27,27);
        g.fill(x+left+5,top-2,x+w-5,foot-4,PAPER);
        g.fill(x+left+5,top-2,x+left+7,foot-4,GOLD);
        String range=matches.isEmpty()?"0":(first+1)+"–"+Math.min(matches.size(),first+capacity);
        g.text(font,range,x+(left-font.width(range))/2,foot+5,IVORY,false);
        if(page==null)g.text(font,"No matches",rx+6,top+12,INK,false);
        else{
            g.fill(rx,top+4,rx+36,top+40,PINE);
            g.pose().pushMatrix();
            g.pose().translate(rx+2,top+6);
            g.pose().scale(2,2);
            g.item(icon(page.icon()),0,0);
            g.pose().popMatrix();
            label(g,title(page),rx+42,top+7,INK,rw-43);
            label(g,group(page),rx+42,top+19,BERRY,rw-43);
            var text=font.split(Component.literal(note(page)),textWidth());
            for(int i=paragraph;i<Math.min(text.size(),paragraph+lines());i++)
                g.text(font,text.get(i),rx+3,top+45+(i-paragraph)*11,INK,false);
            if(recipe()){
                label(g,"Crafting   ×"+page.count(),rx+64,foot-57,INK,rw-67);
                String hint="Hover for materials. Gold edges link to other entries.";
                for(var slot:slots)if(slot.isHovered() && !page.cells().get(slot.cell).isEmpty())
                    hint=icon(page.cells().get(slot.cell)).getHoverName().getString();
                int sy=foot-42;
                for(var line:font.split(Component.literal(hint),rw-67)){
                    if(sy>foot-15)break;
                    g.text(font,line,rx+64,sy,MUTED,false);sy+=10;
                }
            }else if(tab==0){
                label(g,"THE LONG NIGHT    /    "+(data.stops().indexOf(page)+1)+" of 8",rx+3,foot-16,MUTED,rw-6);
            }
        }
        super.extractRenderState(g,mx,my,delta);
    }

    private final class Key extends Button {
        int chapter=-1,row=-1,cell=-1;
        Key(int x,int y,int w,int h,String name,Runnable action) {
            super(x,y,w,h,Component.literal(name),b->action.run(),DEFAULT_NARRATION);
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int a=getX(),b=getY(),w=getWidth(),h=getHeight();
            boolean hover=isHoveredOrFocused();
            if(cell>=0){
                String id=page.cells().get(cell);
                g.fill(a,b,a+w,b+h,active?PINE:0xff3b4656);
                if(active)g.outline(a,b,w,h,hover?IVORY:GOLD);
                if(!id.isEmpty())g.item(icon(id),a+1,b+1);
                return;
            }
            if(row>=0){
                var p=matches.get(first+row);
                boolean chosen=p==page;
                g.fill(a,b,a+w,b+h,chosen?GOLD:hover?PINE:0xff303c40);
                g.item(icon(p.icon()),a+2,b+2);
                label(g,title(p),a+21,b+6,chosen?PAPER:IVORY,w-24);
                if(p.goal()!=null && progress(p)>=p.count())g.fill(a,b,a+2,b+h,0xff7cc8a3);
                return;
            }
            boolean selected=chapter==tab;
            int bg=!active?0xff434649:selected?GOLD:hover?0xff446679:PINE;
            g.fill(a,b,a+w,b+h,bg);
            String label=fit(getMessage().getString(),w-5);
            g.text(font,label,a+(w-font.width(label))/2,b+(h-8)/2,selected?PAPER:IVORY,false);
        }
    }
}
