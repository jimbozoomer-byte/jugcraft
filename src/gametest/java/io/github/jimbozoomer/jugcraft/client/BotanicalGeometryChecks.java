package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Client-side regression for the resource paths used by the pixie and its sibling renderers. */
public final class BotanicalGeometryChecks {
    private BotanicalGeometryChecks() {}

    public static void verify(Minecraft client) {
        var resources = client.getResourceManager();
        var parts = Map.of(
                "avatar_model", "left_arm",
                "bellows_model", "funnel",
                "botanical_brewery_model", "plate",
                "cloak_model", "sideL",
                "corporea_index_block_entity_renderer", "cube",
                "gaia_pylon_model", "shardrft",
                "hourglass_model", "sand_top",
                "mana_pylon_model", "shardrf",
                "natura_pylon_model", "shardlbb",
                "teru_teru_bozu_model", "happy_face");
        parts.forEach((name, part) -> {
            if (!BotanicalGeometry.bake(resources, name).hasChild(part)) {
                throw new AssertionError("Missing original " + part + " in " + name);
            }
        });

        var root = BotanicalGeometry.bake(resources, "pixie_model");
        var model = new BotanicalPixieRenderer.Model(root);
        var state = new LivingEntityRenderState();
        model.setupAnim(state);
        float initial = root.getChild("leftWingT").yRot;
        state.ageInTicks = (float) (Math.PI / 1.7);
        model.setupAnim(state);
        float left = root.getChild("leftWingT").yRot;
        float right = root.getChild("rightWingT").yRot;
        if (!(initial > 1 && left < -1 && Math.abs(right + left) < .001F
                && Math.abs(root.getChild("leftWingB").yRot - left / 2) < .001F
                && Math.abs(root.getChild("rightWingB").yRot - right / 2) < .001F)) {
            throw new AssertionError("Pixie wings lost their original opposing motion");
        }
        for (var texture : List.of("pixie", "pixie_halloween")) {
            var id = Jugcraft.id("textures/newest/jugtania/model/" + texture + ".png");
            if (resources.getResource(id).isEmpty()) throw new AssertionError("Missing " + id);
        }
    }
}
