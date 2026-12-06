package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasGuard;
import io.github.jimbozoomer.jugcraft.menagerie.RottenStorage;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ChristmasGuardGameTests {
    private static final String ARENA = "jugcraft-test:tatterlace_arena";
    private static final String NIGHTS = "jugcraft-test:christmas_guard_nights";
    private static final String BISCUIT = "gingerbread_man_guard";
    private static final String SOLDIER = "toy_soldier_guard";
    private static final BlockPos CENTER = new BlockPos(23, 3, 23);

    @GameTest
    public void bothSurvivalCraftingGridsMakeOneGuard(GameTestHelper test) {
        Item cookie = item("gingerbread_cookie");
        for (String kind : List.of(BISCUIT, SOLDIER)) {
            Item head = kind.equals(BISCUIT) ? cookie : Items.GOLD_NUGGET;
            Item arm = kind.equals(BISCUIT) ? Items.SUGAR : Blocks.WOOL.red().asItem();
            Item boot = kind.equals(BISCUIT) ? cookie : Items.SPRUCE_PLANKS;
            var grid = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, new ItemStack(head), ItemStack.EMPTY,
                    new ItemStack(arm), new ItemStack(Items.REDSTONE_BLOCK), new ItemStack(arm),
                    new ItemStack(boot), ItemStack.EMPTY, new ItemStack(boot)));
            var match = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, test.getLevel());
            test.assertTrue(match.isPresent(), "Guard recipe matches ordinary ingredients: " + kind);
            var result = match.orElseThrow().value().assemble(grid);
            test.assertTrue(result.is(item(kind)) && result.getCount() == 1, "Craft one " + kind);
        }
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void survivalDeploymentChecksSpaceAndFitsSnowAndSlabs(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        var level = test.getLevel();
        for (String kind : List.of(BISCUIT, SOLDIER)) {
            int row = kind.equals(BISCUIT) ? 8 : 22;
            for (int i = 0; i < 3; i++) {
                BlockPos support = test.absolutePos(new BlockPos(8 + i * 5, 3, row));
                level.setBlockAndUpdate(support.below(), Blocks.STONE.defaultBlockState());
                var surface = switch (i) {
                    case 1 -> Blocks.SPRUCE_SLAB.defaultBlockState();
                    case 2 -> Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 4);
                    default -> Blocks.STONE.defaultBlockState();
                };
                level.setBlockAndUpdate(support, surface);
                var guard = place(test, player, kind, support);
                double floor = support.getY() + surface.getCollisionShape(level, support).max(Direction.Axis.Y);
                test.assertTrue(Math.abs(guard.getY() - floor) < .01, "Feet rest on " + surface + " for " + kind + ": " + guard.getY());
                test.assertTrue(guard.post().equals(guard.blockPosition()) && guard.isPersistenceRequired(), "Permanent post uses actual feet");
                if (i > 0) {
                    var hostile = test.spawn(EntityTypes.ZOMBIE, new BlockPos(39, 4, row));
                    Vec3 edge = guard.position().add(15, 0, 0);
                    hostile.snapTo(edge);
                    test.assertTrue(guard.canAttack(hostile), "Fifteen horizontal blocks at the height of " + surface);
                    var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                    guard.saveWithoutId(saved);
                    var restored = (ChristmasGuard)guard.getType().create(level, EntitySpawnReason.LOAD);
                    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
                    test.assertTrue(restored.canAttack(hostile), "Reload preserves the fractional post height");
                    hostile.snapTo(edge.add(.001, 0, 0));
                    test.assertTrue(!restored.canAttack(hostile), "Reload preserves the exact fractional-floor boundary");
                    hostile.discard();
                }
                var held = new ItemStack(item(kind), 2);
                click(player, support, Direction.UP, held);
                test.assertTrue(held.getCount() == 2 && nearby(test, support).size() == 1, "An occupied spot neither consumes nor duplicates a guard");
                guard.discard();
            }
            BlockPos support = test.absolutePos(new BlockPos(28, 3, row));
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(support.above(2), Blocks.STONE.defaultBlockState());
            var held = new ItemStack(item(kind), 2);
            player.snapTo(Vec3.atBottomCenterOf(support.above().north(2)));
            click(player, support, Direction.UP, held);
            test.assertTrue(nearby(test, support).isEmpty() && held.getCount() == 2, "Blocked headroom preserves the item");
        }
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void namedGuardsKeepTheirOriginalPostThroughEntitySaveAndLoad(GameTestHelper test) {
        var level = test.getLevel();
        var player = TestPlayers.survivor(test);
        for (String kind : List.of(BISCUIT, SOLDIER)) {
            BlockPos post = test.absolutePos(CENTER);
            level.setBlockAndUpdate(post.below(), Blocks.STONE.defaultBlockState());
            var guard = place(test, player, kind, post.below());
            guard.snapTo(Vec3.atBottomCenterOf(post.east(6)));
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            guard.saveWithoutId(saved);
            var loaded = (ChristmasGuard)guard.getType().create(level, EntitySpawnReason.LOAD);
            guard.discard();
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
            test.assertTrue(loaded.position().distanceTo(Vec3.atBottomCenterOf(post.east(6))) < .01
                    && loaded.post().equals(post), "Reloading away from the post preserves the original assignment");
            test.assertTrue(loaded.isPersistenceRequired() && loaded.hasCustomName()
                    && loaded.getCustomName().getString().equals("December Watch"), "Persistent named " + kind);
        }
        test.succeed();
    }

    @GameTest(structure = ARENA, environment = NIGHTS, maxTicks = 460)
    public void soldierPatrolsStaysWithinBoundaryAndReturnsFromOutside(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        BlockPos post = courtyard(test);
        var guard = place(test, player, SOLDIER, post.below());
        player.setGameMode(GameType.SPECTATOR);
        Vec3 center = Vec3.atBottomCenterOf(post);
        double[] furthest = {0};
        boolean[] cameHome = {false};
        test.onEachTick(() -> {
            double distance = center.distanceTo(guard.position());
            if (test.getTick() < 200) {
                furthest[0] = Math.max(furthest[0], distance);
                test.assertTrue(distance <= 15.001, "Autonomous patrol stays inside the post radius");
            } else if (test.getTick() > 200 && distance < 2.5) {
                cameHome[0] = true;
            }
        });
        test.runAfterDelay(200, () -> {
            test.assertTrue(furthest[0] >= 2, "Idle guard leaves its placement point on patrol, max " + furthest[0]);
            guard.snapTo(center.add(17, 0, 0));
        });
        test.runAfterDelay(430, () -> {
            test.assertTrue(cameHome[0] && guard.post().equals(post), "A displaced guard makes it back to its original post");
            test.succeed();
        });
    }

    @GameTest(structure = ARENA, environment = NIGHTS, maxTicks = 300)
    public void soldierInterceptsHuntingWolves(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        BlockPos post = courtyard(test);
        var guard = place(test, player, SOLDIER, post.below());
        var pet = test.spawn(RottenStorage.HUNTER_WOLF, CENTER.west(2));
        pet.tame(player);
        var wolf = test.spawn(RottenStorage.HUNTER_WOLF, CENTER.east(5));
        wolf.setNoAi(true);
        test.assertTrue(!guard.canAttack(wolf), "Spare a neutral wolf");
        wolf.setTarget(guard);
        pet.setTarget(guard);
        pet.setNoAi(true);
        test.assertTrue(!guard.canAttack(pet) && guard.canAttack(wolf), "Only the hostile untamed wolf is eligible");
        float health = wolf.getHealth();
        test.succeedWhen(() -> {
            test.assertTrue(wolf.getHealth() < health, "Soldier must find, reach and hit the wolf without manual targeting");
            test.assertTrue(pet.getHealth() == pet.getMaxHealth(), "Leave the tame wolf alone");
        });
    }

    @GameTest(structure = ARENA, environment = NIGHTS, maxTicks = 300)
    public void defendersAcceptExactBoundaryBreakChaseAndSpareFriendlyEntities(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        BlockPos post = courtyard(test);
        var guard = place(test, player, BISCUIT, post.below());
        var level = test.getLevel();
        var cow = test.spawn(EntityTypes.COW, CENTER.west(3));
        var villager = test.spawn(EntityTypes.VILLAGER, CENTER.west(4));
        var pet = test.spawn(EntityTypes.WOLF, CENTER.west(5));
        pet.tame(player);
        for (var friend : List.of(cow, villager, pet, player)) {
            test.assertTrue(!guard.canAttack(friend) && !guard.doHurtTarget(level, friend), "Spare " + friend.getType());
        }
        var target = test.spawn(EntityTypes.ZOMBIE, CENTER.east(15));
        target.setNoAi(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        target.setHealth(target.getMaxHealth());
        var center = Vec3.atBottomCenterOf(post);
        target.snapTo(center.add(8, 0, 0));
        test.assertTrue(guard.canAttack(target) && !guard.doHurtTarget(level, target), "A guard must close to melee range before damaging a hostile");
        target.snapTo(center.add(9, 0, 12));
        test.assertTrue(guard.canAttack(target), "Include the exact 15-block diagonal boundary");
        target.snapTo(center.add(9, 1, 12));
        test.assertTrue(!guard.canAttack(target) && !guard.doHurtTarget(level, target), "Exclude the same horizontal point above the sphere");
        target.snapTo(center.add(14, 0, 0));
        boolean[] acquired = {false};
        boolean[] crossed = {false};
        boolean[] returned = {false};
        test.onEachTick(() -> {
            if (!crossed[0] && guard.getTarget() == target) acquired[0] = true;
            if (crossed[0] && guard.getTarget() == null && center.distanceTo(guard.position()) < 2.5) returned[0] = true;
            test.assertTrue(center.distanceTo(guard.position()) <= 15.001, "A chase stays within the post sphere");
        });
        test.runAfterDelay(53, () -> {
            test.assertTrue(acquired[0], "Guard acquired the hostile itself inside its post");
            target.snapTo(center.add(15.125, 0, 0));
            target.setHealth(target.getMaxHealth());
            test.assertTrue(!guard.canAttack(target) && !guard.doHurtTarget(level, target), "A hostile just beyond 15 is protected from guard attacks");
            crossed[0] = true;
        });
        test.runAfterDelay(240, () -> {
            test.assertTrue(guard.getTarget() == null, "Crossing the boundary ends the chase");
            test.assertTrue(returned[0], "The guard reaches its original post after the boundary crossing");
            test.assertTrue(target.getHealth() == target.getMaxHealth(), "Outside hostile stays unharmed");
            test.succeed();
        });
    }

    @GameTest(structure = ARENA, environment = NIGHTS, maxTicks = 1120)
    public void gingerbreadManDefendsOnTwoNightsThenResumesPatrol(GameTestHelper test) { twoNightWatch(test, BISCUIT); }

    @GameTest(structure = ARENA, environment = NIGHTS, maxTicks = 1120)
    public void toySoldierDefendsOnTwoNightsThenResumesPatrol(GameTestHelper test) { twoNightWatch(test, SOLDIER); }

    private static void twoNightWatch(GameTestHelper test, String kind) {
        BlockPos post = courtyard(test);
        var player = TestPlayers.survivor(test);
        var guard = place(test, player, kind, post.below());
        player.setGameMode(GameType.SPECTATOR);
        test.assertTrue(guard.getMaxHealth() >= 160, kind + " has a substantial health reserve");
        guard.setHealth(guard.getMaxHealth() - 36);
        var firstWave = wave(test, guard);
        var secondWave = new ArrayList<Zombie>();
        float[] previous = {guard.getHealth()};
        boolean[] combatHeal = {false};
        test.onEachTick(() -> {
            if (firstWave.stream().anyMatch(Zombie::isAlive) && guard.getHealth() >= previous[0] + 5.9F) combatHeal[0] = true;
            previous[0] = guard.getHealth();
        });
        test.runAfterDelay(415, () -> {
            test.assertTrue(combatHeal[0], kind + " regenerates six health in a pulse during combat");
            test.assertTrue(firstWave.stream().noneMatch(Zombie::isAlive) && guard.isAlive(),
                    kind + " defeats the first night of zombies");
            test.setTime(42000);
            secondWave.addAll(wave(test, guard));
        });
        Vec3[] afterCombat = {null};
        boolean[] resumed = {false};
        test.runAfterDelay(815, () -> {
            test.assertTrue(secondWave.size() == 3 && secondWave.stream().noneMatch(Zombie::isAlive) && guard.isAlive(),
                    kind + " defeats all three zombies again on the second night");
            afterCombat[0] = guard.position();
        });
        test.onEachTick(() -> {
            if (afterCombat[0] != null && guard.getTarget() == null && guard.position().distanceTo(afterCombat[0]) > 2) resumed[0] = true;
        });
        test.runAfterDelay(1090, () -> {
            test.assertTrue(guard.getHealth() == guard.getMaxHealth(), kind + " returns to full health between engagements");
            test.assertTrue(resumed[0], kind + " resumes patrol after combat");
            test.assertTrue(guard.post().equals(post), kind + " retains its original post after two nights");
            test.succeed();
        });
    }

    private static List<Zombie> wave(GameTestHelper test, ChristmasGuard guard) {
        var mobs = new ArrayList<Zombie>();
        var here = guard.blockPosition();
        for (var cell : List.of(here.east(2), here.south(3), here.west(2))) {
            var zombie = EntityTypes.ZOMBIE.create(test.getLevel(), EntitySpawnReason.EVENT);
            zombie.snapTo(Vec3.atBottomCenterOf(cell));
            test.assertTrue(test.getLevel().addFreshEntity(zombie) && zombie.distanceTo(guard) < 4,
                    "The wave starts within striking distance of its assigned guard");
            zombie.setPersistenceRequired();
            zombie.setTarget(guard);
            mobs.add(zombie);
        }
        var lead = mobs.getFirst();
        float health = guard.getHealth();
        guard.damageCooldownTime = 0; // Each test wave begins on a fresh night.
        lead.doHurtTarget(test.getLevel(), guard);
        test.assertTrue(guard.getHealth() < health, "The first ordinary zombie strike lands");
        return mobs;
    }

    private static BlockPos courtyard(GameTestHelper test) {
        BlockPos post = test.absolutePos(CENTER);
        var level = test.getLevel();
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            level.setBlock(post.offset(x, -1, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return post;
    }

    private static ChristmasGuard place(GameTestHelper test, ServerPlayer player, String name, BlockPos support) {
        var held = new ItemStack(item(name), 2);
        held.set(DataComponents.CUSTOM_NAME, Component.literal("December Watch"));
        player.snapTo(Vec3.atBottomCenterOf(support.north(2).above()));
        click(player, support, Direction.UP, held);
        var guards = nearby(test, support);
        test.assertTrue(held.getCount() == 1 && guards.size() == 1, "Survival placement spends one " + name + " and creates one guard");
        return guards.getFirst();
    }

    private static List<ChristmasGuard> nearby(GameTestHelper test, BlockPos support) {
        return test.getLevel().getEntitiesOfClass(ChristmasGuard.class, new AABB(support).inflate(1.5));
    }

    private static void click(ServerPlayer player, BlockPos support, Direction face, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        double height = player.level().getBlockState(support).getShape(player.level(), support).max(Direction.Axis.Y);
        var point = new Vec3(support.getX() + .5, support.getY() + height, support.getZ() + .5);
        player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(point, face, support, false));
    }

    private static Item item(String name) { return BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)); }
}
