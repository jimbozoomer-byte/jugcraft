package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicle;
import org.joml.Matrix4f;

/**
 * Shared rider and chassis attitude in radians. Positive angles turn the bars right,
 * lift the nose and lean the rider right respectively. Drop is downward in model pixels.
 * The physical chassis pivot is (0, 8, 2) in the authored nose-negative-Z rig.
 */
public record SnowVehiclePose(float handlebarYaw, float chassisPitch, float chassisRoll, float chassisDrop) {
    private static final float DEG = (float) (Math.PI / 180);

    /** Operates in Gecko's render space in pixels, where authored X is mirrored. */
    public Matrix4f chassisTransform() {
        return new Matrix4f().translation(0, 8 - chassisDrop, 2)
                .rotateZ(-chassisRoll).rotateX(chassisPitch).translate(0, -8, -2);
    }

    public static SnowVehiclePose sample(SnowVehicle machine, float partialTick) {
        boolean bike = machine.bike();
        float steer = machine.steering(partialTick);
        float speed = Math.abs(machine.signedSpeed(partialTick));
        float transfer = machine.loadTransfer(partialTick);
        float compress = machine.suspension(partialTick);
        float turnLoad = steer * speed;
        return new SnowVehiclePose(
                steer * (bike ? 23 : 20) * DEG,
                (transfer * (bike ? 4.5F : 3.5F) - compress * (bike ? 2.1F : 1.5F)) * DEG,
                turnLoad * (bike ? 11 : -3.5F) * DEG,
                compress * (bike ? 1.25F : 1.5F) + Math.abs(turnLoad) * .12F);
    }
}
