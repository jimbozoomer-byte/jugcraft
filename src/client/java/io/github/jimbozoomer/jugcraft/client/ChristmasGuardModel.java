package io.github.jimbozoomer.jugcraft.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A clockwork parade step for the soldier and a softer, shield-first waddle for the cookie. */
final class ChristmasGuardModel extends EntityModel<ChristmasGuardRenderer.State> {
    private final boolean soldier;
    private final ModelPart body, head, leftArm, rightArm, leftForearm, rightForearm;
    private final ModelPart leftLeg, rightLeg, leftShin, rightShin;

    ChristmasGuardModel(String name, boolean soldier) {
        super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(name)));
        this.soldier = soldier;
        body = root.getChild("body");
        head = body.getChild("head");
        leftArm = body.getChild("left_arm");
        rightArm = body.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        leftLeg = body.getChild("left_leg");
        rightLeg = body.getChild("right_leg");
        leftShin = leftLeg.getChild("left_shin");
        rightShin = rightLeg.getChild("right_shin");
    }

    @Override public void setupAnim(ChristmasGuardRenderer.State state) {
        super.setupAnim(state);
        float phase = state.walkAnimationPos * (soldier ? .64F : .76F);
        float speed = Math.min(1, state.walkAnimationSpeed);
        float step = Mth.cos(phase) * speed;
        float lift = Mth.sin(phase) * speed;
        float strike = Mth.sin(state.strike * Mth.PI);
        float idle = Mth.sin(.076F * state.ageInTicks);
        head.yRot = Mth.clamp(state.yRot, -55, 55) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(state.xRot, -30, 30) * Mth.DEG_TO_RAD;
        leftLeg.xRot = step * (soldier ? .84F : .62F);
        rightLeg.xRot = -leftLeg.xRot;
        leftShin.xRot = Math.max(0, -lift) * (soldier ? .57F : .36F);
        rightShin.xRot = Math.max(0, lift) * (soldier ? .57F : .36F);
        body.y -= Math.abs(lift) * (soldier ? .48F : .70F);
        leftArm.xRot = -step * (soldier ? .77F : .33F);
        rightArm.xRot = step * (soldier ? .77F : .55F);
        rightArm.xRot -= 1.9F * strike;
        rightArm.yRot += .27F * strike;
        rightForearm.xRot = -.16F - .45F * strike;
        body.yRot = -.22F * strike;
        if (soldier) {
            // The lacquered joints have a firm stop, even when the guard is turning.
            leftForearm.xRot = -.17F;
            head.zRot += .014F * idle;
        } else {
            body.zRot = step * .048F;
            leftForearm.xRot = -.29F - strike * .30F;
            leftArm.yRot -= .18F * strike;
            leftArm.zRot -= .028F * idle;
            head.zRot -= body.zRot * .46F;
        }
    }
}
