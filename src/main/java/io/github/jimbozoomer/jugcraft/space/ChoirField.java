package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;

/** One potential listening court per 96-block square. Keep the whole ruin inside
 * the decorating chunk. The same calculation gives explorers a bearing without
 * generating or inspecting a single remote chunk. */
public final class ChoirField implements Feature {
    static final MapCodec<ChoirField> CODEC=MapCodec.unit(new ChoirField());
    @Override public MapCodec<ChoirField> codec() { return CODEC; }

    static final int SPAN=96;
    static BlockPos site(long seed,int rx,int rz) {
        var rng=RandomSource.create(seed ^ (rx*341873128712L+rz*132897987541L) ^ 0x73E15AF3L);
        return new BlockPos(rx*SPAN+24+16*rng.nextInt(4),0,rz*SPAN+24+16*rng.nextInt(4));
    }
    static BlockPos local(long seed,BlockPos pos) {
        return site(seed,Math.floorDiv(pos.getX(),SPAN),Math.floorDiv(pos.getZ(),SPAN));
    }
    static boolean natural(WorldGenLevel w,BlockPos at) {
        return natural(w.getBlockState(at));
    }
    static boolean natural(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(Spaceflight.DUST) || s.is(Spaceflight.ROCK) || s.is(Spaceflight.SELENITE);
    }

    @Override public boolean place(WorldGenLevel w,ChunkGenerator generator,RandomSource random,BlockPos origin) {
        if (!w.getLevel().dimension().equals(Spaceflight.MOON)) return false;
        BlockPos site=local(w.getSeed(),origin);
        if ((site.getX()>>4)!=(origin.getX()>>4) || (site.getZ()>>4)!=(origin.getZ()>>4)) return false;
        int y=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,site.getX(),site.getZ());
        if (y<w.getMinY()+12 || y>w.getMaxY()-20) return false;
        BlockPos floor=site.atY(y-1);
        // The player stands south of the spire. A shallow inset keeps the low
        // approach walkable on the rolling regolith. Never erase another build.
        for (int x=-7;x<=7;x++) for (int z=-7;z<=5;z++) {
            if (!inside(x,z)) continue;
            BlockPos p=floor.offset(x,0,z);
            int delta=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,p.getX(),p.getZ())-y;
            if (Math.abs(delta)>7 || !natural(w,p.above(delta))) return false;
            for (int dy=Math.min(delta,0);dy<=15;dy++) {
                var at=p.above(dy);
                if (!w.isEmptyBlock(at) && !natural(w,at)) return false;
            }
        }
        if (!LunarArchive.fits(w,floor.above())) return false;
        for (int x=-7;x<=7;x++) for (int z=-7;z<=5;z++) {
            if (!inside(x,z)) continue;
            BlockPos p=floor.offset(x,0,z);
            int delta=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,p.getX(),p.getZ())-y;
            for (int dy=1;dy<=delta;dy++) setBlock(w,p.above(dy),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            for (int dy=delta;dy<0;dy++) put(w,p.above(dy),dy< -2 ? Spaceflight.ROCK : ASHLAR);
            int ring=x*x+(z+1)*(z+1);
            boolean rim=ring>=28 && ring<=39;
            boolean path=(z>=0 && x==0) || (z==0 && Math.abs(x)<=3);
            Block tile=path ? INLAY : rim ? IVORY : random.nextInt(9)==0 ? Spaceflight.ROCK : PAVERS;
            if (ring>39 && random.nextInt(3)!=0) tile=Spaceflight.DUST;
            put(w,p,tile);
        }

        BlockPos c=floor.above();
        // Three playable stones. Each has a different relief on the cap and sides.
        for (int i=0;i<3;i++) put(w,key(c,i),NOTES[i]);
        put(w,c.south(2),CANTOR);
        for (int sign : new int[]{-1,1}) {
            for (int z : new int[]{-3,2}) {
                BlockPos pier=c.offset(5*sign,0,z);
                int height=1+random.nextInt(3);
                for (int h=0;h<height;h++) put(w,pier.above(h),h==0 ? IVORY : ASHLAR);
                put(w,pier.above(height),LIGHT);
            }
        }

        // Black basalt forks carry a hollow crescent with a suspended amber star.
        // Rows are read from the plinth upward. Negative space stays open to the sky.
        BlockPos base=c.north(4);
        String[] profile={
            "IIIBBBIII", "  BBGBB  ", "   BGB   ", "   BCB   ", "   BGB   ",
            "   BGB   ", "   IGI   ", "  ILLLI  ", " IB   BI ", "IB  L  BI",
            "I  LGL  I", "I   L   I", " I     I ", " I     I ", "  I   I  "
        };
        for (int h=0;h<profile.length;h++) for (int col=0;col<9;col++) {
            char ch=profile[h].charAt(col);
            if (ch==' ') continue;
            Block material=switch(ch) {
                case 'I' -> IVORY;
                case 'G' -> INLAY;
                case 'L' -> LIGHT;
                case 'C' -> CROWN;
                default -> ASHLAR;
            };
            BlockPos at=base.offset(col-4,h,0);
            put(w,at,material);
            if (h<7) put(w,at.north(),material);
            // A gold pin joins diagonal stones at the spring and horns of the arch.
            // The carved inset on the reverse is visible to travelers from the north.
            if (ch=='I' && h>=8 && profile[h-1].charAt(col)==' ') {
                int near=col+(col<4 ? 1 : -1);
                if (profile[h-1].charAt(near)==' ') near=2*col-near;
                if (near>=0 && near<9 && profile[h-1].charAt(near)!=' ') put(w,at.below(),INLAY);
            }
            if (h==0) put(w,at.south(),PAVERS);
        }
        for (int side:new int[]{-1,1}) {
            // Stepped ribs and a shallow lintel make the reverse a second facade.
            for (int h=1;h<=5;h++) {
                int x=h<3 ? 2 : 1;
                put(w,base.offset(x*side,h,-2),h==1 || h==5 ? INLAY : ASHLAR);
            }
            put(w,base.offset(2*side,0,-2),IVORY);
            put(w,base.offset(side,0,-2),PAVERS);
            put(w,base.offset(side,1,-2),LIGHT);
            put(w,base.offset(side,2,-2),ASHLAR);
        }
        put(w,base.offset(0,0,-2),PAVERS);
        put(w,base.offset(0,6,-2),CROWN);
        LunarArchive.build(w,c);
        MoonFissure.surface(w,c);
        return true;
    }

    static boolean inside(int x,int z) {
        return x*x+(z+1)*(z+1)<=48 || Math.abs(x)<=5 && z>=-6 && z<=-3;
    }
    private void put(WorldGenLevel w,BlockPos at,Block block) {
        setBlock(w,at,block.defaultBlockState());
    }
}
