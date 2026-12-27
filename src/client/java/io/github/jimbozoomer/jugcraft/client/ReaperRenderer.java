package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.grave.Reaper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

final class ReaperRenderer extends MobRenderer<Reaper,ReaperRenderer.State,ReaperRenderer.Robes> {
    private static final Identifier TEXTURE = Jugcraft.id("textures/entity/grim_reaper.png");

    ReaperRenderer(EntityRendererProvider.Context context) {
        super(context, new Robes(), .85F);
    }

    static final class State extends LivingEntityRenderState {
        float time, attention, turn;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return TEXTURE; }
    @Override protected int getBlockLightLevel(Reaper entity, BlockPos pos) {
        return Math.max(12, super.getBlockLightLevel(entity,pos));
    }
    @Override protected AABB getBoundingBoxForCulling(Reaper entity,float partial) {
        return entity.getBoundingBox().inflate(1.5);
    }

    @Override public void extractRenderState(Reaper entity,State state,float partial) {
        super.extractRenderState(entity,state,partial);
        state.time=state.attention=state.turn=0;
        var viewer=Minecraft.getInstance().getCameraEntity();
        if (viewer==null || ConcordanceClientOptions.reducedMotion()) return;
        state.time=state.ageInTicks;
        var delta=viewer.getEyePosition(partial).subtract(entity.getEyePosition());
        float t=Mth.clamp((10-(float)delta.horizontalDistance())/6,0,1);
        state.attention=t*t*(3-2*t);
        state.turn=Mth.clamp((float)Math.atan2(-delta.x,delta.z),-.48F,.48F);
    }

    static final class Robes extends EntityModel<State> {
        private final ModelPart body,head,scribe,glass;
        Robes() {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("grim_reaper")));
            body=root.getChild("body");
            head=body.getChild("head");
            scribe=body.getChild("scribe");
            glass=body.getChild("glass");
        }

        @Override public void setupAnim(State s) {
            super.setupAnim(s);
            float drift=Mth.sin(s.time*.038F);
            body.y+=.52F*drift;
            head.yRot=s.turn;
            head.xRot=.12F+.28F*s.attention+.025F*drift;
            scribe.x+=7*s.attention;
            scribe.y+=5*s.attention;
            scribe.z-=4*s.attention;
            scribe.zRot=.12F*Mth.sin(s.time*.08F)*s.attention;
            glass.y-=1.1F*drift;
            glass.yRot=.06F*Mth.sin(s.time*.021F);
        }
    }
}
