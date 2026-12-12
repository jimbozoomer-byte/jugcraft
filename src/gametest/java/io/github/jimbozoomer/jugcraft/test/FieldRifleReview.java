package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.GunsClient;
import io.github.jimbozoomer.jugcraft.guns.GunItem;
import io.github.jimbozoomer.jugcraft.guns.JugcraftGuns;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Player-height views of all ten finishes, including a complete reload followed by another shot. */
public final class FieldRifleReview implements FabricClientGameTest {
    private static final class Finishes extends Screen {
        private final java.util.List<String> names;
        private final int columns;
        Finishes(java.util.List<String> names,int columns){super(Component.literal("Finishes"));this.names=names;this.columns=columns;}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xff363d40);
            for(int i=0;i<names.size();i++){
                var stack=new ItemStack(JugcraftGuns.GUNS.get(names.get(i)));
                int cw=width/columns,ch=height/2,x=i%columns*cw,y=i/columns*ch;
                g.fill(x+2,y+2,x+cw-2,y+ch-2,0xff525b59);
                float scale=Math.min((cw-18)/22f,(ch-24)/18f);
                g.pose().pushMatrix();
                g.pose().translate(x+cw/2f-8*scale,y+(ch-16)/2f-8*scale);
                g.pose().scale(scale,scale);
                g.item(stack,0,0);
                g.pose().popMatrix();
                var label=stack.getHoverName();
                g.text(font,label,x+(cw-font.width(label))/2,y+ch-15,0xfff7eddf,false);
            }
        }
    }

    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().create()){
            world.getConnection().waitForChunksRender();
            var host=world.getServer();
            host.runCommand("gamemode survival @p");
            host.runCommand("time set day");
            host.runCommand("weather clear");
            var before=ctx.computeOnClient(mc->mc.options.getCameraType());
            boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
            try{
                ctx.runOnClient(mc->{mc.options.setCameraType(CameraType.FIRST_PERSON);
                    if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
                var more=FieldRifleGameTests.FRONTIER.stream().map(FieldRifleGameTests.Finish::item).toList();
                var items=new java.util.ArrayList<>(FieldRifleGameTests.EDITIONS);items.addAll(more);
                for(var id:items){
                    var spec=JugcraftGuns.GUNS.get(id).spec();
                    int full=spec.capacity();
                    var ammo=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(JugcraftGuns.ammo(spec));
                    host.runCommand("clear @p");
                    ctx.runOnClient(mc->mc.player.setXRot(0));
                    host.runCommand("item replace entity @p weapon.mainhand with jugcraft:"+id+"[jugcraft:loaded_rounds="+(full-1)+"]");
                    host.runCommand("give @p "+ammo+" 4");
                    ctx.waitTicks(32);
                    ctx.runOnClient(mc->{mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);});
                    ctx.takeScreenshot(id+"_held");
                    ctx.getInput().pressKey(opts->GunsClient.reloadKey());
                    ctx.waitFor(mc->GunItem.loaded(mc.player.getMainHandItem())==full,180);
                    ctx.waitTicks(32);
                    ctx.getInput().pressKey(opts->opts.keyAttack);
                    ctx.waitFor(mc->GunItem.loaded(mc.player.getMainHandItem())<full,55);
                    {
                        ctx.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                        ctx.waitTicks(10);ctx.takeScreenshot(id+"_worn");
                        ctx.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
                    }
                    ctx.getInput().pressKey(opts->opts.keyDrop);
                    ctx.waitFor(mc->mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                            mc.player.getBoundingBox().inflate(8),e->e.getItem().is(JugcraftGuns.GUNS.get(id)))
                            .stream().anyMatch(net.minecraft.world.entity.Entity::onGround),80);
                    ctx.runOnClient(mc->{
                        var drop=mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                                mc.player.getBoundingBox().inflate(8),e->e.getItem().is(JugcraftGuns.GUNS.get(id))).getFirst();
                        mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,drop.position().add(0,.14,0));
                    });
                    ctx.waitTicks(12);ctx.takeScreenshot(id+"_dropped");
                    host.runOnServer(server->{
                        var p=server.getPlayerList().getPlayers().getFirst();
                        p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                                p.getBoundingBox().inflate(8),e->e.getItem().is(JugcraftGuns.GUNS.get(id)))
                                .forEach(net.minecraft.world.entity.Entity::discard);
                    });
                    ctx.waitTicks(5);
                }
                ctx.runOnClient(mc->mc.gui.setScreen(new Finishes(FieldRifleGameTests.EDITIONS,2)));ctx.waitTicks(12);
                ctx.takeScreenshot("four_field_finishes");
                ctx.runOnClient(mc->mc.gui.setScreen(new Finishes(more,3)));ctx.waitTicks(12);
                ctx.takeScreenshot("six_frontier_editions");
            }finally{
                ctx.runOnClient(mc->{mc.gui.setScreen(null);mc.options.setCameraType(before);
                    if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();});
            }
        }
    }
}
