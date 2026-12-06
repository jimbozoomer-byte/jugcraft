package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.magic.RitualSurvey;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import io.github.jimbozoomer.jugcraft.guide.magic.MagicRecipes.Card;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import static io.github.jimbozoomer.jugcraft.client.BookArt.*;
import static io.github.jimbozoomer.jugcraft.client.MagicRecipeScreen.*;

/** North is up in plan views. Frame is an elevation. Marks keep similar dark stones distinct. */
final class MagicLayoutScreen extends Screen {
    private final Screen parent;
    private final RitualSurvey plan;
    private RitualSurvey.Result report;
    private boolean checking;
    private final boolean forge,gate;
    private final int size;
    private boolean upper;
    private int x,y,w,h,l,r,span,bottom,step,left,top;
    private ComposerScroll legend;

    MagicLayoutScreen(Screen parent,Card card){
        super(Component.literal("Ritual layout"));
        this.parent=parent;this.plan=new RitualSurvey(card);
        forge=card.layout().equals("forge");gate=card.layout().equals("gate");
        size=plan.size();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    private void inspect(){
        checking=!checking;
        report=null;
        if(checking && minecraft.player!=null && minecraft.level!=null){
            var hit=minecraft.player.pick(6,1,false);
            var level=minecraft.level;
            if(hit instanceof BlockHitResult block && hit.getType()==HitResult.Type.BLOCK){
                var p=block.getBlockPos();
                if(level.hasChunkAt(p))report=plan.check(plan.anchor(p,level.getBlockState(p)),
                        pos->level.hasChunkAt(pos)?level.getBlockState(pos):null);
            }
        }
        legend=null;
        rebuildWidgets();
    }
    private int action(int at,String title,String hint,Runnable click){
        legend.add(new Tab(r,0,span-9,22,Component.literal(title),Component.literal(hint),"",false,false,u->{
            click.run();legend=null;rebuildWidgets();
        }),at);
        return at+26;
    }
    private int findings(int at){
        if(report==null)return text(at,"Aim within six blocks at "+(gate?"the gateway core":"the station or the middle floor tile")+" before opening the book. Check again.");
        at=action(at,"Trace in world","Show changing outlines for five minutes. Reopen any Layout to stop.",()->RitualOutlines.pin(plan,report));
        if(gate)at=action(at,"Turn frame","Check the other upright direction",()->{
            var level=minecraft.level;
            report=plan.check(report.anchor(),!report.alongX(),p->level.hasChunkAt(p)?level.getBlockState(p):null);
        });
        int missing=Math.max(0,plan.offerings()-report.stands());
        String heading=report.issues().isEmpty() && missing==0?"Pattern matches":"Check the marked spaces";
        at=text(at,heading+" at "+report.anchor().toShortString()+(gate?(report.alongX()?" along X":" along Z"):"")+".");
        if(missing>0)at=text(at,"Add "+missing+" more pedestal(s) at free S positions for these offerings.");
        for(var issue:report.issues())at=text(at,issue.pos().toShortString()+"   "+issue.reason());
        return text(at,"Local block snapshot only. Check supplies, permissions and power separately. If the centre is wrong, aim again and reopen.");
    }
    private static int tint(char c){
        return switch(c){
            case 'F','G','A' -> 0xffe9ac3e;
            case 'C','B' -> 0xff70ccdd;
            case 'S','R' -> 0xff92ca8a;
            default -> 0xffa69687;
        };
    }
    private int text(int at,String message){
        var p=new Paragraph(Component.literal(message).withColor(INK&0xffffff),font,span-11,INK);
        p.setX(r+1);
        return at+legend.add(p,at).getHeight()+6;
    }
    private int supply(int at,String mark,int count,Identifier id){
        String title=mark+count+" × "+name(id);
        var b=new Tab(r+6,0,span-15,24,Component.literal(title),Component.literal("Find materials"),id.toString(),false,false,
                u->minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(item(id)))));
        legend.add(b,at);
        return font.width(title)>span-50?text(at+26,name(id)):at+27;
    }
    @Override protected void init(){
        w=Math.min(width-12,700);h=Math.min(height-12,410);x=(width-w)/2;y=(height-h)/2;
        l=x+17;r=x+w/2+14;span=w/2-32;bottom=y+h-41;
        step=Math.min(39,Math.min(span,bottom-y-59)/size);
        left=l+(span-step*size)/2;top=y+46+(bottom-y-54-step*size)/2;
        addRenderableWidget(new Tab(l,bottom,span/2-1,18,Component.literal("Back"),Component.literal("Return to the recipe"),"",false,false,u->onClose()));
        addRenderableWidget(new Tab(l+span/2+1,bottom,span-span/2-1,18,Component.literal(checking?"Hide":"Check"),
                Component.literal("Aim at the station or centre floor tile before opening. Compare nearby blocks."),"",false,false,u->inspect()));
        if(!gate)addRenderableWidget(new Tab(r,bottom,span,18,Component.literal(upper?"Show floor":"Show equipment"),
                Component.literal("Change layer"),"",false,false,u->{upper=!upper;legend=null;rebuildWidgets();}));
        double scroll=legend==null?0:legend.scrollAmount();
        legend=addRenderableWidget(new ComposerScroll(minecraft,r,y+43,span,bottom-y-48,u->{}));
        String note;
        if(gate)note="Build upright along either axis. Keep the middle nine spaces empty. Skip the four corners. Stripped logs also work in the matching positions.";
        else if(forge && upper)note="Centre the forge. Each S marks a possible pedestal, including magnetized ones. Put one offering on each used stand and leave unused positions empty.";
        else if(forge)note="Lay one flat floor. A marks gilded stone, including the centre under the forge. C marks the four arcane stones. Blank corners are free.";
        else if(upper)note="Set the plate directly above the middle Livingrock. Add mana and the exact offerings.";
        else note="Use Livingrock at the centre and corners. Shimmerrock also works there. The four blue blocks are lapis.";
        int at=1;
        if(RitualOutlines.pinned()){
            at=action(at,"Stop tracing","Remove the temporary outlines",RitualOutlines::clear);
            at=text(at,"Close the book to build. Follow white first. Amber needs a block, red needs attention and blue is a choice. Marks last five minutes nearby.");
        }
        if(checking)at=findings(at);
        at=text(at,note);
        if(forge && upper)at=text(at,"Use "+plan.offerings()+" stand(s) for this recipe. To form tier one, leave space over the floor and use Mundabitur Dust on a Smithing Table at the centre.");
        var counts=new LinkedHashMap<Character,Integer>();
        for(int j=0;j<size;j++)for(int i=0;i<size;i++){
            char s=plan.symbol(upper,i,j);
            if(s!='*' && s!='.')counts.merge(s,1,Integer::sum);
        }
        for(var e:counts.entrySet())at=supply(at,e.getKey()+"   ",e.getValue(),plan.material(e.getKey()));
        if(gate){
            at=text(at+5,"Place two pylons within five blocks of the core, each directly over its own pool. Charge each with 100,000 mana and use the wand on the core. Leave another 250 per pool per trade.");
            at=supply(at,"",2,Jugcraft.id("jugtania_mana_pool"));
            at=supply(at,"",2,Jugcraft.id("jugtania_natura_pylon"));
            at=supply(at,"",1,Jugcraft.id("jugtania_twig_wand"));
        }else if(forge && upper){
            at=text(at+5,"Use a blacksmith gavel on the forge to start. Iron is one option.");
            at=supply(at,"",1,Jugcraft.id("forbidden_iron_blacksmith_gavel"));
            at=supply(at,"",1,Identifier.parse("minecraft:smithing_table"));
            at=supply(at,"",1,Jugcraft.id("forbidden_mundabitur_dust"));
        }
        if(!checking)text(at+6,"Aim at "+(gate?"the gateway core":"the station or centre floor tile")+" before opening the book. Check compares blocks and offers temporary outlines.");
        legend.arrange(scroll);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xac0d1018);book(g,x,y,w,h);
        g.text(font,fit(font,gate?"Gate   /   front":upper?"Equipment   /   top":"Floor   /   top",span),l,y+20,INK,false);
        g.text(font,gate?"5 × 5   ·   upright":size+" × "+size+"   ·   north up",l,y+32,MUTED,false);
        String title=gate?"Gate materials":upper?"Above the floor":"Base materials";
        String hover=null;
        for(int j=0;j<size;j++)for(int i=0;i<size;i++){
            int a=left+i*step,b=top+j*step;
            char s=plan.symbol(upper,i,j);
            g.fill(a,b,a+step-1,b+step-1,s=='*'?0x22805c3d:s=='.'?0x4478b9c4:0xff544432);
            if(report!=null){
                var pos=plan.cell(report.anchor(),report.alongX(),upper,i,j);
                if(report.issues().stream().anyMatch(v->v.pos().equals(pos)))g.fill(a,b,a+step-1,b+step-1,0xffc13f35);
            }
            boolean over=mx>=a && mx<a+step && my>=b && my<b+step;
            if(s=='*' || s=='.'){
                if(over)hover=s=='.'?"Keep clear":"Unspecified";
                continue;
            }
            var id=plan.material(s);
            if(over)hover=name(id);
            if(step>=24)icon(g,id.toString(),a+(step-16)/2,b+(step-16)/2);
            int tx=step>=24?a+1:a+(step-6)/2,ty=step>=24?b+1:b+(step-9)/2;
            g.fill(tx-1,ty-1,tx+6,ty+9,tint(s));
            g.text(font,String.valueOf(s),tx,ty,INK,false);
        }
        g.text(font,fit(font,hover==null?title:hover,span),r,y+20,INK,false);rule(g,r,y+35,span);
    }
}
