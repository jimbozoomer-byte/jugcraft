package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.MekaGun;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Each rifle has at most one live beam. The server decides where the ray ends. */
public final class ClientMekaBeam {
    private ClientMekaBeam() {}

    private record Flash(Level level, MekaGun.Pulse shot, long until) {}
    private static final Map<Integer, Flash> BEAMS = new HashMap<>();

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MekaGun.Pulse.TYPE, (pulse, context) -> {
            var level = context.player().level();
            BEAMS.put(pulse.shooter(), new Flash(level, pulse, level.getGameTime() + 5));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!BEAMS.isEmpty())
                BEAMS.values().removeIf(f -> mc.level != f.level || f.level.getGameTime() >= f.until);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
            if (BEAMS.isEmpty()) return;
            var mc = Minecraft.getInstance();
            if (mc.player == null) return;
            var eye = ctx.levelState().cameraRenderState.pos;
            float width = mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
            for (var flash : BEAMS.values()) {
                if (mc.level != flash.level) continue;
                var shot = flash.shot;
                Vec3 end = shot.end().subtract(eye);
                var from = shot.shooter() == mc.player.getId() && mc.options.getCameraType().isFirstPerson()
                        ? muzzle(mc) : shot.start().subtract(eye);
                if (end.distanceToSqr(from) < .001) continue;
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.lines(), (pose, out) -> {
                    var normal = end.subtract(from).normalize();
                    line(pose, out, from, end, normal, 0x7540df92, width * 3.8F);
                    line(pose, out, from, end, normal, 0xff97ffcd, width * 1.15F);
                });
            }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Jugcraft.id("meka_heat"), (g, dt) -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden()) return;
            var stack = mc.player.getMainHandItem();
            if (!(stack.getItem() instanceof MekaGun)) return;
            int heat = MekaGun.heat(stack, mc.player.level().getGameTime());
            if (heat == 0) return;
            int x = 6, y = g.guiHeight() - 41;
            int color = heat >= 90 ? 0xffff765a : heat >= 65 ? 0xffffcc66 : 0xff7aefb5;
            g.fill(x, y, x + 60, y + 22, 0xd411191c);
            g.text(mc.font, "Heat " + heat + "%", x + 4, y + 4, color, false);
            g.fill(x + 4, y + 15, x + 56, y + 18, 0xff495455);
            g.fill(x + 4, y + 15, x + 4 + 52 * heat / 100, y + 18, color);
        });
    }

    private static Vec3 muzzle(Minecraft mc) {
        var front = mc.player.getLookAngle();
        var up = mc.player.getUpVector(1F);
        double side = mc.player.getMainArm() == HumanoidArm.RIGHT ? .25 : -.25;
        return front.scale(.98).add(front.cross(up).scale(side)).add(up.scale(-.26));
    }

    private static void line(PoseStack.Pose pose, VertexConsumer out, Vec3 from, Vec3 end, Vec3 n, int color, float width) {
        out.addVertex(pose, (float)from.x, (float)from.y, (float)from.z).setColor(color)
                .setNormal(pose, (float)n.x, (float)n.y, (float)n.z).setLineWidth(width);
        out.addVertex(pose, (float)end.x, (float)end.y, (float)end.z).setColor(color)
                .setNormal(pose, (float)n.x, (float)n.y, (float)n.z).setLineWidth(width);
    }
}
