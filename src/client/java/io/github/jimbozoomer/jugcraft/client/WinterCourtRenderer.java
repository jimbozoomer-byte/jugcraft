package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import io.github.jimbozoomer.jugcraft.krampus.WinterCourt;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class WinterCourtRenderer extends MobRenderer<WinterCourt,WinterCourtRenderer.State,WinterCourtRenderer.Model> {
    private final Identifier texture;
    private final float size;

    static void register() {
        EntityRendererRegistry.register(Krampus.ELF,c->new WinterCourtRenderer(c,"cinder_elf",.69F));
        EntityRendererRegistry.register(Krampus.THIEF,c->new WinterCourtRenderer(c,"bell_thief",.69F));
        EntityRendererRegistry.register(Krampus.KING,c->new WinterCourtRenderer(c,"krampus",1.06F));
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            for (String key : HINTS) if (stack.is(Krampus.item(key))) {
                lines.add(net.minecraft.network.chat.Component.translatable("hint.jugcraft.krampus."+key)
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
                break;
            }
        });
    }

    private static final String[] HINTS={"crossing_bell","winter_seal","rimeheart","midnight_star","stolen_ribbon"};
    private WinterCourtRenderer(EntityRendererProvider.Context c,String name,float size) {
        super(c,new Model(name),size*.53F);
        this.size=size;
        texture=Jugcraft.id("textures/entity/"+name+".png");
    }
    static final class State extends LivingEntityRenderState { float attackTime; }
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(WinterCourt mob,State state,float partial) {
        super.extractRenderState(mob,state,partial);
        state.attackTime=mob.getSwingAnimation(partial);
    }
    @Override public Identifier getTextureLocation(State state){return texture;}
    @Override protected void scale(State state,PoseStack pose){pose.scale(size,size,size);}

    static final class Model extends EntityModel<State> {
        private final ModelPart head,left,right,leftArm,rightArm,bell;
        Model(String name) {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(name)));
            var body=root.getChild("body");
            head=body.getChild("head");
            left=body.getChild("left_leg");
            right=body.getChild("right_leg");
            leftArm=body.getChild("left_arm");
            rightArm=body.getChild("right_arm");
            bell=body.getChild("bell");
        }
        @Override public void setupAnim(State s) {
            super.setupAnim(s);
            float step=Mth.cos(s.walkAnimationPos*.69F)*Math.min(1,s.walkAnimationSpeed);
            head.yRot=Mth.clamp(s.yRot,-55,55)*Mth.DEG_TO_RAD;
            head.xRot=Mth.clamp(s.xRot,-26,26)*Mth.DEG_TO_RAD;
            left.xRot=step*.76F;
            right.xRot=-left.xRot;
            float reach=Mth.sin(s.attackTime*Mth.PI)*1.6F;
            leftArm.xRot=-step*.54F-.18F-reach;
            rightArm.xRot=step*.54F-.18F-reach;
            bell.zRot=.08F*Mth.sin(s.ageInTicks*.12F)+step*.4F;
        }
    }
}
