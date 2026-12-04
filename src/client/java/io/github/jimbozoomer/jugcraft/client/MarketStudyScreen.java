package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.MarketStudies;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Two spreads per desk study. All diagrams use the actual items a player can look up. */
public final class MarketStudyScreen extends Screen {
    private record Page(String title,String text,String icons) {}
    private record Lesson(int cloth,List<Page> pages) {}
    private static final Map<String,Lesson> LESSONS=Map.of(
        "bakery",new Lesson(0xff963349,List.of(
            new Page("Sow a small plot","Use a hoe on dirt or grass. One water block in the center waters a flat nine by nine plot. Leave enough light and plant wheat seeds.","minecraft:iron_hoe minecraft:water_bucket minecraft:wheat_seeds"),
            new Page("Set some aside","Harvest golden wheat and replant the seeds. Keep 32 plain wheat for the bakery. Three extra wheat in a row make a loaf for the road.","minecraft:wheat minecraft:bread jugcraft:market_flour_scale"),
            new Page("Bring a basket","Find the City Commission Board by the market. Pick The Bakery and deliver what you carry. You can make several trips during the same order.","jugcraft:town_commission_board minecraft:wheat"),
            new Page("Collect the fee","Collect at the board once the order is full. Make space for the book. Party totals credit helpers, but each person earns their own pay.","jugcraft:market_baker_book jugcraft:market_windmill"))),
        "guards",new Lesson(0xff285775,List.of(
            new Page("Find a neighbor","Open the directory below or type /neighbors. Search a name or job. Work shows hours and a tip. Friends links to someone else in the market.","jugcraft:market_directory jugcraft:market_gatehouse"),
            new Page("Pin a public post","Choose Pin work post. Follow the turn hint and distance in the Overworld. The marker stays at the workplace even when the resident goes home.","jugcraft:market_compass minecraft:compass"),
            new Page("After closing","Try an inn for essentials if a shop is closed. Check the hours before returning. Open the directory again to clear a pin or choose another destination.","jugcraft:market_beacon minecraft:lantern"),
            new Page("Read the town news","News shows recent deliveries to the public board. Choose City Watch there for its supply order. Finish and collect before the cycle changes.","jugcraft:town_commission_board jugcraft:market_watch_book"))),
        "styx",new Lesson(0xff673975,List.of(
            new Page("Find the gardener","Crouch and speak to Styx with an empty main hand for field lessons. Keep eight spaces free for his one-time gift in ordinary conversation.","jugcraft:stolas_starflower jugcraft:market_garden_book"),
            new Page("Read the light","Place a Garden Light Reader beside a planted flower, facing away from the stem. Use it empty-handed to check growth and the actual light at the plant.","jugcraft:vesper_reader jugcraft:stolas_starflower"),
            new Page("Watch the moon","Check the Moon Phase Teaching Model for a forecast. Make observations at an Orrery Observatory with open sky above it.","jugcraft:vesper_lunar jugcraft:observatory"),
            new Page("Save a cutting","Grow spares before making lamps or mosaics. The conservatory commission takes eight plain Stolas Starflowers. Collect your journal at the board.","jugcraft:market_press jugcraft:town_commission_board"))),
        "workshop",new Lesson(0xff246052,List.of(
            new Page("Build a short line","Point a Hand Crank into an Iron Shaft. Continue in a straight line to a Dynamo and then a Ley Pylon. Use the full machines shown below.","jugcraft:hand_crank jugcraft:iron_shaft jugcraft:dynamo jugcraft:ley_pylon"),
            new Page("Read the output","Place a Ley Charge Meter beside the pylon, facing away from it. Turn the crank once. Wait five seconds and read the meter.","jugcraft:works_meter jugcraft:ley_pylon"),
            new Page("Check the load","On an empty isolated line expect one Ley Charge and 200 JE toward the next one. If the reading differs, look for other consumers on the line.","jugcraft:hand_crank jugcraft:works_meter"),
            new Page("Supply the workshop","Bring 16 plain Copper Wire to the Public Workshop order on the city board. Collect the manual and two Jugs. Desk models open these notes and use no power.","jugcraft:copper_wire jugcraft:market_power_book"))));
    private final Lesson lesson;
    private int spread,x,y,w,h;
    private Button previous,next;
    private static final int INK=0xff382331,GOLD=0xffefc978;
    private final ItemStack[][] examples=new ItemStack[4][];

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MarketStudies.Read.TYPE,(msg,ctx)->{
            if (ctx.client().player!=null && LESSONS.containsKey(msg.subject()))
                ctx.client().gui.setScreen(new MarketStudyScreen(msg.subject()));
        });
    }

    private MarketStudyScreen(String subject) {
        super(MarketStudies.book(subject).getHoverName());
        lesson=LESSONS.get(subject);
        for (int i=0;i<4;i++) examples[i]=java.util.Arrays.stream(lesson.pages.get(i).icons.split(" "))
            .map(id->new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)))).toArray(ItemStack[]::new);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public Component getNarrationMessage() {
        var a=lesson.pages.get(spread);
        var b=lesson.pages.get(spread+1);
        return Component.literal(title.getString()+". "+a.title+". "+a.text+" "+b.title+". "+b.text);
    }

    @Override protected void init() {
        w=Math.min(388,width-8)&~1;
        h=Math.min(216,height-6);
        x=(width-w)/2;
        y=(height-h)/2;
        previous=button(x+9,y+h-22,60,"Previous",()->turn(0));
        next=button(x+w-69,y+h-22,60,"Next",()->turn(2));
        button(x+w/2-53,y+h-22,106,"Find neighbors",()->{
            if (minecraft.player!=null) minecraft.player.connection.sendCommand("neighbors");
        });
        button(x+w-23,y+3,16,"×",this::onClose);
        turn(spread);
    }

    private void turn(int index) {
        spread=index;
        previous.active=spread!=0;
        next.active=spread==0;
    }


    private Button button(int a,int b,int size,String text,Runnable action) {
        return addRenderableWidget(new Button(a,b,size,16,Component.literal(text),v->action.run(),message->message.get()) {
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
                int color=!active?0xffac9982:isHoveredOrFocused()?0xffffffff:GOLD;
                g.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),0xff30222a);
                if (isFocused()) g.outline(getX(),getY(),getWidth(),getHeight(),color);
                g.text(font,getMessage(),getX()+(getWidth()-font.width(getMessage()))/2,getY()+4,color,false);
            }
        });
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xb3161016);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(x,y,x+w,y+h,lesson.cloth);
        g.outline(x,y,w,h,GOLD);
        g.text(font,title,x+10,y+7,0xfffff5da,false);
        for (int side=0;side<2;side++) {
            int i=spread+side,l=x+7+w/2*side,r=l+w/2-14,t=y+22,b=y+h-28;
            Page p=lesson.pages.get(i);
            g.fill(l,t,r,b+2,0xffb89167);
            g.fill(l,t,r,b,0xffffefcc);
            g.fill(side==0?r-3:l,t,side==0?r:l+3,b,0xffeed3a0);
            g.text(font,p.title,l+9,t+8,lesson.cloth,false);
            g.fill(l+9,t+20,r-9,t+21,0xffccac76);
            int line=t+27;
            for (var part:font.split(Component.literal(p.text),r-l-18)) {
                g.text(font,part,l+9,line,INK,false);
                line+=h<196?9:11;
            }
            int px=l+9;
            for (var stack:examples[i]) {
                g.fill(px-1,b-23,px+17,b-5,0xffefdab1);
                g.item(stack,px,b-22);
                if (mx>=px && mx<px+16 && my>=b-22 && my<b-6) g.setTooltipForNextFrame(font,stack,mx,my);
                px+=21;
            }
            g.text(font,Integer.toString(i+1),r-15,b-16,lesson.cloth,false);
        }
        super.extractRenderState(g,mx,my,delta);
    }
}
