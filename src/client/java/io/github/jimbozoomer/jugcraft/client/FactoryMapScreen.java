package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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
    private final FormMachineMenu formed;
    private final FactoryBook book;
    private final FactoryRoutes.Job job;
    private final BlockPos anchor;
    private final Map<Integer,List<Port>> alternatives=new HashMap<>();
    private final String name;
    private Direction front=Direction.NORTH;
    private int cols,rows,heightCount,layer,selected,scroll,capacity,split;
    private final boolean installed;
    private record Point(int col,int row,int floor) {}
    private record Port(String label,String detail,Point cell,FormSide side,int color,int tank,boolean output) {
        Port(String label,String detail,Point cell,FormSide side,int color) {this(label,detail,cell,side,color,-1,false);}
    }
    private final Map<Point,FormCell> cells=new LinkedHashMap<>();
    private final List<Port> ports=new ArrayList<>();
    private Point master;
    private String message;

    FactoryMapScreen(FactoryScreen parent,MachineBlock block,FactoryBook book,FactoryRoutes.Job job,AbstractContainerMenu menu) {
        super(Component.literal("Port map"));
        this.parent=parent;
        this.block=block;
        this.name=new ItemStack(block).getHoverName().getString();
        form=block instanceof FormMachineBlock f?f.form():null;
        regular=menu instanceof MachineMenu m?m:null;
        this.book=book;
        this.job=job!=null && job.station().equals(BuiltInRegistries.BLOCK.getKey(block))?job:null;
        formed=menu instanceof FormMachineMenu m?m:null;
        installed=regular!=null || formed!=null;
        anchor=regular!=null?MachineAnchor.read(regular::data,MachineBlockEntity.DATA_ANCHOR)
                :formed!=null?MachineAnchor.read(formed::data,FormMachineBlockEntity.DATA_ANCHOR):null;
        if(regular!=null)front=regular.front();
        if(menu instanceof FormMachineMenu m)front=m.front();
        if(form!=null)formMap();else normalMap();
        if(!ports.isEmpty()) {
            int first=0;
            while(first<ports.size() && liquid(ports.get(first))==null)first++;
            pick(first<ports.size()?first:0);
            scroll=Math.max(0,selected-1);
        }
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
                    k.fluid()?SKY:k.item()?MINT:GOLD,k.fluid()?port.target():-1,k.name().endsWith("_OUT")));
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
        message=installed?"Item settings reflect the moment you opened the map. Check a face with the Workshop Diagnostic Probe.":
                "Standard footprint. Open this map at a machine to see its actual facing and pin a socket.";
        if(k.isFluidProcessor()) sharedSockets(shape);
        else if(k.tankCapacity()>0 || k.tankFluid()!=null)
            ports.add(new Port("Fluid","Check individual faces with the debugger",null,null,SKY));
        if(k==MachineKind.CHEMICAL_REACTOR)message="Feed input 3 from above. The top also serves inputs 1 and 2. Other face cycles valid positions.";
    }

    private void sharedSockets(Footprint shape) {
        var spec=block.kind().fluidSpec();
        Set<MachineSockets.Socket> used=new HashSet<>();
        for(int i=0;i<spec.tanks();i++) {
            boolean out=!spec.isInput(i);
            int tank=out?i-spec.inputTanks().size():i;
            var options=MachineSockets.options(block.kind(),shape,tank,out);
            if(options.isEmpty())continue;
            List<Port> choices=new ArrayList<>();
            int preferred=0;
            for(var socket:options) {
                var v=shape.offsets().get(socket.part());
                var at=new Point(master.col-v.getX(),master.row+v.getZ(),master.floor+v.getY());
                String label=(out?"Outlet ":"Intake ")+(tank+1);
                var port=new Port(label,out?"Delivery face":"Supply face",at,socket.side(),out?GOLD:SKY,tank,out);
                if(used.contains(options.get(preferred)) && !used.contains(socket))preferred=choices.size();
                choices.add(port);
            }
            used.add(options.get(preferred));
            alternatives.put(ports.size(),choices);
            ports.add(choices.get(preferred));
        }
        message="Shared ports. Other face cycles valid positions. The drawing suggests a connection. It does not lock a valve.";
    }
    private void other(int by) {
        var choices=alternatives.get(selected);
        int i=choices.indexOf(ports.get(selected));
        ports.set(selected,choices.get(Math.floorMod(i+by,choices.size())));
        pick(selected);
        rebuildWidgets();
    }
    private FactoryRoutes.Part liquid(Port p) {
        if(job==null || p.tank<0)return null;
        return (p.output?job.out():job.in()).stream().filter(v->v.fluid() && v.tank()==p.tank).findFirst().orElse(null);
    }
    private String jobLine(Port p) {
        var v=liquid(p);
        if(v==null)return p.tank>=0 && job!=null?"Unused in this recipe":p.detail;
        String action=p.output?"Out":v.role()==FactoryRoutes.Role.RETAINED?"Keep":"In";
        return action+"   "+book.label(v);
    }
    private String live(Port p) {
        if(!installed || p.tank<0)return "";
        var spec=form!=null?form.tanks():block.kind().fluidSpec();
        int index=p.tank+(p.output?spec.inputTanks().size():0);
        int amount=formed!=null?formed.tankAmount(index):regular.tankAmount(index);
        int id=formed!=null?formed.tankFluid(index):regular.tankFluid(index);
        int promised=formed!=null && p.output?formed.tankReserved(index):0;
        var registry=BuiltInRegistries.FLUID;
        var fluid=registry.byId(id);
        String name=id==0 || fluid==null?"Empty":ItemLayoutScreen.name(registry.getKey(fluid).getPath().replace('_',' '));
        int capacity=spec.capacity(index);
        String status=name+"   "+amount+" / "+capacity+" mB";
        if(promised>0)status+="   +"+promised+" reserved";
        var want=liquid(p);
        if(want==null)return status;
        if(id!=0 && fluid!=null && !want.choices().contains(registry.getKey(fluid)))return "Different liquid   /   "+status;
        if(!p.output && amount<want.amount())return "Next batch needs "+(want.amount()-amount)+" mB more   /   "+status;
        if(p.output && capacity-amount-promised<want.amount())return "Next batch needs space   /   "+status;
        return status;
    }
    private SocketPin marker(Port p) {
        if(anchor==null || p.cell==null || p.side==null || minecraft.level==null)return null;
        var pos=MachineAnchor.at(anchor,front,p.cell.col-master.col,p.cell.row-master.row,p.cell.floor-master.floor);
        return new SocketPin(minecraft.level.dimension(),block,anchor,front,pos,p.side.world(front),p.label,jobLine(p),p.output);
    }
    private void controls() {
        if(ports.isEmpty())return;
        Port p=ports.get(selected);
        var marker=marker(p);
        if(marker!=null) {
            String coords=marker.cell().toShortString()+"   /   "+word(marker.side());
            boolean same=marker.equals(SocketPin.get());
            key(w-85,7,77,17,same?"Unpin face":"Pin face",()->{
                SocketPin.set(same?null:marker);
                rebuildWidgets();
            }).tip(coords+"\nHold the Workshop Diagnostic Probe to see the face and flow direction. Use it in air to clear.");
        }
        var options=alternatives.get(selected);
        if(options!=null && options.size()>1) {
            String count=(options.indexOf(p)+1)+" / "+options.size();
            key(8,h-46,18,16,"<",()->other(-1)).tip("Previous connection · "+count);
            key(28,h-46,split-36,16,"Other face",()->other(1)).tip("Next connection · "+count+". Only exposed positions on the correct layer are offered.");
        }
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
        controls();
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
            var v=liquid(p);
            String shortFace=w<410 && p.cell!=null?"L"+(p.cell.floor+1)+" "+word(p.side.world(front)):which;
            button.label(p.label+(shortFace.isEmpty()?"":"   ·   "+shortFace),jobLine(p),
                    p.label+"\n"+p.detail+"\n"+which+"\n"+jobLine(p)+(v==null?"":" per batch"),
                    v==null?ItemStack.EMPTY:book.first(v).icon(),p.color);
            button.chosen=selected==i;
        }
        if(ports.size()>capacity) {
            key(split+4,h-66,27,16,"<",()->move(-capacity)).active=scroll>0;
            key(w-35,h-66,27,16,">",()->move(capacity)).active=scroll+capacity<ports.size();
        }
    }

    private int cellSize() {return Math.max(5,Math.min(39,Math.min((split-18)/cols,(h-145)/rows)));}
    private int gridLeft(int size){return x+(split-size*cols)/2;}
    private int gridTop(int size){return y+69+(h-141-size*rows)/2;}

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice) {
        if(e.button()==InputConstants.MOUSE_BUTTON_LEFT) {
            int n=cellSize();
            int col=(int)Math.floor((e.x()-gridLeft(n))/n);
            int row=rows-1-(int)Math.floor((e.y()-gridTop(n))/n);
            Point hit=new Point(col,row,layer);
            // Repeated taps cycle sockets that share a casing.
            for(int offset=1;offset<=ports.size();offset++) {
                int i=(selected+offset)%ports.size();
                if(hit.equals(ports.get(i).cell)) {
                    pick(i);
                    if(i<scroll || i>=scroll+capacity)scroll=i;
                    rebuildWidgets();
                    return true;
                }
            }
            // On a shared casing, allow choosing a different exposed part straight from the drawing.
            var choices=alternatives.get(selected);
            if(choices!=null)for(int k=1;k<=choices.size();k++) {
                if(hit.equals(choices.get((choices.indexOf(ports.get(selected))+k)%choices.size()).cell)) {
                    other(k);
                    return true;
                }
            }
        }
        return super.mouseClicked(e,twice);
    }

    private void center(GuiGraphicsExtractor g,String s,int middle,int b,int color,int limit) {
        String label=ScreenKit.fit(font,s,limit);
        g.text(font,label,middle-font.width(label)/2,b,color,false);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG); g.fill(x,y,x+w,y+2,GOLD);
        String dimensions=w<410?cols+"×"+rows+"×"+heightCount:cols+" wide   "+rows+" deep   "+heightCount+" high";
        text(g,name+"   /   "+dimensions,x+55,y+12,GOLD,w-(installed?147:131));
        center(g,"Layer "+(layer+1)+"/"+heightCount,x+split/2,y+40,WHITE,split-72);
        center(g,"Back   "+word(front.getOpposite()),x+split/2,y+59,DIM,split-10);
        center(g,"Front   "+word(front),x+split/2,y+h-65,WHITE,split-10);
        int unit=cellSize();
        int a=gridLeft(unit), b=gridTop(unit);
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
            if(lit){mark(g,u,v,unit,port.side,port.color);g.outline(u,v,unit-1,unit-1,port.color);}
        }
        if(ports.size()>capacity)center(g,(scroll+1)+"–"+Math.min(ports.size(),scroll+capacity)+" / "+ports.size(),
                x+split+(w-split)/2,y+h-61,DIM,w-split-73);
        String where="C   Controller";
        if(port!=null && port.cell!=null) {
            var p=port.cell;
            where="Layer "+(p.floor+1)+"   ·   Column "+(p.col+1)+" from left   ·   Row "+(p.row+1)+" from front   ·   "+direction(port);
        } else if(port!=null && port.side!=null)where="All exposed faces on this side   ·   "+direction(port);
        boolean flexible=alternatives.containsKey(selected) && alternatives.get(selected).size()>1;
        int left=flexible?split+4:9;
        var pinned=port==null?null:marker(port);
        String location=pinned==null?where:pinned.cell().toShortString()+"   /   "+word(pinned.side())+" face";
        if(flexible && pinned==null)location="Layer "+(port.cell.floor+1)+"   "+direction(port);
        text(g,location,x+left,y+h-42,port==null?WHITE:port.color,w-left-8);
        String reading=port==null?"":live(port);
        if(!reading.isEmpty()) {
            text(g,reading,x+9,y+h-26,WHITE,w-18);
            text(g,(job==null?"":jobLine(port)+"   /   ")+port.detail,x+9,y+h-15,DIM,w-18);
        } else {
            int line=y+h-27;
            for(var t:font.split(Component.literal(message+"   C marks the controller."),w-18)) {
                if(line>y+h-9)break;
                g.text(font,t,x+9,line,DIM,false); line+=10;
            }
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
