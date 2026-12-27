package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import static io.github.jimbozoomer.jugcraft.space.OrbitalSurvey.*;

/** Three prints of the same mesa. Raking light casts a long shadow across
 * the western hollow. Noon exposes the eroded channels and the cheek path. */
final class SurveyScreen extends Screen {
    private static final int W=302,H=208,MAP=160,ICE=0xff87e4db,GOLD=0xffffc260,
            WHITE=0xfffff3dd,MUTED=0xffabc0cc,EDGE=0xff416174,DARK=0xff101d2c;
    private static final Identifier IMAGE=Jugcraft.id("dynamic/cydonia");
    private static final int[] ROCK={0xa96946,0xc57a4e,0xaa4d37,0x553035,0xfcd693,0x2982a0,0xa4ffff};
    private final OrbitalSurvey survey;
    private final OrbitalSurvey.Relief relief=new OrbitalSurvey.Relief();
    private int sun=2;
    private boolean marked;
    private DynamicTexture plate;
    private static Component text(String key,Object... args){
        return Component.translatable("survey.jugcraft."+key,args);
    }
    static void register(){
        ClientPlayNetworking.registerGlobalReceiver(TYPE,(scan,ctx)->{
            var mc=Minecraft.getInstance();
            if(mc.level!=null && mc.level.dimension().equals(Spaceflight.ORBIT))
                mc.gui.setScreen(new SurveyScreen(scan));
        });
    }
    private SurveyScreen(OrbitalSurvey survey){super(text("title"));this.survey=survey;}
    @Override public boolean isPauseScreen(){return false;}
    private final class Control extends Button {
        private final int index;
        Control(int x,int y,Component label,int index,OnPress press){
            super(x,y,113,19,label,press,DEFAULT_NARRATION);
            this.index=index;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            boolean selected=index==sun || index==3 && marked;
            boolean hot=isHovered() || isFocused();
            int accent=index==3 ? ICE : GOLD;
            int x=getX(),y=getY();
            g.fill(x,y,x+113,y+19,selected ? accent : hot ? 0xff35526b : 0xff203549);
            if(hot)g.outline(x,y,113,19,WHITE);
            if(index<3){
                int cx=x+12,cy=y+(index==1 ? 7 : 11),ink=selected ? DARK : GOLD;
                g.fill(cx-6,y+14,cx+7,y+15,ink);
                g.fill(cx-3,cy-2,cx+4,cy+2,ink);
                g.fill(cx-2,cy-3,cx+3,cy+3,ink);
                if(index!=1)g.fill(cx+(index==0 ? 4 : -5),cy-5,cx+(index==0 ? 6 : -3),cy-3,ink);
            }
            String name=getMessage().getString();
            g.text(font,name,index<3 ? x+26 : x+(113-font.width(name))/2,y+6,selected ? DARK : WHITE,false);
        }
    }
    @Override protected void init(){
        int x=(width-W)/2+178,y=(height-H)/2;
        for(int i=0;i<3;i++){
            int angle=i;
            addRenderableWidget(new Control(x,y+82+i*21,text("sun"+i),i,b->{sun=angle;expose();}));
        }
        addRenderableWidget(new Control(x,y+151,text(marked ? "hide" : "find"),3,b->{
            marked=!marked;
            b.setMessage(text(marked ? "hide" : "find"));
        }));
        addRenderableWidget(new Control(x,y+178,text("close"),4,b->onClose()));
        expose();
    }
    @Override public void removed(){
        if(plate!=null){
            minecraft.getTextureManager().release(IMAGE);
            plate=null;
        }
        super.removed();
    }
    private void expose(){
        if(plate==null){
            plate=new DynamicTexture(()->"Cydonia relief",SIZE,SIZE,true);
            minecraft.getTextureManager().register(IMAGE,plate);
        }
        NativeImage image=plate.getPixels();
        for(int z=0;z<SIZE;z++)for(int x=0;x<SIZE;x++)image.setPixel(x,z,color(x,z));
        plate.upload();
    }
    private int color(int x,int z){
        int h=relief.height(x,z),rock=relief.tone(x,z);
        if(rock==6)return 0xffdeffff;
        int east=1-sun;
        double dx=(relief.height(x-1,z)-relief.height(x+1,z))*.5;
        double dz=(relief.height(x,z-1)-relief.height(x,z+1))*.5;
        double light=(east*dx-.34*dz+(east==0 ? 1.7 : .68))
                /Math.sqrt((dx*dx+dz*dz+1)*(east==0 ? 3 : 1.58));
        boolean shadow=false;
        if(east!=0)for(int i=1;i<SIZE;i++){
            if(relief.height(x+east*i,z-Math.round(.34f*i))>h+.7*i){shadow=true;break;}
        }
        int fleck=(x*731+z*931+((x+z*7)^z)*19)%17;
        double value=.55+.54*Math.max(0,light)+h*.006+(fleck-8)*.009;
        if(shadow)value=.54+(fleck-8)*.006;
        int rgb=ROCK[rock];
        int r=Math.clamp(Math.round((rgb>>16)*value+(shadow ? 0 : 16)),0,255);
        int g=Math.clamp(Math.round(((rgb>>8)&255)*value),0,255);
        int b=Math.clamp(Math.round((rgb&255)*value+(shadow ? 24 : 6)),0,255);
        return 0xff000000 | r<<16 | g<<8 | b;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        int x=(width-W)/2,y=(height-H)/2,l=x+10,t=y+27;
        g.fill(x,y,x+W,y+H,EDGE);
        g.fill(x+1,y+1,x+W-1,y+H-1,DARK);
        g.text(font,title,l,y+10,GOLD,false);
        g.text(font,text("north"),x+W-12-font.width(text("north")),y+10,MUTED,false);
        g.fill(l-1,t-1,l+MAP+1,t+MAP+1,EDGE);
        g.blit(RenderPipelines.GUI_TEXTURED,IMAGE,l,t,0,0,MAP,MAP,MAP,MAP);
        int u=(mx-l)*SIZE/MAP,v=(my-t)*SIZE/MAP;
        boolean over=mx>=l && my>=t && u<SIZE && v<SIZE;
        if(marked || over){
            int a=marked ? EYE_X : u,b=marked ? EYE_Z : v;
            int px=l+(2*a+1)*MAP/(2*SIZE),py=t+(2*b+1)*MAP/(2*SIZE);
            for(int i:new int[]{-1,1}){
                g.fill(px+4*i,py,px+10*i,py+1,ICE);
                g.fill(px,py+4*i,px+1,py+10*i,ICE);
            }
            var q=survey.center().offset(a-SIZE/2,relief.height(a,b),b-SIZE/2);
            g.text(font,(a==EYE_X && b==EYE_Z ? text("eye").getString()+"  " : "")+q.toShortString(),l,y+193,ICE,false);
        }else g.text(font,text("hover"),l,y+193,MUTED,false);
        int right=x+179;
        g.text(font,text("district"),right,t,WHITE,false);
        g.text(font,survey.plaza().getX()+", "+survey.plaza().getZ(),right,t+13,ICE,false);
        int line=t+29;
        for(var row:font.split(text("key"),111)){
            g.text(font,row,right,line,MUTED,false);
            line+=10;
        }
        super.extractRenderState(g,mx,my,dt);
    }
}
