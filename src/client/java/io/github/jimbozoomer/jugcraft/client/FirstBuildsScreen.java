package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.guide.FirstBuilds;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds.Path;
import java.util.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FormattedCharSequence;

/** Worked examples beside the technology map. Quantities use the stock pack. */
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
    private static final List<Card> CABLE=List.of(KIT,
        new Card("Build a small kiln","Keep one furnace","small_ceramic_kiln",
            "minecraft:bricks minecraft:furnace small_ceramic_kiln","Four brick blocks and a furnace",
            "Use an ordinary furnace to make 16 bricks. Make four brick blocks. Place them above, below and either side of the furnace in a crafting table. Finish smelting your copper and tin before using up the furnace."),
        new Card("Fire the insulation","Two pieces in one job","ceramic_insulator",
            "minecraft:clay_ball unfired_insulator ceramic_insulator","One ball makes a pair",
            "Craft one clay ball alone. Put both unfired pieces in the kiln. Choose ceramic insulators, supply fuel and take both finished pieces. Bought insulators skip the kiln."),
        new Card("Cut six wires","Two runs at the bench","wire_cutters",
            "minecraft:iron_ingot minecraft:stick wire_cutters / minecraft:copper_ingot copper_wire","One ingot gives three wires",
            "Make cutters with two iron ingots above two sticks, leaving the middle column empty. At the Workshop Bench select copper wire, fit the cutters, load two copper ingots and start work. Keep the menu open while you work."),
        new Card("Wrap the cable","Craft eight together","copper_cable",
            "copper_wire copper_wire copper_wire / ceramic_insulator tin_ingot ceramic_insulator / copper_wire copper_wire copper_wire","Any arrangement",
            "Craft six wires with two fired insulators and one tin ingot. This makes eight lengths of the same copper cable as the shorter three-ingot recipe. Use them in a generator line or keep a spare run for expansion."));
    private static final List<Card> CIRCUIT=List.of(KIT,
        new Card("Fire the pottery","Two linings and a pot","small_ceramic_kiln",
            "unfired_ceramic_lining basic_ceramic_lining / unfired_ceramic_crucible ceramic_crucible","Use the small kiln",
            "Make two T shapes of four clay balls for linings. Fill the outside of a grid with seven clay balls, leaving the top middle and centre empty for a pot. Fire each in the kiln. One lining installs directly. The other goes into the heat insert."),
        new Card("Fit the crucible","Install both ceramics","small_crucible_furnace",
            "minecraft:bricks minecraft:furnace small_crucible_furnace / basic_ceramic_lining ceramic_crucible crucible_heat_insert","Three separate fittings",
            "Craft a furnace between two brick blocks. Add another brick block above each side. Fit the pot and one basic lining. For silicon, craft the other lining with two brick blocks and fit that insert. Bought silicon skips the insert and air supply."),
        new Card("Pump for silicon","Aim the bellows inward","crucible_bellows",
            "minecraft:leather iron_shaft crucible_bellows / minecraft:quartz minecraft:charcoal silicon","One quartz and one charcoal",
            "Craft bellows with four planks, two leather and one iron shaft. Place beside the crucible with the nozzle facing into it. Select silicon, load quartz and charcoal as ingredients, add separate fuel and start pumping. Stay in the menu or drive the bellows from behind."),
        new Card("Alloy the solder","One batch leaves a spare","solder_ingot",
            "tin_ingot lead_ingot solder_ingot","Tin and lead make two",
            "Smelt raw tin and lead. Put one ingot of each into the fitted crucible furnace. Select solder and supply heat. Keep the second bar. Bought solder and silicon together skip the entire crucible setup."),
        new Card("Wire the bench","One cut gives three","wire_cutters",
            "minecraft:copper_ingot wire_cutters copper_wire","Keep a second copper ingot",
            "Select wire on a Workshop Bench. Fit wire cutters and work one copper ingot into three wires. Craft the soldering tool separately with one copper ingot, a stick and a clay ball."),
        new Card("Finish four circuits","Use wire and solder","soldering_tool",
            "silicon copper_wire solder_ingot basic_circuit","One silicon, three wires, one solder",
            "At the bench choose the four-circuit job. Fit the soldering tool, supply fuel and add the parts. Start work and stay at the bench. Other circuit jobs use different ingredients and give fewer boards."));
    private static final List<Card> CAST=List.of(KIT,
        new Card("Save the old foundry","Make steel before upgrading","steel_foundry",
            "minecraft:iron_ingot coke steel_ingot steel_block","Use the Steel pages first",
            "Keep four loose bricks for the two blanks. Make 27 steel ingots for three blocks before picking up the ordinary foundry. Keep two more for basin plates and four for the first pour. If a bulk foundry is already available, mark it under Placed. It can handle fresh heats too."),
        new Card("Build the bulk shell","Five across and six deep","bulk_steel_foundry",
            "steel_block minecraft:hopper steel_block / minecraft:blast_furnace steel_foundry minecraft:blast_furnace / minecraft:bricks steel_block minecraft:bricks","Allow six clear blocks above the floor",
            "Craft around the recovered foundry as shown. Face into a clear bay. Place at the front left. Leave room outside the lowest course for a basin and bellows."),
        new Card("Attach a basin","Touch the lowest course","casting_basin",
            "steel_plate . steel_plate / minecraft:bricks ceramic_crucible minecraft:bricks / minecraft:bricks minecraft:furnace minecraft:bricks","Four brick blocks in all",
            "Hammer two steel ingots into plates on the bench. Fire a ceramic crucible in the small kiln. At the table put plates in the top corners, a brick on either side of the pot in the middle and bricks either side of the bottom furnace. Place the basin with its back touching the foundry."),
        new Card("Make the lining","Fireclay for the basin","fired_fireclay_lining",
            "minecraft:clay_ball minecraft:sand minecraft:brick fired_fireclay_lining","Hammer, then fire",
            "At the bench choose the unfired fireclay lining. Work four clay balls, one sand and two loose bricks with the hammer. Fire the blank in the kiln. Fit it in the basin. The basic crucible lining is a different part."),
        new Card("Shape a gear mould","Same mix, different job","steel_gear_mould",
            "green_gear_mould small_ceramic_kiln steel_gear_mould","Keep the finished mould",
            "Repeat the bench mix but select the gear mould. Fire it and fit it in the basin. Place bellows beside the basin facing into it. Craft them from four planks, two leather and an iron shaft."),
        new Card("Pour a gear","Four ingots per gear","steel_gear",
            "steel_ingot casting_basin steel_gear","Supply the basin itself",
            "Select the gear job. Add four steel ingots and fuel directly to the basin. Start pumping and keep the menu open, or supply 8 KE per tick from behind the bellows. Keep the output clear. Both fittings stay for the next pour."));
    private static final List<Card> PRESS=List.of(KIT,
        new Card("Stock the press","Use the Steel pages first","steel_ingot",
            "steel_ingot workshop_hammer steel_plate steel_gear","34 steel for a fresh start",
            "Make 34 ingots. Reserve 18 for two steel blocks and four for the test. Hammer twelve plates at the bench. Craft two gears from four plates each in a cross around an empty centre. Save two plates for the machine and two for its die."),
        new Card("Reserve the shafts","One pair makes four","iron_shaft",
            "minecraft:iron_ingot iron_shaft hand_crank","Save one spare shaft",
            "Craft two iron ingots vertically for four shafts. One goes inside the press. One links the socket to the drive. Craft a plank beside a third shaft for a hand crank. A powered drive can replace that crank."),
        new Card("Install the press","Leave the drive side open","batch_metal_press",
            "steel_gear minecraft:piston steel_gear / steel_plate . steel_plate / steel_block iron_shaft steel_block","Leave the centre slot empty",
            "Make the press as shown. Put the two plates on the sides of the middle row. Stand facing into a bay three wide, two deep and three high. Place at the front left. Run the shaft out to your left from the brass socket. Attach the crank to its end."),
        new Card("Fire the plate die","A reusable fitting","plate_die",
            "steel_plate green_plate_die small_ceramic_kiln plate_die","Two plates, four clay balls and sand",
            "At the bench use a hammer and select the unfired plate die. Work the ingredients, then fire the die in a small kiln. Fit the finished die to the press."),
        new Card("Run a batch","Keep the crank turning","hand_crank",
            "hand_crank iron_shaft batch_metal_press steel_plate","Supply 16 KE per tick",
            "Choose steel plates, load the four reserved ingots and leave output room. Turn the crank to drive the press. Take four plates. If motion stalls, check the shaft axis, crank direction and supply under load."));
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
    private List<Card> cards() { return switch(last) {
        case POWER->POWER;case STEEL->STEEL;case CABLE->CABLE;case CIRCUIT->CIRCUIT;case CAST->CAST;case PRESS->PRESS;
    }; }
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
        if(index==0 && pack && minecraft.player!=null && minecraft.player.tickCount%10==0 && !basket().equals(bill))
            refresh(getFocused() instanceof Button b?b.getMessage().getString():section());
    }
    private enum View { SUPPLIES, JOBS, PLACED }
    private View view=View.SUPPLIES;
    private record Row(String id,String text,String hint,boolean on) {}
    private final List<Row> rows=new ArrayList<>();
    private String focusAfter;
    private String focusName;

    private Button tab(int x,int y,int w,int h,String name,String sub,String icon,boolean active,Runnable action) {
        var button=new BookArt.Tab(x,y,w,h,Component.literal(name),Component.literal(sub),icon,active,false,b->action.run());
        addRenderableWidget(button);
        if(name.equals(focusAfter) && getFocused()==null)setFocused(button);
        return button;
    }
    private void refresh(String focus) {
        focusAfter=focus;
        rebuildWidgets();
        focusAfter=null;
    }
    private void select(Path path,int step) {
        boolean changed=last!=path;
        last=path;index=step;page=0;
        if(changed || step!=0)view=View.SUPPLIES;
        refresh(step==0 && changed?path.label:card().title);
    }
    private void flip(int delta) {
        int n=Math.clamp(page+delta,0,pages()-1);
        if(n!=page) { page=n;refresh(index==0?section():card().title); }
    }
    private int size() { return index==0?rows.size():lines.size(); }
    private int pages() { return Math.max(1,Math.ceilDiv(size(),capacity)); }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return false;
        flip(dy<0?1:-1);
        return true;
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        switch(e.key()) {
            case InputConstants.KEY_PAGEDOWN -> flip(1);
            case InputConstants.KEY_PAGEUP -> flip(-1);
            case InputConstants.KEY_HOME -> flip(-pages());
            case InputConstants.KEY_END -> flip(pages());
            default -> {return super.keyPressed(e);}
        }
        return true;
    }
    private static String name(String id) {
        return id.equals("minecraft:oak_planks")?"Planks":WorkshopPlan.name(FirstBuilds.item(id));
    }
    private String section() {
        return switch(view) { case SUPPLIES -> "Stock"; case JOBS -> "Jobs"; case PLACED -> "Placed"; };
    }
    private void toggle(String id) {
        if(!installed.remove(id))installed.add(id);
        pack=true;
        refresh(index==0?(installed.contains(id)?"✓ ":"")+name(id):installed.contains(id)?"Counted   /   Undo":"Count one in use");
    }
    private void fillRows() {
        rows.clear();
        switch(view) {
            case SUPPLIES -> bill.missing().forEach((id,n)->rows.add(new Row(id,n+" × "+name(id),"Find this supply",false)));
            case JOBS -> {
                bill.fuel().forEach((id,n)->rows.add(new Row(id,n+" coal · "+switch(id) {
                    case "small_ceramic_kiln" -> "Kiln";
                    case "small_crucible_furnace" -> "Crucible";
                    case "casting_basin" -> "Basin";
                    case "workshop_bench" -> "Bench";
                    default -> name(id);
                },name(id)+" heating fuel included in Stock",false)));
                bill.batches().forEach((id,n)->{
                    // Both jobs make the same item. The press cannot make its own starting plates.
                    if(last==Path.PRESS && id.equals("steel_plate")) {
                        if(n>1)rows.add(new Row(id,(n-1)+" × Bench plates","Hammer one steel ingot per plate",false));
                    } else rows.add(new Row(id,n+" × "+name(id),"Recipe runs, including parts used by later steps",false));
                });
                if(last==Path.PRESS)rows.add(new Row("steel_plate","1 × Press batch","Press the last four ingots together",false));
            }
            case PLACED -> {
                var choices=new LinkedHashSet<>(FirstBuilds.price(last,Map.of(),Set.of()).equipment());
                choices.addAll(bill.equipment());
                choices.add("minecraft:furnace");
                if(last==Path.STEEL || last==Path.PRESS)choices.add("bulk_steel_foundry");
                for(String id:choices) {
                    boolean on=installed.contains(id);
                    rows.add(new Row(id,(on?"✓ ":"")+name(id),
                            (on?"Undo credit":"Count one already in use")+". Do not count the same item in your pack. Pick up parts needed for upgrades.",on));
                }
            }
        }
    }
    private void stockPanel() {
        tab(r,top+30,span/2-1,18,"Full kit","","",!pack,()->{pack=false;page=0;refresh("Full kit");});
        tab(r+span/2+1,top+30,span-span/2-1,18,"Still need","","",pack,()->{pack=true;page=0;refresh("Still need");});
        for(var part:View.values()){
            int i=part.ordinal();
            String title=switch(part){case SUPPLIES->"Stock";case JOBS->"Jobs";case PLACED->"Placed";};
            tab(r+i*span/3,top+50,(i+1)*span/3-i*span/3-1,18,title,"","",view==part,()->{view=part;page=0;refresh(title);});
        }
        fillRows();
        start=top+93;
        capacity=Math.max(1,(foot-20-start)/19);
        page=Math.min(page,pages()-1);
        int y=start;
        for(var row:rows.stream().skip(page*capacity).limit(capacity).toList()) {
            tab(r,y,span,18,row.text,row.hint,FirstBuilds.key(row.id),row.on,()->{
                if(view==View.PLACED)toggle(row.id);
                else {
                    focusName=row.text;
                    minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(FirstBuilds.item(row.id))));
                }
            });
            y+=19;
        }
    }
    @Override protected void init() {
        widthBook=Math.min(618,width-8);heightBook=Math.min(373,height-8);
        left=(width-widthBook)/2;top=(height-heightBook)/2;span=widthBook/2-34;
        l=left+18;r=left+widthBook/2+15;foot=top+heightBook-32;
        if(focusAfter==null)focusAfter=focusName;
        focusName=null;
        bill=basket();
        for(var path:Path.values()){
            int i=path.ordinal()%3,y=top+30+20*(path.ordinal()/3);
            var button=(BookArt.Tab)tab(l+i*span/3,y,(i+1)*span/3-i*span/3-1,19,path.label,path.title,"",last==path,()->select(path,0));
            button.narrow(switch(path){case CAST->"Cast";case CIRCUIT->"Board";default->path.label;});
        }
        int row=(foot-top-73)/cards().size();
        for(int i=0;i<cards().size();i++) {
            int n=i;
            var c=cards().get(i);
            tab(l,top+73+i*row,span,row-1,c.title,c.note,row>=18?FirstBuilds.key(c.icon):"",index==i,()->select(last,n));
        }
        tab(l,foot,span,18,"Back","","",false,this::onClose);
        lines.clear();
        if(index==0)stockPanel();
        else {
            start=top+53+card().diagram.split(" / ").length*18;
            for(String p:card().body.split("\n"))lines.addAll(font.split(Component.literal(p),span));
            boolean creditable=FirstBuilds.CREDIT.contains(card().icon) && !(last==Path.CABLE && card().icon.equals("copper_cable"));
            if(creditable) {
                boolean credit=installed.contains(card().icon);
                tab(r,foot-42,span,18,credit?"Counted   /   Undo":"Count one in use","",
                        FirstBuilds.key(card().icon),credit,()->toggle(card().icon));
            }
            capacity=Math.max(1,(foot-(creditable?45:22)-start)/11);
        }
        page=Math.min(page,pages()-1);
        if(pages()>1) {
            tab(r,foot-20,31,17,"<","","",false,()->flip(-1)).active=page>0;
            tab(r+span-31,foot-20,31,17,">","","",false,()->flip(1)).active=page+1<pages();
        }
        tab(r,foot,span,18,index+1==cards().size()?"Packing list":"Next step","","",false,
                ()->select(last,(index+1)%cards().size()));
        focusAfter=null;
    }
    private void text(GuiGraphicsExtractor g,String s,int a,int b,int color) {
        g.text(font,BookArt.fit(font,s,span),a,b,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(0,0,width,height,0xb20c1118);
        BookArt.book(g,left,top,widthBook,heightBook);
        int ink=BookArt.INK,sea=0xff205846;
        text(g,"FIRST BUILDS",l,top+16,ink);
        text(g,index==0?last.title:card().title,r,top+16,ink);
        if(index==0) {
            String first=switch(view) {
                case SUPPLIES -> bill.smelts()+" ordinary smelts";
                case JOBS -> "Fuel and recipe runs";
                case PLACED -> "Count one in use";
            };
            String second=switch(view) {
                case SUPPLIES -> pack?"Pack + placed gear":"Tools for mining extra";
                case JOBS -> "Fuel included in stock";
                case PLACED -> "Applies to Still need";
            };
            text(g,first,r,top+72,sea);
            text(g,second,r,top+82,ink);
            if(rows.isEmpty())text(g,"Supplies covered",r,start,sea);
        } else {
            int y=top+30;
            for(String row:card().diagram.split(" / ")) {
                int x=r;
                for(String id:row.split(" ")) {
                    if(id.equals(".")){x+=18;continue;}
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
