package io.github.jimbozoomer.jugcraft.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.snowmobile.IceSkiff;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

final class IceSkiffRenderer extends GeoEntityRenderer<IceSkiff,IceSkiffRenderer.State> {
    static final class State extends EntityRenderState implements GeoRenderState {
        float steer;
    }
    private IceSkiffRenderer(EntityRendererProvider.Context context, String name) {
        super(context, model(name));
        shadowRadius = .48F;
    }
    static void register() {
        for (var race : IceSkiff.Race.values())
            EntityRendererRegistry.register(race.type(), c -> new IceSkiffRenderer(c, race.id));
        ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> {
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!id.getNamespace().equals("jugcraft")) return;
            switch (id.getPath()) {
                case "ice_race_start", "ice_race_split", "ice_race_signal" ->
                    lines.add(Component.translatable("hint.jugcraft." + id.getPath()).withStyle(ChatFormatting.GRAY));
                case "ice_racing_boat_50cc", "ice_racing_boat_100cc", "ice_racing_boat_150cc" -> {
                    for (var race : IceSkiff.Race.values()) if (stack.is(race.item())) {
                        lines.add(Component.translatable("hint.jugcraft.ice_skiff", race.cc, race.blocksPerSecond)
                            .withStyle(ChatFormatting.AQUA));
                        lines.add(Component.translatable("hint.jugcraft.circuit.how").withStyle(ChatFormatting.GRAY));
                        break;
                    }
                }
            }
        });
    }
    @Override public State createRenderState(IceSkiff boat, Void context) { return new State(); }
    @Override public void captureDefaultRenderState(IceSkiff boat, Void context, State state, float partial) {
        super.captureDefaultRenderState(boat, context, state, partial);
        state.steer = boat.steering(partial);
    }
    @Override public void adjustModelBonesForRender(RenderPassInfo<State> info, BoneSnapshots bones) {
        float angle = info.renderState().steer;
        bones.ifPresent("rudder", bone -> bone.setRotY(-angle * .47F));
        bones.ifPresent("helm", bone -> bone.setRotY(angle * .31F));
    }
    private static GeoModel<IceSkiff> model(String name) {
        var model = Jugcraft.id("entity/" + name);
        var texture = Jugcraft.id("textures/entity/" + name + ".png");
        return new GeoModel<>() {
            @Override public Identifier getModelResource(GeoRenderState state) { return model; }
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
            @Override public Identifier getAnimationResource(IceSkiff boat) { return model; }
        };
    }
}
