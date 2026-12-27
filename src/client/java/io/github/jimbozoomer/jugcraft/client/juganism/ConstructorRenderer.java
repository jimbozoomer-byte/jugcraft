package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.ConstructorEntity;
import io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.client.blueprint.BlueprintPlacementPreview.cube;

/** Only the operator sees a survey. The moving work plane is visible to nearby players. */
public final class ConstructorRenderer implements BlockEntityRenderer<ConstructorEntity, ConstructorRenderer.State> {
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);
    private static BlockPos origin = BlockPos.ZERO;
    private static long expire;
    private static final WeakHashMap<ConstructorEntity, Snapshot> CACHE = new WeakHashMap<>();

    public ConstructorRenderer(BlockEntityRendererProvider.Context context) {}

    public static boolean active(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        return level != null && level == world.get() && pos.equals(origin) && level.getGameTime() < expire;
    }

    public static void toggle(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        if (level == null || active(pos)) { world.clear(); return; }
        origin = pos.immutable();
        world = new WeakReference<>(level);
        expire = level.getGameTime() + 1200;
    }

    // A survey can extend more than a chunk behind the operator. Keep it visible when the base is off camera.
    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            var level = world.get();
            if (level == null) return;
            if (!active(origin) || !level.hasChunkAt(origin)
                    || !(level.getBlockEntity(origin) instanceof ConstructorEntity unit)) {
                world.clear();
                return;
            }
            var camera = context.levelState().cameraRenderState.pos;
            if (!origin.closerToCenterThan(camera, 64)) return;
            var pose = context.poseStack();
            pose.pushPose();
            pose.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
            snapshot(unit, true).draw(pose, context.submitNodeCollector());
            pose.popPose();
        });
    }

    public static final class State extends BlockEntityRenderState {
        @Nullable Snapshot snapshot;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 64; }
    @Override public void extractRenderState(ConstructorEntity unit, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(unit, state, crumbling);
        state.snapshot = unit.layer() < 0 || active(unit.getBlockPos()) ? null : snapshot(unit, false);
    }
    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.snapshot != null) state.snapshot.draw(pose, out);
    }

    private record Cell(BlockPos at, int color) {}
    private record Snapshot(ConstructorPlan plan, long expires, int layer, boolean full, List<Cell> cells,
                            int x, int z, int width, int height, int depth) {
        void draw(PoseStack pose, SubmitNodeCollector out) {
            var ghost = RenderTypes.entityTranslucentEmissive(Jugcraft.id("textures/misc/blueprint_ghost.png"));
            out.submitCustomGeometry(pose, ghost, this::draw);
        }
        void draw(PoseStack.Pose pose, VertexConsumer out) {
            int edge = 0xc84bf7eb;
            if (layer >= 0) cube(pose, out, x, layer + .48f, z, x + width, layer + .52f, z + depth, 0x6535fcc5);
            for (int i = 0; i < 2; i++) {
                float a = i == 0 ? x : x + width - .05f;
                float b = i == 0 ? z : z + depth - .05f;
                for (int j = 0; j < 2; j++) {
                    float y = j == 0 ? .01f : height - .05f;
                    float c = j == 0 ? z : z + depth - .05f;
                    cube(pose, out, a, 0, c, a + .05f, height, c + .05f, edge);
                    cube(pose, out, a, y, z, a + .05f, y + .05f, z + depth, edge);
                    cube(pose, out, x, y, b, x + width, y + .05f, b + .05f, edge);
                }
            }
            for (var cell : cells) {
                var p = cell.at;
                float n = cell.color == BLOCKED ? -.006f : .065f;
                cube(pose, out, p.getX() + n, p.getY() + n, p.getZ() + n,
                        p.getX() + 1 - n, p.getY() + 1 - n, p.getZ() + 1 - n, cell.color);
            }
        }
    }

    private static final int BLOCKED = 0xaff85447;
    private static Snapshot snapshot(ConstructorEntity unit, boolean full) {
        var level = unit.getLevel();
        var plan = unit.plan();
        int layer = unit.layer();
        long now = level.getGameTime();
        var cached = CACHE.get(unit);
        if (cached != null && cached.plan == plan && cached.layer == layer && cached.expires > now && cached.full == full)
            return cached;
        int x0 = 100, z0 = 100, x1 = -100, z1 = -100;
        var cells = new ArrayList<Cell>();
        int sample = Math.max(1, (plan.blocks + 319) / 320), index = 0;
        for (var site : plan.sites) {
            var p = site.offset();
            x0 = Math.min(x0, p.getX());
            z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX());
            z1 = Math.max(z1, p.getZ());
            if ((!full && p.getY() != layer) || cells.size() >= 512) continue;
            var pos = unit.getBlockPos().offset(p);
            if (!level.hasChunkAt(pos)) continue;
            var found = level.getBlockState(pos);
            if (site.matches(found)) continue;
            if (!ConstructorEntity.unobstructed(site, found)) cells.add(new Cell(p, BLOCKED));
            else if (site == plan.sites.getLast()) cells.add(new Cell(p, 0xbfffbb37));
            else if (p.getY() == layer || index++ % sample == 0) cells.add(new Cell(p, 0x4843ddeb));
        }
        var value = new Snapshot(plan, now + (layer < 0 ? 10 : 3), layer, full, cells, x0, z0, x1 - x0 + 1,
                plan.config.height(), z1 - z0 + 1);
        CACHE.put(unit, value);
        return value;
    }
}
