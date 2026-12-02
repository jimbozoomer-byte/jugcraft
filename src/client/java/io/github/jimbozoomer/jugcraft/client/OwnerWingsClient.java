package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.wings.OwnerWings;
import eu.pb4.trinkets.api.client.TrinketRenderer;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;

/** Original six rigs, all 83 paired skins, and source idle/crouch/glide wing poses. */
public final class OwnerWingsClient {
    private OwnerWingsClient(){}
    private static String rig(String name){
        if(name.equals("flandres_wings"))return "flandres";
        if(name.equals("discords_wings"))return "discords";
        if(name.equals("zanzas_wings"))return "zanzas";
        if(name.endsWith("light_wings"))return "light";
        return name.endsWith("dragon_wings")||name.endsWith("mechanical_leather_wings")?"leather":"feathered";
    }
    private static ModelPart model(String kind){return switch(kind){
        case "leather"->OwnerWingMeshes.leather().bakeRoot();case "light"->OwnerWingMeshes.light().bakeRoot();
        case "flandres"->OwnerWingMeshes.flandres().bakeRoot();case "discords"->OwnerWingMeshes.discords().bakeRoot();
        case "zanzas"->OwnerWingMeshes.zanzas().bakeRoot();default->OwnerWingMeshes.feathered().bakeRoot();};}
    public static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(client->{var player=client.player;
            if(player!=null&&client.gui.screen()==null&&!client.isPaused()&&client.options.keyUp.isDown())OwnerWings.boost(player);
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Jugcraft.id("wing_stamina"),(g,delta)->{
            var client=Minecraft.getInstance();var p=client.player;
            if(p==null||client.gui.hud.isHidden()||OwnerWings.worn(p).isEmpty())return;
            int stamina=OwnerWings.stamina(p);if(stamina>=OwnerWings.MAX_STAMINA&&!p.isFallFlying())return;
            int x=g.guiWidth()/2-40,y=g.guiHeight()-65;
            g.fill(x-2,y-2,x+82,y+6,0xC0182638);g.fill(x,y,x+80,y+4,0xFF35475B);
            g.fill(x,y,x+stamina*80/OwnerWings.MAX_STAMINA,y+4,stamina<60?0xFFE8A06B:0xFFB0DEF2);
            g.text(client.font,"Wings",x,y-11,0xFFD9EEFC,false);
        });
        // Trinkets constructs a render layer for every living entity type. All of those layers can
        // use the same skin renderer: the six authored meshes have no atlas or reload-owned data.
        Map<String, WingModel> rigs = new HashMap<>();
        OwnerWings.ITEMS.forEach((name, item) -> {
            String kind = rig(name);
            var first = Jugcraft.id("textures/newest/skyweave/entity/icarus/wings/" + name + ".png");
            var second = Jugcraft.id("textures/newest/skyweave/entity/icarus/wings/" + name + "_2.png");
            TrinketRenderer renderer = (stack, access, source, pose, collector, light, state, yaw, pitch) -> {
                var wearer = access.inventory().getAttachment().getEntity();
                if (!(source instanceof HumanoidModel<?> body) || state.isInvisible || wearer.isSpectator()
                        || io.github.jimbozoomer.jugcraft.concordance.trinket.WornDisplay.hidden(wearer)) return;
                var model = rigs.computeIfAbsent(kind, WingModel::new);
                var frame = WingPose.from(wearer);
                pose.pushPose();
                body.body.translateAndRotate(pose);
                pose.translate(0, 0, .125);
                collector.order(0).submitModel(model, frame, pose, RenderTypes.entityCutout(first),
                        light, OverlayTexture.NO_OVERLAY, -1, null, 0);
                collector.order(1).submitModel(model, frame, pose, RenderTypes.entityCutout(second),
                        light, OverlayTexture.NO_OVERLAY, -1, null, 0);
                pose.popPose();
            };
            TrinketRendererRegistry.registerRenderer(item, context -> renderer);
        });
    }

    /** Capture the wearer at submission; the two texture passes can execute after another wearer submits. */
    private record WingPose(float pitch, float roll, float offset, float yaw, boolean flying) {
        static WingPose from(LivingEntity wearer) {
            boolean flying = wearer.isFallFlying();
            float pitch = .4F, roll = -.5F, offset = -1, yaw = 0;
            float frequency = .125F, amplitude = .1F;
            if (flying) {
                double downward = wearer.getDeltaMovement().normalize().y;
                float t = downward < 0 ? 1 - (float) Math.pow(-downward, 1.5) : 1;
                pitch = t * .35F + (1 - t) * pitch;
                roll = t * -1.6F + (.3F - t) * roll;
                if (wearer.zza > 0) {
                    frequency = .4F;
                    amplitude = 1;
                }
            } else if (wearer.isCrouching()) {
                pitch = .7F;
                offset = 0;
                yaw = .09F;
            }
            pitch += (float) Math.cos(wearer.tickCount * frequency) * amplitude;
            return new WingPose(pitch, roll, offset, yaw, flying);
        }
    }

    private static final class WingModel extends Model<WingPose> {
        private final String kind;
        private final ModelPart left, right;

        WingModel(String kind) {
            super(model(kind), RenderTypes::entityCutout);
            this.kind = kind;
            left = root().getChild("leftWing");
            right = root().getChild("rightWing");
        }

        @Override
        public void setupAnim(WingPose pose) {
            super.setupAnim(pose);
            left.x = 7;
            right.x = -7;
            left.y = right.y = pose.offset;
            left.xRot = right.xRot = pose.pitch;
            left.yRot = pose.yaw;
            right.yRot = -pose.yaw;
            left.zRot = pose.roll;
            right.zRot = -pose.roll;
            if (!kind.equals("light") && !kind.equals("zanzas")) {
                float angle = (float) Math.toRadians(kind.equals("flandres")
                        ? (pose.flying ? 45 : -50) : (pose.flying ? -32.5 : -60));
                left.getChild("leftWing01").getChild("leftWing02").getChild("leftWing03").xRot = angle;
                right.getChild("rightWing01").getChild("rightWing02").getChild("rightWing03").xRot = angle;
            }
        }
    }
}
