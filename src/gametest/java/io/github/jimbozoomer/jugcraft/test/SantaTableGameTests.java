package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.CandyBowlBlock;
import io.github.jimbozoomer.jugcraft.agriculture.CandyBowlBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.ShowcaseBlockEntity;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class SantaTableGameTests {
    private static final String ARENA = "jugcraft-test:tatterlace_arena";
    private static final List<String> COOKIE_FLAVORS = List.of("honey_cookie", "sweet_berry_cookie", "bat_wing_cookie",
            "gingerbread_cookie", "ecology_maple_cookie", "pocket_holiday_cookie", "jugtania_mana_cookie");

    @GameTest
    public void recipesProduceOneServingAndReturnTheBucket(GameTestHelper test) {
        var level = test.getLevel();
        test.assertTrue(milkGlass() != Blocks.AIR && cookiePlate() != Blocks.AIR, "Both decorations are registered");
        var milkInput = CraftingInput.of(2, 1, List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.GLASS)));
        var milk = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, milkInput, level).orElseThrow().value();
        var result = milk.assemble(milkInput);
        test.assertTrue(result.is(milkGlass().asItem()) && result.getCount() == 1, "Glass and a milk bucket craft one serving, got " + result);
        var leftovers = milk.getRemainingItems(milkInput);
        test.assertTrue(leftovers.get(0).is(Items.BUCKET) && leftovers.get(0).getCount() == 1 && leftovers.get(1).isEmpty(),
                "Only the empty bucket returns to the crafting grid");

        var dish = BuiltInRegistries.ITEM.getValue(Jugcraft.id("plate"));
        var cookies = CraftingInput.of(3, 2, List.of(dish, Items.COOKIE, Items.COOKIE, Items.COOKIE, Items.SWEET_BERRIES, Items.SUGAR)
                .stream().map(ItemStack::new).toList());
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, cookies, level).orElseThrow().value();
        var plateResult = recipe.assemble(cookies);
        test.assertTrue(plateResult.is(cookiePlate().asItem()) && plateResult.getCount() == 1
                && recipe.getRemainingItems(cookies).stream().allMatch(ItemStack::isEmpty),
                "The ceramic plate and baking ingredients become one decorated cookie plate");
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void eitherPlacementOrderCanBeServedAndCleared(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        var level = test.getLevel();
        var plate = cookiePlate();
        var glass = milkGlass();
        var withMilk = (BooleanProperty) plate.getStateDefinition().getProperty("with_milk");
        for (var first : List.of(plate, glass)) {
            var pos = test.absolutePos(new BlockPos(first == plate ? 3 : 7, 4, 4));
            level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
            player.snapTo(Vec3.atCenterOf(pos.south(2)));
            player.setYRot(180);
            click(player, pos.below(), new ItemStack(first));
            test.assertTrue(level.getBlockState(pos).is(first) && player.getMainHandItem().isEmpty(),
                    "Placing the first decoration uses it");
            var second = first == plate ? glass : plate;
            click(player, pos, new ItemStack(second, 2));
            var setting = level.getBlockState(pos);
            test.assertTrue(setting.is(plate) && setting.getValue(withMilk)
                    && setting.getValue(BlockStateProperties.HORIZONTAL_FACING) == player.getDirection().getOpposite()
                    && player.getMainHandItem().is(second.asItem()) && player.getMainHandItem().getCount() == 1,
                    "Pairing uses exactly one decoration and orients the setting toward the player");
            click(player, pos, new ItemStack(Items.STICK));
            test.assertTrue(level.getBlockState(pos).getValue(withMilk) && player.getMainHandItem().is(Items.STICK),
                    "An occupied hand leaves both decorations on the table");
            click(player, pos, ItemStack.EMPTY);
            test.assertTrue(level.getBlockState(pos).is(plate) && !level.getBlockState(pos).getValue(withMilk)
                    && player.getMainHandItem().is(glass.asItem()) && player.getMainHandItem().getCount() == 1,
                    "An empty hand retrieves exactly one glass and leaves the cookies");
            click(player, pos, ItemStack.EMPTY);
            test.assertTrue(player.getMainHandItem().isEmpty(), "A cleared setting cannot dispense a second glass");
        }
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void breakingEachArrangementReturnsExactlyItsContents(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        var level = test.getLevel();
        var plate = cookiePlate();
        var glass = milkGlass();
        var pos = test.absolutePos(new BlockPos(3, 4, 4));
        for (var serving : List.of(List.of(plate), List.of(glass), List.of(plate, glass))) {
            level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
            player.snapTo(Vec3.atCenterOf(pos.south(2)));
            click(player, pos.below(), new ItemStack(serving.getFirst()));
            if (serving.size() == 2) click(player, pos, new ItemStack(serving.getLast()));
            var state = level.getBlockState(pos);
            test.assertTrue(player.hasCorrectToolForDrops(state), "A player can pick up " + state + " by hand");
            test.assertTrue(player.gameMode.destroyBlock(pos) && level.getBlockState(pos).isAir(),
                    "Survival player broke the setting");
            var dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.25))
                    .stream().map(ItemEntity::getItem).toList();
            test.assertTrue(serving.stream().allMatch(block -> count(dropped, block.asItem()) == 1)
                    && dropped.stream().mapToInt(ItemStack::getCount).sum() == serving.size(),
                    "Expected one of each " + serving + ", got " + dropped);
            pos = pos.east(3);
        }
        test.succeed();
    }

    private static int count(List<ItemStack> items, Item target) {
        return items.stream().filter(stack -> stack.is(target)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(structure = ARENA)
    public void assortedPlateAcceptsAndReturnsEachCookie(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(4, 4, 4));
        level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
        player.snapTo(Vec3.atCenterOf(pos.north(2)));
        var plate = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("plate"));
        var assorted = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("assorted_cookie_plate"));
        for (String id : COOKIE_FLAVORS) {
            level.setBlockAndUpdate(pos, plate.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            var cookie = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)), 2);
            cookie.set(DataComponents.CUSTOM_NAME, Component.literal("Baked for Santa"));
            var wanted = cookie.copyWithCount(1);
            clickAt(player, pos, cookie, 10.6, 7.1);
            test.assertTrue(level.getBlockState(pos).is(assorted) && cookie.getCount() == 1, "First " + id + " starts an assortment");
            var shown = (ShowcaseBlockEntity) level.getBlockEntity(pos);
            test.assertTrue(shown.places() == 3 && shown.count() == 1 && ItemStack.isSameItemSameComponents(shown.get(1), wanted),
                    "North-facing plate stores the named " + id + " under the player's aim");
            clickAt(player, pos, ItemStack.EMPTY, 5.65, 5.65);
            test.assertTrue(level.getBlockState(pos).is(plate) && ItemStack.isSameItemSameComponents(player.getMainHandItem(), wanted)
                    && player.getMainHandItem().getCount() == 1, "Picking near an empty spot returns the remaining " + id + " intact");
        }
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void assortedPlateFillsGapsSupportsAimedPickupAndDropsExactContents(GameTestHelper test) {
        var player = TestPlayers.survivor(test);
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(4, 4, 4));
        level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
        var plate = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("plate"));
        level.setBlockAndUpdate(pos, plate.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        player.snapTo(Vec3.atCenterOf(pos.north(2)));
        clickAt(player, pos, new ItemStack(Items.COOKIE), 5.65, 5.65);
        var honey = BuiltInRegistries.ITEM.getValue(Jugcraft.id("honey_cookie"));
        var berry = BuiltInRegistries.ITEM.getValue(Jugcraft.id("sweet_berry_cookie"));
        clickAt(player, pos, new ItemStack(honey), 6.8, 10.8);
        clickAt(player, pos, new ItemStack(berry), 6.8, 10.8);
        var shown = (ShowcaseBlockEntity) level.getBlockEntity(pos);
        test.assertTrue(shown.places() == 3 && shown.count() == 3 && shown.get(0).is(Items.COOKIE)
                && shown.get(1).is(berry) && shown.get(2).is(honey), "Clicking a filled spot adds to the remaining space");
        var extra = new ItemStack(Items.COOKIE, 2);
        clickAt(player, pos, extra, 5.65, 5.65);
        test.assertTrue(extra.getCount() == 2 && shown.count() == 3 && shown.get(0).is(Items.COOKIE)
                && shown.get(1).is(berry) && shown.get(2).is(honey), "Holding another cookie leaves a full plate intact");
        clickAt(player, pos, ItemStack.EMPTY, 6.8, 10.8);
        test.assertTrue(player.getMainHandItem().is(honey) && shown.get(2).isEmpty() && shown.count() == 2,
                "An empty hand retrieves the cookie under the pointer");
        test.assertTrue(player.gameMode.destroyBlock(pos), "Empty the display by breaking its plate");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.5)).stream().map(ItemEntity::getItem).toList();
        test.assertTrue(count(drops, plate.asItem()) == 1 && count(drops, Items.COOKIE) == 1 && count(drops, berry) == 1
                && drops.stream().mapToInt(ItemStack::getCount).sum() == 3, "Breaking returns the ordinary plate and every remaining cookie once");
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void craftedChocolateChipPlatePlacesThreeRealCookies(GameTestHelper test) {
        var level = test.getLevel();
        var player = TestPlayers.survivor(test);
        var plate = BuiltInRegistries.ITEM.getValue(Jugcraft.id("plate"));
        var input = CraftingInput.of(2, 2, List.of(plate, Items.COOKIE, Items.COOKIE, Items.COOKIE).stream().map(ItemStack::new).toList());
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value();
        var crafted = recipe.assemble(input);
        test.assertTrue(crafted.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id("chocolate_chip_cookie_plate")))
                && crafted.getCount() == 1, "The four ingredients make one chocolate-chip plate");
        var pos = test.absolutePos(new BlockPos(4, 4, 4));
        level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
        player.snapTo(Vec3.atCenterOf(pos.north(2)));
        click(player, pos.below(), crafted);
        var shown = (ShowcaseBlockEntity) level.getBlockEntity(pos);
        test.assertTrue(shown != null && shown.getBlockState().is(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("assorted_cookie_plate")))
                && crafted.isEmpty() && shown.count() == 3, "A crafted plate places a full interactive assortment");
        for (int i = 0; i < shown.places(); i++) test.assertTrue(shown.get(i).is(Items.COOKIE) && shown.get(i).getCount() == 1,
                "Slot " + i + " holds exactly one chocolate-chip cookie");
        test.succeed();
    }

    private static void clickAt(ServerPlayer player, BlockPos pos, ItemStack held, double x, double z) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(x / 16, .15, z / 16), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, player.level(), held, InteractionHand.MAIN_HAND, hit);
    }

    @GameTest(structure = ARENA)
    public void oldFoodPlateConvertsOnceAndMilkCanBeClearedFirstOrLast(GameTestHelper test) {
        var level = test.getLevel();
        var player = TestPlayers.survivor(test);
        var pos = test.absolutePos(new BlockPos(4, 4, 4));
        var regular = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("plate"));
        var mixed = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("assorted_cookie_plate"));
        var honey = BuiltInRegistries.ITEM.getValue(Jugcraft.id("honey_cookie"));
        var withMilk = (BooleanProperty) mixed.getStateDefinition().getProperty("with_milk");
        level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(pos, regular.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        var old = (ShowcaseBlockEntity) level.getBlockEntity(pos);
        var named = new ItemStack(Items.COOKIE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Old family recipe"));
        old.put(0, named);
        player.snapTo(Vec3.atCenterOf(pos.north(2)));
        clickAt(player, pos, new ItemStack(honey), 7.1, 5.4);
        var result = level.getBlockState(pos);
        test.assertTrue(result.is(mixed) && result.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.WEST,
                "An existing, partly served regular plate upgrades in its original orientation");
        var shown = (ShowcaseBlockEntity) level.getBlockEntity(pos);
        test.assertTrue(shown.count() == 2 && shown.get(1).is(honey), "Aiming accounts for the west-facing plate");
        click(player, pos, new ItemStack(milkGlass()));
        test.assertTrue(level.getBlockState(pos).getValue(withMilk) && shown.count() == 2, "Glass joins the existing cookies");
        var plateSave = shown.saveWithoutMetadata(level.registryAccess());
        var restored = new ShowcaseBlockEntity(shown.getType(), pos, level.getBlockState(pos));
        restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), plateSave));
        test.assertTrue(restored.places() == 3 && restored.count() == 2 && restored.get(1).is(honey)
                && ItemStack.isSameItemSameComponents(restored.get(0), named) && restored.get(0).getCount() == 1
                && restored.get(2).isEmpty(), "The named cookie, honey cookie and unfilled slot survive actual NBT save/load");
        player.setShiftKeyDown(true);
        click(player, pos, ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        test.assertTrue(!level.getBlockState(pos).getValue(withMilk) && player.getMainHandItem().is(milkGlass().asItem())
                && shown.count() == 2, "Sneaking retrieves just the glass");
        click(player, pos, new ItemStack(milkGlass()));
        click(player, pos, ItemStack.EMPTY);
        var first = player.getMainHandItem().copy();
        click(player, pos, ItemStack.EMPTY);
        var second = player.getMainHandItem().copy();
        test.assertTrue((ItemStack.isSameItemSameComponents(first, named) && second.is(honey))
                || (ItemStack.isSameItemSameComponents(second, named) && first.is(honey)), "Both original cookies return in full");
        test.assertTrue(level.getBlockState(pos).is(mixed) && level.getBlockState(pos).getValue(withMilk)
                && shown.count() == 0, "Milk keeps the setting together when the last cookie is taken");
        click(player, pos, ItemStack.EMPTY);
        test.assertTrue(player.getMainHandItem().is(milkGlass().asItem()) && level.getBlockState(pos).is(regular),
                "The final empty-hand click retrieves milk and leaves an ordinary plate");
        test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.5)).isEmpty(),
                "Converting native plates and retrieving their contents creates no additional drops");
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void placingOrdinaryAndChocolatePlatesOnGlassPreservesEverything(GameTestHelper test) {
        var level = test.getLevel();
        var player = TestPlayers.survivor(test);
        var regular = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("plate"));
        var mixed = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("assorted_cookie_plate"));
        var full = BuiltInRegistries.ITEM.getValue(Jugcraft.id("chocolate_chip_cookie_plate"));
        var withMilk = (BooleanProperty) mixed.getStateDefinition().getProperty("with_milk");
        for (int cookies : List.of(0, 3)) {
            var pos = test.absolutePos(new BlockPos(3 + cookies, 4, 4));
            level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
            player.snapTo(Vec3.atCenterOf(pos.south(2)));
            click(player, pos.below(), new ItemStack(milkGlass()));
            var held = new ItemStack(cookies == 0 ? regular.asItem() : full, 2);
            click(player, pos, held);
            var state = level.getBlockState(pos);
            test.assertTrue(state.is(mixed) && state.getValue(withMilk) && held.getCount() == 1, "Adding a plate uses exactly one");
            var shown = (ShowcaseBlockEntity) level.getBlockEntity(pos);
            test.assertTrue(shown.count() == cookies, "Milk is served with " + cookies + " cookies");
            test.assertTrue(player.gameMode.destroyBlock(pos), "The combined setting breaks by hand");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.5)).stream().map(ItemEntity::getItem).toList();
            test.assertTrue(count(drops, Items.COOKIE) == cookies && count(drops, regular.asItem()) == 1
                    && count(drops, milkGlass().asItem()) == 1 && drops.stream().mapToInt(ItemStack::getCount).sum() == cookies + 2,
                    "Paired setting returns one plate, one glass and every cookie");
        }
        test.succeed();
    }

    @GameTest(structure = ARENA)
    public void peppermintBowlModelsTrackTheActualTreatsWhenFillingAndEmptying(GameTestHelper test) {
        var level = test.getLevel();
        var player = TestPlayers.survivor(test);
        var pinwheel = BuiltInRegistries.ITEM.getValue(Jugcraft.id("peppermint_pinwheel"));
        var mint = BuiltInRegistries.ITEM.getValue(Jugcraft.id("mint"));
        var input = CraftingInput.of(3, 1, List.of(mint, Items.SUGAR, Items.SUGAR).stream().map(ItemStack::new).toList());
        var output = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value().assemble(input);
        test.assertTrue(output.is(pinwheel) && output.getCount() == 4 && output.get(DataComponents.FOOD) != null,
                "Mint and two sugar make four edible peppermint pinwheels");
        var cane = BuiltInRegistries.ITEM.getValue(Jugcraft.id("holidayworks_candy_cane"));
        var pocketCane = BuiltInRegistries.ITEM.getValue(Jugcraft.id("pocket_candy_cane"));
        var jelly = BuiltInRegistries.ITEM.getValue(Jugcraft.id("cavern_jelly_bean"));
        var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("candy_bowl"));
        var sweets = (IntegerProperty) block.getStateDefinition().getProperty("sweets");
        var pos = test.absolutePos(new BlockPos(4, 4, 4));
        level.setBlockAndUpdate(pos.below(), Blocks.OAK_PLANKS.defaultBlockState());
        player.snapTo(Vec3.atCenterOf(pos.north(2)));
        click(player, pos.below(), new ItemStack(block));
        var bowl = (CandyBowlBlockEntity) level.getBlockEntity(pos);
        test.assertTrue(bowl != null && player.getUUID().equals(bowl.owner()), "Placed bowl remembers its owner");
        for (int mask = 0; mask < 8; mask++) {
            if (mask == 0) click(player, pos, new ItemStack(Items.COOKIE));
            if ((mask & 1) != 0) click(player, pos, new ItemStack(pinwheel));
            if ((mask & 2) != 0) click(player, pos, new ItemStack(mask % 2 == 0 ? cane : pocketCane));
            if ((mask & 4) != 0) click(player, pos, new ItemStack(jelly));
            test.assertTrue(bowl.count() == Math.max(1, Integer.bitCount(mask)) && level.getBlockState(pos).getValue(sweets) == mask
                    && level.getBlockState(pos).getValue(CandyBowlBlock.FILL) == 1, "Low fill independently displays candy combination " + mask);
            int expected = mask;
            while (bowl.count() > 0) {
                var serving = bowl.handOut();
                if (serving.is(pinwheel)) expected &= ~1;
                if (serving.is(cane) || serving.is(pocketCane)) expected &= ~2;
                if (serving.is(jelly)) expected &= ~4;
                test.assertTrue(serving.getCount() == 1 && level.getBlockState(pos).getValue(sweets) == expected,
                        "Each withdrawn treat immediately updates the visible stock");
            }
            test.assertTrue(level.getBlockState(pos).getValue(CandyBowlBlock.FILL) == 0, "An empty bowl looks empty");
        }
        click(player, pos, new ItemStack(Items.COOKIE));
        click(player, pos, new ItemStack(pinwheel));
        test.assertTrue(level.getBlockState(pos).getValue(sweets) == 5, "Legacy treats share the assorted candy pieces beside a peppermint");
        var one = bowl.handOut();
        test.assertTrue(level.getBlockState(pos).getValue(sweets) == (one.is(pinwheel) ? 0 : 1),
                "The remaining single treat returns to its own visual style");
        bowl.handOut();
        click(player, pos, new ItemStack(cane, 16));
        test.assertTrue(level.getBlockState(pos).getValue(CandyBowlBlock.FILL) == 2, "Sixteen canes reach the middle fill tier");
        click(player, pos, new ItemStack(pinwheel, 32));
        test.assertTrue(level.getBlockState(pos).getValue(CandyBowlBlock.FILL) == 3, "Forty-eight treats reach the highest tier");
        var excess = new ItemStack(jelly, 24);
        click(player, pos, excess);
        test.assertTrue(bowl.count() == 64 && excess.getCount() == 8 && level.getBlockState(pos).getValue(sweets) == 7,
                "All three kinds share capacity and surplus stays in the hand");
        var visitor = TestPlayers.mock(test);
        long night = 4;
        test.assertTrue(bowl.take(visitor, night) == CandyBowlBlockEntity.Taken.TAKEN, "Visitor took one treat before the save");
        var oldTreat = new ItemStack(Items.COOKIE);
        oldTreat.set(DataComponents.CUSTOM_NAME, Component.literal("Grandma's biscuit"));
        bowl.add(oldTreat);
        var stock = bowl.companionStock();
        var saved = bowl.saveWithoutMetadata(level.registryAccess());
        // Older worlds have no candy-mask value; restoring the stock must repair their display after loading.
        var oldState = level.getBlockState(pos).setValue(sweets, 0);
        level.setBlockAndUpdate(pos, oldState);
        var loaded = new CandyBowlBlockEntity(pos, oldState);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        level.setBlockEntity(loaded);
        test.assertTrue(loaded.count() == 64 && loaded.companionStock().size() == stock.size() && player.getUUID().equals(loaded.owner()),
                "The original owner and all legacy and Christmas stock survive a reload");
        var restoredStock = loaded.companionStock();
        for (int i = 0; i < stock.size(); i++) {
            test.assertTrue(ItemStack.isSameItemSameComponents(restoredStock.get(i), stock.get(i))
                    && restoredStock.get(i).getCount() == stock.get(i).getCount(), "Saved stock retains exact item components and quantity");
        }
        test.runAfterDelay(3, () -> {
            test.assertTrue(level.getBlockState(pos).getValue(sweets) == 7, "Existing stocked bowls regain their correct visible candy after loading");
            test.assertTrue(loaded.take(visitor, night) == CandyBowlBlockEntity.Taken.HAD_ONE
                    && loaded.take(visitor, night + 1) == CandyBowlBlockEntity.Taken.TAKEN, "Reload preserves the visitor's one-treat-per-night allowance");
            test.assertTrue(loaded.take(player, night) == CandyBowlBlockEntity.Taken.TAKEN
                    && loaded.take(player, night) == CandyBowlBlockEntity.Taken.TAKEN, "The placer still has unrestricted access");
            test.succeed();
        });
    }

    private static Block milkGlass() {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("santa_milk_glass"));
    }

    private static Block cookiePlate() {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("santa_cookie_plate"));
    }

    private static void click(ServerPlayer player, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, player.level(), held, InteractionHand.MAIN_HAND, hit);
    }
}
