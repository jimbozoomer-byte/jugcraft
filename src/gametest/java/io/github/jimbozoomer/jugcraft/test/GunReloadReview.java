package io.github.jimbozoomer.jugcraft.test;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animatable.manager.ContextAwareAnimatableManager;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.GunsClient;
import io.github.jimbozoomer.jugcraft.client.guns.GunAnimations;
import io.github.jimbozoomer.jugcraft.guns.EnergyCellItem;
import io.github.jimbozoomer.jugcraft.guns.GunItem;
import io.github.jimbozoomer.jugcraft.guns.JugcraftGuns;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;

/** Read the animation actually drawn on the held stack before and after a native reload. */
public final class GunReloadReview implements FabricClientGameTest {
    @SuppressWarnings("unchecked")
    private static String clip(Minecraft mc) {
        var stack=mc.player.getMainHandItem();
        if(!(stack.getItem() instanceof GunItem gun))return "";
        AnimatableManager<GunItem> manager=gun.getAnimatableInstanceCache().getManagerForId(GeoItem.getId(stack));
        if(manager instanceof ContextAwareAnimatableManager<?,?> contexts) {
            var view=(ContextAwareAnimatableManager<GunItem,ItemDisplayContext>)contexts;
            var hand=mc.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT
                    ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            manager=view.getManagerForContext(hand);
        }
        var controller=manager.getAnimationControllers().get(GunAnimations.CONTROLLER);
        var point=controller==null ? null : controller.getCurrentAnimationPoint();
        return point==null ? "" : point.animation().name();
    }

    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().create()){
            world.getConnection().waitForChunksRender();
            var host=world.getServer();
            host.runCommand("gamemode survival @p");
            host.runCommand("difficulty peaceful");
            String selected=System.getProperty("jugcraft.reloadReview","");
            var ids=selected.isBlank() ? List.copyOf(JugcraftGuns.GUNS.keySet()) : List.of(selected.split(","));
            var camera=ctx.computeOnClient(mc->mc.options.getCameraType());
            boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
            try {
                ctx.runOnClient(mc->{mc.options.setCameraType(CameraType.FIRST_PERSON);
                    if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
                for(var id:ids){
                    var gun=JugcraftGuns.GUNS.get(id);
                    var spec=gun.spec();
                    int missing=Math.min(spec.capacity(),spec.byShell()?2:1);
                    host.runCommand("clear @p");
                    host.runCommand("item replace entity @p weapon.mainhand with jugcraft:"+id+
                            "[jugcraft:loaded_rounds="+(spec.capacity()-missing)+"]");
                    String ammo=BuiltInRegistries.ITEM.getKey(JugcraftGuns.ammo(spec)).toString();
                    if(JugcraftGuns.charge(gun)>0)ammo+="[jugcraft:energy="+EnergyCellItem.CAPACITY+"L]";
                    host.runCommand("give @p "+ammo+" 4");
                    ctx.waitTicks(30);
                    ctx.getInput().pressKey(opts->GunsClient.reloadKey());
                    boolean sawReload=false,returned=false;
                    int deadline=spec.reloadTicks(missing,JugcraftGuns.loadStep(gun))+95;
                    String shown="";
                    for(int tick=0;tick<deadline;tick+=2){
                        ctx.waitTicks(2);
                        shown=ctx.computeOnClient(GunReloadReview::clip);
                        if(shown.contains("reload"))sawReload=true;
                        if(sawReload && shown.endsWith("idle")
                                && ctx.computeOnClient(mc->GunItem.loaded(mc.player.getMainHandItem())==spec.capacity())){
                            returned=true;
                            break;
                        }
                    }
                    if(!returned)throw new AssertionError(id+" ended on '"+shown+"' with "+
                            ctx.computeOnClient(mc->GunItem.loaded(mc.player.getMainHandItem()))+
                            " rounds. Saw the reload animation: "+sawReload);
                    Jugcraft.LOGGER.info("[reload review] {} returned to {} in the original slot",id,shown);
                }
            }finally{
                ctx.runOnClient(mc->{mc.options.setCameraType(camera);
                    if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();});
            }
        }
    }
}
