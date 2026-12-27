package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.MarketSkiff;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.AbstractBoatRenderer;
import net.minecraft.client.renderer.entity.state.BoatRenderState;

final class MarketSkiffRenderer {
    static void register() {
        EntityRendererRegistry.register(MarketSkiff.TYPE,context->new AbstractBoatRenderer(context,
                Jugcraft.id("textures/entity/bell_willow_market_skiff.png")) {
            private final BoatModel hull = new BoatModel(context.bakeLayer(ModelLayers.OAK_CHEST_BOAT));
            @Override protected EntityModel<BoatRenderState> model() { return hull; }
        });
    }
}
