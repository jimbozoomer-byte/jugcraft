package io.github.jimbozoomer.jugcraft.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSled;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSleds;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

final class HillSledRenderer extends GeoEntityRenderer<HillSled,HillSledRenderer.State> {
    static final class State extends EntityRenderState implements GeoRenderState {
        float steer;
        boolean towing;
    }
    private HillSledRenderer(EntityRendererProvider.Context context, String name) {
        super(context, model(name));
        shadowRadius = .48F;
    }
    static void register() {
        EntityRendererRegistry.register(HillSleds.RUNNER, c -> new HillSledRenderer(c, HillSleds.Kind.RUNNER.id));
        EntityRendererRegistry.register(HillSleds.TOBOGGAN, c -> new HillSledRenderer(c, HillSleds.Kind.TOBOGGAN.id));
        EntityRendererRegistry.register(HillSleds.KICKSLED, c -> new HillSledRenderer(c, HillSleds.Kind.KICKSLED.id));
    }
    @Override public State createRenderState(HillSled sled, Void context) { return new State(); }
    @Override public void captureDefaultRenderState(HillSled sled, Void context, State state, float partial) {
        super.captureDefaultRenderState(sled, context, state, partial);
        state.steer = sled.lean(partial);
        state.towing = sled.isTowed();
    }
    @Override public void adjustModelBonesForRender(RenderPassInfo<State> info, BoneSnapshots bones) {
        bones.ifPresent("bow", bone -> bone.setRotY(-info.renderState().steer * .14F));
        bones.ifPresent("tow_grip", bone -> bone.skipRender(!info.renderState().towing));
    }
    private static GeoModel<HillSled> model(String name) {
        var model = Jugcraft.id("entity/" + name);
        var texture = Jugcraft.id("textures/entity/" + name + ".png");
        return new GeoModel<>() {
            @Override public Identifier getModelResource(GeoRenderState state) { return model; }
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
            @Override public Identifier getAnimationResource(HillSled sled) { return model; }
        };
    }
}

