package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import java.lang.ref.WeakReference;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import static io.github.jimbozoomer.jugcraft.client.blueprint.BlueprintPlacementPreview.cube;

/** A local preview expires on world change or after one minute. No scan data is sent to other players. */
public final class ClientEngineeringPreview {
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);
    private static BlockPos origin = BlockPos.ZERO;
    private static long expire;
    private ClientEngineeringPreview() {}

    static boolean active(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        return level != null && level == world.get() && pos.equals(origin) && level.getGameTime() < expire;
    }

    static void toggle(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        if (level == null || active(pos)) { world.clear(); return; }
        origin = pos.immutable();
        world = new WeakReference<>(level);
        expire = level.getGameTime() + 1200;
    }

    public static void register() {
        var ghost = RenderTypes.entityTranslucentEmissive(Jugcraft.id("textures/misc/blueprint_ghost.png"));
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            var level = world.get();
            if (level == null) return;
            if (!active(origin) || !level.hasChunkAt(origin) || !level.getBlockState(origin).is(Juganism.upgradeController)) {
                world.clear();
                return;
            }
            var camera = context.levelState().cameraRenderState.pos;
            if (!origin.closerToCenterThan(camera, 64)) return;
            var pose = context.poseStack();
            pose.pushPose();
            pose.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
            context.submitNodeCollector().submitCustomGeometry(pose, ghost, ClientEngineeringPreview::range);
            pose.popPose();
        });
    }

    private static void range(PoseStack.Pose pose, VertexConsumer out) {
        float lo = -8, hi = 9;
        int edge = 0xc54ff5df, belt = 0xccffd472;
        for (int i = 0; i < 2; i++) {
            float a = i == 0 ? lo : hi - .06f;
            cube(pose, out, a, .03f, lo, a + .06f, .09f, hi, belt);
            cube(pose, out, lo, .03f, a, hi, .09f, a + .06f, belt);
            for (int j = 0; j < 2; j++) {
                float b = j == 0 ? lo : hi - .06f;
                cube(pose, out, lo, a, b, hi, a + .06f, b + .06f, edge);
                cube(pose, out, a, lo, b, a + .06f, hi, b + .06f, edge);
                cube(pose, out, a, b, lo, a + .06f, b + .06f, hi, edge);
            }
        }
    }
}
