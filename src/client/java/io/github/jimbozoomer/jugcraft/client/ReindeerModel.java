package io.github.jimbozoomer.jugcraft.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Native multipart caribou. Its antlers turn with the skull and each hock flexes on the return stride. */
final class ReindeerModel extends EntityModel<ReindeerRenderer.State> {
    private final ModelPart torso;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart leftEar;
    private final ModelPart rightEar;
    private final ModelPart leftRack;
    private final ModelPart rightRack;
    private final ModelPart[] legs;
    private final ModelPart[] shins;

    ReindeerModel() {
        super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("reindeer")));
        torso = root.getChild("body");
        neck = torso.getChild("neck");
        head = neck.getChild("head");
        tail = torso.getChild("tail");
        leftEar = head.getChild("ear_1");
        rightEar = head.getChild("ear_-1");
        leftRack = head.getChild("rack_1");
        rightRack = head.getChild("rack_-1");

        String[] names = {"fore_1", "fore_-1", "hind_1", "hind_-1"};
        legs = new ModelPart[names.length];
        shins = new ModelPart[names.length];
        for (int i = 0; i < names.length; i++) {
            legs[i] = root.getChild(names[i]);
            shins[i] = legs[i].getChild(names[i] + "_shin");
        }
    }

    @Override
    public void setupAnim(ReindeerRenderer.State state) {
        super.setupAnim(state);
        leftRack.visible = !state.isBaby;
        rightRack.visible = !state.isBaby;

        float speed = Math.min(1.0F, state.walkAnimationSpeed);
        float step = state.walkAnimationPos * 0.66F;
        float idle = state.ageInTicks * 0.085F;
        for (int i = 0; i < legs.length; i++) {
            boolean hind = i >= 2;
            float phase = step + (i == 1 || i == 2 ? Mth.PI : 0.0F) + (hind ? -0.23F : 0.0F);
            if (state.flying) {
                // Paired bounds with the front knees folded and the hind legs trailing.
                phase = step + (i % 2) * .49F;
                legs[i].xRot = (hind ? .68F : -.68F) + Mth.cos(phase) * .44F;
                shins[i].xRot = (hind ? -.49F : .92F) + Mth.sin(phase) * .31F;
                continue;
            }
            legs[i].xRot = Mth.cos(phase) * speed * (hind ? 0.72F : 0.81F);
            float recovery = Math.max(0.0F, Mth.sin(phase));
            shins[i].xRot = recovery * speed * (hind ? -0.51F : 0.47F);
        }
        float rise = Mth.cos(step * 2.0F) * speed;
        torso.y += rise * 0.26F + Mth.sin(idle) * 0.065F;
        float lookYaw = Mth.clamp(state.yRot, -65.0F, 65.0F) * Mth.DEG_TO_RAD;
        float lookPitch = Mth.clamp(state.xRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        neck.yRot += lookYaw * 0.42F;
        head.yRot += lookYaw * 0.58F;
        neck.xRot += lookPitch * 0.35F + rise * 0.032F;
        head.xRot += lookPitch * 0.65F - rise * 0.016F;
        tail.xRot += Mth.sin(idle * 1.25F) * 0.036F + rise * 0.065F;
        // One ear swivels on a different beat from the other while the animal listens.
        leftEar.yRot += Mth.sin(idle * 0.64F) * 0.11F;
        rightEar.yRot += Mth.sin(idle * 0.79F + 2.20F) * 0.13F;
        if (state.isBaby) {
            head.xScale = 1.18F;
            head.yScale = 1.18F;
            head.zScale = 1.12F;
        }
    }
}
