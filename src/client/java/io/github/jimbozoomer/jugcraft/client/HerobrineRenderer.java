package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.Herobrine;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Draws Herobrine (docs/features/herobrine.md) as the game's own default player, read from the player's installed game
 * rather than copied into Jugcraft, with glowing white eyes on top: the eyes texture (tools/herobrine.py) is clear but
 * for the four eye pixels, and is drawn full-bright, so they shine in the dark.
 */
public class HerobrineRenderer extends HumanoidMobRenderer<Herobrine, TownsfolkRenderer.State, TownsfolkModel> {
	private static final Identifier GRINCH = Jugcraft.id("textures/entity/herobrine_grinch.png");
	private final TownsfolkModel watcher;
	private final GrinchModel grinch = new GrinchModel();

	public HerobrineRenderer(EntityRendererProvider.Context context) {
		super(context, new TownsfolkModel(context.bakeLayer(TownsfolkModel.LAYER)), 0.5F);
		watcher = model;
		RenderType eyes = RenderTypes.eyes(Jugcraft.id("textures/entity/herobrine_eyes.png"));
		RenderType amber = RenderTypes.eyes(Jugcraft.id("textures/entity/herobrine_grinch_eyes.png"));
		addLayer(new RenderLayer<>(this) {
			@Override
			public void submit(PoseStack pose, SubmitNodeCollector collector, int light, TownsfolkRenderer.State state,
			                   float yRot, float xRot) {
				collector.order(1).submitModel(getParentModel(), state, pose,
						GRINCH.equals(state.playerSkin) ? amber : eyes, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			}
		});
	}

	@Override
	public void extractRenderState(Herobrine entity, TownsfolkRenderer.State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.playerSkin = entity.isGrinch() ? GRINCH : null;
	}

	@Override
	protected @Nullable RenderType getRenderType(TownsfolkRenderer.State state, boolean visible, boolean translucent, boolean outline) {
		model = GRINCH.equals(state.playerSkin) ? grinch : watcher;
		return super.getRenderType(state, visible, translucent, outline);
	}

	@Override
	public TownsfolkRenderer.State createRenderState() {
		return new TownsfolkRenderer.State();
	}

	@Override
	public Identifier getTextureLocation(TownsfolkRenderer.State state) {
		return state.playerSkin != null ? state.playerSkin : DefaultPlayerSkin.getDefaultTexture();
	}
}
