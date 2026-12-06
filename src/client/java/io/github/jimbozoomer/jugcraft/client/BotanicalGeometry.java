package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.io.IOException;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.packs.resources.ResourceManager;

/** Loads the recovered cuboids without changing their authored part names or UVs. */
final class BotanicalGeometry {
    private BotanicalGeometry() {}

    static ModelPart bake(ResourceManager manager, String name) {
        var id = Jugcraft.id("newest_jugtania_models/" + name + ".json");
        try (var reader = manager.getResourceOrThrow(id).openAsReader()) {
            return RecoveredWildlifeModel.bake(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read botanical geometry " + id, e);
        }
    }
}
