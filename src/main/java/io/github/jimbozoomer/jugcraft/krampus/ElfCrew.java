package io.github.jimbozoomer.jugcraft.krampus;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Crew names persist on disk. The compact numeric value is only for the matching client. */
public enum ElfCrew {
    RUNNERS("runners"), TINS("tins"), CHOIR("choir"), STARS("stars");

    private static final ElfCrew[] ALL=values();
    public final String id;

    ElfCrew(String id) { this.id=id; }

    public String standard() { return id+"_colors"; }
    static ElfCrew random(RandomSource random) { return ALL[random.nextInt(ALL.length)]; }
    static ElfCrew fromIndex(int index) { return index>=0 && index<ALL.length ? ALL[index] : null; }
    static ElfCrew named(String id) {
        for (var crew:ALL) if (crew.id.equals(id)) return crew;
        return null;
    }

    void rally(ServerLevel world, WinterCourt captain, WinterCourt friend) {
        switch (this) {
            case RUNNERS -> friend.addEffect(new MobEffectInstance(MobEffects.SPEED,80,0),captain);
            case TINS -> friend.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,100,0),captain);
            case CHOIR -> friend.heal(4);
            case STARS -> friend.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,120,0),captain);
        }
        var particle=switch (this) {
            case RUNNERS -> ParticleTypes.CLOUD;
            case TINS -> ParticleTypes.SNOWFLAKE;
            case CHOIR -> ParticleTypes.HEART;
            case STARS -> ParticleTypes.END_ROD;
        };
        world.sendParticles(particle,friend.getX(),friend.getEyeY(),friend.getZ(),6,.2,.2,.2,0);
    }
}
