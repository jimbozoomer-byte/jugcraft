package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.workshop.*;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A recipe picker, actual inventory, recipe preview and toggleable Work button. */
public final class WorkshopScreen extends AbstractContainerScreen<WorkshopMenu> {
    /** Keep the optional map's HUD out of the station inventory without changing saved map settings. */
    public static void registerOverlayCompatibility() {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("diorama")) return;
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client ->
            net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("diorama", "minimap"),
                original -> (graphics, delta) -> {
                    if (!(client.gui.screen() instanceof WorkshopScreen)) original.extractRenderState(graphics, delta);
                }));
    }
    private boolean working;
    private Button work, cancel, earlier, later;
    private int page, lastSelection=-1;
    private static final int PER_PAGE=8, INK=0xFF302C25, GOLD=0xFFE6BB70;
    private boolean pressStation() { return menu.catalog.station()==BatchPress.STATION; }
    private boolean casting() { return menu.catalog.station()==CastingBasin.STATION; }
    private boolean airStation() { return menu.catalog.station()==2 || casting(); }
    private final ArrayList<Button> recipes = new ArrayList<>();
    public WorkshopScreen(WorkshopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 300, 236); inventoryLabelX = 116; inventoryLabelY = 136;
        lastSelection=menu.data(5);
        page=Math.max(0,lastSelection/PER_PAGE);
    }
    @Override protected void init() {
        super.init(); recipes.clear();
        var lines = addRenderableWidget(Button.builder(Component.literal("Factory lines"), b -> {
            if (working) { working = false; press(WorkshopMenu.RELEASE); }
            var station = io.github.jimbozoomer.jugcraft.Jugcraft.id(JugcraftWorkshop.STATIONS[menu.catalog.station()]);
            minecraft.gui.setScreen(new FactoryScreen(station, menu, () -> minecraft.gui.setScreen(this)));
        }).bounds(leftPos + 206, topPos + 4, 87, 16).build());
        lines.setTooltip(Tooltip.create(Component.literal("Find inputs, compare powered alternatives and plan batches. Manual work pauses while reading.")));
        for (int i=0;i<menu.catalog.entries().size();i++) {
            int index=i;
            var recipe=menu.catalog.entries().get(i).recipe();
            var button=new JobButton(index,recipe);
            recipes.add(addRenderableWidget(button));
        }
        earlier=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;showPage();})
                .bounds(leftPos+8,topPos+166,24,16).build());
        later=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;showPage();})
                .bounds(leftPos+89,topPos+166,24,16).build());
        showPage();
        work = addRenderableWidget(Button.builder(Component.translatable("screen.jugcraft.workshop.work"), b -> {
            working = !working;
            press(working ? WorkshopMenu.PULSE : WorkshopMenu.RELEASE);
        })
            .bounds(leftPos + 8, topPos + 188, 105, 20).build());
        work.visible = menu.catalog.station() == 0 || airStation();
        cancel = addRenderableWidget(Button.builder(Component.translatable("screen.jugcraft.workshop.cancel"), b -> { working = false; press(WorkshopMenu.RELEASE); press(WorkshopMenu.CANCEL); })
            .bounds(leftPos + 8, topPos + 211, 105, 16).build());
    }
    private void press(int id) { if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    @Override public void removed() { working = false; press(WorkshopMenu.RELEASE); super.removed(); }
    @Override protected void containerTick() {
        super.containerTick();
        int selected = menu.data(5);
        work.visible = menu.catalog.station() == 0 || selected >= 0 && selected < menu.catalog.entries().size()
            && menu.catalog.entries().get(selected).recipe().highHeat();
        if (!work.visible && working) { working = false; press(WorkshopMenu.RELEASE); }
        if (working) press(WorkshopMenu.PULSE);
        if (selected!=lastSelection) {
            lastSelection=selected;
            page=selected/PER_PAGE;
        }
        showPage();
        cancel.active = menu.busy();
        work.setMessage(Component.translatable("screen.jugcraft.workshop." + (airStation() ? (working ? "stop_pumping" : "pump") : (working ? "working" : "work"))));
    }
    private int pages() { return Math.max(1,Math.ceilDiv(recipes.size(),PER_PAGE)); }
    private void showPage() {
        page=Math.clamp(page,0,pages()-1);
        earlier.visible=later.visible=pages()>1;
        earlier.active=page>0;
        later.active=page+1<pages();
        for(int i=0;i<recipes.size();i++) {
            recipes.get(i).visible=i/PER_PAGE==page;
            recipes.get(i).active=!menu.busy() && i!=menu.data(5);
        }
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy!=0 && mx>=leftPos+6 && mx<leftPos+115 && my>=topPos+22 && my<topPos+184 && pages()>1) {
            page+=dy<0?1:-1;
            showPage();
            return true;
        }
        return super.mouseScrolled(mx,my,dx,dy);
    }
    private final class JobButton extends Button {
        private final int index;
        private final net.minecraft.world.item.ItemStack icon;
        private final String label;
        JobButton(int i,WorkshopRecipe recipe) {
            super(WorkshopScreen.this.leftPos+8,WorkshopScreen.this.topPos+24+(i%PER_PAGE)*17,105,16,
                    recipe.result().create().getHoverName(),unused->WorkshopScreen.this.press(WorkshopMenu.SELECT+i),DEFAULT_NARRATION);
            index=i;
            icon=recipe.result().create();
            String name=getMessage().getString();
            if(name.startsWith("Unfired "))name="Raw "+name.substring(8);
            if(casting() && name.startsWith("Steel "))name=name.substring(6);
            label=BookArt.fit(font,name,82);
            var hint=icon.getHoverName().copy().append(" ×"+icon.getCount()+"   /   "+(recipe.time()/20.0)+" s");
            for(var part:recipe.parts())part.ingredient().items().findFirst().ifPresent(item->
                hint.append("\n"+part.count()+" × ").append(new net.minecraft.world.item.ItemStack(item).getHoverName()));
            if(!recipe.toolStack().isEmpty())hint.append("\nKeep ").append(recipe.toolStack().getHoverName());
            if(pressStation())hint.append("\n16 KE/t through the left socket");
            if(recipe.heated())hint.append(recipe.highHeat()?"\nFuel and bellows":"\nHeating fuel");
            setTooltip(Tooltip.create(hint));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
            boolean selected=index==menu.data(5);
            int x=getX(),y=getY();
            g.fill(x,y,x+105,y+16,selected?0xFF566456:isHoveredOrFocused()?0xFF474F51:0xFF343B3E);
            if(selected)g.fill(x,y,x+2,y+16,GOLD);
            if(isFocused())g.outline(x,y,105,16,GOLD);
            g.item(icon,x+3,y);
            g.text(font,label,x+21,y+4,selected?GOLD:active?0xFFF5EADB:0xFFBAB4A8,false);
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        extractBackground(g, mx, my, delta); super.extractRenderState(g, mx, my, delta); extractTooltip(g, mx, my);
    }
    private void preview(GuiGraphicsExtractor g,net.minecraft.world.item.ItemStack stack,int x,int y,int mx,int my) {
        g.item(stack,x,y);
        g.itemDecorations(font,stack,x,y);
        if(mx>=x && mx<x+16 && my>=y && my<y+16)g.setTooltipForNextFrame(font,stack,mx,my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF191E22);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFE3D6BB);
        g.fill(x + 5, y + 21, x + 114, y + 184, 0xFF252C31);
        g.fill(x+119,y+21,x+293,y+74,0xFFCEBFA3);
        g.fill(x+119,y+21,x+293,y+22,0xFFA27543);
        g.fill(x+119,y+134,x+290,y+135,0xFFAE976D);
        if(pages()>1){String label=(page+1)+" / "+pages();g.text(font,label,x+60-font.width(label)/2,y+170,GOLD,false);}
        if(casting() && recipes.size()<=3) {
            String[] steps={"CASTING SETUP","Back to foundry","at ground level.","Fit lining + mould.","Aim bellows inward.","Pump or drive shaft."};
            for(int i=0;i<steps.length;i++)g.text(font,steps[i],x+13,y+87+i*12,i==0?GOLD:0xFFE4DDD0,false);
        }
        for (var slot : menu.slots) if (slot.isActive()) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF594B3D);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF897F70);
        }
        int width = 138 * menu.data(0) / Math.max(1, menu.data(1));
        g.fill(x + 132, y + 116, x + 270, y + 120, 0xFF594B3D);
        g.fill(x + 132, y + 116, x + 132 + width, y + 120, 0xFFBE702F);
        int index = menu.data(5);
        if (index >= 0 && index < menu.catalog.entries().size()) {
            var r = menu.catalog.entries().get(index).recipe();
            for (int i = 0; i < r.parts().size(); i++) {
                var part = r.parts().get(i);
                var item = part.ingredient().items().findFirst();
                if (item.isPresent()) {
                    var stack = new net.minecraft.world.item.ItemStack(item.get(), part.count());
                    preview(g,stack,x+132+i*20,y+34,mx,my);
                }
            }
            preview(g,r.result().create(),x+252,y+34,mx,my);
            var tool=r.toolStack();
            if (!tool.isEmpty()) preview(g,tool,x+212,y+34,mx,my);
            g.text(font,"→",x+237,y+39,INK,false);
            if(pressStation()) {
                String[] help={"SHAFT INPUT","Drive the brass socket","on the lower left."};
                for(int i=0;i<help.length;i++)g.text(font,help[i],x+161,y+79+i*10,i==0?0xFF625035:INK,false);
                int drive=menu.data(4)==0?BatchPressEntity.COST:menu.data(8);
                g.fill(x+162,y+109,x+282,y+112,0xFF736754);
                g.fill(x+162,y+109,x+162+120*drive/BatchPressEntity.COST,y+112,0xFF268578);
            }
            if(casting()) {
                String heat=menu.data(4)==0?"Pouring":menu.data(4)==11?"Needs air":"Waiting";
                g.text(font,heat,x+234,y+91,INK,false);
            }
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        int status=menu.data(4);
        var header=Component.translatable(airStation()?"screen.jugcraft.workshop.air."+menu.data(8):"screen.jugcraft.workshop.preview");
        g.text(font,header,127,24,INK,false);
        String time=(menu.data(1)+19)/20+" s";
        g.text(font,time,283-font.width(time),24,INK,false);
        if(!pressStation())g.text(font,Component.translatable("screen.jugcraft.workshop.heat",menu.heat()/20),171,76,INK,false);
        else {
            g.text(font,"Die",132,106,INK,false);
            g.text(font,"16 KE/t",247,79,INK,false);
        }
        String message=Component.translatable("screen.jugcraft.workshop.status."+status).getString();
        g.text(font,BookArt.fit(font,message,169),122,122,status==0?0xFF285440:0xFF773D28,false);
        if(!pressStation())g.text(font,"Fuel",171,106,INK,false);
        if(casting()) {
            g.text(font,"Mould",131,106,INK,false);
            g.text(font,"Lining",206,106,INK,false);
        } else if(menu.catalog.station()==0)g.text(font,"Tool",132,106,INK,false);
        if (menu.catalog.station() == 2) {
            g.text(font, Component.translatable("screen.jugcraft.workshop.insert"), 128, 106, 0xFF453727, false);
            g.text(font, Component.translatable("screen.jugcraft.workshop.lining"), 207, 106, 0xFF453727, false);
            g.text(font, Component.translatable("screen.jugcraft.workshop.vessel"), 249, 106, 0xFF453727, false);
        }
    }
}
