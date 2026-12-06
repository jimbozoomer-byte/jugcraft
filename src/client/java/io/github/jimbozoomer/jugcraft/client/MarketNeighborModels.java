package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.MarketNeighbors;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

/** One small rig per resident who actually comes into view. Owned by the renderer and rebuilt on reload. */
final class MarketNeighborModels {
    record Look(TownsfolkModel model, Identifier texture) {}
    private final Map<Integer,Look> baked=new HashMap<>();
    private JsonObject shapes;

    Look get(MarketNeighbors.Neighbor person) {
        return baked.computeIfAbsent(person.slot(),this::bake);
    }

    private Look bake(int slot) {
        if (shapes==null) {
            var file=Jugcraft.id("market_neighbors.json");
            try (var reader=Minecraft.getInstance().getResourceManager().getResourceOrThrow(file).openAsReader()) {
                shapes=JsonParser.parseReader(reader).getAsJsonObject();
            } catch (IOException ex) {
                throw new IllegalStateException("Missing market neighbor models",ex);
            }
        }
        var mesh=TownsfolkModel.classicMesh();
        var pieces=new HashMap<String,CubeListBuilder>();
        for (var row:shapes.getAsJsonArray(Integer.toString(slot))) {
            var box=row.getAsJsonArray();
            var part=pieces.computeIfAbsent(box.get(0).getAsString(),k->CubeListBuilder.create());
            float x=box.get(3).getAsFloat(), y=box.get(4).getAsFloat(), z=box.get(5).getAsFloat();
            float w=box.get(6).getAsFloat(), h=box.get(7).getAsFloat(), d=box.get(8).getAsFloat();
            // The atlas packs whole texels, even for a thin braid tie or wire spectacle frame.
            int a=texels(w), b=texels(h), c=texels(d);
            float dx=(w-a)/2, dy=(h-b)/2, dz=(d-c)/2;
            part.texOffs(box.get(1).getAsInt(),box.get(2).getAsInt())
                .addBox(x+dx,y+dy,z+dz,a,b,c,new CubeDeformation(dx,dy,dz));
        }
        pieces.forEach((bone,boxes)->mesh.getRoot().getChild(bone).addOrReplaceChild("details",boxes,PartPose.ZERO));
        var root=LayerDefinition.create(mesh,128,128).bakeRoot();
        return new Look(new TownsfolkModel(root),Jugcraft.id("textures/entity/market_neighbors/"+slot+".png"));
    }

    private static int texels(float size) {
        return Math.max(1,(int)Math.rint(size));
    }
}
