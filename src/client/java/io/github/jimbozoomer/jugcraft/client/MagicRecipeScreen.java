package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.guide.magic.MagicRecipeNetwork;
import io.github.jimbozoomer.jugcraft.guide.magic.MagicRecipes.*;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import static com.mojang.blaze3d.platform.InputConstants.*;
import static io.github.jimbozoomer.jugcraft.client.BookArt.*;

/** Browse the connected server's public station recipes. Following an ingredient opens a
 * separate spread so returning preserves the search, selected recipe and reading position. */
final class MagicRecipeScreen extends Screen {
    private static Index snapshot;
    private static int generation;
    private static String status="Reading the server catalogue…";
    private static final String[] SCHOOLS={"All arts","Nouveau","Garden","Forge"};
    private final Screen parent;
    private Identifier pin;
    private String query="";
    private int school,selection,capacity;
    private record Entry(Card card,String title,String station,String words){}
    private Index indexed;
    private static List<Entry> shared;
    private static Object language;
    private Map<Item,Long> stock=Map.of();
    private int ticks;
    private List<Entry> entries=List.of(),results=List.of();
    private final List<Button> rows=new ArrayList<>();
    private EditBox search;
    private Button previous,next,diagram,filter,clear;
    private ComposerScroll body;
    private int x,y,w,h,l,r,span,foot,reading;
    private boolean readingDetail;

    static void register(){
        ClientPlayConnectionEvents.DISCONNECT.register((conn,mc)->{
            snapshot=null;shared=null;generation=0;status="Disconnected";
        });
        ClientPlayNetworking.registerGlobalReceiver(MagicRecipeNetwork.Reply.TYPE,(p,ctx)->{
            if(p.bytes().length>0){
                shared=null;
                try{snapshot=MagicRecipeNetwork.decode(p.bytes());generation=p.generation();}
                catch(RuntimeException ex){generation=0;snapshot=null;status="Unreadable reply. Try Refresh.";}
            }else if(p.generation()==0)status="Wait a moment, then Refresh.";
            if(ctx.client().gui.screen() instanceof MagicRecipeScreen s)s.accept();
        });
    }

    MagicRecipeScreen(Screen parent,Identifier pin){
        super(Component.literal("Magic recipes"));
        this.parent=parent;this.pin=pin;
    }
    static Item item(Identifier id){return BuiltInRegistries.ITEM.getValue(id);}
    static String name(Identifier id){return WorkshopPlan.name(item(id));}
    private static String normal(String s){return s.toLowerCase(Locale.ROOT).replace('_',' ');}
    private static boolean related(Card c,Identifier id){
        return id==null || c.output().equals(id) || c.station().equals(id) ||
                c.needs().stream().anyMatch(n->n.options().contains(id));
    }
    private void request(){
        if(ClientPlayNetworking.canSend(MagicRecipeNetwork.Request.TYPE)){
            status="Reading the server catalogue…";
            ClientPlayNetworking.send(new MagicRecipeNetwork.Request(generation));
        }else status="This server has no magic catalogue.";
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){
        readingDetail=getFocused()==body;
        super.removed();
    }
    private Button tab(int a,int b,int width,String text,String hint,Runnable action){
        return addRenderableWidget(new Tab(a,b,width,18,Component.literal(text),Component.literal(hint),"",false,false,u->action.run()));
    }
    @Override protected void init(){
        w=Math.min(width-12,700);h=Math.min(height-12,410);
        x=(width-w)/2;y=(height-h)/2;l=x+17;r=x+w/2+14;span=w/2-32;foot=y+h-41;
        capacity=Math.max(2,(foot-y-104)/(h>=320?32:22));
        search=addRenderableWidget(new EditBox(font,l,y+37,span,18,Component.literal("Search results, stations and supplies")));
        search.setHint(Component.literal("Item or station"));
        search.setMaxLength(100);search.setValue(query);
        search.setResponder(s->{query=s;reset();});
        int a=(span-3)/2;
        filter=tab(l,y+58,a,"","Cycle through all arts, Jug Nouveau, Jugtania and the forge",()->{school=(school+1)%SCHOOLS.length;reset();});
        clear=tab(l+a+3,y+58,span-a-3,"Clear","Remove item, search and school filters",()->{pin=null;school=0;search.setValue("");reset();});
        previous=tab(l,foot-21,23,"<","Previous recipes",()->page(-1));
        next=tab(l+span-23,foot-21,23,">","More recipes",()->page(1));
        tab(l,foot,span,"Back","Return to previous page",this::onClose);
        diagram=tab(r,foot,a,"Layout","See the required structure and materials",()->{
            Card c=results.get(selection).card;
            minecraft.gui.setScreen(new MagicLayoutScreen(this,c));
        });
        tab(r+a+3,foot,span-a-3,"Refresh","Check the server after a data pack reload",()->{request();accept();});
        request();
        accept();
        if(readingDetail)read(0);else setInitialFocus(search);
    }

    private void accept(){
        Object current=net.minecraft.locale.Language.getInstance();
        if(indexed!=snapshot || language!=current){
            boolean changed=indexed!=snapshot;
            if(language!=current){language=current;shared=null;}
            indexed=snapshot;
            if(indexed==null)entries=List.of();
            else if(shared!=null)entries=shared;
            else{
                var names=new HashMap<Identifier,String>();
                entries=indexed.cards().stream().map(c->{
                    String title=c.label().isBlank()?name(c.output()):c.label(),station=name(c.station());
                    var words=new StringBuilder(title+" "+station+" "+c.id()+" "+c.output()+" "+c.station()+" "+name(c.output()));
                    for(var n:c.needs())for(var id:n.options())words.append(' ').append(id).append(' ').append(names.computeIfAbsent(id,MagicRecipeScreen::name));
                    return new Entry(c,title,station,normal(words.toString()));
                }).sorted(Comparator.comparing(Entry::title,String.CASE_INSENSITIVE_ORDER).thenComparing(a->a.card.id())).toList();
                shared=entries;
            }
            if(changed)selection=reading=0;
        }
        find(body==null?0:body.scrollAmount());
    }
    private void reset(){selection=reading=0;find(0);}
    private void find(double scroll){
        var terms=normal(query).strip().split("\\s+");
        results=entries.stream().filter(e->school==0 || school==e.card.school().ordinal()+1)
                .filter(e->related(e.card,pin)).filter(e->{for(String t:terms)if(!e.words.contains(t))return false;return true;})
                .sorted(Comparator.comparingInt(e->pin!=null && e.card.output().equals(pin)?0:
                        !query.isBlank() && normal(e.title).contains(normal(query.strip()))?1:2)).toList();
        selection=Math.clamp(selection,0,Math.max(0,results.size()-1));
        show(scroll);
    }
    private void move(int i){
        if(results.isEmpty())return;
        boolean typing=getFocused()==search;
        selection=Math.clamp(i,0,results.size()-1);reading=0;
        show(0);
        if(!typing)setFocused(rows.get(selection%capacity));
    }
    private void page(int delta){
        int i=(selection/capacity+delta)*capacity;
        if(i>=0 && i<results.size())move(i);
    }
    private int text(int at,String s,int colour){
        if(s.isBlank())return at;
        var p=new Paragraph(Component.literal(s).withColor(colour&0xffffff),font,span-11,colour);
        p.setX(r+1);
        return at+body.add(p,at).getHeight()+4;
    }
    private int link(int at,String title,String hint,Identifier id,Runnable action){
        body.add(new Tab(r,0,span-9,23,Component.literal(title),Component.literal(hint),id.toString(),false,false,u->action.run()),at);
        return at+26;
    }
    private void sources(List<Identifier> ids){
        minecraft.gui.setScreen(new ItemSourcesScreen(this,ids.stream().map(MagicRecipeScreen::item).toList()));
    }

    @Override public void tick(){
        if(++ticks%10!=0 || minecraft.player==null || results.isEmpty())return;
        if(!WorkshopPlan.inventory(minecraft.player).equals(stock)){
            boolean right=getFocused()==body,left=rows.contains(getFocused());
            int focus=left?rows.indexOf(getFocused()):-1;
            if(right)reading=Math.max(0,body.children().indexOf(body.getFocused()));
            show(body.scrollAmount());
            if(right)read(0);else if(left)setFocused(rows.get(focus));
        }
    }
    private void show(double scroll){
        rows.forEach(this::removeWidget);rows.clear();
        if(body!=null)removeWidget(body);
        filter.setMessage(Component.literal(SCHOOLS[school]));
        clear.active=pin!=null || school!=0 || !query.isEmpty();
        int first=selection/capacity*capacity,step=(foot-y-104)/capacity;
        previous.active=first>0;next.active=first+capacity<results.size();
        diagram.active=false;
        for(int i=first;i<Math.min(results.size(),first+capacity);i++){
            int index=i;
            Entry e=results.get(i);
            rows.add(addRenderableWidget(new Tab(l,y+80+(i-first)*step,span,step-1,Component.literal(e.title),
                    Component.literal(e.station),e.card.output().toString(),i==selection,false,u->move(index))));
        }
        body=addRenderableWidget(new ComposerScroll(minecraft,r,y+52,span,foot-y-57,u->{}));
        int at=1;
        if(results.isEmpty()){
            text(at,indexed==null?status:"Try fewer words, another school or Clear. This catalogue covers public station work. Ordinary crafting is in Recipes.",MUTED);
            body.arrange(0);return;
        }
        var e=results.get(selection);
        Card c=e.card;
        diagram.active=!c.layout().isEmpty();
        stock=WorkshopPlan.inventory(minecraft.player);
        var supplies=MagicSupplies.count(c,stock);
        if(font.width(c.count()+" × "+e.title)>span-22)at=text(at,e.title,INK);
        at=text(at,c.cost(),GOLD);
        at=text(at,c.method(),INK);
        at=link(at,e.station,"Find this station",c.station(),()->sources(List.of(c.station())));
        at=text(at,"One run   /   "+supplies.missing()+" missing from pack",GOLD);
        body.add(new Tab(r,0,span-9,23,Component.literal("Copy missing"),Component.literal("Copy one run with amounts still needed"),
                "minecraft:paper",false,false,b->{
                    minecraft.keyboardHandler.setClipboard(supplies.copy(e.title,e.station,c));
                    b.setMessage(Component.literal("Copied missing list"));
                }),at);
        at+=26;
        at=text(at,"Counts use item types. Check special properties and installed fittings separately. Select a row for sources.",MUTED);
        for(int i=0;i<c.needs().size();i++){
            var n=c.needs().get(i);
            var tally=supplies.rows().get(i);
            var firstId=n.options().getFirst();
            String choices=n.options().size()>1?"  ("+n.options().size()+(n.more()?"+":"")+" choices)":"";
            String title=tally.held()+"/"+n.count()+"   "+name(firstId)+choices;
            at=text(at,n.role()+(font.width(title)>span-45?"   "+name(firstId)+choices:""),tally.missing()==0?GREEN:GOLD);
            at=link(at,title,n.more()?"First 128 matching items":"View accepted items and sources",firstId,()->sources(n.options()));
            if(n.options().size()==1 && !firstId.equals(c.output()) && entries.stream().anyMatch(v->v.card.output().equals(firstId)))
                at=link(at,"Make "+name(firstId),"Follow this ingredient in Magic recipes",firstId,()->minecraft.gui.setScreen(new MagicRecipeScreen(this,firstId)));
        }
        at=link(at,"Find "+name(c.output()),"Other sources and crafting",c.output(),()->sources(List.of(c.output())));
        at=text(at,c.id(),MUTED);
        if(indexed.skipped()>0)text(at,indexed.skipped()+" unsupported or excess entries omitted.",MUTED);
        body.arrange(scroll);
    }
    private void read(int delta){
        if(body==null || body.children().isEmpty())return;
        reading=Math.clamp(reading+delta,0,body.children().size()-1);
        setFocused(body);body.setFocused(body.children().get(reading));
    }
    @Override public boolean keyPressed(KeyEvent e){
        int k=e.input();
        if(k==KEY_F && e.hasControlDown()){
            setFocused(search);search.moveCursorToEnd(false);search.setHighlightPos(0);return true;
        }
        if(getFocused()==body){
            reading=Math.max(0,body.children().indexOf(body.getFocused()));
            if(k==KEY_F6 || k==KEY_LEFT){setFocused(rows.isEmpty()?search:rows.get(selection%capacity));return true;}
            if(k==KEY_UP || k==KEY_DOWN){read(k==KEY_UP?-1:1);return true;}
            if(k==KEY_HOME || k==KEY_END){read(k==KEY_HOME?-1000:1000);return true;}
            if(k==KEY_PAGEUP || k==KEY_PAGEDOWN){
                body.setScrollAmount(body.scrollAmount()+(k==KEY_PAGEUP?-1:1)*Math.max(12,body.getHeight()-12));return true;
            }
        }else if(k==KEY_F6){read(0);return true;}
        boolean typing=getFocused()==search;
        if(!typing && k==KEY_BACKSPACE){onClose();return true;}
        if(typing || rows.contains(getFocused())){
            int index=typing?selection:selection/capacity*capacity+rows.indexOf(getFocused());
            if(k==KEY_UP || k==KEY_DOWN){move(index+(k==KEY_DOWN?1:-1));return true;}
            if(k==KEY_PAGEUP || k==KEY_PAGEDOWN){move(index+(k==KEY_PAGEDOWN?capacity:-capacity));return true;}
            if(k==KEY_RETURN || k==KEY_NUMPADENTER || !typing && k==KEY_RIGHT){
                if(index!=selection)move(index);
                read(0);return true;
            }
        }
        return super.keyPressed(e);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(dy!=0 && mx>=l && mx<l+span && my>=y+78 && my<foot){page(dy<0?1:-1);return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xac0d1018);book(g,x,y,w,h);
        String heading=pin==null?"Magic recipes":"For "+name(pin);
        g.text(font,fit(font,heading,span),l,y+20,INK,false);
        String page=(results.isEmpty()?0:selection+1)+" / "+results.size();
        g.text(font,page,l+(span-font.width(page))/2,foot-16,MUTED,false);
        if(results.isEmpty()){
            g.text(font,indexed==null?"Server recipes":"No matches",r,y+22,INK,false);return;
        }
        Entry e=results.get(selection);
        Card c=e.card;
        icon(g,c.output().toString(),r,y+19);
        g.text(font,fit(font,c.count()+" × "+e.title,span-22),r+22,y+18,INK,false);
        g.text(font,fit(font,e.station,span-22),r+22,y+31,GREEN,false);
        rule(g,r,y+45,span);
    }
}
