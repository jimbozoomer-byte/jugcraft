package io.github.jimbozoomer.jugcraft.krampus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A warning and its hit test share frozen geometry. No invisible following circles. */
record WinterRite(Pattern pattern, List<Zone> zones, int duration, float damage) {
    enum Pattern {
        TOLL(ParticleTypes.SNOWFLAKE), DRIFTS(ParticleTypes.END_ROD), HALO(ParticleTypes.SOUL_FIRE_FLAME),
        WALTZ(ParticleTypes.CHERRY_LEAVES), PARADE(ParticleTypes.CRIT), WAX(ParticleTypes.FLAME),
        PARCELS(ParticleTypes.HAPPY_VILLAGER);
        final ParticleOptions particle;
        Pattern(ParticleOptions particle) { this.particle=particle; }
    }

    // A positive length marks a narrow lane running along (dx,dz). Otherwise an annulus or disc.
    record Zone(Vec3 center, double inner, double radius, double dx, double dz, double length) {
        static Zone ring(Vec3 center,double inner,double radius) { return new Zone(center,inner,radius,0,0,0); }
        static Zone lane(Vec3 center,double dx,double dz,double length) { return new Zone(center,0,1.7,dx,dz,length); }

        boolean contains(Vec3 feet) {
            double x=feet.x-center.x,z=feet.z-center.z;
            if (Math.abs(feet.y-center.y)>3.5) return false;
            if (length>0) return Math.abs(dx*x+dz*z)<=length && Math.abs(dx*z-dz*x)<=radius;
            double r=x*x+z*z;
            return r>=inner*inner && r<=radius*radius;
        }

        void outline(Level world,ParticleOptions kind) {
            if (length>0) {
                for (int i=0;i<=24;i++) for (int side:new int[]{-1,1}) {
                    double t=length*(i/12.0-1);
                    dot(world,kind,dx*t-dz*radius*side,dz*t+dx*radius*side);
                }
                for (int side:new int[]{-1,1}) for (int k=-1;k<=1;k++)
                    dot(world,kind,dx*length*side-dz*k*radius/2,dz*length*side+dx*k*radius/2);
                return;
            }
            circle(world,kind,radius);
            if (inner>0) circle(world,kind,inner);
            else dot(world,kind,0,0);
        }

        private void circle(Level world,ParticleOptions kind,double r) {
            int points=Math.max(18,(int)Math.ceil(5*r));
            for (int i=0;i<points;i++) {
                double a=i*Math.PI*2/points;
                dot(world,kind,r*Math.cos(a),r*Math.sin(a));
            }
        }

        private void dot(Level world,ParticleOptions kind,double x,double z) {
            world.addParticle(kind,true,true,center.x+x,center.y+.28,center.z+z,0,0,0);
        }
    }

    static WinterRite plan(WinterCourt caster, ServerLevel world, int turn, int phase, boolean crowned) {
        var origin=caster.position();
        var aim=caster.getTarget().position();
        var zones=new ArrayList<Zone>();
        Pattern p;
        int ticks=40;
        float hit=10;
        switch (caster.lord()) {
            case DIVA -> {
                p=Pattern.WALTZ;
                // Three beats form a triangle around the dancer, with a way out between the petals.
                for (int i=0;i<3;i++) {
                    double a=(turn%2)*Math.PI/3+i*Math.PI*2/3;
                    zones.add(Zone.ring(aim.add(2.2*Math.cos(a),0,2.2*Math.sin(a)),0,2.75));
                }
                ticks=34;
            }
            case REGENT -> {
                p=Pattern.PARADE;
                double x=aim.x-origin.x,z=aim.z-origin.z,n=Math.hypot(x,z);
                if (n<.01) { x=1; z=0; n=1; }
                zones.add(Zone.lane(aim,x/n,z/n,11));
                zones.add(Zone.lane(aim,-z/n,x/n,11));
                hit=15;
            }
            case MISER -> {
                p=Pattern.WAX;
                zones.add(Zone.ring(aim,0,4.25));
                zones.add(Zone.ring(origin,0,3));
            }
            case IMPOSTOR -> {
                p=Pattern.PARCELS;
                marked(world,caster,zones,aim,3.25);
                zones.add(Zone.ring(aim.add(4,0,0),0,2));
                zones.add(Zone.ring(aim.add(-4,0,0),0,2));
                hit=12;
            }
            case KING -> {
                // A distant target still has to move. Late bells alternate a safe center and marked feet.
                if (phase>=2 && turn%3==2) {
                    p=Pattern.HALO;
                    zones.add(Zone.ring(origin,3,11));
                } else if (turn%3==1 || origin.distanceToSqr(aim)>64) {
                    p=Pattern.DRIFTS;
                    marked(world,caster,zones,aim,phase>=2?4.25:3.5);
                } else {
                    p=Pattern.TOLL;
                    zones.add(Zone.ring(origin,0,6));
                }
                ticks=44-phase*5-(crowned?3:0);
                hit=14+phase*2+(crowned?3:0);
            }
            default -> throw new IllegalStateException();
        }
        return new WinterRite(p,List.copyOf(zones),ticks,hit);
    }

    private static void marked(ServerLevel world,WinterCourt caster,List<Zone> zones,Vec3 aim,double r) {
        zones.add(Zone.ring(aim,0,r));
        world.getEntitiesOfClass(ServerPlayer.class,caster.getBoundingBox().inflate(23),WinterRite::eligible).stream()
            .sorted(Comparator.comparingDouble(p->caster.distanceToSqr(p))).filter(caster::hasLineOfSight)
            .filter(p->zones.stream().noneMatch(z->z.center.distanceToSqr(p.position())<4))
            .limit(3).forEach(p->zones.add(Zone.ring(p.position(),0,r)));
    }

    private static boolean eligible(ServerPlayer p) { return p.isAlive() && !p.isCreative() && !p.isSpectator(); }

    Component warning() {
        return Component.translatable("message.jugcraft.krampus."+pattern.name().toLowerCase(java.util.Locale.ROOT));
    }

    void signal(ServerLevel world,WinterCourt caster,int remaining) {
        if (remaining==duration || remaining==duration/2 || remaining==0)
            caster.playSound(SoundEvents.BELL_BLOCK,2f,remaining==0?.55f:remaining==duration?.85f:1.1f);
        if (remaining==duration || remaining%6==0) new CourtWarning(pattern,zones,remaining<=12).send(world,caster);
    }

    void resolve(ServerLevel world, WinterCourt caster) {
        for (var player:world.getEntitiesOfClass(ServerPlayer.class,caster.getBoundingBox().inflate(48),WinterRite::eligible)) {
            if (zones.stream().noneMatch(z->z.contains(player.position())) || !caster.hasLineOfSight(player)) continue;
            var source=caster.damageSources().mobAttack(caster);
            if (!player.hurtServer(world,source,damage)) continue;
            switch (pattern) {
                case WAX -> caster.heal(8);
                case PARADE, PARCELS -> player.knockback(.85,caster.getX()-player.getX(),caster.getZ()-player.getZ(),source,damage);
                default -> player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,45,1),caster);
            }
        }
    }
}
