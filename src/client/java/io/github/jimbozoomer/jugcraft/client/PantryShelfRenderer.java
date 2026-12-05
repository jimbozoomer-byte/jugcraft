package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.agriculture.PantryShelfBlock;
import io.github.jimbozoomer.jugcraft.agriculture.PantryShelfBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.JugcraftAgriculture;
import io.github.jimbozoomer.jugcraft.agriculture.PreserveJarItem;
import java.util.List;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Keep the custom glass and gingham on preserves. Fit ordinary items by their actual baked bounds. */
public class PantryShelfRenderer implements BlockEntityRenderer<PantryShelfBlockEntity, PantryShelfRenderer.State> {
	private static final float TILT = 73;
	private static final double SIN = Math.sin(Math.toRadians(TILT)), COS = Math.cos(Math.toRadians(TILT));
	private static final float[][] SPOTS = {{3.5F, 8.5F, 7.5F}, {8.0F, 8.5F, 7.5F}, {12.5F, 8.5F, 7.5F},
			{3.5F, 1.0F, 7.5F}, {8.0F, 1.0F, 7.5F}, {12.5F, 1.0F, 7.5F}};

	public static final class State extends BlockEntityRenderState {
		final ItemStack[] jars = new ItemStack[SPOTS.length];
		final ItemStackRenderState[] objects = java.util.stream.IntStream.range(0, SPOTS.length)
				.mapToObj(i -> new ItemStackRenderState()).toArray(ItemStackRenderState[]::new);
		Direction facing = Direction.NORTH;
		boolean toolRack;
	}

	private final ItemModelResolver models;

	public PantryShelfRenderer(BlockEntityRendererProvider.Context context) {
		models = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PantryShelfBlockEntity shelf, State state, float partialTick, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(shelf, state, crumbling);
		state.toolRack = shelf.getBlockState().getBlock() instanceof PantryShelfBlock b && b.isToolRack();
		var contents = shelf.contents();
		for (int i = 0; i < SPOTS.length; i++) {
			var item = contents.get(i);
			state.objects[i].clear();
			state.jars[i] = ItemStack.EMPTY;
			if (item.isEmpty()) continue;
			if (item.getItem() instanceof PreserveJarItem || item.is(JugcraftAgriculture.item("mason_jar"))) {
				state.jars[i] = item;
			} else if (shelf.getLevel() != null) {
				models.updateForTopItem(state.objects[i], item, ItemDisplayContext.FIXED, shelf.getLevel(), null, i);
			}
		}
		state.facing = shelf.getBlockState().hasProperty(PantryShelfBlock.FACING) ? shelf.getBlockState().getValue(PantryShelfBlock.FACING)
				: Direction.NORTH;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 0.0F, 0.5F);
		pose.rotateDegrees(Axis.YP, -RockingChairRenderer.yRotation(state.facing));
		pose.translate(-0.5F, 0.0F, -0.5F);
		for (ItemStack jar : state.jars) {
			if (!jar.isEmpty()) {
				PreserveJars.submit(collector, pose, List.of(state.jars), SPOTS, 3.5F, 5.0F, state.lightCoords);
				break;
			}
		}
		for (int i = 0; i < SPOTS.length; i++) {
			float[] at = SPOTS[i];
			var object = state.objects[i];
			if (object.isEmpty()) continue;
			var box = object.getModelBoundingBox();
			// Lean flat tools towards a standing viewer. Fit the rotated bounds to the same slot.
			double h = box.maxY - box.minY, d = box.maxZ - box.minZ;
			boolean tilt = state.toolRack && h < d * .52;
			double height = tilt ? h * COS + d * SIN : h;
			double depth = tilt ? d * COS + h * SIN : d;
			float scale = (float) (1 / Math.max(.01, Math.max((box.maxX - box.minX) / .25,
					Math.max(height / .36, depth / .55))));
			pose.pushPose();
			pose.translate(at[0] / 16, at[1] / 16 + .001F, at[2] / 16);
			pose.rotateDegrees(Axis.YP, 180);
			pose.scale(scale, scale, scale);
			pose.translate(0, height * .5, 0);
			if (tilt) pose.rotateDegrees(Axis.XP, TILT);
			pose.translate(-(box.minX + box.maxX) * .5, -(box.minY + box.maxY) * .5, -(box.minZ + box.maxZ) * .5);
			object.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		pose.popPose();
	}
}
