package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.PictureGuide.Glyph;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Items;
import static com.mojang.blaze3d.platform.InputConstants.*;

/** A working drawing. Reorient the model, peel off floors, and check the source of any material. */
public final class PictureLesson extends Screen {
    private static final int INK=0xfff1f4fe, SECOND=0xffb5c7dc, AQUA=0xff85e5e9, GOLD=0xffffd680;
    private final PictureGuide.Step step;
    private final List<Glyph> parts=new ArrayList<>();
    private final List<GuideAtlas.Node> neighbors=new ArrayList<>();
    private List<FormattedCharSequence> hint;
    private int x,y,w,h,begin,end,foot,pane,angle,level=-1,material=-1,frame,page;
    private boolean flat,paused,onlyFlow,split,cut;
    private int legendPage,legendSize;
    private final List<Cell> cells=new ArrayList<>();
    private final List<Floor> floor=new ArrayList<>();
    private Glyph hover;
    private String hoverNote="";
    private int pointerX,pointerY;
    private int textScroll;
    private int visibleLines;
    private int tray,perPage;
    private String nextNode;
    private final BoardPractice board;
    private boolean collection(){return step.capacities.isEmpty() && step.phase<0 && !step.samples.isEmpty();}

    PictureLesson(PictureGuide.Step step) {
        super(Component.literal(step.node().name));
        this.step=step;
        board=step.demo==null?null:new BoardPractice(step.demo);
        flat=step.crafting || step.fixed;
        cut=step.cutaway;
        paused=ConcordanceClientOptions.reducedMotion();
        neighbors.addAll(step.node().parents);
        neighbors.addAll(step.node().children);
    }

    private void listMaterials(){
        parts.clear();
        for(var s:step.seams) parts.add(s.ore());
        parts.addAll(step.samples);
        parts.addAll(step.batch);
        if(scene()) for(var g:step.keys.values()) parts.add(g);
        if(flow()) for(var row:step.rows) for(var g:row) if(!parts.contains(g)) parts.add(g);
        if(material>=parts.size())material=-1;
    }

    @Override public boolean isPauseScreen(){ return false; }
    @Override public boolean isInGameUi(){ return true; }
    @Override public void onClose(){ minecraft.gui.setScreen(step.atlas()); }
    @Override public Component getNarrationMessage(){
        var text=title.copy().append(". ").append(step.node().hint).append(". ").append(step.caption);
        for(var g:parts) text.append(". ").append(g.label()).append(", ").append(g.stack().getHoverName());
        if(board!=null)text.append(". ").append(board.narration());
        if(material>=0) text.append(". Selected ").append(parts.get(material).label());
        return text;
    }

    private final class Control extends Button {
        final Runnable run;
        final String label;
        final GuideAtlas.Node icon;
        Control(int l,int t,int width,String label,String detail,GuideAtlas.Node icon,Runnable run) {
            super(l,t,width,18,Component.literal(detail),b->((Control)b).run.run(),DEFAULT_NARRATION);
            this.run=run; this.label=label; this.icon=icon;
            setTooltip(Tooltip.create(Component.literal(detail)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int l=getX(), t=getY(), r=l+getWidth();
            boolean lit=isHovered() || isFocused();
            if(icon!=null) {
                AtlasArt.node(g,icon.icon,l+9,t+9,lit?10:9,icon.shape,lit?AtlasArt.FOCUS:AtlasArt.NORMAL,icon.done);
                return;
            }
            g.fill(l,t,r,t+18,lit?0xff436273:0xff303e51);
            g.fill(l,t+17,r,t+18,lit?AQUA:0xff60758b);
            if(lit) g.outline(l,t,r-l,18,0xff6ca7bc);
            center(g,label,(l+r)/2,t+5,r-l-3,lit?INK:0xffd2e1f3);
        }
    }
    private void control(int l,int t,int size,String label,String detail,Runnable event) {
        addRenderableWidget(new Control(l,t,size,label,detail,null,event));
    }
    private void changeView(){
        flat=!flat;
        if(flat && step.cutaway && level<0)level=0;
        rebuildWidgets();
    }
    private void toggleShell(){
        cut=!cut;
        flat=false;
        level=-1;
        rebuildWidgets();
    }
    private void turn(){angle=(angle+1)%4;cells.clear();floor.clear();hover=null;}
    private void layer(int delta) {
        int count=step.layers.size();
        if(count>1) level=Math.floorMod(level+1+delta,count+1)-1;
        rebuildWidgets();
    }
    private void pause(){paused=!paused;rebuildWidgets();}
    private boolean scene(){return !step.layers.isEmpty() && !(split && onlyFlow);}
    private boolean flow(){return !step.rows.isEmpty() && (!split || onlyFlow);}
    @Override protected void init(){
        cells.clear();floor.clear();
        w=Math.min(width-14,438);
        x=(width-w)/2;
        hint=font.split(Component.literal(step.node().hint),w-30);
        visibleLines=Math.min(hint.size(),height<220?2:3);
        int note=visibleLines*10+11;
        int available=height-14-34-29-note;
        split=!step.layers.isEmpty() && !step.rows.isEmpty() && (available<164 || step.rows.size()>1);
        listMaterials();
        int ideal=scene()? (flow()?222:178) : step.rows.size()*74+26;
        if(!step.seams.isEmpty() || !step.samples.isEmpty() || !step.batch.isEmpty() || board!=null) ideal=192;
        h=34+29+note+Math.min(available,Math.max(ideal,122));
        y=(height-h)/2;
        begin=y+34;
        foot=y+h-29;
        end=foot-note;
        pane=flow() && scene()?end-51:end;
        legendSize=Math.max(1,(pane-begin-6)/14);
        if(scene() && step.keys.size()>legendSize){
            legendSize=Math.max(1,legendSize-1);
            int pages=Math.ceilDiv(step.keys.size(),legendSize);
            legendPage=Math.clamp(legendPage,0,pages-1);
            int wide=Math.min(132,w/3);
            control(x+w-7-wide,pane-20,wide,"Parts "+(legendPage+1)+"/"+pages+" >","Next materials",()->{
                legendPage=(legendPage+1)%pages;
                material=-1;
                rebuildWidgets();
            });
        } else legendPage=0;
        int r=x+w-7;
        if(board!=null){
            board.resize(x+4,begin,w-8,end-begin);
            control(r-45,y+8,45,"Reset","Set up the example again  ·  R",board::reset);
            control(r-86,y+8,38,"Undo","Undo the last move  ·  U",board::undo);
        }
        if(collection()){
            perPage=Math.max(1,(w-18)/36)*Math.max(1,(end-begin-21)/34);
            tray=Math.clamp(tray,0,(step.samples.size()-1)/perPage);
            if(perPage<step.samples.size()){
                int pages=Math.ceilDiv(step.samples.size(),perPage);
                control(r-44,y+8,44,(tray+1)+"/"+pages+" >","Next tray",()->{
                    material=-1;tray=(tray+1)%pages;rebuildWidgets();
                });
            }
        }
        if(scene() && !step.crafting && !step.fixed) {
            control(r-32,y+8,32,flat?"3D":"Top","Change view  ·  T",this::changeView);
            r-=35;
            control(r-32,y+8,32,"Turn","Rotate a quarter turn  ·  R",this::turn);
            r-=35;
            if(step.layers.size()>1) {
                control(r-31,y+8,31,level<0?"All":(level+1)+"/"+step.layers.size(),"Cycle layers from bottom to top  ·  L",()->layer(1));
                r-=34;
            }
            if(step.cutaway) {
                control(r-35,y+8,35,cut?"Shell":"Cut","Open or close the shell  ·  C",this::toggleShell);
                r-=38;
            }
        } else if(flow() || !step.batch.isEmpty()) {
            control(r-39,y+8,39,paused?"Play":"Pause","Toggle motion  ·  P",this::pause);
            r-=42;
        }
        if(split) {
            control(r-39,y+8,39,onlyFlow?"Plan":"Steps","Switch between steps and layout",()->{
                onlyFlow=!onlyFlow;
                material=-1;
                rebuildWidgets();
            });
        }
        control(x+8,foot+5,39,"Map","Back to "+step.chapter().title,this::onClose);
        int limit=x+w-8;
        if(!step.destination.isEmpty()) {
            control(limit-52,foot+5,52,"Explore","Open the related tree",()->{
                if(step.atlas().open(step.destination,step.target)) minecraft.gui.setScreen(step.atlas());
            });
            limit-=56;
        }
        int capacity=Math.max(1,(limit-x-56)/22);
        if(neighbors.size()>capacity) {
            capacity--;
            int pages=Math.ceilDiv(neighbors.size(),capacity);
            page=Math.min(page,pages-1);
            control(limit-18,foot+5,18,">","More connections",()->{page=(page+1)%pages;rebuildWidgets();});
            limit-=22;
        } else page=0;
        int start=capacity*page;
        int count=Math.min(capacity,neighbors.size()-start);
        int at=(x+53+limit-count*22)/2;
        for(int i=0;i<count;i++){
            var n=neighbors.get(start+i);
            boolean previous=step.node().parents.contains(n);
            addRenderableWidget(new Control(at+22*i,foot+5,18,"",(previous?"From  ·  ":"Next  ·  ")+n.name,n,
                    ()->step.atlas().activate(n.id)));
        }
        textScroll=Math.clamp(textScroll,0,hint.size()-visibleLines);
        hover=null;
    }
    private void lookup(Glyph glyph) {
        minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(glyph.stack().getItem())));
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
        if(super.mouseClicked(event,twice)) return true;
        if(event.button()==0 && !step.batch.isEmpty() && event.y()>=end-22 && event.y()<end && event.x()>x+10 && event.x()<x+w-10){
            paused=true;
            frame=Math.clamp((int)((event.x()-x-12)*200/(w-24)),0,200);
            rebuildWidgets();
            return true;
        }
        if(board!=null && event.button()==0 && board.click((int)event.x(),(int)event.y())) return true;
        if(event.button()==0 && nextNode!=null && material<0 && pointerX==(int)event.x() && pointerY==(int)event.y()) {
            step.atlas().activate(nextNode);
            return true;
        }
        if(event.button()==0 && hover!=null && material<0 && pointerX==(int)event.x() && pointerY==(int)event.y()) { lookup(hover); return true; }
        if(event.button()==1 && scene() && !step.crafting && !step.fixed) { turn(); return true; }
        return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(collection() && perPage<step.samples.size() && my>=begin && my<end) {
            tray=Math.floorMod(tray+(dy>0?-1:1),Math.ceilDiv(step.samples.size(),perPage));
            material=-1;
            rebuildWidgets();
        } else if(scene() && my<pane && step.layers.size()>1) layer(dy>0?1:-1);
        else textScroll=Math.clamp(textScroll+(dy>0?-1:1),0,hint.size()-visibleLines);
        return true;
    }
    @Override public void mouseMoved(double mx,double my){material=-1;}
    @Override public boolean keyPressed(KeyEvent event) {
        int k=event.key();
        if(k==KEY_BACKSPACE) onClose();
        else if(board!=null && board.press(k)) scheduleNarration();
        else if(k==KEY_R && scene() && !step.crafting && !step.fixed) turn();
        else if(k==KEY_T && scene() && !step.crafting && !step.fixed) changeView();
        else if(k==KEY_C && scene() && step.cutaway) toggleShell();
        else if(k==KEY_L && scene()) layer(1);
        else if(k==KEY_P && (flow() || !step.batch.isEmpty())) pause();
        else if(!step.batch.isEmpty() && (k==KEY_UP || k==KEY_DOWN)){
            paused=true;
            frame=Math.clamp(Math.min(200,frame%240)+(k==KEY_UP?20:-20),0,200);
            rebuildWidgets();
        }
        else if(k==KEY_PAGEDOWN || k==KEY_PAGEUP)
            textScroll=Math.clamp(textScroll+(k==KEY_PAGEUP?-1:1),0,hint.size()-visibleLines);
        else if((k==KEY_LEFT || k==KEY_RIGHT) && !parts.isEmpty()) {
            material=material<0?0:Math.floorMod(material+(k==KEY_LEFT?-1:1),parts.size());
            if(scene() && material<step.keys.size() && step.keys.size()>legendSize && material/legendSize!=legendPage){
                legendPage=material/legendSize;rebuildWidgets();
            }
            if(collection() && material/perPage!=tray){tray=material/perPage;rebuildWidgets();}
            setFocused(null);
            scheduleNarration();
        } else if(k==KEY_RETURN && material>=0) lookup(parts.get(material));
        else {
            if(k==KEY_TAB) material=-1;
            return super.keyPressed(event);
        }
        return true;
    }
    @Override public void tick(){if(!paused) frame++;}

    private void label(GuiGraphicsExtractor g,String s,int l,int t,int size,int color,boolean center) {
        float scale=Math.clamp((float)size/Math.max(1,font.width(s)),.73f,1);
        String fitted=BookArt.fit(font,s,(int)(size/scale));
        g.pose().pushMatrix();
        g.pose().translate(l-(center?font.width(fitted)*scale/2:0),t+(1-scale)*4).scale(scale);
        g.text(font,fitted,0,0,color,true);
        g.pose().popMatrix();
    }
    private void center(GuiGraphicsExtractor g,String s,int l,int t,int size,int color) {
        label(g,s,l,t,size,color,true);
    }
    private int stock(Glyph g) {
        return minecraft.player==null ? 0 : minecraft.player.getInventory().countItem(g.stack().getItem());
    }
    private boolean choose(Glyph glyph,boolean inside) {
        if(inside && material<0) hover=glyph;
        return inside || (material>=0 && parts.get(material)==glyph);
    }
    private void infuser(GuiGraphicsExtractor g,int mx,int my) {
        int job=Math.min(frame%240,200);
        int mid=x+w/2, span=w*31/100;
        int h=(end-begin-23)/2;
        int r=Math.clamp((h-14)/2,12,23);
        int a=begin+h/2-5,b=begin+h+h/2-5;
        var inputs=step.batch;
        // Feed and work enter separately. The generator supplies the third branch.
        int arrow=frame%16;
        AtlasArt.link(g,mid-span,a,mid,b,AtlasArt.NORMAL,1,arrow);
        AtlasArt.link(g,mid-span,b,mid,b,AtlasArt.NORMAL,1,arrow);
        AtlasArt.link(g,mid,a,mid+span,a,AtlasArt.NORMAL,1,arrow);
        AtlasArt.link(g,mid+span,a,mid,b,AtlasArt.FOCUS,1,arrow);
        AtlasArt.link(g,mid,b,mid+span,b,job==200?AtlasArt.DONE:AtlasArt.FOCUS,1,arrow);
        for(int i=0;i<6;i++){
            var item=inputs.get(i);
            int cx=mid+span*(i<2?-1:i==2 || i==4?0:1);
            int cy=i==0 || i==2 || i==3?a:b;
            boolean hit=choose(item,Math.abs(cx-mx)<=r+4 && my>=cy-r && my<=cy+r+11);
            int status=hit || i==4?AtlasArt.FOCUS:i==5 && job==200?AtlasArt.DONE:AtlasArt.NORMAL;
            AtlasArt.node(g,item.stack(),cx,cy,r,i>=3?2:0,status,i==5 && job==200);
            String text=switch(i){
                case 0->"Feed  ·  "+item.label();
                case 1->"Input  ·  "+item.label();
                case 3->"16,000 JE";
                default->item.label();
            };
            int wide=Math.min(span-3,font.width(text)+5);
            g.fill(cx-wide/2-1,cy+r,cx+wide/2+1,cy+r+12,0xf41b2a3d);
            center(g,text,cx,cy+r+2,span-6,hit?AQUA:i==5 || i==3?GOLD:INK);
        }
        int track=end-9;
        center(g,"Example  ·  "+(job/20)+" / 10 s  ·  "+(job*50)+" / 10000 JE",mid,track-11,w-22,SECOND);
        g.fill(x+12,track,x+w-12,track+5,0xff112136);
        g.fill(x+12,track,x+12+(w-24)*job/200,track+5,job==200?0xff91e480:AQUA);
    }

    private void flows(GuiGraphicsExtractor g,int mx,int my) {
        int top=scene()?pane:begin;
        int height=end-top;
        int count=step.rows.size();
        if(scene()) g.fill(x+6,top,x+w-6,top+1,0xff3c536b);
        for(int i=0;i<count;i++){
            List<Glyph> row=step.rows.get(i);
            int pitch=Math.min(100,(w-14)/row.size());
            int rh=height/count;
            int r=Math.clamp(Math.min((rh-15)/2,pitch/3),7,23);
            int cy=top+(2*i+1)*height/(2*count)-6;
            int first=x+w/2-pitch*(row.size()-1)/2;
            if(i>0)g.fill(x+10,top+i*height/count,x+w-10,top+i*height/count+1,0x72577492);
            int now=paused?-1:(frame/18)%row.size();
            for(int j=1;j<row.size();j++) {
                int cx=first+j*pitch;
                AtlasArt.link(g,cx-pitch+r-1,cy,cx-r+1,cy,j==now?AtlasArt.FOCUS:AtlasArt.NORMAL,1,frame%16);
                int arrow=cx-pitch/2;
                int color=j==now?INK:AQUA;
                for(int k=0;k<5;k++) g.fill(arrow+k-2,cy+k-5,arrow+k,cy+5-k,color);
            }
            for(int j=0;j<row.size();j++) {
                int cx=first+j*pitch;
                var part=row.get(j);
                boolean lit=choose(part,Math.abs(mx-cx)<=r+1 && my>=cy-r && my<=cy+r+11);
                boolean last=j==row.size()-1;
                int style=lit || j==now?AtlasArt.FOCUS:AtlasArt.NORMAL;
                AtlasArt.node(g,part.stack(),cx,cy,r,last?2:0,style,step.showStock && stock(part)>0);
                center(g,part.label(),cx,cy+r+2,pitch-2,lit?AQUA:last?GOLD:INK);
            }
        }
    }

    // Only the Y marker is live. These are worldgen ranges, never a report of nearby blocks.
    private void survey(GuiGraphicsExtractor g,int mx,int my) {
        int a=x+Math.min(144,w/3), b=x+w-65;
        int top=begin+23, bottom=end-14;
        int cap=96;
        for(var s:step.seams) cap=Math.max(cap,s.band().high());
        cap=Math.ceilDiv(cap,32)*32;
        double scale=(double)(b-a)/(cap+64);
        boolean local=minecraft.player!=null && minecraft.level!=null &&
                minecraft.level.dimension()==net.minecraft.world.level.Level.OVERWORLD;
        int py=local?minecraft.player.getBlockY():0;
        int line=a+(int)Math.round((py+64)*scale);
        center(g,local?"You  ·  Y "+py:"Overworld",x+(a-x)/2,begin+7,a-x-7,AQUA);
        center(g,"Y range",b+31,begin+7,54,SECOND);
        g.fill(a,top,b,bottom,0x994f5465);
        int zero=a+(int)(64*scale);
        g.fill(a,top,zero,bottom,0xff182134);
        int sea=a+(int)(127*scale);
        g.fill(sea,top,b,bottom,0x885ea1bd);
        int unit=scale*32>=22?32:scale*64>=22?64:128;
        for(int y=-64;y<=cap;y+=unit) {
            int px=a+(int)Math.round((y+64)*scale);
            g.fill(px,top-3,px+1,bottom,0x70afc4e4);
            center(g,Integer.toString(y),px,begin+7,22,SECOND);
        }
        int i=0;
        for(var seam:step.seams) {
            int h=(bottom-top)/step.seams.size();
            int cy=top+(2*i+1)*(bottom-top)/(step.seams.size()*2);
            var ore=seam.ore();
            int l=a+(int)Math.round((seam.band().low()+64)*scale);
            int r=a+(int)Math.round((seam.band().high()+64)*scale);
            boolean hit=choose(ore,my>=cy-h/2 && my<cy+h/2 && mx>=x+4 && mx<x+w-4);
            boolean current=step.id.equals(seam.node());
            if(hit && !current && mx>x+24 && material<0) nextNode=seam.node();
            if(hit || current) g.fill(x+3,cy-h/2,x+w-3,cy+h/2,hit?0x574c9fa7:0x484582a5);
            int color=current?GOLD:hit?INK:0xff8bc8d2;
            AtlasArt.item(g,ore.stack(),x+13,cy,Math.min(h-1,19));
            label(g,ore.label(),x+25,cy-4,a-x-30,color,false);
            int bar=Math.min(6,h/4);
            g.fill(l,cy-bar,r+1,cy+bar,0xff152331);
            g.fill(l+1,cy-bar+1,r,cy+bar-1,color);
            g.fill(l+1,cy+1,r,cy+bar-1,0x38202e44);
            center(g,seam.band().low()+" to "+seam.band().high(),b+31,cy-4,56,color);
            i++;
        }
        if(local && line>=a && line<=b) {
            g.fill(line-1,top,line+2,bottom,0xa5072133);
            g.fill(line,top-2,line+1,bottom+2,AQUA);
            for(int k=0;k<4;k++)g.fill(line-3+k,top-3+k,line+4-k,top-2+k,AQUA);
        }
        center(g,"Select a seam to compare  ·  Ore icons open sources",x+w/2,bottom+3,w-10,SECOND);
    }

    private void capacity(GuiGraphicsExtractor g,int mx,int my) {
        int a=x+Math.min(148,w*2/5),b=x+w-62;
        int size=step.samples.size(), max=Collections.max(step.capacities);
        int h=(end-begin-19)/size;
        int first=begin+15+(end-begin-15-h*size)/2;
        center(g,step.caption,x+w/2,begin+5,w-10,GOLD);
        for(int i=0;i<size;i++){
            var item=step.samples.get(i);
            int y=first+i*h,cy=y+h/2;
            int slots=step.capacities.get(i);
            boolean selected=choose(item,mx>=x+4 && mx<x+w-4 && my>=y && my<y+h);
            if(selected) g.fill(x+3,y,x+w-3,y+h,0x5c427a95);
            AtlasArt.item(g,item.stack(),x+14,cy,Math.min(20,h-1));
            label(g,item.label(),x+28,cy-4,a-x-31,INK,false);
            int left=a, right=a+(b-a)*slots/max, bar=Math.min(5,h/3);
            g.fill(left,cy-bar,b,cy+bar,0xff152437);
            g.fill(left,cy-bar+1,right,cy+bar,selected?GOLD:0xff7ac8d5);
            g.fill(left,cy,right,cy+bar,0x49042346);
            int pitch=max>200?54:9;
            for(int n=pitch;n<slots;n+=pitch) {
                int cut=left+(b-a)*n/max;
                g.fill(cut,cy-bar,cut+1,cy+bar,0xff152437);
            }
            center(g,slots+" slots",b+30,cy-4,55,selected?GOLD:AQUA);
        }
    }

    private void collection(GuiGraphicsExtractor g,int mx,int my) {
        center(g,step.caption,x+w/2,begin+6,w-14,GOLD);
        int available=end-begin-22;
        int first=tray*perPage;
        int count=Math.min(perPage,step.samples.size()-first);
        int cols=Math.min((w-18)/36,Math.min(count,Math.max(4,(int)Math.ceil(Math.sqrt(2.2*count)))));
        int rows=Math.ceilDiv(count,cols);
        if(rows*34>available) {cols=(w-18)/36;rows=Math.ceilDiv(count,cols);}
        int pitch=Math.min((w-16)/cols,100);
        int tall=Math.min(available/rows,76);
        boolean labels=tall>=45 && pitch>=57;
        int r=Math.max(8,Math.min(25,Math.min((tall-(labels?13:3))/2,pitch/2-3)));
        for(int i=0;i<count;i++) {
            int col=i%cols,row=i/cols;
            int n=Math.min(cols,count-row*cols);
            int cx=x+w/2+(2*col-n+1)*pitch/2;
            int cy=begin+18+available/2+(2*row-rows+1)*tall/2-(labels?6:0);
            var item=step.samples.get(first+i);
            boolean hit=choose(item,Math.abs(mx-cx)<pitch/2 && Math.abs(my-cy-(labels?6:0))<tall/2);
            AtlasArt.node(g,item.stack(),cx,cy,r,1,hit?AtlasArt.FOCUS:AtlasArt.NORMAL,step.showStock && stock(item)>0);
            if(labels) center(g,item.label(),cx,cy+r+2,pitch-2,hit?AQUA:INK);
        }
    }

    private void calendar(GuiGraphicsExtractor g,int mx,int my) {
        int cx=x+w/3,cy=(begin+end)/2;
        int radius=Math.min((end-begin-28)/2,w/4);
        int r=Math.min(14,radius/4);
        int today=minecraft.level==null?-1:io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar
                .moonPhase(minecraft.level.getOverworldClockTime());
        int right=x+w*4/5,room=w*2/5-14;
        int orbit=(int)(radius*1.37);
        for(int i=0;i<8;i++) {
            double a=Math.PI*(i-2)/4,b=a+Math.PI/4;
            int px=cx+(int)(orbit*Math.cos(a)),py=cy+(int)(radius*Math.sin(a));
            AtlasArt.link(g,px,py,cx+(int)(orbit*Math.cos(b)),cy+(int)(radius*Math.sin(b)),
                    i==today?AtlasArt.FOCUS:AtlasArt.FAINT,.6f,0);
        }
        for(int i=0;i<8;i++) {
            double angle=Math.PI*(i-2)/4;
            int px=cx+(int)(orbit*Math.cos(angle)),py=cy+(int)(radius*Math.sin(angle));
            var item=step.samples.get(i);
            boolean hit=choose(item,Math.abs(mx-px)<=r && Math.abs(my-py)<=r);
            if(hit && material<0 && i!=step.phase) nextNode="phase_"+i;
            AtlasArt.node(g,item.stack(),px,py,r,i==today?2:0,
                    hit || i==step.phase?AtlasArt.FOCUS:AtlasArt.NORMAL,false);
            if(i==today)g.outline(px-r-1,py-r-1,r*2+2,r*2+2,GOLD);
        }
        AtlasArt.moon(g,cx,cy,Math.min(30,radius/2),step.phase);
        var sample=step.samples.get(step.phase);
        center(g,"Tonight",right,cy-50,room,GOLD);
        if(today>=0)center(g,step.samples.get(today).label(),right,cy-38,room,INK);
        g.fill(right-room/2,cy-23,right+room/2,cy-22,0xff46627c);
        boolean hit=choose(sample,Math.abs(mx-right)<20 && Math.abs(my-cy-1)<21);
        AtlasArt.node(g,sample.stack(),right,cy+1,18,2,hit?AtlasArt.FOCUS:AtlasArt.NORMAL,false);
        center(g,sample.label(),right,cy+24,room,AQUA);
        int days=Math.floorMod(step.phase-today,8);
        center(g,days==0?"Tonight":days==1?"Tomorrow":"In "+days+" nights",right,cy+37,room,SECOND);
    }

    private record Cell(int x,int y,int z,Glyph glyph) {}
    private record Floor(int x,int y,int color) {}
    private void scene(GuiGraphicsExtractor g,int mx,int my) {
        int right=x+w-7;
        int legend=right-Math.min(138,w/3);
        int wide=legend-x-14, tall=pane-begin-21;
        int cx=x+7+wide/2, cy=begin+16+tall/2;
        int cols=(angle&1)==0?step.columns():step.depth();
        int rows=(angle&1)==0?step.depth():step.columns();
        int layers=level>=0?1:step.layers.size();
        int half=flat?Math.min(23,Math.min(wide/(2*cols),tall/(2*rows))):
                Math.min(35,Math.min(wide/(rows+cols+1),(int)(tall/(.5*(cols+rows)+1.15*layers+.45))));
        half=Math.max(4,half);
        int rise=(int)(half*1.16);
        int dx=half*2;
        center(g,step.cutaway && cut && level<0?"Cutaway  ·  "+step.caption:step.caption,cx,begin+5,wide,GOLD);
        g.fill(legend-3,begin+6,legend-2,pane-6,0xff47627c);
        // Cache the projected geometry until a view, layer, orientation or size changes.
        if(floor.isEmpty()) for(int k=0;k<layers;k++) {
            int z=level<0?k:level;
            var grid=step.layers.get(z);
            for(int sum=0;sum<rows+cols-1;sum++) for(int a=Math.max(0,sum-rows+1);a<=Math.min(sum,cols-1);a++) {
                int b=sum-a;
                int ix=switch(angle){case 1->b;case 2->step.columns()-1-a;case 3->step.columns()-1-b;default->a;};
                int iz=switch(angle){case 1->step.depth()-1-a;case 2->step.depth()-1-b;case 3->a;default->b;};
                char tile=grid[iz].charAt(ix);
                Glyph part=step.keys.get(tile);
                int px=flat?cx+(2*a-cols+1)*half:cx+(2*(a-b)-cols+rows)*half/2;
                int py=flat?cy+(2*b-rows+1)*half:cy+(2*sum-rows-cols+2)*half/4+layers*rise/2-k*rise;
                if(k==0) floor.add(new Floor(px,py,sum&1));
                if(part==null)continue;
                if(k>0 && cut && level<0 && !flat && (k==layers-1 || a==cols-1 || b==rows-1))continue;
                cells.add(new Cell(px,py,z,part));
            }
        }
        for(var tile:floor) {
            int px=tile.x,py=tile.y;
            if(flat){
                g.fill(px-half,py-half,px+half,py+half,0xff111d2a);
                g.fill(px-half+1,py-half+1,px+half-1,py+half-1,step.crafting?0xff556073:0xff344a65);
            }else AtlasArt.tile(g,px,py,half,tile.color);
        }
        Cell selected=null;
        if(material<0)for(var cell:cells) {
            int mid=flat?cell.y:cell.y-half/2;
            if(Math.abs(mx-cell.x)<half && Math.abs(my-mid)<half)selected=cell;
        }
        int skip=legendSize*legendPage;
        int slots=Math.min(legendSize,step.keys.size()-skip);
        int room=pane-begin-(step.keys.size()>legendSize?19:0);
        boolean inventory=step.crafting && minecraft.player!=null;
        int info=inventory?12:0;
        int stride=Math.min(26,(room-6-info)/Math.max(1,slots));
        int ty=begin+info+(room-info-slots*stride)/2;
        if(inventory)center(g,"In bag / needed",(legend+right)/2,begin+4,right-legend,SECOND);
        int at=0;
        if(selected!=null) {
            hover=selected.glyph;
            if(step.layers.size()>1) hoverNote="Layer "+(selected.z+1);
        }
        for(var entry:step.keys.entrySet()) {
            if(skip-->0)continue;
            if(at>=slots)break;
            int line=ty+at++*stride;
            int middle=line+stride/2;
            var p=entry.getValue();
            boolean lit=choose(p,mx>=legend && mx<right && my>=line && my<line+stride) || p==hover;
            int amount=step.amount(entry.getKey());
            if(lit)g.fill(legend,line,right,line+stride,0xaa466879);
            int icon=Math.min(stride-1,19);
            AtlasArt.item(g,p.stack(),legend+11,middle,icon);
            String s=amount>1?amount+" × "+p.label():p.label();
            if(inventory){
                int have=stock(p);
                int area=Math.min(36,(right-legend)/3);
                label(g,p.label(),legend+22,middle-4,right-legend-23-area,lit?AQUA:INK,false);
                center(g,(have>99?"99+":have)+"/"+amount,right-area/2,middle-4,area,have>=amount?0xffb2ed86:GOLD);
                if(lit)hoverNote="Counts the pictured item";
            } else label(g,s,legend+22,middle-4,right-legend-23,lit?AQUA:INK,false);
        }
        Glyph match=material<0?hover:parts.get(material);
        for(Cell cell:cells){
            var p=cell.glyph;
            int px=cell.x, py=cell.y;
            boolean water=p.stack().is(Items.WATER_BUCKET);
            boolean lava=p.stack().is(Items.LAVA_BUCKET);
            boolean lit=match==p;
            if(flat) {
                if(lit) g.outline(px-half,py-half,dx,dx,AQUA);
                AtlasArt.item(g,p.stack(),px,py,dx-2);
            } else {
                if(lit) AtlasArt.tile(g,px,py,half,2);
                if(water||lava) AtlasArt.fluid(g,px,py,half,lava);
                else AtlasArt.item(g,p.stack(),px,py-half/2,dx+2);
                if(lit) g.fill(px-2,py-half-half/2-2,px+2,py-half-half/2+1,AQUA);
            }
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        FieldTrees.panel(step.atlas(),g,width,height,x,y,w,h,34,29);
        int controls=scene()?(step.crafting || step.fixed?0:step.layers.size()>1?104:70):42;
        if(board!=null)controls=86;
        if(scene() && step.cutaway)controls+=38;
        int titleWidth=w-controls-47-(split?42:0);
        AtlasArt.node(g,step.symbol.stack(),x+18,y+17,13,2,AtlasArt.FOCUS,false);
        label(g,step.chapter().title,x+36,y+6,titleWidth,SECOND,false);
        label(g,step.node().name,x+36,y+18,titleWidth,INK,false);
        g.enableScissor(x+1,begin,x+w-1,end);
        g.fillGradient(x+1,begin,x+w-1,end,0xff283b53,0xff1b283c);
        AtlasArt.paper(g,x+1,begin,w-2,end-begin);
        nextNode=null;
        pointerX=mx; pointerY=my;
        hover=material<0 && Math.abs(mx-x-18)<=13 && Math.abs(my-y-17)<=13?step.symbol:null; hoverNote="";
        if(scene()) scene(g,mx,my);
        if(flow()) flows(g,mx,my);
        if(!step.seams.isEmpty()) survey(g,mx,my);
        if(!step.capacities.isEmpty()) capacity(g,mx,my);
        if(!step.batch.isEmpty()) infuser(g,mx,my);
        if(board!=null)board.draw(g,font,mx,my);
        if(collection()) collection(g,mx,my);
        if(step.phase>=0) calendar(g,mx,my);
        g.disableScissor();
        g.fill(x+1,end,x+w-1,end+1,0xff47627c);
        for(int i=0;i<visibleLines;i++) {
            var line=hint.get(i+textScroll);
            g.text(font,line,x+(w-font.width(line))/2,end+6+i*10,INK,false);
        }
        if(hint.size()>visibleLines) {
            int size=Math.max(2,(foot-end)*visibleLines/hint.size());
            int at=end+textScroll*(foot-end-size)/(hint.size()-visibleLines);
            g.fill(x+w-4,at,x+w-2,at+size,AQUA);
        }
        if(material>=0) hover=parts.get(material);
        if(hover!=null) {
            var lines=new ArrayList<Component>();
            lines.add(hover.stack().getHoverName());
            if(!hoverNote.isEmpty()) lines.add(Component.literal(hoverNote).withColor(GOLD));
            if(!hover.label().equals(hover.stack().getHoverName().getString())) lines.add(Component.literal(hover.label()).withColor(AQUA));
            lines.add(Component.literal((nextNode==null?"Find sources":"Open lesson")+"  ·  Carrying "+stock(hover)).withColor(SECOND));
            g.setComponentTooltipForNextFrame(font,lines,material<0?mx:x+10,material<0?my:foot-6);
        }
    }
}
