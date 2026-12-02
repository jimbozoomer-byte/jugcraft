package io.github.jimbozoomer.jugcraft.client;

import com.geckolib.model.GeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.*;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicle;
import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicles;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class SnowVehicleRenderer extends GeoEntityRenderer<SnowVehicle,SnowVehicleRenderer.State> {
    private final SnowCockpitArms cockpit;
    static final class State extends EntityRenderState implements GeoRenderState {
        SnowCockpitArms.Frame driver;
        SnowVehiclePose pose;
        boolean bike;
        boolean powered, braking;
        float kmh;
        float speed, compress, transfer, time;
    }

    private SnowVehicleRenderer(EntityRendererProvider.Context context,String id) {
        super(context,model(id));
        cockpit=new SnowCockpitArms(context);
        shadowRadius=id.equals(SnowVehicles.BIKE_ID)?.52F:.72F;
    }
    static void register() {
        SnowHeadlights.register();
        EntityRendererRegistry.register(SnowVehicles.BIKE,context->new SnowVehicleRenderer(context,SnowVehicles.BIKE_ID));
        EntityRendererRegistry.register(SnowVehicles.SLED,context->new SnowVehicleRenderer(context,SnowVehicles.SLED_ID));
    }

    @Override public State createRenderState(SnowVehicle machine,Void context) { return new State(); }

    @Override public void captureDefaultRenderState(SnowVehicle machine,Void context,State state,float partialTick) {
        super.captureDefaultRenderState(machine,context,state,partialTick);
        state.driver=SnowCockpitArms.capture(machine,partialTick);
        state.pose=SnowVehiclePose.sample(machine,partialTick);
        state.bike=machine.bike();
        state.powered=machine.isVehicle();
        state.braking=machine.braking();
        state.kmh=SnowInstruments.kilometresPerHour(machine.groundSpeed(partialTick));
        state.speed=machine.signedSpeed(partialTick);
        state.compress=machine.suspension(partialTick);
        state.transfer=machine.loadTransfer(partialTick);
        state.time=machine.tickCount+partialTick;
    }

    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera) {
        super.submit(state,pose,out,camera);
        cockpit.submit(state.driver,pose,out);
    }

    @Override public void preRenderPass(RenderPassInfo<State> info,SubmitNodeCollector out) {
        super.preRenderPass(info,out);
        SnowInstruments.register(info,getTextureLocation(info.renderState()));
    }

    @Override public void adjustModelBonesForRender(RenderPassInfo<State> info,BoneSnapshots bones) {
        super.adjustModelBonesForRender(info,bones);
        State state=info.renderState();
        var pose=state.pose;
        bones.ifPresent("brake_filaments",bone->bone.skipRender(true));
        if(state.powered) {
            bones.ifPresent("headlight_glass",bone->bone.skipRender(true));
            bones.ifPresent("taillight_glass",bone->bone.skipRender(true));
        }
        bones.ifPresent("body",bone->{
            bone.setRotX(bone.getRotX()+pose.chassisPitch());
            bone.setRotZ(bone.getRotZ()-pose.chassisRoll());
            bone.setTranslateY(bone.getTranslateY()-pose.chassisDrop());
        });
        bones.ifPresent("steering",bone->bone.setRotY(-pose.handlebarYaw()));
        Matrix4f chassis=pose.chassisTransform();
        if(state.bike) {
            // Telescopic sliders follow the steering head. The swingarm has a separate pivot.
            float frontTravel=trackTravel(chassis,-10.5F);
            float rearTravel=trackTravel(chassis,10.5F);
            bones.ifPresent("front_suspension",bone->{
                bone.setTranslateY(frontTravel);
                bone.setTranslateZ(frontTravel*.24F);
                bone.setRotX(-pose.chassisPitch()*.7F);
            });
            bones.ifPresent("rear_suspension",bone->{
                bone.setTranslateY(rearTravel);
                bone.setRotX(-pose.chassisPitch()*.75F+state.compress*.028F);
            });
        } else {
            // The long rear skid rocks under load. The flexible flap trails at speed.
            bones.ifPresent("track_suspension",bone->bone.setRotX(state.transfer*.025F-state.compress*.032F));
            float speed=Math.abs(state.speed);
            float flap=speed*(.19F+.035F*(float)Math.sin(state.time*.85F))+state.compress*.09F;
            bones.ifPresent("snow_flap",bone->bone.setRotX(-flap));
            steerSki(bones,"left",-1,pose,state.compress);
            steerSki(bones,"right",1,pose,state.compress);
            for(var link:SKI_LINKS) link.follow(chassis,bones);
        }
    }

    private static float trackTravel(Matrix4f chassis,float z) {
        return -chassis.transformPosition(0,0,z,new Vector3f()).y;
    }

    private static void steerSki(BoneSnapshots bones,String name,int side,SnowVehiclePose pose,float compress) {
        float angle=pose.handlebarYaw();
        // The ski inside the turn follows the smaller radius. The upright turns at its own spindle.
        float inside=-side*angle;
        bones.ifPresent(name+"_ski_steer",bone->{
            bone.setRotY(-angle*(1+inside*.38F));
            bone.setRotX(compress*.028F);
        });
    }

    private record SkiLink(String name,Vector3f lower,Vector3f upper,float length,float restPitch,float restRoll) {
        private static SkiLink create(String sideName,int side,String kind,float x,float y,float z) {
            // Actual authored hardpoints in winter_vehicles.py. Gecko mirrors the X axis.
            var lower=new Vector3f(-side*7.35F,2.22F,-10.75F);
            var upper=new Vector3f(-side*x,y,z);
            var delta=upper.sub(lower,new Vector3f());
            float length=delta.length();
            return new SkiLink(sideName+"_"+kind,lower,upper,length,
                    (float)Math.asin(delta.z/length),(float)Math.atan2(-delta.x,delta.y));
        }

        private void follow(Matrix4f chassis,BoneSnapshots bones) {
            bones.ifPresent(name,bone->{
                var direction=chassis.transformPosition(upper,new Vector3f()).sub(lower);
                float distance=direction.length();
                bone.setRotX((float)Math.asin(direction.z/distance)-restPitch);
                bone.setRotZ((float)Math.atan2(-direction.x,direction.y)-restRoll);
                bone.setScaleY(distance/length);
            });
        }
    }

    private static final SkiLink[] SKI_LINKS={
            SkiLink.create("left",-1,"aft_arm",4.2F,6.25F,-8.27F),
            SkiLink.create("left",-1,"fore_arm",3.9F,6.53F,-12.5F),
            SkiLink.create("left",-1,"damper",5.5F,8.03F,-9.85F),
            SkiLink.create("right",1,"aft_arm",4.2F,6.25F,-8.27F),
            SkiLink.create("right",1,"fore_arm",3.9F,6.53F,-12.5F),
            SkiLink.create("right",1,"damper",5.5F,8.03F,-9.85F)
    };

    private static GeoModel<SnowVehicle> model(String id) {
        var model=Jugcraft.id("entity/"+id);
        var texture=Jugcraft.id("textures/entity/"+id+".png");
        return new GeoModel<>() {
            @Override public Identifier getModelResource(GeoRenderState state) { return model; }
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
            @Override public Identifier getAnimationResource(SnowVehicle machine) { return model; }
        };
    }
}
