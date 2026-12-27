package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.guns.JugcraftGuns;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Native inventory views of the entire registered collection for the artist's comparison. */
public final class GunArtReview implements FabricClientGameTest {
    private static final int COLS=4,ROWS=4;
    private static final class Sheet extends Screen {
        private final List<ItemStack> items;
        private final int page;
        Sheet(List<ItemStack> items,int page){super(Component.literal("Jugcraft collection"));this.items=items;this.page=page;}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xff33363a);
            int cw=width/COLS,ch=height/ROWS;
            for(int n=0;n<COLS*ROWS;n++){
                int i=page*COLS*ROWS+n;
                if(i>=items.size())break;
                int x=n%COLS*cw,y=n/COLS*ch;
                g.fill(x+1,y+1,x+cw-1,y+ch-1,0xff505458);
                var stack=items.get(i);
                float scale=Math.min((cw-12)/22f,(ch-16)/20f);
                g.pose().pushMatrix();
                g.pose().translate(x+cw/2f-8*scale,y+(ch-12)/2f-8*scale);
                g.pose().scale(scale,scale);
                g.item(stack,0,0);
                g.pose().popMatrix();
                String label=stack.getHoverName().getString();
                g.text(font,label,x+(cw-font.width(label))/2,y+ch-11,0xfff1ebda,false);
            }
        }
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().create()){
            world.getConnection().waitForChunksRender();
            var items=JugcraftGuns.GUNS.values().stream().map(ItemStack::new).toList();
            if(items.isEmpty())throw new AssertionError("Gun registry is empty");
            for(int page=0;page*COLS*ROWS<items.size();page++){
                int current=page;
                ctx.runOnClient(mc->mc.gui.setScreen(new Sheet(items,current)));
                ctx.waitTicks(15);
                ctx.takeScreenshot("collection_"+(page+1));
            }
            ctx.runOnClient(mc->mc.gui.setScreen(null));
        }
    }
}
