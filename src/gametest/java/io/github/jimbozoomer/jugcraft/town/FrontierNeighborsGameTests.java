package io.github.jimbozoomer.jugcraft.town;

import java.util.List;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class FrontierNeighborsGameTests {
    @GameTest
    public void multiblockPartsShareOneMasterAfterStructureTransforms(GameTestHelper h) {
        checkPropTransforms(h, "goblin_salvage_crawler", 2);
        checkPropTransforms(h, "goblin_heavy_recovery_crawler", 3);
        checkPropTransforms(h, "salvage_tun", 2);
        checkPropTransforms(h, "spliced_fluke_anchor", 2);
        checkPropTransforms(h, "rag_hammock", 2);
        checkPropTransforms(h, "sailcloth_privacy_screen", 1);
        h.succeed();
    }

    private static void checkPropTransforms(GameTestHelper h, String id, int width) {
        var prop = (MultiDecorationBlock) BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (Mirror mirror : Mirror.values()) {
                // A mirror swaps the columns. The front cell across from the old master becomes part zero.
                int sourceMasterPart = mirror == Mirror.NONE ? 0 : width - 1;
                var sourceMaster = prop.partPos(BlockPos.ZERO, facing, sourceMasterPart);
                for (Rotation rotation : Rotation.values()) {
                    var expectedMaster = StructureTemplate.transform(sourceMaster, mirror, rotation, BlockPos.ZERO);
                    for (int part = 0; part < prop.cells().length; part++) {
                        var sourceCell = prop.partPos(BlockPos.ZERO, facing, part);
                        var placedCell = StructureTemplate.transform(sourceCell, mirror, rotation, BlockPos.ZERO);
                        var state = prop.defaultBlockState().setValue(MultiDecorationBlock.FACING, facing)
                                .setValue(prop.partProperty(), part).mirror(mirror).rotate(rotation);
                        h.assertTrue(prop.masterPos(placedCell, state).equals(expectedMaster),
                                "Common " + id + " master for " + facing + ", " + mirror + ", " + rotation + ", part " + part);
                    }
                }
            }
        }
    }

    @GameTest
    public void frontierJigsawRecordsBuildOneValidStartPiece(GameTestHelper h) {
        var level = h.getLevel();
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        var random = chunks.randomState();
        var climate = random.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
        for (var id : List.of("woodland_bridgewright_lodge", "coastal_star_observatory")) {
            var holder = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Jugcraft.id(id)));
            var start = holder.value().generate(holder, level.dimension(), level.registryAccess(), generator,
                    generator.getBiomeSource(), climate, random, level.getStructureTemplateManager(), 7291351L,
                    ChunkPos.containing(h.absolutePos(BlockPos.ZERO)), 0, level, biome -> true);
            h.assertTrue(start.isValid() && start.getPieces().size() == 1,
                    id + " contributes its whole starting building when the chunk generator requests it");
        }
        h.succeed();
    }

    @GameTest
    public void reclaimTheEntireSalvageTun(GameTestHelper h) {
        var level = h.getLevel();
        var tun = (MultiDecorationBlock)BuiltInRegistries.BLOCK.getValue(Jugcraft.id("salvage_tun"));
        var master = h.absolutePos(new BlockPos(2,1,0));
        var facing = Direction.NORTH;
        var floor = master.below();
        var last = tun.partPos(master, facing, 7);
        var player = visitor(h);
        player.snapTo(Vec3.atBottomCenterOf(master.north(2)));
        player.setYRot(facing.getOpposite().toYRot());
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tun));
        level.setBlockAndUpdate(floor, Blocks.SPRUCE_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(last, Blocks.IRON_BLOCK.defaultBlockState());
        var place = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                Vec3.atCenterOf(floor).relative(Direction.UP,.5), Direction.UP, floor, false));
        player.getMainHandItem().useOn(place);
        h.assertTrue(!level.getBlockState(master).is(tun) && player.getMainHandItem().getCount() == 1,
                "A blocked cask cradle leaves the item and places no master");
        level.removeBlock(last, false);
        player.getMainHandItem().useOn(place);
        for (int part = 0; part < 8; part++) {
            var piece = level.getBlockState(tun.partPos(master, facing, part));
            h.assertTrue(piece.is(tun) && tun.part(piece) == part && piece.getValue(MissingCargoProps.CORRECTED),
                    "Crouch placement creates all eight cells with the corrected claim number");
        }
        h.assertTrue(player.getMainHandItem().isEmpty(), "One cask item placed");
        player.setShiftKeyDown(false);
        player.gameMode.destroyBlock(last);
        for (int part = 0; part < 8; part++) {
            h.assertTrue(level.isEmptyBlock(tun.partPos(master, facing, part)), "Removing a chock clears cell " + part);
        }
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(master).inflate(3), e -> e.getItem().is(tun.asItem()));
        h.assertTrue(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 1, "Only one tun drops");
        h.succeed();
    }

    @GameTest
    public void claimHatchPassesADroppedParcelUnderItsShelf(GameTestHelper h) {
        var level = h.getLevel();
        var hatch = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("split_claim_hatch"));
        var pos = h.absolutePos(new BlockPos(1,2,1));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(pos, hatch.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
            var forward = new Vec3(facing.getStepX(), 0, facing.getStepZ());
            var start = Vec3.atBottomCenterOf(pos).add(forward.scale(.7)).add(0, 5.5/16, 0);
            var travel = forward.scale(-1.4);
            var parcel = new ItemEntity(level, start.x, start.y, start.z, new ItemStack(Items.PAPER));
            parcel.move(MoverType.SELF, travel);
            h.assertTrue(parcel.position().distanceToSqr(start.add(travel)) < 1e-6, "Parcel passes through the " + facing + " hatch");
            var shelfHeight = start.add(0,5.5/16,0);
            parcel.setPos(shelfHeight);
            parcel.move(MoverType.SELF, travel);
            h.assertTrue(parcel.position().distanceToSqr(shelfHeight.add(travel)) > .1, "Countertop above the slot stays solid");
        }
        h.succeed();
    }

    @GameTest
    public void lampSignRailAndBraceFollowTheirSupports(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(1,1,1));
        var player = visitor(h);
        player.snapTo(Vec3.atBottomCenterOf(origin.north(2)));
        for (var id : List.of("hanging_key_sign","claim_tag_rail","riveted_knee_brace","patch_pane_lantern")) {
            var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
            var faces = id.equals("patch_pane_lantern") ? List.of(Direction.NORTH,Direction.DOWN) : List.of(Direction.NORTH);
            for (var face : faces) {
                var support = origin.relative(face.getOpposite());
                level.setBlockAndUpdate(support, Blocks.SPRUCE_PLANKS.defaultBlockState());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
                var hit = new BlockHitResult(Vec3.atCenterOf(support).relative(face,.5), face, support, false);
                player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                var state = level.getBlockState(origin);
                h.assertTrue(state.is(block) && state.canSurvive(level, origin), id + " attaches to the clicked " + face + " face");
                if (id.equals("patch_pane_lantern")) {
                    h.assertTrue(state.getValue(BlockStateProperties.HANGING) == (face == Direction.DOWN)
                            && state.getLightEmission() == 13, "Correct mounting and light at the service hatch");
                }
                level.removeBlock(support, false);
                h.assertTrue(level.isEmptyBlock(origin), id + " releases when its support is removed");
            }
        }
        h.succeed();
    }

    @GameTest
    public void shipwrightCanCutHullSlabsAndRefaceShopSigns(GameTestHelper h) {
        var hull = new ItemStack(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("salt_worn_hull_boards")));
        var cut = CraftingInput.of(3,1,List.of(hull.copy(),hull.copy(),hull.copy()));
        var level = h.getLevel();
        var slabs = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,cut,level).orElseThrow().value().assemble(cut);
        var slab = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("salt_worn_hull_slab"));
        h.assertTrue(slabs.is(slab.asItem()) && slabs.getCount() == 6,"Three hull boards cut into six matching slabs");
        var sign = new ItemStack(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("hanging_key_sign")));
        var emblems = List.of(Items.GLASS_BOTTLE,Items.IRON_INGOT,Items.STRING,Items.COPPER_INGOT);
        var faces = List.of("bottle","wrench","spool","key");
        for (int i=0; i<faces.size(); i++) {
            var grid = CraftingInput.of(2,1,List.of(sign,new ItemStack(emblems.get(i))));
            sign = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,level).orElseThrow().value().assemble(grid);
            var expected = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("hanging_"+faces.get(i)+"_sign"));
            h.assertTrue(sign.is(expected.asItem()) && sign.getCount()==1,"Reface one sign with the "+faces.get(i)+" emblem");
        }
        h.succeed();
    }

    @GameTest
    public void freightFittingsFollowTheirSupports(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(1,2,1));
        for (var id : List.of("fishing_float_curtain","snatch_block_hook","rag_signal_pennants")) {
            var fit=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id)).defaultBlockState();
            level.setBlockAndUpdate(pos.above(),Blocks.SPRUCE_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(pos,fit);
            h.assertTrue(fit.canSurvive(level,pos),id+" hangs under the joist");
            if (!id.equals("snatch_block_hook")) h.assertTrue(fit.getCollisionShape(level,pos).isEmpty(),id+" allows passage");
            level.removeBlock(pos.above(),false);
            h.assertTrue(level.isEmptyBlock(pos),id+" comes down with its joist");
        }
        var crate=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("item_crate"));
        for (Direction facing:Direction.Plane.HORIZONTAL) {
            var back=pos.relative(facing.getOpposite());
            level.setBlockAndUpdate(back,crate.defaultBlockState());
            var plate=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("freight_stencil_plate_fish")).defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
            level.setBlockAndUpdate(pos,plate);
            h.assertTrue(plate.canSurvive(level,pos),"Stencil fits the "+facing+" crate face");
            level.removeBlock(back,false);
            h.assertTrue(level.isEmptyBlock(pos),"Removing its crate releases the stencil");
        }
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/goblin_scrapwater_port_v3", skyAccess = true)
    public void scrapwaterPiersAndPilotExchangeConnectToTheSea(GameTestHelper h) {
        var level = h.getLevel();
        var pilot = resident(h,"pilot",49,28,10);
        var riveter = resident(h,"riveter",31,8,42);
        var trader = resident(h,"trader",67,8,43);
        var visitor = visitor(h);
        visitor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.COPPER_INGOT));
        for (var worker : List.of(riveter,pilot,trader)) talk(visitor,worker);
        h.assertTrue(visitor.getInventory().countItem(Items.FIREWORK_ROCKET)==3,"The quay and upper pilot complete the freight run");
        for (int z=40; z<=76; z++) {
            for (int x=47; x<=52; x++) {
                var at=h.absolutePos(new BlockPos(x,5,z));
                h.assertTrue(level.getFluidState(at).is(net.minecraft.tags.FluidTags.WATER)
                        && level.getFluidState(at.below()).is(net.minecraft.tags.FluidTags.WATER)
                        && level.isEmptyBlock(at.above()),"Boat channel is open at local " + x + ",5," + z);
            }
        }
        for (int x : List.of(31,67)) {
            var walker = h.spawnWithNoFreeWill(JugcraftTown.TOWNSFOLK,new Vec3(x+.5,8,40.5));
            walker.setOnGround(true);
            var destination=h.absolutePos(new BlockPos(x,14,30));
            var path=walker.getNavigation().createPath(destination,0);
            h.assertTrue(path!=null && path.canReach(),"Visitors can climb off the quay onto the high street");
            walker.discard();
        }
        for (int x : List.of(25,69)) {
            var walker = h.spawnWithNoFreeWill(JugcraftTown.TOWNSFOLK,new Vec3(x+.5,14,28.5));
            walker.setOnGround(true);
            var landing=h.absolutePos(new BlockPos(x,28,12));
            var path=walker.getNavigation().createPath(landing,0);
            h.assertTrue(path!=null && path.canReach(),"Both hillside stairs connect the three galleries");
            walker.discard();
        }
        var customer = h.spawnWithNoFreeWill(JugcraftTown.TOWNSFOLK, new Vec3(37.5,8,38.5));
        customer.setOnGround(true);
        for (var local : List.of(new BlockPos(35,8,34), new BlockPos(32,8,33))) {
            var at = h.absolutePos(local);
            h.assertTrue(level.getBlockState(at.below()).isFaceSturdy(level,at.below(),Direction.UP)
                    && level.getBlockState(at).getCollisionShape(level,at).isEmpty()
                    && level.getBlockState(at.above()).getCollisionShape(level,at.above()).isEmpty(),
                    "Dry floor and headroom at the counter " + local);
            var path = customer.getNavigation().createPath(at,0);
            h.assertTrue(path != null && path.canReach(), "Customer can walk from the quay to " + local);
        }
        customer.discard();
        for (int z : List.of(27,35)) {
            var foot=h.absolutePos(new BlockPos(34,8,z));
            var sleeve=level.getBlockState(foot);
            h.assertTrue(sleeve.is(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("rope_bound_pile_sleeve")))
                    && sleeve.isFaceSturdy(level,foot,Direction.UP)
                    && level.getBlockState(foot.above()).is(Blocks.STRIPPED_DARK_OAK_LOG),"Square piling bears the quay jamb");
        }
        int[][] visits={{31,8,59,27,8,60},{31,8,43,27,8,44},{67,8,53,72,8,53},
                {67,8,43,74,8,43},{56,21,22,49,21,19},{32,21,21,35,21,17},{48,28,13,46,28,8}};
        for (int[] stop:visits) {
            var walker=h.spawnWithNoFreeWill(JugcraftTown.TOWNSFOLK,new Vec3(stop[0]+.5,stop[1],stop[2]+.5));
            walker.setOnGround(true);
            var stopPos=new BlockPos(stop[3],stop[4],stop[5]);
            var path=walker.getNavigation().createPath(h.absolutePos(stopPos),0);
            h.assertTrue(path!=null && path.canReach(),"Walkable freight destination at "+stopPos);
            walker.discard();
        }
        h.succeed();
    }

    private static Entity resident(GameTestHelper h, String job, int x, int y, int z) {
        var at = h.absolutePos(new BlockPos(x, y, z));
        var actors = h.getLevel().getEntitiesOfClass(Entity.class, new AABB(at).inflate(.2),
                entity -> entity.entityTags().contains("jugcraft_frontier_" + job));
        h.assertTrue(actors.size() == 1, "Native template supplies exactly one " + job + " at " + at);
        return actors.getFirst();
    }

    private static ServerPlayer visitor(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        return player;
    }

    private static void talk(ServerPlayer player, Entity actor) {
        player.snapTo(actor.position().add(0, 0, 1.5));
        UseEntityCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, actor, null);
    }

    @GameTest(structure = "jugcraft:frontier/goblin_foundry_court_v2")
    public void freightWorkshopOpensSmithingAndStorageMenus(GameTestHelper h) {
        var player = visitor(h);
        openStation(player, h.absolutePos(new BlockPos(3, 1, 3)));
        h.assertTrue(player.containerMenu instanceof SmithingMenu, "The workshop smithing table opens");
        player.closeContainer();
        openStation(player, h.absolutePos(new BlockPos(2, 1, 2)));
        h.assertTrue(player.containerMenu instanceof ChestMenu, "The workshop storage barrel opens");
        player.closeContainer();
        h.succeed();
    }

    private static void openStation(ServerPlayer player, BlockPos station) {
        var center = Vec3.atCenterOf(station);
        player.snapTo(center.add(0, 0, 1));
        player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(center, Direction.SOUTH, station, false));
    }

    @GameTest(structure = "jugcraft:frontier/goblin_foundry_court_v2")
    public void overlappingPathsAndFarmlandLeaveFreightWorkersReachable(GameTestHelper h) {
        var level = h.getLevel();
        var pilot = resident(h, "pilot", 16, 1, 6);
        var riveter = resident(h, "riveter", 5, 1, 4);
        var trader = resident(h, "trader", 6, 1, 13);
        var path = pilot.blockPosition().above();
        var farmland = riveter.blockPosition();
        var traderPost = trader.position();
        level.setBlockAndUpdate(path, Blocks.DIRT_PATH.defaultBlockState());
        level.setBlockAndUpdate(farmland, Blocks.FARMLAND.defaultBlockState());
        for (var worker : List.of(pilot, riveter, trader)) {
            var before = worker.position();
            FrontierNeighbors.clearObstructedPost(level, worker);
            if (worker == trader) continue;
            h.assertTrue(worker.distanceToSqr(before) > 0 && worker.distanceToSqr(before) <= 33,
                    "An obstructed worker moves to a nearby post");
            var feet = worker.blockPosition();
            h.assertTrue(level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                            && level.noCollision(worker) && !level.containsAnyLiquid(worker.getBoundingBox()),
                    "Recovered worker has dry footing and standing room");
            var recovered = worker.position();
            FrontierNeighbors.clearObstructedPost(level, worker);
            h.assertTrue(worker.position().equals(recovered), "A second inspection leaves the recovered worker in place");
        }
        h.assertTrue(trader.position().equals(traderPost), "An unobstructed worker stays at its assigned post");
        h.assertTrue(level.getBlockState(path).is(Blocks.DIRT_PATH) && level.getBlockState(farmland).is(Blocks.FARMLAND),
                "Both neighboring builds are preserved");
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/goblin_foundry_court_v2")
    public void groundFreightRouteIsInhabitedAndRegisteredForExploration(GameTestHelper h) {
        var level = h.getLevel();
        var sets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        h.assertTrue(sets.containsKey(Jugcraft.id("goblin_freight_yard")), "Naturally discoverable goblin yard is registered");
        h.assertTrue(!sets.containsKey(Jugcraft.id("woodland_bridgewright_lodge"))
                && !sets.containsKey(Jugcraft.id("coastal_star_observatory")), "Elven study sites stay opt-in");
        var riveter = resident(h, "riveter", 5, 1, 4);
        var pilot = resident(h, "pilot", 16, 1, 6);
        var trader = resident(h, "trader", 6, 1, 13);
        var player = visitor(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COPPER_INGOT));
        talk(player, riveter);
        talk(player, pilot);
        talk(player, trader);
        h.assertTrue(player.getInventory().countItem(Items.FIREWORK_ROCKET) == 3, "The ground-only yard offers the full delivery");
        switch (FrontierNeighbors.shift(level.getOverworldClockTime())) {
            case 0 -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
                talk(player, riveter);
                h.assertTrue(player.getInventory().countItem(Items.IRON_CHAIN) == 2, "Morning chain-cutting is available");
            }
            case 1 -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RAW_COPPER, 4));
                talk(player, trader);
                h.assertTrue(player.getInventory().countItem(Items.LANTERN) == 1, "Afternoon lantern repairs are available");
            }
            case 2 -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAPER));
                talk(player, pilot);
                h.assertTrue(player.getInventory().countItem(Items.FEATHER) == 1, "Night-watch feather exchange is available");
            }
        }
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/goblin_stilt_quay_v2", skyAccess = true)
    public void freightPassesBetweenThreeWorkersAndReachableLiftStops(GameTestHelper h) {
        var ground = h.absolutePos(new BlockPos(16, 0, 9));
        var upper = h.absolutePos(new BlockPos(16, 19, 9));
        h.assertTrue(CounterweightLift.stops(h.getLevel(), ground, false).contains(upper), "Upper deck appears in the native lift directory");
        h.assertTrue(CounterweightLift.stops(h.getLevel(), upper, true).contains(ground), "Return lift reaches the grounded freight yard");
        var riveter = resident(h, "riveter", 5,1,4);
        var pilot = resident(h, "pilot", 17,20,7);
        var trader = resident(h, "trader", 6,1,13);
        var player = visitor(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COPPER_INGOT));
        talk(player, riveter);
        h.assertTrue(player.getMainHandItem().is(FrontierNeighbors.GAUGE), "Riveter delivers one paid gauge");
        player.snapTo(Vec3.atBottomCenterOf(ground.above()));
        h.assertTrue(CounterweightLift.rideTo(player,ground,upper), "Freight carrier can ride up");
        talk(player, pilot);
        h.assertTrue(player.getMainHandItem().is(FrontierNeighbors.CRATE), "Pilot exchanges gauge for sealed freight");
        player.snapTo(Vec3.atBottomCenterOf(upper.above()));
        h.assertTrue(CounterweightLift.rideTo(player,upper,ground), "Freight carrier can ride back");
        talk(player, trader);
        h.assertTrue(player.getInventory().countItem(Items.FIREWORK_ROCKET)==3 && player.getInventory().countItem(FrontierNeighbors.CRATE)==0,
                "Delivery consumes the crate and pays three rockets once");
        talk(player, trader);
        h.assertTrue(player.getInventory().countItem(Items.FIREWORK_ROCKET)==3, "Repeating hand-in cannot duplicate rewards");
        h.assertTrue(List.of(FrontierNeighbors.shift(0), FrontierNeighbors.shift(8000), FrontierNeighbors.shift(16000),
                FrontierNeighbors.shift(24000)).equals(List.of(0,1,2,0)), "Three watches tile the day");
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/goblin_foundry_court_v2")
    public void parkedCrawlerCanBeLitRecoveredAndReparked(GameTestHelper h) {
        var level = h.getLevel();
        var crawler = (MultiDecorationBlock) BuiltInRegistries.BLOCK.getValue(Jugcraft.id("goblin_heavy_recovery_crawler"));
        var master = BlockPos.betweenClosedStream(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(35, 4, 26)))
                .filter(pos -> level.getBlockState(pos).is(crawler) && crawler.part(level.getBlockState(pos)) == 0)
                .findFirst().orElseThrow().immutable();
        var facing = level.getBlockState(master).getValue(MultiDecorationBlock.FACING);
        // Choose the outside rear shoe so the visitor can reach it from the service aisle.
        var end = crawler.partPos(master, facing, 20);
        var player = visitor(h);
        player.snapTo(Vec3.atBottomCenterOf(end).add(0, 0, 1.5));
        boolean wasLit = level.getBlockState(master).getValue(MultiDecorationBlock.LIT);
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(end), Direction.SOUTH, end, false));
        for (int part = 0; part < crawler.cells().length; part++) {
            var pos = crawler.partPos(master, facing, part);
            var state = level.getBlockState(pos);
            h.assertTrue(state.is(crawler) && crawler.part(state) == part && crawler.masterPos(pos, state).equals(master)
                    && state.getValue(MultiDecorationBlock.LIT) != wasLit, "Complete working crawler part " + part);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        player.gameMode.destroyBlock(end);
        for (int part = 0; part < crawler.cells().length; part++)
            h.assertTrue(level.isEmptyBlock(crawler.partPos(master, facing, part)), "Removing track clears part " + part);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(master).inflate(5), e -> e.getItem().is(crawler.asItem()));
        h.assertTrue(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 1, "One reusable crawler drops");
        player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst().getItem().copy());
        drops.getFirst().discard();
        player.setYRot(facing.getOpposite().toYRot());
        var support = master.below();
        var place = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).relative(Direction.UP, .5), Direction.UP, support, false));
        var stackTop = crawler.partPos(master, facing, crawler.cells().length - 1);
        level.setBlockAndUpdate(stackTop, Blocks.IRON_BLOCK.defaultBlockState());
        player.getMainHandItem().useOn(place);
        h.assertTrue(!level.getBlockState(master).is(crawler) && player.getMainHandItem().getCount() == 1,
                "An obstruction at stack height prevents the whole placement and keeps the crawler item");
        level.removeBlock(stackTop, false);
        player.getMainHandItem().useOn(place);
        h.assertTrue(level.getBlockState(end).is(crawler) && player.getMainHandItem().isEmpty(),
                "The recovered item restores the far track on the yard floor");
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/goblin_stilt_quay_v2", skyAccess = true)
    public void visitorsCanClimbFromTheLiftCourtOntoTheHousingBridge(GameTestHelper h) {
        var walker = h.spawnWithNoFreeWill(JugcraftTown.TOWNSFOLK, new Vec3(16.5, 1, 9.5));
        walker.setOnGround(true);
        var bridge = h.absolutePos(new BlockPos(16, 7, 18));
        var path = walker.getNavigation().createPath(bridge, 0);
        h.assertTrue(path != null && path.canReach(), "Pedestrian path from the lower yard to the stilt-house bridge");
        walker.discard();
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/woodland_bridgewright_lodge")
    public void bridgewrightHasAHomeAndTradesOnlyForEnoughSoil(GameTestHelper h) {
        var worker = resident(h, "bridgewright", 5,1,6);
        var player = visitor(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ROOTED_DIRT, 2));
        talk(player, worker);
        h.assertTrue(player.getMainHandItem().getCount()==2, "An incomplete bundle stays with its owner");
        player.getMainHandItem().grow(1);
        talk(player, worker);
        h.assertTrue(player.getMainHandItem().is(Items.FLOWERING_AZALEA) || player.getMainHandItem().is(Items.CHERRY_SAPLING),
                "Three soils buy today's plantable graft");
        h.succeed();
    }

    @GameTest(structure = "jugcraft:frontier/coastal_star_observatory")
    public void coastalSurveySetsANavigableReturnBearing(GameTestHelper h) {
        var worker = resident(h, "star_reader",11,1,6);
        var player = visitor(h);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.COMPASS));
        talk(player,worker);
        var compass = player.getMainHandItem();
        var track = compass.get(DataComponents.LODESTONE_TRACKER);
        h.assertTrue(compass.is(Items.COMPASS) && track!=null && track.target().orElseThrow().pos().equals(worker.blockPosition()),
                "Surveyor binds the compass to this particular observatory");
        player.setShiftKeyDown(true);
        talk(player, worker);
        h.assertTrue(player.getMainHandItem() == compass && track.equals(compass.get(DataComponents.LODESTONE_TRACKER)),
                "An unbuilt harbour consumes no compass and preserves its existing bearing");
        h.succeed();
    }
}
