package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.finance.MerchantYard.Board;
import io.github.jimbozoomer.jugcraft.finance.MerchantYard.Offer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/** A snapshot of published terms. Choose a row for directions. There are no remote trades. */
public final class MerchantBoardScreen extends Screen {
    private static final int INK=0xff192d34, SEA=0xff215751, GOLD=0xfff4bf66, PAPER=0xfff4e6c8,
        PALE=0xfffff6df, RUST=0xff9b4426, MUTED=0xff665544;
    private final Board board;
    private final List<Offer> matches=new ArrayList<>();
    private final List<Key> rows=new ArrayList<>();
    private String query="";
    private int x,y,w,h,first,capacity;
    private Key prev,next;
    private boolean openOnly;

    private MerchantBoardScreen(Board board) {
        super(Component.literal("Merchant Yard"));
        this.board=board;
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Board.TYPE,(board,ctx)->{
            var mc=ctx.client();
            if(mc.player==null || mc.level==null) return;
            var screen=new MerchantBoardScreen(board);
            if(mc.gui.screen() instanceof MerchantBoardScreen old) {
                screen.query=old.query;
                screen.openOnly=old.openOnly;
                screen.first=old.first;
            }
            mc.gui.setScreen(screen);
        });
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        w=Math.min(width-10,438);
        capacity=Math.max(1,Math.min(6,(height-108)/30));
        h=98+capacity*30;
        x=(width-w)/2;
        y=(height-h)/2;
        rows.clear();
        var search=addRenderableWidget(new EditBox(font,x+9,y+30,w-174,17,Component.literal("Search goods or payment")));
        search.setMaxLength(64);
        search.setHint(Component.literal("Goods or payment"));
        search.setValue(query);
        search.setResponder(s->{query=s;first=0;filter();});
        key(x+w-23,y+5,17,16,"×",this::onClose);
        key(x+w-157,y+29,75,19,openOnly?"Open only":"All stalls",()->{
            openOnly=!openOnly;
            first=0;
            rebuildWidgets();
        });
        key(x+w-78,y+29,70,19,"Refresh",()->{
            if(minecraft.player!=null) minecraft.player.connection.sendCommand("workshops browse");
        });
        for(int i=0;i<capacity;i++) {
            int slot=i;
            var button=key(x+8,y+56+i*30,w-16,28,"Pin shop",()->{
                var line=matches.get(first+slot);
                MarketDirectoryScreen.toggleShop(line.pos(),line.goods());
                onClose();
            });
            button.index=i;
            rows.add(button);
        }
        prev=key(x+w-59,y+h-24,23,17,"<",()->page(-1));
        next=key(x+w-31,y+h-24,23,17,">",()->page(1));
        filter();
    }

    private Key key(int a,int b,int width,int height,String name,Runnable action) {
        return addRenderableWidget(new Key(a,b,width,height,name,action));
    }

    private void page(int delta) {
        first+=delta*capacity;
        filter();
    }

    private void filter() {
        matches.clear();
        String text=query.strip().toLowerCase(Locale.ROOT);
        for(var line:board.offers()) {
            if(openOnly && !line.status().equals("Open")) continue;
            if((line.goods()+" "+line.price()).toLowerCase(Locale.ROOT).contains(text)) matches.add(line);
        }
        int last=Math.max(0,matches.size()-1)/capacity;
        first=Math.clamp(first/capacity,0,last)*capacity;
        prev.active=first>0;
        next.active=first+capacity<matches.size();
        for(int i=0;i<rows.size();i++) {
            var row=rows.get(i);
            row.visible=row.active=i+first<matches.size();
            if(!row.visible) continue;
            var line=matches.get(first+i);
            var title=Component.literal((MarketDirectoryScreen.shopPinned(line.pos())?"Unpin ":"Pin ")+line.goods()
                +" for "+line.price()+" • "+line.status()+" • "+line.pos().toShortString());
            row.setMessage(title);
            row.setTooltip(Tooltip.create(title));
        }
    }

    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0) return super.mouseScrolled(mx,my,dx,dy);
        page(dy>0?-1:1);
        return true;
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x99102127);
    }

    private String fit(String s,int space) {
        return font.width(s)<=space?s:font.plainSubstrByWidth(s,Math.max(0,space-8))+"…";
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(x-2,y-2,x+w+2,y+h+2,0xff0e181b);
        g.fill(x,y,x+w,y+h,INK);
        g.fill(x,y+23,x+w,y+24,GOLD);
        g.text(font,"MERCHANT YARD",x+9,y+8,GOLD,false);
        String scope=board.limited()?"Nearest 64 stalls":"Within 64 blocks";
        g.text(font,scope,x+w-31-font.width(scope),y+8,PALE,false);
        g.fill(x+6,y+53,x+w-6,y+h-32,0xff342d29);
        if(matches.isEmpty()) {
            boolean empty=board.offers().isEmpty();
            g.text(font,empty?"No local offers yet":"No matching offers",x+14,y+60,GOLD,false);
            String hint=empty?"Publish a stocked Barter Station or Energy Vendor nearby.":"Try another search or show all stalls.";
            g.text(font,fit(hint,w-28),x+14,y+73,PALE,false);
        }
        String range=matches.isEmpty()?"0":(first+1)+"–"+Math.min(matches.size(),first+capacity)+" of "+matches.size();
        g.text(font,fit(range+"    Select a stall to pin or clear directions.",w-73),x+9,y+h-18,PALE,false);
        super.extractRenderState(g,mx,my,delta);
    }

    private final class Key extends Button {
        int index=-1;
        Key(int x,int y,int w,int h,String name,Runnable action) {
            super(x,y,w,h,Component.literal(name),b->action.run(),DEFAULT_NARRATION);
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int a=getX(),b=getY(),width=getWidth();
            boolean focus=isHoveredOrFocused();
            if(index<0) {
                g.fill(a,b,a+width,b+getHeight(),!active?0xff364449:focus?GOLD:SEA);
                String label=getMessage().getString();
                g.text(font,label,a+(width-font.width(label))/2,b+(getHeight()-8)/2,focus&&active?INK:PALE,false);
                return;
            }
            var line=matches.get(first+index);
            boolean open=line.status().equals("Open"),pin=MarketDirectoryScreen.shopPinned(line.pos());
            g.fill(a,b,a+width,b+28,focus?PALE:PAPER);
            g.fill(a,b,a+3,b+28,pin?GOLD:open?SEA:RUST);
            if(focus)g.outline(a,b,width,28,GOLD);
            g.item(BuiltInRegistries.ITEM.getValue(line.icon()).getDefaultInstance(),a+8,b+6);
            g.text(font,fit(line.goods(),width-117),a+30,b+4,INK,false);
            g.text(font,fit("For "+line.price(),width-117),a+30,b+16,MUTED,false);
            String status=pin?"Pinned":line.status();
            g.text(font,status,a+width-7-font.width(status),b+4,open?SEA:RUST,false);
            var player=minecraft.player;
            int meters=player==null?0:(int)Math.round(Math.sqrt(player.blockPosition().distSqr(line.pos())));
            String dist=meters+" m";
            g.text(font,dist,a+width-7-font.width(dist),b+16,MUTED,false);
        }
    }
}
