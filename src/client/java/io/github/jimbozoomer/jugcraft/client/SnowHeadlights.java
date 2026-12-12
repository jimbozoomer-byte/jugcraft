package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.snowmobile.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Re-light the actual terrain faces reached by a headlamp, using their existing texture and biome tint. */
final class SnowHeadlights {
    private static final int VIEW_DISTANCE = 40;
    private static final int RANGE = 16;
    private static final Direction[] SIDES = Direction.values();
    private static final Map<Integer, Projection> lights = new HashMap<>();
    private static ClientLevel activeLevel;

    private record Point(float x,float y,float z,float u,float v,int colour) {
        void draw(PoseStack.Pose pose, VertexConsumer out, float ox,float oy,float oz,Direction normal) {
            out.addVertex(pose, ox+x, oy+y, oz+z).setColor(colour).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose,normal.getStepX(),normal.getStepY(),normal.getStepZ());
        }
    }

    private record Face(BlockPos at, Direction normal, int steps, Point[] grid) {
        void draw(PoseStack.Pose pose, VertexConsumer out, Vec3 camera) {
            // Keep the real material visible, including the tops of slabs and shallow snow layers.
            float x = (float)(at.getX()-camera.x) + normal.getStepX()*.002F;
            float y = (float)(at.getY()-camera.y) + normal.getStepY()*.002F;
            float z = (float)(at.getZ()-camera.z) + normal.getStepZ()*.002F;
            int stride=steps+1;
            for (int j=0;j<steps;j++) {
                for (int i=0;i<steps;i++) {
                    int k=j*stride+i;
                    var a=grid[k]; var b=grid[k+1]; var c=grid[k+stride+1]; var d=grid[k+stride];
                    if (((a.colour|b.colour|c.colour|d.colour)>>>24)==0) continue;
                    a.draw(pose,out,x,y,z,normal); b.draw(pose,out,x,y,z,normal);
                    c.draw(pose,out,x,y,z,normal); d.draw(pose,out,x,y,z,normal);
                }
            }
        }
    }

    // On the bike the lower lamp fills the foreground while the upper spot reaches farther ahead.
    private record Beam(Vec3 source, Vec3 forward, boolean bike) {
        static Beam of(TrackedVehicle vehicle) {
            if (vehicle instanceof Snowcat cat) {
                float yaw=cat.getYRot();
                Vec3 lamp=new Vec3(0,23/16.,(cat.coach()?45:37)/16.).yRot(-yaw*Mth.DEG_TO_RAD).add(cat.position());
                return new Beam(lamp,Vec3.directionFromRotation(0,yaw),false);
            }
            SnowVehicle machine=(SnowVehicle)vehicle;
            boolean bike = machine.bike();
            var body = SnowVehiclePose.sample(machine,1);
            var frame = body.chassisTransform();
            if (bike) frame.translate(0,0,-6.6F).rotateY(-body.handlebarYaw()).translate(0,0,6.6F);
            Vector3f lens = frame.transformPosition(0,bike ? 16.01F : 13.05F,bike ? -9.1F : -12.29F,new Vector3f());
            Vector3f aim = frame.transformDirection(0,0,-1,new Vector3f());
            float yaw = -machine.getYRot()*Mth.DEG_TO_RAD;
            Vec3 lamp = new Vec3(-lens.x/16,lens.y/16,-lens.z/16).yRot(yaw).add(machine.position());
            Vec3 direction = new Vec3(-aim.x,aim.y,-aim.z).yRot(yaw).normalize();
            return new Beam(lamp,direction,bike);
        }

        double intensity(double x, double y, double z) {
            double dx=x-source.x, dy=y-source.y, dz=z-source.z;
            double ahead=dx*forward.x+dz*forward.z, side=dx*forward.z-dz*forward.x;
            if (ahead<=0 || ahead>=RANGE) return 0;
            double height=dy-ahead*forward.y;
            double rangeFade = 1 - Math.pow(ahead/RANGE,2);
            if (!bike) return rangeFade*lobe(side/(.46+.39*ahead), (height+.17*ahead)/(.34+.29*ahead));
            double upper=lobe(side/(.25+.19*ahead), (height-.07+.10*ahead)/(.18+.20*ahead));
            double lower=lobe(side/(.34+.28*ahead), (height+.07+.34*ahead)/(.23+.30*ahead));
            return rangeFade*Math.max(upper,.82*lower);
        }

        private static double lobe(double side, double height) {
            double radius = Math.max(0,1-side*side-height*height);
            return radius*radius*(3-2*radius);
        }
    }

    private record Projection(Beam beam, int tick, List<Face> faces) {}

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SnowHeadlights::update);
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
            if (lights.isEmpty() || activeLevel != Minecraft.getInstance().level) return;
            Vec3 camera=ctx.levelState().cameraRenderState.pos;
            var type=RenderTypes.entityTranslucentEmissive(TextureAtlas.LOCATION_BLOCKS);
            for (Projection projection : lights.values()) {
                if (projection.faces.isEmpty()) continue;
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),type,(pose,out)->{
                    for (Face face : projection.faces) face.draw(pose,out,camera);
                });
            }
        });
    }

    private static void update(Minecraft client) {
        ClientLevel level=client.level;
        if (activeLevel != level) {
            lights.clear();
            activeLevel=level;
        }
        var camera=client.getCameraEntity();
        if (level==null || camera==null) return;
        var machines=level.getEntitiesOfClass(TrackedVehicle.class,camera.getBoundingBox().inflate(VIEW_DISTANCE),
                machine -> machine.isVehicle() && machine.distanceToSqr(camera)<VIEW_DISTANCE*VIEW_DISTANCE);
        machines.sort(Comparator.comparingDouble(machine->machine.distanceToSqr(camera)));
        var active=machines.subList(0,Math.min(machines.size(),6));
        lights.keySet().removeIf(id->active.stream().noneMatch(machine->machine.getId()==id));
        for (TrackedVehicle machine : active) {
            Beam beam=Beam.of(machine);
            Projection old=lights.get(machine.getId());
            if (old!=null && machine.tickCount-old.tick<6 && old.beam.source.distanceToSqr(beam.source)<.01
                    && old.beam.forward.dot(beam.forward)>.9998) continue;
            if (old!=null && machine.distanceToSqr(camera)>18*18 && machine.tickCount-old.tick<3) continue;
            lights.put(machine.getId(),new Projection(beam,machine.tickCount,project(client,level,machine,beam)));
        }
    }

    private static List<Face> project(Minecraft client, ClientLevel level, TrackedVehicle machine, Beam beam) {
        Vec3 origin=beam.source, end=origin.add(beam.forward.scale(RANGE));
        double spread=beam.bike ? 5 : 7;
        double ex=spread*Math.abs(beam.forward.z), ez=spread*Math.abs(beam.forward.x);
        var start=BlockPos.containing(Math.min(origin.x-1,end.x-ex)-1,Math.min(origin.y-1,end.y-7),Math.min(origin.z-1,end.z-ez)-1);
        var limit=BlockPos.containing(Math.max(origin.x+1,end.x+ex)+1,Math.max(origin.y+1,end.y+4),Math.max(origin.z+1,end.z+ez)+1);
        List<Face> faces=new ArrayList<>();
        var parts=new ArrayList<BlockStateModelPart>();
        var random=RandomSource.create(0);
        for (BlockPos p : BlockPos.betweenClosed(start,limit)) {
            double dx=p.getX()+.5-origin.x, dz=p.getZ()+.5-origin.z, dy=p.getY()+.5-origin.y;
            double ahead=dx*beam.forward.x+dz*beam.forward.z;
            if (ahead<-.8 || ahead>RANGE+.8 || Math.abs(dx*beam.forward.z-dz*beam.forward.x)>1.5+spread*ahead/RANGE
                    || dy>1.5+(.16+beam.forward.y)*ahead || dy< -1.5+(-.60+beam.forward.y)*ahead || !level.hasChunkAt(p)) continue;
            var state=level.getBlockState(p);
            if (state.isAir() || state.getRenderShape()!=net.minecraft.world.level.block.RenderShape.MODEL) continue;
            parts.clear();
            random.setSeed(Mth.getSeed(p));
            client.getModelManager().getBlockStateModelSet().get(state).collectParts(random,parts);
            for (var part : parts) {
                for (Direction side : SIDES) {
                    var quads=part.getQuads(side);
                    if (quads.isEmpty() || !Block.shouldRenderFace(state,level.getBlockState(p.relative(side)),side)) continue;
                    for(var quad : quads) illuminate(client,level,machine,beam,p,state,quad,faces);
                }
                for(var quad : part.getQuads(null)) illuminate(client,level,machine,beam,p,state,quad,faces);
            }
        }
        return faces;
    }

    private static void illuminate(Minecraft client, ClientLevel level, TrackedVehicle machine, Beam beam,
                                   BlockPos p, BlockState state, BakedQuad quad,List<Face> faces) {
        Direction side=quad.direction();
        var first=quad.position0();
        double facing=(beam.source.x-p.getX()-first.x())*side.getStepX() + (beam.source.y-p.getY()-first.y())*side.getStepY()
                + (beam.source.z-p.getZ()-first.z())*side.getStepZ();
        if (facing <= 0) return;
        // The visible face receives less extra light in daylight or beside a street lamp.
        double ambient=1-level.getMaxLocalRawBrightness(p.relative(side))/15.0;
        double brightness=.09+.90*ambient;
        var a=quad.position0(); var b=quad.position1(); var c=quad.position2(); var d=quad.position3();
        double cx=(a.x()+b.x()+c.x()+d.x())*.25;
        double cy=(a.y()+b.y()+c.y()+d.y())*.25;
        double cz=(a.z()+b.z()+c.z()+d.z())*.25;
        Vec3 center=new Vec3(p.getX()+cx+side.getStepX()*.004,p.getY()+cy+side.getStepY()*.004,p.getZ()+cz+side.getStepZ()*.004);
        if (beam.intensity(center.x,center.y,center.z)==0
                && beam.intensity(p.getX()+a.x(),p.getY()+a.y(),p.getZ()+a.z())==0
                && beam.intensity(p.getX()+b.x(),p.getY()+b.y(),p.getZ()+b.z())==0
                && beam.intensity(p.getX()+c.x(),p.getY()+c.y(),p.getZ()+c.z())==0
                && beam.intensity(p.getX()+d.x(),p.getY()+d.y(),p.getZ()+d.z())==0) return;
        // An opaque wall catches the light on its near face and shadows the trail behind it.
        if (level.clip(new ClipContext(beam.source,center,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,machine)).getType()!=HitResult.Type.MISS) return;
        int colour=0xffffff;
        if (quad.materialInfo().isTinted()) {
            var tint=client.getBlockColors().getTintSource(state,quad.materialInfo().tintIndex());
            if (tint!=null) colour=tint.colorInWorld(state,level,p);
        }
        int r=(colour>>16)&255, g=(colour>>8)&255, blue=colour&255;
        if (beam.bike) {g=g*231/255;blue=blue*195/255;}
        int rgb=(r<<16)|(g<<8)|blue;

        // Near the runner a whole block spans much of the screen. Sample the soft edge inside
        // each block so the falloff stays smooth as the machine crosses block boundaries.
        int steps=client.getCameraEntity().distanceToSqr(center)>24*24 ? 1 : center.distanceToSqr(beam.source)<64 ? 3 : 2;
        Point[] grid=new Point[(steps+1)*(steps+1)];
        long uv0=quad.packedUV0(), uv1=quad.packedUV1(), uv2=quad.packedUV2(), uv3=quad.packedUV3();
        boolean visible=false;
        for (int row=0;row<=steps;row++) {
            for (int col=0;col<=steps;col++) {
                float t=(float)col/steps, s=(float)row/steps;
                float x=Mth.lerp2(t,s,a.x(),b.x(),d.x(),c.x());
                float y=Mth.lerp2(t,s,a.y(),b.y(),d.y(),c.y());
                float z=Mth.lerp2(t,s,a.z(),b.z(),d.z(),c.z());
                int alpha=(int)(255*brightness*beam.intensity(p.getX()+x,p.getY()+y,p.getZ()+z));
                visible|=alpha>0;
                float u=Mth.lerp2(t,s,UVPair.unpackU(uv0),UVPair.unpackU(uv1),UVPair.unpackU(uv3),UVPair.unpackU(uv2));
                float v=Mth.lerp2(t,s,UVPair.unpackV(uv0),UVPair.unpackV(uv1),UVPair.unpackV(uv3),UVPair.unpackV(uv2));
                grid[row*(steps+1)+col]=new Point(x,y,z,u,v,(alpha<<24)|rgb);
            }
        }
        if (visible) faces.add(new Face(p.immutable(),side,steps,grid));
    }
}
