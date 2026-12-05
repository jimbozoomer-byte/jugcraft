package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.FactoryPlan.Request;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Explicit quantities from the player's stores. A building order has already credited the pack. */
public final class FactoryStockScreen extends FactoryPage {
    private final FactoryPlanScreen parent;
    private final FactoryPlan plan;
    private final Request row;
    private EditBox total,use;
    private int index;
    private boolean exact;
    private String error="";
    FactoryStockScreen(FactoryPlanScreen parent,FactoryPlan plan,Request row) {
        super(Component.literal("Assign stock"));
        this.parent=parent;
        this.plan=plan;
        this.row=row;
        exact=plan.fixed(row);
        if(row.material()!=null)index=Math.max(0,row.part().choices().indexOf(row.material().id()));
    }
    private Identifier id(){return row.part().choices().get(index);}
    private FactoryBook.Key material(){return new FactoryBook.Key(row.part().fluid(),id());}
    private long elsewhere(){return plan.usedElsewhere(row,material());}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void tick(){parent.tick();}
    private EditBox field(int b,String label,long n) {
        var box=addRenderableWidget(new EditBox(font,x+w-129,y+b,114,18,Component.literal(label)));
        box.setMaxLength(19);
        box.setValue(Long.toString(n));
        return box;
    }
    private void pick(int by) {
        index+=by;
        exact=true;
        error="";
        total=null;use=null;
        rebuildWidgets();
    }
    private long value(EditBox box) {
        String s=box.getValue();
        return s.isEmpty()?0:Long.parseLong(s);
    }
    private void apply() {
        try {
            plan.assign(row,id(),value(total),value(use),exact && row.part().choices().size()>1);
            onClose();
            parent.edited(row,"Updated stock. Gather shows what is still missing.");
        } catch(ArithmeticException|NumberFormatException e){error="Enter whole numbers that fit this order.";}
        catch(IllegalArgumentException e){error=e.getMessage();}
    }
    @Override protected void init() {
        w=Math.min(385,width-8);h=220;x=(width-w)/2;y=(height-h)/2;
        String a=total==null?null:total.getValue(),b=use==null?null:use.getValue();
        total=field(75,"In storage",plan.available(material()));
        use=field(103,"For this input",material().equals(row.material())?row.stored():0);
        if(a!=null)total.setValue(a);
        if(b!=null)use.setValue(b);
        key(12,8,47,17,"Back",this::onClose);
        key(w-59,8,47,17,"Apply",this::apply);
        if(row.part().choices().size()>1) {
            key(w-60,34,22,18,"<",()->pick(-1)).active=index>0;
            key(w-35,34,22,18,">",()->pick(1)).active=index+1<row.part().choices().size();
        }
        if(row.part().choices().size()>1) {
            key(182,147,w-195,18,exact?"Exact only":"Any match",()->{exact=!exact;rebuildWidgets();})
                    .tip("Exact only uses earlier surplus of this material even with zero assigned. Assigning stock always fixes the choice. To allow any material, release stock and clear the source.");
        }
        key(12,147,84,18,"Use available",()->{
            try {use.setValue(Long.toString(Math.min(row.amount(),Math.max(0,value(total)-elsewhere()))));error="";}
            catch(NumberFormatException e){error="Enter a whole number.";}
        }).tip("Fill this input from the declared total, leaving other assignments alone.");
        key(100,147,75,18,"Release",()->use.setValue("0")).tip("Set this assignment to zero. Apply to save.");
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        g.fill(x,y,x+w,y+h,BG);g.fill(x,y,x+w,y+2,GOLD);
        text(g,"Assign stored material",x+72,y+12,GOLD,w-139);
        g.fill(x+8,y+31,x+w-8,y+68,PANEL);
        var p=FactoryPlan.one(material(),row.part().role());
        g.item(plan.book.first(p).icon(),x+15,y+40);
        text(g,plan.book.names(p),x+39,y+37,WHITE,w-105);
        text(g,"Need "+row.amount()+(p.fluid()?" mB":" items")+"   ·   Choice "+(index+1)+" / "+row.part().choices().size(),x+39,y+52,DIM,w-52);
        text(g,"Total in storage",x+15,y+80,WHITE,w-151);
        text(g,"Assign to this input",x+15,y+108,MINT,w-151);
        text(g,"Assigned elsewhere   "+elsewhere()+"     ·     Earlier surplus   "+row.earlier().getOrDefault(material(),0L),x+15,y+131,SKY,w-28);
        String tip=plan.order==null?"Enter one total for this material across the plan. Assign part to this input. This is a worksheet. Nothing moves.":
            "The Field Guide already counted your pack. Enter extra storage only. Nothing moves or gets reserved.";
        int b=y+175;
        for(var line:font.split(Component.literal(error.isEmpty()?tip:error),w-28)) {
            g.text(font,line,x+14,b,error.isEmpty()?DIM:GOLD,false);b+=10;
        }
    }
}
