package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class Reindeer extends Animal {
    public static EntityType<Reindeer> TYPE;
    private static final EntityDataAccessor<Boolean> RUSSET = SynchedEntityData.defineId(Reindeer.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RED_NOSE = SynchedEntityData.defineId(Reindeer.class, EntityDataSerializers.BOOLEAN);

    private Reindeer(EntityType<? extends Reindeer> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) {
            entityData.set(RUSSET, random.nextInt(3) == 0);
            entityData.set(RED_NOSE, random.nextInt(32) == 0);
        }
    }

    public static void register() {
        var typeKey = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("reindeer"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, typeKey,
                EntityType.Builder.of(Reindeer::new, MobCategory.CREATURE).sized(0.95F, 1.75F)
                        .eyeHeight(1.49F).noLootTable().clientTrackingRange(10).build(typeKey));
        FabricDefaultAttributeRegistry.register(TYPE, Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.24));
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Reindeer::canSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.SNOWY_TAIGA), MobCategory.CREATURE, TYPE, 2, 2, 3);
        var eggKey = ResourceKey.create(Registries.ITEM, Jugcraft.id("reindeer_spawn_egg"));
        var egg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().setId(eggKey).spawnEgg(TYPE)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(egg));
    }

    private static boolean canSpawn(EntityType<Reindeer> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                    BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
            return true;
        }
        var below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.PODZOL))
                && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RUSSET, false);
        builder.define(RED_NOSE, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.15, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean isRusset() {
        return entityData.get(RUSSET);
    }

    public boolean hasRedNose() {
        return entityData.get(RED_NOSE);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.WHEAT);
    }

    @Override
    public @Nullable Reindeer getBreedOffspring(ServerLevel level, AgeableMob mate) {
        var calf = TYPE.create(level, EntitySpawnReason.BREEDING);
        if (calf != null && mate instanceof Reindeer other) {
            calf.entityData.set(RUSSET, random.nextBoolean() ? isRusset() : other.isRusset());
            calf.entityData.set(RED_NOSE, random.nextBoolean() ? hasRedNose() : other.hasRedNose());
        }
        return calf;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("russet", isRusset());
        output.putBoolean("red_nose", hasRedNose());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(RUSSET, input.getBooleanOr("russet", isRusset()));
        entityData.set(RED_NOSE, input.getBooleanOr("red_nose", hasRedNose()));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_BREATHE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GOAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GOAT_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.is(BlockTags.SNOW) ? SoundEvents.SNOW_STEP : SoundEvents.HORSE_STEP,
                0.12F, isBaby() ? 1.3F : 1.05F);
    }
}
