package io.github.jimbozoomer.jugcraft.snowmobile;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

public final class RaceCourseGameTests {
    private static RaceCourse.Gate gate(double z) {
        return new RaceCourse.Gate(new Vec3(3,100,z),new Vec3(-3,100,z),2.5);
    }

    @GameTest public void bridgeOverTunnel(GameTestHelper h) {
        var gates=new ArrayList<RaceCourse.Gate>();
        for (int i=0;i<32;i++) {
            double t=Math.PI*i/16;
            Vec3 mid=new Vec3(30*Math.sin(t),100+5*(1-Math.cos(t)),18*Math.sin(2*t));
            Vec3 left=new Vec3(36*Math.cos(2*t),0,-30*Math.cos(t)).normalize().scale(2);
            gates.add(new RaceCourse.Gate(mid.add(left),mid.subtract(left),2.5));
        }
        var course=new RaceCourse("minecraft:overworld",gates,true,2,true);
        h.assertTrue(course.issue().isEmpty(),"Figure eight should publish. "+course.issue());
        var lower=gates.getFirst();
        var upper=gates.get(16);
        for (var g:List.of(lower,upper)) {
            var other=g==lower?upper:lower;
            var a=g.middle().subtract(g.forward());
            var b=g.middle().add(g.forward());
            h.assertTrue(g.crossing(a,b)>.49 && g.crossing(a,b)<.51,"Forward crossing at own height");
            h.assertTrue(g.crossing(b,a)<0 && other.crossing(a,b)<0,"Ignore reverse and wrong deck");
            h.assertTrue(!course.contains(g==lower?16:0,g.middle(),b),"Other deck cannot excuse a shortcut");
        }
        var run=new RaceRun(course,0);
        for (int i=0;i<64;i++) {
            var a=gates.get(i%32).middle();
            var b=gates.get((i+1)%32).middle();
            var step=run.move(a,b,i+1,0);
            var expected=i==63?RaceRun.Event.FINISH:i==31?RaceRun.Event.LAP:RaceRun.Event.SPLIT;
            h.assertTrue(step.event()==expected && step.elapsed()==(i+1)*1000L,"Ordered crossing "+i+" "+step);
        }
        h.assertTrue(run.rolling() && run.lap()==1 && run.next()==1,"Rolling start on next run");
        var flat=new RaceCourse(course.dimension(),gates.stream().map(g->new RaceCourse.Gate(
            new Vec3(g.left().x,100,g.left().z),new Vec3(g.right().x,100,g.right().z),2.5)).toList(),true,1,true);
        var sameLevel=new RaceRun(flat,0);
        for (int i=0;i<32;i++) {
            var step=sameLevel.move(flat.gates().get(i).middle(),flat.gates().get(flat.next(i)).middle(),i+1,0);
            h.assertTrue(step.event()==(i==31?RaceRun.Event.FINISH:RaceRun.Event.SPLIT),"Same-level crossing must respect order");
        }
        h.succeed();
    }

    @GameTest public void turnsBanksLimitsAndSplits(GameTestHelper h) {
        var gates=List.of(gate(0),gate(2),gate(4));
        var c=new RaceCourse("overworld",gates,false,1,true);
        var a=new Vec3(0,100,-1);
        var b=new Vec3(0,100,7);
        double start=gates.getFirst().crossing(a,b);
        var step=new RaceRun(c,RaceRun.at(100,start)).move(a,b,100,start);
        h.assertTrue(step.event()==RaceRun.Event.FINISH && step.elapsed()==500,"Count two gates in the start tick, exclude overshoot");
        h.assertTrue(RaceCourse.time(step.elapsed()).equals("0:00.025"),"Interpolated time");
        var cut=new RaceRun(c,0).move(gate(0).middle(),new Vec3(3.02,100,1),1,0);
        h.assertTrue(cut.event()==RaceRun.Event.OUTSIDE,"Leaving a side invalidates the whole run");
        var loose=new RaceCourse("overworld",gates,false,1,false);
        var missed=new RaceRun(loose,0);
        missed.move(new Vec3(8,100,1),new Vec3(8,100,3),1,0);
        missed.move(new Vec3(0,100,3),new Vec3(0,100,5),2,0);
        h.assertTrue(missed.next()==1,"Cannot skip a gate even with limits off");
        h.assertTrue(!new RaceCourse("overworld",List.of(gate(0),gate(2).flipped()),false,1,true).issue().isEmpty(),"Reject a twisted boundary");
        var bank=new RaceCourse.Gate(new Vec3(5,106,10),new Vec3(-5,102,10),1);
        var ramp=new RaceCourse("overworld",List.of(gate(0),bank),false,1,true);
        h.assertTrue(ramp.contains(0,gate(0).right(),bank.left()),"Sloping, widening road across the triangle seam");
        h.assertTrue(!ramp.contains(0,gate(0).middle(),bank.middle().add(0,1.1,0)),"Respect reduced clearance");
        h.assertTrue(bank.crossing(new Vec3(4,102,9),new Vec3(4,102,11))<0,"Respect the high side of a bank");
        h.succeed();
    }

    @GameTest public void personalBestsAndArchives(GameTestHelper h) {
        var b=new RaceBook();
        var sprint=new RaceCourse("overworld",List.of(gate(0),gate(10)),false,1,true);
        b.draft("port",sprint);
        String first=b.publish("port");
        UUID rider=UUID.randomUUID();
        b.finish(first,"Boat",rider,"old",3000);
        b.finish(first,"Boat",rider,"new",4000);
        b.finish(first,"50 cc",rider,"new",1000);
        for (int i=0;i<11;i++) b.finish(first,"Boat",UUID.randomUUID(),"driver"+i,200+i/2);
        var table=RaceBoard.table(b.scores(first,"Boat"),rider.toString());
        h.assertTrue(table.rows().size()==10 && table.total()==12 && table.rows().get(1).rank()==1,"Top ten and tied ranks");
        h.assertTrue(table.personal().rank()==12 && table.personal().name().equals("new") && table.personal().time()==3000,"Own best survives a rename and slower run");
        b.draft("port",sprint);
        h.assertTrue(b.publish("port").equals(first),"Unchanged publication keeps records");
        b.draft("port",new RaceCourse("overworld",List.of(gate(0),gate(11)),false,1,true));
        String second=b.publish("port");
        b.draft("other",sprint);
        b.signs.put("overworld/1","port");
        var json=RaceBook.CODEC.encodeStart(JsonOps.INSTANCE,b).getOrThrow();
        var restored=RaceBook.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow();
        var nbt=RaceBook.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,restored).getOrThrow();
        restored=RaceBook.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,nbt).getOrThrow();
        h.assertTrue(restored.open("port") && restored.current("port").equals(second) && !second.equals(first),"Published edition");
        h.assertTrue(restored.scores(second,"Boat").isEmpty() && restored.scores(first,"Boat").size()==12,"Archived standings");
        h.assertTrue(restored.scores(first,"50 cc").size()==1 && restored.scores(first,"150 cc").isEmpty(),"Independent classes");
        h.assertTrue(restored.signs.equals(b.signs) && restored.drafts.equals(b.drafts),"Signs and unfinished drafts persist");
        h.succeed();
    }
}
