package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.impl.client.render.TrinketRenderLayer;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.wings.OwnerWings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.phase.TranslucentFeatureRenderPhase;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

/** Exercises the renderer factories Trinkets instantiates for every living renderer in a loaded world. */
public final class WingRenderChecks {
    private WingRenderChecks() {}

    public static void verify(Minecraft mc) {
        var body = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        var idle = new RemotePlayer(mc.level, mc.player.getGameProfile());
        var moving = new RemotePlayer(mc.level, mc.player.getGameProfile());
        var idleSlot = TrinketsApi.getAttachment(idle).getSlotAccess("chest/wings", 0);
        var movingSlot = TrinketsApi.getAttachment(moving).getSlotAccess("chest/wings", 0);
        check(idleSlot != null && movingSlot != null, "Missing skyweave slots on test players");
        var visible = new LivingEntityRenderState();
        var sizes = Map.of("flandres", 90, "discords", 21, "zanzas", 6, "light", 10, "leather", 28, "feathered", 14);
        Map<String, Model<?>> rigs = new HashMap<>();
        check(OwnerWings.ITEMS.size() == 83, "Expected 83 original skins");
        OwnerWings.ITEMS.forEach((name, item) -> {
            var factory = TrinketRenderLayer.RENDERERS.get(item);
            var renderer = factory.apply(null);
            check(renderer == factory.apply(null), name + " creates a new renderer per entity type");
            var kind = switch (name) {
                case "flandres_wings" -> "flandres";
                case "discords_wings" -> "discords";
                case "zanzas_wings" -> "zanzas";
                default -> name.endsWith("light_wings") ? "light" :
                        name.endsWith("dragon_wings") || name.endsWith("mechanical_leather_wings") ? "leather" : "feathered";
            };
            var idlePasses = new Passes();
            renderer.submit(new ItemStack(item), idleSlot, body, new PoseStack(), idlePasses, 12345, visible, 0, 0);
            check(idlePasses.calls.size() == 2, name + " must draw both skin sheets");
            for (int index = 0; index < 2; index++) {
                var texture = Jugcraft.id("textures/newest/skyweave/entity/icarus/wings/" + name + (index == 0 ? ".png" : "_2.png"));
                var pass = idlePasses.calls.get(index);
                check(pass.order == index && pass.type == RenderTypes.entityCutout(texture)
                        && mc.getResourceManager().getResource(texture).isPresent(), "Wrong wing pass for " + texture);
                check(pass.model == idlePasses.calls.getFirst().model, name + " duplicated its model between passes");
            }
            var first = idlePasses.calls.getFirst();
            var previous = rigs.putIfAbsent(kind, first.model);
            if (previous != null) {
                check(previous == first.model, name + " allocated another copy of " + kind);
                return;
            }
            int[] cubes = {0};
            first.model.root().visit(new PoseStack(), (pose, path, index, cube) -> cubes[0]++);
            check(cubes[0] == sizes.get(kind), kind + " geometry has " + cubes[0] + " cubes");

            moving.stopFallFlying();
            moving.setPose(Pose.CROUCHING);
            var crouch = new Passes();
            renderer.submit(new ItemStack(item), movingSlot, body, new PoseStack(), crouch, 12345, visible, 0, 0);
            moving.setPose(Pose.STANDING);
            moving.startFallFlying();
            moving.setDeltaMovement(0, -1, 0);
            moving.zza = 1;
            var glide = new Passes();
            renderer.submit(new ItemStack(item), movingSlot, body, new PoseStack(), glide, 12345, visible, 0, 0);
            // Consume out of order, as the render queue does when several wearers share a rig.
            pose(glide.calls.getLast(), 1.4F, -.15F, 0, -1, kind, true);
            pose(first, .5F, -.5F, 0, -1, kind, false);
            pose(crouch.calls.getLast(), .8F, -.5F, .09F, 0, kind, false);
            pose(idlePasses.calls.getLast(), .5F, -.5F, 0, -1, kind, false);
        });
        check(rigs.keySet().equals(sizes.keySet()), "Missing wing rig " + rigs.keySet());
    }

    private static void pose(Pass pass, float pitch, float roll, float yaw, float height, String kind, boolean flying) {
        pass.apply.run();
        for (int sign : new int[]{1, -1}) {
            String side = sign > 0 ? "leftWing" : "rightWing";
            var wing = pass.model.root().getChild(side);
            check(near(wing.x, sign * 7) && near(wing.y, height) && near(wing.xRot, pitch)
                    && near(wing.yRot, sign * yaw) && near(wing.zRot, sign * roll), "Incorrect " + kind + " pose for " + side);
            if (!kind.equals("light") && !kind.equals("zanzas")) {
                float joint = wing.getChild(side + "01").getChild(side + "02").getChild(side + "03").xRot;
                double angle = kind.equals("flandres") ? (flying ? 45 : -50) : (flying ? -32.5 : -60);
                check(near(joint, (float) Math.toRadians(angle)), "Incorrect " + kind + " outer wing joint");
            }
        }
    }

    private record Pass(int order, Model<?> model, RenderType type, Runnable apply) {}

    private static final class Passes extends SubmitNodeStorage {
        final List<Pass> calls = new ArrayList<>();
        @Override public SubmitNodeCollection order(int order) {
            return new SubmitNodeCollection(false, new TranslucentFeatureRenderPhase()) {
                @Override public <S> void submitModel(Model<? super S> model, S state, PoseStack pose,
                        RenderType type, int light, int overlay, int color, UvMapping uv, int outline) {
                    check(light == 12345 && overlay == OverlayTexture.NO_OVERLAY && color == -1 && uv == null
                            && outline == 0 && near(pose.last().pose().m32(), .125F), "Wing body attachment or draw properties changed");
                    calls.add(new Pass(order, model, type, () -> model.setupAnim(state)));
                }
            };
        }
    }

    private static boolean near(float value, float expected) { return Math.abs(value - expected) < 1e-5F; }
    private static void check(boolean pass, String message) { if (!pass) throw new AssertionError(message); }
}
