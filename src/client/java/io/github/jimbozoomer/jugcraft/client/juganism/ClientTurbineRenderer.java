package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SteamBlock;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two removable blade rows per shaft. Animation uses level time and one running flag. */
public final class ClientTurbineRenderer implements BlockEntityRenderer<SteamBlock.Shaft, ClientTurbineRenderer.State> {
    private final ModelPart wheel;

    private ClientTurbineRenderer() {
        var mesh = new MeshDefinition();
        var arm = CubeListBuilder.create().texOffs(0, 9).addBox(-1, 0, -4, 2, 1, 3)
                .texOffs(0, 0).addBox(-1.5f, 0, -8, 3, 1, 4);
        for (int i = 0; i < 4; i++)
            mesh.getRoot().addOrReplaceChild("blade" + i, arm,
                    PartPose.offsetAndRotation(0, 0, 0, 0, i * (float)Math.PI / 2, .418879F));
        wheel = LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }
    public static void register() {
        BlockEntityRenderers.register(Juganism.turbineRotorType, ignored -> new ClientTurbineRenderer());
    }
    static final class State extends BlockEntityRenderState { int blades; float angle; }
    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 64; }

    @Override public void extractRenderState(SteamBlock.Shaft shaft, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(shaft, state, crumbling);
        var block = shaft.getBlockState();
        state.blades = block.getValue(SteamBlock.Rotor.BLADES);
        state.angle = shaft.getBlockPos().getY() * 9;
        if (shaft.getLevel() != null && block.getValue(BlockStateProperties.LIT))
            state.angle += (shaft.getLevel().getGameTime() % 40 + delta) * 9;
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.blades == 0) return;
        var surface = RenderTypes.entityCutout(Jugcraft.id("textures/entity/juganism/turbine.png"));
        poses.pushPose();
        poses.translate(.5, .23, .5);
        poses.rotateDegrees(Axis.YP, state.angle);
        poses.scale(2.7f, 1.3f, 2.7f);
        for (int i = 0; i < state.blades; i++) {
            out.order(0).submitModelPart(wheel, poses, surface, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            poses.translate(0, .38, 0);
            poses.rotateDegrees(Axis.YP, 45);
        }
        poses.popPose();
    }
}
