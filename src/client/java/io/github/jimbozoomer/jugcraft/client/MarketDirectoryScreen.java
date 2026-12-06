package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.JugcraftTown;
import io.github.jimbozoomer.jugcraft.town.MarketDirectory;
import io.github.jimbozoomer.jugcraft.town.MarketDirectory.Entry;
import io.github.jimbozoomer.jugcraft.town.MarketNeighbors;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;

/** A local directory of public posts. Only the initial list and anonymous delivery receipts come from the server. */
public final class MarketDirectoryScreen extends Screen {
    private static final int INK=0xff392830, FAINT=0xff69524a, PAPER=0xfff6e8c9, BINDING=0xff312331,
        GOLD=0xffedbc68, GREEN=0xff28564c, PALE=0xfffff3d9, LINE=0xffc5a87a;
    private static final String ART="textures/entity/market_neighbors/";
    private static final Identifier STREET=Jugcraft.id(ART+"street.png");
    // One compass line serves both directories. Shop offers keep their own dimension.
    private record Pin(int slot,String trade,net.minecraft.core.BlockPos work,
                       net.minecraft.resources.ResourceKey<Level> dimension) {}
    private static Pin pinned;
    static boolean shopPinned(net.minecraft.core.BlockPos pos) {
        var world=Minecraft.getInstance().level;
        return world!=null && pinned!=null && pinned.slot()==-1 && pinned.dimension()==world.dimension() && pinned.work().equals(pos);
    }
    static void toggleShop(net.minecraft.core.BlockPos pos,String name) {
        var world=Minecraft.getInstance().level;
        if(world!=null) pinned=shopPinned(pos)?null:new Pin(-1,name,pos,world.dimension());
    }
    private final MarketDirectory.View book;
    private final List<Entry> matches=new ArrayList<>();
    private final List<Control> rows=new ArrayList<>();
    private Entry current;
    private Townsfolk portrait;
    private EditBox search;
    private Control track,other,prev,next,clear;
    private String query="";
    private int x,y,w,h,left,first,visible,tab,headline,detailX,detailW,stageW,top,bottom;
    private boolean compact;

    private MarketDirectoryScreen(MarketDirectory.View view) {
        super(Component.literal("Market neighbors"));
        book=view;
        current=find(view.selected());
        matches.addAll(view.people());
    }

    private Entry find(int id) {
        return book.people().stream().filter(e->e.slot()==id).findFirst().orElse(book.people().getFirst());
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MarketDirectory.View.TYPE,(view,ctx)->{
            var mc=ctx.client();
            if (mc.level!=null && mc.player!=null && !view.people().isEmpty()) mc.gui.setScreen(new MarketDirectoryScreen(view));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->pinned=null);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Jugcraft.id("market_directions"),(g,delta)->{
            var mc=Minecraft.getInstance();
            if (pinned==null || mc.level==null || mc.player==null || mc.gui.hud.isHidden() || mc.level.dimension()!=pinned.dimension()) return;
            double dx=pinned.work().getX()+.5-mc.player.getX(),dz=pinned.work().getZ()+.5-mc.player.getZ();
            int distance=(int)Math.round(Math.hypot(dx,dz));
            int rise=pinned.work().getY()-mc.player.blockPosition().getY();
            double turn=net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx,dz))-mc.player.getYRot());
            String dir=Math.abs(turn)<12?"Ahead":Math.abs(turn)>150?"Behind":turn<0?"Left":"Right";
            String aim=distance<=4 ? (Math.abs(rise)<=3?"At the post":Math.abs(rise)+(rise>0?" up":" down"))
                :dir+"  "+distance+" m";
            String label=mc.font.plainSubstrByWidth(aim+"   /   "+pinned.trade(),mc.getWindow().getGuiScaledWidth()-26);
            int a=6,b=7;
            g.fill(a,b,a+mc.font.width(label)+13,b+16,0xe628202a);
            g.fill(a,b,a+2,b+16,GOLD);
            g.text(mc.font,label,a+7,b+4,PALE,false);
        });
    }

    @Override public boolean isPauseScreen() { return false; }
    private boolean tracked() { return pinned!=null && pinned.slot()==current.slot(); }
    private int last() { return Math.max(0,matches.size()-visible); }

    @Override protected void init() {
        w=Math.min(490,width-8);h=Math.min(277,height-8);
        x=(width-w)/2;y=(height-h)/2;
        compact=w<410 || h<218;
        left=compact?Math.max(90,w*30/100):148;
        top=y+29;bottom=y+h-31;
        stageW=Math.min((w-left)*35/100,(bottom-top)*3/4);
        detailX=x+left+stageW+12;
        detailW=x+w-detailX-9;
        visible=Math.max(1,(h-84)/(compact?19:25));
        rows.clear();
        add(new Control(x+w-24,y+5,18,16,"×",()->false,this::onClose));
        clear=add(new Control(x+w-97,y+5,69,16,"Unpin",()->false,()->{pinned=null;refresh();}));
        search=addRenderableWidget(new EditBox(font,x+8,top,left-16,17,Component.literal("Search by name or job")));
        search.setHint(Component.literal("Name or job"));
        search.setMaxLength(48);
        search.setValue(query);
        search.setResponder(this::filter);
        int rowHeight=compact?19:25;
        for (int i=0;i<visible;i++) {
            int index=i;
            var row=add(new Control(x+5,top+22+i*rowHeight,left-10,rowHeight-1,"",
                ()->first+index<matches.size() && matches.get(first+index)==current,()->choose(matches.get(first+index))));
            row.index=i;
            rows.add(row);
        }
        prev=add(new Control(x+7,y+h-23,22,16,"<",()->false,()->scroll(-visible)));
        next=add(new Control(x+left-29,y+h-23,22,16,">",()->false,()->scroll(visible)));
        for (int i=0;i<3;i++) {
            int index=i;
            add(new Control(detailX+i*detailW/3,top,detailW/3-1,17,new String[]{"Work","Friends","News"}[i],
                ()->tab==index,()->{tab=index;refresh();}));
        }
        other=add(new Control(detailX,bottom-16,detailW,16,"",()->false,this::follow));
        track=add(new Control(x+w-95,y+h-24,87,17,"",this::tracked,()->{
            pinned=tracked()?null:new Pin(current.slot(),current.trade(),current.work(),Level.OVERWORLD);
            onClose();
        }));
        filter(query);
        reveal();
    }

    private Control add(Control c) { return addRenderableWidget(c); }

    private void choose(Entry who) {
        current=who;
        portrait=null;
        refresh();
    }

    private void filter(String text) {
        query=text;
        String q=text.strip().toLowerCase(Locale.ROOT);
        matches.clear();
        for (var e:book.people()) if ((e.name()+" "+e.trade()).toLowerCase(Locale.ROOT).contains(q)) matches.add(e);
        first=0;
        if (!matches.isEmpty() && !matches.contains(current)) choose(matches.getFirst());
        refresh();
    }

    private void reveal() {
        first=Math.clamp(matches.indexOf(current)-visible/2,0,last());
        refresh();
    }

    private void scroll(int delta) {
        first=Math.clamp(first+delta,0,last());
        refresh();
    }

    private Entry friend() { return find(MarketNeighbors.ALL.get(current.slot()).friend()); }

    private void follow() {
        if (tab==2) {headline=(headline+1)%book.news().size();return;}
        var target=friend();
        search.setValue("");
        choose(target);
        reveal();
    }

    private void refresh() {
        for (int i=0;i<rows.size();i++) {
            var row=rows.get(i);
            row.active=row.visible=first+i<matches.size();
            if (row.visible) row.setMessage(Component.literal(matches.get(first+i).name()));
        }
        prev.active=first>0;next.active=first<last();
        clear.visible=clear.active=pinned!=null;
        track.active=book.placed();
        track.setMessage(Component.literal(tracked()?"Clear pin":"Pin work post"));
        other.active=other.visible=tab==1 || tab==2 && book.news().size()>1;
        other.setMessage(Component.literal(tab==1?"Find "+friend().name():"Next delivery"));
    }

    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if (mx>=x && mx<x+left && dy!=0) {scroll(dy>0?-1:1);return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }

    private String note() {
        var n=MarketNeighbors.ALL.get(current.slot());
        return switch (tab) {
            case 1 -> n.story();
            case 2 -> book.news().isEmpty()?"No recent deliveries. Bring supplies to the public commission board by the market. Each accepted delivery appears here.":book.news().get(headline);
            default -> n.work();
        };
    }

    @Override public Component getNarrationMessage() {
        return Component.literal("Market neighbors. "+current.name()+". "+current.trade()+". "+note()+
            (book.placed()?" Work post "+current.work().toShortString():""));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xa014111a);
    }

    private String fit(String text,int limit) {
        return font.width(text)<=limit?text:font.plainSubstrByWidth(text,Math.max(0,limit-7))+"…";
    }
    private void text(GuiGraphicsExtractor g,String label,int a,int b,int color,int limit) {
        g.text(font,fit(label,limit),a,b,color,false);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(x,y,x+w,y+h,BINDING);
        g.outline(x,y,w,h,0xffb58449);
        g.fill(x+left,top-4,x+w-3,y+h-3,PAPER);
        g.fill(x+left,top-4,x+left+2,y+h-3,LINE);
        text(g,"MARKET   /   NEIGHBORS",x+10,y+9,GOLD,w-36);
        if (pinned!=null && !compact) text(g,"Pinned   "+pinned.trade(),x+w-231,y+9,PALE,130);
        if (matches.isEmpty()) text(g,"No matches",x+9,top+29,PALE,left-16);
        String range=matches.isEmpty()?"0":(first+1)+"–"+Math.min(first+visible,matches.size());
        g.text(font,range,x+(left-font.width(range))/2,y+h-19,PALE,false);
        int sx=x+left+6,sh=bottom-top;
        g.blit(RenderPipelines.GUI_TEXTURED,STREET,sx,top,0,0,stageW,sh,144,192,144,192);
        if (portrait==null && minecraft.level!=null) {
            portrait=JugcraftTown.TOWNSFOLK.create(minecraft.level,EntitySpawnReason.LOAD);
            if (portrait!=null) {
                // Preview actors never join the level, so the client does not assign their rendering IDs.
                portrait.setId(Integer.MAX_VALUE-current.slot());
                portrait.previewAs(MarketNeighbors.ALL.get(current.slot()));
            }
        }
        if (portrait!=null) {
            int scale=Math.max(12,Math.min((int)(sh*.37),stageW/2));
            InventoryScreen.extractEntityInInventoryFollowsMouse(g,sx,top,sx+stageW,bottom,scale,.06f,
                sx+stageW*.5f+Math.clamp(mx-(sx+stageW*.5f),-32,32),top+sh*.5f+Math.clamp(my-(top+sh*.5f),-24,24),portrait);
        }
        g.outline(sx,top,stageW,sh,LINE);
        int ty=top+24;
        text(g,compact?current.name()+" / "+current.trade():current.name(),detailX,ty,INK,detailW);
        if (!compact) text(g,current.trade(),detailX,ty+11,GREEN,detailW);
        String hours=current.hours(minecraft.level==null?0:minecraft.level.getOverworldClockTime());
        if (tab==0 || !compact) text(g,hours,detailX,ty+(compact?11:23),FAINT,detailW);
        int line=ty+(compact?(tab==0?23:13):39);
        int limit=other.visible?bottom-18:bottom;
        for (var part:font.split(Component.literal(note()),detailW)) {
            if (line+8>limit) {
                text(g,"…",detailX+detailW-8,limit-8,INK,8);
                if (mx>=detailX && mx<detailX+detailW && my>=ty && my<limit)
                    g.setTooltipForNextFrame(font,Component.literal(note()),mx,my);
                break;
            }
            g.text(font,part,detailX,line,INK,false);
            line+=compact?9:11;
        }
        g.fill(x+left+7,bottom+3,x+w-9,bottom+4,LINE);
        text(g,book.placed()?(compact?"":"Work post    ")+current.work().toShortString():"Town not placed",
            x+left+10,y+h-18,FAINT,w-left-108);
        super.extractRenderState(g,mx,my,delta);
    }

    private final class Control extends Button {
        private final BooleanSupplier chosen;
        int index=-1;
        Control(int x,int y,int w,int h,String name,BooleanSupplier chosen,Runnable action) {
            super(x,y,w,h,Component.literal(name),b->action.run(),DEFAULT_NARRATION);
            this.chosen=chosen;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int a=getX(),b=getY(),w=getWidth(),h=getHeight();
            boolean selected=chosen.getAsBoolean();
            int fill=!active?0xff665963:selected?GOLD:isHoveredOrFocused()?0xff427367:GREEN;
            int ink=selected?INK:PALE;
            g.fill(a,b,a+w,b+h,fill);
            if (isFocused()) g.outline(a,b,w,h,PALE);
            if (index<0) {
                String label=fit(getMessage().getString(),w-6);
                g.text(font,label,a+(w-font.width(label))/2,b+(h-8)/2,ink,false);
                return;
            }
            var e=matches.get(first+index);
            var icon=Jugcraft.id(ART+"portrait_"+e.slot()+".png");
            g.blit(RenderPipelines.GUI_TEXTURED,icon,a+1,b,0,0,h,h,64,64,64,64);
            text(g,e.name(),a+h+2,b+(compact?5:3),ink,w-h-5);
            if (!compact) text(g,e.trade(),a+h+2,b+13,selected?FAINT:0xffc9e4d5,w-h-5);
        }
    }
}
