package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import io.github.jimbozoomer.jugcraft.krampus.ElfCrew;
import java.util.EnumMap;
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
    private final EnumMap<ElfCrew,Identifier> uniforms=new EnumMap<>(ElfCrew.class);

    static void register() {
        EntityRendererRegistry.register(Krampus.ELF,c->new WinterCourtRenderer(c,"cinder_elf",.69F));
        EntityRendererRegistry.register(Krampus.THIEF,c->new WinterCourtRenderer(c,"bell_thief",.69F));
        EntityRendererRegistry.register(Krampus.KING,c->new WinterCourtRenderer(c,"krampus",1.06F));
        for (var lord:io.github.jimbozoomer.jugcraft.krampus.CourtLord.values()) if (lord.type!=Krampus.KING)
            EntityRendererRegistry.register(lord.type,c->new WinterCourtRenderer(c,lord.id,1f));
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!id.getNamespace().equals("jugcraft") || !id.getPath().startsWith("krampus_")) return;
            String hint="hint.jugcraft.krampus."+id.getPath().substring("krampus_".length());
            if (net.minecraft.client.resources.language.I18n.get(hint).equals(hint)) return;
            var color=stack.getItem() instanceof net.minecraft.world.item.BlockItem
                ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.GRAY;
            lines.add(net.minecraft.network.chat.Component.translatable(hint).withStyle(color));
        });
    }

    private WinterCourtRenderer(EntityRendererProvider.Context c,String name,float size) {
        super(c,new Model(name),size*.53F);
        this.size=size;
        if (name.equals("cinder_elf") || name.equals("bell_thief"))
            for (var crew:ElfCrew.values()) uniforms.put(crew,Jugcraft.id("textures/entity/"+name+"_"+crew.id+".png"));
        texture=Jugcraft.id("textures/entity/"+name+".png");
    }
    static final class State extends LivingEntityRenderState { float attackTime; boolean captain, casting, crowned; ElfCrew crew; }
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(WinterCourt mob,State state,float partial) {
        super.extractRenderState(mob,state,partial);
        state.crew=mob.crew();
        state.captain=mob.isCaptain();
        state.casting=mob.casting();
        state.crowned=mob.crowned();
        state.attackTime=mob.getSwingAnimation(partial);
    }
    @Override public Identifier getTextureLocation(State state){return uniforms.getOrDefault(state.crew,texture);}
    @Override protected void scale(State state,PoseStack pose){pose.scale(size,size,size);}

    static final class Model extends EntityModel<State> {
        private final ModelPart head,left,right,leftArm,rightArm,bell;
        private final ModelPart pennant,crown,key,leftWing,rightWing;
        private final EnumMap<ElfCrew,ModelPart> hats=new EnumMap<>(ElfCrew.class);
        Model(String name) {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(name)));
            var body=root.getChild("body");
            head=body.getChild("head");
            for (var crew:ElfCrew.values()) if (head.hasChild(crew.id)) hats.put(crew,head.getChild(crew.id));
            left=body.getChild("left_leg");
            right=body.getChild("right_leg");
            leftArm=body.getChild("left_arm");
            rightArm=body.getChild("right_arm");
            bell=body.getChild("bell");
            pennant=body.hasChild("standard")?body.getChild("standard"):null;
            crown=head.hasChild("crown")?head.getChild("crown"):null;
            key=body.hasChild("key")?body.getChild("key"):null;
            leftWing=body.hasChild("wing1")?body.getChild("wing1"):null;
            rightWing=body.hasChild("wing-1")?body.getChild("wing-1"):null;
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
            if (s.casting) {
                leftArm.xRot=rightArm.xRot=-2.16f+.08f*Mth.sin(s.ageInTicks*.4f);
                leftArm.zRot=-.45f;
                rightArm.zRot=.45f;
                head.xRot=-.22f;
            }
            if (pennant!=null) {
                pennant.visible=s.captain;
                pennant.zRot=.06f*Mth.sin(s.ageInTicks*.13f)+step*.08f;
            }
            for (var hat:hats.entrySet()) hat.getValue().visible=hat.getKey()==s.crew;
            if (crown!=null) crown.visible=s.crowned;
            if (key!=null) key.zRot=s.ageInTicks*.035f+(s.casting?Mth.sin(s.ageInTicks*.4f)*.4f:0);
            if (leftWing!=null) {
                leftWing.yRot=.28f+.18f*Mth.sin(s.ageInTicks*.24f)+(s.casting?.45f:0);
                rightWing.yRot=-leftWing.yRot;
            }
            bell.zRot=.08F*Mth.sin(s.ageInTicks*.12F)+step*.4F;
        }
    }
}
