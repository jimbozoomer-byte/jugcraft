package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.snowmobile.RaceCourse;
import io.github.jimbozoomer.jugcraft.snowmobile.RaceEditor;
import io.github.jimbozoomer.jugcraft.snowmobile.RaceEditor.Action;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class RaceEditorScreen extends Screen {
    private final RaceEditor.Page page;
    private final RaceCourse course;
    private final String issue;
    private int gate,x,y,w,step;
    private Action confirming;

    private RaceEditorScreen(RaceEditor.Page page) {
        super(Component.literal("Course survey   /   "+page.survey().id()));
        this.page=page;
        course=page.survey().course();
        issue=course.issue();
        gate=page.gate();
    }
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RaceEditor.Page.TYPE,(page,ctx)->{
            if (ctx.client().level!=null) ctx.client().gui.setScreen(new RaceEditorScreen(page));
        });
    }
    @Override public boolean isPauseScreen() { return false; }

    private void turn(int delta) {
        gate+=delta;
        confirming=null;
        rebuildWidgets();
    }

    private void send(Action action) {
        if ((action==Action.REMOVE || action==Action.PUBLISH) && confirming!=action) {
            confirming=action;
            rebuildWidgets();
            return;
        }
        onClose();
        ClientPlayNetworking.send(new RaceEditor.Change(page.ticket(),gate,action));
    }

    private void button(int top,int col,int span,String text,String tip,boolean enabled,Runnable click) {
        int start=x+7+(w-12)*col/12,end=x+7+(w-12)*(col+span)/12-2;
        boolean confirm=text.equals("Confirm");
        boolean publish=text.equals("Publish");
        var b=new RaceButton(start,top,end-start,step-2,text,confirm?0xffffca73:publish?0xff91efbe:0xff74e9fb,
            ()->confirm || publish || text.equals("Limits on"),click);
        b.setTooltip(Tooltip.create(Component.literal(tip)));
        b.active=enabled;
        addRenderableWidget(b);
    }
    private void action(int top,int col,int span,String text,String tip,boolean enabled,Action a) {
        button(top,col,span,confirming==a?"Confirm":text,tip,enabled,()->send(a));
    }

    @Override protected void init() {
        w=Math.min(378,width-8);
        step=Math.clamp((height-82)/5,18,23);
        x=(width-w)/2;
        y=(height-74-5*step)/2;
        int t=y+20;
        boolean has=!course.gates().isEmpty();
        button(t,0,2,"<","Previous gate",gate>0,()->turn(-1));
        button(t,10,2,">","Next gate",gate+1<course.gates().size(),()->turn(1));
        t+=step+13;
        action(t,0,3,"Left edge","Mark a new left edge with one click. Keep the right edge.",has,Action.LEFT);
        action(t,3,3,"Right edge","Mark a new right edge with one click. Keep the left edge.",has,Action.RIGHT);
        action(t,6,3,"Move both","Mark both edges again, left first.",has,Action.MOVE);
        action(t,9,3,"Flip","Swap the edges to reverse this gate's arrow.",has,Action.FLIP);
        t+=step;
        double h=has?course.gates().get(gate).height():0;
        action(t,0,2,"H −0.5","Lower the ceiling by half a block.",has && h>.5,Action.LOWER);
        action(t,2,2,"H +0.5","Raise the ceiling by half a block.",has && h<32,Action.RAISE);
        action(t,4,3,"Insert after","Mark a new gate between this one and the next.",has && course.gates().size()<RaceCourse.MAX_GATES,Action.INSERT);
        action(t,7,3,"Start here","Make this the first gate of the loop. The order and arrows stay the same.",course.loop() && gate>0,Action.START);
        action(t,10,2,"Remove","Remove this gate from the draft.",has,Action.REMOVE);
        t+=step+11;
        action(t,0,4,course.loop()?"Loop":"Sprint","Switch between returning to gate 1 and finishing at the last gate. A sprint resets laps to one.",true,Action.MODE);
        action(t,4,4,course.bounded()?"Limits on":"Gates only","Toggle continuous side and height limits between gates.",true,Action.BOUNDS);
        action(t,8,2,"− lap","Remove one lap.",course.loop() && course.laps()>1,Action.LESS);
        action(t,10,2,"+ lap","Add one lap.",course.loop() && course.laps()<99,Action.MORE);
        t+=step+22;
        action(t,0,4,"Add at end","Close and mark the next gate, left then right.",course.gates().size()<RaceCourse.MAX_GATES,Action.APPEND);
        button(t,4,4,"View track","Close the menu. Outlines remain visible for one minute.",true,this::onClose);
        action(t,8,4,"Publish","Open the saved route for racing. A changed route gets its own standings.",issue.isEmpty(),Action.PUBLISH);
    }

    private String status() {
        if (confirming==Action.REMOVE) return "Remove gate "+(gate+1)+" from this draft? Press Confirm.";
        if (confirming==Action.PUBLISH) return "Open this course for racing? Previous editions keep their times.";
        return issue.isEmpty()?"Ready to publish. Check the arrows and blue edges before opening.":issue;
    }

    @Override public Component getNarrationMessage() {
        return getTitle().copy().append(" Gate "+(gate+1)+" of "+course.gates().size()+". "+status());
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x77061623);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int bottom=y+74+5*step;
        g.fill(x,y,x+w,bottom,0xff132a38);
        g.outline(x,y,w,bottom,0xff527186);
        g.fill(x,y,x+w,y+2,0xff67e7fa);
        g.text(font,font.plainSubstrByWidth(getTitle().getString(),w-62),x+9,y+7,0xffedfbff,false);
        g.text(font,"DRAFT",x+w-40,y+7,0xff67e7fa,false);
        String title="Mark the first gate",detail="Face forward. Use the wand on the left edge, then the right.";
        if (!course.gates().isEmpty()) {
            var gateInfo=course.gates().get(gate);
            var mid=gateInfo.middle();
            String role=gate==0?(course.loop()?"Start / finish":"Start"):
                (!course.loop() && gate==course.gates().size()-1?"Finish":"Checkpoint");
            title=role+"    "+(gate+1)+" / "+course.gates().size();
            detail=String.format(Locale.ROOT,"Height %.2f    Width %.1f    XYZ %.1f  %.1f  %.1f",
                gateInfo.height(),gateInfo.width(),mid.x,mid.y,mid.z);
        }
        g.text(font,title,x+(w-font.width(title))/2,y+20+(step-9)/2,0xffffd074,false);
        g.text(font,font.plainSubstrByWidth(detail,w-18),x+9,y+21+step,0xffdef5ff,false);
        String format=course.loop()?course.laps()+" lap"+(course.laps()==1?"":"s")+" back to gate 1":"One pass to the last gate";
        g.text(font,format,x+9,y+34+3*step,0xff76ddef,false);
        int line=y+45+4*step;
        for (var part:font.split(Component.literal(status()),w-18).stream().limit(2).toList()) {
            g.text(font,part,x+9,line,issue.isEmpty() && confirming==null?0xff91efbe:0xffffca73,false);
            line+=9;
        }
        super.extractRenderState(g,mx,my,delta);
    }
}
