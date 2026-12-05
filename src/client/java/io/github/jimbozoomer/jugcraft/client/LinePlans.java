package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.ExampleLines;
import io.github.jimbozoomer.jugcraft.machine.ExampleLines.*;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

/** A pocket manual. A pin is just a client-side set of marks, never a placement command. */
public final class LinePlans extends FactoryPage {
    private final FactoryScreen parent;
    private final List<Line> plans=ExampleLines.all();
    private int page,step,split;
    private boolean testing;
    private Rotation turn=Rotation.NONE;

    LinePlans(FactoryScreen parent) {
        super(Component.literal("Build guides"));
        this.parent=parent;
        var pin=LineOutlines.pin();
        if(pin!=null) {
            page=pin.page();
            turn=pin.turn();
            step=pin.next();
        }
    }

    static LinePlans guide(int index) {
        var screen=new LinePlans(null);
        screen.page=index;
        screen.step=0;
        screen.turn=Rotation.NONE;
        return screen;
    }

    static ItemStack icon(Part part) {
        return part.block()==Blocks.WATER?new ItemStack(Items.WATER_BUCKET):new ItemStack(part.block());
    }
    static String name(Part part) {
        return part.block()==Blocks.WATER?"Water source":icon(part).getHoverName().getString().replace(" (Jimtafacts)","");
    }
    static String facing(Part p,Rotation turn) {
        if(p.facing()==null)return "Any facing";
        String d=p.front(turn).getName().toUpperCase(Locale.ROOT);
        return p.shaft()?"Axis "+(d.equals("EAST")||d.equals("WEST")?"E / W":"N / S"):"Front "+d;
    }
    private Line line() { return plans.get(page); }
    private Part part() { return line().parts().get(step); }
    private BlockPos pos(Part p) { return p.offset().rotate(turn); }
    private void select(int n) { step=n; testing=false; rebuildWidgets(); }
    private void layer(int delta) {
        for(int i=0;i<line().parts().size();i++)
            if(pos(line().parts().get(i)).getY()==pos(part()).getY()+delta){select(i);return;}
    }
    boolean pinned() {
        var pin=LineOutlines.pin();
        return pin!=null && pin.page()==page && pin.turn()==turn;
    }
    @Override public void tick() { if(parent!=null)parent.tick(); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override protected void init() {
        w=Math.min(462,width-8); h=Math.min(296,height-8);
        x=(width-w)/2; y=(height-h)/2; split=w*46/100;
        if(PipeTrail.get()!=null)key(w-210,7,80,17,"Clear route",()->{PipeTrail.clear();rebuildWidgets();})
                .tip("Last reading at "+PipeTrail.get().target());
        else if(SocketPin.get()!=null)key(w-210,7,80,17,"Clear socket",()->{SocketPin.set(null);rebuildWidgets();})
                .tip(SocketPin.get().label()+" · "+SocketPin.get().cell().toShortString());
        key(7,7,42,17,parent==null?"Done":"Back",this::onClose);
        key(w-127,7,47,17,"Parts",()->minecraft.gui.setScreen(new LineParts(this,line())));
        key(w-77,7,70,17,testing?"Placement":"Start + test",()->{testing=!testing;rebuildWidgets();});
        int group=page/4*4;
        int end=Math.min(group+4,plans.size());
        int strip=w-16-52;
        int next=end==plans.size()?0:end;
        key(w-57,28,50,19,next==4?"Drives >":next==8?"Alerts >":"< Basics",()->{page=next;turn=Rotation.NONE;select(0);})
                .tip(next==4?"Motor drive, Magnet link, Coal shaft and Loss bench":next==8?"Tank alarm, Full store, Cell warning and Auto refill":"Sun furnace, Spring tank, Coal to wire and Steam cascade");
        for(int i=group;i<end;i++) {
            int n=i,a=7+strip*(i-group)/(end-group);
            String label=w<375?List.of("Sun","Spring","Wire","Steam","Motor","Magnet","Coal","Loss","Bell","Store","Cell","Refill").get(i):plans.get(i).name();
            var k=key(a,28,7+strip*(i-group+1)/(end-group)-a-2,19,label,()->{page=n;turn=Rotation.NONE;select(0);});
            k.chosen=i==page;
            k.tip(plans.get(i).name()+"\n"+plans.get(i).start());
        }
        int top=line().parts().stream().mapToInt(p->pos(p).getY()).max().orElse(0);
        if(!testing) {
            key(7,51,20,16,"−",()->layer(-1)).active=pos(part()).getY()>0;
            key(split-25,51,20,16,"+",()->layer(1)).active=pos(part()).getY()<top;
            grid(null);
        }
        key(split+5,h-74,48,18,"Prev",()->select(step-1)).active=step>0;
        key(w-56,h-74,49,18,step+1<line().parts().size()?"Next":"Test",()->{
            if(step+1<line().parts().size())select(step+1);
            else {testing=true; rebuildWidgets();}
        }).active=step+1<line().parts().size()||!testing;
        key(7,h-26,61,19,"Turn 90°",()->{turn=turn.getRotated(Rotation.CLOCKWISE_90);rebuildWidgets();})
                .tip("Rotate the drawing clockwise about part 1. Pin again to change the marks in the world.");
        key(71,h-26,93,19,"Pin at my feet",()->{
            LineOutlines.pin(page,line(),minecraft.player.blockPosition(),turn);
            rebuildWidgets();
        }).tip("Start part 1 where you stand. Replaces the last pin. Hold the probe in either hand nearby to see outlines.");
        key(w-63,h-26,56,19,"Clear pin",()->{LineOutlines.clear();rebuildWidgets();}).active=LineOutlines.pin()!=null;
    }

    // Only cells on this layer are interactive. Keep the origin fixed between floors.
    private void grid(GuiGraphicsExtractor g) {
        int l=0,r=0,t=0,b=0;
        for(var p:line().parts()) {
            var at=pos(p);
            l=Math.min(l,at.getX()); r=Math.max(r,at.getX());
            t=Math.min(t,at.getZ()); b=Math.max(b,at.getZ());
        }
        int nx=r-l+1,nz=b-t+1,space=h-135,size=Math.min(42,Math.min((split-13)/nx,space/nz));
        int left=(split-size*nx)/2,top=78+(space-size*nz)/2;
        if(g!=null)for(int i=0;i<nx;i++)for(int j=0;j<nz;j++)
            g.fill(x+left+size*i,y+top+size*j,x+left+size*(i+1)-1,y+top+size*(j+1)-1,PANEL);
        for(int i=0;i<line().parts().size();i++) {
            var p=line().parts().get(i);
            var at=pos(p);
            if(at.getY()!=pos(part()).getY())continue;
            int n=i,a=left+(at.getX()-l)*size,d=top+(at.getZ()-t)*size;
            String tip=(i+1)+"  "+name(p)+"   /   "+facing(p,turn);
            if(g==null) {
                var k=addRenderableWidget(new net.minecraft.client.gui.components.Button(x+a,y+d,size-1,size-1,Component.literal(tip),key->select(n),message->message.get()){
                    @Override protected void extractContents(GuiGraphicsExtractor out,int mx,int my,float dt) {
                        if(isHovered()||isFocused())out.outline(getX(),getY(),getWidth(),getHeight(),WHITE);
                    }
                });
                k.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(tip)));
            } else {
                int u=x+a,v=y+d;
                int color=pinned()?LineOutlines.pin().color(i):DIM;
                g.fill(u,v,u+size-1,v+size-1,i==step?0xff285752:FACE);
                if(size>=20)g.item(icon(p),u+(size-16)/2,v+(size-16)/2);
                int aa=size<20?u+(size-6)/2:u+2,bb=size<20?v+(size-9)/2:v+2;
                g.fill(aa-1,bb-1,aa+6,bb+8,BG);
                g.text(font,""+(i+1),aa,bb,color,false);
                if(i==step)g.outline(u,v,size-1,size-1,GOLD);
                if(p.facing()!=null) {
                    var dir=p.front(turn);
                    for(int sign:p.shaft()?new int[]{1,-1}:new int[]{1}) {
                        int dx=dir.getStepX()*sign,dz=dir.getStepZ()*sign;
                        int m=u+size/2+dx*(size/2-2),o=v+size/2+dz*(size/2-2);
                        g.fill(m-1-Math.abs(dz)*2,o-1-Math.abs(dx)*2,m+1+Math.abs(dz)*2,o+1+Math.abs(dx)*2,SKY);
                    }
                }
            }
        }
    }

    private int paragraph(GuiGraphicsExtractor g,String s,int a,int b,int width,int col) {
        for(var chunk:font.split(Component.literal(s),width)) {
            g.text(font,chunk,a,b,col,false); b+=10;
        }
        return b;
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG);
        g.outline(x,y,w,h,FACE);
        text(g,"Build guides",x+57,y+12,GOLD,SocketPin.get()==null && PipeTrail.get()==null?w-188:w-272);
        if(!testing) {
            text(g,"Level "+(pos(part()).getY()+1),x+split/2-16,y+55,WHITE,55);
            text(g,"↑  North",x+split/2-19,y+69,SKY,64);
            grid(g);
        }
        int a=x+split+10,b=y+56,space=w-split-19;
        g.fill(x+split,y+50,x+w-7,y+h-78,PANEL);
        if(testing) {
            g.fill(x+7,y+50,x+split-3,y+h-78,PANEL);
            text(g,"START",x+13,b,GOLD,split-22);
            paragraph(g,line().start(),x+13,b+14,split-22,WHITE);
            text(g,"CHECK",a,b,MINT,space);
            paragraph(g,line().check(),a,b+14,space,WHITE);
        } else {
            var p=part();
            g.item(icon(p),a,b);
            b=Math.max(b+19,paragraph(g,name(p),a+21,b+3,space-21,WHITE)+3);
            text(g,facing(p,turn),a,b,SKY,space);
            var at=pos(p);
            text(g,pinned()?LineOutlines.pin().at(step).toShortString():"Offset   "+at.toShortString(),a,b+11,DIM,space);
            paragraph(g,p.setup(),a,b+26,space,WHITE);
        }
        text(g,(step+1)+" / "+line().parts().size(),x+split+(w-split)/2-12,y+h-68,DIM,40);
        g.fill(x+7,y+h-51,x+w-7,y+h-30,PANEL);
        var pin=LineOutlines.pin();
        text(g,pin==null?"Pin part 1. Hold the probe nearby to see outlines.":
                (pinned()?"Pinned":"Other pin")+"   /   "+pin.line().name()+"   /   "+pin.base().toShortString(),x+11,y+h-49,pinned()?MINT:GOLD,w-22);
        text(g,testing?"Use Placement to return to the drawing.":"Blue marks facing. Set fuel, sides and controls by hand.",x+11,y+h-39,DIM,w-22);
    }
}
