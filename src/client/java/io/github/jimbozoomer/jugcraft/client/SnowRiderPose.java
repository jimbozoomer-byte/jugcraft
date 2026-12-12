package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicle;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSled;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSleds;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Measured grip, seat and footrest targets in the rider's own animated model space. */
public final class SnowRiderPose {
    private record Frame(Vector3f hips, Vector3f leftGrip, Vector3f rightGrip,
                         Vector3f leftBoot, Vector3f rightBoot, float torsoPitch, float torsoRoll,
                         boolean leftGripFree, boolean rightGripFree, float armOffset) {}
    private static final RenderStateDataKey<Frame> DATA = RenderStateDataKey.create(() -> "jugcraft:snow_driver");
    private static final float AVATAR_SCALE = .9375F;
    private SnowRiderPose() {}

    public static void extract(LivingEntity entity, ArmedEntityRenderState state, float partial) {
        if (entity instanceof Player rider && rider.getVehicle() instanceof io.github.jimbozoomer.jugcraft.snowmobile.Snowcat cat) {
            float scale=.9375F*rider.getScale(),hip=26.5F;
            float feet=hip-(float)rider.getVehicleAttachmentPoint(cat).y*16;
            Matrix4f local=new Matrix4f().translation(0,1.501F*16+feet/scale,0).scale(-1/scale,-1/scale,1/scale);
            boolean driver=cat.seat(rider)==0;
            float y=driver?31.7F:29,z=driver?-8:-4,turn=driver?cat.steering(partial)*2:0;
            boolean slim=rider instanceof AbstractClientPlayer avatar && avatar.getSkin().model()==PlayerModelType.SLIM;
            state.setData(DATA,new Frame(point(local,0,hip,0),
                    point(local,-4.4F,y+turn,z),point(local,4.4F,y-turn,z),
                    point(local,-3.2F,20.5F,-8),point(local,3.2F,20.5F,-8),.04F,0,
                    canGrip(rider,rider.getMainArm()==HumanoidArm.LEFT?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND),
                    canGrip(rider,rider.getMainArm()==HumanoidArm.RIGHT?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND),
                    slim?.5F:1));
            return;
        }
        if (entity instanceof Player rider && rider.getVehicle() instanceof HillSled sled) {
            extractHillRider(rider, sled, state, partial);
            return;
        }
        if (!(entity instanceof Player rider) || !(rider.getVehicle() instanceof SnowVehicle vehicle)
                || vehicle.getFirstPassenger() != rider) {
            state.setData(DATA, null);
            return;
        }

        boolean bike = vehicle.bike();
        SnowVehiclePose machine = SnowVehiclePose.sample(vehicle, partial);
        Matrix4f chassis = machine.chassisTransform();
        // Convert Gecko rig pixels (+X right, +Y up) to avatar pixels (+X left, +Y down).
        // LivingEntityRenderer translates by -1.501 blocks after applying AvatarRenderer's scale.
        float scale = AVATAR_SCALE * rider.getScale();
        float feetY = vehicle.seatHeightPixels() - (float) rider.getVehicleAttachmentPoint(vehicle).y * 16;
        Matrix4f toAvatar = new Matrix4f().translation(0, 1.501F * 16 + feetY / scale, -vehicle.seatRearPixels() / scale)
                .scale(-1 / scale, -1 / scale, 1 / scale).mul(chassis);
        Matrix4f bars = new Matrix4f(toAvatar);
        float steeringPivot = bike ? -6.6F : -2.4F;
        bars.translate(0, 0, steeringPivot).rotateY(-machine.handlebarYaw()).translate(0, 0, -steeringPivot);

        float speed = Math.abs(vehicle.signedSpeed(partial));
        float load = vehicle.loadTransfer(partial);
        float compression = vehicle.suspension(partial);
        float turn = vehicle.steering(partial) * speed;
        float pitch = ((bike ? 19 : 10) + speed * (bike ? 5 : 8) + load * 5 + compression * 8) * Mth.DEG_TO_RAD
                - machine.chassisPitch();
        float roll = -machine.chassisRoll() - turn * (bike ? .07F : .105F);
        float gripX = bike ? 3.86F : 3.67F, gripY = bike ? 18.86F : 17.28F, gripZ = bike ? -5.77F : -1.87F;
        float bootX = bike ? 3.15F : 4.82F, bootY = bike ? 6.15F : 6.8F, bootZ = bike ? 1.25F : 1.3F;
        boolean slim = rider instanceof AbstractClientPlayer local && local.getSkin().model() == PlayerModelType.SLIM;
        boolean mainFree = canGrip(rider, InteractionHand.MAIN_HAND), offFree = canGrip(rider, InteractionHand.OFF_HAND);
        boolean leftMain = rider.getMainArm() == HumanoidArm.LEFT;
        state.setData(DATA, new Frame(
                point(toAvatar, turn * (bike ? .22F : .85F), vehicle.seatHeightPixels() + compression * .45F, vehicle.seatRearPixels()),
                point(bars, -gripX, gripY, gripZ), point(bars, gripX, gripY, gripZ),
                point(toAvatar, -bootX, bootY, bootZ), point(toAvatar, bootX, bootY, bootZ),
                pitch, roll, leftMain ? mainFree : offFree, leftMain ? offFree : mainFree, slim ? .5F : 1F));
    }

    public static boolean cockpitVisible(Minecraft client, Player rider) {
        return client.getCameraEntity() == rider && client.options.getCameraType().isFirstPerson()
                && !client.gui.hud.isHidden() && !rider.isInvisible() && !rider.isSpectator();
    }

    private static void extractHillRider(Player rider, HillSled sled, ArmedEntityRenderState state, float partial) {
        boolean driver = rider == sled.getFirstPassenger();
        boolean standing = driver && sled.kind() == HillSleds.Kind.KICKSLED;
        float hipHeight = (float)sled.seatHeight(rider) * 16;
        float hipZ = -(float)sled.seatForward(rider) * 16;
        float scale = AVATAR_SCALE * rider.getScale();
        float footBase = hipHeight - (float)rider.getVehicleAttachmentPoint(sled).y * 16;
        Matrix4f local = new Matrix4f().translation(0, 1.501F*16 + footBase/scale, -hipZ/scale)
                .scale(-1/scale, -1/scale, 1/scale);
        float steer = sled.lean(partial);
        float reachY = standing ? 17.3F : hipHeight + 4;
        float reachZ = standing ? 3.5F : hipZ - 7;
        float leftFoot = standing ? hipZ : hipZ - 8.7F;
        float kick = standing ? sled.stroke(partial) : 0;
        boolean towing = driver && sled.isTowed();
        boolean slim = rider instanceof AbstractClientPlayer avatar && avatar.getSkin().model() == PlayerModelType.SLIM;
        state.setData(DATA, new Frame(point(local, -steer*.28F, hipHeight, hipZ),
                point(local, towing ? -2.4F : -4.1F, towing ? hipHeight+12.5F : reachY, towing ? hipZ-4.5F : reachZ),
                point(local, 4.1F, reachY, reachZ),
                point(local, -3.3F, 2, leftFoot), point(local, 3.3F, 2+kick*2.6F, leftFoot+kick*6),
                (standing ? .21F : .10F)+kick*.06F, -steer*.095F,
                canGrip(rider, rider.getMainArm()==HumanoidArm.LEFT ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND),
                canGrip(rider, rider.getMainArm()==HumanoidArm.RIGHT ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND),
                slim ? .5F : 1F));
    }

    public static boolean canGrip(Player rider, InteractionHand hand) {
        if (!rider.getItemInHand(hand).isEmpty() || rider.isUsingItem() || CastPoses.gesturesYield(rider)
                || !WildPlayerAnimations.clip(rider).isEmpty()) return false;
        var other = rider.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        return !other.has(DataComponents.MAP_ID) && !other.has(DataComponents.CHARGED_PROJECTILES)
                && !other.is(Items.BOW) && !other.is(Items.CROSSBOW);
    }

    static boolean grips(HumanoidRenderState state, HumanoidArm arm) {
        Frame frame = state.getData(DATA);
        return frame != null && (arm == HumanoidArm.LEFT ? frame.leftGripFree : frame.rightGripFree)
                && !state.leftArmPose.isTwoHanded() && !state.rightArmPose.isTwoHanded();
    }

    private static Vector3f point(Matrix4f transform, float x, float y, float z) {
        return transform.transformPosition(x, y, z, new Vector3f());
    }

    public static void apply(HumanoidModel<?> model, HumanoidRenderState state) {
        Frame frame = state.getData(DATA);
        if (frame == null) return;
        Vector3f hip = frame.hips;
        float pitch = frame.torsoPitch, roll = frame.torsoRoll;
        float sinP = Mth.sin(pitch), cosP = Mth.cos(pitch), sinR = Mth.sin(roll), cosR = Mth.cos(roll);
        // The body's vanilla origin is the neck. Keep the base of the torso on the moving saddle.
        float neckX = hip.x + 12 * cosP * sinR, neckY = hip.y - 12 * cosP * cosR, neckZ = hip.z - 12 * sinP;
        model.body.setPos(neckX, neckY, neckZ);
        model.body.setRotation(pitch, 0, roll);
        model.head.setPos(neckX, neckY, neckZ);
        model.head.zRot = roll * .25F;
        model.head.yRot = 0;
        model.head.xRot = Mth.clamp(state.xRot * Mth.DEG_TO_RAD, -.7F, .75F);
        for (int side = -1; side <= 1; side += 2) {
            ModelPart arm = side > 0 ? model.leftArm : model.rightArm;
            float shoulderX = arm.getInitialPose().x();
            float shoulderY = arm.getInitialPose().y();
            arm.setPos(neckX + shoulderX * cosR - shoulderY * cosP * sinR,
                    neckY + shoulderX * sinR + shoulderY * cosP * cosR, neckZ + shoulderY * sinP);
            if (grips(state, side > 0 ? HumanoidArm.LEFT : HumanoidArm.RIGHT)) {
                fitLimb(arm, side > 0 ? frame.leftGrip : frame.rightGrip, side * frame.armOffset,
                        4, 4.8F, -1, side > 0 ? "left_sleeve" : "right_sleeve");
            }
            ModelPart leg = side > 0 ? model.leftLeg : model.rightLeg;
            leg.setPos(hip.x + side * 2, hip.y, hip.z);
            fitLimb(leg, side > 0 ? frame.leftBoot : frame.rightBoot, 0,
                    6, 6, 1, side > 0 ? "left_pants" : "right_pants");
        }
    }

    /** Two-link IK. The elbow folds toward the controls; the knee projects toward the nose. */
    private static void fitLimb(ModelPart limb, Vector3f target, float centerX, float upper, float lower,
                                int bendDirection, String garment) {
        float dx = target.x - limb.x - centerX, dy = target.y - limb.y, dz = target.z - limb.z;
        float vertical = (float) Math.hypot(dx, dy);
        float cosine = (vertical * vertical + dz * dz - upper * upper - lower * lower) / (2 * upper * lower);
        float bend = bendDirection * (float) Math.acos(Mth.clamp(cosine, -.96F, .998F));
        float aim = (float) (Math.atan2(dz, vertical) - Math.atan2(lower * Math.sin(bend), upper + lower * Math.cos(bend)));
        limb.setRotation(aim, 0, (float) -Math.atan2(dx, dy));
        ((SnowRiderJoint.Part) (Object) limb).jugcraft$setSnowBend(upper, bend);
        if (limb.hasChild(garment)) {
            ((SnowRiderJoint.Part) (Object) limb.getChild(garment)).jugcraft$setSnowBend(upper, bend);
        }
    }

}
