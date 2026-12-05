package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Path;
import io.github.jimbozoomer.jugcraft.guide.JournalHonours;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Nine rows of nine cuts in each printing die. Ink and the double border follow the collection. */
final class StampAlbum extends Screen {
    private static final Map<String,int[]> DIES=Map.ofEntries(
        Map.entry("root",new int[]{56,186,511,455,455,455,511,186,56}),
        Map.entry("magnet_dynamo",new int[]{8,24,56,112,254,28,56,48,32}),
        Map.entry("steel",new int[]{16,24,88,124,238,198,124,0,254}),
        Map.entry("deposit_drill",new int[]{254,130,254,120,30,120,28,24,16}),
        Map.entry("conveyor",new int[]{0,238,170,238,0,254,341,254,0}),
        Map.entry("advanced_solar_panel",new int[]{16,146,56,124,383,124,56,146,16}),
        Map.entry("cotton",new int[]{56,108,198,130,198,124,146,84,16}),
        Map.entry("tank_gauge",new int[]{16,16,56,124,238,206,238,124,56}),
        Map.entry("diesel_generator",new int[]{68,34,68,0,254,131,131,126,0}),
        Map.entry("silicon_boule",new int[]{84,254,387,170,443,170,387,254,84}),
        Map.entry("nouveau_root",new int[]{0,0,198,313,273,273,273,313,198}),
        Map.entry("nouveau_source_jar",new int[]{124,40,198,130,146,186,146,130,254}),
        Map.entry("nouveau_magebloom_crop",new int[]{16,84,124,56,16,150,218,112,16}),
        Map.entry("nouveau_potion_jar",new int[]{56,40,40,68,130,254,222,238,124}),
        Map.entry("concordance_first_light_mastered",new int[]{16,146,56,68,511,0,124,0,16}),
        Map.entry("concordance_assay_mastered",new int[]{16,18,56,124,511,124,56,144,16}),
        Map.entry("long_night/root",new int[]{16,84,186,84,511,84,186,84,16}),
        Map.entry("long_night/theatre",new int[]{16,56,108,198,511,146,186,170,238}),
        Map.entry("long_night/glass_slippers",new int[]{108,146,108,511,273,254,146,146,254}),
        Map.entry("long_night/heart",new int[]{16,273,443,254,254,0,238,124,16})
    );
    private final QuestScreen parent;
    private Path selected;
    private List<String> earned=List.of();
    private String wearing="";
    private boolean focusPrint;
    private void choose(Path p){
        selected=p;focusPrint=true;rebuildWidgets();
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if(e.input()==InputConstants.KEY_BACKSPACE){onClose();return true;}
        if(getFocused()==null || getFocused() instanceof Print) {
            int i=paths.indexOf(getFocused() instanceof Print p?p.path:selected);
            int dest=switch(e.input()){
                case InputConstants.KEY_LEFT -> Math.max(0,i-1);
                case InputConstants.KEY_RIGHT -> Math.min(paths.size()-1,i+1);
                case InputConstants.KEY_UP -> i>=5?i-5:i;
                case InputConstants.KEY_DOWN -> i+5<paths.size()?i+5:i;
                case InputConstants.KEY_HOME -> 0;
                case InputConstants.KEY_END -> paths.size()-1;
                default -> -1;
            };
            if(dest>=0){choose(paths.get(dest));return true;}
        }
        return super.keyPressed(e);
    }
    private int x,y,w,h,l,r,span,foot,side,top;
    private final List<Path> paths=FieldJournal.paths();

    StampAlbum(QuestScreen parent,Path selected){
        super(Component.literal("Book stamps"));
        this.parent=parent;
        this.selected=selected;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void tick(){
        if(minecraft.player==null)return;
        if(!earned.equals(JournalHonours.stamps(minecraft.player)) || !wearing.equals(JournalHonours.worn(minecraft.player))) rebuildWidgets();
        if(minecraft.player.tickCount%40==0)FieldJournalClient.send("read","");
    }
    private String key(){return JournalHonours.key(selected);}
    private void tab(int a,int b,String label,String hint,boolean enabled,Runnable action){
        addRenderableWidget(new BookArt.Tab(a,b,span,18,Component.literal(label),Component.literal(hint),"",false,false,u->action.run())).active=enabled;
    }
    @Override protected void init(){
        if(minecraft.player==null)return;
        earned=JournalHonours.stamps(minecraft.player);
        wearing=JournalHonours.worn(minecraft.player);
        w=Math.min(width-12,650);h=Math.min(height-12,380);
        x=(width-w)/2;y=(height-h)/2;l=x+17;r=x+w/2+14;span=w/2-32;foot=y+h-35;
        top=y+45;side=Math.min(span/5,(foot-top-14)/4);
        for(int i=0;i<paths.size();i++){
            Path p=paths.get(i);
            if(!DIES.containsKey(JournalHonours.key(p)))throw new IllegalStateException("Missing stamp for "+p.title());
            var print=addRenderableWidget(new Print(l+(span-5*side)/2+i%5*side,top+i/5*side,p));
            if(p==selected && focusPrint){setFocused(print);focusPrint=false;}
        }
        tab(l,foot,"Back to quests","Return to your previous objective",true,this::onClose);
        boolean owned=earned.contains(key()),active=wearing.equals(key());
        tab(r,foot-21,active?"Remove title":owned?"Wear title":"Title locked",
                owned?"Only your chosen title is visible to other players":"Finish every objective on this path",
                owned,()->FieldJournalClient.send("wear",active?"":key()));
        tab(r,foot,"View path","Go to the next unfinished quest",true,()->{
            var notes=FieldJournalClient.notes();
            var goal=selected.goals().stream().filter(g->notes.count(g)<g.total()).findFirst().orElse(selected.goals().getFirst());
            minecraft.gui.setScreen(parent);parent.showGoal(goal.id());
        });
    }
    private void center(GuiGraphicsExtractor g,int a,int b,String s,int color){
        String fit=BookArt.fit(font,s,span);
        g.text(font,fit,a+(span-font.width(fit))/2,b,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        BookArt.book(g,x,y,w,h);
        center(g,l,y+21,"Book stamps   "+earned.size()+" / "+paths.size(),BookArt.INK);
        center(g,r,y+21,selected.title(),BookArt.INK);
        BookArt.rule(g,l,y+34,span);BookArt.rule(g,r,y+34,span);
        center(g,l,top+side*4+2,wearing.isEmpty()?"No title worn":"Wearing "+JournalHonours.title(wearing),BookArt.MUTED);
        int mid=r+span/2;
        int unit=Math.clamp((foot-top-70)/23,1,6);
        mark(g,mid,top+unit*10,unit,selected,true);
        int line=top+unit*20+5;
        center(g,r,line,JournalHonours.title(key()),ink(selected));
        var notes=FieldJournalClient.notes();
        long finished=selected.goals().stream().filter(a->notes.count(a)>=a.total()).count();
        center(g,r,line+13,earned.contains(key())?"Stamped":finished+" / "+selected.goals().size()+" quests complete",BookArt.INK);
        String help=earned.contains(key())?"Wear this title beside your name. Your stamps stay private.":"Finish this path and open the book to earn its stamp and title.";
        int at=line+29;
        for(var row:font.split(Component.literal(help),span)){
            if(at+9>foot-23)break;
            g.text(font,row,mid-font.width(row)/2,at,BookArt.MUTED,false);at+=10;
        }
    }
    private static int ink(Path p){
        return switch(p.group()){case "Workshop"->0xff98401e;case "Magic"->0xff633781;default->0xff155d79;};
    }
    private static void mark(GuiGraphicsExtractor g,int x,int y,int u,Path p,boolean colour){
        int c=colour?ink(p):0x78725e4a;
        // Octagonal rubber stamp with two broken rules and brass registration marks.
        for(int sign:new int[]{-1,1}){
            int a=sign<0?-9:8;
            g.fill(x-5*u,y+a*u,x+5*u,y+(a+1)*u,c);
            g.fill(x+a*u,y-5*u,x+(a+1)*u,y+5*u,c);
            for(int i=0;i<4;i++)for(int dir:new int[]{-1,1}){
                int dx=dir<0?-6-i:5+i,dy=sign<0?-8+i:7-i;
                g.fill(x+dx*u,y+dy*u,x+(dx+1)*u,y+(dy+1)*u,c);
            }
            g.fill(x-3*u,y+(a-sign*2)*u,x+3*u,y+(a-sign*2+1)*u,c);
            BookArt.star(g,x+sign*7*u,y,Math.max(1,u-1),colour?BookArt.GOLD:c);
        }
        int[] rows=DIES.get(JournalHonours.key(p));
        for(int j=0;j<9;j++)for(int i=0;i<9;i++)if((rows[j]&(256>>i))!=0){
            int a=x+i*u-9*u/2,b=y+j*u-9*u/2;
            g.fill(a,b,a+u,b+u,c);
        }
    }
    private final class Print extends Button {
        final Path path;
        Print(int a,int b,Path p){
            super(a,b,side,side,Component.literal(p.title()),v->choose(p),t->t.get());
            path=p;
            String id=JournalHonours.key(p);
            setTooltip(Tooltip.create(Component.literal(p.title()+"\n"+JournalHonours.title(id)+(earned.contains(id)?" · Earned":" · Locked"))));
        }
        @Override protected net.minecraft.network.chat.MutableComponent createNarrationMessage(){
            String id=JournalHonours.key(path);
            return super.createNarrationMessage().append(", "+JournalHonours.title(id)+(wearing.equals(id)?", worn":earned.contains(id)?", earned":", locked"));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int a=getX(),b=getY(),mid=a+side/2;
            String id=JournalHonours.key(path);
            if(path==selected || isHoveredOrFocused())g.outline(a,b,side-1,side-1,BookArt.MUTED);
            if(isFocused())g.outline(a+1,b+1,side-3,side-3,0xff125c59);
            mark(g,mid,b+side/2,Math.max(1,(side-4)/18),path,earned.contains(id));
            if(id.equals(wearing))BookArt.star(g,a+side-4,b+4,3,BookArt.GOLD);
        }
    }
}