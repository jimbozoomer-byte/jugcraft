package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Goal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Path;
import io.github.jimbozoomer.jugcraft.guide.QuestChecklist;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Optional personal quests. Every check comes from the current server's advancements. */
final class QuestScreen extends Screen {
    private static final int INK=BookArt.INK, MUTED=BookArt.MUTED, GREEN=0xff256249, BRASS=0xff895122;
    private static final List<String> GROUPS=FieldJournal.paths().stream().map(Path::group).distinct().toList();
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
    private int x,y,w,h,l,r,span,foot,landscape,first,capacity,spacing;
    private String page;
    private Identifier picture;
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
        int n=first+capacity*delta;
        if (n>=0 && n<section.size()) pick(section.get(n),next(section.get(n)));
    }
    private Button tab(int a,int b,int width,String label,String tip,boolean selected,Runnable click) {
        return addRenderableWidget(new BookArt.Tab(a,b,width,18,Component.literal(label),Component.literal(tip),
                "",selected,false,unused->click.run()));
    }
    private int text(int at,String message,int color) {
        var p=new BookArt.Paragraph(Component.literal(message).withColor(color&0xffffff),font,span-11,color);
        p.setX(r+1);
        return at+body.add(p,at).getHeight()+4;
    }
    private int link(int at,String label,String hint,String icon,Runnable click) {
        body.add(new BookArt.Tab(r,0,span-9,21,Component.literal(label),Component.literal(hint),icon,
                false,false,unused->click.run()),at);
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
        w=Math.min(width-12,700);h=Math.min(height-12,410);
        x=(width-w)/2;y=(height-h)/2;l=x+17;r=x+w/2+14;span=w/2-32;foot=y+h-33;
        tab(l+span-64,y+15,64,"Stamps","Collect book stamps and choose a title",false,
                ()->minecraft.gui.setScreen(new StampAlbum(this,path)));
        landscape=Math.clamp(span*48/224,26,68);
        picture=Jugcraft.id("textures/gui/encyclopedia/quest_"+path.group().toLowerCase(Locale.ROOT)+".png");
        section=FieldJournal.paths().stream().filter(p->p.group().equals(path.group())).toList();
        for(int i=0;i<GROUPS.size();i++) {
            String name=GROUPS.get(i);
            Path p=FieldJournal.paths().stream().filter(a->a.group().equals(name)).findFirst().orElseThrow();
            int a=span*i/GROUPS.size(),b=span*(i+1)/GROUPS.size();
            String label=span<165 && name.equals("Workshop")?"Work":name;
            tab(l+a,y+42+landscape,b-a-2,label,name+" quests",path.group().equals(name),()->pick(p,next(p)));
        }
        int top=y+64+landscape,room=foot-23-top;
        capacity=Math.max(1,room/(span<170?24:32));
        first=section.indexOf(path)/capacity*capacity;
        int row=Math.min(40,room/capacity);
        for(int i=first;i<Math.min(first+capacity,section.size());i++) {
            Path p=section.get(i);
            addRenderableWidget(new PathButton(l,top+(i-first)*row,row-2,p));
        }
        page=(1+first/capacity)+" / "+((section.size()+capacity-1)/capacity);
        tab(l,foot-21,26,"<","Previous paths (Page Up)",false,()->turn(-1)).active=first>0;
        tab(l+span-26,foot-21,26,">","More paths (Page Down)",false,()->turn(1)).active=first+capacity<section.size();
        int half=(span-3)/2;
        tab(l,foot,half,"Back","Return to the previous page",false,this::onClose);
        Goal pinned=FieldJournal.goal(notes.pin());
        tab(l+half+3,foot,span-half-3,"Pinned",pinned==null?"Pin a quest to return here":FieldIndex.name(pinned),false,()->{
            if(select(notes.pin()))pick(path,goal);
        }).active=pinned!=null;
        spacing=(span-20)/(path.goals().size()-1);
        for(int i=0;i<path.goals().size();i++) {
            var g=path.goals().get(i);
            var b=addRenderableWidget(new Stop(r+i*spacing,y+41,g));
            if(g==goal)current=b;
        }
        double scroll=body==null?0:body.scrollAmount();
        body=addRenderableWidget(new ComposerScroll(minecraft,r,y+70,span,foot-y-75,unused->{}));
        int at=text(1,FieldIndex.name(goal),INK);
        at=text(at,progress(goal)+(goal.id().equals(notes.pin())?"   /   Pinned":""),done(goal)?GREEN:BRASS);
        at=text(at,FieldIndex.hint(goal),INK);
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
        at=text(at+3,"About this path",BRASS);
        at=text(at,path.intro(),INK);
        text(at,"Follow these suggestions in any order. Your own advancements mark each finish automatically. Checking the book spends nothing.",MUTED);
        body.arrange(scroll);
        boolean pin=notes.pin().equals(goal.id());
        tab(r,foot,half,pin?"Unpin":"Pin quest","Show this objective while playing",pin,
                ()->FieldJournalClient.send("pin",pin?"":goal.id())).active=pin||notes.count(goal)>=0;
        tab(r+half+3,foot,span-half-3,"Next","Visit the next objective in this path",false,()->step(1));
    }

    private void step(int d){
        var list=path.goals();
        pick(path,list.get(Math.floorMod(list.indexOf(goal)+d,list.size())));
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(mx>=l && mx<l+span && my>=y+42+landscape && my<foot && dy!=0){turn(dy<0?1:-1);return true;}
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
        g.fill(0,0,width,height,0xac0d1018);
        BookArt.book(g,x,y,w,h);
        g.text(font,"Quests",l,y+20,INK,false);
        String count=complete(path)+" / "+path.goals().size();
        g.text(font,count,r+span-font.width(count),y+20,GREEN,false);
        g.text(font,BookArt.fit(font,path.title(),span-font.width(count)-7),r,y+20,INK,false);
        BookArt.rule(g,r,y+34,span);
        g.blit(RenderPipelines.GUI_TEXTURED,picture,l,y+38,0,0,span,landscape,224,48,224,48);
        g.text(font,page,l+(span-font.width(page))/2,foot-17,MUTED,false);
        g.fill(r+8,y+51,r+10+spacing*(path.goals().size()-1),y+53,0xffaa8a60);
    }
    private final class PathButton extends Button {
        final Path p;
        PathButton(int a,int b,int height,Path p){
            super(a,b,span,height,Component.literal(p.title()),unused->pick(p,next(p)),title->title.get().append(", "+complete(p)+" of "+p.goals().size()+" complete"));
            this.p=p;
            setTooltip(Tooltip.create(Component.literal(p.title()+" · "+complete(p)+" of "+p.goals().size()+" complete\n"+p.intro())));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int a=getX(),b=getY(),h=getHeight(),n=complete(p);
            g.fill(a,b,a+span,b+h,p==path?0xffead0a2:0x44c3a070);
            if(isHoveredOrFocused()||p==path)g.outline(a,b,span,h,isHoveredOrFocused()?INK:BRASS);
            BookArt.icon(g,p.goals().getFirst().icon(),a+3,b+(h-16)/2);
            String count=span<165?"":n+"/"+p.goals().size();
            g.text(font,count,a+span-4-font.width(count),b+4,n==p.goals().size()?GREEN:MUTED,false);
            g.text(font,BookArt.fit(font,p.title(),span-30-font.width(count)),a+23,b+4,INK,false);
            for(int i=0;i<p.goals().size();i++){
                int u=a+23+i*(span-28)/p.goals().size(),v=a+23+(i+1)*(span-28)/p.goals().size()-2;
                g.fill(u,b+h-6,v,b+h-3,done(p.goals().get(i))?GREEN:0x55896e48);
            }
        }
    }
    private final class Stop extends Button {
        final Goal g;
        Stop(int a,int b,Goal g){
            super(a,b,20,22,Component.literal(FieldIndex.name(g)+" · "+progress(g)),unused->pick(path,g),DEFAULT_NARRATION);
            this.g=g;
            setTooltip(Tooltip.create(getMessage().copy().append("\n"+FieldIndex.hint(g))));
        }
        @Override protected void extractContents(GuiGraphicsExtractor out,int mx,int my,float dt){
            int a=getX(),b=getY();
            out.fill(a,b,a+20,b+22,done(g)?0xffc0dfb6:g==goal?0xffffdb84:0xfff1dfb8);
            out.outline(a,b,20,22,isHoveredOrFocused()?INK:g==goal?BRASS:0xffb4996b);
            BookArt.icon(out,g.icon(),a+2,b+2);
            if(done(g))out.text(font,"✓",a+12,b+12,0xffafff94,true);
            if(g==goal)out.fill(a,b+23,a+20,b+25,BRASS);
        }
    }
}
