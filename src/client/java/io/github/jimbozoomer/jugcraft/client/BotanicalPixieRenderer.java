package io.github.jimbozoomer.jugcraft.client;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.botany.BotanicalPixie;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
public final class BotanicalPixieRenderer extends MobRenderer<BotanicalPixie,LivingEntityRenderState,BotanicalPixieRenderer.Model> {
    public BotanicalPixieRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(BotanicalGeometry.bake(context.getResourceManager(), "pixie_model")), .15F);
    }
    @Override public LivingEntityRenderState createRenderState(){return new LivingEntityRenderState();}
    @Override public Identifier getTextureLocation(LivingEntityRenderState s){return Jugcraft.id("textures/newest/jugtania/model/pixie"+(java.time.LocalDate.now().getMonthValue()==10?"_halloween":"")+".png");}
    public static final class Model extends EntityModel<LivingEntityRenderState>{
        private final ModelPart rig;Model(ModelPart root){super(root);rig=root;}
        @Override public void setupAnim(LivingEntityRenderState s){super.setupAnim(s);float angle=(float)(Math.cos(s.ageInTicks*1.7)*Math.PI);rig.getChild("rightWingT").yRot=-angle*.5F;rig.getChild("leftWingT").yRot=angle*.5F;rig.getChild("rightWingB").yRot=-angle*.25F;rig.getChild("leftWingB").yRot=angle*.25F;}
    }
}
