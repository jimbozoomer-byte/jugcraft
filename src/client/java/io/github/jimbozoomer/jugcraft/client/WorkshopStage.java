package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.joml.Quaternionf;

/** Iona and her moving line. A single local stage, with no ticking display entities or world edits.
 * Measurements are blocks relative to the top of the workbench floor. The visitor looks north. */
final class WorkshopStage {
    private static final Identifier METAL=texture("alloys"), WINDOW=texture("window"), DIAL=texture("dial"), CITY=texture("city");
    private static Identifier texture(String s){return Jugcraft.id("textures/misc/workshop/"+s+".png");}
    private static final int INK=0,BRASS=1,GOLD=2,BONE=3,WHITE=4,TEAL=5,MINT=6,BLUE=7,
            RUBY=8,ROSE=9,AMBER=10,CREAM=11,PLUM=12,MAUVE=13,STONE=14,BRONZE=15;
    // Only fixed geometry keys (five wheel sizes, nave, mantle and three worlds).
    private static final java.util.Map<String,WorkshopMesh> MESHES=new java.util.HashMap<>();
    private PoseStack pose=new PoseStack();
    private WorkshopMesh baking;
    private void rigid(String key,Runnable geometry){
        WorkshopMesh mesh=MESHES.get(key);
        if(mesh==null){
            var saved=pose;
            pose=new PoseStack();
            baking=mesh=new WorkshopMesh();
            geometry.run();
            baking=null;
            pose=saved;
            MESHES.put(key,mesh);
        }
        mesh.render(pose.last(),out);
    }
    private final VertexConsumer out;
    private final float time,look,tilt;
    private final Workshop.Book book;

    // Snapshot into the render submission. Never retain the player, level or a mutable
    // animation inside a deferred draw. The server alone records and delivers the gift.
    private record Flight(int core,float ticks){}
    private final Flight flight;
    private static final int LAND=34,FADE=50;
    private static int previous=-1,age,beat,design;
    private static java.lang.ref.WeakReference<net.minecraft.client.player.LocalPlayer> visitor=new java.lang.ref.WeakReference<>(null);
    private static void tick(Minecraft mc){
        var player=mc.player;
        var level=mc.level;
        if(player==null||level==null||!level.dimension().equals(Clockwork.REALM)||!Workshop.within(player.position())){
            previous=-1;
            return;
        }
        int made=Workshop.book(player).made();
        if(previous<0||visitor.get()!=player){
            visitor=new java.lang.ref.WeakReference<>(player);
            previous=made;age=FADE;beat=0;
            return;
        }
        int added=made&~previous;
        previous=made;
        if(added!=0){
            design=Integer.numberOfTrailingZeros(added);
            age=0;
        }else if(age<FADE){
            age++;
            if(age==13||age==LAND){
                float pitch=(age==LAND?1.34F:1.0F)*(1+.12F*design);
                level.playLocalSound(400.5,66.5,16.5,SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.BLOCKS,.48F,pitch,false);
                if(age==LAND)level.playLocalSound(400.5,66,16.5,SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS,.52F,.82F,false);
            }
        }
        // Quiet alternating escapements, anchored to the two sides of the nave.
        beat=(beat+1)%240;
        if(beat%60==0){
            boolean left=beat%120==0;
            level.playLocalSound(left?394:407,69,15,SoundEvents.COPPER_BULB_TURN_ON,
                    SoundSource.AMBIENT,.27F,left?.53F:.62F,false);
            if(beat==0)level.playLocalSound(400.5,70,10,SoundEvents.CHAIN_PLACE,SoundSource.AMBIENT,.16F,.5F,false);
        }
    }

    static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(WorkshopStage::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var mc=Minecraft.getInstance();
            if(mc.level==null||mc.player==null||!mc.level.dimension().equals(Clockwork.REALM))return;
            var eye=ctx.levelState().cameraRenderState.pos;
            if(!Workshop.within(eye))return;
            var book=Workshop.book(mc.player);
            boolean still=ConcordanceClientOptions.reducedMotion();
            // A full common cycle of all gear ratios, breaths, blinks and orbits is 7200 seconds.
            float t=still?0:(mc.level.getGameTime()%144000+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false))/20F;
            float look=still?0:(float)Math.atan2(eye.x-400.5,Math.max(1,eye.z-2));
            float tilt=still?.26F:Math.clamp((float)Math.atan2(81-eye.y,Math.max(1,eye.z-2)),-.35F,.46F);
            var stack=ctx.poseStack();
            stack.pushPose();
            stack.translate(400.5-eye.x,65-eye.y,16.5-eye.z);
            for(int i=0;i<6;i++){
                stack.pushPose();
                if(i<4)stack.rotate(Axis.YP.rotationDegrees(90*i));
                else stack.rotate(Axis.XP.rotationDegrees(i==4?90:-90));
                stack.translate(0,0,-49);
                ctx.submitNodeCollector().submitCustomGeometry(stack,RenderTypes.entityCutout(CITY),
                        (p,v)->{
                            vertex(p,v,-49.04F,-49.04F,0,0,1,-1);
                            vertex(p,v,49.04F,-49.04F,0,1,1,-1);
                            vertex(p,v,49.04F,49.04F,0,1,0,-1);
                            vertex(p,v,-49.04F,49.04F,0,0,0,-1);
                        });
                stack.popPose();
            }
            stack.pushPose();
            stack.translate(0,21,-26);
            ctx.submitNodeCollector().submitCustomGeometry(stack,RenderTypes.entityCutout(DIAL),
                    (p,v)->panel(p,v,14,14));
            stack.popPose();
            for(int side:new int[]{-1,1})for(int i=0;i<5;i++){
                stack.pushPose();
                if(i==0)stack.translate(side*21,15,-27.9);
                else{
                    stack.translate(side*24.9,14,-20+12*(i-1));
                    stack.rotate(Axis.YP.rotationDegrees(-side*90));
                }
                ctx.submitNodeCollector().submitCustomGeometry(stack,RenderTypes.entityCutout(WINDOW),
                        (p,v)->panel(p,v,5,14));
                stack.popPose();
            }
            Flight flight=still||previous<0||age>=FADE?null:
                    new Flight(design,age+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            ctx.submitNodeCollector().submitCustomGeometry(stack,RenderTypes.entityCutout(METAL),
                    (p,v)->new WorkshopStage(p,v,book,t,look,tilt,flight).draw());
            stack.popPose();
        });
    }

    private WorkshopStage(PoseStack.Pose root,VertexConsumer out,Workshop.Book book,float time,float look,float tilt,Flight flight){
        this.flight=flight;
        pose.last().pose().set(root.pose());
        pose.last().normal().set(root.normal());
        this.out=out;this.book=book;this.time=time;this.look=look;this.tilt=tilt;
    }
    private static void panel(PoseStack.Pose p,VertexConsumer v,float w,float h){
        vertex(p,v,-w,-h,0,0,1,-1);
        vertex(p,v,w,-h,0,1,1,-1);
        vertex(p,v,w,h,0,1,0,-1);
        vertex(p,v,-w,h,0,0,0,-1);
    }
    private static void vertex(PoseStack.Pose p,VertexConsumer v,float x,float y,float z,float u,float w,int tint){
        v.addVertex(p,x,y,z).setColor(tint).setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(p,0,.85F,.52F);
    }
    // Index bits select positive X, Y and Z. Counterclockwise faces, top lit from the left.
    private static final int[][] FACES={{4,5,7,6},{1,0,2,3},{0,4,6,2},{5,1,3,7},{6,7,3,2},{0,1,5,4}};
    private static final int[] SHADE={0xfff8f1ec,0xff817f99,0xffdab998,0xff827d96,0xffffffff,0xff615268};
    private void box(int material,double x,double y,double z,double w,double h,double d){
        paintedBox(material,-1,false,x,y,z,w,h,d);
    }
    // The front can carry a fitted enamel painting. Edges use the underlying metal.
    // Tall and wide faces share a long-grain strip, turning its UVs for horizontal rails.
    private void paintedBox(int material,int painting,boolean mirror,double x,double y,double z,double w,double h,double d){
        var p=pose.last();
        for(int f=0;f<6;f++){
            double width=f==2||f==3?d:w,height=f>=4?d:h;
            boolean portrait=f==0&&painting>=0;
            boolean wide=!portrait&&width>height*2;
            int tile=portrait?painting:material+((wide||height>width*2)?16:0);
            float u=(tile%8*64+1.5F)/512,v=(tile/8*64+1.5F)/512;
            for(int i=0;i<4;i++){
                int k=FACES[f][i];
                boolean right=i==1||i==2,bottom=i<2;
                if(portrait&&mirror)right=!right;
                emit(p,(float)(x+((k&1)==0?-w:w)*.5),(float)(y+((k&2)==0?-h:h)*.5),
                        (float)(z+((k&4)==0?-d:d)*.5),u+((wide?bottom:right)?61F/512:0),
                        v+((wide?!right:bottom)?61F/512:0),SHADE[f]);
            }
        }
    }
    // A tapered plate keeps its painting continuous all the way to the tip.
    // Corners follow FACES (bottom left/right, top left/right). Mirror by reversing
    // the corner pairs as well as the UVs so the outward winding stays unchanged.
    private void plate(int side,int material,int art,double z,double depth,
                       double ax,double ay,double bx,double by,double cx,double cy,double dx,double dy){
        var p=pose.last();
        for(int f=0;f<6;f++){
            int tile=f==0?art:material;
            for(int i=0;i<4;i++){
                int k=FACES[f][i],corner=(k&3)^(side<0?1:0);
                double x=switch(corner){case 0->ax;case 1->bx;case 2->cx;default->dx;};
                double y=switch(corner){case 0->ay;case 1->by;case 2->cy;default->dy;};
                boolean right=(i==1||i==2)^(side<0);
                emit(p,(float)(side*x),(float)y,(float)(z+((k&4)==0?-depth:0)),
                        (tile%8*64+(right?62.5F:1.5F))/512,(tile/8*64+(i<2?62.5F:1.5F))/512,SHADE[f]);
            }
        }
    }
    private void emit(PoseStack.Pose p,float x,float y,float z,float u,float v,int tint){
        if(baking==null)vertex(p,out,x,y,z,u,v,tint);
        else baking.add(p,x,y,z,u,v,tint);
    }
    private void at(double x,double y,double z){pose.pushPose();pose.translate(x,y,z);}
    private void end(){pose.popPose();}
    private void roll(double a){pose.rotate(Axis.ZP.rotation((float)a));}
    private void pitch(double a){pose.rotate(Axis.XP.rotation((float)a));}
    private void yaw(double a){pose.rotate(Axis.YP.rotation((float)a));}
    private void bar(int material,double x,double y,double z,double a,double b,double c,double width){
        double dx=a-x,dy=b-y,dz=c-z,len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        at((x+a)/2,(y+b)/2,(z+c)/2);
        pose.rotate(new Quaternionf().rotationTo(0,1,0,(float)(dx/len),(float)(dy/len),(float)(dz/len)));
        box(material,0,0,0,width,len,width);
        end();
    }
    private static double wave(double cycles){return Math.sin(cycles*Math.PI*2);}
    private void draw(){
        cathedral();
        at(0,0,-17);
        rigid("mantle",this::mantle);
        // The porcelain mask hangs forward from a long neck. Keep it clear of the shoulders.
        at(0,15.1+.11*wave(time/6),2.9);
        yaw(look*.82);
        pitch(tilt*.72+.018*wave(time/6));
        mask();
        end();
        for(int s:new int[]{-1,1})arm(s);
        end();
        // Both hands cup the visitor's own creation. Rotate the globe without rotating its light.
        at(0,3.95+.09*wave(time/5),-8.35);
        pose.scale(.91F,.91F,.91F);
        world(book.core(),book.sky());
        end();
        if(flight!=null)deliver(flight);
    }

    // A little copy detaches from Iona's globe, settles above II and folds into
    // a seal of twelve brass marks. Changing a dial cannot repaint it mid-flight.
    private void deliver(Flight f){
        double u=Math.min(1,f.ticks/LAND),travel=u*u*(3-2*u);
        double fade=Math.clamp((f.ticks-LAND)/(FADE-LAND),0F,1F);
        double arc=Math.sin(Math.PI*u);
        at(.74*arc,3.95-2.49*travel+.38*arc,-6.31+6.31*travel);
        for(int i=0;i<12;i++){
            double a=2*Math.PI*i/12+u*2.1;
            double r=.56+.35*arc+.33*fade;
            double size=(i%3==0?.074:.038)*(1-fade);
            at(r*Math.cos(a),r*Math.sin(a),0);
            roll(a);
            box(i%3==0?CREAM:GOLD,0,0,0,size*2,size,size);
            end();
        }
        float scale=(float)((.25-.082*travel)*(1-fade*fade));
        pose.scale(scale,scale,scale);
        world(f.core,(f.core+1)%3);
        end();
    }

    private void ring(double r,double width,double depth,int material,int sides){
        double span=(r+width/2)*2*Math.tan(Math.PI/sides);
        for(int j=0;j<sides;j++){
            at(0,0,0);roll(j*2*Math.PI/sides);
            box(material,0,r,0,span,width,depth);
            end();
        }
    }
    private void gear(double x,double y,double z,int n,double angle){
        at(x,y,z);roll(angle);
        rigid("gear"+n,()->wheel(n));
        end();
    }
    private void wheel(int n){
        double r=.28*n-.86;
        ring(r,.96,1.35,BRONZE,n);
        at(0,0,.67);ring(r-.24,.14,.13,BRASS,n);end();
        for(int j=0;j<n;j++){
            at(0,0,0);roll(j*2*Math.PI/n);
            box(BRASS,0,r+.87,0,.69,.85,1.24);
            if(j%4==0){
                box(BRONZE,0,r*.5,0,.64,r,.85);
                box(GOLD,0,r,.74,.21,.21,.12);
            }
            end();
        }
        box(BRASS,0,0,0,2.3,2.3,2);
        paintedBox(INK,38,false,0,0,1,1.94,1.94,.35);
    }

    private void cathedral(){
        // Match both the tooth pitch and the gap at each contact, including the mirrored side.
        double a=time*Math.PI/60;
        gear(0,21,-27,52,a);
        at(0,21,-25.74);
        for(int j=0;j<2;j++){
            at(0,0,0);roll(j==0?-a-1.24:2*a+.72);
            double len=j==0?9:11;
            box(BRASS,0,len*.5,0,.27,len,.25);
            box(GOLD,0,len*.5,.16,.08,len,.08);
            at(0,len,0);roll(Math.PI/4);box(GOLD,0,0,0,.7,.7,.27);end();
            end();
        }
        end();
        for(int s:new int[]{-1,1}){
            double phase=(76*Math.atan2(-s*18,-11.3)-Math.PI-52*a)/24;
            gear(s*18,9.7,-26.9,24,phase);
            gear(s*18,-1.5,-26.9,16,(Math.PI-24*phase)/16);
            gear(s*16,-3,-13,28,-s*a*2);
            gear(s*16,10.5,-13,20,s*a*2.8+Math.PI/20);
            rigid(s<0?"west":"east",()->aisle(s));
            // Bronze counterweights disappear below the stone gallery.
            for(int j=0;j<3;j++){
                double x=s*(12+j*1.15),y=5.2-j*1.7+.86*wave(time/12+j*.33);
                box(BRONZE,x,y+13,-19,.14,26,.14);
                box(BRASS,x,y,-19,.63,2.7,.63);
                box(GOLD,x,y+1.2,-19,.79,.12,.79);
            }
        }
    }
    private void aisle(int s){
        // Piers and pointed ribs run down both sides of the nave. Dark forms frame the lit glass.
        for(int bay=0;bay<5;bay++){
            double z=-26+bay*12;
            at(s*24,0,z);
            pier();
            end();
            for(int j=0;j<8;j++){
                double t=j/8.0,u=(j+1)/8.0;
                double x=24*Math.cos(t*1.5708),xx=24*Math.cos(u*1.5708);
                double y=22+15*Math.sin(t*1.35)+5*t,yy=22+15*Math.sin(u*1.35)+5*u;
                bar(INK,s*x,y,z,s*xx,yy,z,1.85);
                bar(STONE,s*x,y-.76,z+.62,s*xx,yy-.76,z+.62,.36);
                if(bay==0)bar(BRASS,s*x,y-.99,z+.79,s*xx,yy-.99,z+.79,.09);
            }
            if(bay<4){
                box(INK,s*25.6,8,z+6,1,43,12);
                box(STONE,s*24.7,-.2,z+6,.86,.66,12);
                box(BRASS,s*24.2,.15,z+6,.12,.12,12);
            }
        }
        at(s*15.6,0,-29);pier();end();
        box(INK,s*21,12,-28.6,13,56,.9);
        for(int j=0;j<3;j++){
            double x=s*(10.7+j*1.4),y=15+j*2.55+s*.8;
            double z=-10-j*2;
            chain(x,y,z);
        }
    }
    private void pier(){
        box(INK,0,10,0,2.8,53,2.8);
        for(int s:new int[]{-1,1}){
            box(STONE,s*1.21,10,1.4,.49,53,.42);
            box(STONE,s*1.4,10,-1.21,.42,53,.49);
        }
        for(int y:new int[]{-2,1,21,23,29}){
            box(STONE,0,y,0,3.7,.59,3.7);
            box(BRASS,0,y+.33,0,3.8,.09,3.8);
        }
    }
    private void chain(double x,double y,double z){
        box(BRONZE,x,(y+41)/2,z,.075,41-y,.075);
        box(BRASS,x,y,z,.6,.17,.6);
        box(AMBER,x,y-.56,z,.32,.89,.32);
        box(CREAM,x,y-.54,z,.34,.44,.34);
        box(BRASS,x,y-1,z,.6,.16,.6);
        box(GOLD,x,y-1.3,z,.13,.58,.13);
    }

    private void mantle(){
        // Layered cathedral vestments taper into the pit. A split high collar surrounds the neck.
        box(INK,0,-3,-2,12,19,6);
        box(BRONZE,0,10,.7,2.4,8,2.4);
        for(int j=0;j<9;j++)box(j%3==0?BRASS:INK,0,7+j*.68,.82+j*.12,2.93,.34,2.83);
        for(int s:new int[]{-1,1}){
            for(int i=0;i<6;i++){
                double x=1.2+i*1.56,top=6+i*.45;
                paintedBox(i%2==0?BLUE:INK,i==1?42:-1,s<0,s*x,top-10,-.26-i*.4,2.26,20,3.7);
                box(i==0?BRASS:STONE,s*(x-.64),top-10,1.65-i*.4,.12,20,.11);
                bar(BRONZE,s*(x-.8),top,-1,s*(x+1),top+2.6+i*.25,-2,1.4);
                box(BRASS,s*(x+1),top+2.6+i*.25,-2,.71,.71,.71);
            }
            for(int i=0;i<5;i++){
                // Overlapping pauldrons have narrow raised edges and riveted ends.
                at(s*(7.6+i*.65),7.3-i*.59,-.26);roll(-s*.23);
                box(i%2==0?TEAL:BLUE,0,0,0,4.9,.93,5.7);
                box(BRASS,0,.39,0,5,.18,5.82);
                for(int j=-1;j<=1;j++)box(GOLD,j*1.62,.04,2.9,.19,.19,.16);
                end();
            }
            for(int i=0;i<3;i++){
                double dz=2.15+i*.09;
                bar(i==1?GOLD:BRONZE,s*7.1,8-i*.37,dz,0,4.2-i*.37,dz,i==1?.14:.43);
            }
            for(int j=1;j<=11;j++){
                at(s*j*.58,3.35+j*.31,2.44);roll(Math.PI/4);
                box(j%3==0?GOLD:BRASS,0,0,0,.24,.24,.19);end();
            }
        }
        at(0,4,2.55);roll(Math.PI/4);
        box(BRASS,0,0,0,2.23,2.23,.34);
        box(INK,0,0,.23,1.91,1.91,.27);
        box(book.made()==7?CREAM:AMBER,0,0,.46,.73,.73,.24);
        end();
    }
    private void mask(){
        // Black velvet hood behind a tapered ivory face. The jaw is a separate suspended mechanism.
        box(INK,0,.45,-.82,9.9,9.3,5.7);
        box(BLUE,0,4.89,-.73,8.4,1.72,5.4);
        box(INK,0,5.97,-.72,6.1,1.04,4.6);
        paintedBox(BONE,33,false,0,2.25,1.76,8.1,3.76,2.36);
        box(INK,0,-.4,2.15,8.06,2.92,1.62);
        box(BRONZE,0,-1.91,1.88,3.32,2.2,1.84);
        plate(1,BONE,37,3.32,.56, -1.28,-3.59,1.28,-3.59, -2.26,-.89,2.26,-.89);
        box(INK,0,-3.41,2.26,4.41,1.05,1.15);
        for(int s:new int[]{-1,1}){
            ear(s);
            eye(s);
            // Paired, tilted porcelain plates frame the painted mouth. The repair lines,
            // gilded rims and drops of blue enamel are part of the surface.
            plate(s,BONE,32,3.37,.51, .98,-3.58,1.53,-3.84, 1.45,-1.17,4.06,-.59);
            // Temple hinges and long braided counterweights either side of the face.
            box(BRONZE,s*4.37,.02,1.8,1.08,2.55,2.4);
            paintedBox(BRASS,39,false,s*4.37,.18,3.08,1.07,1.07,.25);
            box(AMBER,s*4.37,.18,3.32,.15,.15,.07);
            for(int j=0;j<8;j++){
                double x=4.48+.21*Math.sin(j*1.32);
                box(j%2==0?BRONZE:BRASS,s*x,-1.44-j*.65,2.06,.48,.72,.52);
                if(j%3==0)box(GOLD,s*x,-1.63-j*.65,2.06,.64,.14,.68);
            }
            pendant(s*4.36,-6.94,2.06,.51,AMBER);
            // The mitre grows in stepped fins, leaving a slim strip of ivory above each brow.
            for(int j=0;j<5;j++){
                double x=.53+j*.96,y=2.38+.31*j,h=5.7-j*.83;
                paintedBox(j%2==0?BLUE:INK,35,s<0,s*x,y+h/2,2.41,1.09,h,1.51);
                box(GOLD,s*x,y,3.23,1.03,.18,.16);
                box(BRASS,s*(x+.39),y+h*.5,3.22,.13,h,.13);
                box(BRASS,s*x,y+h,2.6,.39,1.31,.6);
                box(GOLD,s*x,y+h+.67,2.6,.19,.66,.26);
                box(j<3&&(book.made()&(1<<j))!=0?CREAM:BRONZE,s*x,y+.51,3.24,.26,.28,.13);
            }
        }
        // A long wedge nose and a movable lower jaw with a tiny pendulum.
        at(0,-.23,3.44);pitch(-.34);
        plate(1,BONE,40,.44,.85, -.42,-1.68,.42,-1.68, -.23,1.68,.23,1.68);
        end();
        at(0,-4.1+.055*wave(time/4),2.95);
        paintedBox(BONE,36,false,0,0,0,2.59,1.1,.65);
        box(BONE,0,-.65,0,1.65,.32,.61);
        box(BRASS,0,-1.03,0,.68,.49,.39);
        pendant(0,-1.76,0,.32,GOLD);
        end();
        // A lens sunk into the brow opens when all three worlds have been made.
        at(0,3.72,3.51);roll(Math.PI/4);
        box(BRASS,0,0,0,2.42,2.42,.35);
        box(GOLD,0,0,.19,2.21,2.21,.13);
        paintedBox(INK,38,false,0,0,.31,1.96,1.96,.17);
        box(book.made()==7?AMBER:BRONZE,0,0,.49,1.15,1.15,.22);
        end();
        box(book.made()==7?CREAM:GOLD,0,3.72,4.14,.24,book.made()==7?1.19:.19,.13);
        box(GOLD,0,6.43,3.29,.14,2.76,.14);
    }
    private void pendant(double x,double y,double z,double r,int stone){
        box(BRASS,x,y+.71*r,z,.2*r,1.6*r,.2*r);
        at(x,y,z);roll(Math.PI/4);
        box(GOLD,0,0,0,r,r,.34*r);
        box(stone,0,0,.22*r,r*.59,r*.59,.18*r);
        end();
        box(BRASS,x,y-1.03*r,z,.17*r,1.11*r,.18*r);
    }
    private void eye(int s){
        at(s*2.07,-.05,3.07);roll(s*.18);
        // Deep empty sockets, with small suspended rings of light instead of painted eyeballs.
        paintedBox(INK,41,s<0,0,0,0,3.26,1.76,.42);
        bar(WHITE,-s*1.62,.56,.23,s*1.58,1.12,.23,.44);
        bar(BRASS,-s*1.62,.34,.44,s*1.58,.9,.44,.09);
        box(BONE,s*1.61,-.16,.17,.39,1.6,.64);
        box(BONE,-s*1.46,-.61,.19,.37,.74,.53);
        box(BRASS,0,-.96,.3,2.39,.11,.12);
        double blink=Math.clamp((1-Math.abs(wave(time/15)))*280,.045,1);
        at(-s*.21+look*.55,-.13, .38);
        pose.scale(1,(float)blink,1);
        paintedBox(INK,34,false,0,0,.025,1.04,1.04,.09);
        end();
        end();
    }
    private void ear(int s){
        // The copper channel, filigree and inner ridge share a single ear painting.
        at(s*4.45,.38,0);yaw(s*.14);
        plate(s,BONE,43,.62,.78, 0,-1.41,8.53,3.82, 0,1.84,8.53,4.03);
        for(int i=0;i<3;i++){
            double x=s*(2.23+i*.86),y=-.34+i*.54;
            box(GOLD,x,y,.4,.14,.91,.21);
            if(i==0)pendant(x,y-1.16,.4,.48,AMBER);
        }
        end();
    }

    private void arm(int s){
        // Broad sleeves end in brass cuffs. Five separate fingers curl towards the little world.
        bar(BLUE,s*9.5,5,-.4,s*11.4,-.6,5,3.76);
        box(BRONZE,s*11.4,-.6,5,3.42,3.42,3.42);
        paintedBox(GOLD,38,false,s*11.4,-.6,6.78,1.33,1.33,.19);
        bar(INK,s*11.4,-.6,5,s*6,2.1,8.8,2.41);
        for(int j=0;j<=8;j++){
            double f=j/8.0;
            at(s*(11.4-f*5.4),-.6+f*2.7,5+f*3.8);
            yaw(s*.61);roll(-s*.43);
            double d=2.96-f*.78;
            box(j==8?GOLD:j%3==0?BRASS:BRONZE,0,0,0,j==8?.17:.32,d,d);
            end();
        }
        at(s*5.7,2.44,8.98);
        roll(-s*(.16+.028*wave(time/6)));
        box(BRONZE,-s*.51,.13,0,2.02,1.1,2.75);
        box(BONE,-s*.51,.55,0,1.95,.42,2.69);
        for(int j=0;j<4;j++){
            double z=(j-1.5)*.69, bend=.14*wave(time/5+j*.13+s*.19);
            double reach=2.94-.25*Math.abs(j-1.4),lift=.32+.21*Math.abs(j-1.4);
            finger(-s*1.36,.39,z,-s*reach,lift,z*1.13,-s*(reach+.69+bend),lift+1.12,z*1.21,s);
        }
        finger(-s*.4,.64,-1.15,-s*1.14,2,-1.52,-s*2.05,2.48,-1.43,s);
        end();
    }
    private void finger(double x,double y,double z,double a,double b,double c,double i,double j,double k,int s){
        box(BRASS,x,y,z,.55,.55,.55);
        bar(BONE,x,y,z,a,b,c,.4);
        box(GOLD,a,b,c,.46,.46,.46);
        bar(WHITE,a,b,c,i,j,k,.33);
        box(BRASS,i,j,k,.36,.36,.36);
        bar(BONE,i,j,k,i+s*.09,j+.52,k-.05,.23);
    }
    private void globeFace(int face,float x,float y,float z,float width,int tint){
        // A neutral texel reserved in the alloy sheet carries the hand-selected planetary palette.
        for(int k:FACES[face]){
            emit(pose.last(),x+((k&1)==0?-width:width)*.5F,y+((k&2)==0?-width:width)*.5F,
                    z+((k&4)==0?-width:width)*.5F,.5F/512,.5F/512,tint);
        }
    }
    private void landscape(int core){
        WorkshopWorlds.bake(core,this::globeFace);
        switch(core){
            case 0 -> {
                // A striped lighthouse at the pole, with a golden lantern room.
                box(STONE,0,1.62,0,.68,.19,.68);
                for(int j=0;j<4;j++)box(j%2==0?WHITE:RUBY,0,1.76+j*.15,0,.39-j*.033,.16,.39-j*.033);
                box(BRASS,0,2.32,0,.56,.08,.56);
                box(CREAM,0,2.49,0,.31,.27,.31);
                box(BRASS,0,2.65,0,.48,.07,.48);
                box(RUBY,0,2.74,0,.29,.14,.29);
                box(GOLD,0,2.9,0,.07,.23,.07);
            }
            case 1 -> {
                for(int i=-1;i<=1;i++){
                    double h=i==0?.66:.32;
                    box(PLUM,i*.43,1.43+h/2,0,.48,h,.46);
                    box(ROSE,i*.43,1.45+h,0,.39,.09,.38);
                    box(AMBER,i*.43,1.49+h,0,.24,.06,.24);
                }
            }
            case 2 -> {
                box(BRASS,0,1.8,0,.19,.69,.19);
                for(int j=-1;j<=1;j++){
                    bar(BRONZE,0,1.85,0,j*.49,j==0?2.48:2.23,0,.13);
                    box(j==0?ROSE:TEAL,j*.48,j==0?2.5:2.22,0,.69,.53,.62);
                    box(ROSE,j*.48,j==0?2.61:2.33,0,.54,.48,.52);
                    box(WHITE,j*.48+.1,j==0?2.66:2.38,.27,.13,.12,.09);
                    box(RUBY,j*.48-.18,2.06,.32,.16,.16,.16);
                }
            }
        }
    }
    private void world(int core,int sky){
        at(0,0,0);
        yaw(time*Math.PI/15);
        rigid("world"+core,()->landscape(core));
        end();
        if(sky==2){
            roll(.31);pitch(1.2);ring(2.32,.21,.09,GOLD,32);
            ring(2.58,.07,.08,CREAM,32);
        }else{
            for(int s=0;s<=sky;s++){
                double orbit=time*Math.PI/15+s*Math.PI;
                at(2.29*Math.cos(orbit),1.33+.74*Math.sin(orbit),1.96*Math.sin(orbit));
                int mat=sky==0?AMBER:WHITE;
                box(mat,0,0,0,.61,.61,.61);
                box(mat,0,0,0,.79,.39,.39);
                box(mat,0,0,0,.39,.79,.39);
                if(sky==0){pitch(.42);ring(.65,.07,.07,GOLD,12);}
                end();
            }
        }
    }
}
