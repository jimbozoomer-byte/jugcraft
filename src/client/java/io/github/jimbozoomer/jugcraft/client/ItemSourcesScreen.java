package io.github.jimbozoomer.jugcraft.client;

import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.BookArt.*;

/** A two-page directory. The right page scrolls independently so long biome lists fit small windows. */
final class ItemSourcesScreen extends Screen {
    private final Screen parent;
    private final List<Item> choices;
    private ItemSources index;
    private Item selected;
    private boolean everything;
    private String query="";
    private List<ItemSources.Hit> results=List.of();
    private final List<Button> rows=new ArrayList<>();
    private EditBox search;
    private Button previous,next,scope,recipes,jobs;
    private ComposerScroll body;
    private int x,y,w,h,l,r,span,foot,first,capacity;
    private ItemSources.Band band;
    private Object edition;

    ItemSourcesScreen(Screen parent) { this(parent,List.of()); }
    ItemSourcesScreen(Screen parent,List<Item> choices) {
        super(Component.literal("Find items"));
        this.parent=parent;
        this.choices=List.copyOf(choices);
        if(!choices.isEmpty())selected=choices.getFirst();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}

    private Button tab(int a,int b,int width,String text,String hint,Runnable action) {
        return addRenderableWidget(new Tab(a,b,width,18,Component.literal(text),Component.literal(hint),
                "",false,false,unused->action.run()));
    }

    @Override protected void init() {
        if(index==null)index=new ItemSources(choices);
        w=Math.min(width-12,700);h=Math.min(height-12,410);
        x=(width-w)/2;y=(height-h)/2;l=x+17;r=x+w/2+14;span=w/2-32;foot=y+h-41;
        search=addRenderableWidget(new EditBox(font,l,y+38,span,18,Component.literal("Item, place or activity")));
        search.setMaxLength(80);
        search.setHint(Component.literal("Name or place"));
        search.setValue(query);
        search.setResponder(s->{query=s;first=0;selected=null;filter();});
        int half=(span-3)/2;
        scope=tab(l,y+59,half,"","Switch between field notes and all enabled items",()->{
            everything=!everything;first=0;selected=null;filter();
        });
        scope.active=choices.isEmpty();
        tab(l+half+3,y+59,span-half-3,"In hand","Look up your main hand item",()->{
            ItemStack stack=minecraft.player.getMainHandItem();
            if(!stack.isEmpty())minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(stack.getItem())));
        }).active=!minecraft.player.getMainHandItem().isEmpty();
        int available=foot-y-105;
        capacity=Math.max(2,available/(h>=320?32:21));
        previous=tab(l,foot-21,23,"<","Previous items",()->page(-1));
        next=tab(l+span-23,foot-21,23,">","More items",()->page(1));
        tab(l,foot,span,"Back","Return to the previous page",this::onClose);
        recipes=tab(r,foot,half,"Recipes","Learned recipes. Switch Makes to Uses for ingredients.",()->
                minecraft.gui.setScreen(new BuildListScreen(this,selected,1)));
        jobs=tab(r+half+3,foot,span-half-3,"Factory","Look up this station, its sources or its uses in the server job list.",()->
                minecraft.gui.setScreen(FactoryScreen.forProject(Identifier.parse(WorkshopPlan.key(selected)),()->minecraft.gui.setScreen(this))));
        filter();
        if(choices.isEmpty())setInitialFocus(search);
    }

    private void filter() {
        results=index.search(query,everything);
        scope.setMessage(Component.literal(!choices.isEmpty()?"Choices":everything?"Notes":"All items"));
        int pos=-1;
        for(int i=0;i<results.size();i++)if(results.get(i).item()==selected){pos=i;break;}
        if(pos<0) {
            first=0;
            selected=results.isEmpty()?null:results.get(0).item();
        } else first=pos/capacity*capacity;
        show(pos>=0 && body!=null?body.scrollAmount():0);
    }
    private void page(int delta) {
        int start=first+delta*capacity;
        if(start<0||start>=results.size())return;
        first=start;selected=results.get(first).item();show(0);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy!=0 && mx>=l && mx<l+span && my>=y+78 && my<foot) {page(dy<0?1:-1);return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }
    private int text(int at,String message,int color) {
        var p=new Paragraph(Component.literal(message).withColor(color&0xffffff),font,span-11,color);
        p.setX(r+1);
        return at+body.add(p,at).getHeight()+4;
    }
    private int link(int at,String title,String hint,String icon,Runnable action) {
        body.add(new Tab(r,0,span-9,22,Component.literal(title),Component.literal(hint),icon,false,false,unused->action.run()),at);
        return at+25;
    }
    @Override public void tick() {
        if(minecraft.player!=null && edition!=minecraft.player.getRecipeBook().getCollections())
            show(body==null?0:body.scrollAmount());
    }
    private void show(double scroll) {
        edition=minecraft.player.getRecipeBook().getCollections();
        rows.forEach(this::removeWidget);rows.clear();
        if(body!=null)removeWidget(body);
        previous.active=first>0;next.active=first+capacity<results.size();
        recipes.active=jobs.active=selected!=null;
        int step=(foot-y-105)/capacity;
        for(int i=first;i<Math.min(first+capacity,results.size());i++){
            var hit=results.get(i);
            rows.add(addRenderableWidget(new Tab(l,y+81+(i-first)*step,span,step-1,Component.literal(hit.name()),
                    Component.literal(hit.kind()),hit.key(),hit.item()==selected,false,unused->{
                        selected=hit.item();show(0);
                    })));
        }
        band=null;
        if(selected==null){body=null;return;}
        var notes=index.notes.getOrDefault(selected,List.of());
        for(var n:notes)if(n.depth()!=null){band=n.depth();break;}
        int top=y+(band==null?55:88);
        body=addRenderableWidget(new ComposerScroll(minecraft,r,top,span,foot-top-4,unused->{}));
        int at=1;
        var hollow=index.hollow.get(selected);
        if(hollow!=null){
            at=link(at,"Blackpine Atlas","Open the illustrated Hollow entry",hollow.icon(),()->FieldIndexScreen.openAtlas(this,hollow));
            at=text(at,hollow.note(),INK);
        }
        for(var n:notes){
            at=text(at,n.category()+"   /   "+n.title(),GOLD);
            at=text(at,n.note(),INK);
            Item icon=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse(n.icon()));
            if(icon!=selected && icon!=net.minecraft.world.item.Items.AIR && List.of("Mining","Fair","Sky").contains(n.category()))
                at=link(at,WorkshopPlan.name(icon),"Look up the related item",n.icon(),()->
                        minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(icon))));
        }
        for(var p:index.projects.getOrDefault(selected,List.of()))
            at=link(at,p.title(),p.intro(),p.icon(),()->minecraft.gui.setScreen(new ProjectScreen(this,p.route(),p.id())));
        boolean editorial=at!=1;
        var known=BuildListScreen.learned(minecraft).outputs.getOrDefault(selected,List.of());
        if(!known.isEmpty()) {
            var recipe=known.getFirst();
            at=text(at,"Learned recipe   /   "+WorkshopPlan.name(recipe.station()),GOLD);
            at=text(at,recipe.label()+(known.size()>1?"   ·   "+(known.size()-1)+" more in Recipes":""),INK);
            for(var part:recipe.counts().entrySet()) {
                var choice=part.getKey();
                at=link(at,part.getValue()+" × "+choice.label(),choice.detail(),WorkshopPlan.key(choice.icon()),
                        ()->minecraft.gui.setScreen(new ItemSourcesScreen(this,choice.items())));
            }
        }
        if(!editorial && known.isEmpty())at=text(at,"No gathering note or learned recipe yet. Try Factory for processing, or switch Recipes to Uses.",MUTED);
        if(editorial)at=text(at,"Standard world. Server settings and data packs can change these sources.",MUTED);
        text(at,WorkshopPlan.key(selected),MUTED);
        body.arrange(scroll);
    }

    private void depth(GuiGraphicsExtractor g) {
        // The same scale on every spread lets a reader compare overlapping seams.
        int a=r,b=r+span,top=y+67;
        int lo=Math.clamp(band.low(),-64,320),hi=Math.clamp(band.high(),lo,320);
        g.text(font,fit(font,(span<175?"Y ":"Vein starts   Y ")+band.low()+" to "+band.high(),span),r,y+54,GOLD,false);
        g.fill(a,top,b,top+5,0xffbea581);
        g.fill(a+(lo+64)*span/384,top,Math.min(b,a+1+(hi+64)*span/384),top+5,0xff247668);
        int here=minecraft.player.getBlockY();
        if(minecraft.player.level().dimension()==net.minecraft.world.level.Level.OVERWORLD && here>=-64 && here<320) {
            int p=a+(here+64)*span/384;
            g.fill(p,top-2,p+2,top+7,INK);
            String label="You "+here;
            g.text(font,label,r+(span-font.width(label))/2,top+9,INK,false);
        }
        g.text(font,"-64",a,top+9,MUTED,false);
        g.text(font,"320",b-font.width("320"),top+9,MUTED,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(0,0,width,height,0xac0d1018);
        book(g,x,y,w,h);
        g.text(font,choices.isEmpty()?"Find items":"Item sources",l,y+20,INK,false);
        String pages=(results.isEmpty()?0:first/capacity+1)+" / "+Math.ceilDiv(results.size(),capacity);
        g.text(font,pages,l+(span-font.width(pages))/2,foot-16,MUTED,false);
        if(selected==null) {
            g.text(font,"No matches",l,y+86,MUTED,false);
            if(choices.isEmpty()&&!everything)g.text(font,fit(font,"Try All items above",span),l,y+99,MUTED,false);
            return;
        }
        var hit=index.hit(selected);
        icon(g,hit.key(),r,y+18);
        g.text(font,fit(font,hit.name(),span-21),r+21,y+18,INK,false);
        g.text(font,"Carrying "+minecraft.player.getInventory().countItem(selected),r+21,y+30,GREEN,false);
        rule(g,r,y+46,span);
        if(band!=null)depth(g);
    }
}
