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

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import static io.github.jimbozoomer.jugcraft.juganism.JumpMenu.*;

public final class JuganismJumpGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static ItemStack part(String name) {
        return BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)).getDefaultInstance();
    }

    private record Trip(ServerPlayer actor, ServerLevel world, ItemStack remote, JumpMenu menu, int dim) {
        void send(int op, int value, BlockPos p, boolean surface) {
            menu.handle(actor, new Action(menu.containerId, op, value, p.getX(), p.getY(), p.getZ(), surface));
        }
        void send(int op, int value) { send(op, value, BlockPos.ZERO, false); }
        void close() { menu.removed(actor); }
    }

    private static Trip open(ServerPlayer actor, ItemStack remote) {
        actor.setItemInHand(InteractionHand.OFF_HAND, remote);
        var menu = new JumpMenu(9, actor.getInventory(), 2);
        actor.containerMenu = menu;
        var level = actor.level();
        return new Trip(actor, level, remote, menu, TeleporterMenu.ordered(level.getServer().levelKeys()).indexOf(level.dimension()));
    }

    private static Trip setup(GameTestHelper h) {
        var actor = TestPlayers.survivor(h);
        actor.snapTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 3, 1))));
        var remote = new ItemStack(Juganism.quantumPortableTeleporter);
        Chargeable.setEnergy(remote, 1_000_000_000);
        return open(actor, remote);
    }

    @GameTest(structure = ROOM)
    public void upgradeAndCharge(GameTestHelper h) {
        var world = h.getLevel();
        var remote = new ItemStack(Juganism.portableTeleporter);
        remote.set(Juganism.teleporterFrequency, 15);
        remote.set(DataComponents.CUSTOM_NAME, Component.literal("Home"));
        Chargeable.charge(remote, 12345);
        var input = CraftingInput.of(3, 3, List.of(part("antimatter_pellet"), part("ultimate_circuit"),
                part("antimatter_pellet"), part("teleportation_core"), remote, part("teleportation_core"),
                part("atomic_alloy"), part("quantum_entangloporter"), part("atomic_alloy")));
        var recipe = world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, world);
        if (!JugcraftConfig.isFeatureEnabled("uranium")) {
            h.assertTrue(recipe.isEmpty(), "No recipe without antimatter");
            h.succeed();
            return;
        }
        var upgraded = recipe.orElseThrow().value().assemble(input);
        h.assertTrue(upgraded.is(Juganism.quantumPortableTeleporter) && Chargeable.energy(upgraded) == 12345
                && upgraded.get(Juganism.teleporterFrequency) == 15 && upgraded.getHoverName().getString().equals("Home"),
                "Upgrade keeps channel, name and JE");
        h.assertTrue(Chargeable.capacity(upgraded) == 1_000_000_000
                && Chargeable.charge(upgraded, Long.MAX_VALUE) == 5_000_000, "Fixed reservoir and intake");
        remote.set(JugcraftTools.CAPACITY, 1);
        h.assertTrue(!recipe.get().value().matches(input, world), "Remove modules first");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void privateGateAndReceipt(GameTestHelper h) {
        var r = setup(h);
        var base = h.absolutePos(new BlockPos(7, 2, 7));
        var gate = JuganismTeleporterGameTests.build(r.world, base, Direction.EAST, r.actor);
        gate.tune(11);
        r.send(GATE, 10);
        h.assertTrue(r.menu.state() == State.EMPTY, "Missing frequency");
        var stranger = setup(h);
        stranger.send(GATE, 11);
        h.assertTrue(stranger.menu.state() == State.EMPTY && !stranger.menu.listed(11), "Private frequency");
        r.send(GATE, 11);
        h.assertTrue(r.menu.state() == State.READY && r.menu.cost(GATE) == 10_000_000, "Gate quote " + r.menu.state());
        int old = r.menu.token();
        gate.tune(12);
        r.send(JUMP, old);
        h.assertTrue(r.menu.state() == State.CHANGED && Chargeable.energy(r.remote) == 1_000_000_000, "Route changed");
        r.send(GATE, 12);
        r.send(JUMP, old);
        h.assertTrue(!r.actor.blockPosition().equals(base.above()), "Stale confirmation");
        int fresh = r.menu.token();
        r.send(JUMP, fresh);
        r.send(JUMP, fresh);
        h.assertTrue(Chargeable.energy(r.remote) == 990_000_000 && r.actor.blockPosition().equals(base.above())
                && r.remote.get(Juganism.jumpMemory).channel() == 12, "One payment and saved channel");
        stranger.close();
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void checkedCoordinatesAndLast(GameTestHelper h) {
        var r = setup(h);
        var p = h.absolutePos(new BlockPos(5, 45, 5));
        r.world.setBlockAndUpdate(p.below(), Blocks.STONE.defaultBlockState());
        try {
            r.send(COORDS, r.dim, p, false);
            r.menu.broadcastChanges();
            h.assertTrue(r.menu.state() == State.READY && r.menu.at().equals(p) && r.menu.seconds() == 10,
                    "Safe place " + r.menu.state() + " at " + r.menu.at());
            h.assertTrue(Chargeable.energy(r.remote) == 1_000_000_000, "Free check");
            r.send(JUMP, r.menu.token());
            h.assertTrue(r.actor.blockPosition().equals(p) && Chargeable.energy(r.remote) == 500_000_000
                    && r.menu.search == null, "Coordinates cost half, ticket released");
            io.github.jimbozoomer.jugcraft.concordance.RateGate.forget(r.actor.getUUID());
            r.actor.setPortalCooldown(0);
            var next = open(r.actor, r.remote);
            h.assertTrue(next.menu.lastPosition().equals(p) && next.menu.lastDimension() == r.dim, "Last destination");
            next.send(LAST, 0);
            next.menu.broadcastChanges();
            h.assertTrue(next.menu.state() == State.READY, "Last checks again");
            r.world.setBlockAndUpdate(p.above(), Blocks.GLASS.defaultBlockState());
            next.send(JUMP, next.menu.token());
            h.assertTrue(next.menu.state() == State.CHANGED && Chargeable.energy(r.remote) == 500_000_000
                    && next.menu.search == null, "Changed headroom, no cost");
            next.close();
        } finally {
            r.close();
            r.world.removeBlock(p.above(), false);
            r.world.removeBlock(p.below(), false);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void terrainSearchAndBounds(GameTestHelper h) {
        var r = setup(h);
        var p = h.absolutePos(new BlockPos(4, 45, 4));
        var level = r.world;
        try {
            h.assertTrue(!JumpLanding.inside(level, new BlockPos(Integer.MAX_VALUE, 56, Integer.MIN_VALUE))
                    && !JumpLanding.inside(level, p.atY(Integer.MAX_VALUE)), "Invalid coordinates");
            level.setBlockAndUpdate(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
            h.assertTrue(!JumpLanding.safe(r.actor, level, p, false), "Hot floor");
            // The test arena roof is also safe ground. Block the three other equally near columns.
            for (var side : List.of(Direction.WEST, Direction.NORTH, Direction.SOUTH))
                level.setBlockAndUpdate(p.relative(side).below(), Blocks.MAGMA_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(p.east().below(), Blocks.STONE.defaultBlockState());
            r.send(COORDS, r.dim, p, true);
            r.menu.broadcastChanges();
            h.assertTrue(r.menu.at().equals(p.east()), "Nearby dry surface " + r.menu.at() + " " + r.menu.state());
            var held = r.menu.search;
            r.actor.setItemInHand(InteractionHand.OFF_HAND, r.remote.copy());
            r.send(JUMP, r.menu.token());
            r.menu.broadcastChanges();
            h.assertTrue(!held.live() && Chargeable.energy(r.remote) == 1_000_000_000, "Swapped item invalidates ticket");
        } finally {
            r.close();
            level.removeBlock(p.below(), false);
            for (var side : Direction.Plane.HORIZONTAL) level.removeBlock(p.relative(side).below(), false);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void revokedLandingAndPayment(GameTestHelper h) {
        var r = setup(h);
        var level = r.world;
        var pos = h.absolutePos(new BlockPos(6, 51, 7));
        var land = io.github.jimbozoomer.jugcraft.finance.LandRegistry.get(level.getServer());
        var key = io.github.jimbozoomer.jugcraft.finance.LandRegistry.keyOf(pos);
        var book = io.github.jimbozoomer.jugcraft.finance.Ledger.get(level.getServer()).book();
        var other = TestPlayers.mock(h);
        boolean assigned = false;
        try {
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            Chargeable.setEnergy(r.remote, 500_000_000);
            r.send(COORDS, r.dim, pos, false);
            r.menu.broadcastChanges();
            h.assertTrue(r.menu.at().equals(pos) && r.menu.state() == State.READY, "Quoted exact fare");
            int quote = r.menu.token();
            Chargeable.drain(r.remote, 1);
            r.send(JUMP, quote);
            h.assertTrue(r.menu.state() == State.POWER && Chargeable.energy(r.remote) == 499_999_999, "Recheck battery");
            Chargeable.charge(r.remote, 1);
            land.assign(book, key, book.account(other.getUUID(), "JumpPlots"), 0);
            assigned = true;
            r.send(JUMP, quote);
            h.assertTrue(r.menu.state() == State.CHANGED && Chargeable.energy(r.remote) == 500_000_000
                    && !r.actor.blockPosition().equals(pos) && r.menu.search == null, "Recheck claims and release");
        } finally {
            r.close();
            level.removeBlock(pos.below(), false);
            if (assigned) land.abandon(other, book, key, true, 0);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void travelPolicyAndHeightLimits(GameTestHelper h) {
        var r = setup(h);
        String previous = JugcraftConfig.textOption("juganism.quantum_travel");
        try {
            r.send(COORDS, r.dim, new BlockPos(2, Integer.MIN_VALUE, 2), false);
            h.assertTrue(r.menu.search == null && r.menu.state() == State.HEIGHT, "Reject height before ticket");
            r.send(COORDS, r.dim, new BlockPos(Integer.MAX_VALUE, 72, 2), true);
            h.assertTrue(r.menu.search == null && r.menu.state() == State.BORDER, "Reject border before ticket");
            JugcraftConfig.setTextOption("juganism.quantum_travel", "gates");
            r.send(RANDOM, 0);
            h.assertTrue(r.menu.state() == State.DISABLED && JumpLanding.allowed(r.world, r.world, true),
                    "Frequency-only server");
            JugcraftConfig.setTextOption("juganism.quantum_travel", "off");
            h.assertTrue(!JumpLanding.allowed(r.world, r.world, true), "Blocked server");
            h.assertTrue(Chargeable.energy(r.remote) == 1_000_000_000, "Never pay for a refusal");
        } finally { r.close(); JugcraftConfig.setTextOption("juganism.quantum_travel", previous); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void ticketLimitsAndRandomDistance(GameTestHelper h) {
        var a = setup(h);
        var b = setup(h);
        var c = setup(h);
        try {
            a.send(RANDOM, 0);
            var search = a.menu.search;
            var distance = search.requested.distSqr(a.actor.blockPosition());
            h.assertTrue(distance >= 999 * 999 && distance <= 8001 * 8001 && a.menu.cost(RANDOM) == 250_000_000,
                    "Random radius and fare");
            b.send(COORDS, b.dim, a.actor.blockPosition(), false);
            c.send(COORDS, c.dim, a.actor.blockPosition(), false);
            h.assertTrue(b.menu.search != null && c.menu.state() == State.BUSY, "Global cap of two");
            a.send(CANCEL, 0);
            a.send(RANDOM, 0);
            h.assertTrue(a.menu.state() == State.WAIT && !search.live() && Chargeable.energy(a.remote) == 1_000_000_000,
                    "Cancelled search free, cooldown retained");
        } finally { a.close(); b.close(); c.close(); }
        h.succeed();
    }
}
