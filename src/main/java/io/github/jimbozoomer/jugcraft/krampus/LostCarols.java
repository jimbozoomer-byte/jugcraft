package io.github.jimbozoomer.jugcraft.krampus;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** One small discovery fits entirely inside the decorating chunk, even after rotation.
 * Reserve major structures and preflight the whole pad before changing any terrain.
 */
record LostCarols() implements Feature {
    static final MapCodec<LostCarols> CODEC=MapCodec.unit(LostCarols::new);
    static final List<String> SITES=List.of("fallen_sleigh","broken_globe","lost_airmail","still_fair");
    private static final BlockPos PIVOT=new BlockPos(6,0,6);

    @Override public MapCodec<LostCarols> codec() { return CODEC; }

    // Predict clearings from seed alone, including across a chunk edge. A neighboring tree
    // never needs to ask whether this chunk has generated yet. Failed sites leave small glades.
    private static long score(long seed,int x,int z) {
        return net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(
            seed ^ 0x4341524f4c53L ^ ((long)x*0x9e3779b97f4a7c15L) ^ ((long)z*0xd1b54a32d192ed03L));
    }

    private static boolean candidate(long seed,int x,int z) {
        long s=score(seed,x,z);
        if (s>Long.MIN_VALUE+Long.MAX_VALUE/4) return false;
        for (int a=x-1;a<=x+1;a++) for (int b=z-1;b<=z+1;b++)
            if (score(seed,a,b)<s) return false;
        return true;
    }

    static boolean clearing(long seed,BlockPos p) {
        for (int x=(p.getX()-11)>>4;x<=(p.getX()+11)>>4;x++)
            for (int z=(p.getZ()-11)>>4;z<=(p.getZ()+11)>>4;z++) {
                int dx=p.getX()-16*x-8,dz=p.getZ()-16*z-8;
                if (dx*dx+dz*dz<=121 && candidate(seed,x,z)) return true;
            }
        return false;
    }

    @Override public boolean place(WorldGenLevel world,net.minecraft.world.level.chunk.ChunkGenerator generator,
                                   RandomSource random,BlockPos start) {
        BlockPos center=new BlockPos((start.getX()&~15)+8,0,(start.getZ()&~15)+8);
        if (!candidate(world.getSeed(),center.getX()>>4,center.getZ()>>4)) return false;
        if (Math.abs(center.getX())<40 && Math.abs(center.getZ())<40) return false;
        if (!world.getChunk(center).getAllReferences().isEmpty()) return false;
        return place(world,center,SITES.get(random.nextInt(SITES.size())),Rotation.getRandom(random),random);
    }

    static boolean place(WorldGenLevel world,BlockPos center,String site,Rotation rotation,RandomSource random) {
        var template=world.getLevel().getStructureTemplateManager().get(Jugcraft.id(site)).orElse(null);
        if (template==null || template.getSize().getX()!=13 || template.getSize().getZ()!=13) return false;
        int[] heights=new int[169];
        int n=0;
        for (int x=-6;x<=6;x++) for (int z=-6;z<=6;z++) {
            if (Math.abs(x)+Math.abs(z)>9) continue;
            int y=world.getHeight(Heightmap.Types.WORLD_SURFACE_WG,center.getX()+x,center.getZ()+z)-1;
            var p=center.offset(x,0,z).atY(y);
            if (!world.ensureCanWrite(p) || !CrookedGrove.ground(world.getBlockState(p))) return false;
            heights[n++]=y;
        }
        // Keep a reachable rim on rolling ground. The perimeter may rise one step above the pad.
        int[] sorted=Arrays.copyOf(heights,n);
        Arrays.sort(sorted);
        int floor=sorted[n/2];
        if (floor-sorted[0]>2 || sorted[n-1]-floor>1) return false;
        int ceiling=floor+template.getSize().getY()-1;
        n=0;
        for (int x=-6;x<=6;x++) for (int z=-6;z<=6;z++) {
            if (Math.abs(x)+Math.abs(z)>9) continue;
            var p=center.offset(x,0,z);
            int y=heights[n++];
            if (!world.ensureCanWrite(p.atY(ceiling))) return false;
            for (int i=y-1;i>=floor-1;i--)
                if (!CrookedGrove.ground(world.getBlockState(p.atY(i)))) return false;
            // Also respect blocks invisible to the current generation heightmap.
            for (int i=y+1;i<=ceiling;i++) if (!world.isEmptyBlock(p.atY(i))) return false;
        }
        n=0;
        for (int x=-6;x<=6;x++) for (int z=-6;z<=6;z++) {
            if (Math.abs(x)+Math.abs(z)>9) continue;
            var p=center.offset(x,0,z);
            int y=heights[n++];
            for (int i=y+1;i<floor;i++) world.setBlock(p.atY(i),Blocks.DIRT.defaultBlockState(),Block.UPDATE_CLIENTS);
            if (y>floor) world.setBlock(p.atY(y),Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);
        }
        var settings=new StructurePlaceSettings().setRotationPivot(PIVOT).setRotation(rotation)
            .setIgnoreEntities(true).setRandom(random);
        var origin=center.atY(floor).subtract(PIVOT);
        return template.placeInWorld(world,origin,origin,settings,random,Block.UPDATE_CLIENTS);
    }
}
