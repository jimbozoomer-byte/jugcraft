package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/** Rigid pieces of the cathedral, baked in their own pivot space on the first visit.
 * No level, player, buffer or GPU handle is retained across worlds and resource reloads. */
final class WorkshopMesh {
    private final Vector3f point=new Vector3f();
    private float[] coordinates=new float[5*512];
    private int[] colors=new int[512];
    private int count;

    void add(PoseStack.Pose pose,float x,float y,float z,float u,float v,int color){
        if(count==colors.length){
            coordinates=Arrays.copyOf(coordinates,coordinates.length*2);
            colors=Arrays.copyOf(colors,colors.length*2);
        }
        pose.pose().transformPosition(x,y,z,point);
        int k=count*5;
        coordinates[k]=point.x;
        coordinates[k+1]=point.y;
        coordinates[k+2]=point.z;
        coordinates[k+3]=u;
        coordinates[k+4]=v;
        colors[count++]=color;
    }

    void render(PoseStack.Pose pose,VertexConsumer out){
        // Painted light stays above the nave as the gears turn. Rotating a shared normal
        // with the teeth would pulse the whole wheel from bright to dark every revolution.
        for(int i=0,k=0;i<count;i++,k+=5){
            out.addVertex(pose,coordinates[k],coordinates[k+1],coordinates[k+2])
                    .setColor(colors[i]).setUv(coordinates[k+3],coordinates[k+4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(0,.85F,.52F);
        }
    }
}
