package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.town.ApartmentTours.*;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The player stays at the desk while two fixed lenses frame the selected interior. */
public final class ApartmentTourScreen extends Screen {
    private static final int INK=0xff192827, PAPER=0xfff2ebda, BRASS=0xffdcb97b, MINT=0xffacd8c5;
    private View view;
    private final Entity originalCamera;
    private final CameraType originalPerspective;
    private final boolean hudWasHidden;
    private ArmorStand lens;
    private boolean reverse, ready, confirming, pending, serverClosed;
    private int retry;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(View.TYPE,(v,ctx)->{
            var mc=ctx.client();
            if (v.open() && mc.player!=null && mc.level!=null) {
                if (mc.gui.screen() instanceof ApartmentTourScreen old) old.onClose();
                mc.gui.setScreen(new ApartmentTourScreen(mc,v));
            } else if (mc.gui.screen() instanceof ApartmentTourScreen screen && v.ticket()>=screen.view.ticket()) {
                if (v.ended()) { screen.serverClosed=true; screen.onClose(); }
                else screen.update(v);
            }
        });
    }
    private ApartmentTourScreen(Minecraft mc,View v) {
        super(Component.literal("Apartment viewing"));
        view=v; originalCamera=mc.getCameraEntity(); originalPerspective=mc.options.getCameraType();
        hudWasHidden=mc.gui.hud.isHidden();
    }
    private void update(View next) {
        boolean moved=!view.room().equals(next.room()) || !view.lo().equals(next.lo()) || !view.hi().equals(next.hi());
        confirming=false; pending=false; view=next;
        if (moved) { reverse=false; positionCamera(); }
        rebuildWidgets();
    }
    @Override public Component getNarrationMessage() {
        return Component.literal(view.court()+". "+view.title()+". "+view.price()+" Jugs per week. "+view.notice());
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick() {
        if (minecraft.player==null || !minecraft.player.isAlive() || minecraft.player.hurtTime>0
                || originalCamera==null || originalCamera.level()!=minecraft.level) { onClose(); return; }
        if (!ready && !view.room().isEmpty() && ++retry%10==0) positionCamera();
    }
    private void positionCamera() {
        var level=minecraft.level;
        ready=false;
        if (level==null || view.room().isEmpty()) { restoreCamera(); return; }
        BlockPos lo=view.lo(), hi=view.hi();
        if (!level.hasChunkAt(lo) || !level.hasChunkAt(hi)) { restoreCamera(); return; }
        double x0=lo.getX(), z0=lo.getZ(), w=hi.getX()-x0+1, d=hi.getZ()-z0+1;
        double y=lo.getY()+Math.min(1.62,hi.getY()-lo.getY()+.52);
        // Prefer a wide diagonal with clear foreground. Furniture may block one or both corners.
        Vec3 best=null, target=null;
        double bestScore=-1;
        for (int i=0;i<8;i++) {
            int corner=((i%4)+(reverse?2:0))%4;
            double inset=i<4?.85:1.65;
            double u=Math.min(.42,inset/w), v=Math.min(.42,inset/d);
            double fx=corner==0 || corner==3?u:1-u, fz=corner<2?v:1-v;
            var eye=new Vec3(x0+w*fx,y,z0+d*fz);
            var aim=new Vec3(x0+w*(1-fx),y-.32,z0+d*(1-fz));
            if (!level.noCollision(new net.minecraft.world.phys.AABB(eye.x-.24,y-.20,eye.z-.24,eye.x+.24,y+.20,eye.z+.24))) continue;
            var hit=level.clip(new ClipContext(eye,aim,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,minecraft.player));
            double clear=eye.distanceTo(hit.getType()==HitResult.Type.MISS?aim:hit.getLocation());
            boolean preferredSide=i%4<2 && clear>=Math.min(w,d)*.35;
            double score=clear+(preferredSide?128:0)-i*.07;
            if (score>bestScore) { bestScore=score; best=eye; target=aim; }
        }
        if (best==null) { restoreCamera(); return; }
        if (lens==null) { lens=new ArmorStand(level,best.x,best.y,best.z); lens.setInvisible(true); lens.setNoGravity(true); }
        var look=target.subtract(best);
        float yaw=(float)Math.toDegrees(Math.atan2(-look.x,look.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(look.y,look.horizontalDistance()));
        lens.snapTo(best.x,best.y-lens.getEyeHeight(),best.z,yaw,pitch);
        lens.setOldPosAndRot();
        lens.yHeadRot=lens.yHeadRotO=yaw;
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        if (minecraft.getCameraEntity()!=lens) minecraft.setCameraEntity(lens);
        ready=true;
    }
    @Override public void removed() {
        if (!serverClosed && minecraft.getConnection()!=null && ClientPlayNetworking.canSend(Action.TYPE))
            ClientPlayNetworking.send(new Action(view.ticket(),Step.CLOSE));
        restoreCamera();
        minecraft.options.setCameraType(originalPerspective);
        if (minecraft.gui.hud.isHidden()!=hudWasHidden) minecraft.gui.hud.toggle();
        super.removed();
    }
    private void restoreCamera() {
        if (lens!=null && minecraft.getCameraEntity()==lens) {
            minecraft.setCameraEntity(originalCamera!=null && originalCamera.level()==minecraft.level && !originalCamera.isRemoved()
                ?originalCamera:minecraft.player);
        }
    }
    private void send(Step step) {
        if (pending) return;
        pending=true; confirming=false;
        ClientPlayNetworking.send(new Action(view.ticket(),step));
        rebuildWidgets();
    }
    private int margin() { return width<360?6:12; }
    private int panelWidth(){return Math.min(width-2*margin(),388);}
    private int left(){return (width-panelWidth())/2;}
    private int foot(){return height-margin()-58;}
    @Override protected void init() {
        if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle();
        if (!ready) positionCamera();
        int m=margin(), l=left(), w=panelWidth(), y=foot();
        button(width-m-46,m,46,18,"Close",false,this::onClose,true);
        if (view.total()==0) return;
        button(width-m-94,m+22,94,18,reverse?"Original angle":"Reverse angle",false,()->{
            reverse=!reverse; positionCamera(); rebuildWidgets();
        },!pending);
        int right=l+w-7, cy=y+33;
        int payWidth=Math.min(119,w/2);
        button(right-payWidth,cy,payWidth,20,confirming?"Confirm "+view.price()+" Jugs":
                (view.own()?"Renew":"Rent")+" · "+view.price()+" Jugs",true,()->{
            if (confirming) send(Step.SIGN);
            else { confirming=true; rebuildWidgets(); }
        },!pending);
        if (confirming) button(l+8,cy,57,20,"Cancel",false,()->{confirming=false;rebuildWidgets();},true);
        else {
            button(l+8,cy,29,20,"<",false,()->send(Step.PREVIOUS),!pending && view.total()>1);
            button(l+41,cy,29,20,">",false,()->send(Step.NEXT),!pending && view.total()>1);
        }
    }
    private void button(int x,int y,int w,int h,String label,boolean primary,Runnable action,boolean enabled) {
        var b=new TourButton(x,y,w,h,label,primary,action);
        b.active=enabled; addRenderableWidget(b);
    }
    private static final class TourButton extends Button {
        private final boolean primary;
        TourButton(int x,int y,int w,int h,String label,boolean primary,Runnable action) {
            super(x,y,w,h,Component.literal(label),b->action.run(),DEFAULT_NARRATION);
            this.primary=primary;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            var font=Minecraft.getInstance().font;
            boolean hover=active && isHoveredOrFocused();
            int x=getX(), y=getY(), w=getWidth(), h=getHeight();
            g.fill(x,y,x+w,y+h,primary?(hover?PAPER:BRASS):(hover?0xff40534c:0xff263735));
            g.outline(x,y,w,h,hover?PAPER:primary?BRASS:0xff66766a);
            g.text(font,getMessage(),x+(w-font.width(getMessage()))/2,y+(h-8)/2,primary?INK:active?PAPER:0xff9ca89c,false);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial) {}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial) {
        int m=margin(), l=left(), w=panelWidth(), y=foot();
        if (!ready) {
            g.fill(0,0,width,height,INK);
            g.centeredText(font,view.total()==0?"All apartments are currently occupied.":"Interior view unavailable",
                width/2,height/2-8,PAPER);
        }
        String court=view.court().toUpperCase(Locale.ROOT);
        int plateW=Math.min(width-2*m-52,Math.max(112,font.width(court)+29));
        g.fill(m,m,m+plateW,m+27,0xf21b2b2a); g.fill(m,m,m+2,m+27,BRASS);
        g.text(font,"LETTINGS",m+9,m+3,BRASS,false);
        g.text(font,court,m+9,m+15,PAPER,false);
        g.fill(l+2,y+2,l+w+2,y+60,0x60202020);
        g.fill(l,y,l+w,y+58,0xfa192827); g.fill(l,y,l+w,y+1,BRASS);
        String counter=view.number()+" / "+view.total();
        String dims=(view.hi().getX()-view.lo().getX()+1)+" × "+(view.hi().getZ()-view.lo().getZ()+1)+" blocks";
        String meta=view.total()==0?"":(view.own()?"Your lease":"Available")+"  ·  "+dims;
        int metaWidth=font.width(meta);
        String title=font.plainSubstrByWidth(view.title(),Math.max(16,(int)((w-metaWidth-29)/1.35)));
        g.pose().pushMatrix(); g.pose().translate(l+9,y+7); g.pose().scale(1.35f,1.35f);
        g.text(font,title,0,0,PAPER,false); g.pose().popMatrix();
        g.text(font,meta,l+w-9-metaWidth,y+9,MINT,false);
        String line=confirming?"Seven days · Balance "+view.balance()+" Jugs":view.notice().isEmpty()
            ? (view.total()==0?"Check back with the manager.":"Weekly lease · Balance "+view.balance()+" Jugs"):view.notice();
        g.text(font,font.plainSubstrByWidth(line,w-18),l+9,y+21,confirming?BRASS:PAPER,false);
        if (view.total()>0 && !confirming && w>230) g.text(font,counter,l+78,y+40,BRASS,false);
        super.extractRenderState(g,mx,my,partial);
    }
}
