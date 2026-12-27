package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;

public final class JuganismTankGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(4, 3, 4);
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final long BUCKET = 1_000 * MB;

    private static InteractionResult use(ServerPlayer player, InteractionHand hand, boolean sneak, float pitch) {
        player.setShiftKeyDown(sneak);
        player.setXRot(pitch);
        player.setYRot(0);
        return player.getItemInHand(hand).getItem().use(player.level(), player, hand);
    }

    @GameTest(structure = ROOM)
    public void bucketModeRoundTripAndPlacement(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var world = h.getLevel();
        var at = h.absolutePos(AT);
        player.snapTo(Vec3.atBottomCenterOf(at.above()));
        world.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(at), Direction.UP, at.below(), false);
        for (var tank : Juganism.FLUID_TANKS) {
            var hand = tank.tier % 2 == 0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            var block = tank.tier < 3 ? Blocks.WATER : Blocks.LAVA;
            var liquid = FluidVariant.of(block.defaultBlockState().getFluidState().getType());
            var held = new ItemStack(tank);
            player.setItemInHand(hand, held);
            world.setBlockAndUpdate(at, block.defaultBlockState());
            use(player, hand, false, 90);
            h.assertTrue(world.getBlockState(at).is(block) && !held.has(JugcraftFluids.STORED_FLUID),
                    "A new tank does not scoop by default");
            h.assertTrue(use(player, hand, true, 0) == InteractionResult.SUCCESS, "Enable in open air");
            h.assertTrue(held.useOn(new UseOnContext(player, hand, hit)) == InteractionResult.PASS,
                    "The clicked floor cannot place the tank in bucket mode");
            h.assertTrue(use(player, hand, false, 90) == InteractionResult.SUCCESS && world.isEmptyBlock(at)
                    && new StoredFluid(liquid, BUCKET).equals(held.get(JugcraftFluids.STORED_FLUID)),
                    "Scoop exactly one free source");
            player.setItemInHand(hand, held.copy());
            held = player.getItemInHand(hand);
            h.assertTrue(use(player, hand, true, 90) == InteractionResult.SUCCESS
                    && world.getBlockState(at).is(block) && world.getFluidState(at).isSource()
                    && !held.has(JugcraftFluids.STORED_FLUID), "Mode travels with the item. Pour the last bucket");
            use(player, hand, false, 90);
            h.assertTrue(use(player, hand, true, 0) == InteractionResult.SUCCESS
                    && ItemStack.isSameItemSameComponents(held, filled(tank, liquid, BUCKET)),
                    "Leaving bucket mode restores a plain packed tank");
            player.setShiftKeyDown(false);
            held.useOn(new UseOnContext(player, hand, hit));
            h.assertTrue(world.getBlockEntity(at) instanceof TankEntity placed && placed.storage.amount == BUCKET
                    && placed.storage.variant.equals(liquid) && held.isEmpty(), "Place once with all liquid intact");
            world.removeBlock(at, false);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void bucketModeProtectsSourcesAndRemainders(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var world = h.getLevel();
        var at = h.absolutePos(AT);
        player.snapTo(Vec3.atBottomCenterOf(at.above()));
        world.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        var hand = InteractionHand.MAIN_HAND;
        var tank = Juganism.FLUID_TANKS.getFirst();
        var held = new ItemStack(tank);
        player.setItemInHand(hand, held);
        use(player, hand, true, 0);
        for (var state : java.util.List.of(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 4),
                Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true))) {
            world.setBlockAndUpdate(at, state);
            h.assertTrue(use(player, hand, false, 90) == InteractionResult.FAIL && world.getBlockState(at) == state
                    && !held.has(JugcraftFluids.STORED_FLUID), "Never harvest flowing or waterlogged blocks");
        }
        var water = FluidVariant.of(Fluids.WATER);
        world.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
        for (var stored : java.util.List.of(new StoredFluid(FluidVariant.of(Fluids.LAVA), BUCKET),
                new StoredFluid(water, tank.capacity - BUCKET + 1), new StoredFluid(water, Long.MAX_VALUE))) {
            held.set(JugcraftFluids.STORED_FLUID, stored);
            h.assertTrue(use(player, hand, false, 90) == InteractionResult.FAIL && world.getBlockState(at).is(Blocks.WATER)
                    && stored.equals(held.get(JugcraftFluids.STORED_FLUID)), "No mixing or partial scoop");
        }
        var drop = new StoredFluid(water, 1);
        held.set(JugcraftFluids.STORED_FLUID, drop);
        use(player, hand, false, 90);
        use(player, hand, true, 90);
        h.assertTrue(drop.equals(held.get(JugcraftFluids.STORED_FLUID)) && world.getBlockState(at).is(Blocks.WATER),
                "Retain a single droplet after a round trip");
        world.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        for (var stored : java.util.List.of(drop, new StoredFluid(oxygen(), BUCKET),
                new StoredFluid(FluidVariant.of(PetroFluids.CRUDE_OIL.source()), BUCKET))) {
            held.set(JugcraftFluids.STORED_FLUID, stored);
            h.assertTrue(use(player, hand, true, 90) == InteractionResult.FAIL && world.isEmptyBlock(at)
                    && stored.equals(held.get(JugcraftFluids.STORED_FLUID)), "Keep partial buckets and unsupported fluids");
        }
        var gas = filled(Juganism.CHEMICAL_TANKS.getFirst(), oxygen(), BUCKET);
        player.setItemInHand(hand, gas);
        var original = gas.copy();
        use(player, hand, true, 0);
        h.assertTrue(ItemStack.matches(gas, original), "Chemical tanks have no bucket mode");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void bucketModeRespectsNewClaims(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var other = TestPlayers.mock(h);
        var at = h.absolutePos(AT);
        player.snapTo(Vec3.atBottomCenterOf(at.above()));
        var hand = InteractionHand.MAIN_HAND;
        var tank = new ItemStack(Juganism.FLUID_TANKS.getFirst());
        player.setItemInHand(hand, tank);
        use(player, hand, true, 0);
        world.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
        var land = LandRegistry.get(world.getServer());
        var key = LandRegistry.keyOf(at);
        var book = Ledger.get(world.getServer()).book();
        land.assign(book, key, book.account(other.getUUID(), "BucketPlot"), 0);
        try {
            h.assertTrue(use(player, hand, false, 90) == InteractionResult.FAIL && world.getBlockState(at).is(Blocks.WATER)
                    && !tank.has(JugcraftFluids.STORED_FLUID), "Claim blocks pickup");
            world.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            var full = new StoredFluid(FluidVariant.of(Fluids.WATER), BUCKET);
            tank.set(JugcraftFluids.STORED_FLUID, full);
            h.assertTrue(use(player, hand, true, 90) == InteractionResult.FAIL && world.isEmptyBlock(at)
                    && full.equals(tank.get(JugcraftFluids.STORED_FLUID)), "Claim blocks pouring without charging the tank");
        } finally {
            land.abandon(other, book, key, true, 0);
        }
        h.succeed();
    }

    private static FluidVariant oxygen() { return FluidVariant.of(PetroFluids.OXYGEN.fluid()); }

    private static ItemStack filled(TankBlock block, FluidVariant gas, long amount) {
        var stack = new ItemStack(block);
        stack.set(JugcraftFluids.STORED_FLUID, new StoredFluid(gas, amount));
        return stack;
    }

    private static ItemStack combine(GameTestHelper h, ItemStack first, ItemStack second) {
        var casing = item("dynamic_tank");
        return craft(h, casing, casing, casing, casing, first, casing, casing, second, casing);
    }

    @GameTest(structure = ROOM)
    public void keepBothTanksEvenAcrossLongVolume(GameTestHelper h) {
        for (int i = 0; i < 4; i++) {
            var basic = Juganism.CHEMICAL_TANKS.get(i);
            var mid = Juganism.MID_TANKS.get(i);
            var max = Juganism.MAX_TANKS.get(i);
            var tank = filled(basic, oxygen(), basic.capacity - 1);
            var result = combine(h, tank, tank.copy());
            h.assertTrue(result.is(mid.asItem()) && result.get(JugcraftFluids.STORED_FLUID).amount() == 2 * (basic.capacity - 1),
                    "Carry both chemical tanks including partial mB");
            var half = filled(mid, oxygen(), max.capacity / 2);
            var large = combine(h, half, half.copy());
            h.assertTrue(large.is(max.asItem()) && large.get(JugcraftFluids.STORED_FLUID).amount() == max.capacity,
                    "Two half tanks become a full Max tank");
            var full = filled(mid, oxygen(), mid.capacity);
            h.assertTrue(combine(h, full, full.copy()).isEmpty(), "No gas lost if total exceeds Max capacity");
            h.assertTrue(combine(h, tank, filled(basic, FluidVariant.of(PetroFluids.UU_MATTER.fluid()), MB)).isEmpty(),
                    "Refuse different gases");
            h.assertTrue(combine(h, tank, filled(basic, oxygen(), Long.MAX_VALUE)).isEmpty(), "Refuse invalid contents");
            h.assertTrue(combine(h, new ItemStack(basic), new ItemStack(basic)).is(mid.asItem()), "Empty recipe");
        }
        h.succeed();
    }

    private static TankEntity place(GameTestHelper h, TankBlock block) {
        var level = h.getLevel();
        var base = h.absolutePos(AT);
        level.setBlockAndUpdate(base, block.defaultBlockState());
        block.setPlacedBy(level, base, block.defaultBlockState(), null, new ItemStack(block));
        return (TankEntity)level.getBlockEntity(base);
    }

    @GameTest(structure = ROOM)
    public void stackedVesselPortsAndOnePackedDrop(GameTestHelper h) {
        var block = Juganism.MAX_TANKS.getLast();
        var level = h.getLevel();
        var base = h.absolutePos(AT);
        var cell = place(h, block);
        for (int i = 0; i < 3; i++) {
            h.assertTrue(level.getBlockState(base.above(i)).is(block) && (level.getBlockEntity(base.above(i)) == null) == (i != 0),
                    "Only bottom piece has a tank entity");
            h.assertTrue(FluidStorage.SIDED.find(level, base.above(i), Direction.EAST) == cell.storage, "One gas port across sections");
        }
        h.assertTrue(insert(cell.storage, FluidVariant.of(Fluids.WATER), 1000) == 0, "Reject water");
        h.assertTrue(insert(cell.storage, oxygen(), 40_000_000) == 32_768_000 && cell.storage.amount > Integer.MAX_VALUE,
                "Volume exceeds signed 32-bit droplet limit");
        h.assertTrue(block.getAnalogOutputSignal(cell.getBlockState(), level, base, Direction.WEST) == 15,
                "Comparator uses long amounts");
        level.destroyBlock(base.above(), true);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(3)).stream()
                .map(ItemEntity::getItem).filter(s -> s.is(block.asItem())).toList();
        h.assertTrue(level.isEmptyBlock(base) && level.isEmptyBlock(base.above(2))
                && drops.size() == 1 && drops.getFirst().get(JugcraftFluids.STORED_FLUID).amount() == 32_768_000L * MB,
                "Break middle for a single full tank");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void upgradeFromTopKeepsSizeAndCargo(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var base = h.absolutePos(AT);
        var top = base.above(2);
        var cell = place(h, Juganism.MAX_TANKS.getFirst());
        insert(cell.storage, oxygen(), 256_000);
        var hit = new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false);
        for (int i = 1; i < 4; i++) {
            var kit = item(Juganism.TIERS.get(i + 1) + "_tier_installer");
            h.assertTrue(Juganism.MAX_TANKS.get(i - 1).useItemOn(kit, level.getBlockState(top), level, top, player,
                    InteractionHand.MAIN_HAND, hit) == InteractionResult.SUCCESS && kit.isEmpty(), "Upgrade through the top");
            var next = Juganism.MAX_TANKS.get(i);
            for (int dy = 0; dy < 3; dy++) h.assertTrue(level.getBlockState(base.above(dy)).is(next), "Upgrade entire tower");
            h.assertTrue(((TankEntity)level.getBlockEntity(base)).storage.amount == 256_000 * MB, "Retain gas");
        }
        level.destroyBlock(base, true);
        h.assertTrue(level.isEmptyBlock(top) && level.isEmptyBlock(base.above()), "Remove whole vessel");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void previewAndBlockedPlacementGameTest(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var base = h.absolutePos(AT);
        var hit = new BlockHitResult(Vec3.atCenterOf(base), Direction.UP, base, false);
        level.setBlockAndUpdate(base.above(2), Blocks.GLASS.defaultBlockState());
        var max = (LargeTankBlock)Juganism.MAX_TANKS.getFirst();
        var mid = (LargeTankBlock)Juganism.MID_TANKS.getFirst();
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(max), hit);
        h.assertTrue(max.getStateForPlacement(context) == null && max.ghost(context).cells().size() == 3, "Check ceiling");
        h.assertTrue(mid.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(mid), hit))
                != null, "Mid vessel fits two clear cells");
        place(h, mid);
        level.destroyBlock(base.above(), true);
        h.assertTrue(level.getBlockState(base.above(2)).is(Blocks.GLASS) && level.isEmptyBlock(base), "Keep ceiling");
        h.succeed();
    }
}
