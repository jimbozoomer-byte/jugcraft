package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes.Route;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes.Step;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** One junction, read top to bottom. Never infer a recipe requirement from reading order. */
final class RouteTrace {
    private static final int MATERIAL=0xff80e5ec, WAY=0xffdcabf1, TIP=0xffb7c6d8, NOW=0xffffd37a;
    private record Edge(Step step, String reason, int color) {}

    private static Edge connection(Step earlier, Step later, boolean upstream) {
        if (earlier == later) return null;
        Step target=upstream ? earlier : later;
        if (!earlier.milestone() && !later.milestone()) {
            int amount=later.inputs().stream().filter(i->earlier.id().equals(i.fromStep()))
                    .mapToInt(i->i.count()).sum();
            if (amount>0) return new Edge(target,(upstream?"Input × ":"Uses × ")+amount,MATERIAL);
            if (earlier.item().equals(later.machine())) return new Edge(target,upstream?"Station":"Made here",MATERIAL);
            if (earlier.item().equals(later.tool())) return new Edge(target,upstream?"Tool":"Uses this tool",MATERIAL);
            if (later.alternatives().stream().anyMatch(a->earlier.item().equals(a.machine())))
                return new Edge(target,"Other station",WAY);
        }
        if (later.altNeeds().contains(earlier.id())) return new Edge(target,"Other route",WAY);
        if (later.needs().contains(earlier.id())) return new Edge(target,"Related step",TIP);
        return null;
    }

    private final ComposerScroll page;
    private final int x,width;
    private final Consumer<Step> jump;
    private int y;
    RouteTrace(ComposerScroll page,int width,Consumer<Step> jump) {
        this.page=page;
        this.width=width;
        this.x=page.getX()+(width>180?10:3);
        this.jump=jump;
    }
    private void caption(String s,int color) {
        var p=new BookArt.Paragraph(Component.literal(s).withColor(color&0xffffff),Minecraft.getInstance().font,width-3,color);
        p.setX(x);
        y+=page.add(p,y).getHeight()+4;
    }
    void draw(Route route,Step step) {
        var before=new ArrayList<Edge>();
        var after=new ArrayList<Edge>();
        for(var other:route.steps()){
            var input=connection(other,step,true);
            var output=connection(step,other,false);
            if(input!=null)before.add(input);
            if(output!=null)after.add(output);
        }
        caption("Where it comes from",MATERIAL);
        if(before.isEmpty())caption("No earlier route step is listed.",TIP);
        for(var edge:before)card(edge,false);
        int middle=y;
        card(new Edge(step,step.milestone()?"Milestone":"Selected",NOW),true);
        y+=5;
        caption("Where it leads",MATERIAL);
        if(after.isEmpty())caption("This branch ends here.",TIP);
        for(var edge:after)card(edge,false);
        y+=4;
        caption("Amounts follow the example recipe. Related steps suggest an order. Check the live recipe for server changes.",TIP);
        page.arrange(middle<page.getHeight()-42?0:Math.max(0,middle-page.getHeight()/2+16));
    }
    private void card(Edge edge,boolean active){
        page.add(new Branch(edge,active),y);
        y+=36;
    }
    private final class Branch extends Button {
        final Edge edge;
        final boolean current;
        Branch(Edge e,boolean selected){
            super(RouteTrace.this.x,0,RouteTrace.this.width,34,EncyclopediaRouteMap.name(e.step()).copy().append(" · "+e.reason()),
                    unused->jump.accept(e.step()),DEFAULT_NARRATION);
            edge=e;
            current=selected;
            setTooltip(Tooltip.create(getMessage().copy().append(selected?"\nShow on the full map":"\nTrace this step")));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            var f=Minecraft.getInstance().font;
            int a=getX(),b=getY(),w=getWidth(),color=edge.color();
            int stem=a+5;
            g.fill(stem,b,stem+1,b+36,0xff78869a);
            g.fill(stem,b+16,a+14,b+17,color);
            BookArt.star(g,stem,b+16,current?5:3,color);
            a+=12;w-=12;
            g.fill(a,b,a+w,b+34,current?0xff343e52:isHoveredOrFocused()?0xff2e4252:0xff161e30);
            g.fill(a,b,a+2,b+34,color);
            if(current||isHoveredOrFocused())g.outline(a,b,w,34,isHoveredOrFocused()?EncyclopediaScreen.INK:color);
            if(w<135){
                g.text(f,BookArt.fit(f,EncyclopediaRouteMap.name(edge.step()).getString(),w-9),a+5,b+4,EncyclopediaScreen.INK,false);
                BookArt.icon(g,edge.step().item().toString(),a+4,b+15);
                g.text(f,BookArt.fit(f,edge.reason(),w-26),a+22,b+19,color,false);
                return;
            }
            BookArt.icon(g,edge.step().item().toString(),a+5,b+9);
            g.text(f,BookArt.fit(f,EncyclopediaRouteMap.name(edge.step()).getString(),w-29),a+25,b+6,EncyclopediaScreen.INK,false);
            g.text(f,BookArt.fit(f,edge.reason(),w-29),a+25,b+19,color,false);
        }
    }
}
