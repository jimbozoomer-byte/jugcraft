package io.github.jimbozoomer.jugcraft.client;

import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import static com.mojang.blaze3d.platform.InputConstants.*;

/** Shared client-side view. A link suggests a route and never grants progress or locks a page. */
public final class GuideAtlas extends Screen {
    private static final List<String> ORDER = List.of("Getting started","Technology","Magic","Quests","Field projects",
            "Survival","Mining","Farming","Companions","Building","Transport","Spaceflight","Exploration","Adventures","Seasons","Town life","Reference");
    private static final int WHITE = 0xfff8f8fa, CYAN = 0xff80e5ec, GREEN = 0xffaff478, GREY = 0xffbec7d4;
    private static final int RAIL = 18, ROW = 14, HEAD = 20;
    private final @Nullable Screen parent;
    private final Map<String,Tree> trees = new LinkedHashMap<>();
    private final Map<String,View> views = new HashMap<>();
    private final Set<String> expanded = new HashSet<>();
    private final List<Row> rows = new ArrayList<>();
    private final Deque<String> trail = new ArrayDeque<>();
    private String current;
    private Object journal;
    private final Set<String> fixed=new HashSet<>();
    private boolean directoryRail;
    private boolean built, collapsed, searching, moving, keyboard, help, inList;
    private int scroll, cursor, age, revision;
    private String query = "";
    private ItemStack held=ItemStack.EMPTY;
    private Row sourceRow;
    private double startX,startY;
    private Node pressed;
    private final Set<Node> path = new HashSet<>();

    private static final class View {
        float x,y,scale;
        String pin="", focused="";
    }
    private record Row(String label, String section, Tree tree, Node target) {}
    static final class Node {
        final String id, name, hint;
        final ItemStack icon;
        final BooleanSupplier complete;
        final Runnable action;
        final List<String> links;
        final List<Node> parents = new ArrayList<>(), children = new ArrayList<>();
        int x,y,shape;
        boolean done, placed;
        Node(String id, ItemStack icon, String name, String hint, BooleanSupplier complete, Runnable action, String... parents) {
            this.id=id;
            this.icon=icon.isEmpty() ? new ItemStack(Items.BOOK) : icon;
            this.name=name;
            this.hint=hint;
            this.complete=complete;
            this.action=action;
            this.links=List.of(parents);
        }
        int radius() { return switch(shape) { case 2 -> 21; case 1 -> 17; default -> 14; }; }
        void position(int x,int y) { this.x=x; this.y=y; placed=true; }
    }

    public static final class Tree {
        final String id,group,title;
        final ItemStack icon;
        final Map<String,Node> nodes = new LinkedHashMap<>();
        boolean arranged;
        int minX,minY,maxX,maxY;
        private Tree(String id,String group,String title,ItemStack icon) {
            this.id=id; this.group=group; this.title=title;
            this.icon=icon.isEmpty() ? new ItemStack(Items.BOOK) : icon;
        }
        public Tree node(String id,ItemStack icon,String title,String hint,BooleanSupplier complete,Runnable action,String... parents) {
            nodes.putIfAbsent(id,new Node(id,icon,title,hint,complete,action,parents));
            return this;
        }
        public Tree place(String id,int x,int y) {
            var n=nodes.get(id);
            if(n!=null) n.position(x,y);
            return this;
        }
        void layout() {
            if(arranged) return;
            arranged=true;
            for(Node n:nodes.values()) for(String key:n.links) {
                Node p=nodes.get(key);
                if(p!=null && p!=n && !n.parents.contains(p)) {
                    n.parents.add(p);
                    p.children.add(n);
                }
            }
            if(nodes.values().stream().anyMatch(n -> !n.placed)) AtlasLayout.arrange(new ArrayList<>(nodes.values()));
            minX=minY=Integer.MAX_VALUE;
            maxX=maxY=Integer.MIN_VALUE;
            for(Node n:nodes.values()) {
                n.shape=n.parents.isEmpty() || n.children.size()>=4 ? 2 :
                        n.parents.size()>1 || n.children.size()>1 ? 1 : 0;
                minX=Math.min(minX,n.x-n.radius()); maxX=Math.max(maxX,n.x+n.radius());
                minY=Math.min(minY,n.y-n.radius()); maxY=Math.max(maxY,n.y+n.radius());
            }
        }
    }

    public GuideAtlas(@Nullable Screen parent,String treeId) {
        super(Component.literal("Jugcraft"));
        this.parent=parent;
        current=treeId;
    }

    public static void show(@Nullable Screen parent,String treeId) { show(parent,treeId,""); }
    public static void show(@Nullable Screen parent,String treeId,String nodeId) {
        EncyclopediaClient.prepareAtlas();
        var map = parent instanceof GuideAtlas atlas ? atlas : new GuideAtlas(parent,treeId);
        Minecraft.getInstance().gui.setScreen(map);
        if(map==parent || !nodeId.isEmpty()) map.open(treeId,nodeId);
    }

    public Tree tree(String id,String group,String title,ItemStack icon) {
        return trees.computeIfAbsent(id, k -> new Tree(k,group,title,icon));
    }

    @Override protected void init() {
        AtlasArt.prepare();
        moving=false;
        pressed=null;
        if(!built) {
            built=true;
            reloadTrees();
            FieldTrees.request();
        } else if(revision!=EncyclopediaClient.navigator().applied() || journal!=JournalClient.sections()) reloadTrees();
        else {
            rows();
            reveal();
            refresh();
        }
    }

    /** Server guide/journal replies can arrive after the screen opens. Keep the viewport and selection by ID. */
    public void reloadTrees() {
        if(!built) return;
        revision=EncyclopediaClient.navigator().applied();
        int oldSize=tree()==null ? 0 : nodeCount();
        journal=JournalClient.sections();
        if(fixed.isEmpty()) {
            AtlasChapters.add(this);
            SupplementTrees.add(this);
            EngineeringTrees.add(this);
            fixed.addAll(trees.keySet());
        } else trees.keySet().retainAll(fixed);
        EncyclopediaTrees.add(this);
        FieldTrees.add(this);
        trees.values().removeIf(t -> t.nodes.isEmpty());
        if(!trees.containsKey(current)) current="start";
        if(expanded.isEmpty() && views.isEmpty()) {
            expanded.add("Getting started");
            expanded.add("Technology");
            expanded.add("Magic");
        }
        if(oldSize==1 && nodeCount()>1) views.remove(current);
        select(tree(),"",!views.containsKey(current));
    }

    public String currentTree() { return current; }
    public int nodeCount() { return tree().nodes.size(); }
    Collection<Tree> catalog() { return Collections.unmodifiableCollection(trees.values()); }
    Tree tree() { return trees.get(current); }
    private View view() { return views.get(current); }
    private int side() { return collapsed ? RAIL : Math.min(141,Math.max(102,width/4+4)); }
    private int middle() { return (width-RAIL+side())/2; }
    private int sx(Node n) { return middle()+Math.round((n.x-view().x)*view().scale); }
    private int sy(Node n) { return height/2+Math.round((n.y-view().y)*view().scale); }
    private int radius(Node n) { return Math.max(5,Math.round(n.radius()*view().scale)); }

    public boolean open(String treeId,String nodeId) {
        Tree next=trees.get(treeId);
        if(next==null) return false;
        if(!current.equals(treeId)) {
            if(trail.size()>=48) trail.removeFirst();
            trail.addLast(current);
        }
        searching=help=inList=keyboard=false;
        held=ItemStack.EMPTY;
        query="";
        select(next,nodeId);
        return true;
    }
    private void select(Tree t,String id) { select(t,id,true); }
    private void select(Tree t,String id,boolean expand) {
        if(directoryRail && !t.id.equals("activities")) {collapsed=false;directoryRail=false;}
        if(!current.equals("activities") && t.id.equals("activities") && width<416 && !collapsed)
            directoryRail=collapsed=true;
        current=t.id;
        t.layout();
        View v=views.computeIfAbsent(t.id,k -> new View());
        if(v.scale==0) fit(false);
        if(t.nodes.containsKey(id)) {
            Node n=t.nodes.get(id);
            v.focused=id;
            keyboard=true;
            v.x=n.x; v.y=n.y;
            v.scale=Math.max(1,v.scale);
        }
        if(expand) expanded.add(t.group);
        rows();
        if(!searching) reveal();
        refresh();
        trace(t.nodes.get(v.pin));
        scheduleNarration();
    }

    private void fit(boolean all) {
        Tree t=tree();
        View v=view();
        float fit=Math.min((width-side()-RAIL-28f)/(t.maxX-t.minX),(height-30f)/(t.maxY-t.minY));
        // Large directories open wide enough to see the groups at a glance.
        if(current.equals("activities")) {
            fit=Math.min((width-side()-RAIL-12f)/(t.maxX-t.minX+60f),(height-16f)/(t.maxY-t.minY));
            v.scale=Math.clamp(fit,all?.10f:.227f,1.15f);
            v.x=(t.minX+t.maxX)/2f;
            v.y=(t.minY+t.maxY)/2f;
            v.focused="start";
            return;
        }
        v.scale=Math.clamp(fit,all ? .10f : current.startsWith("projects_") ? .38f : t.nodes.size()<=42 ? .49f : .62f,1.35f);
        v.x=(t.minX+t.maxX)/2f; v.y=(t.minY+t.maxY)/2f;
        if(!all && fit<v.scale) {
            var first=t.nodes.values().iterator().next();
            float w=(width-side()-RAIL-20f)/v.scale, h=(height-24f)/v.scale;
            if(t.maxX-t.minX>w) v.x=Math.clamp(first.x,t.minX+w/2,t.maxX-w/2);
            if(t.maxY-t.minY>h) v.y=Math.clamp(first.y,t.minY+h/2,t.maxY-h/2);
        }
    }

    private void zoom(double amount,double x,double y) {
        View v=view();
        float before=v.scale;
        v.scale=Math.clamp((float)(before*Math.pow(1.16,amount)),.10f,2.65f);
        v.x+=(x-middle())*(1/before-1/v.scale);
        v.y+=(y-height/2)*(1/before-1/v.scale);
        constrain();
    }
    private void constrain() {
        Tree t=tree(); View v=view();
        v.x=Math.clamp(v.x,t.minX-12f,t.maxX+12f);
        v.y=Math.clamp(v.y,t.minY-12f,t.maxY+12f);
    }
    private void trace(Node n) {
        path.clear();
        if(n==null) return;
        var todo=new ArrayDeque<Node>();
        todo.add(n);
        while(!todo.isEmpty()) {
            Node next=todo.remove();
            if(path.add(next)) todo.addAll(next.parents);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void tick() { if(++age%10==0) refresh(); }
    private void refresh() {
        for(Node n:tree().nodes.values()) n.done=n.complete!=null && n.complete.getAsBoolean();
    }

    void compose() {
        if(parent instanceof ComposerScreen) minecraft.gui.setScreen(parent);
        else ComposerClient.open(minecraft,this);
    }

    public boolean activate(String nodeId) {
        Node n=tree().nodes.get(nodeId);
        if(n==null) return false;
        view().focused=n.id;
        if(n.action!=null) n.action.run();
        else pin(n);
        return true;
    }
    private void pin(Node n) {
        view().pin=n.id.equals(view().pin) ? "" : n.id;
        trace(tree().nodes.get(view().pin));
    }

    private int capacity() { return Math.max(1,(height-HEAD-2)/ROW); }
    /** Group long workshop series underneath their overview, keeping Magic and Technology
     * together on the first screen. Direct links and search can still address every lesson. */
    private String family(Tree t) {
        String id=t.id;
        if(id.startsWith("engineering_")) return "engineering";
        if(id.startsWith("juganism_") || id.equals("read/technology_start")) return "juganism";
        return switch(id) {
            case "creative_tower_guide" -> "drone_tower_manual";
            case "magic_ranks","concordance_journal","read/discover" -> "concordance";
            case "read/magic_start" -> "magic";
            case "spells" -> "read/nouveau";
            case "read/alchemy_start" -> "alchemy";
            case "read/botanical_flowers" -> "read/botanical";
            default -> id;
        };
    }
    private static final List<String> FRONT=List.of("start","first_builds","hand_workshop","juganism","technology",
            "engineering","read/jimta_network","drone_tower_manual","magic","concordance","read/nouveau",
            "read/botanical","alchemy","read/spellcraft","read/jimta_guides");
    private static int order(Tree t) {
        int i=FRONT.indexOf(t.id);
        return i<0 ? FRONT.size() : i;
    }
    private boolean nested(Tree t) { return !t.id.equals(family(t)) && trees.containsKey(family(t)); }
    private ItemStack inHand() {
        var player=minecraft.player;
        if(player==null)return ItemStack.EMPTY;
        return player.getMainHandItem().isEmpty()?player.getOffhandItem():player.getMainHandItem();
    }
    private void findHeld() {
        if(inHand().isEmpty()) { minecraft.gui.setScreen(new ItemSourcesScreen(this)); return; }
        help=collapsed=keyboard=false;
        if(directoryRail)fit(true);
        searching=inList=true;
        query="";
        held=inHand().copy();
        rows();
        scheduleNarration();
    }
    private void rows() {
        rows.clear();
        cursor=scroll=0;
        sourceRow=null;
        if(searching && !held.isEmpty()) {
            var item=held.getItem();
            for(Tree t:trees.values()) for(Node n:t.nodes.values()) {
                if(n.icon.is(item) || n.action instanceof PictureGuide.Step s && s.contains(item))
                    rows.add(new Row(n.name,t.group,t,n));
            }
            rows.sort(Comparator.comparingInt(r -> (r.target.icon.is(item)?0:4)
                    +(r.target.action instanceof PictureGuide.Step?0:2)+(r.tree==tree()?0:1)));
            sourceRow=new Row("Item sources",tree().group,tree(),null);
            rows.add(sourceRow);
            return;
        }
        if(searching) {
            String word=query.toLowerCase(Locale.ROOT).strip();
            for(Tree t:trees.values()) {
                if(t.title.toLowerCase(Locale.ROOT).contains(word)) rows.add(new Row(t.title,t.group,t,null));
                if(!word.isEmpty()) for(Node n:t.nodes.values()) {
                    if(n.name.toLowerCase(Locale.ROOT).contains(word)) rows.add(new Row(n.name,t.group,t,n));
                }
            }
            rows.sort(Comparator.comparingInt(r -> (r.label.equalsIgnoreCase(word) ? 0 : 16)
                    + (r.label.equals(query.strip()) ? 0 : 4) + (r.tree==tree() ? 0 :
                        family(r.tree).equals(family(tree())) ? 1 : r.section.equals(tree().group) ? 2 : 3)));
            return;
        }
        var groups=new LinkedHashSet<>(ORDER);
        var sorted=new ArrayList<>(trees.values());
        sorted.sort(Comparator.comparingInt(GuideAtlas::order));
        for(Tree t:sorted) groups.add(t.group);
        for(String group:groups) {
            boolean header=false;
            for(Tree t:sorted) if(t.group.equals(group) && !nested(t)) {
                if(!header) {
                    rows.add(new Row(group,group,null,null));
                    header=true;
                }
                if(!expanded.contains(group)) break;
                rows.add(new Row(t.title,group,t,null));
                if(t.id.equals(family(tree()))) {
                    for(Tree sub:sorted) if(nested(sub) && family(sub).equals(t.id))
                        rows.add(new Row(sub.title,group,sub,null));
                }
            }
        }
    }
    private void reveal() {
        for(int i=0;i<rows.size();i++) {
            Row r=rows.get(i);
            if(r.tree==tree() || (r.tree==null && r.section.equals(tree().group) && !expanded.contains(r.section))) {
                cursor=i;
                break;
            }
        }
        int room=capacity();
        if(cursor>=room-2) scroll=Math.min(Math.max(0,rows.size()-room),cursor-room/2);
        else scroll=0;
    }
    private void choose(int index) {
        if(index<0 || index>=rows.size()) return;
        Row row=rows.get(index);
        if(row==sourceRow) {
            minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(held.getItem())));
        } else if(row.tree==null) {
            int old=scroll;
            if(!expanded.remove(row.section)) expanded.add(row.section);
            rows();
            cursor=index;
            scroll=Math.min(old,Math.max(0,rows.size()-capacity()));
        } else open(row.tree.id,row.target==null ? "" : row.target.id);
    }
    private void search(boolean show) {
        collapsed=false;
        inList=searching=show;
        if(directoryRail){collapsed=!show;fit(true);}
        held=ItemStack.EMPTY;
        query="";
        rows();
        if(!show) reveal();
    }
    private void previous() {
        while(!trail.isEmpty()) {
            var t=trees.get(trail.removeLast());
            if(t!=null) { select(t,""); return; }
        }
        if(!current.equals("start")) select(trees.get("start"),"");
        else onClose();
    }
    private int rowAt(double y) { return y<HEAD || y>=HEAD+capacity()*ROW ? -1 : scroll+((int)y-HEAD)/ROW; }
    private Node hit(double x,double y) {
        if(x<side() || x>=width-RAIL) return null;
        Node best=null;
        double nearest=Double.MAX_VALUE;
        for(Node n:tree().nodes.values()) {
            double dx=x-sx(n),dy=y-sy(n);
            double d=dx*dx+dy*dy;
            int r=radius(n)+1;
            if(d<=r*r && d<nearest) { best=n; nearest=d; }
        }
        return best;
    }
    private int tool(double y) {
        if(y>=height-RAIL) return 7;
        return y>=0 && y<RAIL*7 ? (int)y/RAIL : -1;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        keyboard=inList=false;
        moving=false;
        pressed=null;
        double x=e.x(),y=e.y();
        if(x<side()) {
            if(collapsed) { directoryRail=collapsed=false; if(current.equals("activities"))fit(true); return true; }
            if(y<HEAD) {
                if(x>=side()-RAIL) { if(searching) search(false); collapsed=true; }
                else if(!searching && x<RAIL) open("activities","");
                else search(!searching);
            } else choose(rowAt(y));
            return true;
        }
        if(searching) search(false);
        if(x>=width-RAIL) {
            switch(tool(y)) {
                case 0 -> previous();
                case 1 -> fit(true);
                case 2 -> zoom(1,middle(),height/2);
                case 3 -> zoom(-1,middle(),height/2);
                case 4 -> search(true);
                case 5 -> findHeld();
                case 6 -> open("activities","");
                case 7 -> help=!help;
            }
            return true;
        }
        if(help) { help=false; return true; }
        Node n=hit(x,y);
        if(e.button()==1 && n!=null) pin(n);
        else if(e.button()==0) {
            pressed=n;
            moving=true;
            startX=x; startY=y;
        }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        if(moving && e.button()==0) {
            if(pressed!=null && Math.hypot(e.x()-startX,e.y()-startY)<3) return true;
            pressed=null;
            view().x-=dx/view().scale;
            view().y-=dy/view().scale;
            constrain();
            return true;
        }
        return false;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        Node n=pressed;
        moving=false; pressed=null;
        if(e.button()==0 && n!=null && n==hit(e.x(),e.y())) activate(n.id);
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if(x<side() && !collapsed) scroll=Math.clamp(scroll-(int)Math.round(dy*3),0,Math.max(0,rows.size()-capacity()));
        else if(x<width-RAIL) zoom(dy,x,y);
        return true;
    }
    @Override public void mouseMoved(double x,double y) {
        if(!searching) keyboard=inList=false;
    }
    @Override public boolean charTyped(CharacterEvent event) {
        if(!searching) return false;
        if(!held.isEmpty())return true;
        if(query.length()<64 && !Character.isISOControl(event.codepoint())) {
            query+=event.codepointAsString();
            rows();
        }
        return true;
    }
    private void navigate(int dx,int dy) {
        Node cur=tree().nodes.get(view().focused), best=null;
        double distance=Double.MAX_VALUE;
        for(Node n:tree().nodes.values()) {
            double x=n.x-(cur==null ? view().x : cur.x), y=n.y-(cur==null ? view().y : cur.y);
            double ahead=x*dx+y*dy, across=Math.abs(y*dx-x*dy);
            if(cur!=null && ahead<=0) continue;
            double d=cur==null ? Math.hypot(x,y) : ahead+across*2.4;
            if(d<distance) { distance=d; best=n; }
        }
        if(best!=null) {
            keyboard=true;
            view().focused=best.id;
            if(sx(best)<side()+30 || sx(best)>width-RAIL-30 || sy(best)<30 || sy(best)>height-30) {
                view().x=best.x; view().y=best.y;
            }
            scheduleNarration();
        }
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k=e.key();
        if(k==KEY_ESCAPE) {
            if(searching) search(false);
            else if(help) help=false;
            else onClose();
        } else if(k==KEY_F && e.hasControlDown()) search(!searching);
        else if(searching && k==KEY_BACKSPACE) {
            held=ItemStack.EMPTY;
            if(!query.isEmpty()) query=query.substring(0,query.offsetByCodePoints(query.length(),-1));
            rows();
        } else if(k==KEY_TAB) {
            if(searching) search(false);
            else { inList=!inList; collapsed=false; keyboard=false; reveal(); }
        } else if(inList && (k==KEY_UP || k==KEY_DOWN)) {
            cursor=Math.clamp(cursor+(k==KEY_UP ? -1 : 1),0,Math.max(0,rows.size()-1));
            scroll=Math.clamp(scroll,Math.max(0,cursor-capacity()+1),cursor);
            scheduleNarration();
        } else if(inList && k==KEY_RETURN) choose(cursor);
        else if(searching) return true;
        else if(EncyclopediaClient.key().matches(e)) onClose();
        else switch(k) {
            case KEY_BACKSPACE -> previous();
            case KEY_HOME -> fit(true);
            case KEY_F6 -> { EncyclopediaClient.request(); FieldTrees.request(); }
            case KEY_EQUALS, KEY_ADD -> zoom(1,middle(),height/2);
            case KEY_MINUS -> zoom(-1,middle(),height/2);
            case KEY_UP -> navigate(0,-1);
            case KEY_DOWN -> navigate(0,1);
            case KEY_LEFT -> navigate(-1,0);
            case KEY_RIGHT -> navigate(1,0);
            case KEY_RETURN -> activate(view().focused);
            case KEY_SPACE -> { var n=tree().nodes.get(view().focused); if(n!=null) pin(n); }
            case KEY_I -> findHeld();
            case KEY_C -> open("activities","");
            case KEY_H -> help=!help;
            default -> { return super.keyPressed(e); }
        }
        return true;
    }
    @Override public Component getNarrationMessage() {
        if(tree()==null || view()==null) return title;
        if(inList && cursor<rows.size()) return Component.literal(rows.get(cursor).label);
        Node n=tree().nodes.get(view().focused);
        return Component.literal(tree().title+(n==null ? "" : ". "+n.name+". "+n.hint+(n.done ? ". Complete" : "")));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        AtlasArt.grid(g,middle()-Math.round(view().x*view().scale),height/2-Math.round(view().y*view().scale),width,height);
        minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        super.extractRenderState(g,mx,my,delta);
        Node hovered=keyboard ? tree().nodes.get(view().focused) : hit(mx,my);
        if(moving || help || searching) hovered=null;
        drawMap(g,hovered);
        sidebar(g,mx,my);
        tools(g,mx,my);
        Node pin=tree().nodes.get(view().pin);
        if(help) {
            tip(g,width/2,height/2,"Field guide",
                    "Pick a chapter on the left. Arrows suggest what to try next. Green checks show progress or items you carry.",
                    "Drag to pan  ·  Wheel to zoom  ·  Home to fit",
                    "Click to explore. Right-click to trace a branch.",
                    "C for activities  ·  I for the item in your hand",
                    "Ctrl+F to search  ·  Tab to switch panes",
                    "Arrows to move  ·  Enter to open  ·  Space to trace",
                    "Backspace to return  ·  Esc to close");
        } else if(hovered!=null) {
            String state=hovered.done ? switch(current) {
                case "first_builds","hand_workshop" -> "✓ Placed";
                case "magic","technology" -> "✓ In inventory";
                default -> current.startsWith("juganism") || current.startsWith("engineering") ? "✓ In inventory" : "✓ Complete";
            } : hovered.action==null ? "Click to trace" : "";
            tip(g,keyboard ? sx(hovered) : mx,keyboard ? sy(hovered) : my,hovered.name,hovered.hint,state);
        } else if(pin!=null && !inList && mx>=side() && mx<width-RAIL) {
            tip(g,side()+2,height-8,pin.name,pin.hint);
        }
    }

    void backdrop(GuiGraphicsExtractor g) {
        AtlasArt.grid(g,middle()-Math.round(view().x*view().scale),height/2-Math.round(view().y*view().scale),width,height);
        drawMap(g,null);
    }

    private void drawMap(GuiGraphicsExtractor g,Node hovered) {
        int phase=ConcordanceClientOptions.reducedMotion() ? 0 : (int)((System.nanoTime()/58000000L)&15);
        float scale=view().scale;
        g.enableScissor(side(),0,width-RAIL,height);
        for(Node n:tree().nodes.values()) for(Node p:n.parents) {
            int x=sx(p),y=sy(p),u=sx(n),v=sy(n);
            if(Math.max(x,u)<side() || Math.min(x,u)>width-RAIL || Math.max(y,v)<0 || Math.min(y,v)>height) continue;
            boolean lit=n==hovered || p==hovered || path.contains(n) && path.contains(p);
            int style=lit ? AtlasArt.FOCUS : p.done && n.done ? AtlasArt.DONE :
                    !path.isEmpty() || p.complete!=null && !p.done ? AtlasArt.FAINT : AtlasArt.NORMAL;
            AtlasArt.link(g,x,y,u,v,style,scale,lit || style==AtlasArt.DONE ? phase : 0);
        }
        for(Node n:tree().nodes.values()) {
            int x=sx(n),y=sy(n),r=radius(n);
            if(x+r<side() || x-r>width-RAIL || y+r<0 || y-r>height) continue;
            boolean lit=hovered==n || n.id.equals(view().pin);
            int style=lit ? AtlasArt.FOCUS : n.done ? AtlasArt.DONE :
                    !path.isEmpty() && !path.contains(n) ? AtlasArt.FAINT : AtlasArt.NORMAL;
            AtlasArt.node(g,n.icon,x,y,r+(hovered==n ? 2 : 0),n.shape,style,n.done);
            if(current.equals("activities") && Math.abs(n.y)==96 && scale>=.225f) {
                int mid=y-Integer.signum(n.y)*(r+6);
                String heading=n.name.split("  ·  ",2)[0];
                int space=Math.round(153*scale);
                float fs=Math.clamp(Math.min(scale*1.95f,(float)space/font.width(heading)),.64f,1f);
                heading=BookArt.fit(font,heading,(int)(space/fs));
                g.pose().pushMatrix();
                g.pose().translate(x,mid).scale(fs);
                int left=font.width(heading)/2;
                g.fill(-left-3,-6,left+3,6,0xbb172131);
                g.text(font,heading,-left,-4,lit?WHITE:CYAN,true);
                g.pose().popMatrix();
            }
        }
        g.disableScissor();
    }

    private void tip(GuiGraphicsExtractor g,int x,int y,String heading,String... body) {
        int wrap=Math.min(222,width-40);
        List<FormattedCharSequence> lines=new ArrayList<>();
        lines.addAll(font.split(Component.literal(heading).withColor(WHITE),wrap));
        for(String s:body) if(!s.isBlank())
            lines.addAll(font.split(Component.literal(s).withColor(s.startsWith("✓") ? GREEN : GREY),wrap));
        int max=Math.max(4,(height-28)/10);
        if(lines.size()>max) {
            lines.subList(max-1,lines.size()).clear();
            lines.add(Component.literal("…").getVisualOrderText());
        }
        g.setTooltipForNextFrame(font,lines,(sw,sh,px,py,tw,th)->{
            int offset=21;
            int tx=px+offset,ty=py-10;
            if(tx+tw+7>sw) {
                if(px-offset-tw>=7) tx=px-offset-tw;
                else {
                    tx=px-tw/2;
                    ty=py+27+th+7<=sh ? py+27 : py-27-th;
                }
            }
            return new org.joml.Vector2i(Math.clamp(tx,7,Math.max(7,sw-tw-7)),Math.clamp(ty,7,Math.max(7,sh-th-7)));
        },x,y,false);
    }

    private void sidebar(GuiGraphicsExtractor g,int mx,int my) {
        int w=side();
        g.fill(0,0,w,height,0xb9141924);
        g.fill(w-1,0,w,height,0xd908101a);
        if(collapsed) {
            arrow(g,9,height/2,false,WHITE);
            AtlasArt.item(g,tree().icon,9,11,13);
            if(mx>0 && mx<w) tip(g,mx,my,tree().title,"Show chapters");
            return;
        }
        g.fill(0,0,w-1,HEAD-1,0x94101521);
        AtlasArt.item(g,!held.isEmpty()?held:searching ? SPYGLASS : COMPASS,10,9,13);
        String word=searching ? query.isEmpty() ? "Search…" : font.plainSubstrByWidth(query,w-42,true)+"_" : "Jugcraft";
        if(!held.isEmpty()) word=BookArt.fit(font,held.getHoverName().getString(),w-40);
        g.text(font,word,20,6,searching ? CYAN : WHITE,true);
        for(int i=0;i<4;i++) g.fill(w-9-i,6+i,w-8-i,13-i,mx>w-18 && my<HEAD ? CYAN : GREY);
        if(mx>=w-RAIL && mx<w && my<HEAD) tip(g,w,my,"Hide chapters");
        if(!searching && mx>0 && mx<RAIL && my>0 && my<HEAD) tip(g,w,my,"Activities  [C]");
        if(rows.isEmpty()) g.text(font,"No matches",7,HEAD+5,GREY,false);
        for(int i=scroll;i<rows.size() && i<scroll+capacity();i++) {
            Row row=rows.get(i);
            Tree t=row.tree;
            int y=HEAD+(i-scroll)*ROW;
            boolean over=inList && cursor==i || mx<w && rowAt(my)==i;
            boolean active=t==tree() && row.target==null;
            if(over || active) g.fill(0,y,w-1,y+ROW,over ? 0x68a0b5ce : 0x55578795);
            if(active) g.fill(w-2,y,w,y+ROW,CYAN);
            if(t==null) arrow(g,6,y+6,expanded.contains(row.section),GREY);
            else {
                int offset=nested(t) && !searching ? 9 : 0;
                if(offset>0) {
                    g.fill(13,y,14,y+8,0xaa698493);
                    g.fill(14,y+7,17,y+8,0xaa698493);
                }
                AtlasArt.item(g,row==sourceRow?SPYGLASS:row.target==null ? t.icon : row.target.icon,14+offset,y+7,11);
            }
            int tx=t==null ? 13 : nested(t) && !searching ? 32 : 23, space=w-tx-5;
            String name=row.label;
            if(!searching && t!=null && t.id.equals("concordance") && font.width(name)*.74f>space) name="Concordance";
            float scale=width>=620 ? 1 : .86f;
            if(font.width(name)*scale>space) scale=Math.max(.74f,(float)space/font.width(name));
            String label=BookArt.fit(font,name,Math.round(space/scale));
            g.pose().pushMatrix();
            g.pose().translate(tx,y+3).scale(scale);
            g.text(font,label,0,0,over || active ? WHITE : t==null ? 0xffd9dce4 : t.group.equals(tree().group) ? CYAN : GREY,true);
            g.pose().popMatrix();
            if(over && t!=null && (searching || !label.equals(row.label)))
                tip(g,w,y+6,row.label,row==sourceRow?held.getHoverName().getString():searching ? t.group+"  /  "+t.title : "");
        }
        if(rows.size()>capacity()) {
            int top=HEAD+scroll*capacity()*ROW/rows.size();
            g.fill(w-2,top,w,top+capacity()*capacity()*ROW/rows.size(),0xaaacbbc8);
        }
    }

    private static final ItemStack BOOK=new ItemStack(Items.BOOK), COMPASS=new ItemStack(Items.COMPASS), SPYGLASS=new ItemStack(Items.SPYGLASS);
    private static void arrow(GuiGraphicsExtractor g,int x,int y,boolean down,int color) {
        for(int a=0;a<4;a++) {
            if(down) g.fill(x-3+a,y-1+a,x+4-a,y+a,color);
            else g.fill(x-1+a,y-3+a,x+a,y+4-a,color);
        }
    }
    private static final String[] TOOLS={"Back  ·  Backspace","Fit tree  ·  Home","Zoom in","Zoom out","Find  ·  Ctrl+F","Item in hand  ·  I","Activity map  ·  C","Controls  ·  H"};
    private static final String[] SYMBOLS={"←","","+","−","","","","?"};
    private void tools(GuiGraphicsExtractor g,int mx,int my) {
        int x=width-RAIL;
        g.fill(x,0,width,height,0x8b121924);
        g.fill(x,0,x+1,height,0xbb111421);
        for(int i=0;i<TOOLS.length;i++) {
            int y=i==7 ? height-RAIL : i*RAIL;
            boolean over=mx>=x && tool(my)==i;
            if(over) g.fill(x+1,y,width,y+RAIL,0x56b0cede);
            if(i==4) AtlasArt.item(g,SPYGLASS,x+9,y+9,13);
            else if(i==5) AtlasArt.item(g,inHand().isEmpty()?BOOK:inHand(),x+9,y+9,13);
            else if(i==6) AtlasArt.item(g,COMPASS,x+9,y+9,13);
            else if(i==1) {
                int color=over ? CYAN : WHITE;
                for(int a:new int[]{-1,1}) for(int b:new int[]{-1,1}) {
                    int u=x+9+a*5, v=y+9+b*5;
                    g.fill(u,v,u+1,v-b*4,color);
                    g.fill(u,v,u-a*4,v+1,color);
                }
                g.fill(x+8,y+8,x+11,y+11,color);
            }
            else {
                String s=SYMBOLS[i];
                g.text(font,s,x+9-font.width(s)/2,y+5,over ? CYAN : WHITE,true);
            }
            if(over && !help) tip(g,mx,my,TOOLS[i]);
        }
    }
}
