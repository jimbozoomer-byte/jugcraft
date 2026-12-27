package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.TownRoutine;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A townsperson's body: the same boxes as a player's (classic arms), with the outer layer (hat, jacket, sleeves,
 * trousers) on each part so the town's skins (tools/town_skins.py, in the player skin layout) show hats, hoods, collars
 * and aprons in relief. It moves as any humanoid does, and at their place each resident is posed for what they do there
 * ({@link TownRoutine.Activity}): kneading, counting, tending, sweeping, carrying, lighting lamps, fiddling, keeping
 * watch, preaching, holding forth, chatting, raising a mug, or dozing at the counter. Poses fade out as they walk off.
 */
public class TownsfolkModel extends HumanoidModel<TownsfolkRenderer.State> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Jugcraft.id("townsfolk"), "main");
	/**
	 * The townsfolk's own layer ({@link TownsfolkRenderer}): the same body, with classic and slim arms to choose between
	 * per person, for custom NPCs wearing a player's skin ({@link #createSkinnableLayer()}).
	 */
	public static final ModelLayerLocation SKINNABLE_LAYER = new ModelLayerLocation(Jugcraft.id("townsfolk"), "skinnable");
	/**
	 * How far (pixels) the arms' pivots move, inwards and down, while slim arms show, as vanilla's slim player model
	 * places them: down half a pixel as its slim arms hang, and in half a pixel as it moves the hand for a held item.
	 * The slim arm boxes are offset back out by as much, so they stand exactly where vanilla's do; the arm's pivot, which
	 * the held item, worn layers and the arm's own turning share, is then where vanilla holds a slim hand's item.
	 */
	public static final float SLIM_SHIFT = 0.5F;

	/** The arms' classic and slim versions (null in {@link #createLayer()}, which has classic arms only). */
	private final @Nullable ModelPart rightWide, rightSlim, leftWide, leftSlim;
	/** A named guest's head accessories ({@link GuestBody}); null in {@link #createLayer()}. */
	private final GuestBody.@Nullable Head guestHead;
	/** A named guest's gown or robe flare ({@link GuestBody}); null in {@link #createLayer()}. */
	private final GuestBody.@Nullable Flare guestFlare;

	public TownsfolkModel(ModelPart root) {
		super(root);
		boolean skinnable = rightArm.hasChild("wide");
		rightWide = skinnable ? rightArm.getChild("wide") : null;
		rightSlim = skinnable ? rightArm.getChild("slim") : null;
		leftWide = skinnable ? leftArm.getChild("wide") : null;
		leftSlim = skinnable ? leftArm.getChild("slim") : null;
		guestHead = GuestBody.Head.of(head);
		guestFlare = GuestBody.Flare.of(body);
	}

	public static LayerDefinition createLayer() {
		return LayerDefinition.create(classicMesh(), 64, 64);
	}

	static MeshDefinition classicMesh() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation none = CubeDeformation.NONE;
		CubeDeformation outer = new CubeDeformation(0.25F);
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, none), PartPose.ZERO);
		head.addOrReplaceChild("hat",
				CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, none), PartPose.ZERO);
		body.addOrReplaceChild("jacket",
				CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition rightArm = root.addOrReplaceChild("right_arm",
				CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.offset(-5.0F, 2.0F, 0.0F));
		rightArm.addOrReplaceChild("right_sleeve",
				CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition leftArm = root.addOrReplaceChild("left_arm",
				CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.offset(5.0F, 2.0F, 0.0F));
		leftArm.addOrReplaceChild("left_sleeve",
				CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.offset(-1.9F, 12.0F, 0.0F));
		rightLeg.addOrReplaceChild("right_pants",
				CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.offset(1.9F, 12.0F, 0.0F));
		leftLeg.addOrReplaceChild("left_pants",
				CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		return mesh;
	}

	/**
	 * {@link #createLayer()} with both classic (4 px) and slim (3 px) arms, as a player model has; the classic ones show
	 * unless the state says slim ({@code TownsfolkRenderer.State.slim}), when the arms' pivots move by {@link #SLIM_SHIFT}
	 * and the slim boxes stand where vanilla's slim arms do. Also the named guests' parts ({@link GuestBody}).
	 */
	public static LayerDefinition createSkinnableLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation none = CubeDeformation.NONE;
		CubeDeformation outer = new CubeDeformation(0.25F);
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, none), PartPose.ZERO);
		head.addOrReplaceChild("hat",
				CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, none), PartPose.ZERO);
		body.addOrReplaceChild("jacket",
				CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		GuestBody.addParts(body);
		PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
		rightArm.addOrReplaceChild("wide",
				CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.ZERO)
				.addOrReplaceChild("right_sleeve",
						CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		rightArm.addOrReplaceChild("slim",
				CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, none), PartPose.offset(-SLIM_SHIFT, 0.0F, 0.0F))
				.addOrReplaceChild("right_sleeve",
						CubeListBuilder.create().texOffs(40, 32).addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
		leftArm.addOrReplaceChild("wide",
				CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.ZERO)
				.addOrReplaceChild("left_sleeve",
						CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		leftArm.addOrReplaceChild("slim",
				CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, none), PartPose.offset(SLIM_SHIFT, 0.0F, 0.0F))
				.addOrReplaceChild("left_sleeve",
						CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.offset(-1.9F, 12.0F, 0.0F));
		rightLeg.addOrReplaceChild("right_pants",
				CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, none), PartPose.offset(1.9F, 12.0F, 0.0F));
		leftLeg.addOrReplaceChild("left_pants",
				CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
		GuestBody.addHeadParts(head);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(TownsfolkRenderer.State state) {
		super.setupAnim(state);
        // The shared rig must reset these flags even when two differently dressed citizens alternate.
        body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = !state.parade;
		if (guestHead != null) {
			// The guest a skin belongs to in any outfit (guest_<id> or guest_<id>_<outfit>); none over a player skin.
			guestHead.setup(state.skin, state.playerSkin != null);
		}
		if (guestFlare != null) {
			guestFlare.setup(state.skin, state.playerSkin != null, body, rightLeg, leftLeg);
		}
		if (rightWide != null && rightSlim != null && leftWide != null && leftSlim != null) {
			// Set every frame: one model draws everyone (and every part's pose is reset before each frame's posing).
			rightWide.visible = leftWide.visible = !state.slim;
			rightSlim.visible = leftSlim.visible = state.slim;
			if (state.slim) {
				// Vanilla's slim arms: the item in the hand (ItemInHandLayer, from this arm's pose) no longer sits half a
				// pixel out, and layers drawn on the arm sit on the slim arm, not half a pixel above it.
				rightArm.x += SLIM_SHIFT;
				leftArm.x -= SLIM_SHIFT;
				rightArm.y += SLIM_SHIFT;
				leftArm.y += SLIM_SHIFT;
			}
		}
		if (state.skin.equals("park_mime") && state.walkAnimationSpeed < 0.15F) {
			// Feel for the glass, haul an invisible rope, then bow to the audience.
			float beat = (state.ageInTicks + state.phase * 20.0F) % 240.0F;
			float sway = Mth.sin(beat * 0.12F);
			if (beat < 90) {
				pose(rightArm, 1, -1.55F + sway * .22F, -.4F + sway * .18F, -.12F);
				pose(leftArm, 1, -1.4F - sway * .2F, .4F + sway * .18F, .12F);
				head.yRot = sway * .25F;
			} else if (beat < 188) {
				body.zRot = sway * .12F;
				pose(rightArm, 1, -1.03F + sway * .61F, -.32F, -.05F);
				pose(leftArm, 1, -1.03F - sway * .61F, .32F, .05F);
			} else {
				float bow = Mth.sin((beat - 188) * (float) Math.PI / 52);
				body.xRot = bow * .58F;
				head.xRot = bow * .48F;
				pose(rightArm, 1, -bow * .45F, -.4F, -bow * .45F);
				pose(leftArm, 1, bow * .25F, .3F, bow * .18F);
			}
			return;
		}
		if (state.activity == TownRoutine.Activity.NONE) {
			return;
		}
		// Full pose standing still, none at a walk (the server only says what they do while they stand at their place,
		// but a step can begin before it says they stopped).
		float w = 1.0F - Mth.clamp(state.walkAnimationSpeed * 3.0F, 0.0F, 1.0F);
		float t = state.ageInTicks + state.phase * 20.0F;
		switch (state.activity) {
			case SERVE -> {
				// Offer, give the customer a moment, then indicate the goods to one side.
				float beat = t % 174, offer = hold(beat, 15, 30, 54, 67), point = hold(beat, 74, 85, 100, 113);
				pose(rightArm, w, -.28F - offer * .95F, -.12F - offer * .16F, 0);
				pose(leftArm, w, -.23F - point, .1F - point * .74F, -.04F);
				head.xRot += w * hold(beat, 35, 41, 42, 49) * .16F;
				head.yRot -= w * point * .36F;
			}
			case KNEAD -> {
				// Fold, push with both shoulders, release. Pause after the second press to check the loaf.
				float beat = t % 144;
				float fold = hold(beat, 0, 12, 16, 26) + hold(beat, 41, 50, 54, 64);
				float press = hold(beat, 17, 28, 34, 43) + hold(beat, 55, 66, 75, 87);
				float inspect = hold(beat, 86, 101, 114, 129);
				float work = hold(beat, 0, 13, 81, 97);
				pose(rightArm, w, -.4F - .56F * work - .29F * fold - 1.23F * inspect, -.25F - .16F * fold, -.06F);
				pose(leftArm, w, -.35F - .64F * work - .18F * fold - .63F * inspect, .26F + .19F * fold, .04F);
				lean(w * press * .22F);
				rightArm.z += w * (.9F * fold - press);
				head.xRot = Mth.lerp(w * Math.max(work, inspect), head.xRot, .47F + press * .12F - inspect * .37F);
				head.zRot += w * inspect * .1F;
			}
			case COUNT -> {
				// Three transfers between two piles, then a longer check of the total.
				float beat = t % 137, work = hold(beat, 2, 13, 98, 114);
				float tap = hold(beat, 14, 20, 22, 32) + hold(beat, 35, 41, 43, 53) + hold(beat, 56, 62, 64, 74);
				float read = hold(beat, 74, 83, 96, 106);
				pose(rightArm, w, -.22F - .77F * work + .17F * tap, -.05F - .54F * tap, 0);
				pose(leftArm, w, -.23F - .64F * work - .39F * read, .28F, 0);
				head.xRot = Mth.lerp(w * work, head.xRot, .44F + read * .16F);
				head.yRot = Mth.lerp(w * work, head.yRot, .18F - .4F * tap);
			}
			case TEND -> {
				// Set a stem, spread the leaves with the free hand, lift the next bloom into view.
				float beat = t % 163, reach = hold(beat, 6, 20, 37, 51);
				float spread = hold(beat, 31, 45, 56, 69), lift = hold(beat, 81, 99, 117, 136);
				pose(rightArm, w, -.47F - .49F * reach - 1.22F * lift, -.18F - .2F * reach, -.04F);
				pose(leftArm, w, -.44F - .61F * spread - .17F * reach, .18F - .44F * spread, .03F);
				rightArm.y += w * reach * 1.1F;
				head.xRot = Mth.lerp(w, head.xRot, .28F + .28F * Math.max(reach, spread) - .27F * lift);
				head.yRot = Mth.lerp(w, head.yRot, .08F - .38F * spread + .18F * lift);
				head.zRot -= w * lift * .14F;
			}
			case SWEEP -> {
				float beat = t % 125;
				float push = hold(beat, 7, 23, 26, 37) + hold(beat, 39, 56, 61, 72);
				float work = hold(beat, 0, 12, 69, 85);
				pose(rightArm, w, -.28F - .48F * work, -.35F + push * .54F, 0);
				pose(leftArm, w, -.28F - .56F * work, .24F + push * .54F, 0);
				head.xRot = Mth.lerp(w * work, head.xRot, .38F);
				head.yRot += w * (push - work * .5F) * .43F;
				lean(w * push * .12F);
			}
			case CARRY -> {
				float bob = Mth.sin(t * 0.3F) * 0.04F;
				pose(rightArm, w, -1.15F + bob, -0.18F, 0.0F);
				pose(leftArm, w, -1.15F + bob, 0.18F, 0.0F);
			}
			case LIGHT -> {
				float beat = t % 186, raise = hold(beat, 22, 46, 87, 109);
				pose(rightArm, w, -.39F - raise * 2.24F, -.06F, .09F);
				pose(leftArm, w, -.2F, 0, -.1F);
				head.xRot = Mth.lerp(w * raise, head.xRot, -.48F);
			}
			case PLAY -> {
				pose(leftArm, w, -1.95F, 0.55F, 0.0F);
				pose(rightArm, w, -1.15F, -0.45F + Mth.sin(t * 0.55F) * 0.35F, 0.0F);
				head.xRot = Mth.lerp(w, head.xRot, 0.15F);
				head.zRot = Mth.lerp(w, head.zRot, 0.22F);
			}
			case WATCH -> {
				float beat = t % 240;
				float left = hold(beat, 28, 49, 83, 103), right = hold(beat, 136, 153, 188, 204);
				pose(leftArm, w, .33F, 0, .1F);
				pose(rightArm, w, -.15F, 0, .05F);
				// Respect the current look target even at the extreme of the scan.
				head.yRot = Mth.lerp(w, head.yRot, Mth.clamp(head.yRot + (left - right) * .7F, -1.3F, 1.3F));
				head.xRot -= w * right * .12F;
			}
			case PREACH -> {
				pose(rightArm, w, -0.85F, -0.35F, 0.0F);
				pose(leftArm, w, -0.5F - Math.max(0.0F, Mth.sin(t * 0.05F)) * 1.5F, 0.15F, -0.15F);
				head.xRot = Mth.lerp(w, head.xRot, 0.1F);
			}
			case ADDRESS -> {
				pose(rightArm, w, -1.0F + Mth.sin(t * 0.08F) * 0.35F, 0.0F, 0.45F);
				pose(leftArm, w, -0.25F, 0.0F, -0.55F);
			}
			case CHAT -> {
				float a = Math.max(0.0F, Mth.sin(t * 0.12F)), b = Math.max(0.0F, Mth.sin(t * 0.12F + 2.5F));
				pose(rightArm, w, -0.35F - a * 0.7F, -0.15F, 0.05F);
				pose(leftArm, w, -0.35F - b * 0.6F, 0.15F, -0.05F);
				head.xRot = Mth.lerp(w, head.xRot, head.xRot + Mth.sin(t * 0.09F) * 0.07F);
			}
			case TOAST -> {
				float raise = Math.max(0.0F, Mth.sin(t * 0.06F));
				pose(rightArm, w, -1.35F - raise * 1.4F, -0.1F, 0.1F);
				pose(leftArm, w, -0.3F, 0.15F, -0.05F);
				head.xRot = Mth.lerp(w, head.xRot, -0.2F * raise);
			}
			case DOZE -> {
				pose(rightArm, w, -0.85F, -0.55F, 0.0F);
				pose(leftArm, w, -0.85F, 0.55F, 0.0F);
				head.xRot = Mth.lerp(w, head.xRot, 0.65F + Mth.sin(t * 0.05F) * 0.04F);
			}
			default -> {
			}
		}
	}

	/** Ease into an action, hold it, then ease out. Outside this interval the worker can rest. */
	private static float hold(float t, float start, float in, float out, float end) {
		if (t <= start || t >= end) return 0;
		if (t >= in && t <= out) return 1;
		float u = t < in ? (t - start) / (in - start) : (end - t) / (end - out);
		return u * u * (3 - 2 * u);
	}

	/** Tilt about the hips. Move neck and shoulders with the torso so the sleeves stay attached. */
	private void lean(float angle) {
		float shift = 12 * Mth.sin(angle);
		body.xRot += angle;
		body.z -= shift;
		head.z -= shift;
		leftArm.z -= shift * .84F;
		rightArm.z -= shift * .84F;
	}

	/** Moves a limb from its walking pose towards a held one by {@code w}. */
	private static void pose(ModelPart part, float w, float x, float y, float z) {
		part.xRot = Mth.lerp(w, part.xRot, x);
		part.yRot = Mth.lerp(w, part.yRot, y);
		part.zRot = Mth.lerp(w, part.zRot, z);
	}
}
