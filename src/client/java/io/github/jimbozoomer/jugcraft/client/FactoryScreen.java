package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.FactoryNetwork;
import io.github.jimbozoomer.jugcraft.machine.FactoryOutput;
import io.github.jimbozoomer.jugcraft.machine.MachineMenu;
import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import io.github.jimbozoomer.jugcraft.client.FactoryBook.Filter;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Follow either end of a real recipe without changing the machine behind the page. */
public final class FactoryScreen extends FactoryPage {
    private static int generation;
    private static FactoryNetwork.Index snapshot;
    private static FactoryBook shared;
    private static String language="";
    private static FactoryPlan saved,construction;
    private FactoryPlan.Order pending;

    private Identifier projectItem;

    static FactoryScreen forProject(Identifier item,Runnable close) {
        var screen=new FactoryScreen(null,null,close);
        // A bulk casing runs the same indexed jobs as its smaller controller.
        var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(item);
        screen.projectItem=block instanceof io.github.jimbozoomer.jugcraft.machine.BulkHearth hearth
                ? io.github.jimbozoomer.jugcraft.Jugcraft.id(hearth.kind().id) : item;
        return screen;
    }

    static FactoryScreen construction(FactoryPlan.Order order,Runnable close) {
        var screen=new FactoryScreen(null,null,close);
        screen.pending=order;
        return screen;
    }
    private void showOrder() {
        var next=pending;
        pending=null;
        if(next.goals().size()>192) {
            book=null;
            message="Over 192 supplies. Split the building list into smaller sections.";
            refresh();
            return;
        }
        if(construction!=null && !construction.order.equals(next)) {
            minecraft.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(replace->{
                if(replace || construction==null)construction=new FactoryPlan(book,next);
                minecraft.gui.setScreen(new FactoryPlanScreen(this,construction));
            },Component.literal("Update the building order?"),
                    Component.literal("Your list or pack changed. Starting from the new missing supplies clears the previous building order's routes and stock assignments. The Field Guide list stays intact."),
                    Component.literal("Use new list"),Component.literal("Keep old order")));
        } else {
            if(construction==null)construction=new FactoryPlan(book,next);
            minecraft.gui.setScreen(new FactoryPlanScreen(this,construction));
        }
    }
    private Key plan,resume,map,output;
    private io.github.jimbozoomer.jugcraft.machine.MachineBlock mapped;
    private boolean replacing;
    private final Identifier station;
    private final AbstractContainerMenu menu;
    private final Runnable close;
    private static final int[] RUNS={1,4,16,64};
    private final Key[] amounts=new Key[RUNS.length];
    private int batches=1;
    private record Location(Filter filter,int choice,int scroll,int detail,int batches) {}
    private final ArrayDeque<Location> history=new ArrayDeque<>();
    private final List<Key> results=new ArrayList<>(),parts=new ArrayList<>();
    private Filter filter;
    private FactoryBook book;
    private String message="Reading server recipes…";
    private boolean asked;
    private int wait;
    private List<Job> matches=List.of();
    private int split,chosen,scroll,detail;
    private EditBox search;
    private Key back,home,all,source,use,previous,next,up,down,machine;

    public FactoryScreen(Identifier station,AbstractContainerMenu menu,Runnable close) {
        super(Component.literal("Factory lines"));
        this.station=station;
        this.menu=menu;
        this.close=close;
        filter=new Filter(station,null,false,"");
    }

    public static void register() {
        FactoryOutputScreen.register();
        ClientPlayConnectionEvents.DISCONNECT.register((c,mc)->{
            generation=0; snapshot=null; shared=null; saved=construction=null;
        });
        ClientPlayNetworking.registerGlobalReceiver(FactoryNetwork.Reply.TYPE,(p,c)->{
            if(p.bytes().length>0) {
                try {
                    snapshot=FactoryNetwork.decode(p.bytes());
                    saved=construction=null;
                    generation=p.generation();
                    shared=null;
                } catch(RuntimeException ex) {
                    generation=0; snapshot=null; shared=null; saved=construction=null;
                }
            }
            if(c.client().gui.screen() instanceof FactoryScreen screen)screen.receive(p.generation());
        });
    }

    private void receive(int version) {
        if(version==0) { message="Please reopen in a moment."; return; }
        if(snapshot==null || version!=generation) { message="Could not read this index."; return; }
        String lang=minecraft.getLanguageManager().getSelected();
        if(shared==null || !lang.equals(language)) {
            language=lang;
            shared=new FactoryBook(snapshot);
        }
        book=shared;
        if(projectItem!=null) {
            var here=new Filter(projectItem,null,false,"");
            var example=new Part(Role.ITEM,List.of(projectItem),1,1f,-1,false);
            filter=!book.search(here).isEmpty()?here:
                    new Filter(null,example,book.count(example,true)>0 || book.count(example,false)==0,"");
            projectItem=null;
        }
        message="";
        refresh();
        if(pending!=null)showOrder();
    }

    @Override public void onClose() { close.run(); }
    @Override public void tick() {
        if(minecraft.player==null || menu!=null && minecraft.player.containerMenu!=menu) {
            minecraft.gui.setScreen(null);
            return;
        }
        if(book==null && ++wait==140 && message.startsWith("Reading"))message="No response yet. Try reopening.";
    }

    @Override protected void init() {
        w=Math.min(550,width-8); h=Math.min(338,height-8);
        x=(width-w)/2; y=(height-h)/2; split=w*42/100;
        back=key(7,7,39,17,"Back",this::back);
        key(50,7,Math.min(83,w-227),17,"Build guides",()->minecraft.gui.setScreen(new LinePlans(this)));
        key(w-51,7,44,17,"Done",this::onClose);
        plan=key(w-115,7,61,17,"Plan",this::plan);
        resume=key(w-174,7,56,17,"Resume",()->minecraft.gui.setScreen(new FactoryPlanScreen(this,saved)));
        resume.tip("Open your current supply plan");
        search=addRenderableWidget(new EditBox(font,x+8,y+31,w-145,18,Component.literal("Search factory lines")));
        search.setMaxLength(90);
        search.setHint(Component.literal("Machine, material or fluid"));
        search.setValue(filter.query());
        search.setResponder(q->{
            if(q.equals(filter.query()))return;
            filter=filter.query(q);
            chosen=scroll=detail=0; batches=1;
            refresh();
        });
        all=key(w-131,31,57,18,"All jobs",()->go(new Filter(null,null,false,"")));
        home=key(w-70,31,63,18,"At station",()->go(new Filter(station,null,false,"")));
        source=key(w-131,53,57,16,"Makes",()->direction(true));
        use=key(w-70,53,63,16,"Uses",()->direction(false));
        map=key(0,53,61,16,"Port map",()->minecraft.gui.setScreen(new FactoryMapScreen(this,mapped,book,current(),
                station!=null && station.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(mapped))?menu:null)));
        map.tip("See the footprint and connection faces, one layer at a time");
        output=key(split+5,h-25,88,17,"Output filter",()->{
            Job j=current();
            var product=j!=null && j.station().equals(station) && !j.out().getFirst().fluid()?
                    j.out().getFirst().choices().getFirst():FactoryOutput.EMPTY;
            minecraft.gui.setScreen(new FactoryOutputScreen(this,(MachineMenu)menu,product));
        });
        output.visible=menu instanceof MachineMenu m && FactoryOutput.supports(m.kind()) &&
                ClientPlayNetworking.canSend(FactoryOutput.Request.TYPE);
        output.tip("Check or change the open machine's shared output filter");
        results.clear();
        for(int i=0;i<(h-104)/27;i++) {
            int at=i;
            results.add(key(8,74+27*i,split-13,26,"",()->select(scroll+at)));
        }
        previous=key(8,h-25,29,17,"<",()->page(-results.size()));
        next=key(split-34,h-25,29,17,">",()->page(results.size()));
        previous.tip("Previous jobs"); next.tip("Next jobs");
        machine=key(split+5,74,w-split-13,28,"",()->go(new Filter(current().station(),null,false,"")));
        for(int i=0;i<RUNS.length;i++) {
            int n=RUNS[i];
            amounts[i]=key(w-119+i*28,104,27,16,"×"+n,()->{batches=n;refresh();});
            amounts[i].tip("Plan "+n+(n==1?" batch":" batches")+" on one lane. Only changes the figures here.");
        }
        parts.clear();
        for(int i=0;i<Math.max(1,(h-155)/22);i++) {
            int at=i;
            parts.add(key(split+5,123+22*i,w-split-13,21,"",()->follow(detail+at)));
        }
        up=key(w-64,h-25,26,17,"^",()->scrollParts(-parts.size()));
        down=key(w-35,h-25,27,17,"v",()->scrollParts(parts.size()));
        up.tip("Earlier materials");down.tip("More materials");
        refresh();
        if(!asked) {
            asked=true;
            if(ClientPlayNetworking.canSend(FactoryNetwork.Request.TYPE))
                ClientPlayNetworking.send(new FactoryNetwork.Request(generation));
            else message="This server has no factory index.";
        }
    }

    private void plan() {
        if(current()==null)return;
        if(saved==null || saved.job!=current() || saved.batches!=batches) {
            if(saved!=null && !replacing) {
                replacing=true;
                plan.setMessage(Component.literal("Replace?"));
                plan.tip("Click again to replace the saved plan with this job");
                return;
            }
            saved=new FactoryPlan(book,current(),batches);
        }
        replacing=false;
        minecraft.gui.setScreen(new FactoryPlanScreen(this,saved));
    }

    private void go(Filter to) {
        if(filter.equals(to) && chosen==0)return;
        if(history.size()==64)history.removeLast();
        history.push(new Location(filter,chosen,scroll,detail,batches));
        restore(new Location(to,0,0,0,1));
    }
    private void restore(Location a) {
        filter=a.filter; chosen=a.choice; scroll=a.scroll; detail=a.detail; batches=a.batches;
        search.setValue(filter.query());
        setFocused(null);
        refresh();
    }
    private void back() { if(history.isEmpty())onClose(); else restore(history.pop()); }
    private void direction(boolean producing) { go(new Filter(null,filter.material(),producing,filter.query())); }
    private Job current() { return matches.isEmpty()?null:matches.get(chosen); }

    void select(int index) {
        if(index<0 || index>=matches.size())return;
        chosen=index;detail=0;
        if(chosen<scroll || chosen>=scroll+results.size())scroll=chosen;
        refresh();
    }
    private void page(int amount) {
        scroll=Math.clamp(scroll+amount,0,Math.max(0,matches.size()-results.size()));
        if(chosen<scroll || chosen>=scroll+results.size()){chosen=scroll;detail=0;}
        refresh();
    }
    private void scrollParts(int amount) { detail+=amount;refresh(); }

    void follow(int slot) {
        var j=current();
        if(j==null || slot<0 || slot>=j.in().size()+j.out().size())return;
        boolean input=slot<j.in().size();
        var p=input?j.in().get(slot):j.out().get(slot-j.in().size());
        go(new Filter(null,p,input,""));
    }

    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return super.mouseScrolled(mx,my,dx,dy);
        int step=dy>0?-1:1;
        if(mx<x+split)page(step);else scrollParts(step);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if(!search.isFocused() && e.key()==259){back();return true;}
        if(!search.isFocused() && (e.key()==266 || e.key()==267)){
            page(e.key()==266?-results.size():results.size());
            return true;
        }
        return super.keyPressed(e);
    }

    private void refresh() {
        matches=book==null?List.of():book.search(filter);
        chosen=Math.clamp(chosen,0,Math.max(0,matches.size()-1));
        scroll=Math.clamp(scroll,0,Math.max(0,matches.size()-results.size()));
        if(chosen>=scroll+results.size())scroll=Math.max(0,chosen-results.size()+1);
        home.visible=station!=null;
        home.chosen=station!=null && station.equals(filter.station());
        all.chosen=filter.station()==null && filter.material()==null;
        source.visible=use.visible=filter.material()!=null;
        source.chosen=filter.sources();use.chosen=!source.chosen;
        back.tip(history.isEmpty()?"Return":"Restore the previous job and search");
        previous.active=scroll>0;next.active=scroll+results.size()<matches.size();
        for(int i=0;i<results.size();i++) {
            var row=results.get(i);
            int at=scroll+i;
            row.visible=at<matches.size();
            if(!row.visible)continue;
            var j=matches.get(at);
            var p=j.out().getFirst();
            var m=book.machine(j.station());
            var product=book.first(p);
            String label=product.name();
            String feed=book.feedLabel(j,false);
            String line=filter.station()==null?feed+"  ·  "+m.name():feed;
            row.label(label,line,m.name()+"\n"+feed+" → "+book.label(p),product.icon(),WHITE);
            row.chosen=at==chosen;
        }
        Job j=current();
        int n=j==null?0:j.in().size()+j.out().size();
        detail=Math.clamp(detail,0,Math.max(0,n-parts.size()));
        up.visible=down.visible=n>parts.size();
        up.active=detail>0;down.active=detail+parts.size()<n;
        replacing=false;
        plan.visible=j!=null;
        plan.setMessage(Component.literal("Plan"));
        plan.tip("Choose suppliers for these batches, total the materials and copy a work order");
        resume.visible=book!=null && saved!=null;
        Identifier id=j==null?filter.station():j.station();
        mapped=id!=null && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(id)
                instanceof io.github.jimbozoomer.jugcraft.machine.MachineBlock b?b:null;
        map.visible=mapped!=null;
        map.setX(x+w-(filter.material()==null?68:135+61));
        machine.visible=j!=null;
        for(int i=0;i<RUNS.length;i++) {
            amounts[i].visible=j!=null;
            amounts[i].chosen=RUNS[i]==batches;
        }
        if(j!=null) {
            var m=book.machine(j.station());
            String time=String.format(Locale.ROOT,"%.2f",j.ticks()*(double)batches/20.0).replaceAll("0+$","").replaceAll("\\.$","")+" s";
            String rate=j.draw()==0?requirement(j):String.format(Locale.ROOT,"%,d JE",j.draw()*j.ticks()*batches);
            String stats=time+"   "+rate+(j.lanes()>1?"   × "+j.lanes()+" lanes":"");
            String tip=m.name()+"\n"+runningCost(j,batches)+"\nOne lane at base speed, before boosts or upgrades."
                    +(j.heat()>0?"\nHeat required   "+j.heat():"")+(j.blade()>0?"\nBlade hardness   "+j.blade():"")
                    +"\nShow this machine's jobs\n"+j.recipe();
            machine.label(m.name(),stats,tip,m.icon(),GOLD);
        }
        for(int i=0;i<parts.size();i++) {
            var row=parts.get(i);
            int at=detail+i;
            row.visible=at<n;
            if(!row.visible)continue;
            boolean input=at<j.in().size();
            var p=input?j.in().get(at):j.out().get(at-j.in().size());
            String tag=switch(p.role()) {
                case TOOL -> "Tool";
                case RETAINED -> "Keep";
                default -> input?"In":p.chance()<1?FactoryBook.chance(p):"Out";
            };
            String hint=p.role()==Role.TOOL?"Required tool. ":p.role()==Role.RETAINED?"Keep in the tank. ":"";
            String side=p.tank()<0?"":(input?"Feed":"Output")+" tank "+(p.tank()+1)+"\n";
            int links=book.count(p,input);
            String tip=hint+side+FactoryBook.amount(p,batches)+" "+book.names(p)
                    +(p.chance()<1?"\nChance per batch   "+FactoryBook.chance(p):"")
                    +"\n"+(input?"Find sources":"Find uses")+" ("+links+" jobs)";
            row.label((p.chance()<1 && batches>1?"Up to ":"")+book.label(p,batches),"",tip,book.first(p).icon(),input?SKY:MINT);
            row.badge=tag;
            row.tail=links==0 || w<400?"":links+" ›";
        }
    }

    static String runningCost(Job j,int batches) {
        var load=FactoryPlan.Load.of(j,batches);
        var parts=new java.util.StringJoiner("   ·   ");
        if(load.je()>0)parts.add(j.draw()+" JE/t");
        else parts.add(requirement(j));
        if(load.shaft()>0)parts.add(load.shaft()+" KE");
        if(load.heat()>0)parts.add(load.heat()+" fuel ticks (~"+load.coal()+" coal from cold)");
        if(load.air()>0)parts.add("Pump by hand or supply "+load.air()+" KE");
        return parts.toString();
    }

    static String requirement(Job j) {
        return switch(j.work()) {
            case HAND -> "Hand work";
            case HEATED_HAND -> "Hand + fuel";
            case FUEL -> "Furnace fuel";
            case BELLOWS -> "High heat";
            case SHAFT -> j.work().shaftRate()+" KE/t";
            case PASSIVE -> "Wait";
            case MACHINE -> j.heat()>0?"Heat "+j.heat():j.blade()>0?"Blade "+j.blade():"Batches";
        };
    }

    static String hint(Job j) {
        return switch(j.work()) {
            case HEATED_HAND -> "Add furnace fuel as well as the parts and tool. Start work at the bench and stay nearby.";
            case HAND -> "Choose the job at the bench, load the shown parts and tool, then press Work. Stay nearby.";
            case FUEL -> "Load furnace fuel and the listed materials. Clear the result slot to keep batches moving.";
            case SHAFT -> "Fit the pictured die. Facing the controls, feed a shaft into the brass socket on the bottom left. A crank, flywheel or motor can supply 16 KE per working tick.";
            case BELLOWS -> j.station().getPath().equals("casting_basin")
                    ? "Place the basin against the lowest row of a complete Bulk Steel Foundry. Fit the lining and mould. Add steel and fuel. Pump the bellows or supply 8 KE per tick."
                    : "Fit the crucible heat insert. Add fuel, attach bellows and pump air while the charge heats.";
            case PASSIVE -> "Choose the job and load the materials. Leave room for its output.";
            case MACHINE -> switch(j.station().getPath()) {
                case "energized_smelter" -> "Give the smelter 50 JE per tick. One item takes ten seconds. Use the Sun furnace drawing to build a solar supply.";
                case "precision_sawmill" -> "Keep both output slots clear. The worksheet counts a side product only when it drops every time.";
                case "cnc_stamper" -> "Fit one die in the shared socket. Leave it installed while the stamper works through your stack.";
                case "metallurgic_infuser", "purification_chamber", "chemical_injection_chamber", "osmium_compressor" ->
                        j.in().stream().anyMatch(Part::fluid)
                        ? "Pipe the listed amount for each batch. Check stored feed before adding more."
                        : "Use the extra item in the feed slot. The machine keeps unused feed for later batches.";
                case "metal_press" -> "Making wire? Put a drawer beside the press. In Item sides, send the press output toward the drawer and allow input on the touching face.";
                case "wire_drawer" -> "Compare ingots and spare plates. To automate, accept stock on the side facing your press and push finished wire into storage.";
                case "crusher","pulverizer" -> "Compare both machines before choosing a route. The same feed can yield raw ore in one and dust in the other. Leave room for bonus drops.";
                case "ore_washer" -> "Feed water as well as ore. Leave room for each product, including chance drops.";
                case "hydroponic_bay" -> "Supply solution for each harvest. Check the tank as well as the seed and power.";
                default -> j.in().stream().anyMatch(Part::fluid)?
                        "Check each tank and make space for all outputs. Keep means the fluid stays in place. Tools may wear over repeated batches.":
                        "If work stalls, check input counts, power, redstone and space for every output. Follow a material to see connected jobs.";
            };
        };
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG);
        g.fill(x,y,x+w,y+2,GOLD);
        g.fill(x+split,y+72,x+w-5,y+h-29,PANEL);

        if(book!=null && w>=426)text(g,book.partial?"Limited index":book.rows.size()+" server jobs",x+151,y+12,DIM,w-330);
        if(book==null) {
            text(g,message,x+9,y+56,DIM,w-18);
            return;
        }
        String context=filter.material()!=null?book.names(filter.material()):filter.station()==null?
                "All production jobs":book.machine(filter.station()).name();
        text(g,context,x+9,y+57,WHITE,w-(filter.material()==null?19:146)-(map.visible?63:0));
        if(matches.isEmpty()) {
            text(g,"No matching jobs",x+10,y+80,DIM,split-18);
            String hint=filter.material()!=null?
                    "Try Makes or Uses. Some materials come from crafting, gathering, pumps or other systems outside this index.":
                    "Try All jobs or a shorter search. Generators, storage and special equipment may have no batch recipe. See First builds in the Field Guide for power and wiring.";
            int at=y+82;
            for(var line:font.split(Component.literal(hint),w-split-23)) {
                if(at>y+h-40)break;
                g.text(font,line,x+split+10,at,DIM,false);
                at+=11;
            }
        } else {
            int end=Math.min(scroll+results.size(),matches.size());
            String range=(scroll+1)+"–"+end+" / "+matches.size();
            text(g,range,x+split/2-font.width(range)/2,y+h-20,WHITE,split-72);
            var j=current();
            text(g,requirement(j),x+split+9,y+108,GOLD,w-split-130);
            int start=y+130+22*(j.in().size()+j.out().size());
            var lines=font.split(Component.literal(hint(j)),w-split-24);
            if(start+11*lines.size()<y+h-32) {
                g.fill(x+split+10,start-6,x+w-14,start-5,FACE);
                for(var line:lines) {
                    g.text(font,line,x+split+11,start,DIM,false);
                    start+=11;
                }
            }
            if(!output.visible)text(g,w<440?"Select inputs or outputs":"In finds sources    Out finds uses",x+split+7,y+h-20,DIM,w-split-(up.visible?74:14));
        }
    }
}
