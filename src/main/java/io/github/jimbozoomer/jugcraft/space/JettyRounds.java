package io.github.jimbozoomer.jugcraft.space;

import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.say;

/** The shorehand inspects the two basket rows from the willow jetty. Only a visitor's
 * own click reads the beds and hold. Harvesting and sales stay with the existing jobs. */
final class JettyRounds {
    private JettyRounds() {}

    static BlockPos desk(BlockPos center) { return center.offset(20,1,15); }
    private static BlockPos counter(BlockPos center) { return center.offset(23,0,15); }

    static boolean staffedPier(ServerLevel w, BlockPos center) {
        var tile=center.offset(22,1,13);
        var counter=counter(center);
        return w.hasChunkAt(tile) && w.hasChunkAt(counter)
                && w.getBlockState(tile).is(Bellwater.TILE) && w.getBlockState(counter).is(MoonTown.COUNTER)
                && walkable(w,desk(center));
    }

    private static boolean walkable(ServerLevel w, BlockPos feet) {
        return w.hasChunkAt(feet)
                && w.getBlockState(feet.below()).is(LunarTimber.local(LunarDistricts.Kind.BELL).planks)
                && w.isEmptyBlock(feet) && w.isEmptyBlock(feet.above());
    }

    record Beds(int ready, int growing, int dry, int empty, BlockPos nearest) {}

    static Beds inspect(ServerLevel w, BlockPos center, ServerPlayer visitor) {
        int ready=0,growing=0,dry=0,empty=0;
        BlockPos nearest=null;
        for (int x=12;x<=18;x+=3) for (int z=14;z<=19;z+=5) {
            var pos=center.offset(x,-1,z);
            if (!w.hasChunkAt(pos)) continue;
            var state=w.getBlockState(pos);
            if (!state.is(Bellwater.TRAY)) continue;
            int stage=state.getValue(Bellwater.COLONY);
            // A mature basket can still be collected after draining. Open water
            // is required for new growth, as in Bellwater.useWithoutItem.
            if (stage==3) {
                ready++;
                if (nearest==null || pos.distToCenterSqr(visitor.position())<nearest.distToCenterSqr(visitor.position()))
                    nearest=pos;
            } else if (!state.getFluidState().is(Fluids.WATER) || !Bellwater.hasOpenWater(w,pos)) dry++;
            else if (stage==0) empty++;
            else growing++;
        }
        return new Beds(ready,growing,dry,empty,nearest);
    }

    record Tally(int loads, Component contents) {}

    static Tally tally(ServerPlayer visitor) {
        var hold=MarketSkiff.pilotedBy(visitor);
        if (hold==null) return null;
        int loads=0;
        var contents=Component.empty();
        for (var order:MarketSkiff.orders()) {
            int carried=hold.countItem(order.goods());
            loads+=carried/order.count();
            if (!contents.getSiblings().isEmpty()) contents.append("  ·  ");
            contents.append(order.goods().getDefaultInstance().getHoverName()).append(" "+carried+"/"+order.count());
        }
        return new Tally(loads,contents);
    }

    static void ask(Lunaryan hand, ServerPlayer p, BlockPos center) {
        var w=p.level();
        if (center.equals(BlockPos.ZERO) || !w.dimension().equals(Spaceflight.MOON)
                || !hand.blockPosition().closerThan(desk(center),13) || !staffedPier(w,center)) {
            say(p,"shore_closed");
            return;
        }
        hand.getLookControl().setLookAt(p,40,30);
        var manifest=tally(p);
        if (manifest!=null) {
            say(p,"shore_tally",manifest.contents,manifest.loads);
            if (manifest.loads>0) {
                say(p,"shore_sell");
                mark(p,counter(center).above(2));
                return;
            }
        }
        var beds=inspect(w,center,p);
        say(p,"shore_beds",beds.ready,beds.growing,beds.dry,beds.empty);
        if (beds.nearest!=null) {
            say(p,beds.nearest.getZ()<center.getZ()+15 ? "shore_north" : "shore_south",
                    beds.nearest.getX(),beds.nearest.getZ());
            mark(p,beds.nearest.above());
        } else if (beds.dry>0) say(p,"shore_water");
        else if (beds.empty>0) say(p,"shore_seed");
        else if (beds.growing>0) say(p,"shore_growing");
        else say(p,"shore_closed");
    }

    private static void mark(ServerPlayer p, BlockPos pos) {
        p.level().sendParticles(p,ParticleTypes.END_ROD,false,true,pos.getX()+.5,pos.getY()+.27,
                pos.getZ()+.5,18,.18,.15,.18,.006);
    }

    // One outbound inspection facing the north beds, a watch at the mouth,
    // then the south beds and the cargo desk. The same routine resumes on reload.
    record Stop(int x,int z) {}
    private static final Stop[] ROUTE={new Stop(20,15),new Stop(18,14),new Stop(15,14),new Stop(12,14),
            new Stop(10,15),new Stop(12,19),new Stop(15,19),new Stop(18,19)};
    static Stop stopAt(long time) {
        return ROUTE[Math.floorMod(Math.floorDiv(time,300),ROUTE.length)];
    }

    /** This is a one-block-wide, straight jetty over open water. Steer along
     * its centerline only. Never search for a path through a boat or a bed. */
    static final class Walk extends Goal {
        private final Lunaryan hand;
        private final Supplier<BlockPos> home;
        private long check;
        private Stop stop;
        Walk(Lunaryan hand, Supplier<BlockPos> home) {
            this.hand=hand;
            this.home=home;
            setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public boolean canUse() {
            if (!(hand.level() instanceof ServerLevel w)) return false;
            if (w.getGameTime()<check) return false;
            check=w.getGameTime()+20;
            var c=home.get();
            if (c.equals(BlockPos.ZERO) || w.getNearestPlayer(hand,2)!=null || !staffedPier(w,c)) return false;
            stop=stopAt(w.getServer().overworld().getOverworldClockTime());
            var feet=hand.blockPosition();
            int x=feet.getX()-c.getX();
            if (feet.getY()!=c.getY()+1 || feet.getZ()!=c.getZ()+15 || x<10 || x>20) return false;
            for (int i=Math.min(x,stop.x);i<=Math.max(x,stop.x);i++) {
                if (!walkable(w,c.offset(i,1,15))) return false;
            }
            return true;
        }
        @Override public boolean canContinueToUse() { return hand.level().getGameTime()<check; }
        @Override public void tick() {
            var c=home.get();
            double x=c.getX()+stop.x+.5, z=c.getZ()+15.5;
            if (Math.abs(x-hand.getX())>.21) {
                var next=hand.blockPosition().offset(Integer.compare(c.getX()+stop.x,hand.getBlockX()),0,0);
                if (walkable((ServerLevel)hand.level(),next))
                    hand.getMoveControl().setWantedPosition(x,c.getY()+1,z,.72);
            } else if (stop.z==15) {
                hand.getLookControl().setLookAt(x+(stop.x==20 ? 3 : -3),c.getY()+2,z);
            } else {
                hand.getLookControl().setLookAt(x,c.getY()-.4,c.getZ()+stop.z+.5);
            }
        }
    }
}
