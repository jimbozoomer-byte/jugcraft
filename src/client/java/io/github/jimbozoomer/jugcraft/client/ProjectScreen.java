package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.GuideProjects.Project;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Two-page project reader. Numbered stops are suggestions. Only original advancements supply progress. */
final class ProjectScreen extends Screen {
    private static final int INK=0xfff4f6fa, GREEN=0xffb1f383, BRASS=0xff83e9e9, PLUM=0xffd4bcff;
    private final Screen parent;
    private final List<Project> projects=GuideProjects.load();
    private record Visit(Project project,int step,double scroll) {}
    private final ArrayDeque<Visit> history=new ArrayDeque<>();
    private Project project;
    private List<Project> section;
    private int step, first, capacity, x,y,w,h,l,r,span,foot,accent,spacing;
    private ComposerScroll body;
    private double scroll;
    private FieldJournal.Snapshot notes;
    private Object pages;
    private GuideProjects readings;
    private Item item;
    private String counter, heading;
    private final Button[] stops=new Button[4];

    boolean showing(String id) {return project!=null && project.id().equals(id);}

    ProjectScreen(Screen parent,String route,String id) {
        super(Component.literal("Field projects"));
        this.parent=parent;
        project=projects.stream().filter(p->p.id().equals(id)).findFirst()
                .orElseGet(()->projects.stream().filter(p->p.route().equals(route)).findFirst().orElse(null));
        FieldJournalClient.send("read","");
    }

    ProjectScreen(Screen parent, Project project, int step) {
        this(parent,project.route(),project.id());
        if (this.project != null && step >= 0 && step < this.project.steps().size()) this.step = step;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() {
        if (history.isEmpty()) { minecraft.gui.setScreen(parent); return; }
        var visit=history.removeLast();
        project=visit.project();step=visit.step();scroll=visit.scroll();
        body=null;rebuildWidgets();
    }

    private void choose(Project p, int n) {
        boolean same=p==project;
        project=p;step=n;scroll=0;body=null;
        rebuildWidgets();
        if (same) setFocused(stops[n]);
    }
    private void follow(Project p) {
        if (history.size()==32) history.removeFirst();
        history.addLast(new Visit(project,step,body.scrollAmount()));
        choose(p,0);
    }
    private void turn(int direction) {
        int target=first+direction*capacity;
        if (target>=0 && target<section.size()) choose(section.get(target),0);
    }
    private Button tab(int a,int b,int width,int height,String title,String detail,String icon,boolean active,Runnable click) {
        return addRenderableWidget(new BookArt.Tab(a,b,width,height,Component.literal(title),Component.literal(detail),
                icon,active,true,unused->click.run()));
    }
    private int paragraph(int at,String text,int color) {
        var p=new BookArt.Paragraph(Component.literal(text).withColor(color&0xffffff),font,span-10,color);
        p.setX(r+2);
        return at+body.add(p,at).getHeight()+3;
    }
    private Button action(int at,String text,String tip,String icon,Runnable click) {
        return body.add(new BookArt.Tab(r+1,0,span-9,20,Component.literal(text),Component.literal(tip),icon,
                false,true,unused->click.run()),at);
    }

    @Override protected void init() {
        AtlasArt.prepare();
        w=Math.min(658,width-Math.clamp(width-400,14,52));h=Math.min(408,height-12);
        x=(width-w)/2;y=(height-h)/2;l=x+17;r=x+w/2+14;span=w/2-32;foot=y+h-31;
        if (project==null) {
            tab(l,foot,span,19,"Back","No projects in this edition.","",false,this::onClose);
            return;
        }
        if (body!=null) scroll=body.scrollAmount();
        notes=FieldJournalClient.notes();
        pages=EncyclopediaClient.navigator().pages();
        if (readings==null) readings=new GuideProjects(this);
        boolean magic=project.route().equals("magic");
        accent=magic?PLUM:GREEN;
        heading=magic?"Magic projects":"Workshop projects";
        section=projects.stream().filter(p->p.route().equals(project.route())).toList();
        int room=foot-y-67;
        capacity=Math.max(1,room/(span<182?24:35));
        first=section.indexOf(project)/capacity*capacity;
        int row=Math.min(42,room/capacity);
        for (int i=first;i<Math.min(first+capacity,section.size());i++) {
            Project p=section.get(i);
            var button=tab(l,y+42+(i-first)*row,span,row-2,p.title(),p.intro(),p.icon(),p==project,()->choose(p,0));
            if (font.width(p.title())>span-35) button.setMessage(Component.literal(p.shortTitle()));
        }
        counter=(first/capacity+1)+" / "+((section.size()+capacity-1)/capacity);
        tab(l,foot-23,31,18,"<","Previous projects (Page Up)","",false,()->turn(-1)).active=first>0;
        tab(l+span-31,foot-23,31,18,">","More projects (Page Down)","",false,()->turn(1)).active=first+capacity<section.size();
        int half=(span-3)/2;
        tab(l,foot,half,19,"Back","Return to the previous reading","",false,this::onClose);
        var other=projects.stream().filter(p->!p.route().equals(project.route())).findFirst();
        if (other.isPresent()) tab(l+half+3,foot,span-half-3,19,magic?"Workshop":"Magic",
                "Browse the other collection","",false,()->follow(other.get()));
        spacing=(span-24)/3;
        for (int i=0;i<4;i++) {
            int n=i;
            var s=project.steps().get(i);
            stops[i]=addRenderableWidget(new Stop(r+spacing*i,y+41,n,s.title(),s.item()));
        }
        var s=project.steps().get(step);
        item=BuiltInRegistries.ITEM.getValue(Identifier.parse(s.item()));
        body=addRenderableWidget(new ComposerScroll(minecraft,r,y+71,span,foot-y-76,unused->{}));
        var reading=readings.resolve(project,s);
        int at=paragraph(0,(step+1)+" / 4   "+s.title(),accent);
        at=paragraph(at,s.text(),INK);
        if (reading!=null && reading.label().equals("Start here")) at=paragraph(at,reading.title(),BRASS);
        if (!magic) {
            action(at+3,"Factory jobs","Look up this station or material in the server's production recipes.",s.item(),
                    ()->minecraft.gui.setScreen(FactoryScreen.forProject(Identifier.parse(s.item()),()->minecraft.gui.setScreen(this))));
            at+=29;
        }
        at=paragraph(at+4,"About this project",BRASS);
        at=paragraph(at,project.intro(),INK)+4;
        var goal=FieldJournal.goal(project.goal());
        if (goal!=null) {
            int count=notes.count(goal);
            String progress=count<0?"Unavailable":count>=goal.total()?"Complete":count+" / "+goal.total();
            at=paragraph(at+3,"Related goal     "+progress,BRASS);
            at=paragraph(at,FieldIndex.name(goal)+". "+FieldIndex.hint(goal),INK);
            boolean pinned=notes.pin().equals(goal.id());
            action(at,pinned?"Unpin goal":"Pin goal","Track the original advancement while playing.",goal.icon(),
                    ()->FieldJournalClient.send("pin",pinned?"":goal.id())).active=pinned||count>=0;
            at+=26;
            action(at,"Quest details","See the whole path and any outstanding collection items.",goal.icon(),
                    ()->{
                        if (parent instanceof QuestScreen book) {book.showGoal(goal.id());minecraft.gui.setScreen(book);}
                        else minecraft.gui.setScreen(new QuestScreen(this,goal.id()));
                    });
            at+=26;
        }
        for (var p:projects) if (p.id().equals(project.next())) {
            at=paragraph(at+2,"Another project",BRASS);
            action(at,p.title(),p.intro(),p.icon(),()->follow(p));
        }
        body.arrange(scroll);
        tab(r,foot,half,19,reading==null?"No page":reading.label(),reading==null?"Reading unavailable in this edition.":reading.title(),
                "",false,()->{if(reading!=null)reading.open().run();}).active=reading!=null;
        tab(r+half+3,foot,span-half-3,19,"Recipes","Search the server's crafting list for "+item.getDefaultInstance().getHoverName().getString()
                +". Some finds and machine jobs only have a reading.","",false,
                ()->minecraft.gui.setScreen(new BuildListScreen(this,item,1))).active=!item.getDefaultInstance().isEmpty();
    }

    @Override public void tick() {
        if (project!=null && (notes!=FieldJournalClient.notes() || pages!=EncyclopediaClient.navigator().pages())) rebuildWidgets();
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if (project!=null && dy!=0 && mx>=l && mx<r && my>=y+40 && my<foot) {
            turn(dy<0?1:-1);return true;
        }
        return super.mouseScrolled(mx,my,dx,dy);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (project!=null) switch (e.input()) {
            case InputConstants.KEY_PAGEUP -> {turn(-1);return true;}
            case InputConstants.KEY_PAGEDOWN -> {turn(1);return true;}
            case InputConstants.KEY_BACKSPACE -> {onClose();return true;}
            case InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT -> {
                if (getFocused()==null || getFocused() instanceof Stop) {
                    choose(project,Math.floorMod(step+(e.input()==InputConstants.KEY_LEFT?-1:1),4));return true;
                }
            }
        }
        return super.keyPressed(e);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        FieldTrees.panel(parent,g,width,height,x,y,w,h,34,36);
        if (project==null) return;
        g.text(font,BookArt.fit(font,heading,span),l+1,y+20,accent,false);
        g.text(font,font.width(project.title())>span?project.shortTitle():project.title(),r,y+20,accent,false);
        g.text(font,counter,l+(span-font.width(counter))/2,foot-18,INK,false);
        for(int i=0;i<3;i++) {
            int a=r+spacing*i+12;
            AtlasArt.link(g,a,y+53,a+spacing,y+53,i==step-1 ? AtlasArt.FOCUS : AtlasArt.NORMAL,0.75f,0);
        }
    }

    private final class Stop extends Button {
        private final int n;
        private final ItemStack icon;
        Stop(int x,int y,int index,String title,String icon) {
            super(x,y,24,24,Component.literal((index+1)+". "+title),unused->choose(project,index),DEFAULT_NARRATION);
            this.n=index;this.icon=FieldTrees.icon(icon);
            setTooltip(Tooltip.create(getMessage()));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
            boolean focus=n==step || isHoveredOrFocused();
            AtlasArt.node(g,icon,getX()+12,getY()+12,focus?14:12,n==step?2:0,focus?AtlasArt.FOCUS:AtlasArt.NORMAL,false);
        }
    }
}
