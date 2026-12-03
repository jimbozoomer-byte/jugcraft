package io.github.jimbozoomer.jugcraft.menagerie;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Source 50 attempts / 5x2 spread / 20-block surface search, only in new terrain. */
public record OwnerBarnaclePatch() implements Feature {
    private static final Direction[] FACES = Direction.values();
    static final MapCodec<OwnerBarnaclePatch> CODEC=MapCodec.unit(OwnerBarnaclePatch::new);
    static void register(){
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("supps_barnacles_patch"),CODEC);
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_OCEAN),GenerationStep.Decoration.VEGETAL_DECORATION,ResourceKey.create(Registries.PLACED_FEATURE,Jugcraft.id("supps_ocean_barnacles")));
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_BEACH),GenerationStep.Decoration.VEGETAL_DECORATION,ResourceKey.create(Registries.PLACED_FEATURE,Jugcraft.id("supps_shore_barnacles")));
    }
    @Override public MapCodec<OwnerBarnaclePatch> codec(){return CODEC;}
    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        var block = (OwnerBarnacles) OwnerSupplementaries.BLOCKS.get("barnacles");
        boolean changed = false;
        for (int attempt = 0; attempt < 50; attempt++) {
            var start = origin.offset(random.nextInt(6) - random.nextInt(6),
                    random.nextInt(3) - random.nextInt(3), random.nextInt(6) - random.nextInt(6));
            var search = FACES[random.nextInt(FACES.length)];
            for (int distance = 0; distance < 20; distance++) {
                var pos = start.relative(search, distance);
                if (!canProbe(level, pos) || !canProbe(level, pos.relative(search))) break;
                var old = level.getBlockState(pos);
                if (!old.is(Blocks.WATER) && !old.is(block)) break;
                boolean grew = false;
                for (var face : FACES) {
                    if (!canProbe(level, pos.relative(face))) continue;
                    var next = block.getStateForPlacement(old, level, pos, face);
                    if (next != null && !next.equals(old)) {
                        grew |= level.setBlock(pos, next, 2);
                        old = next;
                    }
                }
                changed |= grew;
                if (grew) break;
            }
        }
        return changed;
    }

    private static boolean canProbe(WorldGenLevel level, BlockPos pos) {
        // A surface search can reach beyond this decoration step. Check the region's
        // quiet bounds first, then retain its upgrade-height and other write checks.
        return (!(level instanceof WorldGenRegion region) || region.isWithinWriteZone(pos))
                && level.ensureCanWrite(pos);
    }
}
