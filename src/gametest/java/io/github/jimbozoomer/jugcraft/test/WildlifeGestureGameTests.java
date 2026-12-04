package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class WildlifeGestureGameTests {
    @GameTest public void bearTreatsReturnBottlesAndIgnoreRepeatedUse(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));
        p.setShiftKeyDown(true);
        var hand=InteractionHand.MAIN_HAND;
        for(String id:new String[]{"wildlife_bear","wildlife_black_bear"}) {
            var a=Menagerie.TYPES.get(id).create(l,EntitySpawnReason.COMMAND);
            a.setPos(p.position());
            p.setItemInHand(hand,Items.HONEY_BOTTLE.getDefaultInstance());
            a.mobInteract(p,hand);
            h.assertTrue(a.recoveredAction().equals("taste_honey") && p.getItemInHand(hand).is(Items.GLASS_BOTTLE),"Honey or bottle lost "+a.recoveredAction()+" "+p.getItemInHand(hand));
            p.setItemInHand(hand,Items.SWEET_BERRIES.getDefaultInstance());
            a.mobInteract(p,hand);
            h.assertTrue(a.recoveredAction().equals("taste_honey") && p.getItemInHand(hand).is(Items.SWEET_BERRIES),"Second treat consumed");
            var b=Menagerie.TYPES.get(id).create(l,EntitySpawnReason.COMMAND);
            b.setPos(a.position());
            b.mobInteract(p,hand);
            h.assertTrue(b.recoveredAction().equals("taste_berries") && p.getItemInHand(hand).isEmpty(),"Berry taste missing");
            h.assertTrue(!b.isInLove(),"Treat started breeding");
        }
        h.succeed();
    }
}
