package io.github.jimbozoomer.jugcraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.client.SnowRiderJoint;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
public abstract class SnowRiderJointMixin implements SnowRiderJoint.Part {
    @Shadow @Final private List<ModelPart.Cube> cubes;
    @Shadow @Final private Map<String, ModelPart> children;
    @Unique private SnowRiderJoint jugcraft$snowJoint;

    @Override
    public void jugcraft$setSnowBend(float pivot, float angle) {
        if (jugcraft$snowJoint == null) jugcraft$snowJoint = new SnowRiderJoint(cubes, pivot);
        jugcraft$snowJoint.angle = angle;
    }

    @Inject(method = "resetPose", at = @At("HEAD"))
    private void jugcraft$releaseSnowBend(CallbackInfo ci) {
        jugcraft$clearSnowBend();
    }

    @Override
    public void jugcraft$clearSnowBend() {
        if (jugcraft$snowJoint == null || jugcraft$snowJoint.angle == 0) return;
        jugcraft$snowJoint.angle = 0;
        // First-person skin rendering resets only the arm. Release its sleeve too.
        for (ModelPart child : children.values()) ((SnowRiderJoint.Part) (Object) child).jugcraft$clearSnowBend();
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void jugcraft$drawSnowBend(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color, CallbackInfo ci) {
        if (jugcraft$snowJoint == null || jugcraft$snowJoint.angle == 0) return;
        jugcraft$snowJoint.draw(pose, out, light, overlay, color);
        ci.cancel();
    }
}
