package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.Reindeer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class ReindeerRenderer extends MobRenderer<Reindeer, ReindeerRenderer.State, ReindeerModel> {
    private static final Identifier WOODLAND = coat("woodland");
    private static final Identifier RUSSET = coat("russet");
    private static final Identifier WOODLAND_RED = coat("woodland_red_nose");
    private static final Identifier RUSSET_RED = coat("russet_red_nose");

    static class State extends LivingEntityRenderState {
        boolean russet;
        boolean redNose;
        boolean flying;
    }

    public ReindeerRenderer(EntityRendererProvider.Context context) {
        super(context, new ReindeerModel(), 0.52F);
    }

    private static Identifier coat(String name) {
        return Jugcraft.id("textures/entity/reindeer/" + name + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Reindeer deer, State state, float partialTick) {
        super.extractRenderState(deer, state, partialTick);
        state.russet = deer.isRusset();
        state.redNose = deer.hasRedNose();
    }

    @Override
    protected void scale(State state, PoseStack pose) {
        if (state.isBaby) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    @Override
    public Identifier getTextureLocation(State state) {
        if (state.russet) {
            return state.redNose ? RUSSET_RED : RUSSET;
        }
        return state.redNose ? WOODLAND_RED : WOODLAND;
    }
}
