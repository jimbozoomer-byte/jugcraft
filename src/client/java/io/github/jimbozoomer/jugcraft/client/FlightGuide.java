package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import io.github.jimbozoomer.jugcraft.space.Station;
import io.github.jimbozoomer.jugcraft.space.StationFittings;
import io.github.jimbozoomer.jugcraft.space.LunarChoir;
import io.github.jimbozoomer.jugcraft.space.LunarArchive;
import io.github.jimbozoomer.jugcraft.space.MoonDairy;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import io.github.jimbozoomer.jugcraft.space.FlightManual;
import io.github.jimbozoomer.jugcraft.space.FlightManual.*;
import com.mojang.blaze3d.platform.InputConstants;

/** Read from chat without taking over inventory input or opening a server menu. */
final class FlightGuide extends Screen {
    private static final Topic[] PAGES=FlightManual.pages().toArray(Topic[]::new);
    private static final int[] COLORS={0xffffbd71,0xff91cfff,0xffc0bbff,0xff57e4ce,0xffffdb79,0xffff9984,0xffb7e6be,0xffffab76,0xff8ce5ff,0xff66e0cb,0xffffce77,0xffe4bc97,0xffeba4ab};
    private enum Basket {
        MACHINES("machines","setup","extra",FlightManual.workshop()),
        STOCK("stock","inputs","power",FlightManual.stock()),
        BENCH("bench","body","result",FlightManual.supplies()),
        GATHER("gather","combined","field_footer",FlightManual.gathering());

        final String label,heading,footer;
        final java.util.List<Supply> items;
        Basket(String label,String heading,String footer,java.util.List<Supply> items){
            this.label="packing."+label;
            this.heading="packing."+heading;
            this.footer="packing."+footer;
            this.items=items;
        }
    }
    private Basket basket=Basket.BENCH;
    private int sheet;
    private static final int FIELD_ROWS=10;
    private java.util.List<Supply> shown(){
        if(basket!=Basket.GATHER)return basket.items;
        int start=sheet*FIELD_ROWS;
        return basket.items.subList(start,Math.min(start+FIELD_ROWS,basket.items.size()));
    }
    private int sheets(){return Math.ceilDiv(basket.items.size(),FIELD_ROWS);}
    private Component materialName(Supply s){
        return s.item()==net.minecraft.world.item.Items.OAK_PLANKS ? ui("packing.planks") : s.item().getDefaultInstance().getHoverName();
    }
    private Component tip(Supply s){
        var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.item());
        if(basket==Basket.GATHER)return ui("packing.field_tip."+id.getPath());
        if(basket==Basket.MACHINES)return ui("packing.machine_tip."+id.getPath());
        if(basket==Basket.BENCH && s.item()==net.minecraft.world.item.Items.IRON_INGOT)return ui("packing.tip.hull");
        return ui("packing.tip."+id.getPath());
    }
    private static final Identifier VENUS=Jugcraft.id("textures/gui/wayfarer_venus.png");
    private static final Identifier DISTRICTS=Jugcraft.id("textures/gui/lunar_almanac.png");
    private static final Identifier ART=Jugcraft.id("textures/gui/wayfarer_chart.png");
    private static final int W=292,H=214, GOLD=0xffffbb63, WHITE=0xfffff2d6, TEAL=0xff7be1db;
    private int page;
    private Button back,next;
    private int tab(){return PAGES[page].section().ordinal();}
    private static Component section(Section s){return ui("section."+s.name().toLowerCase(java.util.Locale.ROOT));}

    static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,access)->{
            var guide=ClientCommands.literal("flightguide").executes(ctx->open(-1));
            for (int i=0;i<PAGES.length;i++) {
                int index=i;
                guide.then(ClientCommands.literal(PAGES[i].key()).executes(ctx->open(index)));
            }
            guide.then(ClientCommands.literal("contents").executes(ctx->open(-1)));
            dispatcher.register(guide);
        });
        var topics=FlightManual.lookup(java.util.List.of(PAGES));
        ItemTooltipCallback.EVENT.register((stack,ctx,flags,lines)->{
            if (stack.is(CARD)) {
                var address=io.github.jimbozoomer.jugcraft.space.BerthCard.read(stack);
                lines.add(Component.literal(address==null ? "Use on Launch Plating to record a berth" : address.label()).withStyle(ChatFormatting.GOLD));
                lines.add(Component.literal("Place in the last cargo slot for this destination.").withStyle(ChatFormatting.GRAY));
            }
            String hint=stack.is(SELENITE.asItem()) ? "crystal"
                    : stack.is(LunarChoir.GIFT.asItem()) ? "gift"
                    : stack.is(MoonDairy.CAP.asItem()) ? "crop"
                    : stack.is(MoonDairy.FRESH.asItem()) || stack.is(MoonDairy.AGED.asItem()) ? "wheel"
                    : stack.is(MoonDairy.CURD.asItem()) || stack.is(MoonDairy.CREAM.asItem())
                        || stack.is(MoonDairy.GOLD.asItem()) ? "food" : null;
            if (stack.is(LunarChoir.CANTOR.asItem())) hint="cantor";
            for (var panel:LunarArchive.MURALS) if (stack.is(panel.asItem())) hint="mural";
            for (var song:LunarArchive.BOXES) if (stack.is(song.asItem())) hint="song";
            String fitting=stack.is(StationFittings.GAUGE.asItem()) ? "pressure_gauge"
                    : stack.is(StationFittings.GRATE.asItem()) ? "grating"
                    : stack.is(StationFittings.SIGN.asItem()) ? "bay_sign"
                    : stack.is(StationFittings.GUIDE.asItem()) ? "guide_light" : null;
            if (fitting!=null) lines.add(Component.translatable("block.jugcraft.orbital_"+fitting+".hint").withStyle(ChatFormatting.GOLD));
            if (hint!=null) lines.add(Component.translatable("choir.jugcraft.hint_"+hint).withStyle(ChatFormatting.GOLD));
            String topic=topics.get(stack.getItem());
            if (topic!=null) lines.add(ui("tip",topic).copy().withStyle(ChatFormatting.AQUA));
        });
    }

    private static int open(int page) {
        var mc=Minecraft.getInstance();
        mc.schedule(()->{ if (mc.player==null) return;
            if(page<0) GuideAtlas.show(null,"space");
            else mc.gui.setScreen(new FlightGuide(page)); });
        return 1;
    }

    private GuideAtlas parent;

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    private static String key(Section section){return "space/"+section.name().toLowerCase(java.util.Locale.ROOT);}

    static void addTrees(GuideAtlas atlas){
        var chart=atlas.tree("space","Spaceflight","Flight chart",FieldTrees.icon("orbital_fuel"));
        for(var s:Section.values()){
            var topics=java.util.Arrays.stream(PAGES).filter(p->p.section()==s).toList();
            if(topics.isEmpty())continue;
            var icon=topics.getFirst().examples()[0].asItem().getDefaultInstance();
            Section parent=switch(s){
                case FLIGHT -> null;
                case STATION,MOON,MARS,BELT,VENUS -> Section.FLIGHT;
                case SHORE,CUT,TEMPLES -> Section.MARS;
                default -> Section.MOON;
            };
            chart.node(key(s),icon,section(s).getString(),ui(topics.getFirst().key()).getString(),null,
                    ()->atlas.open(key(s),""),parent==null ? new String[0] : new String[]{key(parent)});
            var tree=atlas.tree(key(s),"Spaceflight",section(s).getString(),icon);
            for(int i=0;i<topics.size();i++){
                var topic=topics.get(i);
                int page=java.util.List.of(PAGES).indexOf(topic);
                var options=Minecraft.getInstance().options;
                String hint=topic.key().equals("packing") ? "Count the materials for a launch pad, lander, fuel and suit." :
                        ui(topic.key()+".body",options.keyInventory.getTranslatedKeyMessage(),options.keyShift.getTranslatedKeyMessage(),
                                options.keyJump.getTranslatedKeyMessage(),options.keySprint.getTranslatedKeyMessage()).getString();
                int from=switch(topic.key()){
                    case "helm" -> 3;
                    case "berth","home" -> 4;
                    case "vat","supper","orders","pollen","tarts","post_boat","shore","projection","zero","temple_building","ice_tender" -> i-1;
                    case "aging","fair" -> 2;
                    default -> 0;
                };
                tree.node(topic.key(),topic.examples()[0].asItem().getDefaultInstance(),ui(topic.key()).getString(),
                        hint,null,()->{
                            var guide=new FlightGuide(page);
                            guide.parent=atlas;
                            Minecraft.getInstance().gui.setScreen(guide);
                        },i==0 ? new String[0] : new String[]{topics.get(from).key()});
            }
        }
        chart.place("space/flight",0,0).place("space/station",0,-60).place("space/belt",-44,62)
                .place("space/venus",44,62).place("space/moon",-87,0).place("space/mars",87,0)
                .place("space/market",-114,-62).place("space/farm",-155,-18)
                .place("space/gate",-153,36).place("space/orchard",-98,71)
                .place("space/shore",142,0).place("space/cut",117,61).place("space/temples",117,-61);
    }

    private FlightGuide(int page) { super(ui("title")); this.page=Math.max(0,page);  }
    private static Component ui(String key,Object... args) {
        return Component.translatable("screen.jugcraft.flight_guide."+key,args);
    }
    private Component body() {
        var o=minecraft.options;
        if(PAGES[page].key().equals("packing"))return ui(basket.heading);
        return ui(PAGES[page].key()+".body",o.keyInventory.getTranslatedKeyMessage(),
                o.keyShift.getTranslatedKeyMessage(),o.keyJump.getTranslatedKeyMessage(),
                o.keySprint.getTranslatedKeyMessage());
    }
    @Override public Component getNarrationMessage() {
        var text=title.copy().append(". ").append(ui(PAGES[page].key())).append(". ").append(body());
        if(PAGES[page].key().equals("packing")){
            text.append(". ").append(ui(basket.label));
            if(basket==Basket.GATHER)text.append(". ").append(ui("packing.sheet",sheet+1,sheets()));
            for(var s:shown())text.append(". ").append(materialName(s))
                    .append(" "+carried(s)+"/"+s.needed()+". ").append(tip(s));
            text.append(". ").append(ui(basket.footer));
        }
        return text;
    }

    private final class Link extends Button {
        final int color;
        final boolean selected,center;
        Link(int x,int y,int width,int height,Component name,int color,boolean selected,boolean center,Runnable action){
            super(x,y,width,height,name,b->action.run(),DEFAULT_NARRATION);
            this.color=color;this.selected=selected;this.center=center;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean hot=active && (isHovered() || isFocused());
            int ink=!active ? 0xff748296 : selected ? 0xff101a2b : hot ? WHITE : color;
            g.fill(x,y,x+w,y+h,selected ? color : hot ? 0xff365071 : 0xff22334b);
            if(!center)g.fill(x,y,x+2,y+h,selected ? WHITE : color);
            if(hot)g.outline(x,y,w,h,WHITE);
            String label=font.plainSubstrByWidth(getMessage().getString(),w-12);
            g.text(font,label,x+(center ? (w-font.width(label))/2 : 7),y+(h-8)/2,ink,false);
        }
    }
    @Override protected void init(){
        int x=(width-W)/2,y=(height-H)/2,foot=y+H-26;
        if(PAGES[page].key().equals("packing")){
            for(var b:Basket.values()){
                int left=b==Basket.GATHER ? x+226 : x+120+54*b.ordinal();
                int top=b==Basket.GATHER ? y+7 : y+24;
                addRenderableWidget(new Link(left,top,b==Basket.GATHER ? 56 : 52,16,ui(b.label),TEAL,
                        basket==b,true,()->selectBasket(b)));
            }
        }
        if(PAGES[page].key().equals("packing") && basket==Basket.GATHER){
            addRenderableWidget(new Link(x+195,y+166,87,17,ui("packing.sheet",sheet+1,sheets()),TEAL,false,true,()->{
                sheet=(sheet+1)%sheets();
                rebuildWidgets();
                triggerImmediateNarration(false);
            }));
        }
        back=addRenderableWidget(new Link(x+9,foot,64,18,ui("back"),WHITE,false,true,()->turn(-1)));
        addRenderableWidget(new Link(x+76,foot,74,18,ui("contents"),TEAL,false,true,()->contents(PAGES[page].section())));
        addRenderableWidget(new Link(x+153,foot,63,18,Component.translatable("gui.done"),WHITE,false,true,this::onClose));
        next=addRenderableWidget(new Link(x+219,foot,64,18,ui("next"),WHITE,false,true,()->turn(1)));
        back.active=page>0;
        next.active=page<PAGES.length-1;
    }
    private void selectBasket(Basket selected){
        basket=selected;
        sheet=0;
        rebuildWidgets();
        triggerImmediateNarration(false);
    }
    private void contents(Section s){
        GuideAtlas.show(parent,key(s),PAGES[page].key());
    }
    private void select(int n){
        page=Math.clamp(n,0,PAGES.length-1);
        rebuildWidgets();
        triggerImmediateNarration(false);
    }
    private void turn(int delta){select(page+delta);}
    @Override public boolean keyPressed(KeyEvent event){
        if(event.key()==InputConstants.KEY_I){contents(PAGES[page].section());return true;}
        if(event.key()==InputConstants.KEY_LEFT){turn(-1);return true;}
        if(event.key()==InputConstants.KEY_RIGHT){turn(1);return true;}
        if(event.key()==InputConstants.KEY_HOME){select(0);return true;}
        if(event.key()==InputConstants.KEY_END){select(PAGES.length-1);return true;}
        return super.keyPressed(event);
    }
    private int carried(Supply s){
        return minecraft.player==null ? 0 : FlightManual.carried(s,minecraft.player.getInventory(),basket==Basket.GATHER);
    }
    private void packingList(GuiGraphicsExtractor g,int x,int y,int mx,int my){
        g.text(font,body(),x+12,y+48,WHITE,false);
        int i=0;
        var shown=shown();
        int rows=(shown.size()+1)/2;
        for(var s:shown){
            int left=x+11+(i/rows)*138,top=y+59+(i%rows)*(rows>6 ? 16 : 17);
            int have=carried(s);
            boolean complete=have>=s.needed();
            var amount=Math.min(have,999)+"/"+s.needed();
            var item=s.item().getDefaultInstance();
            int right=left+130-font.width(amount);
            g.fill(left,top,left+133,top+16,complete ? 0xff173c42 : 0xff1d2b40);
            g.item(item,left+1,top);
            g.text(font,font.plainSubstrByWidth(materialName(s).getString(),right-left-22),left+19,top+4,WHITE,false);
            g.text(font,amount,right,top+4,complete ? TEAL : GOLD,false);
            if(mx>=left && mx<left+133 && my>=top && my<top+16)
                g.setTooltipForNextFrame(font.split(materialName(s).copy().withStyle(ChatFormatting.GOLD)
                        .append("  "+have+"/"+s.needed()+"\n")
                        .append(tip(s).copy().withStyle(ChatFormatting.WHITE)),172),mx,my);
            i++;
        }
        g.text(font,ui(basket.footer),x+12,y+(rows>6 ? 174 : 166),TEAL,false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var topic=PAGES[page];
        if(parent!=null) parent.backdrop(g);
        int x=(width-W)/2,y=(height-H)/2,t=tab(),accent=COLORS[t];
        g.fill(x,y,x+W,y+H,0xff42637b);
        g.fill(x+1,y+1,x+W-1,y+H-1,0xff101a2b);
        g.fill(x+6,y+6,x+W-6,y+43,0xff20314a);
        if(t==Section.VENUS.ordinal())g.blit(RenderPipelines.GUI_TEXTURED,VENUS,x+8,y+8,0,0,108,33,108,33);
        else g.blit(RenderPipelines.GUI_TEXTURED,t<3 ? ART : DISTRICTS,x+8,y+8,0,33*(t<3 ? t : t-3),108,33,108,t<3 ? 99 : 297);
        if(topic.key().equals("packing"))g.text(font,ui("packing"),x+125,y+12,accent,false);
        else {
            g.text(font,section(topic.section()),x+125,y+14,accent,false);
            g.text(font,ui(topic.key()),x+125,y+28,WHITE,false);
        }
        if(topic.key().equals("packing")){
            packingList(g,x,y,mx,my);
        }else{
            int yy=y+51;
            var lines=font.split(body(),W-30);
            for(var line:lines){
                g.text(font,line,x+15,yy,WHITE,false);
                yy+=Math.clamp(101/Math.max(1,lines.size()),9,12);
            }
            int xx=x+14;
            for(var example:topic.examples()){
                g.fill(xx-1,y+156,xx+17,y+174,0xff23364c);
                var item=example.asItem().getDefaultInstance();
                g.item(item,xx,y+157);
                if(mx>=xx && mx<xx+16 && my>=y+157 && my<y+173)
                    g.setTooltipForNextFrame(font,item.getHoverName(),mx,my);
                xx+=21;
            }
            var number=(page+1)+" / "+PAGES.length;
            g.text(font,number,x+W-14-font.width(number),y+161,accent,false);
            int span=W-16;
            g.fill(x+8,y+179,x+8+span,y+180,0xff314861);
            g.fill(x+8,y+179,x+8+span*(page+1)/PAGES.length,y+180,accent);
        }
        super.extractRenderState(g,mx,my,dt);
    }
}
