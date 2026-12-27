package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismRobitGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void deploy(ServerPlayer player, BlockPos pos, ItemStack shell) {
        player.setItemInHand(HAND, shell);
        shell.useOn(new UseOnContext(player, HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    static RobitEntity install(ServerPlayer player, BlockPos pos, int je) {
        var level = player.level();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Juganism.chargepad.defaultBlockState());
        var shell = new ItemStack(Juganism.robit);
        shell.set(DataComponents.CUSTOM_NAME, Component.literal("Sprocket"));
        Chargeable.setEnergy(shell, je);
        deploy(player, pos, shell);
        var bots = level.getEntitiesOfClass(RobitEntity.class, new AABB(pos));
        if (bots.size() != 1) throw new AssertionError("Expected Robit on " + level.getBlockState(pos) + " shell " + shell);
        return bots.getFirst();
    }

    private static ItemStack recipe(GameTestHelper h, ItemStack box) {
        var tablet = item("energy_tablet");
        Chargeable.charge(tablet, 76_543);
        var metal = item("refined_obsidian_ingot");
        return craft(h, ItemStack.EMPTY, item("steel_ingot"), ItemStack.EMPTY,
                tablet, item("atomic_alloy"), tablet.copy(), metal, box, metal.copy());
    }

    @GameTest(structure = ROOM)
    public void shellRecipeProtectsCargo(GameTestHelper h) {
        for (var id : List.of("personal_chest", "personal_barrel")) {
            var container = item(id);
            var shell = recipe(h, container);
            h.assertTrue(shell.is(Juganism.robit) && Chargeable.energy(shell) == 153086, "Both tablets and " + id);
            container.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
            h.assertTrue(recipe(h, container).isEmpty(), "Do not destroy contents");
            container.remove(DataComponents.CONTAINER);
            container.set(Juganism.personalOwner, java.util.UUID.randomUUID());
            h.assertTrue(recipe(h, container).isEmpty(), "Do not consume claimed storage");
        }
        h.succeed();
    }

    private static ServerPlayer nearby(GameTestHelper h, BlockPos pad) {
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(pad.south(2)));
        return player;
    }

    @GameTest(structure = ROOM)
    public void dockPermissionAndPacking(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        var owner = nearby(h, pos);
        var stranger = nearby(h, pos);
        var bot = install(owner, pos, 43000);
        h.assertTrue(owner.getItemInHand(HAND).isEmpty() && bot.docked(), "One shell spent");
        var other = new ItemStack(Juganism.robit);
        deploy(owner, pos, other);
        h.assertTrue(!other.isEmpty(), "Second shell survives an occupied pad");
        owner.setItemInHand(HAND, ItemStack.EMPTY);
        var pad = (ChargepadBlock.Pad)h.getLevel().getBlockEntity(pos);
        pad.energy().setAmount(58000);
        bot.customServerAiStep(h.getLevel());
        h.assertTrue(bot.energy() == 100000 && pad.energy().getAmount() == 1000, "No lost charge");
        bot.mobInteract(stranger, HAND);
        h.assertTrue(!(stranger.containerMenu instanceof RobitMenu), "Only owner can use it");
        bot.mobInteract(owner, HAND);
        var menu = (RobitMenu)owner.containerMenu;
        h.assertTrue(!menu.clickMenuButton(stranger, RobitMenu.COLLECT) && !menu.clickMenuButton(owner, 98), "Reject spoofed commands");
        h.assertTrue(menu.docked() && menu.energy() == 100000, "Full JE and linked pad in controls");
        owner.closeContainer();
        owner.setShiftKeyDown(true);
        bot.storage.setItem(0, new ItemStack(Items.EMERALD));
        bot.mobInteract(owner, HAND);
        h.assertTrue(bot.isAlive(), "Cannot pack occupied storage");
        bot.storage.clearContent();
        bot.mobInteract(owner, HAND);
        var packed = owner.getItemInHand(HAND);
        h.assertTrue(bot.isRemoved() && packed.is(Juganism.robit) && Chargeable.energy(packed) == 100000
                && "Sprocket".equals(packed.getHoverName().getString()), "Name and JE survive");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paintOwnershipUnlockAndPersistence(GameTestHelper h) {
        var level = h.getLevel();
        var pad = h.absolutePos(new BlockPos(5, 2, 5));
        var owner = nearby(h, pad);
        var visitor = nearby(h, pad);
        var bot = install(owner, pad, 42650);
        bot.mobInteract(owner, HAND);
        var cargo = (RobitMenu)owner.containerMenu;
        int finish = RobitMenu.SELECT + RobitSkin.ALLAY.ordinal();
        h.assertTrue(!cargo.clickMenuButton(owner, RobitMenu.SELECT) && cargo.clickMenuButton(owner, RobitMenu.PAINT),
                "Open paint through the paired robot");
        var menu = (RobitMenu)owner.containerMenu;
        h.assertTrue(menu.painting() && menu.slots.isEmpty() && menu.skin() == RobitSkin.ROBIT, "Separate view");
        h.assertTrue(!menu.clickMenuButton(visitor, RobitMenu.SELECT + 1)
                && !menu.clickMenuButton(owner, finish) && !menu.clickMenuButton(owner, Integer.MAX_VALUE)
                && !menu.clickMenuButton(owner, RobitMenu.REPAIR), "Owner, bounds, unlock and view checks");
        h.assertTrue(bot.skin() == RobitSkin.ROBIT && !menu.unlocked(RobitSkin.ALLAY), "Default remains equipped");
        var goal = level.getServer().getAdvancements().get(RobitSkin.DELIVERY);
        for (String key : goal.value().criteria().keySet()) owner.getAdvancements().award(goal, key);
        menu.clickMenuButton(owner, RobitMenu.BACK);
        ((RobitMenu)owner.containerMenu).clickMenuButton(owner, RobitMenu.PAINT);
        menu = (RobitMenu)owner.containerMenu;
        h.assertTrue(menu.unlocked(RobitSkin.ALLAY), "Vanilla Allay delivery unlocks the costume");
        for (var skin : RobitSkin.STYLES) {
            h.assertTrue(menu.clickMenuButton(owner, RobitMenu.SELECT + skin.ordinal())
                    && menu.skin() == skin && bot.skin() == skin && RobitSkin.read(skin.preview(0)) == skin,
                    "Select and preview " + skin);
        }
        var report = net.minecraft.util.ProblemReporter.DISCARDING;
        var save = net.minecraft.world.level.storage.TagValueOutput.createWithContext(report, level.registryAccess());
        bot.saveWithoutId(save);
        var data = save.buildResult();
        var copy = RobitEntity.TYPE.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(report, level.registryAccess(), data));
        h.assertTrue(copy.skin() == RobitSkin.ALLAY && copy.energy() == 42650, "Appearance survives a save");
        data.remove("finish");
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(report, level.registryAccess(), data));
        h.assertTrue(copy.skin() == RobitSkin.ROBIT, "Read older robots with their original finish");
        owner.closeContainer();
        owner.setShiftKeyDown(true);
        bot.mobInteract(owner, HAND);
        var shell = owner.getItemInHand(HAND);
        h.assertTrue(bot.isRemoved() && RobitSkin.read(shell) == RobitSkin.ALLAY, "Packed item model");
        owner.setShiftKeyDown(false);
        var otherPad = pad.east(2);
        level.setBlockAndUpdate(otherPad.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(otherPad, Juganism.chargepad.defaultBlockState());
        deploy(owner, otherPad, shell);
        var restored = level.getEntitiesOfClass(RobitEntity.class, new AABB(otherPad)).getFirst();
        h.assertTrue(restored.skin() == RobitSkin.ALLAY && restored.energy() == 42650
                && restored.getName().getString().equals("Sprocket"), "Deploy the same name, paint and power");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void portableSmelter(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        var player = nearby(h, pos);
        var world = h.getLevel();
        var bot = install(player, pos, 20_000);
        var furnace = bot.smelter;
        bot.storage.setItem(0, new ItemStack(Items.RAW_IRON, 3));
        bot.customServerAiStep(world);
        h.assertTrue(bot.energy() == 20_000 && furnace.isEmpty(), "Cargo stays untouched");
        bot.storage.clearContent();
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 2));
        player.setShiftKeyDown(true);
        bot.mobInteract(player, HAND);
        h.assertTrue(bot.isAlive(), "Furnace prevents packing");
        player.setShiftKeyDown(false);
        for (int i = 0; i < 20; i++) bot.customServerAiStep(world);
        h.assertTrue(bot.energy() == 15_000 && furnace.progress() == 100, "Half payment");
        var reporter = net.minecraft.util.ProblemReporter.DISCARDING;
        var saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter, world.registryAccess());
        furnace.save(saved);
        furnace.clearContent();
        furnace.load(net.minecraft.world.level.storage.TagValueInput.create(reporter, world.registryAccess(), saved.buildResult()));
        furnace.setItem(1, new ItemStack(Items.IRON_INGOT, 64));
        bot.customServerAiStep(world);
        h.assertTrue(bot.energy() == 15_000 && furnace.progress() == 100, "No payment on blocked output");
        furnace.setItem(1, ItemStack.EMPTY);
        h.assertTrue(furnace.step(world, 249) == 0 && furnace.progress() == 100, "Insufficient power");
        for (int i = 0; i < 20; i++) bot.customServerAiStep(world);
        h.assertTrue(bot.energy() == 10_000 && furnace.getItem(0).getCount() == 1
                && furnace.getItem(1).is(Items.IRON_INGOT), "One smelt through a reload");
        bot.mobInteract(player, HAND);
        var menu = (RobitMenu)player.containerMenu;
        h.assertTrue(!menu.getSlot(RobitMenu.OUTPUT).mayPlace(new ItemStack(Items.IRON_INGOT))
                && menu.quickMoveStack(player, RobitMenu.OUTPUT).is(Items.IRON_INGOT)
                && menu.quickMoveStack(player, RobitMenu.OUTPUT).isEmpty(), "Output is take-only and single-use");
        bot.customServerAiStep(world);
        bot.customServerAiStep(world);
        furnace.setItem(0, new ItemStack(Items.COBBLESTONE));
        bot.customServerAiStep(world);
        h.assertTrue(furnace.progress() == 5, "Changing recipe resets progress");
        player.closeContainer();
        h.succeed();
    }

    private static ItemEntity drop(ServerLevel level, RobitEntity bot, ItemStack stack) {
        var drop = new ItemEntity(level, bot.getX(), bot.getY(), bot.getZ(), stack);
        drop.setNoPickUpDelay();
        level.addFreshEntity(drop);
        return drop;
    }

    @GameTest(structure = ROOM)
    public void pickupRightsAndLimits(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        var world = h.getLevel();
        var player = nearby(h, pos);
        var stranger = nearby(h, pos);
        var bot = install(player, pos, 100);
        var drop = drop(world, bot, new ItemStack(Items.DIAMOND, 8));
        h.assertTrue(!bot.collect(player, drop), "Collection is opt-in");
        bot.action(player, RobitMenu.COLLECT);
        drop.setTarget(stranger.getUUID());
        h.assertTrue(!bot.collect(player, drop), "Reserved stack");
        drop.setTarget(player.getUUID());
        drop.setPickUpDelay(10);
        h.assertTrue(!bot.collect(player, drop), "Vanilla delay");
        drop.setNoPickUpDelay();
        for (int i = 1; i < RobitEntity.SIZE; i++) bot.storage.setItem(i, new ItemStack(Items.STONE, 64));
        bot.storage.setItem(0, new ItemStack(Items.DIAMOND, 61));
        h.assertTrue(bot.collect(player, drop) && drop.getItem().getCount() == 5
                && bot.storage.getItem(0).getCount() == 64, "Exact remainder");
        h.assertTrue(!bot.collect(player, drop) && bot.energy() == 90, "No bill on full");
        bot.storage.clearContent();
        h.assertTrue(!bot.collect(player, drop(world, bot, new ItemStack(Items.SHULKER_BOX))), "No nesting");
        h.assertTrue(bot.collect(player, drop) && drop.isRemoved() && bot.energy() == 80, "Remaining five picked up");
        bot.snapTo(Vec3.atBottomCenterOf(pos.north(2)));
        bot.action(player, RobitMenu.FOLLOW);
        world.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        h.assertTrue(!bot.goHome(player) && !bot.docked(), "Missing dock");
        world.setBlockAndUpdate(pos, Juganism.chargepad.defaultBlockState());
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            bot.snapTo(Vec3.atBottomCenterOf(pos.north(2)));
            world.setBlockAndUpdate(pos, Juganism.chargepad.defaultBlockState().setValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing));
            h.assertTrue(bot.goHome(player) && bot.docked() && !bot.following(), "Return and park facing " + facing);
        }
        h.succeed();
    }
}
