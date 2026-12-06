package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.SideConfig.*;
import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compare all six faces before committing one atomic server-side change. */
public final class ItemLayoutScreen extends Screen implements ScreenKit.Fitted {
    private static final int WIDTH=294, HEIGHT=194;
    private static final int WHITE=0xfff3eddb, DIM=0xffa9bfc4, GOLD=0xffffd17b;
    private final MachineScreen parent;
    private final MachineMenu menu;
    private final EnumMap<Layout,ScreenKit.TextButton> choices=new EnumMap<>(Layout.class);
    private Layout selected=Layout.RIGHT;
    private ScreenKit.TextButton apply,undo;
    private int x,y;

    ItemLayoutScreen(MachineScreen parent) {
        super(Component.literal("Item routing"));
        this.parent=parent;
        menu=parent.getMenu();
    }

    public ScreenRectangle panelArea() { return new ScreenRectangle(x,y,WIDTH,HEIGHT); }
    public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        x=(width-WIDTH)/2;
        y=(height-HEIGHT)/2;
        var theme=MachineScreenThemes.of(menu.kind());
        for (Layout plan:Layout.values()) {
            String label=switch(plan) {
                case RIGHT -> menu.outputOnly()?"Send right":"Left to right";
                case LEFT -> menu.outputOnly()?"Send left":"Right to left";
                case DOWN -> menu.outputOnly()?"Send down":"Top to bottom";
                case ORIGINAL -> "Original faces";
            };
            choices.put(plan,addRenderableWidget(new ScreenKit.TextButton(x+9,y+44+21*plan.ordinal(),95,19,
                    theme,Component.literal(label),b->selected=plan)));
        }
        addRenderableWidget(new ScreenKit.TextButton(x+9,y+HEIGHT-26,95,18,theme,Component.literal("Back"),b->onClose()));
        undo=addRenderableWidget(new ScreenKit.TextButton(x+9,y+128,95,17,theme,Component.literal("Undo layout"),b->{
            if(minecraft.player!=null && minecraft.player.containerMenu==menu && minecraft.gameMode!=null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,MachineMenu.UNDO_LAYOUT);
        }));
        undo.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Restore the faces and push setting from before your last preset here. Further edits or closing the machine end undo.")));
        apply=addRenderableWidget(new ScreenKit.TextButton(x+113,y+HEIGHT-26,WIDTH-122,18,theme,
                Component.literal("Apply layout"),b->{
                    if (minecraft.player!=null && minecraft.player.containerMenu==menu && minecraft.gameMode!=null)
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,selected.button);
                }));
    }

    @Override public void tick() {
        if (minecraft.player==null || minecraft.player.containerMenu!=menu) minecraft.gui.setScreen(null);
    }

    @Override public void onClose() { parent.returnFromWorkshop(); }

    static String name(String key) {
        return key.substring(0,1)+key.substring(1).toLowerCase(Locale.ROOT);
    }

    private void text(GuiGraphicsExtractor g,int u,int v,String value,int colour) {
        g.text(font,value,x+u,y+v,colour,false);
    }

    private void mode(GuiGraphicsExtractor g,int u,int v,Mode m) {
        int colour=switch(m) {
            case INPUT -> 0xff79c6ff;
            case OUTPUT -> 0xffffb65c;
            case BOTH -> 0xff93e4aa;
            case NONE -> DIM;
        };
        text(g,u,v,switch(m){case INPUT -> "In"; case OUTPUT -> "Out"; case BOTH -> "Both"; case NONE -> "Off";},colour);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        super.extractBackground(g,mx,my,dt);
        var current=SideConfig.of(menu.data(MachineBlockEntity.DATA_SIDES));
        var next=selected.preview(current,menu.outputOnly());
        choices.forEach((key,b)->b.setSelected(key==selected));
        undo.active=menu.canUndoLayout();
        apply.active=current.pack()!=next.pack();
        apply.setMessage(Component.literal(apply.active?"Apply layout":"Already in use"));
        g.fill(x,y,x+WIDTH,y+HEIGHT,0xff101c23);
        g.fill(x,y,x+WIDTH,y+2,GOLD);
        text(g,10,11,"Item routing",GOLD);
        text(g,10,26,"Stand facing the front of the machine.",WHITE);
        text(g,115,44,"Face",DIM);
        text(g,161,44,"World",DIM);
        text(g,211,44,"Now",DIM);
        text(g,251,44,"Plan",GOLD);
        for (var face:Face.values()) {
            int v=58+face.ordinal()*12;
            if(face.ordinal()%2==0)g.fill(x+113,y+v-2,x+WIDTH-9,y+v+9,0xff233640);
            text(g,115,v,name(face.name()),WHITE);
            text(g,161,v,name(SideConfig.direction(face,menu.front()).name()),DIM);
            mode(g,211,v,current.mode(face));
            mode(g,251,v,next.mode(face));
        }
        text(g,115,137,"Push results    "+(current.eject()?"On":"Off")+"   >   "+(next.eject()?"On":"Off"),GOLD);
        text(g,10,151,"Power, fluids and redstone keep their settings.",DIM);
    }
}
