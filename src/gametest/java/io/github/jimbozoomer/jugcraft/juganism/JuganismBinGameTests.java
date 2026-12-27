package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class JuganismBinGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(5, 3, 5);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)));
    }

    @GameTest(structure = ROOM)
    public void lockedEmptyBinRemembersTheLabelWithoutStock(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var player = TestPlayers.survivor(h);
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        h.setBlock(AT, Juganism.BINS.getFirst());
        var bin = h.getBlockEntity(AT, BinEntity.class);
        var tool = item("configurator");
        player.setItemInHand(HAND, tool);
        UseBlockCallback.EVENT.invoker().interact(player, level, HAND, hit);
        h.assertTrue(!bin.locked(), "A blank bin needs a sample first");
        var stack = new ItemStack(Items.GOLD_INGOT, 7);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Mint"));
        var mint = ItemVariant.of(stack);
        h.assertTrue(bin.store(stack) == 7 && stack.isEmpty(), "Paid sample");
        UseBlockCallback.EVENT.invoker().interact(player, level, HAND, hit);
        h.assertTrue(bin.locked() && bin.count() == 7 && bin.signal() == 1, "Locking spends nothing");
        var port = ItemStorage.SIDED.find(level, pos, Direction.DOWN);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.extract(mint, 7, tx) == 7 && port.insert(ItemVariant.of(Items.GOLD_INGOT), 1, tx) == 0,
                    "No relabeling within the last withdrawal");
        }
        h.assertTrue(bin.count() == 7 && bin.locked(), "Rolling back restores real stock and leaves the filter alone");
        var pulled = bin.take();
        h.assertTrue(pulled.getCount() == 7 && mint.matches(pulled) && bin.take().isEmpty()
                && bin.signal() == 0 && bin.sample().isEmpty() && mint.matches(bin.label()), "Only the label remains");
        var saved = bin.saveWithoutMetadata(level.registryAccess());
        bin.toggleLock();
        bin.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        h.assertTrue(bin.locked() && bin.count() == 0 && mint.matches(bin.label()), "An empty lock survives reload");
        var kit = new ItemStack(Juganism.INSTALLERS.get(1));
        player.setItemInHand(HAND, kit);
        kit.useOn(new UseOnContext(player, HAND, hit));
        var next = h.getBlockEntity(AT, BinEntity.class);
        h.assertTrue(kit.isEmpty() && next.locked() && next.count() == 0 && mint.matches(next.label()),
                "Upgrade a locked empty bin in place");
        var plain = new ItemStack(Items.GOLD_INGOT);
        h.assertTrue(next.store(plain) == 0 && plain.getCount() == 1 && next.store(pulled) == 7,
                "Reject a different component and accept the original stack");
        player.setItemInHand(HAND, tool);
        UseBlockCallback.EVENT.invoker().interact(player, level, HAND, hit);
        h.assertTrue(!next.locked() && next.take().getCount() == 7 && next.store(plain) == 1,
                "Releasing a lock keeps goods and permits a new type after emptying");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void lockSurvivesPickupLastRecipeAndCraftedUpgrade(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getServer().getRecipeManager();
        h.setBlock(AT, Juganism.BINS.getFirst());
        var bin = h.getBlockEntity(AT, BinEntity.class);
        bin.store(new ItemStack(Items.APPLE));
        bin.toggleLock();
        var drops = Block.getDrops(bin.getBlockState(), level, h.absolutePos(AT), bin,
                TestPlayers.survivor(h), new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().get(Juganism.binContents).locked(), "One locked drop");
        var grid = CraftingInput.of(1, 1, drops);
        var unpack = manager.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        var empty = unpack.getRemainingItems(grid).getFirst();
        var filter = empty.get(Juganism.binContents);
        h.assertTrue(unpack.assemble(grid).is(Items.APPLE) && filter.locked() && filter.count() == 0,
                "Last item leaves a locked empty bin");
        h.assertTrue(!unpack.matches(CraftingInput.of(1, 1, List.of(empty)), level), "Cannot unpack the label");
        var refill = CraftingInput.of(2, 1, List.of(empty, new ItemStack(Items.APPLE)));
        var pack = manager.getRecipeFor(RecipeType.CRAFTING, refill, level).orElseThrow().value();
        h.assertTrue(!pack.matches(CraftingInput.of(2, 1, List.of(empty, new ItemStack(Items.CARROT))), level)
                && pack.assemble(refill).get(Juganism.binContents).equals(new BinEntity.Contents(filter.item(), 1, true)),
                "Packing obeys the same filter when empty");
        var c = new ItemStack(Items.COBBLESTONE);
        var a = item("infused_alloy");
        var upgrade = CraftingInput.of(3, 3, List.of(c, item("advanced_circuit"), c, a, empty, a, c, c, c));
        var result = manager.getRecipeFor(RecipeType.CRAFTING, upgrade, level).orElseThrow().value().assemble(upgrade);
        h.assertTrue(result.is(Juganism.BINS.get(1).asItem()) && filter.equals(result.get(Juganism.binContents)),
                "A crafting upgrade preserves the empty lock");
        h.succeed();
    }
}
