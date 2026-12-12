package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.LunarBoundary.*;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.check;

final class LunarUpgrade {
    // Captured by LunarBoundary.prepare with the pre-market jar.
    // The porch and the chalk treads belong only on fresh ground.
    private static final String[] ORIGINAL_WEST={
            "521ade6d5112e8eb9c2da16294e82ec4785bdda73acb0885491c94f5b9f310df",
            "c29fe84b6b3504607ce8ecbefaf673b536813ea48710d5f78eaabbed08dedaf8",
            "90220690b2c7025538bb27e7880fe25f045cc1f2355a785e0b43ea4bb76bc2b6"
    };
    static void inspect(ServerLevel w) {
        check(w.getBlockState(district(w,0).center().atY(165).west(160)).is(Blocks.DIAMOND_BLOCK),"Lunar marker");
        for (int k = 0; k < 3; k++) {
            var town = district(w,k);
            var c = town.center();
            var plan = LunarPlan.forKind(town.kind());
            check(Math.floorMod(c.getX(),16)==8,"Centre chunk split");
            var old=west(plan,w,c);
            check(ORIGINAL_WEST[k].equals(old),town.kind()+" historic western blocks changed: "+old);
            int checked = 0;
            for (int x = 8; x <= 31; x++) for (int z = -31; z <= 31; z++) {
                var column = plan.column(x,z);
                if (column == null) continue;
                for (int i = 0; i < column.length; i++) {
                    var p = c.offset(x,LunarPlan.BASE+i,z);
                    var actual = w.getBlockState(p);
                    check(actual.is(column[i].getBlock()),town.kind()+" "+p+" expected "+column[i]+" got "+actual);
                    checked++;
                }
            }
            check(LunarDistricts.authentic(w,town),"Working district entrance");
            System.out.println("[seam] "+town.kind()+" kept its original west and matched "+checked+" fresh eastern blocks");
        }

        int old = 0, fresh = 0;
        var districts = LunarDistricts.of(w);
        for (int x = X; x < X+WIDTH; x++) for (int z = Z; z < Z+DEPTH; z++) {
            var stand = WildGrove.candidate(w.getSeed(),x,z,districts);
            if (stand == null) continue;
            var root = LunarWildGameTests.trunk(w,stand);
            if ((x & 1) == 0) {
                check(root == null,"No retrofit on old strip");
                old++;
            } else if (root != null) {
                for (var e : LunarGrove.wild(stand.tree(),stand.seed()).entrySet()) {
                    var p = root.offset(e.getKey());
                    check(w.getBlockState(p).is(e.getValue().getBlock()),"Whole wild tree at "+p);
                }
                fresh++;
            }
        }
        check(old > 0 && fresh > 0,"Need examples on both sides of seam");
        System.out.println("[seam] "+old+" old lunar sites left bare, "+fresh+" whole new trees");
    }
}
