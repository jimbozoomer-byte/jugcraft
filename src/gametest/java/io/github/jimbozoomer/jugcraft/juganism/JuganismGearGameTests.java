package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.GasCylinderItem;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.gear.Exosuit;
import io.github.jimbozoomer.jugcraft.gear.JugcraftGear;
import io.github.jimbozoomer.jugcraft.gear.ScubaTankItem;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.RocketPackItem;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class JuganismGearGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final ItemStack E = ItemStack.EMPTY;

    static ItemStack item(String name) {
        var stack = BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)).getDefaultInstance();
        if (stack.isEmpty()) throw new AssertionError("Missing " + name);
        return stack;
    }

    static ItemStack craft(GameTestHelper h, ItemStack... pieces) {
        var input = CraftingInput.of(3, 3, List.of(pieces));
        var world = h.getLevel();
        return world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, world)
                .map(r -> r.value().assemble(input)).orElse(E);
    }

    @GameTest(structure = ROOM)
    public void runnersPayForLandingsAndKeepCharge(GameTestHelper h) {
        var boots = item("energy_tablet");
        Chargeable.charge(boots, 40_000);
        var c = item("basic_circuit");
        var a = item("infused_alloy");
        var runners = craft(h, c, E, c.copy(), a, E, a.copy(), boots, E, boots.copy());
        h.assertTrue(runners.is(JugcraftGear.FREE_RUNNERS) && Chargeable.capacity(runners) == 64_000
                && Chargeable.energy(runners) == 80_000 && Chargeable.charge(runners, 500) == 0, "Keep both tablet balances");
        if (JugcraftConfig.isFeatureEnabled("tin")) {
            runners.set(DataComponents.CUSTOM_NAME, Component.literal("Moonstep"));
            runners.setDamageValue(runners.getMaxDamage() / 2);
            var b = item("bronze_ingot");
            var d = item("diamond_dust");
            runners = craft(h, E, item("steel_block"), E, d, runners, d.copy(), b, E, b.copy());
            h.assertTrue(runners.is(item("free_runners_armored").getItem()) && runners.getHoverName().getString().equals("Moonstep")
                    && runners.getDamageValue() == (runners.getMaxDamage() + 1) / 2 && Chargeable.energy(runners) == 80_000, "Armored boots retain name, wear and JE " + runners + " " + runners.getDamageValue() + "/" + runners.getMaxDamage() + " " + Chargeable.energy(runners));
        }
        var player = TestPlayers.survivor(h);
        player.setItemSlot(EquipmentSlot.FEET, runners);
        Chargeable.setEnergy(runners, 125);
        h.assertTrue(Exosuit.cushion(player, player.damageSources().generic(), 4) == 4 && Chargeable.energy(runners) == 125, "Only landings");
        h.assertTrue(Exosuit.cushion(player, player.damageSources().fall(), 4) == 1.5f && Chargeable.energy(runners) == 0, "Partial battery");
        // Players are invulnerable until their client acknowledges the level load.
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Chargeable.setEnergy(runners, 1000);
        float health = player.getHealth();
        player.hurtServer(h.getLevel(), player.damageSources().fall(), 6);
        h.assertTrue(player.getHealth() == health && Chargeable.energy(runners) == 700, "Server landing health " + player.getHealth() + ", charge " + Chargeable.energy(runners));
        h.succeed();
    }

    private static ItemStack divingGear(GameTestHelper h, ItemStack tank) {
        var a = item("infused_alloy");
        var s = item("steel_ingot");
        return craft(h, E, item("basic_circuit"), E, a, tank, a.copy(), s, s.copy(), s.copy());
    }

    @GameTest(structure = ROOM)
    public void oxygenAndHydrogenStaySeparate(GameTestHelper h) {
        var tank = item("basic_chemical_tank");
        var s = item("steel_ingot");
        var pane = new ItemStack(Items.GLASS);
        h.assertTrue(craft(h, E, s, E, pane, item("basic_circuit"), pane.copy(), s.copy(), E, s.copy())
                .is(JugcraftGear.SCUBA_MASK), "Mask with glass, steel and circuit");
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(oxygen, MB * 24000));
        var scuba = divingGear(h, tank);
        h.assertTrue(scuba.is(JugcraftGear.SCUBA_TANK) && ScubaTankItem.oxygen(scuba) == 24_000, "Preserve full oxygen tank");
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(oxygen, MB * 24001));
        h.assertTrue(divingGear(h, tank).isEmpty(), "Do not discard excess");
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(oxygen, MB + 1));
        h.assertTrue(divingGear(h, tank).isEmpty(), "No partial mB discarded");
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(FluidVariant.of(PetroFluids.HYDROGEN.fluid()), MB * 4000));
        h.assertTrue(divingGear(h, tank).isEmpty(), "No conversion of other gases");
        if (JugcraftConfig.isFeatureEnabled("tin")) {
            var tin = item("tin_ingot");
            var pack = craft(h, s, item("basic_circuit"), s.copy(), tin, tank, tin.copy(), E, tin.copy(), E);
            h.assertTrue(pack.is(item("jetpack").getItem()) && WorkshopGear.Pack.fuel(pack) == 4000, "Jetpack inherits fuel");
            var d = item("diamond_dust");
            var b = item("bronze_ingot");
            var upgrade = craft(h, d, E, d.copy(), b, item("steel_block"), b.copy(), E, pack, E);
            h.assertTrue(upgrade.is(item("jetpack_armored").getItem()) && WorkshopGear.Pack.fuel(upgrade) == 4000, "Armored jetpack keeps fuel");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void refillAndPayOnce(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var here = h.absolutePos(new BlockPos(3, 2, 4));
        level.setBlockAndUpdate(here, Juganism.CHEMICAL_TANKS.getFirst().defaultBlockState());
        var tank = (TankEntity)level.getBlockEntity(here);
        var hydrogen = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        try (var tx = Transaction.openOuter()) {
            tank.storage.insert(hydrogen, 7 * MB + 1, tx);
            tx.commit();
        }
        var pack = item("jetpack");
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, pack);
        var hit = new BlockHitResult(Vec3.atCenterOf(here), Direction.NORTH, here, false);
        pack.useOn(new UseOnContext(player, hand, hit));
        h.assertTrue(tank.storage.amount == 1 && WorkshopGear.Pack.fuel(pack) == 7, "Only take whole mB");
        player.setShiftKeyDown(true);
        for (var mode : List.of(WorkshopGear.Flight.HOVER, WorkshopGear.Flight.VECTOR, WorkshopGear.Flight.OFF)) {
            pack.getItem().use(level, player, hand);
            h.assertTrue(WorkshopGear.Pack.mode(pack) == mode, "Mode " + mode);
        }
        h.assertTrue(!((WorkshopGear.Pack)pack.getItem()).payThrust(pack), "Off stays off");
        pack.getItem().use(level, player, hand);
        player.setItemInHand(hand, E);
        player.setItemSlot(EquipmentSlot.CHEST, pack);
        h.assertTrue(RocketPackItem.canThrust(player), "Works with existing flight controls");
        RocketPackItem.thrust(player);
        RocketPackItem.thrust(player);
        h.assertTrue(WorkshopGear.Pack.fuel(pack) == 6, "One mB per thrust tick");
        player.setItemSlot(EquipmentSlot.CHEST, E);
        player.setItemInHand(InteractionHand.OFF_HAND, pack);
        WorkshopGear.Pack.fill(pack, 23_995);
        player.setItemInHand(hand, GasCylinderItem.filled(new ItemStack(JugcraftFluids.GAS_CYLINDER), hydrogen, 10 * MB));
        player.getItemInHand(hand).use(level, player, hand);
        h.assertTrue(WorkshopGear.Pack.fuel(pack) == 24_000 && GasCylinderItem.contents(player.getItemInHand(hand)).amount() == 5 * MB,
                "The cylinder keeps unused fuel");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void disassemblerPowerAndModes(GameTestHelper h) {
        var a = item("infused_alloy");
        var battery = item("energy_tablet");
        Chargeable.charge(battery, 1_560);
        var tool = craft(h, a, battery, a, a, item("atomic_alloy"), a, E, item("refined_obsidian_ingot"), E);
        h.assertTrue(tool.is(Juganism.atomicDisassembler) && Chargeable.energy(tool) == 1_560
                && Chargeable.capacity(tool) == 1_000_000, "Preserve tablet charge in disassembler");
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(4, 4, 4));
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, tool);
        var stone = net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState();
        for (int speed : new int[]{20, 8, 128, 0}) {
            var held = player.getItemInHand(hand);
            h.assertTrue(held.getDestroySpeed(stone) == Math.max(1, speed)
                    && held.isCorrectToolForDrops(stone) == (speed > 0), "Mining mode " + speed);
            long before = Chargeable.energy(held);
            held.mineBlock(h.getLevel(), stone, pos, player);
            h.assertTrue(Chargeable.energy(held) == before - 10 * speed, "Draw for speed " + speed);
            player.setShiftKeyDown(true);
            Juganism.atomicDisassembler.use(h.getLevel(), player, hand);
            player.setShiftKeyDown(false);
        }
        var empty = player.getItemInHand(hand);
        h.assertTrue(empty.getDestroySpeed(stone) == 1 && !empty.isCorrectToolForDrops(stone)
                && Chargeable.energy(empty) == 0, "No free powered drops");
        Chargeable.charge(empty, 100);
        empty.mineBlock(h.getLevel(), net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState(), pos, player);
        h.assertTrue(Chargeable.energy(empty) == 0, "Half price for instant blocks");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void bowChargesOnlyOnLaunch(GameTestHelper h) {
        var tablet = item("energy_tablet");
        Chargeable.charge(tablet, 130_000);
        var alloy = item("infused_alloy");
        var string = new ItemStack(Items.STRING);
        var stack = craft(h, string, alloy, E, string.copy(), E, tablet, string.copy(), alloy.copy(), E);
        h.assertTrue(stack.getItem() instanceof ElectricBow && Chargeable.energy(stack) == 130_000
                && Chargeable.capacity(stack) == 120_000 && Chargeable.charge(stack, 1) == 0, "Bow keeps tablet balance");
        var bow = (ElectricBow)stack.getItem();
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var hand = InteractionHand.MAIN_HAND;
        player.snapTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4, 4, 4))));
        player.setItemInHand(hand, stack);
        var arrows = new ItemStack(Items.ARROW, 3);
        player.setItemInHand(InteractionHand.OFF_HAND, arrows);
        Chargeable.setEnergy(stack, 1320);
        int duration = bow.getUseDuration(stack, player);
        h.assertTrue(bow.use(level, player, hand).consumesAction() && player.isUsingItem(), "Nock arrow");
        h.assertFalse(bow.releaseUsing(stack, level, player, duration - 1), "No short shot");
        h.assertTrue(Chargeable.energy(stack) == 1320 && arrows.getCount() == 3, "No cost before launch");
        h.assertTrue(bow.releaseUsing(stack, level, player, duration - 20) && Chargeable.energy(stack) == 1200
                && arrows.getCount() == 2, "One ordinary arrow");
        player.stopUsingItem();
        player.setShiftKeyDown(true);
        bow.use(level, player, hand);
        player.setShiftKeyDown(false);
        bow.use(level, player, hand);
        h.assertTrue(bow.releaseUsing(stack, level, player, duration - 20) && Chargeable.energy(stack) == 0
                && arrows.getCount() == 1, "One flame arrow");
        var fired = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.Arrow.class,
                player.getBoundingBox().inflate(3), arrow -> arrow.getOwner() == player);
        h.assertTrue(fired.size() == 2 && fired.stream().filter(arrow -> arrow.isOnFire()).count() == 1,
                "Only the second projectile burns");
        player.stopUsingItem();
        h.assertFalse(bow.releaseUsing(stack, level, player, duration - 20), "No unpaid shots");
        h.assertTrue(arrows.getCount() == 1, "Keep unpaid arrow");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void workshopHeatAndFuel(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("tin")) { h.succeed(); return; }
        var tank = item("basic_chemical_tank");
        var tin = item("tin_ingot");
        var bronze = item("bronze_ingot");
        var hydrogen = FluidVariant.of(PetroFluids.HYDROGEN.fluid());
        var parts = new ItemStack[]{tin, tin.copy(), tin.copy(), tin.copy(), tank, new ItemStack(Items.FLINT_AND_STEEL),
                bronze, item("advanced_circuit"), bronze.copy()};
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(FluidVariant.of(PetroFluids.OXYGEN.fluid()), MB));
        h.assertTrue(craft(h, parts).isEmpty(), "Reject wrong gas");
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(hydrogen, MB * 24_001));
        h.assertTrue(craft(h, parts).isEmpty(), "Reject excess");
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(hydrogen, MB * 24_000));
        var tool = craft(h, parts);
        h.assertTrue(tool.getItem() instanceof Flamethrower && WorkshopGear.Pack.fuel(tool) == 24_000, "Keep fuel");
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(4, 3, 4));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, tool);
        player.setShiftKeyDown(true);
        tool.getItem().use(level, player, hand);
        player.setShiftKeyDown(false);
        h.assertTrue(Flamethrower.mode(tool) == Flamethrower.Mode.HEAT, "Heat mode");
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        level.setBlockAndUpdate(pos, Blocks.SAND.defaultBlockState());
        Flamethrower.heatBlock(player, tool, hit, Flamethrower.Mode.HEAT);
        h.assertTrue(level.getBlockState(pos).is(Blocks.GLASS), "Fire sand in place");
        var drop = new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + .5, pos.getY() + 1,
                pos.getZ() + .5, new ItemStack(Items.RAW_IRON));
        level.addFreshEntity(drop);
        drop.setTarget(java.util.UUID.randomUUID());
        Flamethrower.heatDrop(player, tool, drop);
        h.assertTrue(drop.getItem().is(Items.RAW_IRON), "Hands off reserved drops");
        drop.setTarget(player.getUUID());
        var named = new ItemStack(Items.RAW_IRON);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keep"));
        drop.setItem(named);
        Flamethrower.heatDrop(player, tool, drop);
        h.assertTrue(drop.getItem().has(DataComponents.CUSTOM_NAME), "Keep decorated materials");
        drop.setItem(new ItemStack(Items.RAW_IRON));
        Flamethrower.heatDrop(player, tool, drop);
        h.assertTrue(drop.getItem().is(Items.IRON_INGOT), "One normal furnace output");
        level.setBlockAndUpdate(pos, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        Flamethrower.heatBlock(player, tool, hit, Flamethrower.Mode.INFERNO);
        h.assertTrue(level.getBlockState(pos).getValue(BlockStateProperties.LIT), "Light a campfire");
        level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        Flamethrower.heatBlock(player, tool, hit, Flamethrower.Mode.INFERNO);
        h.assertTrue(level.getBlockState(pos).is(Blocks.OAK_PLANKS) && level.getBlockState(pos.above()).isAir(), "No fires");
        level.setBlockAndUpdate(pos, Juganism.CHEMICAL_TANKS.getFirst().defaultBlockState());
        var store = ((TankEntity)level.getBlockEntity(pos)).storage;
        try (var tx = Transaction.openOuter()) {
            store.insert(hydrogen, 3 * MB + 1, tx);
            tx.commit();
        }
        WorkshopGear.Pack.fill(tool, 0);
        tool.useOn(new UseOnContext(player, hand, hit));
        h.assertTrue(WorkshopGear.Pack.fuel(tool) == 3 && store.amount == 1, "Metered fill");
        for (int i = 0; i < 4; i++) tool.getItem().onUseTick(level, player, tool, 72_000 - i);
        h.assertTrue(WorkshopGear.Pack.fuel(tool) == 0 && !tool.has(JugcraftFluids.STORED_FLUID), "No negative fuel");
        h.succeed();
    }
}
