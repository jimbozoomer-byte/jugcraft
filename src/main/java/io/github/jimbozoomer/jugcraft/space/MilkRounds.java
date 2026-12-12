package io.github.jimbozoomer.jugcraft.space;

import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.say;

/** Milkglass has two pens separated by an aisle leading south to the creamery.
 * Only the visitor gets the markers. Milk and the cow's refill clock stay shared. */
final class MilkRounds {
    private MilkRounds(){}

    private static AABB pen(BlockPos center,int side){
        return new AABB(center.offset(side*3,1,17)).expandTowards(side*6,2,2);
    }

    record Count(int calves,int adults,int ready,long soonest,MoonCow nearest,int side){}

    static Count count(ServerLevel w,BlockPos center,ServerPlayer visitor){
        long now=w.getServer().overworld().getGameTime(),soonest=Long.MAX_VALUE;
        int calves=0,adults=0,ready=0,side=0;
        MoonCow nearest=null;
        for(int s:new int[]{-1,1}){
            var bounds=pen(center,s);
            for(var cow:w.getEntitiesOfClass(MoonCow.class,bounds)){
                if(!cow.isAlive() || !bounds.contains(cow.position()))continue;
                if(cow.isBaby()){calves++;continue;}
                adults++;
                long remaining=cow.waitForMilk(now);
                soonest=Math.min(soonest,remaining);
                if(remaining>0)continue;
                ready++;
                if(nearest==null || visitor.distanceToSqr(cow)<visitor.distanceToSqr(nearest)){
                    nearest=cow;
                    side=s;
                }
            }
        }
        return new Count(calves,adults,ready,soonest,nearest,side);
    }

    static void ask(Lunaryan hand,ServerPlayer p,BlockPos center){
        var w=p.level();
        var herd=count(w,center,p);
        hand.getLookControl().setLookAt(p,40,30);
        if(herd.adults==0){
            say(p,herd.calves==0 ? "pens_empty" : "pens_calves",herd.calves);
        }else if(herd.nearest==null){
            say(p,"pens_wait",herd.adults,herd.calves,(herd.soonest+19)/20);
        }else{
            var cow=herd.nearest;
            say(p,herd.side<0 ? "pens_west" : "pens_east",herd.ready,herd.adults,herd.calves);
            var gate=center.offset(6*herd.side,1,16);
            w.sendParticles(p,ParticleTypes.END_ROD,false,true,gate.getX()+.5,gate.getY()+1.4,
                    gate.getZ()+.5,16,.23,.12,.23,.012);
            w.sendParticles(p,ParticleTypes.END_ROD,false,true,cow.getX(),cow.getY()+cow.getBbHeight()+.18,
                    cow.getZ(),26,.25,.12,.25,.012);
            cow.callToRail(center,herd.side);
            w.playSound(null,hand.blockPosition(),SoundEvents.NOTE_BLOCK_COW_BELL.value(),SoundSource.NEUTRAL,.55f,1.35f);
        }
    }

    // Check every node before accepting a route through a player-edited farm.
    // Never excavate, teleport, open a gate or load a missing chunk to make a round.
    private static boolean walk(Mob mob,BlockPos to,AABB area,double speed){
        if(!mob.level().hasChunkAt(to))return false;
        Path path=mob.getNavigation().createPath(to,0);
        if(path==null || !path.canReach())return false;
        for(int i=0;i<path.getNodeCount();i++){
            if(!area.contains(Vec3.atCenterOf(path.getNodePos(i))))return false;
        }
        return mob.getNavigation().moveTo(path,speed);
    }

    /** A short call toward the inside of the rail. Panic, breeding and a
     * player carrying clover take priority. Requests expire even if blocked. */
    static final class Call extends Goal {
        private final MoonCow cow;
        private BlockPos rail;
        private AABB bounds;
        private long until;
        Call(MoonCow cow){
            this.cow=cow;
            setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
        }
        void invite(BlockPos center,int side){
            if(rail!=null && cow.level().getGameTime()<until)return;
            rail=center.offset(6*side,1,17);
            bounds=pen(center,side);
            until=cow.level().getGameTime()+140;
        }
        @Override public boolean canUse(){
            return rail!=null && cow.level().getGameTime()<until && bounds.contains(cow.position())
                    && !cow.isBaby() && !cow.isLeashed() && !cow.isPassenger()
                    && cow.level() instanceof ServerLevel w && cow.waitForMilk(w.getServer().overworld().getGameTime())==0;
        }
        @Override public boolean canContinueToUse(){return canUse();}
        @Override public void start(){
            cow.getNavigation().stop();
            walk(cow,rail,bounds,.95);
        }
        @Override public void tick(){
            cow.getLookControl().setLookAt(rail.getX()+.5,rail.getY()+1,rail.getZ()-.5,30,25);
        }
        @Override public void stop(){cow.getNavigation().stop();rail=null;}
    }

    /** Stop at each rail and each side of the cheese room. The clock picks
     * the current stop across saves. Visitors can pause the round to ask. */
    static final class Walk extends Goal {
        private static final int[][] STOPS={{-1,18},{-4,21},{1,18},{4,21}};
        private final Lunaryan hand;
        private final Supplier<BlockPos> home;
        private long retry;
        private BlockPos target;
        Walk(Lunaryan hand,Supplier<BlockPos> home){
            this.hand=hand;
            this.home=home;
            setFlags(EnumSet.of(Flag.MOVE));
        }
        static BlockPos stopAt(BlockPos c,long time){
            var stop=STOPS[Math.floorMod(Math.floorDiv(time,500),STOPS.length)];
            return c.offset(stop[0],1,stop[1]);
        }
        @Override public boolean canUse(){
            if(!(hand.level() instanceof ServerLevel w) || w.getGameTime()<retry)return false;
            retry=w.getGameTime()+40;
            var c=home.get();
            if(c.equals(BlockPos.ZERO) || !hand.blockPosition().closerThan(c.south(19),14))return false;
            target=stopAt(c,w.getServer().overworld().getOverworldClockTime());
            return !hand.blockPosition().equals(target) && w.getNearestPlayer(hand,2.2)==null;
        }
        @Override public void start(){
            var c=home.get();
            walk(hand,target,new AABB(c.offset(-9,1,16)).expandTowards(18,1,6),.82);
        }
        @Override public boolean canContinueToUse(){
            return !hand.getNavigation().isDone() && hand.level().getNearestPlayer(hand,2.2)==null;
        }
        @Override public void stop(){hand.getNavigation().stop();}
    }
}
