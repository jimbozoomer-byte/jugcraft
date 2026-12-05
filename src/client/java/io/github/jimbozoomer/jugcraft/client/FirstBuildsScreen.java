package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.guide.FirstBuilds;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds.Path;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FormattedCharSequence;

/** A pair of worked examples beside the technology map. Both use the stock pack. */
public final class FirstBuildsScreen extends Screen {
    private record Card(String title,String note,String icon,String diagram,String caption,String body) {}
    private static final Card KIT=new Card("Packing list","Stock pack estimate","minecraft:bundle","","","");
    private static final List<Card> POWER=List.of(KIT,
        new Card("Prepare the hearth","Smelt before assembly","minecraft:furnace",
            "raw_tin tin_ingot raw_zinc zinc_ingot","Tin and zinc",
            "Bring a crafting table, an iron pick for redstone and ordinary mining supplies. Tools and your own table sit outside this budget. Make two furnaces from 16 cobblestone. Use them before crafting them into machines.\nSmelt 17 copper, 6 tin and 8 zinc. Keep one raw iron and a piece of coal for the test. Save 2 copper and 1 tin for cable."),
        new Card("Cast two casings","Bronze and zinc","machine_casing",
            "bronze_blend bronze_ingot zinc_ingot machine_casing","Two hollow rings",
            "Mix 3 copper ingots with 1 tin ingot by hand. Repeat five times for 20 blend. Smelt 18 and save the last two.\nFor each casing put bronze in all four corners, zinc on the four edges and leave the middle empty. Keep the remaining ten bronze for the machines."),
        new Card("Cut the cable","Four from one row","copper_cable",
            "minecraft:copper_ingot tin_ingot minecraft:copper_ingot","One straight row",
            "Place the three ingots as shown. Keep all four cable pieces. One goes into the generator, two into the electric furnace and one connects the pair.\nSmelt everything first. With no traded parts there are 49 ordinary smelts. Keep loads moving so a hot furnace always has work."),
        new Card("Build the generator","One casing","coal_generator",
            "bronze_ingot copper_cable bronze_ingot / bronze_ingot minecraft:furnace bronze_ingot / bronze_ingot machine_casing bronze_ingot","Crafting table",
            "Place one ordinary furnace in the center, cable above and a casing below. Fill both side columns with bronze. Keep the control face accessible."),
        new Card("Build the furnace","One casing","electric_furnace",
            "bronze_ingot minecraft:redstone bronze_ingot / copper_cable minecraft:furnace copper_cable / bronze_ingot machine_casing bronze_ingot","Crafting table",
            "This consumes the second ordinary furnace. Put a casing underneath it, redstone above, cables left and right and bronze in the corners."),
        new Card("Light the line","Prove the connection","minecraft:iron_ingot",
            "coal_generator copper_cable electric_furnace","Place side by side",
            "Set the machines one space apart on level ground, fronts toward you. Fill the gap with the last cable. Feed coal to the generator and one raw iron to the electric furnace. Leave its output free. Look for an iron ingot.\nNo power? Check both cable ends and machine controls. Once it works, try a crusher or explore other branches. Steel can also come first."));
    private static final List<Card> STEEL=List.of(KIT,
        new Card("Fire the bricks","Two heats for stone","minecraft:bricks",
            "minecraft:clay_ball minecraft:brick minecraft:bricks","Eleven brick blocks",
            "Start with a table, mining tools and two ordinary furnaces. The list includes those furnaces. Use them before assembly.\nFire 44 clay balls and combine the bricks in squares. Smelt 17 iron. Smelt three cobblestone to stone, then again to smooth stone. These 67 smelts assume continuous loads. Reserve a separate coal for coke."),
        new Card("Make the bench","Cold metal work","workshop_bench",
            "minecraft:crafting_table minecraft:oak_planks minecraft:cobblestone workshop_bench","One extra table",
            "Combine an extra crafting table, four planks and two cobblestone. This is a hand workshop. Leave room at the front to work. If you traded for two iron plates you can skip the bench and hammer."),
        new Card("Hammer two plates","Start Work at the bench","workshop_hammer",
            "minecraft:iron_ingot workshop_hammer iron_plate","One iron per plate",
            "Place two iron ingots side by side with a stick below the right one. Put the hammer in the bench tool slot. Select Iron Plate, supply iron and choose Start Work. Stay at the bench. Collect two plates. No power or hot insert is needed."),
        new Card("Bake the coke","Reserve one coal","coke_oven",
            "minecraft:bricks minecraft:iron_ingot minecraft:bricks / minecraft:bricks minecraft:furnace minecraft:bricks / minecraft:bricks minecraft:iron_ingot minecraft:bricks","Crafting table",
            "Leave a two-by-two base and three clear blocks of height for the chimney. One placement builds the oven. Give it real coal and collect one coke after about 30 seconds. Traded coke also works."),
        new Card("Raise the foundry","Leave five blocks high","steel_foundry",
            "minecraft:bricks minecraft:hopper minecraft:bricks / iron_plate minecraft:blast_furnace iron_plate / minecraft:bricks minecraft:bricks minecraft:bricks","Crafting table",
            "Make a hopper from a chest and five iron. Make a blast furnace with the second ordinary furnace, five iron and three smooth stone. Assemble as shown. Clear a two-by-two footprint five blocks high before placing."),
        new Card("Pour the first ingot","Heat without electricity","steel_ingot",
            "minecraft:iron_ingot coke steel_ingot","Iron and coke make steel",
            "Feed one iron ingot and one coke into the foundry. Leave the output free. A normal heat takes about 20 seconds. You can do the entire run before building a generator.\nExplore the mechanical workshop, construction materials or ore recovery at your own pace. Return to the technology map for the next machine."));
    private static final Set<String> installed=new HashSet<>();
    private static Path last=Path.POWER;
    private static boolean pack;
    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{
            installed.clear(); last=Path.POWER; pack=false;
        });
    }
    private final Screen parent;
    private final Set<String> tracked=FirstBuilds.tracked();
    private final List<FormattedCharSequence> lines=new ArrayList<>();
    private FirstBuilds.Basket bill;
    private int left,top,widthBook,heightBook,l,r,span,foot,index,page,capacity,start;
    public FirstBuildsScreen(Screen parent) { super(Component.literal("First builds")); this.parent=parent; }
    private List<Card> cards() { return last==Path.POWER?POWER:STEEL; }
    private Card card() { return cards().get(index); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    private FirstBuilds.Basket basket() {
        Map<String,Integer> stock=new HashMap<>();
        if(pack && minecraft.player!=null) {
            var bag=WorkshopPlan.inventory(minecraft.player);
            for(var id:tracked) {
                var item=FirstBuilds.item(id);
                long n=id.equals("minecraft:oak_planks")?bag.entrySet().stream()
                        .filter(e->e.getKey().getDefaultInstance().is(ItemTags.PLANKS)).mapToLong(Map.Entry::getValue).sum()
                        :bag.getOrDefault(item,0L);
                if(n>0)stock.put(id,(int)n);
            }
        }
        return FirstBuilds.price(last,stock,pack?installed:Set.of());
    }
    @Override public void tick() {
        if(index==0 && pack && minecraft.player!=null && minecraft.player.tickCount%10==0 && !basket().equals(bill))rebuildWidgets();
    }
    private Button tab(int x,int y,int w,int h,String name,String sub,String icon,boolean active,Runnable action) {
        return addRenderableWidget(new BookArt.Tab(x,y,w,h,Component.literal(name),Component.literal(sub),icon,active,false,b->action.run()));
    }
    private void select(Path path,int step) { last=path;index=step;page=0;rebuildWidgets(); }
    private void flip(int delta) {
        int n=Math.clamp(page+delta,0,pages()-1);
        if(n!=page) { page=n;rebuildWidgets(); }
    }
    private int size() { return index==0?bill.missing().size():lines.size(); }
    private int pages() { return Math.max(1,Math.ceilDiv(size(),capacity)); }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return false;
        flip(dy<0?1:-1);
        return true;
    }
    @Override protected void init() {
        widthBook=Math.min(618,width-8);heightBook=Math.min(373,height-8);
        left=(width-widthBook)/2;top=(height-heightBook)/2;span=widthBook/2-34;
        l=left+18;r=left+widthBook/2+15;foot=top+heightBook-32;
        bill=basket();
        tab(l,top+31,span/2-1,18,"Power","","",last==Path.POWER,()->select(Path.POWER,0));
        tab(l+span/2+1,top+31,span-span/2-1,18,"Steel","","",last==Path.STEEL,()->select(Path.STEEL,0));
        int row=(foot-top-55)/cards().size();
        for(int i=0;i<cards().size();i++) {
            int n=i;
            var c=cards().get(i);
            tab(l,top+53+i*row,span,row-1,c.title,row>=29?c.note:"",FirstBuilds.key(c.icon),index==i,()->select(last,n));
        }
        tab(l,foot,span,18,"Back","","",false,this::onClose);
        lines.clear();
        if(index==0) {
            tab(r,top+31,span/2-1,18,"Full kit","","",!pack,()->{pack=false;select(last,0);});
            tab(r+span/2+1,top+31,span-span/2-1,18,"Still need","","",pack,()->{pack=true;select(last,0);});
            start=top+80;
            capacity=Math.max(1,(foot-22-start)/18);
        } else {
            start=top+53+card().diagram.split(" / ").length*18;
            for(String p:card().body.split("\n"))lines.addAll(font.split(Component.literal(p),span));
            if(FirstBuilds.CREDIT.contains(card().icon)) {
                boolean credit=installed.contains(card().icon);
                tab(r,foot-42,span,18,credit?"Counted   /   Undo":"Count one in use","",
                        FirstBuilds.key(card().icon),credit,()->{
                            if(!installed.remove(card().icon))installed.add(card().icon);
                            pack=true;rebuildWidgets();
                        });
            }
            capacity=Math.max(1,(foot-(FirstBuilds.CREDIT.contains(card().icon)?45:22)-start)/11);
        }
        page=Math.min(page,pages()-1);
        if(pages()>1) {
            tab(r,foot-20,31,17,"<","","",false,()->flip(-1)).active=page>0;
            tab(r+span-31,foot-20,31,17,">","","",false,()->flip(1)).active=page+1<pages();
        }
        tab(r,foot,span,18,index+1==cards().size()?"Packing list":"Next step","","",false,
                ()->select(last,(index+1)%cards().size()));
    }
    private void text(GuiGraphicsExtractor g,String s,int a,int b,int color) {
        g.text(font,BookArt.fit(font,s,span),a,b,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(0,0,width,height,0xb20c1118);
        BookArt.book(g,left,top,widthBook,heightBook);
        int ink=BookArt.INK,sea=0xff205846;
        text(g,"FIRST BUILDS",l,top+16,ink);
        text(g,index==0?(last==Path.POWER?"First electricity":"First steel"):card().title,r,top+16,ink);
        if(index==0) {
            text(g,bill.smelts()+" ordinary smelts",r,top+55,sea);
            text(g,pack?"Pack + marked gear":"Stock pack, tools extra",r,top+66,ink);
            int y=start;
            for(var e:bill.missing().entrySet().stream().skip(page*capacity).limit(capacity).toList()) {
                var item=FirstBuilds.item(e.getKey());
                g.item(item.getDefaultInstance(),r,y);
                String name=e.getKey().equals("minecraft:oak_planks")?"Planks":WorkshopPlan.name(item);
                g.text(font,BookArt.fit(font,e.getValue()+" × "+name,span-20),r+20,y+4,ink,false);
                y+=18;
            }
            if(bill.missing().isEmpty())text(g,"Supplies covered",r,start,sea);
        } else {
            int y=top+30;
            for(String row:card().diagram.split(" / ")) {
                int x=r;
                for(String id:row.split(" ")) {
                    g.fill(x,y,x+17,y+17,0x3966543a);
                    BookArt.icon(g,FirstBuilds.key(id),x+1,y+1);
                    if(mx>=x&&mx<x+17&&my>=y&&my<y+17)
                        g.setTooltipForNextFrame(font,FirstBuilds.item(id).getDefaultInstance().getHoverName(),mx,my);
                    x+=18;
                }
                y+=18;
            }
            text(g,card().caption,r,y+4,sea);
            for(int i=0;i<capacity && page*capacity+i<lines.size();i++)
                g.text(font,lines.get(page*capacity+i),r,start+11*i,ink,false);
        }
        if(pages()>1) {
            String s=(page+1)+" / "+pages();
            g.text(font,s,r+(span-font.width(s))/2,foot-15,ink,false);
        }
    }
}
