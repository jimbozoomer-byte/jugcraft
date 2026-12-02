package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ReindeerLiveryGameTests {
    private static Block block(String id) { return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id)); }

    private static void click(ServerPlayer player, ServerLevel level, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, hit);
    }

    @GameTest public void stockTheStallAndWalkThroughItsGate(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos bin = test.absolutePos(new BlockPos(1, 1, 1));
        BlockPos hook = bin.east();
        BlockPos gate = hook.east();
        level.setBlockAndUpdate(hook.south(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(hook, block("stable_harness_hook").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(bin, block("reindeer_feed_bin").defaultBlockState());
        level.setBlockAndUpdate(gate, block("antler_stall_gate").defaultBlockState());

        var wheat = new ItemStack(Items.WHEAT, 4);
        for (int i = 0; i < 4; i++) click(player, level, bin, wheat);
        test.assertTrue(level.getBlockState(bin).getValue(ReindeerLivery.LEVEL) == 3 && wheat.getCount() == 1,
                "Three portions fit in the trough, leaving the fourth in the player's hand");
        var drops = Block.getDrops(level.getBlockState(bin), level, bin, null);
        test.assertTrue(drops.stream().filter(s -> s.is(Items.WHEAT)).mapToInt(ItemStack::getCount).sum() == 3,
                "Breaking the stocked trough returns its three wheat");
        click(player, level, bin, ItemStack.EMPTY);
        test.assertTrue(level.getBlockState(bin).getValue(ReindeerLivery.LEVEL) == 2, "Empty hand takes one portion");
        var lead = new ItemStack(Items.LEAD);
        click(player, level, hook, lead);
        test.assertTrue(level.getBlockState(hook).getValue(ReindeerLivery.OCCUPIED) && lead.isEmpty(), "Hanging a lead consumes one");
        test.assertTrue(Block.getDrops(level.getBlockState(hook), level, hook, null).stream().anyMatch(s -> s.is(Items.LEAD)), "An occupied hook drops its lead");
        click(player, level, hook, ItemStack.EMPTY);
        test.assertTrue(!level.getBlockState(hook).getValue(ReindeerLivery.OCCUPIED), "Taking the lead uncovers the hook");
        click(player, level, gate, ItemStack.EMPTY);
        var open = level.getBlockState(gate);
        test.assertTrue(open.getValue(FenceGateBlock.OPEN) && open.getCollisionShape(level, gate).isEmpty(), "Open antler gate clears the stall entrance");
        click(player, level, gate, ItemStack.EMPTY);
        test.assertTrue(!level.getBlockState(gate).getCollisionShape(level, gate).isEmpty(), "The closed gate contains livestock");
        test.succeed();
    }

    @GameTest public void nameplateKeepsTheNameOnTheWallAndInTheItem(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = test.absolutePos(new BlockPos(1,1,1));
        level.setBlockAndUpdate(pos.south(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(pos, block("brass_stall_nameplate").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        var tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Juniper"));
        click(player, level, pos, tag);
        var plate = (ReindeerLivery.NameplateEntity)level.getBlockEntity(pos);
        test.assertTrue(plate != null && plate.text().equals("Juniper") && tag.getCount() == 1, "The named tag inscribes the plaque");
        var saved = plate.saveWithFullMetadata(level.registryAccess());
        var restored = ReindeerLivery.NAMEPLATE_ENTITY.create(pos, plate.getBlockState());
        restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        test.assertTrue(restored.text().equals("Juniper"), "Text survives a block entity save and load");
        var dropped = Block.getDrops(plate.getBlockState(), level, pos, plate).getFirst();
        var engraving = dropped.get(DataComponents.CUSTOM_NAME);
        test.assertTrue(dropped.is(plate.getBlockState().getBlock().asItem()) && engraving != null && engraving.getString().equals("Juniper"),
                "The brass plate carries its engraving on break, got " + dropped);
        var nextWall = pos.east().south();
        level.setBlockAndUpdate(nextWall, Blocks.SPRUCE_PLANKS.defaultBlockState());
        click(player, level, nextWall, dropped);
        test.assertTrue(level.getBlockEntity(nextWall.north()) instanceof ReindeerLivery.NameplateEntity moved && moved.text().equals("Juniper"),
                "The placed drop shows the same stall name");
        test.succeed();
    }
}
