package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.aquatic.*;
import io.github.jimbozoomer.jugcraft.aquatic.AnglerLog.Entry;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import static com.mojang.blaze3d.platform.InputConstants.*;
import static io.github.jimbozoomer.jugcraft.client.BookArt.*;

/** Private catch book. A cast across a biome border should follow the float, not the angler. */
final class AnglerScreen extends Screen {
    private static final String[] FILTERS={"All fish","Here","Uncaught","Caught"};
    private final Screen parent;
    private record Water(String id,String source){}
    private Water water;
    private AnglerLog.Page page;
    private String query="",selected="";
    private int mode,first,capacity,wait;
    private int x,y,w,h,l,r,span,foot,picture;
    private EditBox search;
    private Button previous,next,scope,source;
    private ComposerScroll notes;
    private final List<Button> rows=new ArrayList<>();
    private List<Entry> ordered=List.of(),found=List.of();
    private int local=-1,reading;

    AnglerScreen(Screen parent,String initial){
        super(Component.literal("Angler’s log"));
        this.parent=parent;this.selected=initial;
    }
    static void register(){
        ClientPlayNetworking.registerGlobalReceiver(AnglerLog.Page.TYPE,(p,ctx)->{
            if(ctx.client().gui.screen() instanceof AnglerScreen s)s.receive(p);
        });
    }
    private static Item item(Entry e){return BuiltInRegistries.ITEM.getValue(Identifier.parse(e.id()));}
    private static String name(Entry e){return WorkshopPlan.name(item(e));}
    private static String biome(String key){
        if(key.isEmpty())return "Unknown";
        var id=Identifier.parse(key);
        String lang="biome."+id.getNamespace()+"."+id.getPath().replace('/','.');
        String path=id.getPath().replace('_',' ');
        return Component.translatableWithFallback(lang,Character.toUpperCase(path.charAt(0))+path.substring(1)).getString();
    }
    private Water sample(){
        var p=minecraft.player;
        var level=minecraft.level;
        BlockPos pos=p.blockPosition();String source="At your feet";
        if(p.fishing!=null && p.fishing.isAlive()){
            pos=p.fishing.blockPosition();source="At your float";
        }else{
            var eye=p.getEyePosition();
            var hit=level.clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(32)),ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,p));
            if(hit.getType()==HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER)){
                pos=hit.getBlockPos();source="Aimed water";
            }
        }
        String key=level.hasChunkAt(pos)?level.getBiome(pos).unwrapKey().map(k->k.identifier().toString()).orElse(""):"";
        return new Water(key,source);
    }
    private boolean here(Entry e){return local>=0 && e.waters().get(local);}
    private Entry current(){return found.stream().filter(e->e.id().equals(selected)).findFirst().orElse(null);}
    private static String weight(float value){return String.format(Locale.ROOT,"%.2f lb",value);}
    private static String record(Entry e){
        return e.count()==0?"Uncaught":e.count()+" caught"+(e.best()>0?"   ·   "+weight(e.best()):"");
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    private Button tab(int a,int b,int width,String title,String hint,Runnable action){
        return addRenderableWidget(new Tab(a,b,width,18,Component.literal(title),Component.literal(hint),"",false,false,u->action.run()));
    }
    private void request(){
        if(!ClientPlayNetworking.canSend(AnglerLog.Request.TYPE)){wait=-1;return;}
        wait=25;
        ClientPlayNetworking.send(new AnglerLog.Request());
    }
    @Override protected void init(){
        w=Math.min(width-12,700);h=Math.min(height-12,410);x=(width-w)/2;y=(height-h)/2;
        l=x+17;r=x+w/2+14;span=w/2-32;foot=y+h-41;
        picture=h>=300?74:39;
        capacity=Math.max(2,(foot-y-107)/(h>=320?32:21));
        water=sample();
        search=addRenderableWidget(new EditBox(font,l,y+37,span,18,Component.literal("Fish or biome")));
        search.setHint(Component.literal("Fish or biome"));search.setMaxLength(80);search.setValue(query);
        search.setResponder(s->{query=s;selected="";filter(0);});
        int half=(span-3)/2;
        scope=tab(l,y+58,half,"","Cycle all fish, local species, uncaught and caught",()->{
            mode=(mode+1)%4;filter(0);
        });
        tab(l+half+3,y+58,span-half-3,"Reset","Clear search and show all fish",()->{
            mode=0;selected="";search.setValue("");filter(0);
        });
        previous=tab(l,foot-21,23,"<","Previous catches",()->move(first-capacity));
        next=tab(l+span-23,foot-21,23,">","More catches",()->move(first+capacity));
        tab(l,foot,span,"Back","Return to the previous page",this::onClose);
        source=tab(r,foot,half,"Sources","Open item sources and uses",()->{
            Entry e=current();if(e!=null)minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(item(e))));
        });
        tab(r+half+3,foot,span-half-3,"Refresh","Read my latest catches and fishing waters",this::request);
        filter(notes==null?0:notes.scrollAmount());
        setInitialFocus(search);request();
    }
    @Override public void tick(){
        if(minecraft.player==null || minecraft.level==null)return;
        if(wait>0 && --wait==0)request();
        if(minecraft.player.tickCount%10==0){
            var nextWater=sample();
            if(!nextWater.equals(water)){water=nextWater;filter(0);}
        }
    }
    private void receive(AnglerLog.Page data){
        wait=0;
        if(data.equals(page))return;
        page=data;
        ordered=page.entries().stream().sorted(Comparator.comparing(AnglerScreen::name,String.CASE_INSENSITIVE_ORDER)).toList();
        filter(0);
    }
    private void filter(double scroll){
        local=page==null?-1:page.biomes().indexOf(water.id);
        String term=WorkshopPlan.clean(query);
        found=ordered.stream().filter(e->switch(mode){
            case 1->here(e);case 2->e.count()==0;case 3->e.count()>0;default->true;
        }).filter(e->term.isEmpty() || WorkshopPlan.clean(name(e)+" "+e.id()).contains(term) ||
                e.waters().stream().anyMatch(i->i<page.biomes().size() && WorkshopPlan.clean(biome(page.biomes().get(i))).contains(term))).toList();
        int index=Math.max(0,found.indexOf(current()));
        // A link from Find items arrives before the first server reply. Preserve its target
        // through that empty loading spread, including when the target is on another page.
        if(page!=null)selected=found.isEmpty()?"":found.get(index).id();
        first=index/capacity*capacity;
        rebuild(scroll);
    }
    private void move(int i){
        if(found.isEmpty())return;
        boolean typing=getFocused()==search;
        i=Math.clamp(i,0,found.size()-1);selected=found.get(i).id();first=i/capacity*capacity;
        reading=0;rebuild(0);
        if(!typing)setFocused(rows.get(i-first));
    }
    private int text(int at,String message,int colour){
        var p=new Paragraph(Component.literal(message).withColor(colour&0xffffff),font,span-11,colour);
        p.setX(r+1);
        return at+notes.add(p,at).getHeight()+5;
    }
    private void rebuild(double scroll){
        rows.forEach(this::removeWidget);rows.clear();
        if(notes!=null)removeWidget(notes);
        previous.active=first>0;next.active=first+capacity<found.size();
        scope.setMessage(Component.literal(FILTERS[mode]));
        int step=(foot-y-107)/capacity;
        for(int i=first;i<Math.min(first+capacity,found.size());i++){
            int index=i;Entry e=found.get(i);
            String hint=(here(e)?"Local   ·   ":"")+record(e);
            rows.add(addRenderableWidget(new Tab(l,y+80+(i-first)*step,span,step-1,Component.literal(name(e)),
                    Component.literal(hint),e.id(),selected.equals(e.id()),false,u->move(index))));
        }
        Entry e=current();source.active=e!=null;
        int top=y+40+(e==null?0:picture+5);
        notes=addRenderableWidget(new ComposerScroll(minecraft,r,top,span,foot-top-5,u->{}));
        int at=1;
        if(e==null){
            at=text(at,page==null?(wait<0?"This server has no angler’s log.":"Reading your catch book…"):"No matching catches. Reset or try another search.",INK);
            text(at,water.source+"   ·   "+biome(water.id),GREEN);
            notes.arrange(0);return;
        }
        if(font.width(name(e))>span)at=text(at,name(e),INK);
        at=text(at,water.source+"   ·   "+biome(water.id),GOLD);
        at=text(at,here(e)?"Can bite in this biome":local<0?"No reading for this biome":"No listed bite here",here(e)?GREEN:MUTED);
        if(e.count()>0){
            at=text(at,e.count()+" caught   ·   "+(e.best()>0?"Best "+weight(e.best()):"No recorded weight"),INK);
            at=text(at,(e.best()>0?"Best catch in ":"First catch in ")+biome(e.water()),INK);
        }else at=text(at,"No rod catch recorded yet.",MUTED);
        var hand=minecraft.player.getMainHandItem();
        if(hand.is(item(e))){
            String size=OwnerFishWeights.description(hand);
            float held=hand.getOrDefault(OwnerFishWeights.WEIGHT,0f);
            if(!size.isEmpty()){
                at=text(at,"In hand   ·   "+size,GREEN);
                if(e.best()>0 && Math.abs(held-e.best())>=.005f)
                    at=text(at,weight(Math.abs(held-e.best()))+(held>e.best()?" above":" below")+" your rod record.",INK);
            }
        }
        at=text(at,"Where to cast",GOLD);
        var waters=e.waters().stream().filter(i->i<page.biomes().size()).mapToObj(i->biome(page.biomes().get(i))).sorted().toList();
        at=text(at,waters.isEmpty()?"No confirmed biome in the current tables.":waters.size()==page.biomes().size()?
                "All listed biomes. Find fishable water.":String.join(", ",waters)+".",INK);
        var sample=item(e).getDefaultInstance();
        if(OwnerAquaculture.fillets(sample)>0){
            if(e.best()>0){
                sample.set(OwnerFishWeights.WEIGHT,e.best());
                at=text(at,"A fish the size of your best yields "+OwnerFishWeights.fillets(sample,0)+" raw fillet(s) with a standard fillet knife.",INK);
            }else at=text(at,"Craft with a fillet knife to prepare raw fillets.",INK);
        }
        at=text(at,"Reading the water",GOLD);
        at=text(at,"Cast first or aim at water within 32 blocks before opening. Without either, the log uses your position. These are possible rod catches. Weather, other loot and custom rules can affect a cast.",INK);
        at=text(at,"Only new catches on your own line count. Finding a fish in storage, trading or catching it in a bucket leaves the record unchanged.",MUTED);
        if(page.omitted()>0)text(at,page.omitted()+" unsupported entries or biomes omitted.",MUTED);
        notes.arrange(scroll);
    }

    private void read(int delta){
        if(notes.children().isEmpty())return;
        reading=Math.clamp(reading+delta,0,notes.children().size()-1);
        setFocused(notes);notes.setFocused(notes.children().get(reading));
    }
    @Override public boolean keyPressed(KeyEvent e){
        int k=e.input();
        if(k==KEY_F && e.hasControlDown()){
            setFocused(search);search.moveCursorToEnd(false);search.setHighlightPos(0);return true;
        }
        if(getFocused()==notes){
            reading=Math.max(0,notes.children().indexOf(notes.getFocused()));
            if(k==KEY_F6 || k==KEY_LEFT){setFocused(search);return true;}
            if(k==KEY_UP || k==KEY_DOWN){read(k==KEY_UP?-1:1);return true;}
            if(k==KEY_HOME || k==KEY_END){read(k==KEY_HOME?-1000:1000);return true;}
            if(k==KEY_PAGEUP || k==KEY_PAGEDOWN){
                notes.setScrollAmount(notes.scrollAmount()+(k==KEY_PAGEUP?-1:1)*Math.max(12,notes.getHeight()-12));return true;
            }
        }else if(k==KEY_F6){read(0);return true;}
        boolean typing=getFocused()==search;
        if(!typing && k==KEY_BACKSPACE){onClose();return true;}
        if(typing || rows.contains(getFocused())){
            int index=typing?found.indexOf(current()):first+rows.indexOf(getFocused());
            if(k==KEY_UP || k==KEY_DOWN){move(index+(k==KEY_DOWN?1:-1));return true;}
            if(k==KEY_PAGEUP || k==KEY_PAGEDOWN){move(index+(k==KEY_PAGEDOWN?capacity:-capacity));return true;}
            if(k==KEY_RETURN || k==KEY_NUMPADENTER || !typing && k==KEY_RIGHT){
                if(index!=found.indexOf(current()))move(index);
                read(0);return true;
            }
        }
        return super.keyPressed(e);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(dy!=0 && mx>=l && mx<l+span && my>=y+78 && my<foot){
            if(dy<0 && next.active || dy>0 && previous.active)move(first+(dy<0?capacity:-capacity));return true;
        }
        return super.mouseScrolled(mx,my,dx,dy);
    }
    private void tank(GuiGraphicsExtractor g,Entry e){
        int a=r,b=y+40,end=r+span,base=b+picture,mid=a+span/2;
        g.fill(a,b,end,base,0xff744e32);
        g.fill(a+1,b+1,end-1,base-1,0xffdfb772);
        int[] sea={0xff51a5aa,0xff377f8f,0xff296676,0xff245362,0xff1e4351};
        for(int i=0;i<sea.length;i++)g.fill(a+3,b+3+(picture-6)*i/5,end-3,b+3+(picture-6)*(i+1)/5,sea[i]);
        for(int i=0;i<7;i++){
            int u=a+6+i*(span-25)/7,v=b+4+(i*7)%5;
            g.fill(u,v,u+8+i%4,v+1,0xff85c9bd);
        }
        for(int side:new int[]{-1,1}){
            for(int i=0;i<5;i++){
                int u=side<0?a+5+i*5:end-8-i*5;
                int length=(i*7+(side+1)*4)%(picture/3)+6;
                int colour=i%2==0?0xff428678:0xff326a63;
                g.fill(u,base-4-length,u+2,base-3,colour);
                for(int j=2;j<length-1;j+=4){
                    int dx=(j%8==2)?-2:2;
                    g.fill(u+dx,base-5-j,u+dx+2,base-2-j,colour);
                }
            }
        }
        for(int i=0;i<3;i++){
            int u=mid-picture/2-5+i*3,v=b+picture/2-i*6;
            g.fill(u,v,u+2,v+2,0xff82c9cf);
        }
        int scale=picture>=60?4:2;
        g.pose().pushMatrix();g.pose().translate(mid-8*scale,b+(picture-16*scale)/2);g.pose().scale(scale,scale);
        icon(g,e.id(),0,0);g.pose().popMatrix();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xac0d1018);book(g,x,y,w,h);
        String tally=ordered.stream().filter(e->e.count()>0).count()+"/"+ordered.size();
        g.text(font,"Angler’s log",l,y+20,INK,false);
        if(span>200)tally+=" recorded";
        g.text(font,tally,l+span-font.width(tally),y+20,GREEN,false);
        String label=found.isEmpty()?"0":(first+1)+"–"+Math.min(first+capacity,found.size())+" / "+found.size();
        g.text(font,label,l+(span-font.width(label))/2,foot-16,MUTED,false);
        Entry e=current();
        g.text(font,fit(font,e==null?"Fishing waters":name(e),span),r,y+20,INK,false);
        if(e!=null)tank(g,e);
    }
}
