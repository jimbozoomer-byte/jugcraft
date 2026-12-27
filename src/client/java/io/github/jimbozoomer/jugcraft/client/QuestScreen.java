package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Goal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Path;
import io.github.jimbozoomer.jugcraft.guide.QuestChecklist;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Optional personal quests. Every check comes from the current server's advancements. */
final class QuestScreen extends Screen {
    private static final int INK=0xfff4f6fa, MUTED=0xffbac6d7, GREEN=0xffb1f383, BRASS=0xff83e9e9;
    private final Screen parent;
    private final List<GuideProjects.Project> projects=GuideProjects.load();
    private FieldIndex index;
    private int edition=-1, cooldown;
    private FieldJournal.Snapshot notes;
    private QuestChecklist checklist;
    private Path path;
    private Goal goal;
    private List<Path> section;
    private ComposerScroll body;
    private int x,y,w,h,r,span,foot,spacing;
    private boolean chosen;
    private Button current;

    QuestScreen(Screen parent,String start) {
        super(Component.literal("Quests"));
        this.parent=parent;
        notes=FieldJournalClient.notes();
        chosen=select(start);
        if (!chosen) resume();
    }
    private void resume() {
        if (select(notes.pin())) return;
        path=FieldJournal.paths().stream().filter(p->p.goals().stream().anyMatch(g->!done(g)&&notes.count(g)>=0))
                .findFirst().orElse(FieldJournal.paths().getFirst());
        goal=next(path);
    }
    void showGoal(String id) {
        if (!goal.id().equals(id) && select(id)) {
            chosen=true;body=null;cooldown=0;
        }
    }

    private boolean select(String id) {
        for (var p:FieldJournal.paths()) for (var g:p.goals()) if (g.id().equals(id)) {
            path=p;goal=g;return true;
        }
        return false;
    }
    private boolean done(Goal g) {return notes.count(g)>=g.total();}
    private int complete(Path p) {return (int)p.goals().stream().filter(this::done).count();}
    private String progress(Goal g) {
        int n=notes.count(g);
        if (n<0) return "Unavailable";
        if (done(g)) return "Complete";
        return g.total()==1?"Open":n+" of "+g.total();
    }
    private Goal next(Path p) {
        return p.goals().stream().filter(g->g.id().equals(notes.pin())).findFirst()
                .or(()->p.goals().stream().filter(g->!done(g)&&notes.count(g)>=0).findFirst())
                .orElse(p.goals().getFirst());
    }
    private void pick(Path p, Goal g) {
        chosen=true;path=p;goal=g;body=null;cooldown=0;
        rebuildWidgets();
        setFocused(current);
    }
    private void turn(int delta) {
        var other=section.get(Math.floorMod(section.indexOf(path)+delta,section.size()));
        pick(other,next(other));
    }
    private Button tab(int a,int b,int width,String label,String tip,boolean selected,Runnable click) {
        return addRenderableWidget(new BookArt.Tab(a,b,width,18,Component.literal(label),Component.literal(tip),
                "",selected,true,unused->click.run()));
    }
    private int text(int at,String message,int color) {
        var p=new BookArt.Paragraph(Component.literal(message).withColor(color&0xffffff),font,span-11,color);
        p.setX(r+1);
        return at+body.add(p,at).getHeight()+4;
    }
    private int link(int at,String label,String hint,String icon,Runnable click) {
        body.add(new BookArt.Tab(r,0,span-9,21,Component.literal(label),Component.literal(hint),icon,
                false,true,unused->click.run()),at);
        return at+24;
    }
    private void refresh() {
        FieldJournalClient.send("quest",goal.id());
        cooldown=40;
    }

    @Override public void tick() {
        var fresh=FieldJournalClient.notes();
        if (!chosen && notes.counts().isEmpty() && !fresh.counts().isEmpty()) {
            notes=fresh;
            resume();
            body=null;cooldown=0;checklist=null;
        }
        if (!fresh.equals(notes) || !FieldJournalClient.checklist(goal.id()).equals(checklist)
                || edition!=EncyclopediaClient.navigator().applied()) {
            boolean focus=getFocused()==current;
            rebuildWidgets();
            if (focus) setFocused(current);
        }
        if (--cooldown<=0) refresh();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override protected void init() {
        notes=FieldJournalClient.notes();
        checklist=FieldJournalClient.checklist(goal.id());
        if (index==null || edition!=EncyclopediaClient.navigator().applied()) {
            index=new FieldIndex();
            edition=EncyclopediaClient.navigator().applied();
        }
        if (cooldown<=0) refresh();
        AtlasArt.prepare();
        w=Math.min(width-16,258);h=Math.min(height-16,294);
        x=(width-w)/2;y=(height-h)/2;r=x+9;span=w-18;foot=y+h-24;
        tab(r+span-51,y+7,51,"Stamps","View collected stamps and choose a title",false,
                ()->minecraft.gui.setScreen(new StampAlbum(this,path)));
        section=FieldJournal.paths().stream().filter(p->p.group().equals(path.group())).toList();
        tab(r,y+39,16,"<","Previous path (Page Up)",false,()->turn(-1)).active=section.size()>1;
        tab(r+span-16,y+39,16,">","Next path (Page Down)",false,()->turn(1)).active=section.size()>1;
        spacing=(span-66)/Math.max(1,path.goals().size()-1);
        for(int i=0;i<path.goals().size();i++) {
            var g=path.goals().get(i);
            var b=addRenderableWidget(new Stop(r+21+i*spacing,y+36,g));
            if(g==goal)current=b;
        }
        double scroll=body==null?0:body.scrollAmount();
        body=addRenderableWidget(new ComposerScroll(minecraft,r,y+69,span,foot-y-75,unused->{}));
        int at=text(1,FieldIndex.hint(goal),INK);
        boolean pinnedHere=goal.id().equals(notes.pin());
        if (goal.total()>1 || pinnedHere || done(goal) || notes.count(goal)<0)
            at=text(at,progress(goal)+(pinnedHere?"   /   Pinned":""),done(goal)?GREEN:BRASS);
        if(checklist.goal().equals(goal.id()) && !checklist.parts().isEmpty()){
            at=text(at+2,checklist.parts().size()>1?"Collect in any order":"Collect once",BRASS);
            for(var part:checklist.parts()){
                var item=BuiltInRegistries.ITEM.getValue(Identifier.parse(part.item()));
                var label=item.getDefaultInstance().getHoverName().getString();
                at=link(at,(part.done()?"Done   ":"Find   ")+label,"Look up "+label+" in field notes, learned recipes and factory jobs.",part.item(),
                        ()->minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(item))));
            }
        }
        var reading=index.reading(path,goal);
        if(reading!=null)at=link(at,"Read guide",reading.title(),reading.icon(),()->FieldIndexScreen.openReading(this,
                parent instanceof EncyclopediaScreen e?e.back():EncyclopediaScreen.Back.GAME,reading));
        for(var p:projects) if(p.goal().equals(goal.id())) {
            at=link(at,p.title(),"Open the four project steps",p.icon(),()->minecraft.gui.setScreen(parent instanceof ProjectScreen previous && previous.showing(p.id()) ? previous : new ProjectScreen(this,p.route(),p.id())));
        }
        if(path.group().equals("Workshop")){
            at=link(at,"Factory jobs","Look up the example station or material in the server's job list.",goal.icon(),
                    ()->minecraft.gui.setScreen(FactoryScreen.forProject(Identifier.parse(goal.icon()),()->minecraft.gui.setScreen(this))));
        }
        at=text(at+3,path.title(),BRASS);
        at=text(at,path.intro(),INK);
        text(at,"Complete these goals in any order. Your advancements count automatically.",MUTED);
        body.arrange(scroll);
        boolean pin=notes.pin().equals(goal.id());
        int quarter=(span-6)/4;
        tab(r,foot,quarter,"Back","Return to the previous screen",false,this::onClose);
        Goal pinned=FieldJournal.goal(notes.pin());
        tab(r+quarter+2,foot,quarter,"Pinned",pinned==null?"Pin a quest to return here":FieldIndex.name(pinned),false,()->{
            if(select(notes.pin()))pick(path,goal);
        }).active=pinned!=null;
        int pinX=r+2*quarter+4;
        tab(pinX,foot,r+span-quarter-2-pinX,pin?"Unpin":"Pin quest","Show this objective while playing",pin,
                ()->FieldJournalClient.send("pin",pin?"":goal.id())).active=pin||notes.count(goal)>=0;
        tab(r+span-quarter,foot,quarter,"Next","Visit the next objective in this path",false,()->step(1));
    }

    private void step(int d){
        var list=path.goals();
        pick(path,list.get(Math.floorMod(list.indexOf(goal)+d,list.size())));
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(mx>=r && mx<r+span && my>=y+32 && my<y+66 && dy!=0){turn(dy<0?1:-1);return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }
    @Override public boolean keyPressed(KeyEvent e){
        switch(e.input()){
            case InputConstants.KEY_PAGEUP -> {turn(-1);return true;}
            case InputConstants.KEY_PAGEDOWN -> {turn(1);return true;}
            case InputConstants.KEY_BACKSPACE -> {onClose();return true;}
            case InputConstants.KEY_LEFT,InputConstants.KEY_RIGHT -> {
                if(getFocused()==null || getFocused() instanceof Stop){step(e.input()==InputConstants.KEY_LEFT?-1:1);return true;}
            }
        }
        return super.keyPressed(e);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        FieldTrees.panel(parent,g,width,height,x,y,w,h,30,29);
        g.text(font,BookArt.fit(font,FieldIndex.name(goal),span-57),r,y+5,INK,false);
        String count=path.group()+"  ·  "+complete(path)+" / "+path.goals().size()+" goals";
        g.text(font,BookArt.fit(font,count,span-57),r,y+17,MUTED,false);
        for(int i=1;i<path.goals().size();i++){
            int u=r+33+(i-1)*spacing;
            boolean reached=done(path.goals().get(i-1)) && done(path.goals().get(i));
            AtlasArt.link(g,u,y+48,u+spacing,y+48,reached?AtlasArt.DONE:AtlasArt.NORMAL,0.75f,0);
        }
    }
    private final class Stop extends Button {
        final Goal g;
        final ItemStack icon;
        Stop(int a,int b,Goal g){
            super(a,b,24,24,Component.literal(FieldIndex.name(g)+" · "+progress(g)),unused->pick(path,g),DEFAULT_NARRATION);
            this.g=g;
            icon=FieldTrees.icon(g.icon());
            setTooltip(Tooltip.create(getMessage().copy().append("\n"+FieldIndex.hint(g))));
        }
        @Override protected void extractContents(GuiGraphicsExtractor out,int mx,int my,float dt){
            boolean focus=isHoveredOrFocused() || g==goal;
            int style=focus ? AtlasArt.FOCUS : done(g) ? AtlasArt.DONE : AtlasArt.NORMAL;
            AtlasArt.node(out,icon,getX()+12,getY()+12,focus?14:12,g==goal?2:0,style,done(g));
        }
    }
}
