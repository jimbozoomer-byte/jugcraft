package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.MekaArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;

public final class ClientMekaArrowRenderer extends ArrowRenderer<MekaArrow, ArrowRenderState> {
    public ClientMekaArrowRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public ArrowRenderState createRenderState() { return new ArrowRenderState(); }
    @Override protected Identifier getTextureLocation(ArrowRenderState state) {
        return Jugcraft.id("textures/entity/juganism/meka_arrow.png");
    }
}
