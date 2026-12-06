package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasGuard;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasGuards;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class ChristmasGuardRenderer extends MobRenderer<ChristmasGuard, ChristmasGuardRenderer.State, ChristmasGuardModel> {
    private final Identifier texture;

    public static void register() {
        EntityRendererRegistry.register(ChristmasGuards.GINGERBREAD_MAN, ctx -> new ChristmasGuardRenderer(ctx, false));
        EntityRendererRegistry.register(ChristmasGuards.TOY_SOLDIER, ctx -> new ChristmasGuardRenderer(ctx, true));
    }

    static final class State extends LivingEntityRenderState {
        float strike;
    }

    private ChristmasGuardRenderer(EntityRendererProvider.Context context, boolean soldier) {
        this(context, soldier ? "toy_soldier_guard" : "gingerbread_man_guard", soldier);
    }

    private ChristmasGuardRenderer(EntityRendererProvider.Context context, String name, boolean soldier) {
        super(context, new ChristmasGuardModel(name, soldier), soldier ? .34F : .38F);
        texture = Jugcraft.id("textures/entity/" + name + ".png");
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(ChristmasGuard guard, State state, float partialTick) {
        super.extractRenderState(guard, state, partialTick);
        state.strike = guard.getSwingAnimation(partialTick);
    }

    @Override protected void scale(State state, PoseStack pose) {
        // Sculpted and painted at 32 texels per block. The sole pivots stay on the ground.
        pose.scale(.5F, .5F, .5F);
    }

    @Override public Identifier getTextureLocation(State state) { return texture; }
}
