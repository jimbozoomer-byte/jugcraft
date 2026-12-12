package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;

import static io.github.jimbozoomer.jugcraft.space.LunarGrove.*;
import static io.github.jimbozoomer.jugcraft.space.WildGrove.*;

public final class LunarWildGameTests {
    private static final Heightmap.Types SURFACE = Heightmap.Types.WORLD_SURFACE;

    static BlockPos trunk(ServerLevel w, Stand stand) {
        var p = stand.root();
        w.getChunkAt(p);
        for (int y = w.getHeight(SURFACE, p.getX(), p.getZ())-1; y >= 12; y--) {
            if (w.getBlockState(p.atY(y)).is(stand.tree().log)
                    && !w.getBlockState(p.atY(y-1)).is(stand.tree().log)) return p.atY(y);
        }
        return null;
    }

    record Sample(Stand stand, BlockPos trunk) {}
    static Sample find(ServerLevel w, LunarTimber tree) {
        var districts = LunarDistricts.of(w);
        for (int r = 3; r < 80; r++) for (int i = -r; i <= r; i++) {
            for (var v : new int[][]{{r,i},{-r,i},{i,r},{i,-r}}) {
                Stand stand = candidate(w.getSeed(), v[0], v[1], districts);
                if (stand == null || stand.tree() != tree || wild(tree,stand.seed()).equals(crown(tree,stand.seed(),true))) continue;
                var at = trunk(w,stand);
                if (at != null) return new Sample(stand,at);
            }
        }
        throw new AssertionError("No wild "+tree);
    }

    @GameTest public void sparseWholeNativeTrees(GameTestHelper h) {
        for (long seed : new long[]{0,-97533,987654321987L}) {
            var districts = new LunarDistricts(1,true,seed == 0 ? 2 : 5);
            int count = 0;
            var species = EnumSet.noneOf(LunarTimber.class);
            for (int x = -48; x < 48; x++) for (int z = -48; z < 48; z++) {
                var site = candidate(seed,x,z,districts);
                if (site == null) continue;
                count++;
                species.add(site.tree());
                h.assertTrue(site.equals(candidate(seed,x,z,districts)), "Seed repeatability");
                var at = site.root();
                var town = districts.nearby(seed,at).center();
                var court = ChoirField.local(seed,at);
                h.assertTrue(Math.abs(at.getX()-town.getX()) > 39 || Math.abs(at.getZ()-town.getZ()) > 39, "District buffer");
                h.assertTrue(Math.abs(at.getX()-court.getX()) > 22 || Math.abs(at.getZ()-court.getZ()) > 22, "Court buffer");
                var plan = wild(site.tree(),site.seed());
                int ripe = 0;
                for (var e : plan.entrySet()) {
                    var p = e.getKey();
                    var q = at.offset(p);
                    h.assertTrue(q.getX()>>4 == x && q.getZ()>>4 == z, "Whole crown in one chunk");
                    var state = e.getValue();
                    if (state.is(site.tree().buds)) {
                        h.assertTrue(plan.get(p.above()).is(site.tree().leaves), "Fruit has support");
                        if (state.getValue(AGE) == 3) ripe++;
                    }
                    if (state.is(site.tree().leaves)) {
                        int nearest = 7;
                        for (var dir : Direction.values()) {
                            var s = plan.get(p.relative(dir));
                            if (s != null && s.is(site.tree().log)) nearest = 0;
                            if (s != null && s.is(site.tree().leaves)) nearest = Math.min(nearest,s.getValue(LeavesBlock.DISTANCE));
                        }
                        h.assertTrue(!state.getValue(LeavesBlock.PERSISTENT) && nearest < 6
                                && nearest+1 == state.getValue(LeavesBlock.DISTANCE),"Living canopy anchored to wood");
                    }
                }
                h.assertTrue(ripe >= 1,"Free first cutting");
            }
            h.assertTrue(count > 120 && count < 850 && species.size() == 3,"Sparse pockets of all species "+count);
            System.out.println("[wild] "+count+" candidate trees per 9216 chunks for seed "+seed);
        }
        h.succeed();
    }

    @GameTest public void harvestOnTheMoon(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        var player = TestPlayers.survivor(h);
        for (var tree : LunarTimber.values()) {
            var sample = find(w,tree);
            BlockPos at = sample.trunk(), tip = null;
            for (var e : wild(tree,sample.stand().seed()).entrySet()) {
                var p = at.offset(e.getKey());
                var s = w.getBlockState(p);
                h.assertTrue(s.is(e.getValue().getBlock()),"Complete generated tree "+p+" "+s);
                if (s.is(tree.buds) && s.getValue(AGE) == 3) tip = p;
            }
            h.assertTrue(tip != null,"Ripe "+tree);
            player.teleportTo(w,tip.getX()+.5,tip.getY(),tip.getZ()+.5,Set.of(),0,0,true);
            MarsGameTests.touch(player,tip);
            MarsGameTests.touch(player,tip);
            h.assertTrue(w.getBlockState(tip).getValue(AGE) == 0 && player.getInventory().countItem(tree.harvest) == 1,
                    "Harvest once, keep the cluster");
            System.out.println("[wild] harvested "+tree+" at "+at);
        }
        h.succeed();
    }

    @GameTest public void blockedCrownLeavesNoFootprint(GameTestHelper h) {
        var w = h.getLevel();
        var root = h.absolutePos(new BlockPos(0,40,0));
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++)
            w.setBlockAndUpdate(root.offset(x,-1,z),Spaceflight.DUST.defaultBlockState());
        var stand = new Stand(root,LunarTimber.PEAR,55);
        var top = wild(stand.tree(),stand.seed()).keySet().stream().max(Comparator.comparingInt(BlockPos::getY)).orElseThrow();
        w.setBlockAndUpdate(root.offset(top),Blocks.DIAMOND_BLOCK.defaultBlockState());
        h.assertTrue(!plant(w,stand,SURFACE),"Skip obstructed tree");
        h.assertTrue(w.getBlockState(root.offset(top)).is(Blocks.DIAMOND_BLOCK),"Preserve obstacle");
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++)
            h.assertTrue(w.getBlockState(root.offset(x,-1,z)).is(Spaceflight.DUST) && w.isEmptyBlock(root.offset(x,0,z)),
                    "No partial understory");
        w.removeBlock(root.offset(top),false);
        h.assertTrue(plant(w,stand,SURFACE),"Clear site succeeds");
        for (var p : BlockPos.betweenClosed(root.offset(-5,-1,-5),root.offset(5,14,5)))
            if (!w.isEmptyBlock(p)) w.removeBlock(p,false);
        h.succeed();
    }
}
