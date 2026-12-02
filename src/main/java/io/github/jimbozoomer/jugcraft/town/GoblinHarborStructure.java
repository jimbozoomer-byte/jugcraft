package io.github.jimbozoomer.jugcraft.town;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** Fits the rigid town across a surveyed coast, with the harbor mouth facing navigable sea. */
public final class GoblinHarborStructure extends Structure {
    private static final MapCodec<GoblinHarborStructure> CODEC = simpleCodec(GoblinHarborStructure::new);
    private static final StructureType<GoblinHarborStructure> TYPE = () -> CODEC;
    private static final ResourceKey<StructureTemplatePool> POOL =
            ResourceKey.create(Registries.TEMPLATE_POOL, Jugcraft.id("goblin_freight_yard"));
    // Local block (49,5,38) is at the head of the basin, at the surface of the highest water block.
    private static final BlockPos BASIN = new BlockPos(49, 5, 38);
    private static final Set<Identifier> PILED_PORTS = Set.of(
            Jugcraft.id("frontier/goblin_scrapwater_port"), Jugcraft.id("frontier/goblin_scrapwater_port_v2"),
            Jugcraft.id("frontier/goblin_scrapwater_port_v3"));

    private GoblinHarborStructure(StructureSettings settings) {
        super(settings);
    }

    static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Jugcraft.id("goblin_coastal_harbor"), TYPE);
    }

    @Override public StructureType<?> type() {
        return TYPE;
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int tide = context.chunkGenerator().getSeaLevel() - 1;
        var center = new BlockPos(context.chunkPos().getMiddleBlockX(), tide, context.chunkPos().getMiddleBlockZ());

        // Most random-spread candidates are far inland. Test the biome before sampling any columns.
        var biome = context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(center.getX()), QuartPos.fromBlock(tide),
                QuartPos.fromBlock(center.getZ()));
        if (!context.validBiome().test(biome)) return Optional.empty();
        for (var rotation : Rotation.getShuffled(context.random())) {
            var origin = center.subtract(BASIN.rotate(rotation));
            if (!fitsShore(context, origin, rotation, tide)) continue;
            return Optional.of(new GenerationStub(center, pieces -> {
                var pool = context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL).getOrThrow(POOL).value();
                var element = pool.getRandomTemplate(context.random());
                var manager = context.structureTemplateManager();
                var box = element.getBoundingBox(manager, origin, rotation);
                pieces.addPiece(new PoolElementStructurePiece(manager, element, origin, element.getGroundLevelDelta(),
                        rotation, box, LiquidSettings.IGNORE_WATERLOGGING));
            }));
        }
        return Optional.empty();
    }

    private static BlockPos at(BlockPos origin, Rotation rotation, int x, int z) {
        return origin.offset(new BlockPos(x, 0, z).rotate(rotation));
    }

    @Override public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                     RandomSource random, BoundingBox clip, ChunkPos chunk, PiecesContainer pieces) {
        for (var piece : pieces.pieces()) {
            if (!(piece instanceof PoolElementStructurePiece pier)
                    || !(pier.getElement() instanceof SinglePoolElement element)) continue;
            var location = element.getTemplateLocation();
            if (location == null || !PILED_PORTS.contains(location)) continue;
            var origin = pier.getPosition();
            var template = level.getLevel().getStructureTemplateManager().get(location);
            if (template.isEmpty()) continue;
            // Match only the vertical logs authored in this chunk's bottom template layer. This also
            // leaves the lugger's keel, horizontal dock beams and older freight-yard templates alone.
            var bottom = new BoundingBox(clip.minX(), origin.getY(), clip.minZ(),
                    clip.maxX(), origin.getY(), clip.maxZ());
            var settings = new StructurePlaceSettings().setBoundingBox(bottom).setRotation(pier.getRotation());
            for (var timber : new Block[]{Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG}) {
                for (var foot : template.get().filterBlocks(origin, settings, timber)) {
                    var log = foot.state();
                    if (log.getValue(BlockStateProperties.AXIS) != Direction.Axis.Y
                            || !level.getBlockState(foot.pos()).is(timber)) continue;
                    var cursor = foot.pos().mutable().move(Direction.DOWN);
                    while (cursor.getY() >= clip.minY() && !level.isOutsideBuildHeight(cursor)
                            && openBelowPile(level.getBlockState(cursor))) {
                        level.setBlock(cursor, log, Block.UPDATE_CLIENTS);
                        cursor.move(Direction.DOWN);
                    }
                }
            }
        }
    }

    private static boolean openBelowPile(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN)
                || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT)
                || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS);
    }

    private static boolean fitsShore(GenerationContext context, BlockPos origin, Rotation rotation, int tide) {
        // Reject lakes, river mouths facing inland and icy seas. The harbor must point into ocean beyond its footprint.
        var offshore = at(origin, rotation, 49, 104);
        var biome = context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(offshore.getX()), QuartPos.fromBlock(tide),
                QuartPos.fromBlock(offshore.getZ()));
        if (!biome.is(BiomeTags.IS_OCEAN) || biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN))
            return false;

        // The back alley joins dry land. A little relief works with the terraces, a cliff face through them does not.
        int drySamples = 0;
        for (int x : new int[]{13, 49, 85}) {
            var back = at(origin, rotation, x, 2);
            int floor = context.chunkGenerator().getBaseHeight(back.getX(), back.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState()) - 1;
            if (floor > tide + 15 || floor < tide - 5) return false;
            if (floor > tide) drySamples++;
        }
        if (drySamples < 2) return false;

        // The flanking piers need low ground; a parallel headland must not obstruct the docks.
        for (int x : new int[]{12, 86}) {
            var dock = at(origin, rotation, x, 55);
            int top = context.chunkGenerator().getBaseHeight(dock.getX(), dock.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState()) - 1;
            if (top > tide + 2) return false;
        }
        if (!openWater(context, offshore, tide)) return false;
        // Verify every column across the three-wide throat immediately outside the authored channel.
        // The two longer offshore soundings also catch narrow bars and ice beyond the entrance.
        for (int z = 77; z <= 84; z++) {
            for (int x = 48; x <= 50; x++) {
                if (!openWater(context, at(origin, rotation, x, z), tide)) return false;
            }
        }
        return openWater(context, at(origin, rotation, 49, 92), tide);
    }

    private static boolean openWater(GenerationContext context, BlockPos point, int tide) {
        var column = context.chunkGenerator().getBaseColumn(point.getX(), point.getZ(),
                context.heightAccessor(), context.randomState());
        return column.getBlock(tide + 1).isAir()
                && column.getBlock(tide).getFluidState().is(FluidTags.WATER)
                && column.getBlock(tide - 1).getFluidState().is(FluidTags.WATER);
    }
}

