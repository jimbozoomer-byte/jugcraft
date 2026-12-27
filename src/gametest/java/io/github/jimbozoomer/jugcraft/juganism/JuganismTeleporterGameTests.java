package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class JuganismTeleporterGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    static TeleporterEntity build(ServerLevel level, BlockPos foot, Direction side, ServerPlayer owner) {
        for (int y = 0; y <= 3; y++) {
            for (int offset = -1; offset <= 1; offset++) {
                var pos = foot.above(y).relative(side, offset);
                var block = offset != 0 || y == 3 ? Juganism.teleporterFrame : y == 0 ? Juganism.teleporter : Blocks.AIR;
                level.setBlockAndUpdate(pos, block.defaultBlockState());
            }
        }
        var gate = (TeleporterEntity)level.getBlockEntity(foot);
        if (!gate.assign(owner)) throw new AssertionError("Cannot claim teleporter");
        return gate;
    }

    static void stand(ServerPlayer player, BlockPos foot) {
        player.snapTo(Vec3.atBottomCenterOf(foot.above()));
        player.setOnGround(true);
    }

    @GameTest(structure = ROOM)
    public void poweredWalkThroughAndArrivalLatch(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var from = h.absolutePos(new BlockPos(3, 2, 3));
        var to = from.east(5);
        var src = build(world, from, Direction.EAST, player);
        var dst = build(world, to, Direction.SOUTH, player);
        h.assertTrue(src.frame() == Direction.Axis.X && dst.frame() == Direction.Axis.Z, "Both frame axes");
        stand(player, from);
        src.energy().setAmount(1049);
        dst.energy().setAmount(5000);
        src.showPortal(world);
        h.assertFalse(world.getBlockState(from).getValue(LIT), "Unpaid portal stays dark");
        TeleporterEntity.checkFoot(player);
        h.assertTrue(player.blockPosition().equals(from.above()) && src.energy().getAmount() == 1049, "No partial payment");
        src.energy().setAmount(1100);
        src.showPortal(world);
        h.assertTrue(world.getBlockState(from).getValue(LIT), "Funded portal is visible");
        player.setShiftKeyDown(true);
        TeleporterEntity.checkFoot(player);
        h.assertTrue(player.blockPosition().equals(from.above()), "Sneaking lets you work on the gate");
        player.setShiftKeyDown(false);
        TeleporterEntity.checkFoot(player);
        h.assertTrue(player.blockPosition().equals(to.above()) && src.energy().getAmount() == 50, "Pay once at source");
        player.setPortalCooldown(0);
        player.setOnGround(true);
        TeleporterEntity.checkFoot(player);
        h.assertTrue(player.blockPosition().equals(to.above()) && dst.energy().getAmount() == 5000, "No return loop");
        stand(player, to.east());
        TeleporterEntity.checkFoot(player);
        stand(player, to);
        TeleporterEntity.checkFoot(player);
        h.assertTrue(player.blockPosition().equals(from.above()) && dst.energy().getAmount() == 3950, "Return after stepping off");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void routeRechecksBothFramesAndOwner(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var stranger = TestPlayers.survivor(h);
        var from = h.absolutePos(new BlockPos(3, 2, 3));
        var to = from.east(5);
        var src = build(world, from, Direction.EAST, player);
        var dst = build(world, to, Direction.EAST, player);
        stand(player, from);
        stand(stranger, from);
        src.energy().setAmount(20_000);
        var quote = src.route();
        h.assertTrue(quote != null && quote.cost() == 1050, "Exact JE quote");
        h.assertFalse(src.assign(stranger) || src.allows(stranger), "Private owner");
        h.assertTrue(TeleporterEntity.nearest(world, from, stranger.getUUID(), 0, null) == null, "Private destination");
        dst.tune(1);
        h.assertFalse(TeleporterEntity.travel(player, src, ItemStack.EMPTY, quote), "Stale frequency");
        dst.tune(0);
        world.setBlockAndUpdate(to.above(2), Blocks.GLASS.defaultBlockState());
        h.assertFalse(TeleporterEntity.travel(player, src, ItemStack.EMPTY, quote), "Blocked headroom");
        world.setBlockAndUpdate(to.above(2), Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(from.west().above(3), Blocks.AIR.defaultBlockState());
        h.assertFalse(TeleporterEntity.travel(player, src, ItemStack.EMPTY, quote), "Missing corner");
        h.assertTrue(src.energy().getAmount() == 20_000 && player.blockPosition().equals(from.above()), "No charge on failure");
        world.setBlockAndUpdate(from.west().above(3), Juganism.teleporterFrame.defaultBlockState());
        world.setBlockAndUpdate(to, Blocks.AIR.defaultBlockState());
        h.assertTrue(src.route() == null, "Removed controller no longer accessible");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void portalMenuAndPortableTravel(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var from = h.absolutePos(new BlockPos(3, 2, 3));
        var gate = build(world, from, Direction.EAST, player);
        stand(player, from);
        var config = (TeleporterMenu)gate.createMenu(1, player.getInventory(), player);
        h.assertTrue(config.clickMenuButton(player, TeleporterMenu.PREVIOUS) && config.frequency() == 15, "Frequency wraps");
        stand(player, from.east(12));
        h.assertFalse(config.clickMenuButton(player, TeleporterMenu.NEXT), "Distant menu cannot retune");
        stand(player, from.east(5));
        var remote = new ItemStack(Juganism.portableTeleporter);
        Chargeable.charge(remote, 1300);
        player.setItemInHand(InteractionHand.OFF_HAND, remote);
        var menu = new TeleporterMenu(2, player.getInventory(), null, 2);
        h.assertTrue(menu.status() == TeleporterMenu.Status.WAITING, "No gate here");
        h.assertTrue(menu.clickMenuButton(player, TeleporterMenu.PREVIOUS), "Can adjust remote");
        h.assertTrue(menu.status() == TeleporterMenu.Status.READY && menu.destination().equals(from) && menu.fare() == 1051,
                "Show portable destination and cost " + menu.status() + " at " + menu.destination() + " vs " + from
                        + " cost=" + menu.fare() + " power=" + menu.energy() + " channel=" + menu.frequency()
                        + " target=" + gate.frequency() + " owner=" + player.blockPosition());
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        h.assertFalse(menu.clickMenuButton(player, TeleporterMenu.TRAVEL), "Removing remote cancels the quote");
        player.setItemInHand(InteractionHand.OFF_HAND, remote);
        h.assertTrue(menu.clickMenuButton(player, TeleporterMenu.TRAVEL), "Portable travel");
        h.assertTrue(player.blockPosition().equals(from.above()) && Chargeable.energy(remote) == 249, "Handheld pays for trip");
        var surface = new BlockPos(800, 64, -160);
        var underworld = new BlockPos(100, 64, -20);
        h.assertTrue(TeleporterEntity.price(TeleporterEntity.distanceSquared(surface, 1, underworld, 8), true)
                == 11_000, "Cross-dimension surcharge at a matching Nether portal");
        h.assertTrue(TeleporterEntity.price(TeleporterEntity.distanceSquared(underworld, 8, surface.east(80), 1), true)
                == 11_100, "Price uses the Nether scale in either direction");
        h.succeed();
    }

    private static ItemStack part(String name) {
        return BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)).getDefaultInstance();
    }

    @GameTest(structure = ROOM)
    public void craftingKeepsTabletCharge(GameTestHelper h) {
        var world = h.getLevel();
        var tablet = part("energy_tablet");
        Chargeable.charge(tablet, 1234);
        var empty = ItemStack.EMPTY;
        var input = CraftingInput.of(3, 3, List.of(empty, tablet, empty, part("basic_circuit"),
                part("teleportation_core"), part("basic_circuit"), empty, tablet.copy(), empty));
        var recipe = world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, world).orElseThrow().value();
        var result = recipe.assemble(input);
        h.assertTrue(result.is(Juganism.portableTeleporter) && Chargeable.energy(result) == 2468, "Keep JE in both tablets");
        h.succeed();
    }
}
