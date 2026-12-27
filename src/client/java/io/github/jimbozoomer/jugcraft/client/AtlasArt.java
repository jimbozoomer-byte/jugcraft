package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A single, shared sheet for the map. Scroll through a strip of arrowheads instead of
 * tessellating every link or drawing a separate quad for each pixel of every circle. */
final class AtlasArt {
    private static final Identifier SHEET = Jugcraft.id("dynamic/field_atlas");
    private static final int W = 1024, H = 512, CELL = 80, BAND = 336;
    static final int NORMAL = 0, DONE = 1, FOCUS = 2, FAINT = 3;
    private static final int[] RIM = {0xffc1c6c9, 0xff82e664, 0xff83f7fa, 0xff737782};
    private static final int[] LINK = {0xffb2a5a8, 0xff73da64, 0xff54d9df, 0xff646475};
    private static DynamicTexture texture;

    static void prepare() {
        if (texture != null) return;
        texture = new DynamicTexture(() -> "Jugcraft field guide", W, H, true);
        var image = texture.getPixels();
        for (int state = 0; state < 4; state++) {
            for (int shape = 0; shape < 3; shape++) plate(image, state, shape);
            for (int x = 0; x < W; x++) for (int y = 0; y < 16; y++) {
                int step = (x + Math.abs(y - 8)) % 16;
                double tone = y == 0 || y == 15 ? .41 : step < 2 ? .57 : step == 2 || y == 1 ? 1.13 : 1;
                image.setPixel(x, BAND + state * 16 + y, shade(LINK[state], tone));
            }
        }
        // Pixel check with a dark keyline so that it stays legible on bright item art.
        for (int y = 0; y < 40; y++) for (int x = 0; x < 40; x++) {
            double d = Math.min(distance(x, y, 5, 19, 14, 28), distance(x, y, 14, 28, 35, 7));
            image.setPixel(260+x, y, d < 3.7 ? 0xffbbf542 : d < 5.5 ? 0xff32570e : 0);
        }
        for (int y = 0; y < 256; y++) for (int x = 0; x < 256; x++)
            image.setPixel(512+x, y, x%64 == 0 || y%64 == 0 ? 0x2517212d :
                    x%16 == 0 || y%16 == 0 ? 0x1c111621 : (x/16 + y/16)%2 == 0 ? 0x04dce6ff : 0);
        // An isometric tile with a shaded edge, cut with the same pitch as block item models.
        int[] colors={0xff354869,0xff2d405f,0xff5bbebd,0xff285fa6,0xffd76627,0xffdeab5d};
        for(int i=0;i<colors.length;i++) for(int y=0;y<44;y++) for(int x=0;x<80;x++) {
            double dx=Math.abs(x-39.5), dy=y-19.5;
            double edge=dx+2*Math.abs(dy);
            boolean lip=dy>0 && dx+2*Math.abs(dy-4)<40;
            int color=edge>=40 ? lip ? shade(colors[i],x<40?.50:.62) : 0 :
                    shade(colors[i],edge>37?1.22:1-y*.003);
            image.setPixel(80*i+x,420+y,color);
        }
        // Eight moon faces. The dark side stays visible against a night sky.
        for(int p=0;p<8;p++) for(int i=0;i<32;i++) for(int j=0;j<32;j++) {
            double x=(i-15.5)/15.25, y=(j-15.5)/15.25;
            double radius=x*x+y*y;
            if(radius>1)continue;
            double edge=Math.sqrt(1-y*y)*Math.cos(Math.PI*p/4);
            boolean lit=p<4?x<edge:x>-edge;
            double crater=Math.min(Math.hypot(i-11,j-12)/4,Math.min(Math.hypot(i-19,j-23)/3,Math.hypot(i-25,j-10)/2));
            double shade=crater<.78?.73:crater<1.25?.88:1;
            int rgb=radius>.90 ? 0xff7192b5 : shade(lit?0xffffebbc:0xff344666,shade*(1-y*.10));
            for(int u=0;u<4;u++) image.setPixel(256+64*(p%4)+2*i+u%2,120+(p/4)*64+2*j+u/2,rgb);
        }
        // Two raised fluid tiles. Recess the surface slightly below the neighbouring block.
        for(int i=0;i<2;i++) for(int y=0;y<80;y++) for(int x=0;x<80;x++) {
            double d=Math.abs(x-39.5)/2;
            if(y<d || y>=80-d) continue;
            int color=i==0?0xff3988eb:0xffff8426;
            double t=y<40-d?1.09:x<40?.68:.85;
            if(y<40-d && (y<d+2 || y>37-d || (y/4*7+x/10)%9==0))
                color=i==0?0xff93dffa:0xffffd955;
            image.setPixel(800+80*i+x,y,shade(color,t));
        }
        for(int u=0;u<192;u++) for(int v=0;v<192;v++)
            image.setPixel(800+u,96+v,u%12==5 && v%12==5?0x354d95b1:0);
        Minecraft.getInstance().getTextureManager().register(SHEET, texture);
        texture.upload();
    }

    private static double distance(int x, int y, int ax, int ay, int bx, int by) {
        double dx = bx-ax, dy = by-ay;
        double t = Math.clamp(((x-ax)*dx+(y-ay)*dy)/(dx*dx+dy*dy), 0, 1);
        return Math.hypot(x-ax-t*dx, y-ay-t*dy);
    }

    private static int shade(int color, double v) {
        int rgb = 0xff000000;
        for (int i=0; i<24; i+=8) rgb |= Math.min(255,(int)(((color>>i)&255)*v)) << i;
        return rgb;
    }

    private static void plate(NativeImage image, int state, int shape) {
        for (int x = 0; x < CELL; x++) for (int y = 0; y < CELL; y++) {
            double a = Math.abs(x-39.5), b = Math.abs(y-39.5);
            double d = switch (shape) {
                case 1 -> Math.hypot(Math.max(0,a-26), Math.max(0,b-26)) + 26;
                case 2 -> Math.max(Math.max(a,b), (a+b)*.707107);
                default -> Math.hypot(a,b);
            };
            double light = Math.max(0, 1 - Math.hypot(x-36,y-31)/52);
            int base = switch (state) {
                case FAINT -> 0xff363841;
                case DONE -> 0xff46564c;
                case FOCUS -> 0xff446572;
                default -> 0xff54565c;
            };
            int pixel = d > 39.8 ? 0 : d > 38 ? 0xbf141824 :
                    d > (state == NORMAL || state == FAINT ? 35.8 : 34.4) ? shade(RIM[state],1.09-y*.0033) :
                    d > 33 ? shade(base,.74) : shade(base, .80 + .68*light + .12*y/CELL);
            image.setPixel(shape*CELL+x,state*CELL+y,pixel);
        }
    }

    private static void sprite(GuiGraphicsExtractor g, int x, int y, int w, int h, int u, int v, int sw, int sh) {
        g.blit(RenderPipelines.GUI_TEXTURED,SHEET,x,y,u,v,w,h,sw,sh,W,H);
    }

    static void grid(GuiGraphicsExtractor g,int x,int y,int width,int height) {
        prepare();
        g.fillGradient(0,0,width,height,0xc5394356,0xc025303f);
        for (int i=Math.floorMod(x,128)-128;i<width;i+=128)
            for (int j=Math.floorMod(y,128)-128;j<height;j+=128)
                sprite(g,i,j,128,128,512,0,256,256);
    }

    static void link(GuiGraphicsExtractor g, int x, int y, int tx, int ty, int state, float scale, int phase) {
        int length = (int)Math.round(Math.hypot(tx-x,ty-y));
        int h = Math.max(2,Math.round(4*scale));
        g.pose().pushMatrix();
        g.pose().translate(x,y).rotate((float)Math.atan2(ty-y,tx-x));
        for (int i=0; i<length; i+=60*h) {
            int span = Math.min(length-i,60*h);
            sprite(g,i,-h/2,span,h,16-phase,BAND+state*16,Math.max(1,span*16/h),16);
        }
        g.pose().popMatrix();
    }

    static void moon(GuiGraphicsExtractor g,int x,int y,int r,int phase) {
        sprite(g,x-r,y-r,2*r,2*r,256+(phase%4)*64,120+(phase/4)*64,64,64);
    }
    static void fluid(GuiGraphicsExtractor g,int x,int y,int half,boolean lava) {
        sprite(g,x-half,y-half-half/2,2*half,2*half,lava?880:800,0,80,80);
    }
    static void paper(GuiGraphicsExtractor g,int x,int y,int w,int h) {
        for(int i=0;i<w;i+=192) for(int j=0;j<h;j+=192) sprite(g,x+i,y+j,192,192,800,96,192,192);
    }

    static void tile(GuiGraphicsExtractor g,int x,int y,int half,int state) {
        sprite(g,x-half,y-half/2,half*2,half+Math.max(1,half/10),state*80,420,80,44);
    }

    static void item(GuiGraphicsExtractor g, ItemStack item, int x,int y,int size) {
        g.pose().pushMatrix();
        g.pose().translate(x-size/2,y-size/2).scale(size/16f);
        g.item(item,0,0);
        g.pose().popMatrix();
    }

    static void node(GuiGraphicsExtractor g, ItemStack stack, int x,int y,int r,int shape,int state,boolean done) {
        sprite(g,x-r,y-r,2*r,2*r,shape*CELL,state*CELL,CELL,CELL);
        item(g,stack,x,y,Math.max(4,Math.round(r*1.22f)));
        if (done) sprite(g,x+r/4,y-r-2,r,r,260,0,40,40);
    }
}
