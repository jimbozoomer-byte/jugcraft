package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

public final class ReindeerGameTests {
    @GameTest
    public void snowyTaigaHerds(GameTestHelper test) {
        var level = test.getLevel();
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        var spawns = EnvironmentAttributes.NATURAL_MOB_SPAWNS;
        for (var biome : List.of(Biomes.SNOWY_TAIGA, Biomes.TAIGA, Biomes.PLAINS)) {
            var table = biomes.getOrThrow(biome).value().getAttributes().applyModifier(spawns, spawns.defaultValue());
            var entries = table.getMobsToSpawn(MobCategory.CREATURE).unwrap().stream()
                    .filter(entry -> entry.value().type() == Reindeer.TYPE).toList();
            if (biome == Biomes.SNOWY_TAIGA) {
                test.assertTrue(entries.size() == 1, "One reindeer entry in snowy taiga");
                var entry = entries.getFirst();
                test.assertTrue(entry.weight() == 2 && entry.value().count().minInclusive() == 2
                        && entry.value().count().maxInclusive() == 3, "Small herds use the intended uncommon weight");
            } else {
                test.assertTrue(entries.isEmpty(), "No reindeer spawn entry in " + biome);
            }
        }
        var pos = test.absolutePos(new BlockPos(3, 3, 3));
        for (var ground : List.of(Blocks.GRASS_BLOCK, Blocks.SNOW_BLOCK, Blocks.PODZOL, Blocks.STONE)) {
            level.setBlockAndUpdate(pos.below(), ground.defaultBlockState());
            boolean allowed = SpawnPlacements.checkSpawnRules(Reindeer.TYPE, level, EntitySpawnReason.NATURAL, pos, level.getRandom())
                    && SpawnPlacements.isSpawnPositionOk(Reindeer.TYPE, level, pos);
            test.assertTrue(allowed == (ground != Blocks.STONE), "Natural footing on " + ground);
        }
        test.succeed();
    }

    private static void setAppearance(Reindeer deer, boolean russet, boolean redNose, ServerLevel level) {
        var appearance = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        appearance.putBoolean("russet", russet);
        appearance.putBoolean("red_nose", redNose);
        deer.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), appearance.buildResult()));
    }

    @GameTest
    public void spawnEggAndAppearance(GameTestHelper test) {
        var level = test.getLevel();
        var egg = BuiltInRegistries.ITEM.getValue(Jugcraft.id("reindeer_spawn_egg"));
        test.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(egg), Reindeer.TYPE), "The registered egg spawns a reindeer");
        var deer = test.spawn(Reindeer.TYPE, new BlockPos(2, 2, 2));
        for (boolean russet : List.of(false, true)) {
            for (boolean redNose : List.of(false, true)) {
                setAppearance(deer, russet, redNose, level);
                var save = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                deer.saveWithoutId(save);
                var loaded = Reindeer.TYPE.create(level, EntitySpawnReason.LOAD);
                loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save.buildResult()));
                test.assertTrue(loaded.isRusset() == russet && loaded.hasRedNose() == redNose,
                        "Coat and nose survive saving independently");
            }
        }
        test.assertTrue(deer.canBeLeashed(), "The livery's lead can be used on an adult");
        test.succeed();
    }

    @GameTest(maxTicks = 300)
    public void wheatBreedsCalf(GameTestHelper test) {
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                test.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        var first = test.spawn(Reindeer.TYPE, new BlockPos(3, 2, 3));
        var second = test.spawn(Reindeer.TYPE, new BlockPos(4, 2, 3));
        var farmer = test.makeMockServerPlayerInLevel();
        farmer.setGameMode(GameType.SURVIVAL);
        farmer.setPos(first.position());
        farmer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 3));
        for (var deer : List.of(first, second)) {
            setAppearance(deer, true, true, test.getLevel());
            farmer.interactOn(deer, InteractionHand.MAIN_HAND, deer.position());
            test.assertTrue(deer.isInLove(), "An adult accepts wheat from the livery");
        }
        test.assertTrue(farmer.getMainHandItem().getCount() == 1, "Each adult ate one wheat");
        var pen = new AABB(test.absolutePos(BlockPos.ZERO)).inflate(9);
        test.succeedWhen(() -> {
            var calves = test.getLevel().getEntitiesOfClass(Reindeer.class, pen, Reindeer::isBaby);
            test.assertTrue(calves.size() == 1, "The fed pair produced one calf");
            var calf = calves.getFirst();
            test.assertTrue(calf.isRusset() && calf.hasRedNose(), "The calf inherited its parents' appearance");
            test.assertTrue(calf.getBbHeight() < first.getBbHeight() * 0.65F, "The calf fits its smaller body");
            int age = calf.getAge();
            farmer.interactOn(calf, InteractionHand.MAIN_HAND, calf.position());
            test.assertTrue(calf.getAge() > age && farmer.getMainHandItem().isEmpty(), "Feeding the calf speeds its growth");
        });
    }
}
