package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class JuganismParcelGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);

    @GameTest(structure = ROOM, maxTicks = 80)
    public void packTransportAndReturn(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var origin = h.absolutePos(AT);
        var target = origin.east(3);
        var saw = JuganismGearGameTests.item("sawdust");
        var e = ItemStack.EMPTY;
        var box = JuganismGearGameTests.craft(h, saw, saw, e, saw, saw, e, e, e, e);
        h.assertTrue(box.is(cardboardBox.asItem()) && !box.has(packedBlock), "Four sawdust make one box");
        var state = Blocks.CHEST.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
        world.setBlockAndUpdate(origin, state);
        var chest = (RandomizableContainerBlockEntity)world.getBlockEntity(origin);
        var named = new ItemStack(Items.CHEST);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Workshop"));
        chest.applyComponentsFromItemStack(named);
        var stack = new ItemStack(Items.EMERALD, 27);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Reserve"));
        chest.setItem(26, stack.copy());
        h.assertTrue(cardboardBox.pack(world, origin, player, Direction.UP, box) && box.isEmpty(), "Wrap a full chest");
        var cell = world.getBlockEntity(origin);
        var reg = world.registryAccess();
        var saved = cell.saveWithoutMetadata(reg);
        cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        var drops = Block.getDrops(cell.getBlockState(), world, origin, cell, player, e);
        world.removeBlock(origin, false);
        h.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(1)).isEmpty(), "No loose duplicates");
        h.assertTrue(drops.size() == 1 && drops.getFirst().has(packedBlock) && drops.getFirst().getMaxStackSize() == 1,
                "One sealed drop");
        var carried = drops.getFirst();
        world.setBlockAndUpdate(target, cardboardBox.defaultBlockState().setValue(CardboardBoxBlock.STORAGE, true));
        world.getBlockEntity(target).applyComponentsFromItemStack(carried);
        h.assertTrue(cardboardBox.unpack(world, target, player, Direction.UP), "Restore chest");
        var restored = (RandomizableContainerBlockEntity)world.getBlockEntity(target);
        h.assertTrue(restored.getBlockState().equals(state) && "Workshop".equals(restored.getName().getString())
                && ItemStack.matches(restored.getItem(26), stack), "Restore slot 26, quantity, names and facing");
        h.assertFalse(cardboardBox.unpack(world, target, player, Direction.UP), "Cannot unpack twice");
        h.assertTrue(player.getInventory().countItem(cardboardBox.asItem()) == 1, "Return one box");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void refuseUnsafeContainersAndClaims(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var box = new ItemStack(cardboardBox, 4);
        for (var state : java.util.List.of(Blocks.BEDROCK.defaultBlockState(), Blocks.SPAWNER.defaultBlockState(),
                Blocks.OAK_DOOR.defaultBlockState(), Blocks.CHEST.defaultBlockState().setValue(CHEST_TYPE, ChestType.RIGHT),
                Blocks.CHEST.defaultBlockState().setValue(WATERLOGGED, true))) {
            world.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            h.assertFalse(cardboardBox.pack(world, pos, player, Direction.UP, box), "Unsafe " + state);
        }
        world.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        var barrel = (RandomizableContainerBlockEntity)world.getBlockEntity(pos);
        barrel.setItem(0, new ItemStack(Items.SHULKER_BOX));
        h.assertFalse(cardboardBox.pack(world, pos, player, Direction.UP, box), "No nested storage");
        h.assertTrue(barrel.getItem(0).is(Items.SHULKER_BOX) && box.getCount() == 4, "Rejection is free");
        barrel.setItem(0, new ItemStack(Items.COAL, 11));
        var owner = TestPlayers.mock(h);
        var land = LandRegistry.get(world.getServer());
        var key = LandRegistry.keyOf(pos);
        var book = Ledger.get(world.getServer()).book();
        try {
            land.assign(book, key, book.account(owner.getUUID(), "ParcelOwner"), 0);
            h.assertFalse(cardboardBox.pack(world, pos, player, Direction.UP, box), "Foreign claim");
            h.assertTrue(barrel.getItem(0).getCount() == 11 && box.getCount() == 4, "Claim protects contents");
        } finally {
            land.abandon(owner, book, key, true, 0);
        }
        h.assertTrue(cardboardBox.pack(world, pos, player, Direction.UP, box)
                && cardboardBox.unpack(world, pos, player, Direction.UP), "Unclaimed barrel");
        h.assertTrue(((RandomizableContainerBlockEntity)world.getBlockEntity(pos)).getItem(0).getCount() == 11,
                "Unpacked barrel");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void deskTrustIsPrivateAndRevocable(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var guest = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        owner.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(2)));
        guest.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(3)));
        var desk = securityDesk.defaultBlockState();
        world.setBlockAndUpdate(pos, desk);
        securityDesk.setPlacedBy(world, pos, desk, owner, new ItemStack(securityDesk));
        var chest = pos.east(2);
        world.setBlockAndUpdate(chest, personalChest.defaultBlockState());
        var storage = (PersonalStorageEntity)world.getBlockEntity(chest);
        storage.assign(owner);
        var session = new SecurityMenu.Session(owner, pos);
        var menu = session.createMenu(8, owner.getInventory(), owner);
        int row = session.entries.indexOf(StorageTrust.Guest.of(guest));
        h.assertTrue(row >= 0 && menu.stillValid(owner) && !menu.stillValid(guest), "Desk roster belongs to viewer");
        h.assertFalse(menu.clickMenuButton(guest, row) || menu.clickMenuButton(owner, -1)
                || menu.clickMenuButton(owner, SecurityMenu.ENABLE), "No spoofing or empty sharing");
        guest.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(19)));
        h.assertFalse(menu.clickMenuButton(owner, row), "Recheck distance at grant time");
        guest.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(18)));
        h.assertTrue(menu.clickMenuButton(owner, row) && menu.trusted(row), "Grant at exactly 16 blocks");
        guest.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(3)));
        h.assertTrue(!menu.sharing() && storage.canOpen(owner) && !storage.canOpen(guest),
                "Default private even with a guest");
        h.assertTrue(!menu.clickMenuButton(owner, row) && menu.clickMenuButton(owner, SecurityMenu.ENABLE)
                && storage.canOpen(guest), "Explicitly enable placed storage");
        var store = StorageTrust.get(world);
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var saved = StorageTrust.CODEC.encodeStart(ops, store).getOrThrow();
        var copy = StorageTrust.CODEC.parse(ops, saved).getOrThrow();
        h.assertTrue(copy.admits(owner.getUUID(), guest.getUUID()) && !copy.admits(guest.getUUID(), owner.getUUID()),
                "Sharing persists in one direction");
        var open = storage.createMenu(9, guest.getInventory(), guest);
        h.assertTrue(open.stillValid(guest), "Guest can use a placed chest");
        h.assertTrue(menu.clickMenuButton(owner, SecurityMenu.PAUSE) && !open.stillValid(guest)
                && menu.count() == 1, "Revocation closes old menus without clearing roster");
        h.assertTrue(menu.clickMenuButton(owner, SecurityMenu.ENABLE), "Resume sharing");
        var land = LandRegistry.get(world.getServer());
        var key = LandRegistry.keyOf(chest);
        var book = Ledger.get(world.getServer()).book();
        try {
            land.assign(book, key, book.account(owner.getUUID(), "BoxOwner"), 0);
            h.assertFalse(storage.canOpen(guest), "Trust cannot bypass land permissions");
        } finally {
            land.abandon(owner, book, key, true, 0);
        }
        guest.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(19)));
        h.assertTrue(menu.clickMenuButton(owner, row + SecurityMenu.REMOVE) && !menu.sharing()
                && !store.listed(owner.getUUID(), guest.getUUID()), "Remove a guest who left and revert to private");
        world.removeBlock(pos.above(), false);
        h.assertTrue(world.getBlockState(pos).isAir() && !menu.stillValid(owner), "One desk across both halves");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void preferredOreAndBackPressure(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        player.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(2)));
        h.setBlock(AT, oredictionificator);
        var unit = (OredictionificatorEntity)world.getBlockEntity(pos);
        var ore = new ItemStack(Items.DEEPSLATE_IRON_ORE, 5);
        var iron = new ItemStack(Items.IRON_ORE);
        h.assertFalse(unit.canPlaceItemThroughFace(0, ore, Direction.UP), "No unconfigured automated input");
        unit.setItem(0, ore);
        var menu = unit.createMenu(5, player.getInventory());
        h.assertTrue(menu instanceof OredictionificatorMenu, "Working filter controls");
        var screen = (OredictionificatorMenu)menu;
        h.assertTrue(screen.options() >= 2 && screen.preview().is(Items.DEEPSLATE_IRON_ORE),
                "Include vanilla iron ore pair " + ore.typeHolder().tags().toList());
        h.assertFalse(unit.configure(new ItemStack(Items.IRON_INGOT)) || unit.configure(new ItemStack(Items.GOLD_ORE)),
                "Never convert across material or form");
        h.assertTrue(screen.clickMenuButton(player, OredictionificatorMenu.NEXT)
                && screen.preview().is(Items.IRON_ORE) && screen.clickMenuButton(player, OredictionificatorMenu.SAVE)
                && screen.filter(0).is(Items.IRON_ORE), "Save preferred stone variant");
        var decorated = ore.copy();
        decorated.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        h.assertTrue(unit.canPlaceItemThroughFace(0, ore, Direction.NORTH)
                && !unit.canPlaceItemThroughFace(0, decorated, Direction.UP)
                && !unit.canPlaceItemThroughFace(0, ore, Direction.DOWN)
                && unit.canTakeItemThroughFace(1, iron, Direction.DOWN), "Only matching plain inputs");
        unit.setItem(1, iron.copyWithCount(63));
        h.setBlock(AT.west(), Blocks.REDSTONE_BLOCK);
        unit.convert();
        h.assertTrue(unit.getItem(0).getCount() == 5, "Pause before commit");
        h.setBlock(AT.west(), Blocks.AIR);
        unit.convert();
        h.assertTrue(unit.getItem(1).is(Items.IRON_ORE) && unit.getItem(1).getCount() == 64
                && unit.getItem(0).getCount() == 4, "Only one fits");
        var saved = unit.saveWithoutMetadata(world.registryAccess());
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), saved));
        unit.convert();
        h.assertTrue(unit.getItem(0).getCount() == 4 && unit.removeItem(1, 64).getCount() == 64, "Full after reload");
        unit.convert();
        h.assertTrue(unit.getItem(0).isEmpty() && unit.getItem(1).is(Items.IRON_ORE)
                && unit.getItem(1).getCount() == 4, "Restored filter and exact remainder");
        h.assertTrue(screen.clickMenuButton(player, OredictionificatorMenu.DELETE)
                && !screen.clickMenuButton(player, 999) && !unit.canPlaceItemThroughFace(0, iron, Direction.UP),
                "Remove and immediately reject automation");
        h.succeed();
    }
}
