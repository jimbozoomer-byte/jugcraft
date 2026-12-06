package io.github.jimbozoomer.jugcraft.krampus;

import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

/** One reusable invitation stone per household. The original bellstone still accepts ordinary seals. */
public enum CourtLord {
    DIVA("sugarplum_diva", "rose_mask", BossBarColor.PINK, .89f, 2.24f, 116, .30, 7),
    REGENT("tin_regent", "clockwork_mask", BossBarColor.RED, 1.12f, 2.75f, 160, .22, 10),
    MISER("candle_miser", "wax_mask", BossBarColor.YELLOW, .95f, 2.38f, 124, .26, 7),
    IMPOSTOR("counterfeit_claus", "coal_mask", BossBarColor.GREEN, 1.22f, 2.42f, 144, .27, 9),
    KING("krampus", "gilt_bellstone", BossBarColor.PURPLE, 1.24f, 3.1f, 360, .29, 12);

    public final String id;
    public final String altar;
    final BossBarColor color;
    final float width, height;
    final double health, speed, damage;
    public EntityType<WinterCourt> type;

    CourtLord(String id, String altar, BossBarColor color, float width, float height,
              double health, double speed, double damage) {
        this.id=id;
        this.altar=altar;
        this.color=color;
        this.width=width;
        this.height=height;
        this.health=health;
        this.speed=speed;
        this.damage=damage;
    }

    static CourtLord of(EntityType<?> type) {
        for (var lord : ALL) if (type==lord.type) return lord;
        return null;
    }

    static CourtLord invitedBy(Block stone) {
        for (var lord : ALL) if (Krampus.block(lord.altar)==stone) return lord;
        return null;
    }

    static final CourtLord[] ALL=values();
}
