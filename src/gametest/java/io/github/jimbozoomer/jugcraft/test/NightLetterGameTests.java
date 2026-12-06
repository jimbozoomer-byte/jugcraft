package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Items;

public class NightLetterGameTests {
    @GameTest public void shiftsAtDawnAndNeverAtMidnight(GameTestHelper h) {
        h.assertTrue(!NightLetters.night(11999) && NightLetters.night(12000)
                && NightLetters.night(23999) && !NightLetters.night(24000),"Dusk and dawn");
        for (int i=0;i<152;i++) {
            long time=i*(long)Calendar.DAY;
            var r=NightLetters.reading(time);
            h.assertTrue(r==NightLetters.reading(time+23999),"Reading changed before dawn");
            h.assertTrue(r.ordinal()==(i%19==7?8:i%8),"Wrong moon or comet day "+i);
        }
        h.succeed();
    }

    @GameTest public void deskAndGuaranteedNoviceOffers(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        l.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("oriel_desk")).defaultBlockState());
        var job=BuiltInRegistries.VILLAGER_PROFESSION.getValue(NightLetters.JOB);
        var poi=l.getPoiManager().getType(pos).orElseThrow();
        h.assertTrue(job.heldJobSite().test(poi) && job.acquirableJobSite().test(poi),"Desk cannot be claimed");
        var villager=EntityTypes.VILLAGER.create(l,EntitySpawnReason.COMMAND);
        villager.setVillagerData(villager.getVillagerData().withProfession(l.registryAccess(),NightLetters.JOB));
        var trades=villager.getOffers();
        h.assertTrue(trades.size()==2,"Missing novice stock");
        h.assertTrue(trades.stream().anyMatch(t->t.getBaseCostA().is(Items.EMERALD)
                && t.getResult().is(NightLetters.LETTER) && t.getResult().getCount()==3),"Letters missing");
        h.assertTrue(trades.stream().anyMatch(t->t.getBaseCostA().is(Items.PAPER)
                && t.getResult().is(Items.EMERALD)),"Paper missing");
        h.succeed();
    }
}
