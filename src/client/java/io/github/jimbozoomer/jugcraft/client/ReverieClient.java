package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.mojang.serialization.*;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import java.util.*;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The server sends a small scene number or a validated colour swatch. Only the visitor
 * sees the stage. It disappears on travel, removal, distance, death or timeout. */
final class ReverieClient {
    private record Tint(int cell) implements ItemTintSource,BlockTintSource {
        static final MapCodec<Tint> CODEC=Codec.intRange(0,35).fieldOf("cell").xmap(Tint::new,Tint::cell);
        @Override public MapCodec<Tint> type() { return CODEC; }
        @Override public int calculate(ItemStack stack,@Nullable ClientLevel level,@Nullable LivingEntity entity) {
            return FoldedWeave.color(FoldedWeave.pattern(stack),cell);
        }
        @Override public int color(BlockState s) { return FoldedWeave.color(FoldedWeave.SAMPLE,cell); }
        @Override public int colorInWorld(BlockState s,BlockAndTintGetter level,BlockPos pos) {
            if (level instanceof net.fabricmc.fabric.api.blockgetter.v2.FabricBlockGetter snapshot
                    && snapshot.getBlockEntityRenderData(pos) instanceof Long design)
                return FoldedWeave.color(design,cell);
            return level.getBlockEntity(pos) instanceof FoldedWeave.Cloth cloth?FoldedWeave.color(cloth.pattern(),cell):color(s);
        }
    }

    private static Identifier art(String name) { return Jugcraft.id("textures/misc/reverie/"+name+".png"); }
    private static final Identifier THREAD=Jugcraft.id("textures/block/reverie/thread.png"),HALO=art("halo");
    static final List<Identifier[]> SINGERS=DreamWorkshop.VOICES.stream()
            .map(k->new Identifier[]{art(k+"_body"),art(k+"_wing")}).toList();
    static final List<Identifier[]> SKIES=DreamWorkshop.SKIES.stream()
            .map(k->new Identifier[]{art(k+"_0"),art(k+"_1"),art(k+"_2")}).toList();
    private record Stage(ReverieScene cue,ClientLevel level,Block block,long start) {}
    private static @Nullable Stage current;
    private record Pending(ClientLevel level,ReverieScene cue,long until) {}
    private static @Nullable Pending pending;

    // A cue can arrive before the block update from the same server tick.
    private static void receive(ClientLevel level,ReverieScene scene) {
        var state=level.getBlockState(scene.pos());
        var block=state.getBlock();
        boolean valid=switch(scene.kind()) {
            case ReverieScene.CHOIR -> block==DreamWorkshop.stump && scene.design()<SINGERS.size();
            case ReverieScene.SKY -> block==DreamWorkshop.prism && scene.design()<SKIES.size();
            case ReverieScene.REPLAY -> scene.design()<SKIES.size() &&
                    block==DreamWorkshop.blocks.get(DreamWorkshop.SKIES.get((int)scene.design())+"_lantern");
            case ReverieScene.WEAVE -> block==DreamWorkshop.loom && scene.design()<=FoldedWeave.MAX;
            default -> false;
        };
        if (!valid || state.getValue(io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock.FACING)!=scene.front()) return;
        pending=null;
        boolean close=scene.kind()==ReverieScene.REPLAY && current!=null && current.cue.equals(scene);
        current=close?null:new Stage(scene,level,block,level.getGameTime());
    }

    static void register() {
        ItemTintSources.ID_MAPPER.put(Jugcraft.id("weave_cell"),Tint.CODEC);
        BlockColorRegistry.register(IntStream.range(0,36).mapToObj(i->(BlockTintSource)new Tint(i)).toList(),DreamWorkshop.panel);
        ReverieBook.register();
        ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!id.getNamespace().equals("jugcraft") || !id.getPath().startsWith("reverie_")) return;
            String key=id.getPath().substring(8);
            if (!DreamWorkshop.blocks.containsKey(key)) return;
            if (key.endsWith("_lantern")) key="lantern";
            else if (key.endsWith("_chime")) key="chime";
            ReverieBook.hint(lines,DreamWorkshop.text(key));
        });
        ClientPlayNetworking.registerGlobalReceiver(ReverieScene.TYPE,(scene,ctx)->{
            var level=ctx.client().level;
            if (level==null || !level.hasChunkAt(scene.pos()) || scene.design()<0 || !scene.front().getAxis().isHorizontal()) return;
            pending=new Pending(level,scene,level.getGameTime()+12);
            receive(level,scene);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{current=null;pending=null;});
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            var next=pending;
            if (next!=null) {
                if (c.level!=next.level || next.level.getGameTime()>next.until) pending=null;
                else if (next.level.hasChunkAt(next.cue.pos())) receive(next.level,next.cue);
            }
            var s=current;
            if (s==null) return;
            if (c.level!=s.level || c.player==null || !c.player.isAlive() || c.player.isSpectator()
                    || s.level.getGameTime()-s.start>=900 || !s.level.hasChunkAt(s.cue.pos())
                    || !s.cue.pos().closerToCenterThan(c.player.position(),16)
                    || !s.level.getBlockState(s.cue.pos()).is(s.block)) current=null;
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var s=current;
            if (s==null || Minecraft.getInstance().level!=s.level) return;
            var cue=s.cue;
            var pos=cue.pos();
            var eye=ctx.levelState().cameraRenderState.pos;
            var pose=ctx.poseStack();
            float t=ConcordanceClientOptions.reducedMotion()?0:(s.level.getGameTime()-s.start);
            pose.pushPose();
            pose.translate(pos.getX()+.5-eye.x,pos.getY()+1.2-eye.y,pos.getZ()+.5-eye.z);
            pose.rotate(Axis.YP.rotationDegrees(-cue.front().toYRot()));
            // Local +Z points at the operator. Depth separates the painted scenery as they move around it.
            var out=ctx.submitNodeCollector();
            switch(cue.kind()) {
                case ReverieScene.CHOIR -> {
                    var pair=SINGERS.get((int)cue.design());
                    pose.translate(0,1.97F+.09F*Mth.sin(t*.054F),-.58);
                    pose.pushPose();
                    pose.translate(0,.44F,-.36F);
                    pose.rotate(Axis.ZP.rotationDegrees(t*.15F));
                    out.submitCustomGeometry(pose,RenderTypes.entityCutout(HALO),(p,v)->quad(p,v,-1.8F,-1.8F,3.6F,3.6F,-1,false));
                    pose.popPose();
                    for (int sign:new int[]{-1,1}) {
                        pose.pushPose();
                        pose.translate(.29F*sign,-.10F,-.16F);
                        pose.rotate(Axis.YP.rotationDegrees(sign*(18+16*Mth.sin(t*.095F))));
                        pose.rotate(Axis.ZP.rotationDegrees(sign*6*Mth.sin(t*.095F)));
                        out.submitCustomGeometry(pose,RenderTypes.entityCutout(pair[1]),(p,v)->
                                quad(p,v,sign<0?-2.18F:0,-.75F,2.18F,2.72F,-1,sign<0));
                        pose.popPose();
                    }
                    out.submitCustomGeometry(pose,RenderTypes.entityCutout(pair[0]),(p,v)->quad(p,v,-1.54F,-1.79F,3.08F,3.58F,-1,false));
                }
                case ReverieScene.SKY,ReverieScene.REPLAY -> {
                    var layers=SKIES.get((int)cue.design());
                    for (int i=0;i<3;i++) {
                        pose.pushPose();
                        pose.translate(0,0,-.83F+.22F*i);
                        out.submitCustomGeometry(pose,RenderTypes.entityCutout(layers[i]),(p,v)->quad(p,v,-2.5F,0,5,3,-1,false));
                        pose.popPose();
                    }
                }
                case ReverieScene.WEAVE -> {
                    pose.translate(0,0,-.45);
                    out.submitCustomGeometry(pose,RenderTypes.entityCutout(THREAD),(p,v)->{
                        for (int y=0;y<12;y++) for (int x=0;x<12;x++)
                            quad(p,v,(x-6)*.25F,(11-y)*.25F,.25F,.25F,FoldedWeave.color(cue.design(),y%6*6+x%6),false);
                    });
                }
            }
            pose.popPose();
        });
    }

    private static void quad(PoseStack.Pose p,VertexConsumer v,float x,float y,float w,float h,int color,boolean flip) {
        vertex(p,v,x,y,flip?1:0,1,color);
        vertex(p,v,x+w,y,flip?0:1,1,color);
        vertex(p,v,x+w,y+h,flip?0:1,0,color);
        vertex(p,v,x,y+h,flip?1:0,0,color);
    }
    private static void vertex(PoseStack.Pose p,VertexConsumer v,float x,float y,float u,float w,int color) {
        v.addVertex(p,x,y,0).setColor(color).setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(p,0,0,1);
    }
}
