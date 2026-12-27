package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.tell;

/** Both surveys pin the same sites that terrain generation can build.
 * Search the local grid in rings, without loading the destination. */
enum MarsDestination {
    STUDIO("station_zero","zero_bearing",ZeroSites::nearest,ZeroSites::mast),
    CUT("singing_cut","cut_bearing",GlassCut::nearest,GlassCut::landing);

    private final String mark,bearing;
    private final java.util.function.BiFunction<CanalSites,BlockPos,BlockPos> origin;
    private final java.util.function.UnaryOperator<BlockPos> arrival;
    MarsDestination(String mark,String bearing,java.util.function.BiFunction<CanalSites,BlockPos,BlockPos> origin,
                    java.util.function.UnaryOperator<BlockPos> arrival){
        this.mark=mark;
        this.bearing=bearing;
        this.origin=origin;
        this.arrival=arrival;
    }
    BlockPos find(ServerLevel w,BlockPos from,BlockPos skip){
        var grid=CanalSites.of(w);
        if(!grid.enabled())return null;
        var center=origin.apply(grid,from);
        int step=32*grid.spacing();
        BlockPos best=null;
        double distance=Double.POSITIVE_INFINITY;
        for(int ring=0;ring<=32;ring++){
            for(int i=-ring;i<=ring;i++)for(int j=-ring;j<=ring;j++){
                if(Math.max(Math.abs(i),Math.abs(j))!=ring)continue;
                var candidate=center.offset(i*step,0,j*step);
                double d=from.distSqr(arrival.apply(candidate));
                if(d>=distance || candidate.equals(skip) || PortHistory.predatesSite(w,candidate)
                        || !w.getWorldBorder().isWithinBounds(arrival.apply(candidate)))continue;
                best=candidate;
                distance=d;
            }
            if(best!=null && Math.sqrt(distance)<(ring+.5)*step-48)break;
        }
        return best;
    }

    final class Chart extends Item {
        Chart(Properties p){super(p.stacksTo(1));}
        BlockPos target(CustomData data){
            var origin=ChartBearing.pin(data,mark);
            return origin==null ? null : arrival.apply(origin);
        }
        @Override public InteractionResult use(Level world,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                if(!w.dimension().equals(Spaceflight.MARS)){tell(p,"chart_world");return InteractionResult.SUCCESS;}
                var grid=CanalSites.of(w);
                if(!grid.enabled()){tell(p,"disabled");return InteractionResult.SUCCESS;}
                var held=p.getItemInHand(hand);
                BlockPos dest=ChartBearing.pin(held.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY),mark);
                if(p.isSecondaryUseActive() || dest==null || !origin.apply(grid,dest).equals(dest)
                        || PortHistory.predatesSite(w,dest) || !w.getWorldBorder().isWithinBounds(arrival.apply(dest))){
                    dest=find(w,p.blockPosition(),dest);
                    if(dest==null){tell(p,"chart_empty");return InteractionResult.SUCCESS;}
                    long packed=dest.asLong();
                    CustomData.update(DataComponents.CUSTOM_DATA,held,t->t.putLong(mark,packed));
                }
                var target=arrival.apply(dest);
                int dx=target.getX()-p.getBlockX(),dz=target.getZ()-p.getBlockZ();
                tell(p,bearing,target.getX(),target.getZ(),Math.abs(dx),direction(dx<0 ? "west" : "east"),
                        Math.abs(dz),direction(dz<0 ? "north" : "south"));
            }
            return InteractionResult.SUCCESS;
        }
        private static Component direction(String d){return Component.translatable("mars.jugcraft."+d);}
    }
}
