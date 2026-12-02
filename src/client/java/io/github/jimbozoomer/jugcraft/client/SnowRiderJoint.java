package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import org.joml.Vector3fc;

/** A UV-preserving elbow or knee for a vanilla cuboid. Local to the four limbs of a snow driver. */
public final class SnowRiderJoint {
    public interface Part {
        void jugcraft$setSnowBend(float pivot, float angle);
        void jugcraft$clearSnowBend();
    }

    private final List<Polygon> faces = new ArrayList<>();
    private final float pivot;
    public float angle;

    public SnowRiderJoint(List<Cube> cubes, float pivot) {
        this.pivot = pivot;
        for (Cube cube : cubes) {
            for (Polygon polygon : cube.polygons) splitAtJoint(polygon);
        }
    }

    // Cut each crossing side at the hinge. Both halves share the same middle vertices
    // (positions and interpolated UVs), keeping striped sleeves and armor trims continuous.
    private void splitAtJoint(Polygon polygon) {
        Vertex[] corners = polygon.vertices();
        for (int i = 0; i < 4; i++) {
            Vertex a = corners[i], b = corners[(i + 1) & 3];
            if (a.y() >= pivot || b.y() <= pivot) continue;
            Vertex c = corners[(i + 2) & 3], d = corners[(i + 3) & 3];
            Vertex ab = cut(a, b);
            Vertex dc = cut(d, c);
            faces.add(new Polygon(new Vertex[]{a, ab, dc, d}, polygon.normal()));
            faces.add(new Polygon(new Vertex[]{ab, b, c, dc}, polygon.normal()));
            return;
        }
        faces.add(polygon);
    }

    private Vertex cut(Vertex a, Vertex b) {
        float t = (pivot - a.y()) / (b.y() - a.y());
        return new Vertex(a.x() + t * (b.x() - a.x()), pivot, a.z() + t * (b.z() - a.z()),
                a.u() + t * (b.u() - a.u()), a.v() + t * (b.v() - a.v()));
    }

    public void draw(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
        float sin = (float) Math.sin(angle), cos = (float) Math.cos(angle);
        float midSin = (float) Math.sin(angle * .5F), midCos = (float) Math.cos(angle * .5F);
        for (Polygon face : faces) {
            Vector3fc n = face.normal();
            for (Vertex v : face.vertices()) {
                float dy = v.y() - pivot;
                float s = dy > 0 ? sin : dy < 0 ? 0 : midSin;
                float c = dy > 0 ? cos : dy < 0 ? 1 : midCos;
                float y = pivot + dy * c - v.z() * s;
                float z = dy * s + v.z() * c;
                out.addVertex(pose, v.worldX(), y / 16, z / 16)
                        .setColor(color).setUv(v.u(), v.v()).setOverlay(overlay).setLight(light)
                        .setNormal(pose, n.x(), n.y() * c - n.z() * s, n.y() * s + n.z() * c);
            }
        }
    }
}
