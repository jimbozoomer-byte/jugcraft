package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Top down, front edge nearest the reader. Coordinates and ports come from placement geometry. */
public final class FactoryMapScreen extends FactoryPage {
    private final FactoryScreen parent;
    private final MachineBlock block;
    private final MachineForm form;
    private final MachineMenu regular;
    private final String name;
    private Direction front=Direction.NORTH;
    private int cols,rows,heightCount,layer,selected,scroll,capacity,split;
    private final boolean installed;
    private record Point(int col,int row,int floor) {}
    private record Port(String label,String detail,Point cell,FormSide side,int color) {}
    private final Map<Point,FormCell> cells=new LinkedHashMap<>();
    private final List<Port> ports=new ArrayList<>();
    private Point master;
    private String message;

    FactoryMapScreen(FactoryScreen parent,MachineBlock block,AbstractContainerMenu menu) {
        super(Component.literal("Port map"));
        this.parent=parent;
        this.block=block;
        this.name=new ItemStack(block).getHoverName().getString();
        form=block instanceof FormMachineBlock f?f.form():null;
        regular=menu instanceof MachineMenu m?m:null;
        installed=menu!=null;
        if(regular!=null)front=regular.front();
        if(menu instanceof FormMachineMenu m)front=m.front();
        if(form!=null)formMap();else normalMap();
        if(!ports.isEmpty())pick(0);
    }

    private static String word(Enum<?> key) {
        return ItemLayoutScreen.name(key.name().replace('_',' '));
    }

    private void formMap() {
        cols=form.width(); rows=form.depth(); heightCount=form.height();
        for(int i=0;i<form.positions();i++) {
            Point p=new Point(form.column(i),form.row(i),form.layer(i));
            cells.put(p,form.cell(i));
            if(i==form.controllerCell())master=p;
        }
        for(var port:form.ports()) {
            var k=port.kind();
            String detail=word(k);
            if(k.fluid())detail+=" · tank "+(port.target()+1);
            if(k.item())detail+=port.target()<0?" · all slots":" · slot "+(port.target()+1);
            String label=port.name().replaceFirst("_[0-9]+$","").replace('_',' ');
            label=Character.toUpperCase(label.charAt(0))+label.substring(1);
            ports.add(new Port(label,detail,new Point(port.column(),port.row(),port.layer()),port.side(),
                    k.fluid()?SKY:k.item()?MINT:GOLD));
        }
        message="Only marked faces accept connections. Keep striped spaces clear.";
    }

    private void normalMap() {
        var k=block.kind();
        var shape=k.footprint();
        if(regular!=null && regular.data(MachineBlockEntity.DATA_SIZE)==1)shape=Footprint.SINGLE;
        var offsets=shape.offsets();
        int left=offsets.stream().mapToInt(Vec3i::getX).max().orElseThrow();
        int near=offsets.stream().mapToInt(Vec3i::getZ).min().orElseThrow();
        int low=offsets.stream().mapToInt(Vec3i::getY).min().orElseThrow();
        for(int i=0;i<offsets.size();i++) {
            var v=offsets.get(i);
            var p=new Point(left-v.getX(),v.getZ()-near,v.getY()-low);
            cols=Math.max(cols,p.col+1); rows=Math.max(rows,p.row+1); heightCount=Math.max(heightCount,p.floor+1);
            cells.put(p,FormCell.STRUCTURE);
            if(i==0)master=p;
            PowerPort power=k.powerPort();
            if(power!=null && power.part()==i)
                ports.add(new Port("Power inlet","JE cable",p,FormSide.of(power.face(),Direction.NORTH),GOLD));
        }
        if(k.usesPower() && k.powerPort()==null)ports.add(new Port("Power inlet","JE cable on an exposed face",null,null,GOLD));
        if(k.isGenerator())ports.add(new Port("Generation","Check the JE output with a debugger",null,null,GOLD));
        if(k.isProcessor() && !k.isFluidProcessor()) {
            if(regular!=null) {
                var sides=SideConfig.of(regular.data(MachineBlockEntity.DATA_SIDES));
                for(var f:SideConfig.Face.values()) {
                    var mode=sides.mode(f);
                    boolean input=mode.input() && k.outputSlot()>0;
                    String action=mode.output()?(input?"In + ":"")+(sides.eject()?"push out":"take out"):input?"Input":"Closed";
                    var side=FormSide.of(SideConfig.direction(f,Direction.NORTH),Direction.NORTH);
                    ports.add(new Port(word(f)+" items",action,null,side,input || mode.output()?MINT:DIM));
                }
            } else ports.add(new Port("Item faces","Set inputs and outputs in Sides",null,null,MINT));
        }
        if(k.isFluidProcessor() || k.tankCapacity()>0 || k.tankFluid()!=null)
            ports.add(new Port("Fluid","Check individual faces with the debugger",null,null,SKY));
        message=installed?"Check a face with the Workshop Diagnostic Probe. Item settings here reflect the moment you opened the map.":
                "Standard footprint. Open this map at a machine to see its actual facing and item settings.";
        if(k==MachineKind.CHEMICAL_REACTOR)message="Use the top for the third input tank. Check other connections with the Workshop Diagnostic Probe.";
    }

    private void pick(int i) {
        selected=i;
        if(ports.get(i).cell!=null)layer=ports.get(i).cell.floor;
    }

    @Override public void tick() { parent.tick(); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    private void move(int delta) {
        scroll=Math.clamp(scroll+delta,0,Math.max(0,ports.size()-capacity));
        rebuildWidgets();
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        int delta=dy>0?-1:1;
        if(mx>=x+split)move(delta);
        else {layer=Math.clamp(layer+delta,0,heightCount-1); rebuildWidgets();}
        return true;
    }
    private String direction(Port p) {
        return p.side==null?"":word(p.side)+" / "+word(p.side.world(front));
    }

    @Override protected void init() {
        w=Math.min(510,width-8); h=Math.min(324,height-8);
        x=(width-w)/2; y=(height-h)/2; split=w*45/100;
        key(7,7,40,17,"Back",this::onClose);
        if(!installed)key(w-70,7,63,17,"Turn",()->{front=front.getClockWise(); rebuildWidgets();})
                .tip("Change preview compass direction");
        key(8,35,26,17,"−",()->{layer--; rebuildWidgets();}).active=layer>0;
        key(split-34,35,26,17,"+",()->{layer++; rebuildWidgets();}).active=layer+1<heightCount;
        capacity=Math.max(1,(h-101)/28);
        scroll=Math.clamp(scroll,0,Math.max(0,ports.size()-capacity));
        for(int i=scroll;i<Math.min(ports.size(),scroll+capacity);i++) {
            int index=i;
            Port p=ports.get(i);
            var button=key(split+4,34+28*(i-scroll),w-split-12,27,"",()->{pick(index);rebuildWidgets();});
            String which=p.cell==null?direction(p):"L"+(p.cell.floor+1)+"   "+direction(p);
            button.label(p.label+(which.isEmpty()?"":"   ·   "+which),p.detail,
                    p.label+"\n"+p.detail+"\n"+which,ItemStack.EMPTY,p.color);
            button.chosen=selected==i;
        }
        if(ports.size()>capacity) {
            key(split+4,h-66,27,16,"<",()->move(-capacity)).active=scroll>0;
            key(w-35,h-66,27,16,">",()->move(capacity)).active=scroll+capacity<ports.size();
        }
    }

    private void center(GuiGraphicsExtractor g,String s,int middle,int b,int color,int limit) {
        String label=ScreenKit.fit(font,s,limit);
        g.text(font,label,middle-font.width(label)/2,b,color,false);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG); g.fill(x,y,x+w,y+2,GOLD);
        text(g,name+"   /   "+cols+" wide   "+rows+" deep   "+heightCount+" high",x+55,y+12,GOLD,w-(installed?65:131));
        center(g,"Layer "+(layer+1)+"/"+heightCount,x+split/2,y+40,WHITE,split-72);
        center(g,"Back   "+word(front.getOpposite()),x+split/2,y+59,DIM,split-10);
        center(g,"Front   "+word(front),x+split/2,y+h-65,WHITE,split-10);
        int unit=Math.max(5,Math.min(39,Math.min((split-18)/cols,(h-145)/rows)));
        int a=x+(split-unit*cols)/2, b=y+69+(h-141-unit*rows)/2;
        Port port=ports.isEmpty()?null:ports.get(selected);
        for(var e:cells.entrySet()) {
            Point p=e.getKey();
            if(p.floor!=layer || e.getValue()==FormCell.ACCESS)continue;
            int u=a+p.col*unit,v=b+(rows-p.row-1)*unit;
            boolean lit=port!=null && p.equals(port.cell);
            g.fill(u,v,u+unit-1,v+unit-1,lit?0xff365363:FACE);
            if(e.getValue()==FormCell.CLEARANCE) {
                for(int i=1;i<unit-1;i+=4)g.fill(u+i,v+1,u+i+1,v+unit-2,0xff84572d);
                continue;
            }
            if(p.equals(master) && unit>=13)center(g,"C",u+unit/2,v+(unit-8)/2,WHITE,unit-2);
            for(Port other:ports)if(p.equals(other.cell))mark(g,u,v,unit,other.side,other==port?other.color:0xff79909a);
            if(lit)g.outline(u,v,unit-1,unit-1,port.color);
        }
        if(ports.size()>capacity)center(g,(scroll+1)+"–"+Math.min(ports.size(),scroll+capacity)+" / "+ports.size(),
                x+split+(w-split)/2,y+h-61,DIM,w-split-73);
        String where="C   Controller";
        if(port!=null && port.cell!=null) {
            var p=port.cell;
            where="Layer "+(p.floor+1)+"   ·   Column "+(p.col+1)+" from left   ·   Row "+(p.row+1)+" from front   ·   "+direction(port);
        } else if(port!=null && port.side!=null)where="All exposed faces on this side   ·   "+direction(port);
        text(g,where,x+9,y+h-45,port==null?WHITE:port.color,w-18);
        int line=y+h-31;
        for(var t:font.split(Component.literal(message+"   C marks the controller."),w-18)) {
            if(line>y+h-10)break;
            g.text(font,t,x+9,line,DIM,false); line+=10;
        }
    }

    private void mark(GuiGraphicsExtractor g,int x,int y,int n,FormSide side,int color) {
        switch(side) {
            case FRONT -> g.fill(x+2,y+n-5,x+n-3,y+n-1,color);
            case BACK -> g.fill(x+2,y,x+n-3,y+4,color);
            case LEFT -> g.fill(x,y+2,x+4,y+n-3,color);
            case RIGHT -> g.fill(x+n-5,y+2,x+n-1,y+n-3,color);
            case TOP,BOTTOM -> { if(n>=14)center(g,side==FormSide.TOP?"↑":"↓",x+n/2,y+3,color,n-2); }
        }
    }
}
