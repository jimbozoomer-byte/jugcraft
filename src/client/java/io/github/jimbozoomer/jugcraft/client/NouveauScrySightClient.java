package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.botany.BotanicalInspection;
import io.github.jimbozoomer.jugcraft.nouveau.NouveauScrySight;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;

/** Through-wall spectral markers reuse vanilla's see-through textured rendering pipeline. */
public final class NouveauScrySightClient {
    private static List<BlockPos> marks=List.of(),botanical=List.of(),spectator=List.of();private static long until,botanicalUntil,spectatorUntil;private static net.minecraft.resources.Identifier spectatorDimension;private static net.minecraft.resources.Identifier botanicalDimension;
    private static BotanicalInspection.Marks lastFinderUpdate;
    private NouveauScrySightClient(){}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(NouveauScrySight.Marks.TYPE,(packet,context)->{var c=context.client();if(c.level!=null&&c.level.dimension().identifier().equals(packet.dimension())){marks=packet.blocks();until=c.level.getGameTime()+40;}});
        ClientPlayNetworking.registerGlobalReceiver(io.github.jimbozoomer.jugcraft.botany.BotanicalDiviner.Marks.TYPE,(packet,context)->{var c=context.client();if(c.level!=null&&c.level.dimension().identifier().equals(packet.dimension())){botanical=packet.blocks();botanicalUntil=c.level.getGameTime()+160;botanicalDimension=packet.dimension();}});
        ClientPlayNetworking.registerGlobalReceiver(BotanicalInspection.Marks.TYPE, (packet, context) -> {
            lastFinderUpdate = packet;
            refreshFinder(context.client());
        });
        ClientPlayNetworking.registerGlobalReceiver(BotanicalInspection.Repeat.TYPE, (packet, context) -> refreshFinder(context.client()));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{marks=List.of();botanical=List.of();spectator=List.of();lastFinderUpdate=null;});
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{var c=Minecraft.getInstance();if(c.level==null||c.player==null)return;
            if (marks.isEmpty() && botanical.isEmpty() && spectator.isEmpty()) return;
            long now = c.level.getGameTime();
            var dimension = c.level.dimension().identifier();
            boolean showScry = !marks.isEmpty() && now <= until;
            boolean showDiviner = !botanical.isEmpty() && now <= botanicalUntil && dimension.equals(botanicalDimension);
            boolean showFinder = !spectator.isEmpty() && now <= spectatorUntil && dimension.equals(spectatorDimension)
                    && io.github.jimbozoomer.jugcraft.botany.BotanicalAccessories.has(c.player, "itemfinder");
            if (!showScry && !showDiviner && !showFinder) return;
            var visible = new LinkedHashSet<BlockPos>();
            if (showScry) visible.addAll(marks);
            if (showDiviner) visible.addAll(botanical);
            if (showFinder) visible.addAll(spectator);
            var captured=List.copyOf(visible);var camera=ctx.levelState().cameraRenderState.pos;var pose=ctx.poseStack();pose.pushPose();pose.translate(-camera.x,-camera.y,-camera.z);
            ctx.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.textSeeThrough(Jugcraft.id("textures/misc/blueprint_ghost.png")),(p,v)->{
                for(var at:captured){double distance=c.player.blockPosition().distSqr(at);int color=distance<64?0x90E8F5FF:distance<256?0x806FE5A3:0x706D9BFF;
                    float x=at.getX(),y=at.getY(),z=at.getZ(),t=.025F;
                    for(int a=0;a<=1;a++)for(int b=0;b<=1;b++){
                        LinePreview.cube(p,v,x-t,y+a-t,z+b-t,x+1+t,y+a+t,z+b+t,color);
                        LinePreview.cube(p,v,x+a-t,y-t,z+b-t,x+a+t,y+1+t,z+b+t,color);
                        LinePreview.cube(p,v,x+a-t,y+b-t,z-t,x+a+t,y+b+t,z+1+t,color);
                    }
                }
            });pose.popPose();
        });
    }

    private static void refreshFinder(Minecraft client) {
        var packet = lastFinderUpdate;
        if (packet == null) return;
        if (client.level != null && client.level.dimension().identifier().equals(packet.dimension())) {
            spectator = packet.blocks();
            spectatorUntil = client.level.getGameTime() + 20;
            spectatorDimension = packet.dimension();
        } else if (packet.blocks().isEmpty() && packet.dimension().equals(spectatorDimension)) {
            // A clear can arrive during a level swap. Later empty scans have no heartbeat.
            spectator = List.of();
        }
    }
}
