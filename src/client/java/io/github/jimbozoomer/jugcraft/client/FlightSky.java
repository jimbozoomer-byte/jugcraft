package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.*;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Spaceflight;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/** Off-world destinations share one static 24-vertex sky. Faces match tools/wayfarer_sky.py. */
public final class FlightSky implements AutoCloseable {
    private static final Identifier HIGH = Jugcraft.id("textures/environment/wayfarer_orbit.png");
    private static final Identifier BELT = Jugcraft.id("textures/environment/wayfarer_belt.png");
    private static final Identifier LOW = Jugcraft.id("textures/environment/wayfarer_moon.png");
    private static final Identifier RED = Jugcraft.id("textures/environment/wayfarer_mars.png");
    private static final Identifier VENUS = Jugcraft.id("textures/environment/wayfarer_venus.png");
    private final GpuBuffer vertices;

    public static Identifier texture(Level level) {
        if (level.dimension().equals(Spaceflight.VENUS)) return VENUS;
        if (level.dimension().equals(Spaceflight.BELT)) return BELT;
        if (level.dimension().equals(Spaceflight.MARS)) return RED;
        return level.dimension().equals(Spaceflight.ORBIT) ? HIGH : level.dimension().equals(Spaceflight.MOON) ? LOW : null;
    }

    public FlightSky() {
        try (var bytes = ByteBufferBuilder.exactlySized(24*DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            var b = new BufferBuilder(bytes,PrimitiveTopology.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            float quarter = (float)Math.PI/2;
            var faces = new Matrix4f[]{new Matrix4f(),new Matrix4f().rotationX(quarter),
                    new Matrix4f().rotationX(-quarter),new Matrix4f().rotationX(2*quarter),
                    new Matrix4f().rotationZ(quarter),new Matrix4f().rotationZ(-quarter)};
            for (int i=0;i<6;i++) {
                var p=faces[i];
                float u=(i%3)/3f, v=(i/3)/2f, right=u+1/3f, bottom=v+.5f;
                b.addVertex(p,-100,-100,-100).setUv(u,v).setColor(-1);
                b.addVertex(p,-100,-100,100).setUv(u,bottom).setColor(-1);
                b.addVertex(p,100,-100,100).setUv(right,bottom).setColor(-1);
                b.addVertex(p,100,-100,-100).setUv(right,v).setColor(-1);
            }
            try (var mesh=b.buildOrThrow()) {
                vertices=RenderSystem.getDevice().createBuffer(()->"Wayfarer sky",40,mesh.vertexBuffer());
            }
        }
    }

    public void render(RenderTarget target,GpuBufferSlice fog,Identifier id) {
        RenderSystem.setShaderFog(fog);
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        var index=indices.getBuffer(36);
        var texture=Minecraft.getInstance().getTextureManager().getTexture(id);
        try (var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Wayfarer sky",
                target.getColorTextureView(),Optional.empty(),target.getDepthTextureView(),OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.END_SKY));
            pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(
                    new Matrix4f(RenderSystem.getModelViewMatrixCopy())));
            pass.setUniform("Sampler0",texture.getTextureView(),texture.getSampler());
            pass.setVertexBuffer(0,vertices.slice());
            pass.setIndexBuffer(index,indices.type());
            pass.drawIndexed(36,1,0,0,0);
        }
    }

    @Override public void close() { vertices.close(); }
}
