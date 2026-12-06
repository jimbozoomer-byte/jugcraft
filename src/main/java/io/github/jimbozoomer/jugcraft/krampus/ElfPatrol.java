package io.github.jimbozoomer.jugcraft.krampus;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A natural spawn group shares a pennant. No chunk tickets, player timers or extra spawns. */
final class ElfPatrol extends Goal {
    record Band(UUID leader,ElfCrew crew) implements SpawnGroupData {}
    private final WinterCourt elf;
    private UUID captain;
    private WinterCourt nearby;
    private int missing, retry, rally;

    ElfPatrol(WinterCourt elf) {
        this.elf=elf;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    SpawnGroupData enlist(SpawnGroupData group) {
        if (group instanceof Band band) {
            captain=band.leader();
            elf.crew(band.crew());
        } else if (elf.getType()==Krampus.ELF) {
            elf.captain(true);
            elf.crew(ElfCrew.random(elf.getRandom()));
            return new Band(elf.getUUID(),elf.crew());
        }
        return group;
    }

    void save(ValueOutput out) {
        if (captain!=null) out.store("HollowCaptain",UUIDUtil.CODEC,captain);
        if (elf.crew()!=null) out.putString("HollowCrew",elf.crew().id);
        if (elf.isCaptain()) out.putBoolean("HollowPennant",true);
    }

    void read(ValueInput in) {
        captain=in.read("HollowCaptain",UUIDUtil.CODEC).orElse(null);
        elf.captain(in.getBooleanOr("HollowPennant",false));
        elf.crew(ElfCrew.named(in.getStringOr("HollowCrew","")));
        if (elf.isCaptain() && elf.crew()==null) elf.crew(ElfCrew.RUNNERS);
        nearby=null;
    }

    void update(ServerLevel world) {
        if ((elf.tickCount+elf.getId())%20!=0) return;
        if (elf.isCaptain()) {
            if (elf.getTarget()!=null && --rally<=0) {
                rally=12;
                elf.playSound(SoundEvents.BELL_BLOCK,1.2f,1.7f);
                for (var friend:world.getEntitiesOfClass(WinterCourt.class,elf.getBoundingBox().inflate(11),
                        e->e==elf || e.patrolFollows(elf.getUUID()))) {
                    if (friend.isAlive() && elf.distanceToSqr(friend)<=121) elf.crew().rally(world,elf,friend);
                }
            }
            return;
        }
        if (captain!=null) {
            nearby=world.getEntity(captain) instanceof WinterCourt e && e.isAlive() && e.isCaptain()
                && e.distanceToSqr(elf)<40*40 ? e : null;
            if (nearby==null) {
                if (++missing>=10) captain=null;
                return;
            }
            missing=0;
            // Rouse the band only when the other elf can actually see the quarry.
            alert(nearby,elf);
            alert(elf,nearby);
        } else if (--retry<=0) {
            retry=5;
            for (var leader:world.getEntitiesOfClass(WinterCourt.class,elf.getBoundingBox().inflate(12),
                    e->e.isAlive() && e.isCaptain()).stream()
                    .sorted(Comparator.comparingDouble(e->elf.distanceToSqr(e))).toList()) {
                if (world.getEntitiesOfClass(WinterCourt.class,leader.getBoundingBox().inflate(32),
                        e->e.patrolFollows(leader.getUUID())).size()>=3) continue;
                captain=leader.getUUID();
                elf.crew(leader.crew());
                nearby=leader;
                missing=0;
                break;
            }
        }
    }

    private static void alert(WinterCourt source, WinterCourt friend) {
        var target=source.getTarget();
        if (target!=null && friend.getTarget()==null && friend.distanceToSqr(target)<28*28
                && friend.canAttack(target) && friend.hasLineOfSight(target)) friend.setTarget(target);
    }

    boolean follows(UUID id) { return id.equals(captain); }

    private net.minecraft.world.phys.Vec3 destination;
    private double heading;
    private int legs, resumeAt, timeout;

    @Override public boolean canUse() {
        if (elf.getTarget()!=null) return false;
        if (!elf.isCaptain()) return nearby!=null && nearby.isAlive() && elf.distanceToSqr(nearby)>25;
        if (elf.tickCount<resumeAt) return false;
        resumeAt=elf.tickCount+40;
        // Walk several short legs in a consistent direction, with pauses for stragglers.
        // Turn away from the crossing rather than leading a patrol straight through it.
        if (legs<=0) {
            heading=elf.getRandom().nextDouble()*Math.PI*2;
            legs=3+elf.getRandom().nextInt(3);
        }
        if (Math.abs(elf.getX())<40 && Math.abs(elf.getZ())<40)
            heading=Math.atan2(elf.getZ(),elf.getX());
        var aim=elf.position().add(36*Math.cos(heading),0,36*Math.sin(heading));
        destination=LandRandomPos.getPosTowards(elf,12,5,aim);
        if (destination==null || destination.distanceToSqr(elf.position())<16
                || !elf.level().hasChunkAt(net.minecraft.core.BlockPos.containing(destination))) {
            legs=0;
            return false;
        }
        legs--;
        return true;
    }

    @Override public boolean canContinueToUse() {
        if (elf.getTarget()!=null) return false;
        if (elf.isCaptain()) return elf.tickCount<timeout && !elf.getNavigation().isDone();
        return nearby!=null && nearby.isAlive() && elf.distanceToSqr(nearby)>7;
    }

    private int repath;
    @Override public void start() {
        repath=0;
        if (elf.isCaptain()) {
            timeout=elf.tickCount+150;
            if (!elf.getNavigation().moveTo(destination.x,destination.y,destination.z,.73)) legs=0;
        }
    }
    @Override public void stop() {
        elf.getNavigation().stop();
        resumeAt=elf.tickCount+25+elf.getRandom().nextInt(35);
    }
    @Override public void tick() {
        if (elf.isCaptain() || nearby==null || --repath>0) return;
        repath=adjustedTickDelay(24);
        if (!elf.getNavigation().moveTo(nearby,.96)) {
            var step=LandRandomPos.getPosTowards(elf,8,4,nearby.position());
            if (step!=null) elf.getNavigation().moveTo(step.x,step.y,step.z,.96);
        }
    }
}
