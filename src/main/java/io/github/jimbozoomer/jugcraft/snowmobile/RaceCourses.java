package io.github.jimbozoomer.jugcraft.snowmobile;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Only the driver is timed. No world scans, per-course tickers, or client-submitted scores. */
public final class RaceCourses {
    private RaceCourses() {}
    private static final Map<UUID,Ride> rides=new HashMap<>();
    private static final Map<UUID,String> selected=new HashMap<>();
    private static final class Ride {
        final UUID boat;
        final String dimension;
        Vec3 previous;
        String edition="";
        RaceRun run;
        long splitUntil;
        String split="";
        Ride(ServerPlayer p) {
            boat=p.getVehicle().getUUID();
            dimension=dimension(p);
            previous=p.getVehicle().position();
        }
    }

    static void register() {
        RaceBoard.register();
        RaceSurvey.register();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for (ServerPlayer p:server.getPlayerList().getPlayers()) {
                tick(p);
                if (server.getTickCount()%10==0) RaceSurvey.preview(p);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{
            var id=handler.getPlayer().getUUID();
            rides.remove(id); selected.remove(id); RaceSurvey.clear(id);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{
            rides.clear(); selected.clear(); RaceSurvey.clearAll();
        });
    }

    static String dimension(ServerPlayer p) { return p.level().dimension().identifier().toString(); }
    static String signKey(String dimension,BlockPos at) { return dimension+"/"+at.asLong(); }
    static void say(ServerPlayer p,String message) { p.sendSystemMessage(Component.literal(message)); }
    static Component link(String label,String command) {
        return Component.literal("["+label+"]").withStyle(style->style.withColor(ChatFormatting.AQUA)
            .withUnderlined(true).withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/icerace "+command)));
    }
    static String summary(RaceCourse c) {
        return (c.loop()?c.laps()+" lap"+(c.laps()==1?"":"s"):"Point to point")
            +"   /   "+c.gates().size()+" gates   /   "+(c.bounded()?"Track limits":"Gates only");
    }
    static void select(ServerPlayer p,@Nullable String course) {
        rides.remove(p.getUUID());
        if (course==null) selected.remove(p.getUUID()); else selected.put(p.getUUID(),course);
    }
    public static void stop(ServerPlayer p) { rides.remove(p.getUUID()); }

    static String category(ServerPlayer p) {
        var boat=p.getVehicle();
        if (boat==null || boat.getFirstPassenger()!=p || p.isSpectator() || !p.isAlive()) return "";
        if (boat instanceof IceSkiff skiff) return skiff.race().cc+" cc";
        if (!(boat instanceof AbstractBoat)) return "";
        // Modded hulls can have their own propulsion. Keep vanilla records comparable.
        if (!BuiltInRegistries.ENTITY_TYPE.getKey(boat.getType()).getNamespace().equals("minecraft")) return "Other";
        return boat instanceof AbstractChestBoat ? "Chest boat" : "Boat";
    }

    private static void end(ServerPlayer p,String why) {
        rides.remove(p.getUUID());
        p.sendOverlayMessage(Component.literal(why).withStyle(ChatFormatting.YELLOW));
    }

    private static void tick(ServerPlayer p) {
        UUID id=p.getUUID();
        String type=category(p);
        if (type.isEmpty()) { rides.remove(id); return; }
        var boat=p.getVehicle();
        Ride ride=rides.get(id);
        if (ride==null || !ride.boat.equals(boat.getUUID()) || !ride.dimension.equals(dimension(p))) {
            rides.put(id,new Ride(p));
            return;
        }
        Vec3 from=ride.previous,to=boat.position();
        ride.previous=to;
        if (from.distanceToSqr(to)>64) {
            if (ride.run!=null) end(p,"Race stopped after a jump in position.");
            return;
        }
        long tick=p.level().getGameTime();
        RaceBook book=RaceBook.get(p.level().getServer());
        double begin=0;
        boolean started=false;
        if (ride.run==null) {
            if (from.equals(to)) return;
            String choice=selected.get(id);
            double earliest=2;
            boolean shared=false;
            for (String key:book.latest.keySet()) {
                if (!book.open(key) || (choice!=null && !choice.equals(key))) continue;
                String edition=book.current(key);
                RaceCourse course=book.editions.get(edition);
                if (!course.dimension().equals(ride.dimension)) continue;
                double hit=course.gates().getFirst().crossing(from,to);
                if (hit<0) continue;
                if (Math.abs(hit-earliest)<1e-6) shared=true;
                else if (hit<earliest) { earliest=hit; ride.edition=edition; shared=false; }
            }
            if (earliest>1) return;
            if (shared) {
                say(p,"Shared start. Use /icerace select <course> and cross again. /icerace list shows the courses.");
                return;
            }
            begin=earliest;
            ride.run=new RaceRun(book.editions.get(ride.edition),RaceRun.at(tick,begin));
            ride.splitUntil=0;
            started=true;
        }
        String key=ride.edition.substring(0,ride.edition.indexOf('@'));
        if (!book.open(key) || !book.current(key).equals(ride.edition)) {
            end(p,"This course changed or closed. Start a new run.");
            return;
        }
        RaceRun run=ride.run;
        var step=run.move(from,to,tick,begin);
        String next=gateName(run.course,run.next());
        switch (step.event()) {
            case OUTSIDE -> end(p,"Outside track limits. Return to the start.");
            case EXPIRED -> end(p,"Run expired. Return to the start.");
            case FINISH -> {
                if (step.elapsed()<=0) { end(p,"Return to the start."); return; }
                boolean best=book.finish(ride.edition,type,id,p.getGameProfile().name(),step.elapsed());
                var result=Component.literal(p.getGameProfile().name()+"   /   "+key+"   /   "+type+"   /   "
                    +RaceCourse.time(step.elapsed())+(best?"   Personal best":"")).withStyle(ChatFormatting.GOLD);
                p.sendSystemMessage(result.copy().append("  ").append(link("Standings","board "+ride.edition.replace('@',' '))));
                for (var viewer:p.level().players())
                    if (viewer!=p && viewer.distanceToSqr(p)<=24*24) viewer.sendOverlayMessage(result);
                p.level().playSound(null,p.blockPosition(),SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,.55F,1.4F);
                ride.splitUntil=0;
                if (!run.rolling()) ride.run=null;
            }
            case LAP, SPLIT -> {
                String event=step.event()==RaceRun.Event.LAP ? "Lap "+(run.lap()-1)+" complete" : "Gate "+(run.next()==0?run.course.gates().size():run.next());
                ride.splitUntil=tick+40;
                ride.split=event+"  "+RaceCourse.time(step.elapsed());
                if (step.event()==RaceRun.Event.LAP) say(p,key+"   /   "+ride.split);
            }
            default -> {}
        }
        if (ride.run!=null && (started || tick%5==0 || step.event()!=RaceRun.Event.RIDING)) {
            String lap=run.course.loop()?"   "+run.lap()+"/"+run.course.laps():"";
            int distance=(int)Math.round(to.distanceTo(run.course.gates().get(run.next()).middle()));
            String label=tick<ride.splitUntil?ride.split:key+"   "+type+lap;
            p.sendOverlayMessage(Component.literal(label+"   "+RaceCourse.time(run.elapsed(tick))
                +"   →   "+next+"  "+distance+" m").withStyle(ChatFormatting.AQUA));
        }
    }

    static String gateName(RaceCourse c,int i) {
        if (i==0) return c.loop()?"start / finish":"start";
        if (!c.loop() && i==c.gates().size()-1) return "finish";
        return "gate "+(i+1);
    }
}
