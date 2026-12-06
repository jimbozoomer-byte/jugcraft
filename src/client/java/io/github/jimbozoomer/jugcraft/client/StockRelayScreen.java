package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.StockRelay;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class StockRelayScreen extends AbstractContainerScreen<StockRelay.Menu> implements ScreenKit.Fitted {
    private static final int FRAME=0xff102027,PANEL=0xff20353e,RULE=0xff39515a,WHITE=0xfff3f0df,
            BLUE=0xff7bd8ef,AMBER=0xffffc571,GREEN=0xff91ecb0,MUTE=0xffb1c6ca;
    private final Button[] keys=new Button[8];
    StockRelayScreen(StockRelay.Menu menu,Inventory inv,Component title) {super(menu,inv,title,296,211);}
    @Override public ScreenRectangle panelArea(){return new ScreenRectangle(leftPos,topPos,imageWidth,imageHeight);}
    private Button key(int x,int y,int w,String name,String tip,Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(name),b->action.run())
                .bounds(leftPos+x,topPos+y,w,17).tooltip(Tooltip.create(Component.literal(tip))).build());
    }
    private void send(int n){if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,n);}
    @Override protected void init() {
        super.init();
        key(268,6,18,"×","Close",this::onClose);
        for(int i=0;i<4;i++) {
            int n=i;
            keys[i]=key(12+146*(i/2)+103*(i%2),103,22,i%2==0?"−":"+",
                    (i%2==0?"Decrease ":"Increase ")+(i<2?"low":"high")+" limit",()->send(n));
        }
        keys[4]=key(10,128,130,"","Switch which limit turns the output on",()->send(4));
        String[] labels={"Empty   0 / 5","Refill   3 / 12","Full   10 / 15"};
        for(int i=0;i<3;i++){
            int n=i+5;
            keys[n]=key(10+i*93,158,90,labels[i],"Set both limits and keep the output mode",()->send(n));
        }
        key(197,183,89,"Build guides","Close and open four working alarm layouts",()->{
            onClose();minecraft.gui.setScreen(LinePlans.guide(8));
        });
        refresh();
    }
    private StockRelay.Setting last;
    private void refresh(){
        var a=menu.settings();
        if(a.equals(last))return;
        last=a;
        for(int i=0;i<keys.length;i++)keys[i].active=!a.edit(i).equals(a);
        keys[4].setMessage(Component.literal(a.fill()?"Power when low":"Power when high"));
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        refresh();
        extractBackground(g,mx,my,dt);
        super.extractRenderState(g,mx,my,dt);
        extractTooltip(g,mx,my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,FRAME);
        g.outline(leftPos,topPos,imageWidth,imageHeight,RULE);
    }
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int color){g.text(font,text,x,y,color,false);}
    private void center(GuiGraphicsExtractor g,String text,int x,int y,int color){label(g,text,x-font.width(text)/2,y,color);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {
        var a=menu.settings();
        int value=menu.input();
        String rear=menu.front().getOpposite().getName().toUpperCase(Locale.ROOT);
        String front=menu.front().getName().toUpperCase(Locale.ROOT);
        label(g,title.getString(),11,11,WHITE);
        label(g,"IN   "+rear,105,11,BLUE);
        label(g,"OUT   "+front,183,11,AMBER);
        g.fill(10,28,286,96,0xff09171e);
        label(g,value<0?"No reading":"Input   "+value+" / 15",17,35,WHITE);
        String out=menu.on()?"Sending 15":"Output off";
        label(g,out,279-font.width(out),35,menu.on()?GREEN:MUTE);
        for(int i=0;i<=15;i++){
            int x=13+17*i;
            boolean low=i<=a.low(),high=i>=a.high();
            int color=low?BLUE:high?AMBER:MUTE;
            g.fill(x,51,x+15,72,i==value?WHITE:low?0xff193e4e:high?0xff574029:PANEL);
            center(g,""+i,x+7,58,i==value?FRAME:color);
            g.fill(x,73,x+15,75,color);
            if(i==value)g.fill(x+3,48,x+12,51,WHITE);
        }
        center(g,a.fill()?"Turn on":"Turn off",53,81,BLUE);
        center(g,"Keep last state",148,81,MUTE);
        center(g,a.fill()?"Turn off":"Turn on",244,81,AMBER);
        center(g,"Low   "+a.low(),74,108,BLUE);
        center(g,"High   "+a.high(),220,108,AMBER);
        label(g,"On at "+(a.fill()?a.low()+" or less":a.high()+" or more"),154,128,GREEN);
        label(g,"Off at "+(a.fill()?a.high()+" or more":a.low()+" or less"),154,139,MUTE);
        label(g,value<0?"Face a meter into the rear.":"Use a meter, comparator or dust.",10,182,WHITE);
        label(g,value<0?"Missing input keeps output off.":"The front arrow sends power.",10,194,MUTE);
    }
}
