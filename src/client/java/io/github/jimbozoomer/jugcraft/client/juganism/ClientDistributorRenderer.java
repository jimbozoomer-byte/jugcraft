package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.DistributorEntity;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draw only the visible, open sides. The body is an ordinary baked cube. */
public final class ClientDistributorRenderer implements BlockEntityRenderer<DistributorEntity, ClientDistributorRenderer.State> {
    private static final Identifier[] LAYERS = {texture(""), texture("_input_led"),
            texture("_output_led"), texture("_io_led")};
    private final ModelPart face;

    private static Identifier texture(String suffix) {
        return Jugcraft.id("textures/block/juganism/precision_logistical_distributor_port" + suffix + ".png");
    }

    public ClientDistributorRenderer(BlockEntityRendererProvider.Context context) {
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("port", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8, -8, 0, 16, 16, 0, Set.of(Direction.NORTH)), PartPose.ZERO);
        face = LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    public static final class State extends BlockEntityRenderState {
        final int[] visible = new int[6];
        final Direction[] sides = new Direction[6];
        int count;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 40; }
    @Override public void extractRenderState(DistributorEntity unit, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(unit, state, crumbling);
        state.count = 0;
        var front = unit.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        int ports = unit.ports();
        Vec3 view = camera.subtract(Vec3.atCenterOf(unit.getBlockPos()));
        for (int f = 0; f < 6; f++) {
            int mode = ports >> (2 * f) & 3;
            if (mode == 0) continue;
            var side = DistributorEntity.side(front, f);
            if (view.dot(Vec3.atLowerCornerOf(side.getUnitVec3i())) < .5) continue;
            state.sides[state.count] = side;
            state.visible[state.count++] = mode;
        }
    }

    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        for (int i = 0; i < s.count; i++) {
            pose.pushPose();
            pose.translate(.5, .5, .5);
            var side = s.sides[i];
            if (side == Direction.UP || side == Direction.DOWN)
                pose.rotateDegrees(Axis.XP, side == Direction.UP ? 90 : -90);
            else pose.rotateDegrees(Axis.YP, 180 - side.toYRot());
            pose.translate(0, 0, -.501);
            pose.scale(1, -1, 1);
            out.order(0).submitModelPart(face, pose, RenderTypes.entityCutout(LAYERS[0]),
                    s.lightCoords, OverlayTexture.NO_OVERLAY, null);
            pose.translate(0, 0, -.001);
            out.order(1).submitModelPart(face, pose, RenderTypes.entityCutout(LAYERS[s.visible[i]]),
                    0xF000F0, OverlayTexture.NO_OVERLAY, null);
            pose.popPose();
        }
    }
}
