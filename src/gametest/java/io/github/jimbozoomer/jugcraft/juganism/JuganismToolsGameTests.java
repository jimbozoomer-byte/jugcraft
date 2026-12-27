package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;

public final class JuganismToolsGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final ItemStack EMPTY = ItemStack.EMPTY;

    private static ItemStack result(GameTestHelper h, int width, ItemStack... pieces) {
        var grid = CraftingInput.of(width, pieces.length / width, List.of(pieces));
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel())
                .map(r -> r.value().assemble(grid)).orElse(EMPTY);
    }

    @GameTest(structure = ROOM)
    public void equipmentSetsCraftAndRepairWithTheirOwnMetals(GameTestHelper h) {
        var stick = new ItemStack(Items.STICK);
        for (String tier : List.of("lapis_lazuli", "osmium", "refined_glowstone", "refined_obsidian", "steel", "bronze")) {
            var ingot = tier.equals("lapis_lazuli") ? new ItemStack(Items.LAPIS_LAZULI) : item(tier + "_ingot");
            var rod = tier.equals("steel") ? new ItemStack(Items.IRON_INGOT) : stick;
            var plated = result(h, 3, ingot, new ItemStack(Items.SHIELD), ingot, ingot, ingot, ingot, EMPTY, ingot, EMPTY);
            if (tier.equals("bronze") && !JugcraftConfig.isFeatureEnabled("tin")) {
                h.assertTrue(plated.isEmpty(), "No bronze shield recipe with tin disabled");
                continue;
            }
            h.assertTrue(plated.is(item(tier + "_shield").getItem()) && plated.has(DataComponents.BLOCKS_ATTACKS)
                    && plated.isValidRepairItem(ingot), "Shield blocks and repairs " + tier);
            var pick = result(h, 3, ingot, ingot, ingot, EMPTY, rod, EMPTY, EMPTY, rod, EMPTY);
            var axe = result(h, 2, ingot, ingot, ingot, rod, EMPTY, rod);
            var shovel = result(h, 1, ingot, rod, rod);
            var combined = result(h, 3, axe, pick, shovel, EMPTY, rod, EMPTY, EMPTY, rod, EMPTY);
            h.assertTrue(combined.is(item(tier + "_paxel").getItem()) && combined.isValidRepairItem(ingot)
                    && combined.getDamageValue() == 0, "Paxel from three tools " + tier);
            var chest = result(h, 3, ingot, EMPTY, ingot, ingot, ingot, ingot, ingot, ingot, ingot);
            h.assertTrue(chest.is(item(tier + "_chestplate").getItem()) && chest.isValidRepairItem(ingot)
                    && chest.has(DataComponents.EQUIPPABLE), "Wearable breastplate " + tier);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void wornPartsCannotBecomeFreshPaxels(GameTestHelper h) {
        var axe = item("osmium_axe");
        var pick = item("osmium_pickaxe");
        var shovel = item("osmium_shovel");
        var rod = new ItemStack(Items.STICK);
        for (var part : List.of(axe, pick, shovel)) part.setDamageValue(512);
        var tool = result(h, 3, axe, pick, shovel, EMPTY, rod, EMPTY, EMPTY, rod, EMPTY);
        h.assertTrue(tool.getMaxDamage() == 2048 && tool.getDamageValue() == 1024 && axe.getDamageValue() == 512,
                "Half-worn preview leaves the ingredients alone");
        h.assertTrue(result(h, 3, axe, pick, shovel).isEmpty(), "No shapeless duplicate");
        var vanilla = result(h, 3, new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_PICKAXE),
                new ItemStack(Items.IRON_SHOVEL), EMPTY, rod, EMPTY, EMPTY, rod, EMPTY);
        h.assertTrue(vanilla.is(item("iron_paxel").getItem()), "Iron Paxel keeps its existing ID");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void smithingAndNuggetRecovery(GameTestHelper h) {
        var level = h.getLevel();
        var diamond = item("diamond_paxel");
        diamond.set(DataComponents.CUSTOM_NAME, Component.literal("Quarry"));
        var input = new SmithingRecipeInput(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                diamond, new ItemStack(Items.NETHERITE_INGOT));
        var better = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).orElseThrow().value().assemble(input);
        h.assertTrue(better.is(item("netherite_paxel").getItem()) && better.getHoverName().getString().equals("Quarry"),
                "Template carries the named diamond tool forward");
        var worn = new SingleRecipeInput(item("refined_obsidian_hoe"));
        var nugget = item("refined_obsidian_nugget");
        h.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.BLASTING, worn, level).orElseThrow()
                .value().assemble(worn).is(nugget.getItem()), "Blast for a nugget");
        h.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.SMELTING, worn, level).orElseThrow()
                .value().assemble(worn).is(nugget.getItem()), "Smelt for a nugget");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void materialTraitsAndMiningTiers(GameTestHelper h) {
        var boots = item("refined_glowstone_boots");
        h.assertTrue(boots.is(ItemTags.PIGLIN_LOVED) && boots.is(ItemTags.PIGLIN_SAFE_ARMOR)
                && boots.is(ItemTags.FREEZE_IMMUNE_WEARABLES), "Glowstone protects against cold and piglins");
        h.assertTrue(!item("osmium_helmet").is(ItemTags.PIGLIN_SAFE_ARMOR), "No cross-tier perks");
        var obsidian = Blocks.OBSIDIAN.defaultBlockState();
        var diamond = Blocks.DIAMOND_ORE.defaultBlockState();
        h.assertTrue(!item("lapis_lazuli_paxel").isCorrectToolForDrops(diamond)
                && item("osmium_paxel").isCorrectToolForDrops(diamond)
                && !item("osmium_paxel").isCorrectToolForDrops(obsidian)
                && item("refined_glowstone_paxel").isCorrectToolForDrops(obsidian)
                && item("refined_obsidian_paxel").isCorrectToolForDrops(obsidian), "Harvest restrictions match the metal");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void shieldKeepsBannerNameAndWear(GameTestHelper h) {
        var old = new ItemStack(Items.SHIELD);
        old.setDamageValue(old.getMaxDamage() / 2);
        old.set(DataComponents.CUSTOM_NAME, Component.literal("Harbor Guard"));
        old.set(DataComponents.BASE_COLOR, DyeColor.CYAN);
        var ingot = item("osmium_ingot");
        var plated = result(h, 3, ingot, old, ingot, ingot, ingot, ingot, EMPTY, ingot, EMPTY);
        h.assertTrue(plated.getDamageValue() == 336 && plated.getMaxDamage() == 672
                && plated.get(DataComponents.BASE_COLOR) == DyeColor.CYAN
                && plated.getHoverName().getString().equals("Harbor Guard"), "Keep the decoration, name and wear");
        var red = new ItemStack(Items.BANNER.pick(DyeColor.RED));
        var plain = item("refined_glowstone_shield");
        plain.setDamageValue(110);
        var colored = result(h, 2, red, plain);
        h.assertTrue(colored.is(plain.getItem()) && colored.getDamageValue() == 110
                && colored.get(DataComponents.BASE_COLOR) == DyeColor.RED && !plain.has(DataComponents.BASE_COLOR),
                "Decorate the upgraded shield without mutating its input");
        h.assertTrue(result(h, 2, red, plated).isEmpty() && result(h, 2, red, colored).isEmpty(),
                "Do not overwrite an existing pattern");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paxelStripsLogsAndCreatesPaths(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(3, 3, 3));
        var hand = InteractionHand.MAIN_HAND;
        var tool = item("refined_obsidian_paxel");
        player.setItemInHand(hand, tool);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var context = new UseOnContext(player, hand, hit);
        level.setBlockAndUpdate(pos, Blocks.OAK_LOG.defaultBlockState());
        tool.useOn(context);
        h.assertTrue(level.getBlockState(pos).is(Blocks.STRIPPED_OAK_LOG) && tool.getDamageValue() == 1, "Strip log once");
        level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        tool.useOn(context);
        h.assertTrue(level.getBlockState(pos).is(Blocks.DIRT_PATH) && tool.getDamageValue() == 2, "Path once");
        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        tool.useOn(context);
        h.assertTrue(level.getBlockState(pos).is(Blocks.STONE) && tool.getDamageValue() == 2, "No action on stone");
        h.succeed();
    }
}
