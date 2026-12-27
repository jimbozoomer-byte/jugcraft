package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.furniture.*;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class DesignedFurnitureRenderer implements BlockEntityRenderer<DesignedFurnitureEntity,DesignedFurnitureRenderer.State> {
    private static final Identifier[] TEXTURES=Stream.of("oak_planks","spruce_planks","birch_planks","iron_block",
            "white_wool","glass","stone","purple_wool")
            .map(name->Identifier.withDefaultNamespace("textures/block/"+name+".png")).toArray(Identifier[]::new);
    private static final Direction[] NORMALS={Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST,Direction.UP,Direction.DOWN};
    // Unit box corners in texture order. Flat panels have only the first two faces.
    private static final int[][][] FACES={
            {{0,0,0},{0,1,0},{1,1,0},{1,0,0}},
            {{1,0,1},{1,1,1},{0,1,1},{0,0,1}},
            {{0,0,1},{0,1,1},{0,1,0},{0,0,0}},
            {{1,0,0},{1,1,0},{1,1,1},{1,0,1}},
            {{0,1,0},{0,1,1},{1,1,1},{1,1,0}},
            {{0,0,1},{0,0,0},{1,0,0},{1,0,1}}
    };

    public static final class State extends BlockEntityRenderState {FurnitureDesign design=FurnitureDesign.stool();int turns;}
    public DesignedFurnitureRenderer(BlockEntityRendererProvider.Context c){}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(DesignedFurnitureEntity e,State s,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){BlockEntityRenderState.extractBase(e,s,overlay);s.design=e.design();s.turns=FurnitureDesign.turns(e.getBlockState().getValue(DesignedFurnitureBlock.FACING));}
    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.rotateDegrees(Axis.YP,-90*s.turns);
        pose.translate(-.5,0,-.5);
        draw(s.design.parts(),pose,collector,s.lightCoords,OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    static void draw(List<FurnitureDesign.Part> parts,PoseStack pose,SubmitNodeCollector collector,int light,int overlay){
        for(var p:parts){
            var texture=TEXTURES[p.material()];
            var type=p.material()==5?RenderTypes.entityTranslucent(texture):RenderTypes.entityCutout(texture);
            collector.submitCustomGeometry(pose,type,(matrix,b)->{
                for(int face=0;face<(p.sprite()?2:6);face++){
                    var normal=NORMALS[face];
                    for(int i=0;i<4;i++){
                        var v=FACES[face][i];
                        b.addVertex(matrix,(p.x()+v[0]*p.w())/16F,(p.y()+v[1]*p.h())/16F,(p.z()+v[2]*p.d())/16F)
                                .setColor(0xFFFFFFFF).setUv(i<2?0:1,i==0||i==3?1:0)
                                .setOverlay(overlay).setLight(light)
                                .setNormal(matrix,normal.getStepX(),normal.getStepY(),normal.getStepZ());
                    }
                }
            });
        }
    }
}
