package io.github.jimbozoomer.jugcraft.menagerie;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Local pose cues from visible movement and footing. No path, collision, drops or terrain changes. */
public final class HabitatMotion {
    public enum Pose { NONE, FLAP, BURY, DIG, BURROW, BASK, FIN, STRANDED }
    private Pose pose=Pose.NONE;
    private int age,quiet;
    private boolean supported,sand,dirt,sunny;
    private Vec3 previous;
    private float fast,oldFast,weight,oldWeight;

    static boolean tracks(String id) {
        return switch(id) {
            case "wildlife_duck","wildlife_ostrich","wildlife_tortoise","wildlife_mole","wildlife_komodo_dragon",
                    "wildlife_ray","wildlife_anglerfish","wildlife_great_white_shark","wildlife_jellyfish" -> true;
            default -> false;
        };
    }
    public Pose pose() { return pose; }
    public float time(float partial) { return age+partial; }
    public float fast(float partial) { return Mth.lerp(partial,oldFast,fast); }
    public float weight(float partial) { return Mth.lerp(partial,oldWeight,weight); }

    void tick(MenagerieAnimal a) {
        Vec3 now=a.position();
        double speed=previous==null?0:now.distanceTo(previous);
        previous=now;
        String id=a.species().id();
        boolean wet=a.isInWater();
        oldFast=fast;
        // Remote mobs interpolate positions. Server velocity alone misses most swimming.
        boolean sprinter=id.equals("wildlife_anglerfish")||id.equals("wildlife_great_white_shark");
        float target=sprinter && !a.isBaby() && wet && speed<1?Mth.clamp(((float)speed-.065f)/.14f,0,1):0;
        fast=Mth.approach(fast,target,.14f);
        boolean free=a.isAlive()&&!a.isPassenger()&&!a.isVehicle()&&!a.sitting()&&!a.isAggressive()
                && a.hurtTime==0&&a.getSwingAnimation(1)==0&&a.recoveredActionTime(0)<0&&a.musicBlend(0)<.05f;
        if(!wet && (a.tickCount%6==1 || speed>.02)) {
            BlockPos below=BlockPos.containing(now.x,now.y-.025,now.z);
            var l=a.level();
            var ground=l.getBlockState(below);
            supported=a.onGround()||!ground.getCollisionShape(l,below).isEmpty();
            sand=ground.is(BlockTags.SAND);
            // In 26.3 the dirt tag excludes ordinary grass, podzol and mycelium.
            dirt=ground.is(BlockTags.DIRT)||ground.is(Blocks.GRASS_BLOCK)
                    ||ground.is(Blocks.PODZOL)||ground.is(Blocks.MYCELIUM);
            sunny=id.equals("wildlife_komodo_dragon")&&l.isBrightOutside()&&l.canSeeSky(a.blockPosition())&&!l.isRainingAt(a.blockPosition());
        }
        boolean settled=free&&speed<.012&&a.walkAnimation.speed()<.06f;
        quiet=settled?Math.min(1000,quiet+1):0;
        // Start each full sequence at its first key. Stagger neighbors without a world scan or a timer packet.
        int cycle=Math.floorMod(a.tickCount+(int)a.getUUID().getLeastSignificantBits(),280);
        Pose wanted=Pose.NONE;
        if(!a.isBaby() && free) {
            if(wet && id.equals("wildlife_ray") && fast<.15f && cycle<122)wanted=Pose.FIN;
            else if(!wet && !supported && (id.equals("wildlife_duck")||id.equals("wildlife_ostrich")))wanted=Pose.FLAP;
            else if(!wet && supported) {
                if(id.equals("wildlife_jellyfish"))wanted=Pose.STRANDED;
                else if(quiet>=24)wanted=switch(id) {
                    case "wildlife_komodo_dragon" -> sunny?Pose.BASK:Pose.NONE;
                    case "wildlife_mole" -> dirt && (cycle==0||pose==Pose.BURROW&&age<51)?Pose.BURROW:Pose.NONE;
                    case "wildlife_ostrich" -> sand && (cycle==0||pose==Pose.BURY&&age<57)?Pose.BURY:Pose.NONE;
                    case "wildlife_tortoise" -> sand && cycle<80?Pose.DIG:Pose.NONE;
                    default -> Pose.NONE;
                };
            }
        }
        oldWeight=weight;
        if(wanted==pose)age++;
        else if(wanted!=Pose.NONE || pose==Pose.BURROW || pose==Pose.BURY || !free || wet!=(pose==Pose.FIN)) {
            pose=wanted;
            age=0;
            oldWeight=weight=0;
        }
        weight=Mth.approach(weight,wanted==Pose.NONE?0:1,.16f);
        if(wanted==Pose.NONE && weight==0 && pose!=Pose.NONE) {
            pose=Pose.NONE;
            age=0;
        }
    }
}
