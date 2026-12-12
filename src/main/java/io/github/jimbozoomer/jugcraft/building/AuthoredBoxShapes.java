package io.github.jimbozoomer.jugcraft.building;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Compiles ordered model cuboids once across the material and colour variants in a catalog. */
public final class AuthoredBoxShapes {
    private static final ScopedValue<AuthoredBoxShapes> REGISTRATION = ScopedValue.newInstance();
    private final Map<JsonArray, VoxelShape> meshes = new HashMap<>();

    private final Map<VoxelShape, VoxelShape> outlines = new IdentityHashMap<>();

    private AuthoredBoxShapes() {}

    /** Release all JSON keys when registration finishes, including when a catalog fails to load. */
    public static void duringRegistration(Runnable register) {
        ScopedValue.where(REGISTRATION, new AuthoredBoxShapes()).run(register);
    }

    public static AuthoredBoxShapes forBlock() {
        return REGISTRATION.isBound() ? REGISTRATION.get() : new AuthoredBoxShapes();
    }

    /** Supplied coordinate arrays are immutable after parsing. Their contents, including box order, form the key. */
    public VoxelShape get(JsonArray boxes) {
        return meshes.computeIfAbsent(boxes, AuthoredBoxShapes::compile);
    }

    /** Share the precomputed traces across identical coloured sections during registration. */
    public VoxelShape withCachedOutline(JsonArray boxes) {
        return outlines.computeIfAbsent(get(boxes), CachedOutlineShape::new);
    }

    private static VoxelShape compile(JsonArray boxes) {
        VoxelShape shape = Shapes.empty();
        for (JsonElement element : boxes) {
            JsonArray box = element.getAsJsonArray();
            VoxelShape cuboid = Block.box(box.get(0).getAsDouble(), box.get(1).getAsDouble(), box.get(2).getAsDouble(),
                    box.get(3).getAsDouble(), box.get(4).getAsDouble(), box.get(5).getAsDouble());
            shape = Shapes.joinUnoptimized(shape, cuboid, BooleanOp.OR);
        }
        return shape.optimize();
    }
}
