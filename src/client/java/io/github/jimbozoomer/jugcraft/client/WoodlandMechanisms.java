package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/** Only moving parts are drawn each frame. The case, face, light and mount stay in the chunk mesh. */
final class WoodlandMechanisms implements BlockEntityRenderer<WoodlandCamp.Mechanism,WoodlandMechanisms.State> {
    private final ModelPart parts=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("woodland_mechanisms"));
    private final RenderType type=RenderTypes.entityCutout(Jugcraft.id("textures/entity/woodland_mechanisms.png"));
    WoodlandMechanisms(BlockEntityRendererProvider.Context ctx){}
    static final class State extends BlockEntityRenderState{
        boolean valid,fan,longcase,square,denFan;
        float yaw,rotation,hour,minute;
    }
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(WoodlandCamp.Mechanism e,State s,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderState.extractBase(e,s,overlay);
        var b=e.getBlockState();
        var level=e.getLevel();
        var facing=HorizontalDirectionalBlock.FACING;
        s.longcase=WoodlandCamp.longcase(b);
        s.square=WoodlandCamp.squareClock(b);
        s.valid=level!=null && b.hasProperty(facing) && (s.square||s.longcase||b.hasProperty(WoodlandCamp.SPIN)||b.is(WoodlandCamp.block("trail_compass_clock")));
        if(!s.valid)return;
        s.yaw=180-b.getValue(facing).toYRot();
        s.fan=b.hasProperty(WoodlandCamp.SPIN);
        s.denFan=s.fan&&b.is(WoodlandCamp.block("den_fan"));
        float time=(level.getGameTime()%2400)+partial;
        boolean still=ConcordanceClientOptions.reducedMotion();
        if(s.fan)s.rotation=still||!b.getValue(WoodlandCamp.SPIN)?0:time*3;
        else{
            long day=level.getOverworldClockTime();
            int minutes=GrandfatherClockBlock.minutes(day);
            s.minute=-6*minutes;
            s.hour=-30*(GrandfatherClockBlock.clockHour(day)%12)-minutes*.5F;
            s.rotation=still?0:14*Mth.sin(time*Mth.PI/20);
        }
    }
    private void part(PoseStack p,SubmitNodeCollector out,State s,String name,float y,float z,Axis axis,float angle){
        p.pushPose();p.translate(0,y/16,z/16);p.rotate(axis.rotationDegrees(angle));p.scale(1,-1,-1);
        out.order(0).submitModelPart(parts.getChild(name),p,type,s.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,0);
        p.popPose();
    }
    @Override public void submit(State s,PoseStack p,SubmitNodeCollector out,CameraRenderState camera){
        if(!s.valid)return;
        p.pushPose();p.translate(.5,0,.5);p.rotate(Axis.YP.rotationDegrees(s.yaw));
        if(s.fan)part(p,out,s,s.denFan?"den_blades":"blades",8,0,Axis.YP,s.rotation);
        else if(s.square){
            part(p,out,s,"hour",8,5.2F,Axis.ZP,s.hour);
            part(p,out,s,"minute",8,4.9F,Axis.ZP,s.minute);
        }
        else if(s.longcase){
            // The renderer lives in the upper cell. Stretch the existing brass
            // pendulum and keep the hands just in front of the painted dial.
            p.pushPose();
            p.translate(0,2.45F/16,-1.4F/16);
            p.scale(1.62F,2.43F,1);
            part(p,out,s,"pendulum",0,0,Axis.ZP,s.rotation*.52F);
            p.popPose();
            part(p,out,s,"hour",9,-5.2F,Axis.ZP,s.hour);
            part(p,out,s,"minute",9,-5.55F,Axis.ZP,s.minute);
        }
        else{
            part(p,out,s,"pendulum",5.5F,5.3F,Axis.ZP,s.rotation);
            part(p,out,s,"hour",10.5F,2.8F,Axis.ZP,s.hour);
            part(p,out,s,"minute",10.5F,2.45F,Axis.ZP,s.minute);
        }
        p.popPose();
    }

    private record View(Level level,BlockPos at,Vec3 start,int power){}
    private static View view;
    static int magnification(){return view==null?1:view.power;}
    static void optics(){
        var telescope=WoodlandCamp.block("brass_trail_telescope");
        var binoculars=WoodlandCamp.block("trail_binoculars");
        UseBlockCallback.EVENT.register((p,l,hand,hit)->{
            if(!l.isClientSide()||hand!=InteractionHand.MAIN_HAND||p.isSpectator()||!p.getMainHandItem().isEmpty())return InteractionResult.PASS;
            var at=hit.getBlockPos();
            var b=l.getBlockState(at);
            int zoom=b.is(telescope)?6:b.is(binoculars)?3:0;
            if(zoom==0)return InteractionResult.PASS;
            view=view!=null&&view.at.equals(at)?null:new View(l,at.immutable(),p.position(),zoom);
            if(view!=null)Minecraft.getInstance().gui.hud.setOverlayMessage(Component.translatable("hint.jugcraft.trail_optics",zoom),false);
            return InteractionResult.SUCCESS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(view==null)return;
            var p=mc.player;
            if(mc.level!=view.level||p==null||!p.isAlive()||p.isShiftKeyDown()||mc.gui.screen()!=null
                    ||p.position().distanceToSqr(view.start)>.16||!p.getMainHandItem().isEmpty()
                    ||!mc.level.getBlockState(view.at).is(view.power==6?telescope:binoculars))view=null;
        });
    }
}
