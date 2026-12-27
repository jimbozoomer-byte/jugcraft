package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.gear.Exosuit;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import net.minecraft.world.entity.ai.attributes.Attributes;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

public final class JuganismMekaGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static ModificationStation.Bench placed(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        h.getLevel().setBlockAndUpdate(pos, Juganism.modificationStation.defaultBlockState());
        return (ModificationStation.Bench)h.getLevel().getBlockEntity(pos);
    }

    @GameTest(structure = ROOM)
    public void fitSaveAndRecover(GameTestHelper h) {
        var world = h.getLevel();
        var bench = placed(h);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(bench.getBlockPos().above()));
        var menu = (ModificationMenu)bench.createMenu(1, player.getInventory());
        int add = ModificationMenu.action(ENERGY, true);
        int remove = ModificationMenu.action(ENERGY, false);
        int other = ModificationMenu.action(FORTUNE, true);
        player.getInventory().setItem(0, new ItemStack(MekaEquipment.helmet));
        player.getInventory().setItem(1, new ItemStack(ENERGY.item(), 2));
        menu.quickMoveStack(player, 29);
        menu.quickMoveStack(player, 30);
        h.assertTrue(menu.equipment().is(MekaEquipment.helmet) && menu.unit().getCount() == 2, "Shift into correct socket");
        bench.energy().setAmount(3999);
        h.assertTrue(!menu.clickMenuButton(player, add) && !menu.busy(), "Require full job budget");
        bench.energy().setAmount(40_000);
        h.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 400)
                && !menu.clickMenuButton(player, other), "Reject bogus and mismatched clicks");
        h.assertTrue(menu.clickMenuButton(player, add) && !menu.clickMenuButton(player, add)
                && menu.quickMoveStack(player, 0).isEmpty(), "Lock both sockets during fitting");
        for (int i = 0; i < 4; i++) bench.advance(world);
        var reg = world.registryAccess();
        var saved = bench.saveWithoutMetadata(reg);
        bench.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        h.assertTrue(menu.elapsed() == 4 && menu.energy() == 38_400 && menu.busy(), "Restore paid work");
        for (int i = 0; i < 6; i++) bench.advance(world);
        h.assertTrue(menu.energy() == 36_000 && menu.unit().getCount() == 1 && ENERGY.count(menu.equipment()) == 1
                && Chargeable.capacity(menu.equipment()) == 32_000_000L, "One unit for ten ticks");
        bench.setItem(1, new ItemStack(SOLAR.item()));
        h.assertTrue(!menu.clickMenuButton(player, remove), "Return slot blocked");
        bench.setItem(1, ItemStack.EMPTY);
        Chargeable.charge(menu.equipment(), 16_000_001L);
        h.assertTrue(!menu.clickMenuButton(player, remove), "Do not destroy the extra charge");
        Chargeable.drain(menu.equipment(), 1);
        h.assertTrue(menu.clickMenuButton(player, remove), "Allow recovery at exact boundary");
        for (int i = 0; i < 12; i++) bench.advance(world);
        h.assertTrue(menu.energy() == 32_000 && menu.unit().is(ENERGY.item()) && menu.unit().getCount() == 1
                && ENERGY.count(menu.equipment()) == 0 && Chargeable.energy(menu.equipment()) == 16_000_000L,
                "Exactly one unit returned");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void incompatibleAndInterrupted(GameTestHelper h) {
        var bench = placed(h);
        bench.energy().setAmount(20_000);
        bench.setItem(0, new ItemStack(MekaEquipment.tool));
        bench.setItem(1, new ItemStack(OXYGEN.item()));
        h.assertTrue(!bench.start(ModificationMenu.action(OXYGEN, true)), "No breathing unit on tool");
        bench.setItem(1, new ItemStack(SILK.item()));
        h.assertTrue(bench.start(ModificationMenu.action(SILK, true)), "Valid order");
        bench.advance(h.getLevel());
        bench.setItem(1, new ItemStack(FORTUNE.item()));
        bench.advance(h.getLevel());
        h.assertTrue(!bench.running() && bench.energy().getAmount() == 19_600 && !bench.getItem(0).isEnchanted()
                && bench.getItem(1).is(FORTUNE.item()), "Recheck the actual returned stack");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void capacitorLimits(GameTestHelper h) {
        var piece = new ItemStack(MekaEquipment.chest);
        for (int i = 0; i < 8; i++) h.assertTrue(ENERGY.change(h.getLevel(), piece, true), "Fits unit " + i);
        h.assertTrue(!ENERGY.change(h.getLevel(), piece, true) && Chargeable.charge(piece, Long.MAX_VALUE) == 4_096_000_000L
                && Chargeable.energy(piece) == 4_096_000_000L, "Capacity exceeds signed int without truncation");
        h.assertTrue(!ENERGY.change(h.getLevel(), piece, false) && !VISION.change(h.getLevel(), piece, true),
                "No overflow or helmet fit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void miningAndDrops(GameTestHelper h) {
        var world = h.getLevel();
        var tool = new ItemStack(MekaEquipment.tool);
        var rock = Blocks.DIAMOND_ORE.defaultBlockState();
        var reg = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fortune = reg.getOrThrow(Enchantments.FORTUNE);
        h.assertTrue(!tool.getItem().isCorrectToolForDrops(tool, rock), "No free drops on empty");
        Chargeable.charge(tool, 50_000);
        h.assertTrue(EXCAVATE.change(world, tool, true) && tool.getItem().getDestroySpeed(tool, rock) == 8
                && tool.getItem().isCorrectToolForDrops(tool, rock), "Paid upgraded speed");
        h.assertTrue(SILK.change(world, tool, true) && !FORTUNE.change(world, tool, true), "Exclusive bonuses");
        tool.getItem().mineBlock(tool, world, rock, BlockPos.ZERO, TestPlayers.survivor(h));
        h.assertTrue(Chargeable.energy(tool) == 49_200 && SILK.change(world, tool, false)
                && !tool.isEnchanted(), "Eight speed at 100 JE and silk removed");
        for (int i = 0; i < 3; i++) h.assertTrue(FORTUNE.change(world, tool, true), "Fortune " + i);
        h.assertTrue(tool.getEnchantments().getLevel(fortune) == 3 && !SILK.change(world, tool, true)
                && FORTUNE.change(world, tool, false) && tool.getEnchantments().getLevel(fortune) == 2,
                "Drop calculation uses vanilla enchantments");
        net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(tool, list -> list.set(fortune, 0));
        h.assertTrue(FORTUNE.change(world, tool, false) && FORTUNE.change(world, tool, false)
                && !tool.isEnchanted(), "Recover units after a grindstone");
        net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(tool, list -> list.set(fortune, 3));
        h.assertTrue(!FORTUNE.change(world, tool, true) && !SILK.change(world, tool, true)
                && tool.getEnchantments().getLevel(fortune) == 3, "Do not overwrite an outside enchantment");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void shieldAndDistribution(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        for (var part : new MekaEquipment.Gear[]{MekaEquipment.helmet, MekaEquipment.chest,
                MekaEquipment.pants, MekaEquipment.boots}) {
            var stack = new ItemStack(part);
            Chargeable.charge(stack, 1_000_000);
            player.setItemSlot(part.slot, stack);
        }
        var feet = player.getItemBySlot(EquipmentSlot.FEET);
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        h.assertTrue(Exosuit.cushion(player, player.damageSources().fall(), 6) == 0
                && Chargeable.energy(feet) == 999_700 && Chargeable.energy(chest) == 1_000_000, "Boot-only landing");
        h.assertTrue(Exosuit.cushion(player, player.damageSources().mobAttack(player), 10) == 0
                && Chargeable.energy(feet) == 849_700 && Chargeable.energy(chest) == 600_000,
                "Shield divided among occupied slots");
        h.assertTrue(Exosuit.cushion(player, player.damageSources().genericKill(), 10) == 10, "Bypass still bypasses");
        var tool = new ItemStack(MekaEquipment.tool);
        player.getInventory().setItem(0, tool);
        player.tickCount = 10;
        h.assertTrue(DISTRIBUTE.change(h.getLevel(), chest, true), "Chest distributor");
        MekaEquipment.tick(player);
        h.assertTrue(Chargeable.energy(chest) == 550_000 && Chargeable.energy(tool) == 50_000, "Transfer without minting");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void suitGenerators(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var helmet = new ItemStack(MekaEquipment.helmet);
        var pants = new ItemStack(MekaEquipment.pants);
        var world = h.getLevel();
        h.assertTrue(!SOLAR.change(world, pants, true) && !GEOTHERMAL.change(world, helmet, true), "Dedicated sockets");
        for (int i = 0; i < 8; i++)
            h.assertTrue(SOLAR.change(world, helmet, true) && GEOTHERMAL.change(world, pants, true), "Eight generators");
        h.assertTrue(!GEOTHERMAL.change(world, pants, true) && !SOLAR.change(world, helmet, true), "No ninth unit");
        player.setItemSlot(EquipmentSlot.LEGS, pants);
        h.assertTrue(Exosuit.cushion(player, player.damageSources().onFire(), 10) == 2
                && Exosuit.cushion(player, player.damageSources().mobAttack(player), 10) == 10, "Only reduces heat");
        MekaEquipment.tick(player);
        h.assertTrue(Chargeable.energy(pants) == 0, "Cold pants");
        player.igniteForSeconds(3);
        MekaEquipment.tick(player);
        h.assertTrue(Chargeable.energy(pants) == 16_000, "Burning recharges eight generators");
        Chargeable.charge(pants, Long.MAX_VALUE);
        MekaEquipment.tick(player);
        h.assertTrue(Chargeable.energy(pants) == Chargeable.capacity(pants), "No overflow");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void movementBillsOnlyRealTravelAndTakeoff(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var pants = new ItemStack(MekaEquipment.pants);
        var boots = new ItemStack(MekaEquipment.boots);
        var world = h.getLevel();
        h.assertTrue(HYDRAULIC.change(world, boots, true) && SPRINT.change(world, pants, true)
                && !SPRINT.change(world, boots, true) && !HYDRAULIC.change(world, pants, true), "Dedicated sockets");
        player.setItemSlot(EquipmentSlot.LEGS, pants);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        Chargeable.charge(boots, 1_000);
        Chargeable.charge(pants, 50);
        player.setSprinting(true);
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(true,false,false,false,false,false,true));
        var jump = net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH;
        var speed = net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED;
        double normal = player.getAttributeValue(jump);
        double sprinting = player.getAttributeValue(speed);
        Exosuit.tick(player);
        Exosuit.tick(player);
        h.assertTrue(Chargeable.energy(pants) == 50 && Chargeable.energy(boots) == 1_000, "No idle drain");
        h.assertTrue(player.getAttributeValue(jump) > normal && player.getAttributeValue(speed) > sprinting, "Boosted");
        player.setPos(player.getX() + .2, player.getY(), player.getZ());
        Exosuit.tick(player);
        h.assertTrue(Chargeable.energy(pants) == 0 && player.getAttributeValue(speed) == sprinting, "One paid step");
        player.awardStat(net.minecraft.stats.Stats.JUMP);
        Exosuit.tick(player);
        h.assertTrue(Chargeable.energy(boots) == 0 && player.getAttributeValue(jump) == normal, "One paid jump");
        Chargeable.charge(boots, 1_000);
        player.setShiftKeyDown(true);
        Exosuit.tick(player);
        h.assertTrue(player.getAttributeValue(jump) == normal, "Sneak pauses hydraulics");
        player.setShiftKeyDown(false);
        Exosuit.tick(player);
        h.assertTrue(Chargeable.energy(boots) == 1_000 && player.getAttributeValue(jump) > normal, "No double billing");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void equipmentRecipes(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var p = item("hdpe_sheet");
        var c = item("ultimate_circuit");
        var a = item("polonium_pellet");
        var cell = item("basic_induction_cell");
        var bench = craft(h, p, new ItemStack(Items.CHEST), p, c, item("steel_casing"), c, p, a, p);
        h.assertTrue(bench.is(Juganism.modificationStation.asItem()), "Station recipe");
        var donor = item("atomic_disassembler");
        Chargeable.charge(donor, 621_714);
        var wrench = item("configurator");
        var tool = craft(h, c, wrench, c, p, donor, p, a, cell, a);
        h.assertTrue(tool.is(MekaEquipment.tool) && Chargeable.energy(tool) == 621_714, "Retain the tool charge");
        var helm = new ItemStack(Items.NETHERITE_HELMET);
        h.assertTrue(craft(h, p, c, p, p, helm, p, a, cell, a).is(MekaEquipment.helmet), "Helmet recipe");
        helm.setDamageValue(1);
        h.assertTrue(craft(h, p, c, p, p, helm, p, a, cell, a).isEmpty(), "Protect altered armor");
        Chargeable.charge(cell, 1);
        h.assertTrue(craft(h, c, wrench, c, p, donor, p, a, cell, a).isEmpty(), "Never consume a charged cell");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fullToolAndHighModuleRecovery(GameTestHelper h) {
        var world = h.getLevel();
        var bench = placed(h);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(bench.getBlockPos().above()));
        var tool = new ItemStack(MekaEquipment.tool);
        for (var type : new MekaEquipment.Upgrade[]{ENERGY, EXCAVATE, ATTACK, FARMING, BLASTING, SHEARING, TELEPORT})
            for (int i = 0; i < type.limit; i++) h.assertTrue(type.change(world, tool, true), "Fit " + type);
        bench.setItem(0, tool);
        bench.setItem(1, new ItemStack(VEIN.item()));
        bench.energy().setAmount(40_000);
        var menu = (ModificationMenu)bench.createMenu(1, player.getInventory());
        h.assertTrue(menu.clickMenuButton(player, ModificationMenu.action(VEIN, true)), "Fit upper component");
        for (int i = 0; i < 10; i++) bench.advance(world);
        h.assertTrue(ENERGY.count(tool) == 8 && VEIN.count(menu.equipment()) == 1 && TELEPORT.count(menu.equipment()) == 1,
                "No aliasing across bit 64");
        h.assertTrue(menu.clickMenuButton(player, ModificationMenu.action(TELEPORT, false)), "Recover last unit");
        for (int i = 0; i < 5; i++) bench.advance(world);
        var reg = world.registryAccess();
        var saved = bench.saveWithoutMetadata(reg);
        bench.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        for (int i = 0; i < 5; i++) bench.advance(world);
        tool = menu.equipment();
        h.assertTrue(ENERGY.count(tool) == 8 && EXCAVATE.count(tool) == 5 && ATTACK.count(tool) == 5
                && FARMING.count(tool) == 4 && SHEARING.count(tool) == 1 && BLASTING.count(tool) == 4
                && VEIN.count(tool) == 1 && TELEPORT.count(tool) == 0 && menu.unit().is(TELEPORT.item())
                && menu.energy() == 32000, "Restore the right removal and preserve the lower 64 bits");
        h.assertTrue(HYDRAULIC.target().equals("MekaSuit Boots"), "Correct fit on unit tooltips");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void poweredTerrainAndOre(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var tool = new ItemStack(MekaEquipment.tool);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        var center = h.absolutePos(new BlockPos(5, 3, 5));
        player.snapTo(center.getX()+.5, center.getY()-1, center.getZ()-2.5, 0, 0);
        VEIN.change(world, tool, true);
        BLASTING.change(world, tool, true);
        Chargeable.charge(tool, 120);
        for (int x = -2; x <= 2; x++) world.setBlockAndUpdate(center.east(x), Blocks.DIAMOND_ORE.defaultBlockState());
        world.setBlockAndUpdate(center.above(), Blocks.COAL_ORE.defaultBlockState());
        h.assertTrue(player.gameMode.destroyBlock(center), "Mine origin");
        int left = 0;
        for (int x = -2; x <= 2; x++) if (world.getBlockState(center.east(x)).is(Blocks.DIAMOND_ORE)) left++;
        h.assertTrue(left == 2 && Chargeable.energy(tool) == 0 && world.getBlockState(center.above()).is(Blocks.COAL_ORE),
                "Stop at three paid blocks and leave the other vein. Left " + left + " JE " + Chargeable.energy(tool));
        Chargeable.charge(tool, 4_000);
        for (int x = -2; x <= 2; x++) for (int y = -1; y <= 1; y++)
            world.setBlockAndUpdate(center.offset(x,y,0), Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(center.above(), Blocks.CHEST.defaultBlockState());
        world.setBlockAndUpdate(center.below(), Blocks.DIAMOND_ORE.defaultBlockState());
        h.assertTrue(player.gameMode.destroyBlock(center) && world.isEmptyBlock(center.east())
                && world.isEmptyBlock(center.west().above()) && world.getBlockState(center.east(2)).is(Blocks.STONE)
                && world.getBlockState(center.above()).is(Blocks.CHEST) && world.getBlockState(center.below()).is(Blocks.DIAMOND_ORE)
                && Chargeable.energy(tool) == 3720, "Only seven matching stone blocks in the plane");
        player.setShiftKeyDown(true);
        h.assertTrue(player.gameMode.destroyBlock(center.east(2)) && world.getBlockState(center.east(2).above()).is(Blocks.STONE)
                && Chargeable.energy(tool) == 3680, "Sneak for precise work");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paidFieldWorkAndShearing(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var tool = new ItemStack(MekaEquipment.tool);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        var center = h.absolutePos(new BlockPos(5, 3, 5));
        player.snapTo(center.getX()+.5, center.getY()+1, center.getZ()-1.5, 0, 0);
        FARMING.change(world, tool, true);
        SHEARING.change(world, tool, true);
        Chargeable.charge(tool, 100);
        var use = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(center), Direction.UP, center, false));
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            world.setBlockAndUpdate(center.offset(x,0,z), Blocks.DIRT.defaultBlockState());
        world.setBlockAndUpdate(center.east().above(), Blocks.STONE.defaultBlockState());
        tool.useOn(use);
        h.assertTrue(world.getBlockState(center).is(Blocks.FARMLAND) && world.getBlockState(center.east()).is(Blocks.DIRT)
                && Chargeable.energy(tool) == 20, "Till eight clear blocks");
        world.setBlockAndUpdate(center, Blocks.OAK_LOG.defaultBlockState());
        tool.useOn(use);
        h.assertTrue(world.getBlockState(center).is(Blocks.STRIPPED_OAK_LOG) && Chargeable.energy(tool) == 10, "Strip a log");
        var sheep = h.spawn(EntityTypes.SHEEP, new BlockPos(5, 4, 5));
        tool.getItem().interactLivingEntity(tool, player, sheep, InteractionHand.MAIN_HAND);
        h.assertTrue(!sheep.readyForShearing() && Chargeable.energy(tool) == 0, "Shear once");
        Chargeable.charge(tool, 10);
        tool.getItem().interactLivingEntity(tool, player, sheep, InteractionHand.MAIN_HAND);
        h.assertTrue(Chargeable.energy(tool) == 10, "No wool available");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void chargedHitsAndShortTeleport(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var tool = new ItemStack(MekaEquipment.tool);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        ATTACK.change(world, tool, true);
        TELEPORT.change(world, tool, true);
        Chargeable.charge(tool, 1999);
        var source = player.damageSources().playerAttack(player);
        h.assertTrue(tool.getItem().getAttackDamageBonus(player, 5, source) == 0, "No unpaid bonus");
        Chargeable.charge(tool, 1);
        h.assertTrue(tool.getItem().getAttackDamageBonus(player, 5, source) == 4, "Paid damage bonus");
        tool.getItem().postHurtEnemy(tool, player, player);
        h.assertTrue(Chargeable.energy(tool) == 0, "One payment per hit");
        var start = h.absolutePos(new BlockPos(5, 3, 1));
        var floor = start.south(7).below();
        world.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(floor.above(2), Blocks.STONE.defaultBlockState());
        player.setShiftKeyDown(true);
        player.snapTo(start.getX()+.5, start.getY(), start.getZ()+.5, 0, 0);
        player.setXRot((float)Math.toDegrees(Math.atan2(player.getEyeY() - start.getY(), 7)));
        Chargeable.charge(tool, 4900);
        tool.getItem().use(world, player, InteractionHand.MAIN_HAND);
        h.assertTrue(Chargeable.energy(tool) == 4900 && player.blockPosition().equals(start), "Blocked landing");
        world.setBlockAndUpdate(floor.above(2), Blocks.AIR.defaultBlockState());
        h.assertTrue(player.pick(9, 1, false) instanceof BlockHitResult hit && hit.getBlockPos().equals(floor),
                "Aim at the test ledge");
        Chargeable.drain(tool, 1);
        tool.getItem().use(world, player, InteractionHand.MAIN_HAND);
        h.assertTrue(Chargeable.energy(tool) == 4899 && player.blockPosition().equals(start), "One JE short");
        Chargeable.charge(tool, 1);
        tool.getItem().use(world, player, InteractionHand.MAIN_HAND);
        h.assertTrue(player.blockPosition().equals(floor.above()) && Chargeable.energy(tool) == 0,
                "Seven blocks for 4900 JE, got " + player.blockPosition() + ", JE " + Chargeable.energy(tool));
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void tractionAndMidairMining(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pants = new ItemStack(MekaEquipment.pants);
        var boots = new ItemStack(MekaEquipment.boots);
        var stone = Blocks.STONE.defaultBlockState();
        player.setOnGround(true);
        float normal = player.getDestroySpeed(stone);
        player.setOnGround(false);
        h.assertTrue(Math.abs(player.getDestroySpeed(stone) * 5 - normal) < .0001, "Vanilla airborne penalty");
        for (var unit : new MekaEquipment.Upgrade[]{GYRO, HYDRO, SERVO, SOUL}) {
            var slot = unit == SOUL ? boots : pants;
            for (int i = 0; i < unit.limit; i++) h.assertTrue(unit.change(world, slot, true), "Fit " + unit);
            h.assertFalse(unit.change(world, slot, true), "Limit " + unit);
        }
        var soul = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SOUL_SPEED);
        h.assertTrue(boots.getEnchantments().getLevel(soul) == 3, "Soul Speed III");
        double sneak = player.getAttributeValue(Attributes.SNEAKING_SPEED);
        double water = player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
        double ground = player.getAttributeValue(Attributes.MOVEMENT_EFFICIENCY);
        player.setItemSlot(EquipmentSlot.LEGS, pants);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        h.assertTrue(Math.abs(player.getDestroySpeed(stone) - normal) < .0001, "Cancel one airborne penalty");
        player.setOnGround(true);
        h.assertTrue(player.getDestroySpeed(stone) == normal, "No ground bonus");
        Exosuit.tick(player);
        h.assertTrue(player.getAttributeValue(Attributes.SNEAKING_SPEED) > sneak
                && player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) == 1
                && player.getAttributeValue(Attributes.MOVEMENT_EFFICIENCY) == 1, "Passive movement units");
        h.assertTrue(SOUL.change(world, boots, false) && boots.getEnchantments().getLevel(soul) == 2, "Recover one level");
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        Exosuit.tick(player);
        h.assertTrue(player.getAttributeValue(Attributes.SNEAKING_SPEED) == sneak
                && player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) == water
                && player.getAttributeValue(Attributes.MOVEMENT_EFFICIENCY) == ground, "Remove all transient bonuses");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void icePathHonorsClaims(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var boots = new ItemStack(MekaEquipment.boots);
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        player.snapTo(pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 0, 0);
        player.setOnGround(true);
        world.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(pos.east(), Blocks.WATER.defaultBlockState());
        world.setBlockAndUpdate(pos.west(), Blocks.WATER.defaultBlockState().setValue(
                net.minecraft.world.level.block.LiquidBlock.LEVEL, 2));
        world.setBlockAndUpdate(pos.south(3), Blocks.WATER.defaultBlockState());
        h.assertTrue(FROST.change(world, boots, true), "First ice unit");
        var owner = TestPlayers.mock(h);
        var land = LandRegistry.get(world.getServer());
        var key = LandRegistry.keyOf(pos.east());
        var book = Ledger.get(world.getServer()).book();
        try {
            land.assign(book, key, book.account(owner.getUUID(), "WaterOwner"), 0);
            MekaEquipment.freezeStep(player, boots);
            h.assertTrue(world.getBlockState(pos.east()).is(Blocks.WATER), "Foreign water stays liquid");
        } finally {
            land.abandon(owner, book, key, true, 0);
        }
        MekaEquipment.freezeStep(player, boots);
        h.assertTrue(world.getBlockState(pos.east()).is(Blocks.FROSTED_ICE)
                && world.getBlockState(pos.west()).is(Blocks.WATER)
                && world.getBlockState(pos.south(3)).is(Blocks.WATER), "Freeze nearby sources only");
        h.assertTrue(FROST.change(world, boots, true), "Second ice unit");
        MekaEquipment.freezeStep(player, boots);
        h.assertTrue(world.getBlockState(pos.south(3)).is(Blocks.FROSTED_ICE), "Extended radius");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 130)
    public void mealsRespectChargeHungerAndPaste(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("tin")) { h.succeed(); return; }
        long mb = io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB;
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = new BlockPos(4, 2, 4);
        h.setBlock(pos, Juganism.liquifier);
        var unit = h.getBlockEntity(pos, LiquifierEntity.class);
        var menu = (LiquifierMenu)unit.createMenu(1, player.getInventory(), player);
        var helmet = new ItemStack(MekaEquipment.helmet);
        h.assertFalse(menu.getSlot(4).mayPlace(helmet), "An ordinary helmet has no paste inlet");
        h.assertTrue(NUTRITION.change(world, helmet, true) && menu.getSlot(4).mayPlace(helmet), "Ready to fill");
        unit.setItem(4, helmet);
        unit.setItem(2, new ItemStack(Items.BREAD));
        unit.energy().setAmount(20_000);
        h.runAfterDelay(112, () -> {
            var filled = unit.removeItemNoUpdate(4);
            h.assertTrue(Canteen.contents(filled) == 250 * mb && unit.output().getAmount() == 0, "One loaf of bread");
            player.setItemSlot(EquipmentSlot.HEAD, filled);
            var food = player.getFoodData();
            food.setFoodLevel(16);
            Chargeable.charge(filled, 39_999);
            MekaEquipment.tick(player);
            h.assertTrue(food.getFoodLevel() == 17 && Chargeable.energy(filled) == 19_999
                    && Canteen.contents(filled) == 200 * mb, "Pay for only one point");
            Chargeable.charge(filled, 100_001);
            h.assertTrue(NUTRITION.change(world, filled, false), "Pause");
            MekaEquipment.tick(player);
            h.assertTrue(food.getFoodLevel() == 17 && Canteen.contents(filled) == 200 * mb, "Keep stores when removed");
            NUTRITION.change(world, filled, true);
            MekaEquipment.tick(player);
            MekaEquipment.tick(player);
            h.assertTrue(food.getFoodLevel() == 20 && Chargeable.energy(filled) == 60_000
                    && Canteen.contents(filled) == 50 * mb, "Do not overfeed");
            Canteen.fill(filled, 50 * mb - 1);
            food.setFoodLevel(14);
            MekaEquipment.tick(player);
            h.assertTrue(food.getFoodLevel() == 15 && Canteen.contents(filled) == 50 * mb - 1
                    && Chargeable.energy(filled) == 40_000, "Leave a partial serving");
            for (int i = 0; i < 500; i++) Canteen.fill(filled, 500 * mb);
            h.assertTrue(Canteen.contents(filled) == 128_000 * mb && Canteen.fill(filled, 1) == 0, "Helmet capacity");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void hydrogenAndGliderModes(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var armor = new ItemStack(MekaEquipment.chest);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        Chargeable.charge(armor, 32_000);
        h.assertTrue(ELYTRA.change(world, armor, true) && JETPACK.change(world, armor, true)
                        && !GRAVITY.change(world, armor, true), "One lift control, separate glider");
        MekaEquipment.tick(player);
        var glider = net.minecraft.core.component.DataComponents.GLIDER;
        h.assertTrue(armor.has(glider) && net.minecraft.world.entity.LivingEntity.canGlideUsing(armor, EquipmentSlot.CHEST),
                "Vanilla glide check");
        Chargeable.drain(armor, 1);
        MekaEquipment.tick(player);
        h.assertFalse(armor.has(glider), "No gliding below the energy threshold");
        Chargeable.charge(armor, 1);
        for (int i = 1; i < 4; i++) h.assertTrue(JETPACK.change(world, armor, true), "Raise thrust");
        var jet = (WorkshopGear.HydrogenJet)armor.getItem();
        h.assertTrue(jet.thrust(armor) == 4 && !jet.hasThrustFuel(armor) && !jet.payThrust(armor), "No JE for thrust");
        WorkshopGear.Pack.fill(armor, 2);
        h.assertTrue(io.github.jimbozoomer.jugcraft.tools.RocketPackItem.canThrust(player), "Existing controls");
        io.github.jimbozoomer.jugcraft.tools.RocketPackItem.thrust(player);
        io.github.jimbozoomer.jugcraft.tools.RocketPackItem.thrust(player);
        h.assertTrue(WorkshopGear.Pack.fuel(armor) == 1 && Chargeable.energy(armor) == 32_000, "One mB, no JE");
        WorkshopGear.Pack.cycle(world, player, armor);
        MekaEquipment.tick(player);
        h.assertFalse(armor.has(glider), "Hover folds wings");
        h.assertTrue(jet.payThrust(armor), "Last drop");
        MekaEquipment.tick(player);
        h.assertTrue(armor.has(glider), "Glide after hover fuel runs out");
        player.setShiftKeyDown(true);
        MekaEquipment.tick(player);
        h.assertFalse(armor.has(glider), "Sneak folds wings");
        player.setShiftKeyDown(false);
        MekaEquipment.tick(player);
        h.assertTrue(ELYTRA.change(world, armor, false) && !armor.has(glider), "Remove glider");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void gravitySharesFlightAndReleasesOnEmpty(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var armor = new ItemStack(MekaEquipment.chest);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        h.assertTrue(GRAVITY.change(h.getLevel(), armor, true)
                && !JETPACK.change(h.getLevel(), armor, true), "Exclusive lift");
        Chargeable.charge(armor, 999);
        MekaEquipment.tick(player);
        h.assertFalse(player.getAbilities().mayfly, "No flight without fuel");
        Chargeable.charge(armor, 1);
        MekaEquipment.tick(player);
        h.assertTrue(player.getAbilities().mayfly && Chargeable.energy(armor) == 1_000, "Ready costs nothing");
        player.getAbilities().flying = true;
        MekaEquipment.tick(player);
        h.assertTrue(Chargeable.energy(armor) == 0, "Pay for flight");
        h.runAfterDelay(5, () -> {
            h.assertTrue(!player.getAbilities().mayfly && !player.getAbilities().flying, "No flight after depletion");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void dissipateGuardianBeamOnly(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var world = h.getLevel();
        var guardian = h.spawn(EntityTypes.GUARDIAN, new BlockPos(4, 3, 4));
        var beam = world.damageSources().indirectMagic(guardian, guardian);
        var thorn = world.damageSources().thorns(guardian);
        int damage = 12;
        for (var piece : new MekaEquipment.Gear[]{MekaEquipment.helmet, MekaEquipment.chest,
                MekaEquipment.pants, MekaEquipment.boots}) {
            var stack = new ItemStack(piece);
            player.setItemSlot(piece.slot, stack);
            h.assertTrue(ENERGY.change(world, stack, true) && COLOR.change(world, stack, true)
                    && DISSIPATION.change(world, stack, true), "Independent upgrade banks");
            damage -= 3;
            h.assertTrue(MekaEquipment.absorb(player, beam, 12) == damage
                    && MekaEquipment.absorb(player, thorn, 12) == 12, "Deflect beam only");
            h.assertTrue(ENERGY.count(stack) == 1 && COLOR.count(stack) == 1, "Previous upgrades preserved");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void tintOnlyModulatesFittedPlates(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var armor = new ItemStack(MekaEquipment.chest);
        var slot = new net.minecraft.world.inventory.Slot(player.getInventory(), 4, 0, 0);
        slot.set(armor);
        var dye = new ItemStack(Items.DYE.orange(), 3);
        var right = net.minecraft.world.inventory.ClickAction.SECONDARY;
        var access = net.minecraft.world.entity.SlotAccess.of(() -> dye, ignored -> {});
        h.assertFalse(armor.overrideOtherStackedOnMe(dye, slot, right, player, access), "Fit a unit first");
        h.assertTrue(COLOR.change(world, armor, true) && DOSIMETER.change(world, armor, true)
                && !COLOR.change(world, new ItemStack(MekaEquipment.tool), true), "Plate upgrades");
        Chargeable.charge(armor, 45_678);
        h.assertTrue(armor.overrideOtherStackedOnMe(dye, slot, right, player, access)
                && MekaEquipment.plateTint(armor) != 0xFFFFFFFF && dye.getCount() == 2, "Use one dye");
        h.assertTrue(armor.overrideOtherStackedOnMe(dye, slot, right, player, access)
                && dye.getCount() == 2, "Identical shade costs nothing");
        h.assertTrue(COLOR.change(world, armor, false) && MekaEquipment.plateTint(armor) == 0xFFFFFFFF
                && !armor.has(net.minecraft.core.component.DataComponents.DYED_COLOR)
                && DOSIMETER.count(armor) == 1 && Chargeable.energy(armor) == 45_678, "Remove only color");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void purificationAndShieldedSlots(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var helmet = new ItemStack(MekaEquipment.helmet);
        var armor = new ItemStack(MekaEquipment.chest);
        h.assertTrue(PURIFY.change(world, helmet, true) && !PURIFY.change(world, armor, true), "Helmet filter");
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        var poison = new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100);
        var health = new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 100);
        player.addEffect(poison);
        player.addEffect(health);
        float before = player.getHealth();
        Chargeable.charge(helmet, 79_999);
        MekaEquipment.tick(player);
        MekaEquipment.tick(player);
        h.assertTrue(player.getHealth() == before && poison.getDuration() == 91 && health.getDuration() == 100
                && Chargeable.energy(helmet) == 39_999, "Shorten only harmful effects once, no extra damage");
        h.assertFalse(SHIELDING.change(world, new ItemStack(MekaEquipment.tool), true), "The tool is not armor");
        h.assertTrue(SHIELDING.change(world, armor, true) && !SHIELDING.change(world, armor, true), "One per slot");
        h.assertTrue(DOSIMETER.change(world, armor, true) && WorkshopProtection.doseDisplay(player)
                && GEIGER.change(world, armor, true), "Hands-free instruments");
        h.assertTrue(io.github.jimbozoomer.jugcraft.nuclear.Radiation.hazmatPieces(player) == 1, "One protected slot");
        if (JugcraftConfig.isFeatureEnabled("lead")) {
            player.setItemSlot(EquipmentSlot.FEET, item("juganism_hazmat_boots"));
            player.setItemSlot(EquipmentSlot.LEGS, item("juganism_hazmat_pants"));
            SHIELDING.change(world, helmet, true);
            h.assertTrue(io.github.jimbozoomer.jugcraft.nuclear.Radiation.hazmatPieces(player) == 4, "Four mixed slots");
            player.setItemSlot(EquipmentSlot.CHEST, item("juganism_hazmat_gown"));
            player.setItemSlot(EquipmentSlot.HEAD, item("juganism_hazmat_mask"));
            h.assertTrue(io.github.jimbozoomer.jugcraft.nuclear.Radiation.hazmatPieces(player) == 4
                    && !WorkshopProtection.doseDisplay(player), "Complete lead set");
            player.setItemSlot(EquipmentSlot.OFFHAND, item("dosimeter"));
            h.assertTrue(WorkshopProtection.doseDisplay(player), "Handheld meter");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void moduleRecipes(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium") || !JugcraftConfig.isFeatureEnabled("tin")) {
            h.succeed();
            return;
        }
        var n = item("bronze_nugget");
        var tin = item("tin_ingot");
        var hdpe = item("hdpe_sheet");
        var base = craft(h, n, tin, n, tin, hdpe, tin, n, tin, n);
        h.assertTrue(base.getCount() == 2, "Two module blanks");
        var infused = item("infused_alloy");
        var alloy = item("reinforced_alloy");
        var poly = item("polonium_pellet");
        var atomic = item("atomic_alloy");
        var ultimate = item("ultimate_circuit");
        var anti = item("antimatter_pellet");
        h.assertTrue(craft(h, infused, new ItemStack(Items.IRON_SWORD), infused, infused, base, infused, hdpe, hdpe, hdpe)
                .is(ATTACK.item()), "Attack");
        h.assertTrue(craft(h, infused, new ItemStack(Items.IRON_HOE), infused, infused, base, infused, hdpe, hdpe, hdpe)
                .is(FARMING.item()), "Farming");
        h.assertTrue(craft(h, infused, new ItemStack(Items.SHEARS), infused, infused, base, infused, hdpe, hdpe, hdpe)
                .is(SHEARING.item()), "Shearing");
        h.assertTrue(craft(h, atomic, new ItemStack(Items.TNT), atomic, ultimate, base, ultimate, poly, poly, poly)
                .is(BLASTING.item()), "Blasting");
        h.assertTrue(craft(h, alloy, new ItemStack(Items.DIAMOND_PICKAXE), alloy, new ItemStack(Items.DIAMOND_AXE), base,
                new ItemStack(Items.DIAMOND_SHOVEL), poly, poly, poly).is(VEIN.item()), "Vein mining");
        h.assertTrue(craft(h, atomic, item("teleportation_core"), atomic, atomic, base, atomic, anti, anti, anti)
                .is(TELEPORT.item()), "Teleportation");
        var cell = item("basic_induction_cell");
        h.assertTrue(craft(h, infused, cell, infused, infused, base, infused, hdpe, hdpe, hdpe).is(ENERGY.item()),
                "Empty cell makes an energy unit");
        Chargeable.charge(cell, 1);
        h.assertTrue(craft(h, infused, cell, infused, infused, base, infused, hdpe, hdpe, hdpe).isEmpty(),
                "Charged cell rejected");
        var tablet = item("energy_tablet");
        var leggings = new ItemStack(Items.DIAMOND_LEGGINGS);
        h.assertTrue(craft(h, alloy, leggings, alloy, tablet, base, tablet, poly, poly, poly).is(SPRINT.item()), "Sprint");
        var runners = item("free_runners");
        h.assertTrue(craft(h, alloy, runners, alloy, tablet, base, tablet, poly, poly, poly).is(HYDRAULIC.item()), "Hydraulics");
        Chargeable.charge(runners, 1);
        h.assertTrue(craft(h, alloy, runners, alloy, tablet, base, tablet, poly, poly, poly).isEmpty(), "Charged runners");
        Chargeable.charge(tablet, 1);
        h.assertTrue(craft(h, alloy, leggings, alloy, tablet, base, tablet, poly, poly, poly).isEmpty(), "Charged tablet");
        var glow = item("refined_glowstone_block");
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        var diamond = new ItemStack(Items.DIAMOND_BLOCK);
        var circuit = item("elite_circuit");
        if (JugcraftConfig.isFeatureEnabled("lead")) {
            var lead = item("lead_ingot");
            var E = ItemStack.EMPTY;
            var orange = new ItemStack(Items.DYE.orange());
            var mask = craft(h, lead, lead, lead, lead, orange, lead, E, E, E);
            h.assertTrue(mask.is(item("juganism_hazmat_mask").getItem()), "Lead mask");
            var dose = craft(h, E, lead, E, lead, new ItemStack(Items.REDSTONE), lead, E, lead, E);
            var geiger = craft(h, E, lead, E, lead, item("basic_circuit"), lead, E, lead, E);
            h.assertTrue(dose.is(item("dosimeter").getItem()) && geiger.is(item("geiger_counter").getItem()), "Meters");
            h.assertTrue(craft(h, infused, dose, infused, infused, base, infused, hdpe, hdpe, hdpe)
                    .is(DOSIMETER.item()), "Dosimeter");
            h.assertTrue(craft(h, infused, geiger, infused, infused, base, infused, hdpe, hdpe, hdpe)
                    .is(GEIGER.item()), "Geiger");
            h.assertTrue(craft(h, infused, item("lead_block"), infused, infused, base, infused, hdpe, hdpe, hdpe)
                    .is(SHIELDING.item()), "Shielding");
            h.assertTrue(craft(h, alloy, mask, alloy, alloy, base, alloy, poly, item("scuba_mask"), poly)
                    .is(PURIFY.item()), "Purify");
        }
        var amp = item("laser_amplifier");
        h.assertTrue(craft(h, infused, amp, infused, infused, base, infused, hdpe, hdpe, hdpe)
                .is(DISSIPATION.item()), "Dissipation");
        var mixer = item("pigment_mixer");
        var printer = item("painting_machine");
        var laser = item("laser");
        h.assertTrue(craft(h, mixer, laser, mixer, printer, base, printer, hdpe, hdpe, hdpe).is(COLOR.item()), "Color");
        Chargeable.charge(laser, 1);
        h.assertTrue(craft(h, mixer, laser, mixer, printer, base, printer, hdpe, hdpe, hdpe).isEmpty(), "Keep charged laser");
        var pack = item("jetpack");
        var wings = item("hdpe_elytra");
        var netherStar = new ItemStack(Items.NETHER_STAR);
        var provider = item("ultimate_induction_provider");
        h.assertTrue(craft(h, atomic, netherStar, atomic, provider, base, provider, anti, anti, anti).is(GRAVITY.item()),
                "Gravity");
        h.assertTrue(craft(h, alloy, wings, alloy, alloy, base, alloy, poly, anti, poly).is(ELYTRA.item()), "Glider");
        h.assertTrue(craft(h, alloy, pack, alloy, alloy, base, alloy, poly, poly, poly).is(JETPACK.item()), "Jetpack");
        WorkshopGear.Pack.fill(pack, 1);
        wings.setDamageValue(1);
        h.assertTrue(craft(h, alloy, pack, alloy, alloy, base, alloy, poly, poly, poly).isEmpty()
                && craft(h, alloy, wings, alloy, alloy, base, alloy, poly, anti, poly).isEmpty(), "Fresh donors only");
        var bottle = item("canteen");
        h.assertTrue(craft(h, alloy, bottle, alloy, alloy, base, alloy, poly, poly, poly).is(NUTRITION.item()), "Nutrition");
        Canteen.fill(bottle, 1);
        h.assertTrue(craft(h, alloy, bottle, alloy, alloy, base, alloy, poly, poly, poly).isEmpty(), "Keep the last drop");
        var soul = new ItemStack(Items.SOUL_SOIL);
        var obsidian = new ItemStack(Items.OBSIDIAN);
        var bucket = item("liquid_hydrogen_bucket");
        var ice = new ItemStack(Items.BLUE_ICE);
        var rod = new ItemStack(Items.LIGHTNING_ROD.weathering().unaffected());
        h.assertTrue(craft(h, alloy, obsidian, alloy, obsidian, base, obsidian, poly, obsidian, poly).is(GYRO.item()), "Gyro");
        h.assertTrue(craft(h, alloy, rod, alloy, alloy, base, alloy, poly, poly, poly).is(HYDRO.item()), "Water");
        h.assertTrue(craft(h, alloy, circuit, alloy, ice, base, ice, poly, poly, poly).is(SERVO.item()), "Servo");
        h.assertTrue(craft(h, alloy, bucket, alloy, alloy, base, alloy, poly, bucket, poly).is(FROST.item()), "Ice");
        h.assertTrue(craft(h, alloy, soul, alloy, alloy, base, alloy, poly, item("free_runners_armored"), poly)
                .is(SOUL.item()), "Soul");
        h.assertTrue(craft(h, alloy, soul, alloy, alloy, base, alloy, poly, runners, poly).isEmpty(), "Charged donor");
        h.assertTrue(craft(h, alloy, glow, alloy, pick, base, pick, poly, poly, poly).is(SILK.item()), "Silk");
        h.assertTrue(craft(h, alloy, glow, alloy, diamond, base, diamond, poly, poly, poly).is(FORTUNE.item()), "Fortune");
        h.assertTrue(craft(h, alloy, new ItemStack(Items.IRON_BARS), alloy, circuit, base, circuit, poly, poly, poly)
                .is(MAGNET.item()), "Attraction");
        h.assertTrue(craft(h, alloy, new ItemStack(Items.EMERALD), alloy, alloy, base, alloy, poly, poly, poly)
                .is(VISION.item()), "Vision");
        h.assertTrue(craft(h, alloy, item("advanced_solar_generator"), alloy, alloy, base, alloy, poly, poly, poly)
                .is(SOLAR.item()), "Solar");
        h.assertTrue(craft(h, alloy, item("heat_generator"), alloy, alloy, base, alloy, poly, poly, poly)
                .is(GEOTHERMAL.item()), "Geothermal");
        h.assertTrue(craft(h, alloy, item("basic_induction_provider"), alloy, alloy, base, alloy, poly, poly, poly)
                .is(DISTRIBUTE.item()), "Distribution");
        h.assertTrue(craft(h, infused, item("electrolytic_core"), infused, infused, base, infused, hdpe, hdpe, hdpe)
                .is(OXYGEN.item()), "Breathing");
        h.assertTrue(craft(h, infused, new ItemStack(Items.IRON_PICKAXE), infused, infused, base, infused, hdpe, hdpe, hdpe)
                .is(EXCAVATE.item()), "Excavation");
        h.succeed();
    }
}
