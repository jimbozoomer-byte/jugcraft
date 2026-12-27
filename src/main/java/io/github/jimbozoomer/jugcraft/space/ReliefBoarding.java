package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.space.Relief.*;

/** A pair of immovable public stops in one column. Neither half needs a chunk ticket. */
final class ReliefBoarding extends Block {
    private static final int MIN=38, MAX=121;
    ReliefBoarding(BlockBehaviour.Properties properties){super(properties);}

    static boolean ground(LunarDistricts rule,WorldGenLevel w,ChunkPos chunk,BlockPos origin){
        var site=rule.nearby(w.getSeed(),origin.west(32).north(16));
        if(site.kind()!=LunarDistricts.Kind.BELL)return false;
        var stop=ReliefPlan.center(site).south(16);
        if(!ChunkPos.containing(stop).equals(chunk) || !w.getBlockState(stop).is(DOCK))return false;
        // Heightmaps here can include the hull. Find the actual regolith below the keel.
        int y=MAX;
        while(y>=MIN && w.isEmptyBlock(stop.atY(y)))y--;
        if(y<MIN || !ChoirField.natural(w,stop.atY(y)))return false;
        return build(w,chunk,stop.atY(y));
    }

    static boolean build(LevelAccessor w,ChunkPos chunk,BlockPos pad){
        // Each court is eight blocks from the edge of its chunk. Keep all probes local.
        if((pad.getX()&15)!=8 || (pad.getZ()&15)!=8 || !ChunkPos.containing(pad).equals(chunk))return false;
        boolean[] ok={true};
        TownBuilder.eachColumn(chunk,pad,(wx,wz,x,z)->{
            if(!ok[0] || x*x+z*z>17)return;
            var col=pad.offset(x,0,z);
            if(!ChoirField.natural(w.getBlockState(col.below(5)))){ok[0]=false;return;}
            for(int i=-4;i<=6;i++){
                var state=w.getBlockState(col.above(i));
                if(!state.isAir() && !ChoirField.natural(state)){ok[0]=false;return;}
            }
            if(!w.isEmptyBlock(col.above(7)))ok[0]=false;
        });
        if(!ok[0])return false;
        TownBuilder.eachColumn(chunk,pad,(wx,wz,x,z)->{
            int r=x*x+z*z;
            if(r>17)return;
            var col=pad.offset(x,0,z);
            for(int i=-4;i<0;i++)if(w.isEmptyBlock(col.above(i)))
                set(w,col.above(i),i==-1?AZURE:Spaceflight.ROCK);
            set(w,col,r==0?LIFT:r==5||r>=16?INLAY:r>=10?PEARL:AZURE);
            // Two swept pearl beacons point toward the ship. Leave both approaches clear.
            int height=Math.abs(x)==3 && z==-1 ? 5:Math.abs(x)==3 && z==0 ? 3:0;
            for(int i=1;i<=6;i++){
                var here=col.above(i);
                if(i<=height)set(w,here,i==height?LAMP:i==1?INLAY:PEARL);
                else if(!w.isEmptyBlock(here))set(w,here,Blocks.AIR);
            }
        });
        return true;
    }
    private static void set(LevelAccessor w,BlockPos at,Block b){
        w.setBlock(at,b.defaultBlockState(),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p)travel(p,at);
        return InteractionResult.SUCCESS;
    }

    static boolean travel(ServerPlayer p,BlockPos at){
        var w=p.level();
        if(!ReliefJobs.canReach(p,at) || w.dimension()!=Spaceflight.MOON || p.isPassenger() || p.isVehicle())return false;
        boolean up=w.getBlockState(at).is(LIFT);
        var dock=at.atY(ReliefPlan.DECK);
        if(!w.getBlockState(dock).is(DOCK) || (!up && !at.equals(dock))
                || (up && (at.getY()<MIN || at.getY()>MAX)))return false;
        if(!up && p.isShiftKeyDown())return Convoy.shuttle(p,at,true);
        BlockPos dest=dock;
        if(!up){
            int y=MAX;
            while(y>=MIN && !w.getBlockState(dock.atY(y)).is(LIFT))y--;
            if(y<MIN){ReliefJobs.say(p,"no_stop");return false;}
            dest=dock.atY(y);
        }
        if(!LunarArchive.arrive(p,dest.above(),up,up?180:120)){
            ReliefJobs.say(p,"blocked");return false;
        }
        if(up)ReliefJobs.say(p,"arrival");
        return true;
    }
}
