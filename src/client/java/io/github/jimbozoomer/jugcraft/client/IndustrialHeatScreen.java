package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import io.github.jimbozoomer.jugcraft.machine.HeatAdvice;
import java.util.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.components.Tooltip;

/** Only show stores this device actually uses. Match the installed compass orientation. */
public final class IndustrialHeatScreen extends AbstractContainerScreen<IndustrialHeat.Menu> implements ScreenKit.Fitted {
    private final MachineScreenThemes.Theme theme=MachineScreenThemes.screen("logic_controller");
    private ScreenKit.TextButton steamMode,help,outlet;
    private boolean manual;
    private record Gauge(String name,int value,int cap,String unit,int color) {}

    public IndustrialHeatScreen(IndustrialHeat.Menu menu,Inventory inv,Component title){super(menu,inv,title,320,226);}
    @Override protected void init(){
        super.init();
        help=addRenderableWidget(new ScreenKit.TextButton(leftPos+218,topPos+4,92,17,theme,Component.literal("How it works"),b->manual=!manual));
        steamMode=addRenderableWidget(new ScreenKit.TextButton(leftPos+181,topPos+201,130,18,theme,Component.literal("Change steam mode"),b->{
            if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
        }));
        outlet=addRenderableWidget(new ScreenKit.TextButton(leftPos+184,topPos+100,123,17,theme,Component.literal("Outlet"),b->{
            if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1);
        }));
        outlet.setTooltip(Tooltip.create(Component.literal("Pull only keeps the original outlet. Auto sends up to 320 mB per tick into a matching tank or pipe below. Redstone pauses sending.")));
        steamMode.setTooltip(Tooltip.create(Component.literal("Drain the bottom outlet completely before switching grades.")));
    }
    private int data(int i){return menu.data.get(i);}
    private String kind(){return IndustrialHeat.KINDS.get(Math.clamp(data(0),0,IndustrialHeat.KINDS.size()-1));}
    @Override public ScreenRectangle panelArea(){return new ScreenRectangle(leftPos,topPos,imageWidth,imageHeight);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        outlet.visible=kind().equals("liquid_heat_exchanger") || kind().startsWith("steam_");
        outlet.setSelected(data(17)==1);
        outlet.setMessage(Component.literal(data(17)==1?"Outlet   /   Auto down":"Outlet   /   Pull only"));
        steamMode.visible=kind().equals("steam_generator");
        steamMode.active=data(5)==0;
        steamMode.setMessage(Component.literal(!steamMode.active?"Drain to switch":data(8)==1?"Grade   /   Superheated":"Grade   /   Steam"));
        steamMode.setSelected(data(8)==1);
        help.setMessage(Component.literal(manual?"Live advice":"How it works"));
        help.setSelected(manual);
        extractBackground(g,mx,my,dt);
        super.extractRenderState(g,mx,my,dt);
        extractTooltip(g,mx,my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        ScreenKit.body(g,theme,leftPos,topPos,imageWidth,imageHeight);
        ScreenKit.pane(g,theme,leftPos+8,topPos+24,165,98);
        ScreenKit.pane(g,theme,leftPos+179,topPos+24,133,98);
        ScreenKit.pane(g,theme,leftPos+179,topPos+128,133,steamMode.visible?69:91);
        ScreenKit.tray(g,theme,leftPos+5,topPos+140,166,81);
        for(var slot:menu.slots)if(slot.isActive()){
            int a=leftPos+slot.x,b=topPos+slot.y;
            g.fill(a-1,b-1,a+17,b+17,theme.slotDark());
            g.fill(a,b,a+16,b+16,theme.slotFace());
        }
    }
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int w,int color){
        g.text(font,ScreenKit.fit(font,s,w),x,y,color,false);
    }
    private static String fluid(int raw){
        var f=BuiltInRegistries.FLUID.byId(raw);
        if(f==null || f==net.minecraft.world.level.material.Fluids.EMPTY)return "Empty";
        String name=FluidVariantAttributes.getName(FluidVariant.of(f)).getString();
        if (name.startsWith("block.") || name.startsWith("fluid."))
            return BuiltInRegistries.FLUID.getKey(f).getPath().replaceFirst("^jimta_","").replace('_',' ');
        return name;
    }
    private List<Gauge> stores(){
        List<Gauge> rows=new ArrayList<>();
        String k=kind();
        if(k.endsWith("_heat_generator") || k.equals("liquid_heat_exchanger"))
            rows.add(new Gauge("Heat",data(1),4096,"HU",0xffe69840));
        if(k.startsWith("electric_") || k.equals("stirling_generator") || k.equals("radioisotope_generator"))
            rows.add(new Gauge("Charge",data(2)*10+data(14),40000,"JE",0xffe4c95d));
        if(k.equals("fluid_heat_generator") || k.equals("liquid_heat_exchanger") || k.startsWith("steam_")){
            rows.add(new Gauge("In   /   "+fluid(data(15)),data(4),16000,"mB",0xff64bbdf));
            if(!k.equals("fluid_heat_generator")) rows.add(new Gauge("Out   /   "+fluid(data(16)),data(5),16000,"mB",0xff96dec0));
        }
        if(k.equals("steam_kinetic_generator"))rows.add(new Gauge("Held shaft work",data(12),64,"KE",0xffe39869));
        return rows;
    }
    private void diagram(GuiGraphicsExtractor g){
        Direction d=Direction.values()[Math.clamp(data(11),0,5)];
        String front=d.getName().toUpperCase(Locale.ROOT),back=d.getOpposite().getName().toUpperCase(Locale.ROOT);
        String[] rows=switch(kind()){
            case "solid_heat_generator","radioisotope_heat_generator" -> new String[]{"Fuel slot","Heat out   "+front};
            case "electric_heat_generator" -> new String[]{"JE in   any side","Heat out   "+front};
            case "fluid_heat_generator" -> new String[]{"Fuel in   sides or top","Heat out   "+front};
            case "liquid_heat_exchanger" -> new String[]{"Hot in   sides or top","Cool out   DOWN","Heat out   "+front};
            case "steam_generator" -> new String[]{"Heat in   "+front,"Water   sides or top","Steam out   DOWN"};
            case "steam_kinetic_generator" -> new String[]{"Steam   sides or top","Return   DOWN","Shaft out   "+front};
            case "stirling_generator" -> new String[]{"Heat in   "+front,"JE push   other faces"};
            case "stirling_kinetic_generator" -> new String[]{"Heat in   "+front,"Shaft out   "+back};
            case "wind_kinetic_generator","water_kinetic_generator" -> new String[]{"Rotor   "+front,"Shaft out   "+back};
            case "radioisotope_generator" -> new String[]{"Fuel slot","JE push   except front"};
            case "manual_kinetic_generator" -> new String[]{"Hand crank","Shaft out   "+front};
            default -> new String[]{"JE in   any side","Shaft out   "+front};
        };
        text(g,"FRONT   /   "+front,186,32,119,theme.label());
        for(int i=0;i<rows.length;i++){
            int y=47+i*17;
            g.fill(186,y,189,y+13,i==0?0xff64bbdf:0xff94d7ad);
            text(g,rows[i],194,y+3,111,theme.text());
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        var info=HeatAdvice.values()[Math.clamp(data(10),0,HeatAdvice.values().length-1)];
        text(g,title.getString(),11,9,200,theme.label());
        text(g,"Inventory",8,131,156,theme.label());
        text(g,info.title,15,32,151,info==HeatAdvice.RUN?theme.ok():theme.warn());
        boolean slot=menu.slots.getFirst().isActive();
        int x=slot?45:15,w=166-x;
        List<Gauge> rows=stores();
        for(int i=0;i<rows.size();i++){
            Gauge v=rows.get(i);
            int y=47+i*(rows.size()==3?24:32);
            text(g,v.name,x,y,w,theme.text());
            text(g,v.value+" / "+v.cap+" "+v.unit,x,y+9,w,theme.dim());
            g.fill(x,y+18,x+w,y+21,theme.slotDark());
            g.fill(x,y+18,x+Math.clamp(w*v.value/v.cap,0,w),y+21,v.color);
            if(kind().equals("steam_generator") && i==1)g.fill(x+w*95/100,y+17,x+w*95/100+1,y+22,theme.warn());
        }
        if(kind().equals("manual_kinetic_generator"))text(g,"16 KE per crank",15,59,148,theme.text());
        if(kind().equals("solid_heat_generator"))text(g,data(3)+" fuel ticks left",x,87,w,theme.dim());
        if(kind().equals("wind_kinetic_generator") || kind().equals("water_kinetic_generator")){
            text(g,"Rotor potential",x,57,w,theme.text());
            text(g,data(13)+" KE/t",x,70,w,theme.dim());
        }
        diagram(g);
        text(g,manual?"HOW IT WORKS":"NEXT CHECK",186,134,119,theme.label());
        int y=148;
        String advice=manual?instructions():info.help;
        for(var line:font.split(Component.literal(advice),119)){
            if(y+8>(steamMode.visible?195:217))break;
            g.text(font,line,186,y,theme.text());
            y+=9;
        }
        if(mx>=leftPos+179 && mx<leftPos+312 && my>=topPos+128 && my<topPos+y)
            g.setTooltipForNextFrame(Component.literal(advice),mx,my);
    }
    private String instructions(){
        return switch(kind()){
            case "wind_kinetic_generator"->"Rotor in front, shaft behind. Clear the whole rotor area with sky overhead. Higher altitude increases output.";
            case "water_kinetic_generator"->"Iron, steel or carbon rotor in front; shaft behind. Needs a clear submerged rotor area and flowing water.";
            case "radioisotope_generator"->"RTG pellet: 2 JE/tick, 20,000 working seconds. Pauses at full charge; connect cables to side or back.";
            case "radioisotope_heat_generator"->"RTG pellet: 4 heat/tick, 20,000 working seconds. Pauses when full. Front faces heat receiver.";
            case "solid_heat_generator"->"Insert fuel. Point the hot front into a Stirling or boiler inlet. Stored fuel pauses when full.";
            case "electric_heat_generator"->"5 JE → 4 heat. Hot front faces the receiving machine's front.";
            case "fluid_heat_generator"->"Pipe generator fuel in. Hot front faces a Stirling or boiler. Stops when heat is full.";
            case "liquid_heat_exchanger"->"Hot coolant in; cooled coolant out below. Front supplies heat to Stirling or boiler.";
            case "steam_generator"->menu.data.get(8)==1?"12 heat + 1 water → 10 superheated steam. Feed two turbine stages. Stops at 95% output pressure.":"4 heat + 1 water → 10 steam. Front receives heat; bottom outputs. Drain before switching mode.";
            case "steam_kinetic_generator"->menu.data.get(9)==1?"10 superheated steam → 4 KE + 10 steam. Send steam below to a second turbine.":"10 steam → 2 KE + 1 water. Front drives shafts; water leaves below. Retains paid KE if disconnected.";
            case "stirling_generator"->"Front faces heat source. JE exits other faces. 2 heat → 1 JE.";
            case "stirling_kinetic_generator"->"Front receives heat; rear drives shafts. 2 heat → 1 KE.";
            case "manual_kinetic_generator"->"Use the crank to send 16 KE into the front. Connect a shaft and load first.";
            default->"Front drives shafts. 80% electrical conversion; no power spent on a disconnected shaft.";
        };
    }
}
