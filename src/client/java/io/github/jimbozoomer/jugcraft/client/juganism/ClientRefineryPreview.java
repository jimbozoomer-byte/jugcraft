package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan;
import io.github.jimbozoomer.jugcraft.juganism.RefineryBlock;
import io.github.jimbozoomer.jugcraft.juganism.RefineryLayout;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import static io.github.jimbozoomer.jugcraft.client.blueprint.BlueprintPlacementPreview.cube;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryBlock.Part.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Local placement aid. Once the controller is down the same ghost guides every other part. */
public final class ClientRefineryPreview {
    private ClientRefineryPreview() {}
    private static final int FREE = 0x4953e499, OBSTACLE = 0x9bec5143, MASTER = 0xbaffbd49, HELD = 0xae5adfff;
    private record Cell(BlockPos offset, int color) {}
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);
    private static BlockPos anchor;
    private static Direction front;
    private static List<ConstructorPlan.Site> plan;
    private static List<Cell> cells = List.of();
    private static RefineryBlock held;
    private static long checked;
    private static int layer = -1;
    private static RefineryBlock part(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof RefineryBlock b ? b : null;
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!level.isClientSide() || player.isSpectator() || part(player.getItemInHand(hand)) == null)
                return InteractionResult.PASS;
            var hit = Minecraft.getInstance().hitResult;
            if (hit != null && hit.getType() != HitResult.Type.MISS) return InteractionResult.PASS;
            layer = (layer + 2) % 5 - 1;
            checked = -1;
            player.sendOverlayMessage(Component.literal("Ore Refinery   " + (layer == -1 ? "All layers" : "Layer " + (layer + 1) + " / 4")));
            return InteractionResult.SUCCESS;
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            var mc = Minecraft.getInstance();
            var level = mc.level;
            var player = mc.player;
            if (player == null || level == null || player.isSpectator() || mc.gui.screen() != null) return;
            if (world.get() != level) {
                world = new WeakReference<>(level);
                anchor = null;
                layer = -1;
            }
            var block = part(player.getMainHandItem());
            if (block == null) block = part(player.getOffhandItem());
            if (block == null) return;
            var hit = mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK ? b : null;
            Direction facing = player.getDirection().getOpposite();
            BlockPos origin = anchor;
            if (hit != null && level.getBlockState(hit.getBlockPos()).is(CONTROLLER.block())) origin = hit.getBlockPos();
            if (origin != null && origin.closerToCenterThan(player.position(), 20)
                    && level.hasChunkAt(origin) && level.getBlockState(origin).is(CONTROLLER.block())) {
                facing = level.getBlockState(origin).getValue(HORIZONTAL_FACING);
            } else {
                if (hit == null || block != CONTROLLER.block()) return;
                origin = hit.getBlockPos();
                if (!level.getBlockState(origin).canBeReplaced()) origin = origin.relative(hit.getDirection());
            }
            var now = level.getGameTime();
            if (!origin.equals(anchor) || facing != front || held != block || checked != now) {
                if (front != facing || plan == null) plan = RefineryLayout.plan(facing, 8, false);
                anchor = origin.immutable();
                front = facing;
                checked = now;
                held = block;
                cells = inspect(level);
            }
            if (cells.isEmpty()) return;
            var pose = context.poseStack();
            var camera = context.levelState().cameraRenderState.pos;
            pose.pushPose();
            pose.translate(anchor.getX() - camera.x, anchor.getY() - camera.y, anchor.getZ() - camera.z);
            var snapshot = cells;
            var ghost = RenderTypes.entityTranslucentEmissive(Jugcraft.id("textures/misc/blueprint_ghost.png"));
            context.submitNodeCollector().submitCustomGeometry(pose, ghost, (p, consumer) -> {
                for (var cell : snapshot) {
                    var at = cell.offset;
                    float n = cell.color == OBSTACLE ? -.008f : .075f;
                    cube(p, consumer, at.getX() + n, at.getY() + n, at.getZ() + n,
                            at.getX() + 1 - n, at.getY() + 1 - n, at.getZ() + 1 - n, cell.color);
                }
            });
            pose.popPose();
        });
    }

    private static List<Cell> inspect(ClientLevel level) {
        var result = new ArrayList<Cell>();
        for (int index = 0; index < plan.size(); index++) {
            var site = plan.get(index);
            var offset = site.offset();
            if (layer >= 0 && offset.getY() != layer) continue;
            var pos = anchor.offset(offset);
            if (!level.hasChunkAt(pos)) continue;
            var found = level.getBlockState(pos);
            if (RefineryLayout.allowed(index, site, found)) continue;
            int color = !found.canBeReplaced() || !found.getFluidState().isEmpty() ? OBSTACLE
                    : offset.equals(BlockPos.ZERO) ? MASTER
                    : site.state().is(held) || held == CASING.block() && site.state().is(ACCELERATOR.block()) ? HELD : FREE;
            result.add(new Cell(offset, color));
        }
        return List.copyOf(result);
    }
}
