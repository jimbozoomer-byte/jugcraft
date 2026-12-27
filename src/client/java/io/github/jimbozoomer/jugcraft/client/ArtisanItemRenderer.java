package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.furniture.ArtisanFurniture;
import io.github.jimbozoomer.jugcraft.furniture.FurnitureDesign;
import io.github.jimbozoomer.jugcraft.furniture.FurnitureDesign.Part;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The immutable parts also identify the inventory sprite in Minecraft's GUI cache. */
final class ArtisanItemRenderer implements SpecialModelRenderer<List<Part>> {
    private static final List<Part> STOOL=FurnitureDesign.stool().parts();
    // Keep parsing out of the hotbar draw loop. The baked renderer goes away on reload.
    private final Map<String,List<Part>> designs=new LinkedHashMap<>(64,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,List<Part>> eldest) {
            return size()>64;
        }
    };

    static void register() {
        SpecialModelRenderers.ID_MAPPER.put(Jugcraft.id("artisan_furniture"),Unbaked.CODEC);
    }

    private record Unbaked() implements SpecialModelRenderer.Unbaked<List<Part>> {
        static final MapCodec<Unbaked> CODEC=MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public SpecialModelRenderer<List<Part>> bake(SpecialModelRenderer.BakingContext context){
            return new ArtisanItemRenderer();
        }
    }

    @Override public synchronized List<Part> extractArgument(ItemStack stack) {
        var text=stack.get(ArtisanFurniture.DESIGN);
        if (text==null || text.length()>FurnitureDesign.MAX_TEXT) return STOOL;
        return designs.computeIfAbsent(text,key->FurnitureDesign.safe(key).parts());
    }

    @Override public void submit(List<Part> parts,PoseStack pose,SubmitNodeCollector out,
                                 int light,int overlay,boolean foil,int outline) {
        DesignedFurnitureRenderer.draw(parts,pose,out,light,overlay);
    }

    @Override public void getExtents(Consumer<Vector3fc> result) {
        result.accept(new Vector3f(0,0,0));
        result.accept(new Vector3f(1,1,1));
    }
}
