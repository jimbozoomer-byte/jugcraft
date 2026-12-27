package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.WorkshopPlan.*;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A session-local insert in the Field Guide. Never requests recipes the server did not share. */
public final class BuildListScreen extends Screen {
    private static final int INK=0xff342318, PAPER=0xffffedc9, GREEN=0xff275647, DARK=0xff23323b,
            BRASS=0xfff1c46f, MUTED=0xff604b36, RUST=0xff822f28, MINT=0xffa4ebc2;
    private static final class Project {
        Object edition;
        Catalog catalog;
        Node root;
        int target=1;
        boolean pinned;
        Result result;
        Map<Item,Long> stock=Map.of();

        private static Recipe equivalent(Catalog catalog,Recipe recipe) {
            if(recipe==null)return null;
            for(var r:catalog.outputs.getOrDefault(recipe.item(),List.of()))
                if(r.station()==recipe.station() && r.grid().equals(recipe.grid()) && r.result().getCount()==recipe.result().getCount()
                        && ItemStack.isSameItemSameComponents(r.result(),recipe.result()))return r;
            return null;
        }
        private static void restore(Catalog catalog,Node old,Node next) {
            old.parts.forEach((choice,child)->{
                var r=equivalent(catalog,child.recipe);
                if(r!=null)restore(catalog,child,next.add(choice,r));
            });
        }
        boolean refresh(Minecraft mc) {
            if(mc.player==null)return false;
            var current=mc.player.getRecipeBook().getCollections();
            boolean changed=current!=edition;
            if(changed) {
                edition=current;
                catalog=new Catalog(mc.player);
                if(root!=null) {
                    var old=root;
                    var r=equivalent(catalog,root.recipe);
                    root=r==null?null:new Node(r,null);
                    if(root!=null)restore(catalog,old,root);
                    else pinned=false;
                }
            }
            var inv=WorkshopPlan.inventory(mc.player);
            if(changed||!inv.equals(stock)) {
                stock=inv;
                calculate();
            }
            return changed;
        }
        void calculate() { result=root==null?null:WorkshopPlan.plan(root,target,stock); }
    }
    private static Project project=new Project();

    // A single HUD slot. Switching the source keeps the editable build list intact.
    record Supply(ItemStack icon, String text) {}
    record Note(ItemStack icon, String title, String covered, int count, List<Supply> lines) {}
    interface SupplyPin {
        Note update(Minecraft mc);
    }
    private static SupplyPin kit;
    private static Note note;
    private static Result rendered;

    static boolean showingKit() { return kit instanceof FirstBuildsScreen.Pin starter && starter.selected(); }
    static boolean showingKit(WorkshopKit page) { return page != null && page.equals(kit); }
    static void pinKit(SupplyPin pin) {
        project.pinned = false;
        kit = pin;
        note = pin == null ? null : pin.update(Minecraft.getInstance());
        rendered = null;
    }

    private static void updateProjectNote() {
        if (!project.pinned || project.result == null) {
            rendered = null;
            note = null;
            return;
        }
        if (rendered == project.result) return;
        rendered = project.result;
        var rows = rendered.shopping();
        int n = 0;
        while (n < rows.size() && rows.get(n).missing() > 0) n++;
        var lines = rows.stream().limit(Math.min(3, n)).map(row -> new Supply(row.choice().icon().getDefaultInstance(),
                row.missing() + " × " + row.choice().label())).toList();
        note = new Note(project.root.recipe.result(), project.target + " × " + project.root.recipe.title(),
                rendered.root().batches() == 0 ? "Target in pack" : "Ingredients covered", n, lines);
    }

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc) -> {
            project = new Project();
            pinKit(null);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.player.tickCount % 10 != 0) return;
            if (kit != null) note = kit.update(mc);
            else if (project.pinned) {
                if (!(mc.gui.screen() instanceof BuildListScreen)) project.refresh(mc);
                updateProjectNote();
            }
        });
        HudElementRegistry.attachElementAfter(Jugcraft.id("pinned_goal"), Jugcraft.id("build_list"), (g,delta) -> {
            var mc = Minecraft.getInstance();
            if (note == null || mc.player == null || mc.gui.hud.isHidden() || mc.gui.screen() != null) return;
            int w = Math.min(180, g.guiWidth()/2 - 14), y = FieldJournalClient.suppliesTop();
            // Leave room for the crosshair, survival bars and hotbar on a compact display.
            int available = g.guiHeight() - 54 - y;
            int visible = Math.clamp((available-25)/18, 0, note.lines.size());
            int h = note.count == 0 ? 36 : 25 + visible*18;
            g.fill(6,y,6+w,y+h,0xe316202b);
            g.fill(6,y,8,y+h,BRASS);
            g.item(note.icon,11,y+2);
            String rest = note.count > visible ? "  +" + (note.count-visible) : "";
            g.text(mc.font,BookArt.fit(mc.font,note.title,w-29-mc.font.width(rest))+rest,32,y+6,BRASS,false);
            if (note.count == 0) g.text(mc.font,note.covered,13,y+21,MINT,false);
            for (int i=0; i<visible; i++) {
                var row = note.lines.get(i);
                g.item(row.icon,11,y+21+18*i);
                g.text(mc.font,BookArt.fit(mc.font,row.text,w-29),32,y+25+18*i,PAPER,false);
            }
        });
    }

    private final Screen parent;
    private int x,y,w,h,l,r,span,foot,capacity,rowH,first,shoppingFirst,partsFirst,quantity=1;
    private boolean list,uses,replace,layout,syncing,confirmClear;
    private String query="";
    private Item held;
    private Node branch;
    private Choice choosing;
    private Recipe selected;
    private List<Recipe> matches=List.of();
    private EditBox search,goal;
    private Row layoutButton,factory;
    private final List<Row> rows=new ArrayList<>(),supplies=new ArrayList<>(),grid=new ArrayList<>();
    private Row primary,alternate,prev,next,less,more,minus,plus,eight,mode,hand,forget;
    private Result displayed;
    private Object edition;

    public BuildListScreen(Screen parent) {
        super(Component.literal("Build list"));
        this.parent=parent;
        list=project.root!=null;
    }
    BuildListScreen(Screen parent,Item item,int count) {
        this(parent);
        held=item; quantity=count; list=false;
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    static Catalog learned(Minecraft mc) {
        project.refresh(mc);
        return project.catalog;
    }
    private void back() {
        if(choosing!=null)openList(branch);
        else if(list&&branch.parent!=null)openList(branch.parent);
        else onClose();
    }
    private void openList(Node node) {
        confirmClear=false; branch=node; layout=false; list=true; choosing=null; partsFirst=shoppingFirst=0; replace=false;
        rebuildWidgets();
    }
    private void browse(Choice c) {
        list=false; choosing=c; uses=false; held=null; query=""; first=0; selected=null; replace=false;
        quantity=1;
        rebuildWidgets();
    }
    private void useRecipe() {
        if(selected==null)return;
        if(choosing!=null) {
            var child=branch.add(choosing,selected);
            project.calculate();
            openList(child);
        } else {
            if(project.root!=null&&!replace) { replace=true; update(); return; }
            project.root=new Node(selected,null);
            project.target=quantity;
            project.calculate();
            openList(project.root);
        }
    }
    private void quantity(int delta) {
        if(list) {
            project.target=Math.clamp(project.target+delta,1,WorkshopPlan.MAX_GOAL);
            project.calculate();
        } else quantity=Math.clamp(quantity+delta,1,WorkshopPlan.MAX_GOAL);
        replace=false;
        syncGoal();
        update();
    }
    private void syncGoal() {
        syncing=true;
        goal.setValue(String.valueOf(list?project.target:quantity));
        syncing=false;
    }

    private void sendToFactory() {
        project.refresh(minecraft);
        if(project.root==null || project.result==null)return;
        var goals=new ArrayList<FactoryPlan.Goal>();
        for(var line:project.result.shopping()) {
            if(line.missing()<=0)continue;
            var ids=line.choice().items().stream().map(net.minecraft.core.registries.BuiltInRegistries.ITEM::getKey).toList();
            var part=new io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.Part(
                    io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.Role.ITEM,ids,1,1,-1,false);
            goals.add(new FactoryPlan.Goal(part,line.missing()));
        }
        if(goals.isEmpty())return;
        var order=new FactoryPlan.Order(project.target+" × "+project.root.recipe.title(),goals);
        minecraft.gui.setScreen(FactoryScreen.construction(order,()->minecraft.gui.setScreen(this)));
    }

    @Override protected void init() {
        if(minecraft.player==null)return;
        project.refresh(minecraft);
        // A nested source lookup can replace or clear the shared plan while this page is closed.
        if(edition!=project.edition || branch!=null && (project.result==null || !project.result.steps().containsKey(branch))) {
            edition=project.edition;
            layout=false; choosing=null; branch=project.root; selected=null; replace=false;
            list=list&&branch!=null;
        }
        w=Math.min(width-8,624); h=Math.min(height-8,376);
        x=(width-w)/2; y=(height-h)/2; l=x+16; r=x+w/2+13; span=w/2-30; foot=y+h-33;
        rows.clear(); supplies.clear(); grid.clear();
        int start=y+(list?79:74);
        capacity=Math.max(2,(foot-22-start)/(h>=275?32:21));
        rowH=(foot-22-start)/capacity;
        for(int i=0;i<capacity;i++) {
            int n=i;
            rows.add(row(l,start+i*rowH,span,rowH-1,()->pick(n)));
            if(list)supplies.add(row(r,start+i*rowH,span,rowH-1,()->sources(project.result.shopping().get(shoppingFirst+n).choice())));
        }
        prev=row(l,foot-20,21,17,()->page(false,-1)).label("<","Previous page");
        next=row(l+span-21,foot-20,21,17,()->page(false,1)).label(">","Next page");
        if(list) {
            layoutButton=row(l+span-45,y+11,45,18,()->{layout=!layout;update();});
            less=row(r,foot-20,21,17,()->page(true,-1)).label("<","Previous supplies");
            more=row(r+span-21,foot-20,21,17,()->page(true,1)).label(">","More supplies");
            forget=row(r+span-45,y+11,45,18,()->{
                if(!confirmClear) { confirmClear=true; update(); return; }
                project.root=null; project.pinned=false; project.calculate();
                if (kit == null) updateProjectNote();
                branch=null; confirmClear=false; browse(null);
            });
            int factoryWidth=span<180?43:85;
            primary=row(r,foot,span-factoryWidth-3,18,()->{
                confirmClear=false;
                kit=null;
                project.pinned=!project.pinned;
                update();
            });
            factory=row(r+span-factoryWidth,foot,factoryWidth,18,this::sendToFactory)
                    .label(span<180?"Factory":"Factory order","Plan machine sources for missing supplies. Your pack is already counted.");
            alternate=row(l+span/2,foot,span-span/2,18,()->{
                if(branch.parent==null)browse(null);
                else {
                    Node up=branch.parent;
                    up.parts.values().remove(branch);
                    project.calculate();
                    openList(up);
                }
            });
            row(l,foot,span/2-2,18,this::back).label(branch.parent==null?"Book":"Up",branch.parent==null?"Return to the book":"Parent recipe");
        } else {
            row(r+span-49,y+10,49,18,()->{
                Item item=selected!=null?selected.item():held;
                minecraft.gui.setScreen(item==null?new ItemSourcesScreen(this):new ItemSourcesScreen(this,List.of(item)));
            }).label("Sources","Find gathering notes and factory jobs");
            search=addRenderableWidget(new EditBox(font,l,y+29,span,18,Component.literal("Search learned recipes")));
            search.setMaxLength(70);
            search.setHint(Component.literal("Search learned recipes"));
            search.setValue(query);
            search.setResponder(s->{query=s;held=null;selected=null;filter();});
            mode=row(l,y+51,span/2-1,18,()->{uses=!uses;selected=null;filter();});
            hand=row(l+span/2+1,y+51,span-span/2-1,18,()->{
                if(held!=null)held=null;
                else {
                    var stack=minecraft.player.getMainHandItem();
                    if(stack.isEmpty())return;
                    search.setValue("");
                    held=stack.getItem();
                }
                selected=null;
                filter();
            });
            row(l+span/2+1,foot,span-span/2-1,18,()->GuideAtlas.show(this,"first_builds"))
                    .label("First builds","Stock pack walkthroughs for electricity and steel");
            row(l,foot,span/2-1,18,()->{if(choosing!=null)back();else if(project.root!=null)openList(project.root);else onClose();})
                    .label(project.root==null?"Back to book":"Current list","Keep the current plan");
            primary=row(r,foot,span,18,this::useRecipe);
        }
        int qtyY=list?y+35:y+119;
        int a=list?l:r;
        for(int i=0;i<9;i++) {
            int slot=i;
            grid.add(row((list?l:r)+(i%3)*19,y+(list?80:56)+(i/3)*19,18,18,
                    ()->sources((list?branch.recipe:selected).grid().get(slot))));
        }
        minus=row(a,qtyY,19,17,()->quantity(-1)).label("−","One fewer");
        plus=row(a+21,qtyY,19,17,()->quantity(1)).label("+","One more");
        eight=row(a+42,qtyY,23,17,()->quantity(8)).label("+8","Eight more");
        goal=addRenderableWidget(new EditBox(font,a+Math.min(100,span-34),qtyY,34,17,Component.literal("Target in pack")));
        goal.setMaxLength(4);
        goal.setTooltip(Tooltip.create(Component.literal("Total wanted in your pack, including items already owned. Type 1 to 4096.")));
        syncGoal();
        goal.setResponder(v->{
            if(syncing || v.isEmpty())return;
            if(!v.matches("[0-9]{1,4}")||Integer.parseInt(v)>WorkshopPlan.MAX_GOAL) { syncGoal(); return; }
            int value=Math.max(1,Integer.parseInt(v));
            if(list) { project.target=value; project.calculate(); }
            else quantity=value;
            replace=false;
            update();
        });
        if(!list) {
            filter();
            setInitialFocus(search);
        } else update();
    }

    private void filter() {
        matches=project.catalog.search(query,uses,held,choosing,branch);
        if(!matches.contains(selected)) {
            selected=matches.isEmpty()?null:matches.getFirst();
            first=0;
        } else first=matches.indexOf(selected)/capacity*capacity;
        replace=false;
        update();
    }
    private Step step() { return project.result.steps().get(branch); }
    private void sources(Choice choice) {
        minecraft.gui.setScreen(new ItemSourcesScreen(this,choice.items()));
    }
    private void pick(int i) {
        if(!list) {
            selected=matches.get(first+i);
            replace=false;
            update();
            return;
        }
        var c=step().ingredients().get(partsFirst+i).choice();
        var child=branch.parts.get(c);
        if(child!=null)openList(child);
        else if(project.catalog.canMake(branch,c))browse(c);
        else sources(c);
    }
    private static int clampPage(int first,int size,int capacity) {
        return Math.clamp(first,0,Math.max(0,(size-1)/capacity*capacity));
    }
    private void page(boolean right,int delta) {
        if(right)shoppingFirst=clampPage(shoppingFirst+delta*capacity,project.result.shopping().size(),capacity);
        else if(list)partsFirst=clampPage(partsFirst+delta*capacity,step().ingredients().size(),capacity);
        else first=clampPage(first+delta*capacity,matches.size(),capacity);
        update();
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return false;
        page(list&&mx>=r,dy<0?1:-1);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k=e.input();
        if(k==InputConstants.KEY_F && e.hasControlDown() && !list) {
            setFocused(search);search.moveCursorToEnd(false);search.setHighlightPos(0);return true;
        }
        if(k==InputConstants.KEY_F6) {
            boolean right=getFocused() instanceof net.minecraft.client.gui.components.AbstractWidget b && b.getX()>=r;
            if(!list) {
                if(!right && primary.visible && primary.active)setFocused(primary);
                else setFocused(search);
            } else {
                var target=right?rows:supplies;
                var firstActive=target.stream().filter(b->b.visible && b.active).findFirst();
                if(firstActive.isPresent())setFocused(firstActive.get());
                else setFocused(right?layoutButton:primary);
            }
            return true;
        }
        if(k==InputConstants.KEY_PAGEUP || k==InputConstants.KEY_PAGEDOWN) {
            boolean right=list && getFocused() instanceof net.minecraft.client.gui.components.AbstractWidget b && b.getX()>=r;
            page(right,k==InputConstants.KEY_PAGEUP?-1:1);
            if(!(getFocused() instanceof EditBox))
                (right?supplies:rows).stream().filter(b->b.visible && b.active).findFirst().ifPresent(this::setFocused);
            return true;
        }
        if(!list && getFocused()==search && !matches.isEmpty()) {
            if(k==InputConstants.KEY_DOWN || k==InputConstants.KEY_UP) {
                int i=Math.clamp(matches.indexOf(selected)+(k==InputConstants.KEY_DOWN?1:-1),0,matches.size()-1);
                first=i/capacity*capacity;pick(i-first);return true;
            }
            if(k==InputConstants.KEY_RETURN || k==InputConstants.KEY_NUMPADENTER) {
                if(primary.visible && primary.active)setFocused(primary);
                return true;
            }
        }
        if(k==InputConstants.KEY_BACKSPACE && !(getFocused() instanceof EditBox)) {back();return true;}
        if(e.input()==InputConstants.KEY_ESCAPE) {
            if(confirmClear) { confirmClear=false;update();return true; }
            back(); return true;
        }
        return super.keyPressed(e);
    }
    @Override public void tick() {
        if(parent instanceof LineParts parts)parts.tick();
        if(minecraft.player==null)return;
        project.refresh(minecraft);
        if(edition!=project.edition) { rebuildWidgets(); return; }
        if(!goal.isFocused()&&!goal.getValue().equals(String.valueOf(list?project.target:quantity)))syncGoal();
        if(displayed!=project.result)update();
    }

    private void update() {
        if (kit == null) updateProjectNote();
        displayed=project.result;
        int count=list?project.target:quantity;
        boolean controls=list?branch==project.root:choosing==null&&selected!=null;
        minus.visible=plus.visible=eight.visible=goal.visible=controls;
        Recipe preview=list?(layout?branch.recipe:null):selected;
        for(int i=0;i<9;i++) {
            var row=grid.get(i);
            var c=preview==null?null:preview.grid().get(i);
            row.visible=c!=null;
            if(c!=null) {
                row.icon=c.icon().getDefaultInstance();
                row.label("",c.detail()+"\nFind sources");
                row.active=true;
            }
        }
        minus.active=count>1;plus.active=eight.active=count<WorkshopPlan.MAX_GOAL;
        if(list) {
            forget.label(confirmClear?"Yes":"Clear",confirmClear?"Forget the entire list and its pin":"Clear the entire list after confirmation");
            layoutButton.label(layout?"Parts":"Grid",layout?"Return to the ingredients":"Show this step’s recipe layout");
            prev.visible=next.visible=!layout;
            var shopping=project.result.shopping();
            var ingredients=step().ingredients();
            shoppingFirst=clampPage(shoppingFirst,shopping.size(),capacity);
            partsFirst=clampPage(partsFirst,ingredients.size(),capacity);
            less.active=shoppingFirst>0;more.active=shoppingFirst+capacity<shopping.size();
            prev.active=partsFirst>0;next.active=partsFirst+capacity<ingredients.size();
            for(int i=0;i<capacity;i++) {
                var a=rows.get(i);var b=supplies.get(i);
                a.visible=!layout&&i+partsFirst<ingredients.size();
                b.visible=i+shoppingFirst<shopping.size();
                if(a.visible) {
                    var line=ingredients.get(i+partsFirst);
                    var c=line.choice();
                    boolean child=branch.parts.containsKey(c),can=child||project.catalog.canMake(branch,c);
                    String action=child?"Open step":can?"Make part":"Find sources";
                    a.label((can?"› ":"")+line.required()+" "+c.label(),action+"\n"+c.detail()+
                            "\nCovered "+line.covered()+" / "+line.required());
                    a.detail=action+"    "+line.covered()+" / "+line.required();
                    a.icon=c.icon().getDefaultInstance();a.highlight=child;a.active=true;
                }
                if(b.visible) {
                    var line=shopping.get(i+shoppingFirst);
                    String amount=line.missing()>0?"Need "+line.missing():"Ready";
                    b.label(amount+"  "+line.choice().label(),line.choice().detail()+"\n"+line.covered()+" of "+line.required()+" covered\nFind sources");
                    b.icon=line.choice().icon().getDefaultInstance(); b.highlight=line.missing()==0;b.active=true;
                    b.detail=line.covered()+" / "+line.required()+" covered";
                }
            }
            factory.active=shopping.stream().anyMatch(q->q.missing()>0);
            primary.label(project.pinned?"Unpin supplies":"Pin supplies",kit != null ? "Replace your current supply pin" : "Show up to three missing materials while playing");
            alternate.label(branch.parent==null?"Browse":"Gather",branch.parent==null?"Find another recipe":"Remove this branch and gather its result instead");
        } else {
            prev.active=first>0;next.active=first+capacity<matches.size();
            mode.label(uses?"Uses":"Makes","Switch between result and ingredient search");
            hand.label(held==null?"In hand":"Clear held",held==null?"Match the item in your main hand":WorkshopPlan.name(held));
            for(int i=0;i<capacity;i++) {
                var row=rows.get(i);
                row.visible=first+i<matches.size();
                if(row.visible) {
                    var rec=matches.get(first+i);
                    row.detail=WorkshopPlan.name(rec.station())+"   /   "+rec.method();
                    row.label(rec.label(),rec.title()+"\n"+row.detail);
                    row.icon=rec.result();row.highlight=rec==selected;
                }
            }
            primary.visible=selected!=null;
            primary.label(choosing!=null?"Use this recipe":replace?"Replace now?":project.root==null?"Build a list":"Replace list",
                    "Count what is in your pack and plan the rest. No items are moved.");
        }
    }
    private void text(GuiGraphicsExtractor g,int a,int b,String s,int color,int limit) {
        g.text(font,BookArt.fit(font,s,limit),a,b,color,false);
    }
    private void pageLabel(GuiGraphicsExtractor g,int a,int start,int size) {
        String s=(size==0?"0":""+(start+1))+"–"+Math.min(size,start+capacity)+" / "+size;
        text(g,a+(span-font.width(s))/2,foot-15,s,MUTED,span-44);
    }
    private void lines(GuiGraphicsExtractor g,int a,int b,String msg,int end) {
        for(var line:font.split(Component.literal(msg),span)) {
            if(b+9>end)break;
            g.text(font,line,a,b,MUTED,false);
            b+=11;
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(0,0,width,height,0x98101420);
        BookArt.book(g,x,y,w,h);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        if(project.catalog==null || edition!=project.edition)return;
        if(list) {
            Step s=step();
            text(g,l,y+17,branch.recipe.title(),INK,span-48);
            if(branch==project.root)text(g,l+68,y+40,"Goal",INK,22);
            else text(g,l,y+40,"For "+branch.parent.recipe.title(),GREEN,span);
            text(g,l,y+57,s.owned()+"/"+s.target()+" ready   ·   "+s.batches()+(s.batches()==1?" batch":" batches"),INK,span);
            text(g,l,y+68,WorkshopPlan.name(branch.recipe.station())+"   /   "+branch.recipe.method(),MUTED,span);
            if(layout) {
                drawGrid(g,l,y+80,branch.recipe);
                text(g,l+65,y+112,s.batches()+" batches",GREEN,span-65);
            } else pageLabel(g,l,partsFirst,s.ingredients().size());
            text(g,r,y+17,confirmClear?"Clear list?":"SUPPLIES",INK,span-47);
            var shopping=project.result.shopping();
            long shortCount=shopping.stream().filter(q->q.missing()>0).count();
            String summary=project.result.root().batches()==0?"Target in pack":shortCount==0?"Ingredients covered":shortCount+(shortCount==1?" kind still needed":" kinds still needed");
            text(g,r,y+35,summary,shortCount==0?GREEN:RUST,span);
            lines(g,r,y+49,confirmClear?"Choose Yes to clear all steps. Esc cancels.":"Select › to make a part. Counts use item types. Allow for fuel and containers.",y+79);
            pageLabel(g,r,shoppingFirst,shopping.size());
        } else {
            text(g,l,y+15,choosing==null?"LEARNED RECIPES":"MAKE A PART",INK,span);
            pageLabel(g,l,first,matches.size());
            if(matches.isEmpty())lines(g,l,y+84,"No matching learned recipes. Try another name, switch Makes and Uses, or collect more ingredients to unlock recipes.",foot-23);
            if(selected==null) {
                text(g,r,y+17,"BUILD LIST",INK,span-51);
                lines(g,r,y+41,"Choose a recipe to see its layout. Set how many finished items you want in your pack. Expand a part to make it yourself, or leave it on the shopping list. The plan lasts until disconnect.",foot);
            } else {
                text(g,r,y+17,selected.title(),INK,span-51);
                text(g,r,y+34,WorkshopPlan.name(selected.station())+"   /   "+selected.method(),MUTED,span);
                drawGrid(g,r,y+56,selected);
                long owned=project.stock.getOrDefault(selected.item(),0L);
                text(g,r+65,y+86,"In pack",MUTED,span-65);
                text(g,r+65,y+97,Long.toString(owned),GREEN,span-65);
                if(choosing==null) {
                    text(g,r+68,y+124,"Goal",INK,22);
                    long n=Math.max(0,quantity-owned),yield=selected.result().getCount(),jobs=(n+yield-1)/yield;
                    text(g,r,y+144,jobs+(jobs==1?" batch":" batches")+"   /   "+jobs*yield+" output",GREEN,span);
                } else text(g,r,y+121,"For "+branch.recipe.title(),GREEN,span);
                lines(g,r,y+159,replace?"Replace the current plan and all of its ingredient choices?":
                        "Type your goal total, including what you own. Hover for alternatives. Lists last until disconnect.",foot-3);
            }
        }
        super.extractRenderState(g,mx,my,dt);
    }

    private void drawGrid(GuiGraphicsExtractor g,int x,int y,Recipe recipe) {
        for(int i=0;i<9;i++) {
            int a=x+(i%3)*19,b=y+(i/3)*19;
            g.fill(a,b,a+18,b+18,0x3966543a);
        }
        g.item(recipe.result(),x+66,y+4);
        text(g,x+86,y+8,"× "+recipe.result().getCount(),INK,span-86);
    }

    private Row row(int a,int b,int width,int height,Runnable action) {
        return addRenderableWidget(new Row(a,b,width,height,action));
    }
    private final class Row extends Button {
        private ItemStack icon=ItemStack.EMPTY;
        private String detail="";
        private boolean highlight;
        Row(int a,int b,int w,int h,Runnable action) {
            super(a,b,w,h,Component.empty(),button->action.run(),DEFAULT_NARRATION);
        }
        @Override protected net.minecraft.network.chat.MutableComponent createNarrationMessage() {
            if(getMessage().getString().isEmpty() && !icon.isEmpty())
                return icon.getHoverName().copy().append(", find ingredient sources");
            return super.createNarrationMessage();
        }
        Row label(String s,String tip) {
            setMessage(Component.literal(s));
            setTooltip(Tooltip.create(Component.literal(tip)));
            return this;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
            int a=getX(),b=getY();
            boolean lit=active&&(isHovered()||isFocused());
            int fill=highlight?GREEN:lit?DARK:icon.isEmpty()?active?0xff543927:0xff897963:0x26524133;
            int ink=highlight||lit||icon.isEmpty()?PAPER:INK;
            g.fill(a,b,a+width,b+height,fill);
            if(lit)g.outline(a,b,width,height,BRASS);
            if(!icon.isEmpty()) {
                g.item(icon,a+1,b+(height-16)/2);
                if(width>20) {
                    boolean large=height>=28&&!detail.isEmpty();
                    BuildListScreen.this.text(g,a+21,b+(large?5:(height-8)/2),getMessage().getString(),ink,width-24);
                    if(large)BuildListScreen.this.text(g,a+21,b+16,detail,highlight||lit?BRASS:MUTED,width-24);
                }
            } else {
                String s=BookArt.fit(font,getMessage().getString(),width-5);
                g.text(font,s,a+(width-font.width(s))/2,b+(height-8)/2,ink,false);
            }
        }
    }
}
