package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper;
import io.github.jimbozoomer.jugcraft.clockwork.Hours;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

final class HourKeeperRenderer extends MobRenderer<HourKeeper,HourKeeperRenderer.State,HourKeeperRenderer.Model> {
    private final Identifier skin;
    private final HourKeeper.Court keeper;
    private java.util.UUID viewerId;
    private float bowStart=Float.NaN;

    static void register() {
        for (var court:HourKeeper.Court.values())
            EntityRendererRegistry.register(court.type,c -> new HourKeeperRenderer(c,court));
    }
    HourKeeperRenderer(EntityRendererProvider.Context c,HourKeeper.Court court) {
        super(c,new Model(court),0);
        keeper=court;
        skin=Jugcraft.id("textures/entity/"+court.id()+".png");
    }

    static final class State extends LivingEntityRenderState {
        float turn, tilt, bow;
        boolean still;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return skin; }
    @Override protected int getBlockLightLevel(HourKeeper e,BlockPos pos) { return 15; }
    @Override protected AABB getBoundingBoxForCulling(HourKeeper e,float partial) { return e.getBoundingBox().inflate(6,4,6); }
    @Override protected void scale(State state,PoseStack pose) { pose.scale(2.55F,2.55F,2.55F); }

    @Override public void extractRenderState(HourKeeper elf,State state,float partial) {
        super.extractRenderState(elf,state,partial);
        state.still=ConcordanceClientOptions.reducedMotion();
        var player=Minecraft.getInstance().player;
        if (player==null || !player.getUUID().equals(viewerId) || !Hours.score(player).done(keeper)) {
            viewerId=player==null?null:player.getUUID();
            bowStart=Float.NaN;
            state.bow=0;
        } else {
            if (Float.isNaN(bowStart) || bowStart>state.ageInTicks) bowStart=state.ageInTicks;
            float t=state.still?1:Mth.clamp((state.ageInTicks-bowStart)/34,0,1);
            state.bow=t*t*(3-2*t);
        }
        state.turn=0;
        state.tilt=.24F;
        var viewer=Minecraft.getInstance().getCameraEntity();
        if (viewer==null || state.still) return;
        var d=viewer.getEyePosition(partial).subtract(elf.getEyePosition());
        float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z));
        state.turn=Mth.clamp(Mth.wrapDegrees(yaw-state.bodyRot),-60,60)*Mth.DEG_TO_RAD;
        state.tilt=Mth.clamp((float)Math.atan2(-d.y,d.horizontalDistance()),-.35F,.69F);
    }

    static final class Model extends EntityModel<State> {
        private final HourKeeper.Court court;
        private final ModelPart body,head;
        Model(HourKeeper.Court court) {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(court.id())));
            this.court=court;
            body=root.getChild("body");
            head=body.getChild("head");
        }

        @Override public void setupAnim(State s) {
            super.setupAnim(s);
            float t=s.still ? 0 : s.ageInTicks;
            float phase=court.ordinal()*1.8F, sway=Mth.sin(t*.026F+phase);
            body.y+=1.3F*sway;
            body.getChild("wheel").zRot=(court==HourKeeper.Court.LOOKING_GLASS ? -1 : 1)*t*.005F;
            body.getChild("pendulum").zRot=.5F*Mth.sin(t*.07854F+phase);
            head.yRot=s.turn*.57F;
            head.xRot=s.tilt*.75F+.26F*s.bow;
            body.xRot=.145F*s.bow;
            head.zRot=.09F*sway+(court==HourKeeper.Court.LOOKING_GLASS ? .14F : 0);
            head.getChild("jaw").y+=.55F+.82F*Mth.sin(t*.041F+phase);
            float blink=s.still ? 1 : Mth.clamp(Math.abs((t+phase*29)%157-78)*.37F,.075F,1);
            for (int sign=-1;sign<=1;sign+=2) {
                String side=sign<0 ? "left" : "right";
                float curl=Mth.sin(t*.035F+sign*2+phase);
                var eye=head.getChild(side+"eye");
                eye.x-=s.turn*1.19F;
                eye.y+=s.tilt*1.2F;
                eye.yScale=blink*(1-.84F*s.bow);
                head.getChild(side+"brow").zRot+=sign*curl*.095F;
                head.getChild(side+"ear").zRot+=sign*sway*.045F;
                if (court==HourKeeper.Court.VESPER) head.getChild("bell"+sign).zRot=.09F*curl-head.zRot;
                for (int i=0;i<2;i++) body.getChild(side+"hem"+i).zRot+=.045F*curl;
                var arm=body.getChild(side+"arm");
                arm.xRot=-.19F+.13F*sway-.37F*s.bow;
                arm.zRot+=sign*(.13F*curl+.64F*s.bow);
                var fore=arm.getChild(side+"fore");
                fore.xRot=-1.02F+.39F*curl-(court==HourKeeper.Court.VESPER && sign>0 ? .65F : 0);
                var palm=fore.getChild(side+"palm");
                palm.xRot=.51F+.22F*curl;
                palm.zRot=-sign*.22F;
                for (int i=0;i<4;i++)
                    palm.getChild(side+i).xRot=-.36F+.34F*Mth.sin(t*.055F+phase+sign+i*.51F);
            }
        }
    }
}
