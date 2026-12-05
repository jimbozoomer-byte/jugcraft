package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.FactoryOutput;
import io.github.jimbozoomer.jugcraft.machine.MachineMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Only the explicit bottom button changes anything. Browsing and planning stay read-only. */
public final class FactoryOutputScreen extends FactoryPage {
    private final FactoryScreen parent;
    private final MachineMenu menu;
    private final Identifier candidate;
    private FactoryOutput.State state;
    private boolean requested;

    FactoryOutputScreen(FactoryScreen parent, MachineMenu menu, Identifier candidate) {
        super(Component.literal("Output filter"));
        this.parent=parent;
        this.menu=menu;
        this.candidate=candidate;
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FactoryOutput.State.TYPE,(s,ctx)->{
            if(ctx.client().gui.screen() instanceof FactoryOutputScreen screen && screen.menu.containerId==s.menu()) {
                screen.state=s;
                screen.rebuildWidgets();
            }
        });
    }
    private void send(int revision,Identifier id) {
        state=null;
        ClientPlayNetworking.send(new FactoryOutput.Request(menu.containerId,revision,id));
    }
    @Override public void tick() { parent.tick(); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override protected void init() {
        w=Math.min(width-8,338); h=Math.min(222,height-8); x=(width-w)/2; y=(height-h)/2;
        key(9,h-27,56,18,"Back",this::onClose);
        if(!requested) { requested=true;send(-1,FactoryOutput.EMPTY); }
        if(state==null)return;
        key(69,h-27,60,18,"Refresh",()->{send(-1,FactoryOutput.EMPTY);rebuildWidgets();});
        if(!state.editable())return;
        boolean clear=!state.product().equals(FactoryOutput.EMPTY);
        if(!clear && candidate.equals(FactoryOutput.EMPTY))return;
        key(134,h-27,w-143,18,clear?"Clear output":"Set output",()->{
            send(state.revision(),clear?FactoryOutput.EMPTY:candidate);
            rebuildWidgets();
        });
    }

    private void product(GuiGraphicsExtractor g,int row,String label,Identifier id,String empty,int color) {
        g.fill(x+9,y+row,x+w-9,y+row+25,PANEL);
        text(g,label,x+14,y+row+9,DIM,68);
        ItemStack stack=new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        if(!stack.isEmpty())g.item(stack,x+80,y+row+4);
        text(g,stack.isEmpty()?empty:stack.getHoverName().getString(),x+100,y+row+9,color,w-116);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG); g.fill(x,y,x+w,y+2,GOLD);
        text(g,"SHARED OUTPUT FILTER",x+10,y+12,GOLD,w-20);
        if(state==null){text(g,"Checking machine…",x+10,y+34,DIM,w-20);return;}
        product(g,30,"Current",state.product(),state.editable()?"Automatic":"See below",MINT);
        product(g,58,"From job",candidate,"Select a job at this machine",SKY);
        int at=y+94;
        String help="Limit this machine and its helpers to jobs that can make this product. Matching inputs still matter. Clear the filter to restore automatic selection. Finish work before changing it.";
        for(var line:font.split(Component.literal(help),w-22)) {
            g.text(font,line,x+11,at,WHITE,false); at+=11;
        }
        at=y+h-62;
        for(var line:font.split(Component.literal(state.note()),w-22)) {
            g.text(font,line,x+11,at,GOLD,false); at+=11;
        }
    }
}
