package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.ExampleLines.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

/** A pin can cover some parts, and a player can carry others. Neither consumes items. */
public final class LineParts extends FactoryPage {
    private final LinePlans parent;
    private final Line line;
    private final Map<Item,List<Integer>> groups=new LinkedHashMap<>();
    private final List<Key> buttons=new ArrayList<>();
    private record Count(int total,int placed,int held) {
        int shortfall(){return Math.max(0,total-placed-held);}
    }
    LineParts(LinePlans parent,Line line) {
        super(Component.literal("Parts to bring"));
        this.parent=parent;
        this.line=line;
        for(int i=0;i<line.parts().size();i++)
            groups.computeIfAbsent(LinePlans.icon(line.parts().get(i)).getItem(),k->new ArrayList<>()).add(i);
    }
    private Count count(Item item) {
        int placed=0;
        var pin=LineOutlines.pin();
        if(parent.pinned() && pin.nearby())
            for(int i:groups.get(item))if(pin.matches(i))placed++;
        int held=minecraft.player.getInventory().countItem(item);
        return new Count(groups.get(item).size(),placed,held);
    }
    private String name(Item item) {
        return item==Items.WATER_BUCKET?"Water bucket":new ItemStack(item).getHoverName().getString().replace(" (Jimtafacts)","");
    }
    private void open(Item item) {
        minecraft.gui.setScreen(new BuildListScreen(this,item,Math.max(1,count(item).shortfall())));
    }
    @Override public void tick() {
        parent.tick();
        if(minecraft.player!=null && minecraft.player.tickCount%5==0)refresh();
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override protected void init() {
        w=Math.min(458,width-8); h=Math.min(286,height-8);
        x=(width-w)/2; y=(height-h)/2;
        key(7,7,40,18,"Back",this::onClose);
        key(w-88,7,81,18,"Copy list",()->{
            var list=new StringBuilder(line.name()).append("\n");
            for(var item:groups.keySet()) {
                var c=count(item);
                list.append(c.total()).append(" × ").append(name(item)).append("   (bring ").append(c.shortfall()).append(" more)\n");
            }
            list.append("\n").append(line.start()).append("\n").append(line.check());
            minecraft.keyboardHandler.setClipboard(list.toString());
            minecraft.player.sendSystemMessage(Component.literal("Copied "+line.name()+" parts and startup notes."));
        });
        buttons.clear();
        int row=Math.min(27,(h-72)/groups.size());
        for(var item:groups.keySet())buttons.add(key(7,42+buttons.size()*row,w-14,row-1,"",()->open(item)));
        refresh();
    }
    private void refresh() {
        int i=0;
        for(var item:groups.keySet()) {
            var c=count(item);
            var button=buttons.get(i++);
            String tip=name(item)+"   /   "+c.total()+" total, "+c.placed()+" fitted, "+c.held()+" carried. Open known crafting recipes.";
            button.label(name(item),"",tip,new ItemStack(item),c.shortfall()==0?MINT:GOLD);
            button.badge=c.total()+"×";
            button.tail=c.placed()+"   /   "+c.held()+"   /   "+c.shortfall();
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG);g.outline(x,y,w,h,FACE);
        text(g,line.name()+"   /   Parts",x+55,y+12,GOLD,w-148);
        text(g,"Select for recipes",x+8,y+31,DIM,w-148);
        String labels="Fitted   /   Held   /   Bring";
        text(g,labels,x+w-13-font.width(labels),y+31,SKY,145);
        boolean near=parent.pinned() && LineOutlines.pin().nearby();
        text(g,near?"Fitted counts matching parts at this pin.":"Pin nearby to count fitted parts. Check distant builds.",x+9,y+h-24,DIM,w-18);
        text(g,"Allow extra for fuel, contents, access and supports.",x+9,y+h-13,WHITE,w-18);
    }
}
