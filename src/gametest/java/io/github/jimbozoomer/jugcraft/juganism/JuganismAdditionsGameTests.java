package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock.Step;
import java.util.HashSet;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.gas;

public final class JuganismAdditionsGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);
    private static final ItemStack E = ItemStack.EMPTY;

    private static Block block(String name) {
        return Block.byItem(item(name).getItem());
    }

    @GameTest(structure = ROOM)
    public void hdpeGridsAndExistingOilPlasticStaySeparate(GameTestHelper h) {
        var sheet = item("hdpe_sheet");
        var blue = new ItemStack(Items.DYE.pick(DyeColor.BLUE));
        var square = craft(h, E, sheet, E, sheet, blue, sheet, E, sheet, E);
        h.assertTrue(square.is(block("blue_hdpe_block").asItem()) && square.getCount() == 4, "Dye four sheets");
        var clear = craft(h, sheet, sheet, sheet, sheet, blue, sheet, sheet, sheet, sheet);
        h.assertTrue(clear.is(block("blue_clear_hdpe_block").asItem()) && clear.getCount() == 8, "Clear plastic");
        var rod = item("hdpe_rod");
        var fence = craft(h, square, rod, square, square, rod, square, E, E, E);
        h.assertTrue(fence.is(block("blue_hdpe_fence").asItem()) && fence.getCount() == 3, "Rod recipe");
        var white = item("white_hdpe_block");
        var mixed = craft(h, E, white, E, white, blue, item("dark_red_hdpe_block"), E, white, E);
        h.assertTrue(mixed.is(square.getItem()) && mixed.getCount() == 4, "Recolor a mixed set");
        h.assertTrue(craft(h, E, square, E, white, blue, white, E, white, E).isEmpty(), "Exclude destination");
        h.assertTrue(block("blue_plastic") != block("blue_hdpe_block"), "Legacy plastic survives");
        var pane = new ItemStack(Items.GLASS_PANE);
        var glow = new ItemStack(Items.GLOWSTONE_DUST);
        var lamps = craft(h, pane, sheet, pane, sheet, blue, sheet, glow, sheet, glow);
        h.assertTrue(lamps.is(block("blue_glow_panel").asItem()) && lamps.getCount() == 2, "Two lights");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void allColorsPaintAcrossTheirOwnShape(GameTestHelper h) {
        var unique = new HashSet<Block>();
        var extracts = new HashSet<Block>();
        Hdpe.forEachColor((block, tint) -> {
            h.assertTrue(unique.add(block) && block.asItem() != Items.AIR, "Distinct block item");
            var input = new ItemStack(block);
            var recipes = SlurryRecipes.candidates(Step.PAINTING, input);
            h.assertTrue(recipes.size() == 17, "Seventeen other colors for " + block + ", got " + recipes.size());
            for (var row : recipes) {
                h.assertTrue(row.result() != input.getItem() && row.accepts().test(input)
                        && Block.byItem(row.result()).getClass() == block.getClass(), "Shape preserved for " + row.id());
            }
            var recycle = SlurryRecipes.candidates(Step.EXTRACTING, input);
            h.assertTrue(recycle.size() <= 1, "No competing extraction");
            if (!recycle.isEmpty()) extracts.add(block);
        });
        h.assertTrue(unique.size() == 270 && extracts.size() == 216, "Complete palette and pigment recovery");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paintAndRecoverAqua(GameTestHelper h) {
        var label = Component.literal("Pool trim");
        var input = item("green_clear_hdpe_slab");
        input.set(DataComponents.CUSTOM_NAME, label);
        var active = JuganismProcessGameTests.place(h, Juganism.paintingMachine);
        insert(active.gauge(0), gas("pigment_aqua"), 32);
        active.setItem(active.getSlotsForFace(Direction.UP)[0], input);
        JuganismProcessGameTests.run(h, active, 200);
        var colored = active.getItem(active.getSlotsForFace(Direction.DOWN)[0]).copy();
        h.assertTrue(colored.is(block("aqua_clear_hdpe_slab").asItem()) && label.equals(colored.get(DataComponents.CUSTOM_NAME))
                && active.gauge(0).getAmount() == 0, "32 mB, same label");
        var extractor = JuganismProcessGameTests.place(h, Juganism.pigmentExtractor);
        extractor.setItem(extractor.getSlotsForFace(Direction.UP)[0], colored);
        JuganismProcessGameTests.run(h, extractor, 100);
        h.assertTrue(JuganismProcessGameTests.amount(extractor, 1) == 21
                && extractor.gauge(1).getResource().equals(gas("pigment_aqua")), "Recover 21 mB");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void slabsRecombineAndKeepWater(GameTestHelper h) {
        var slab = item("dark_red_glowing_hdpe_slab");
        var full = item("dark_red_glowing_hdpe_block");
        var result = craft(h, full, full, full, E, E, E, E, E, E);
        h.assertTrue(result.is(slab.getItem()) && result.getCount() == 6, "Six slabs");
        h.assertTrue(craft(h, slab, E, E, slab, E, E, E, E, E).is(full.getItem()), "Recombine slabs");
        var state = block("dark_red_glowing_hdpe_slab").defaultBlockState();
        h.assertTrue(state.setValue(BlockStateProperties.WATERLOGGED, true).getFluidState().is(Fluids.WATER)
                && state.getLightEmission() == 10, "Waterlogged glow slab");
        var drops = Block.getDrops(state.setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE), h.getLevel(),
                h.absolutePos(AT), null, null, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.stream().filter(s -> s.is(slab.getItem())).mapToInt(ItemStack::getCount).sum() == 2,
                "Both pieces returned");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void glowPanelsMountOnAllFaces(GameTestHelper h) {
        h.setBlock(AT, Blocks.STONE);
        var panel = block("pink_glow_panel");
        for (var face : Direction.values()) {
            var pos = AT.relative(face);
            var state = panel.defaultBlockState().setValue(BlockStateProperties.FACING, face);
            h.assertTrue(state.canSurvive(h.getLevel(), h.absolutePos(pos)) && state.getLightEmission() == 15, "Light " + face);
            h.setBlock(pos, state);
        }
        h.setBlock(AT, Blocks.AIR);
        for (var face : Direction.values()) h.assertTrue(h.getBlockState(AT.relative(face)).isAir(), "Loose panel " + face);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void enrichmentAndRoadTravel(GameTestHelper h) {
        var machine = JuganismPlantingGameTests.place(h, Station.CHAMBER, 0);
        machine.energy().setAmount(10_000);
        machine.setItem(0, item("lime_hdpe_block"));
        for (int i = 0; i < 200; i++) machine.tick(h.getLevel(), machine.getBlockState());
        var slick = machine.getItem(1);
        h.assertTrue(slick.is(block("lime_slick_hdpe_block").asItem())
                && block("lime_slick_hdpe_block").getFriction() == 0.98F, "Slick finish");
        var sand = new ItemStack(Items.SAND);
        var road = craft(h, sand, sand, sand, slick, slick, slick, sand, sand, sand);
        var block = block("lime_hdpe_road");
        h.assertTrue(road.is(block.asItem()) && road.getCount() == 3, "Road recipe");
        var stack = new ItemEntity(h.getLevel(), 0, 0, 0, sand);
        stack.setDeltaMovement(0, 0, 0);
        block.stepOn(h.getLevel(), h.absolutePos(AT), block.defaultBlockState(), stack);
        h.assertTrue(stack.getDeltaMovement().lengthSqr() == 0, "No idle drift");
        stack.setDeltaMovement(0, 0.3, -0.2);
        for (int i = 0; i < 50; i++) block.stepOn(h.getLevel(), h.absolutePos(AT), block.defaultBlockState(), stack);
        var motion = stack.getDeltaMovement();
        h.assertTrue(motion.y == 0.3 && motion.x == 0 && motion.z < -0.2 && motion.z >= -0.8001, "Bounded forward boost");
        h.succeed();
    }

    private static java.util.List<WorkshopBalloon> balloons(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(WorkshopBalloon.class, new AABB(h.absolutePos(AT)).inflate(6));
    }

    @GameTest(structure = ROOM)
    public void tiedBalloonRequiresSpaceAndKeepsItsColor(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var held = item("aqua_balloon").copyWithCount(3);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setShiftKeyDown(true);
        var pos = h.absolutePos(AT);
        h.setBlock(AT, Blocks.OAK_FENCE);
        h.setBlock(AT.above(), Blocks.TORCH);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var ctx = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        held.useOn(ctx);
        h.assertTrue(held.getCount() == 3 && balloons(h).isEmpty() && h.getBlockState(AT.above()).is(Blocks.TORCH),
                "Do not erase existing decorations");
        h.setBlock(AT.above(), Blocks.AIR);
        held.useOn(ctx);
        held.useOn(ctx);
        h.assertTrue(held.getCount() == 2 && balloons(h).size() == 1, "One string on a post");
        var balloon = balloons(h).getFirst();
        var registry = h.getLevel().registryAccess();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registry);
        balloon.saveWithoutId(output);
        var copy = new WorkshopBalloon(WorkshopBalloon.TYPE, h.getLevel());
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, registry, output.buildResult()));
        h.assertTrue(!copy.loose() && copy.getPickResult().is(held.getItem()), "Anchor and pigment survive saving");
        double y = balloon.getY();
        h.setBlock(AT, Blocks.AIR);
        // The level advances tickCount, which staggers support checks between balloons.
        h.runAfterDelay(14, () -> {
            h.assertTrue(balloon.loose() && balloon.getY() > y, "Released into the air");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void balloonLiftNeverLatchesTwiceOrLeavesGravityDisabled(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        player.setShiftKeyDown(true);
        var held = item("orange_balloon").copyWithCount(3);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        h.setBlock(AT.below(), Blocks.STONE);
        var cow = h.spawn(EntityTypes.COW, AT);
        var hand = InteractionHand.MAIN_HAND;
        held.getItem().interactLivingEntity(held, player, cow, hand);
        held.getItem().interactLivingEntity(held, player, cow, hand);
        h.assertTrue(held.getCount() == 2 && balloons(h).size() == 1, "Only one balloon per animal");
        var balloon = balloons(h).getFirst();
        balloon.tick();
        h.assertTrue(cow.getDeltaMovement().y > 0 && !cow.isNoGravity(), "Lift cattle without persistent NBT changes");
        balloon.hurtServer(h.getLevel(), player.damageSources().playerAttack(player), 1);
        h.assertTrue(balloon.isRemoved() && !cow.isNoGravity(), "Pop cleanly");
        var wolf = h.spawn(EntityTypes.WOLF, AT.east(2));
        wolf.tame(TestPlayers.survivor(h));
        held.getItem().interactLivingEntity(held, player, wolf, hand);
        h.assertTrue(held.getCount() == 2, "Leave other players' pets alone");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void craftPaintAndReleaseBalloons(GameTestHelper h) {
        var red = new ItemStack(Items.DYE.pick(DyeColor.RED));
        var made = craft(h, red, new ItemStack(Items.STRING), new ItemStack(Items.LEATHER), E, E, E, E, E, E);
        h.assertTrue(made.is(item("red_balloon").getItem()) && made.getCount() == 2, "Two balloons");
        var unit = JuganismProcessGameTests.place(h, Juganism.paintingMachine);
        insert(unit.gauge(0), gas("pigment_dark_red"), 256);
        unit.setItem(unit.getSlotsForFace(Direction.UP)[0], made);
        JuganismProcessGameTests.run(h, unit, 200);
        var painted = unit.getItem(unit.getSlotsForFace(Direction.DOWN)[0]);
        h.assertTrue(painted.is(item("dark_red_balloon").getItem()) && unit.gauge(0).getAmount() == 0, "256 mB per balloon");
        var player = TestPlayers.survivor(h);
        player.setPos(Vec3.atCenterOf(h.absolutePos(AT.above())));
        player.setItemInHand(InteractionHand.MAIN_HAND, painted.copy());
        painted.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(player.getMainHandItem().isEmpty() && balloons(h).size() == 1, "Release by hand");
        var loose = balloons(h).getFirst();
        h.setBlock(AT.above(4), Blocks.STONE);
        h.getLevel().setBlockAndUpdate(loose.blockPosition().above(), Blocks.STONE.defaultBlockState());
        for (int i = 0; i < 32 && !loose.isRemoved(); i++) loose.tick();
        h.assertTrue(loose.isRemoved(), "No buildup at the ceiling");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void obsidianTntGridWaterAndFuse(GameTestHelper h) {
        var o = new ItemStack(Items.OBSIDIAN);
        var tnt = new ItemStack(Items.TNT);
        var made = craft(h, o, o, o, tnt, tnt, tnt, o, o, o);
        h.assertTrue(made.is(item("obsidian_tnt").getItem()) && made.getCount() == 1, "Obsidian TNT");
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var block = (ObsidianTntBlock) block("obsidian_tnt");
        var state = block.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
        h.setBlock(AT, state);
        var player = TestPlayers.survivor(h);
        var fire = new ItemStack(Items.FIRE_CHARGE, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, fire);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        block.useItemOn(fire, state, world, pos, player, InteractionHand.MAIN_HAND, hit);
        var charges = world.getEntitiesOfClass(PrimedTnt.class, new AABB(pos).inflate(1));
        h.assertTrue(charges.size() == 1 && fire.getCount() == 1 && h.getBlockState(AT).is(Blocks.WATER),
                "Prime once and leave water");
        var charge = charges.getFirst();
        h.assertTrue(charge.getOwner() == player && charge.getFuse() == 100 && charge.getBlockState().is(block),
                "Primed entity retains owner and shape");
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
        charge.saveWithoutId(output);
        charge.discard();
        h.assertTrue(output.buildResult().getFloatOr("explosion_power", 0) == 12F, "Persist source strength");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void noObsidianTntIgnitionInsideClaim(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var owner = TestPlayers.survivor(h);
        var player = TestPlayers.survivor(h);
        var block = (ObsidianTntBlock) block("obsidian_tnt");
        var state = block.defaultBlockState();
        var registry = LandRegistry.get(world.getServer());
        var book = io.github.jimbozoomer.jugcraft.finance.Ledger.get(world.getServer()).book();
        var key = LandRegistry.keyOf(pos);
        var fire = new ItemStack(Items.FIRE_CHARGE);
        player.setItemInHand(InteractionHand.MAIN_HAND, fire);
        try {
            registry.assign(book, key, book.account(owner.getUUID(), "AdditionsClaim"), 0);
            h.setBlock(AT, state);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            block.useItemOn(fire, state, world, pos, player, InteractionHand.MAIN_HAND, hit);
            h.setBlock(AT.above(), Blocks.REDSTONE_BLOCK);
            h.assertTrue(fire.getCount() == 1 && h.getBlockState(AT).is(block)
                    && world.getEntitiesOfClass(PrimedTnt.class, new AABB(pos).inflate(1)).isEmpty(),
                    "Neither a stranger nor a redstone signal primes claimed TNT");
        } finally {
            registry.abandon(owner, book, key, true, 0);
        }
        h.setBlock(AT.above(), Blocks.AIR);
        h.setBlock(AT.above(), Blocks.REDSTONE_BLOCK);
        var charges = world.getEntitiesOfClass(PrimedTnt.class, new AABB(pos).inflate(1));
        h.assertTrue(charges.size() == 1 && h.getBlockState(AT).isAir(), "Signal works in open ground");
        charges.forEach(PrimedTnt::discard);
        h.succeed();
    }
}
