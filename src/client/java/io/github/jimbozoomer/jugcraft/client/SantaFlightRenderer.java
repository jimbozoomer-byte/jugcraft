package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.SantaFlight;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** One sleigh, two pairs and a red-nosed lead. Everything follows one clock, even for late observers. */
public final class SantaFlightRenderer extends EntityRenderer<SantaFlight, SantaFlightRenderer.State> {
    private static final int LIGHT = LightCoordsUtil.FULL_BRIGHT;
    private static final int NONE = OverlayTexture.NO_OVERLAY;
    private static final Identifier LACQUER = Jugcraft.id("textures/entity/santa_flight.png");
    private static final RenderType TACK = RenderTypes.entityCutout(LACQUER);
    private static final Identifier WOOD = coat("woodland"), RUSSET = coat("russet"), LEAD = coat("woodland_red_nose");
    private final ModelPart parts = RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("santa_flight"));
    private final ReindeerModel deer = new ReindeerModel();
    private final Model<State> sleigh = new Sleigh(parts);

    public SantaFlightRenderer(EntityRendererProvider.Context context) { super(context); }

    private static Identifier coat(String name) { return Jugcraft.id("textures/entity/reindeer/"+name+".png"); }

    public static final class State extends EntityRenderState {
        float time;
        Vec3 offset = Vec3.ZERO, direction = Vec3.ZERO;
        final ReindeerRenderer.State[] team = new ReindeerRenderer.State[5];

        State() {
            for (int i=0; i<team.length; i++) {
                team[i] = new ReindeerRenderer.State();
                team[i].flying = true;
                team[i].walkAnimationSpeed = .88F;
            }
        }
    }

    private static final class Sleigh extends Model<State> {
        private final ModelPart driver;

        Sleigh(ModelPart parts) {
            super(new ModelPart(List.of(),Map.of("hull",parts.getChild("hull"),"driver",parts.getChild("driver"))),
                    RenderTypes::entityCutout);
            driver = parts.getChild("driver");
        }

        @Override public void setupAnim(State s) {
            resetPose();
            float wave = Mth.clamp((72-Math.abs(s.time-SantaFlight.PASS))/28F,0,1);
            wave = wave*wave*(3-2*wave);
            driver.y += .26F*Mth.sin(s.time*.19F);
            var head = driver.getChild("head");
            // Lean out over the rail to keep the beard clear of the raised shoulder.
            head.x -= 2.5F*wave;
            head.z -= 1.55F*wave;
            head.yRot = wave*.86F;
            head.xRot = wave*(.18F+.05F*Mth.sin(s.time*.28F));
            driver.getChild("drive").xRot = -1.12F;
            var arm = driver.getChild("wave");
            arm.z += 1.6F*wave;
            arm.xRot = -1.08F + wave*1.12F;
            arm.zRot = wave*(2.13F + .29F*Mth.sin(s.time*.23F));
        }
    }

    @Override public State createRenderState() { return new State(); }

    @Override protected AABB getBoundingBoxForCulling(SantaFlight flight, float partial) {
        Vec3 here = flight.position().add(flight.offset(flight.elapsed()+partial));
        return new AABB(here,here).inflate(20);
    }

    @Override public void extractRenderState(SantaFlight flight, State s, float partial) {
        super.extractRenderState(flight,s,partial);
        s.time = flight.elapsed()+partial;
        s.offset = flight.offset(s.time);
        s.direction = flight.offset(s.time+.5).subtract(flight.offset(s.time-.5)).normalize();
        for (int i=0; i<s.team.length; i++) {
            var d = s.team[i];
            d.ageInTicks = s.time+13*i;
            d.walkAnimationPos = s.time*.36F+i*1.71F;
            d.xRot = -12 + 4*Mth.sin(s.time*.16F+i);
            d.yRot = 4*Mth.sin(s.time*.08F+i);
        }
    }

    private void part(String name, PoseStack pose, SubmitNodeCollector collector) {
        collector.submitModelPart(parts.getChild(name),pose,TACK,LIGHT,NONE,null);
    }

    private void trace(PoseStack pose, SubmitNodeCollector collector, Vec3 start, Vec3 end) {
        Vec3 v = end.subtract(start);
        pose.pushPose();
        pose.translate(start);
        pose.rotate(new Quaternionf().rotationTo(0,0,1,(float)v.x,(float)v.y,(float)v.z));
        pose.scale(.67F,.67F,(float)v.length());
        part("trace",pose,collector);
        pose.popPose();
    }

    private void team(State s, PoseStack pose, SubmitNodeCollector collector) {
        Vec3 left = new Vec3(-.56,1.05,-1.17), right = new Vec3(.56,1.05,-1.17);
        for (int i=0; i<5; i++) {
            boolean lead = i==4;
            float x = lead ? 0 : i%2==0 ? -.86F : .86F;
            float y = .84F + .17F*(i/2) + .075F*Mth.sin(s.time*.24F+i*1.13F);
            float z = -3.25F - 2.85F*(i/2) - (i%2)*.48F;
            Vec3 collar = new Vec3(x,y+.94,z-.21);
            if (lead || i%2==0) {
                Vec3 link = collar.add(-.35,0,0);
                trace(pose,collector,left,link);
                left = link;
            }
            if (lead || i%2==1) {
                Vec3 link = collar.add(.35,0,0);
                trace(pose,collector,right,link);
                right = link;
            }
            pose.pushPose();
            pose.translate(collar);
            part("collar",pose,collector);
            pose.popPose();
            pose.pushPose();
            pose.translate(x,y+1.5F,z);
            pose.scale(-1,-1,1);
            collector.submitModel(deer,s.team[i],pose,lead ? LEAD : i==0 || i==3 ? RUSSET : WOOD,LIGHT,NONE,0);
            pose.popPose();
        }
    }

    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (s.time < 0 || s.time >= SantaFlight.DURATION) return;
        float size = 1.35F * Mth.clamp(Math.min(s.time/12F,(SantaFlight.DURATION-s.time)/58F),0,1);
        if (size <= 0) return;
        pose.pushPose();
        pose.translate(s.offset);
        pose.rotate(Axis.YP,(float)Math.atan2(-s.direction.x,-s.direction.z));
        pose.rotate(Axis.XP,(float)Math.asin(s.direction.y));
        pose.rotate(Axis.ZP,-.13F*Mth.clamp(1-Math.abs(s.time-SantaFlight.PASS)/95,0,1));
        pose.scale(size,size,size);
        pose.pushPose();
        pose.translate(0,.04F*Mth.sin(s.time*.15F),0);
        pose.scale(-1,-1,1);
        collector.submitModel(sleigh,s,pose,LACQUER,LIGHT,NONE,0);
        pose.popPose();
        trace(pose,collector,new Vec3(-.46,1.40,-1.02),new Vec3(-.56,1.05,-1.17));
        team(s,pose,collector);
        // A short wake of fading stars. No particles remain behind when the marker disappears.
        for (int i=0; i<16; i++) {
            float u = (s.time+17*i)%38/38F;
            float glint = (.18F+1.02F*(1-u))*Mth.sin(u*Mth.PI);
            if (glint < .02F) continue;
            pose.pushPose();
            pose.translate(Mth.sin(i*13F)*(.53F+u),.07F-u*u,.88F+u*4.8F);
            pose.rotate(Axis.YP,s.time*.05F+i);
            pose.scale(glint,glint,glint);
            part("glint",pose,collector);
            pose.popPose();
        }
        pose.popPose();
    }
}
