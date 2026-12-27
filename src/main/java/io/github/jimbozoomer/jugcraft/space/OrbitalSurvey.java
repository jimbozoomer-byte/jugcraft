package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Read the original relief from orbit. Only the plaza coordinate travels.
 * No remote chunk request, player construction, seed or map history is sent. */
public record OrbitalSurvey(BlockPos plaza) implements CustomPacketPayload {
    public static final Type<OrbitalSurvey> TYPE=new Type<>(Jugcraft.id("cydonia_survey"));
    @Override public Type<OrbitalSurvey> type(){return TYPE;}
    public static final int SIZE=64;
    public BlockPos center(){return plaza.offset(FaceMesa.X,0,FaceMesa.Z);}
    public BlockPos eye(){return FaceMesa.eye(plaza);}
    public static final int EYE_X=SIZE/2+FaceMesa.EX,EYE_Z=SIZE/2+FaceMesa.EZ;

    static void register(){
        PayloadTypeRegistry.clientboundPlay().register(TYPE,StreamCodec.of(
                (b,f)->b.writeBlockPos(f.plaza),(RegistryFriendlyByteBuf b)->new OrbitalSurvey(b.readBlockPos())));
        UseBlockCallback.EVENT.register((player,w,hand,hit)->{
            if(!w.dimension().equals(ORBIT) || player.isSpectator() || player.isSecondaryUseActive()
                    || !player.getItemInHand(hand).is(Items.SPYGLASS)
                    || !w.getBlockState(hit.getBlockPos()).is(WINDOW))return InteractionResult.PASS;
            if(player instanceof ServerPlayer p){
                var mars=p.level().getServer().getLevel(MARS);
                if(mars==null){Mars.tell(p,"chart_world");return InteractionResult.SUCCESS;}
                var grid=CanalSites.of(mars);
                var at=RiverMarket.find(grid,mars.getSeed(),BlockPos.ZERO,0);
                if(at==null)Mars.tell(p,grid.enabled() ? "chart_empty" : "disabled");
                else show(p,at);
            }
            return InteractionResult.SUCCESS;
        });
    }
    static void show(ServerPlayer p,BlockPos at){
        var scan=new OrbitalSurvey(at);
        var eye=scan.eye();
        Mars.tell(p,"orbital_eye",eye.getX(),eye.getY(),eye.getZ());
        if(ServerPlayNetworking.canSend(p,TYPE))ServerPlayNetworking.send(p,scan);
    }

    /** Reuse the same columns that the terrain builder stamps into Water Stair.
     * Erased steps in the cheek must reveal the rock underneath. */
    public static final class Relief {
        private final int[] heights=new int[SIZE*SIZE], tones=new int[SIZE*SIZE];
        public Relief(){
            var layers=new int[SIZE*SIZE][32];
            FaceMesa.raise((x,y,z,s)->{
                int i=(z-FaceMesa.Z+SIZE/2)*SIZE+x-FaceMesa.X+SIZE/2;
                layers[i][y]=s.isAir() ? 0 : s.is(SunsetGlass.EYE) ? 6 : s.is(Mars.WAVE) ? 5
                        : s.is(Mars.CHALK) ? 4 : s.is(Mars.SHALE) ? 3 : s.is(Mars.SCARP) ? 2 : 1;
            });
            for(int i=0;i<layers.length;i++)for(int y=31;y>0;y--)if(layers[i][y]!=0){
                heights[i]=y;
                tones[i]=layers[i][y];
                break;
            }
        }
        public int height(int x,int z){return x<0 || z<0 || x>=SIZE || z>=SIZE ? 0 : heights[z*SIZE+x];}
        public int tone(int x,int z){return tones[z*SIZE+x];}
    }
}
