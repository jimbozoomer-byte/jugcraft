package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

public final class GripHareGameTests {
    private static final String ARENA = "jugcraft-test:arms_arena";

    private static GripHare hare(ServerLevel w, BlockPos at) {
        var hare = DriftCrew.HARE.create(w, EntitySpawnReason.EVENT);
        hare.snapTo(Vec3.atBottomCenterOf(at), 0, 0);
        hare.setOnGround(true);
        if (!w.addFreshEntity(hare)) throw new AssertionError("Could not add Grip Hare");
        return hare;
    }

    private static ServerPlayer keeper(GameTestHelper h, BlockPos at) {
        var p = TestPlayers.survivor(h);
        p.teleportTo(h.getLevel(), at.getX()+.5, at.getY(), at.getZ()+2.0, Set.of(), 180, 20, true);
        return p;
    }

    private static GripHare restore(ServerLevel w, GripHare hare) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, w.registryAccess());
        hare.saveWithoutId(out);
        var fresh = DriftCrew.HARE.create(w, EntitySpawnReason.LOAD);
        fresh.load(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), out.buildResult()));
        return fresh;
    }

    @GameTest(structure=ARENA)
    public void oldGlasshouseGainsJustOnePairOnClearLedges(GameTestHelper h) {
        var w = h.getLevel();
        var north = h.absolutePos(new BlockPos(5, 2, 3));
        var center = north.offset(-61, -4, 47);
        var south = DriftCrew.hareLedge(center, true);
        var ledger = GuildLedger.of(w);
        String key = "drift_harbor/" + center.asLong();
        ledger.set(key, 15);
        for (boolean second : new boolean[]{false, true}) {
            var feet = DriftCrew.hareLedge(center, second);
            var d = feet.subtract(center);
            var deck = DriftHarbor.material(center, d.getX(), d.getY()-1, d.getZ());
            h.assertTrue(deck != null && deck.is(DriftBelt.DECK)
                    && DriftHarbor.material(center, d.getX(), d.getY(), d.getZ()) == null,
                    "Real glasshouse profile gives a clear walkplate at " + d);
            w.setBlockAndUpdate(feet.below(), deck);
        }
        var belt = w.getServer().getLevel(Spaceflight.BELT);
        if (belt != null) {
            var c = DriftHarbor.center(belt.getSeed(), new BlockPos(-3200, 0, 2100));
            for (boolean other : new boolean[]{false, true}) {
                var feet = DriftCrew.hareLedge(c, other);
                belt.getChunkAt(feet);
                h.assertTrue(belt.isEmptyBlock(feet) && belt.getBlockState(feet.below()).is(DriftBelt.DECK),
                        "Generated Belt berth " + feet + " has a floor and headroom");
            }
        }
        w.setBlockAndUpdate(south, Blocks.STONE.defaultBlockState());
        var pen = new AABB(north).expandTowards(0, 0, 8);
        h.succeedWhen(() -> {
            h.assertTrue(w.isPositionEntityTicking(north) && w.isPositionEntityTicking(south)
                    && w.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(north).pack())
                    && w.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(south).pack()), "Wait for entities");
            DriftCrew.settle(w, center);
            h.assertTrue(ledger.flags(key) == 31 && w.getEntitiesOfClass(GripHare.class, pen).size() == 1,
                    "Only the free ledge settles. Flags " + ledger.flags(key));
            w.setBlockAndUpdate(south, Blocks.AIR.defaultBlockState());
            DriftCrew.settle(w, center);
            var pair = w.getEntitiesOfClass(GripHare.class, pen);
            h.assertTrue(pair.size() == 2 && ledger.flags(key) == 63, "Both new berths and four prior occupants recorded");
            pair.getFirst().discard();
            DriftCrew.settle(w, center);
            h.assertTrue(w.getEntitiesOfClass(GripHare.class, pen).size() == 1, "No replacement livestock on a return visit");
        });
    }

    @GameTest(structure=ARENA, maxTicks=95)
    public void gripsTwoBlockShelfAndRestsWithoutSteppingIntoVoid(GameTestHelper h) {
        var w = h.getLevel();
        var at = h.absolutePos(new BlockPos(5, 3, 5));
        var ledge = at.east();
        w.setBlockAndUpdate(at.below(), DriftBelt.DECK.defaultBlockState());
        w.setBlockAndUpdate(ledge, DriftBelt.BRECCIA.defaultBlockState());
        w.setBlockAndUpdate(ledge.above(), DriftBelt.BRECCIA.defaultBlockState());
        var hare = hare(w, at);
        hare.move(MoverType.SELF, new Vec3(-.8, 0, 0));
        h.assertTrue(hare.blockPosition().equals(at), "Open gap stops a ground step");
        var hatch = at.west().below();
        w.setBlockAndUpdate(hatch, Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        hare.move(MoverType.SELF, new Vec3(-.8, 0, 0));
        h.assertTrue(hare.blockPosition().equals(at), "An upright hatch does not support a step into empty space");
        boolean[] climbed = {false};
        h.succeedWhen(() -> {
            climbed[0] |= hare.grip();
            h.assertTrue(climbed[0] && hare.resting() && !hare.grip() && hare.blockPosition().equals(ledge.above(2)),
                    "Cling, climb, settle at the top. Position " + hare.position() + " grip " + hare.grip()
                            + " resting " + hare.resting());
        });
    }

    @GameTest(structure=ARENA)
    public void brushPaysOncePerVisibleCoatAcrossReload(GameTestHelper h) {
        var w = h.getLevel();
        var at = h.absolutePos(new BlockPos(4, 2, 4));
        var first = keeper(h, at);
        var second = keeper(h, at);
        var hare = hare(w, at);
        var brush = new ItemStack(Items.BRUSH);
        var spare = new ItemStack(Items.BRUSH);
        first.setItemInHand(MAIN_HAND, brush);
        second.setItemInHand(MAIN_HAND, spare);
        long due = w.getServer().overworld().getGameTime() + GripHare.REGROW_TICKS;
        h.assertTrue(hare.fleeced() && hare.isFood(new ItemStack(DriftBelt.ROOT))
                && !hare.isFood(new ItemStack(Items.CARROT)), "An adult with a visible winter coat eats Tether Root");
        hare.mobInteract(first, MAIN_HAND);
        hare.mobInteract(second, MAIN_HAND);
        h.assertTrue(!hare.fleeced() && first.getInventory().countItem(DriftBelt.DOWN) == 1
                && second.getInventory().countItem(DriftBelt.DOWN) == 0
                && brush.getDamageValue() == 1 && spare.getDamageValue() == 0, "One brush stroke, one tuft, one wear");
        var loaded = restore(w, hare);
        loaded.updateCoat(due - 1);
        h.assertTrue(!loaded.fleeced(), "The cooldown survives save and load");
        loaded.updateCoat(due);
        h.assertTrue(loaded.fleeced(), "The adult grew fresh down");
        loaded.mobInteract(second, MAIN_HAND);
        h.assertTrue(second.getInventory().countItem(DriftBelt.DOWN) == 1 && !loaded.fleeced(), "A second harvest");
        var kit = hare.getBreedOffspring(w, loaded);
        kit.setBaby(true);
        kit.snapTo(Vec3.atBottomCenterOf(at));
        kit.mobInteract(second, MAIN_HAND);
        h.assertTrue(!kit.fleeced() && spare.getDamageValue() == 1
                && second.getInventory().countItem(DriftBelt.DOWN) == 1, "A kit has no loose coat");
        h.succeed();
    }

    private static void release(ServerPlayer p, BlockPos floor, boolean sneak) {
        p.setShiftKeyDown(sneak);
        try {
            var hit = new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false);
            var ctx = new UseOnContext(p, MAIN_HAND, hit);
            DriftCrew.NEST.useOn(ctx);
        } finally { p.setShiftKeyDown(false); }
    }

    @GameTest(structure=ARENA)
    public void onlyBreederCanCarryAndReleaseOneRealKit(GameTestHelper h) {
        var w = h.getLevel();
        var at = h.absolutePos(new BlockPos(6, 2, 6));
        var home = at.west();
        for (int x=-2; x<=2; x++) w.setBlockAndUpdate(at.offset(x,-1,0), DriftBelt.DECK.defaultBlockState());
        var owner = keeper(h, at);
        var guest = keeper(h, at);
        var a = hare(w, at);
        var b = hare(w, at.east());
        owner.setItemInHand(MAIN_HAND, new ItemStack(DriftBelt.ROOT, 2));
        a.mobInteract(owner, MAIN_HAND);
        b.mobInteract(owner, MAIN_HAND);
        h.assertTrue(owner.getMainHandItem().isEmpty() && a.isInLove() && b.isInLove(), "Two roots feed two adults");
        a.spawnChildFromBreeding(w, b);
        var born = w.getEntitiesOfClass(GripHare.class, new AABB(at).inflate(2), GripHare::isBaby);
        h.assertTrue(born.size() == 1 && born.getFirst().bredBy(owner), "Breeding records an eligible kit");
        var kit = born.getFirst();
        kit.setOnGround(true);
        kit.setAge(-217);
        kit.setHealth(5);
        kit.setCustomName(Component.literal("Otter"));
        h.assertTrue(restore(w, kit).bredBy(owner), "The breeder persists through a save");
        var nest = new ItemStack(DriftCrew.NEST);
        guest.setItemInHand(MAIN_HAND, nest);
        kit.mobInteract(guest, MAIN_HAND);
        h.assertTrue(kit.isAlive() && GripNest.receipt(nest) == null, "A bystander cannot take another breeder's kit");
        guest.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        owner.setItemInHand(MAIN_HAND, nest);
        a.mobInteract(owner, MAIN_HAND);
        h.assertTrue(a.isAlive() && GripNest.receipt(nest) == null, "Adults stay in the herd");
        kit.setOnGround(false);
        kit.mobInteract(owner, MAIN_HAND);
        h.assertTrue(kit.isAlive() && GripNest.receipt(nest) == null, "No collecting an airborne kit");
        kit.setOnGround(true);
        kit.mobInteract(owner, MAIN_HAND);
        var token = GripNest.receipt(nest);
        h.assertTrue(kit.isRemoved() && token != null && nest.getMaxStackSize() == 1
                && !DriftCrew.NEST.canFitInsideContainerItems(), "A non-nestable item now carries one kit");
        var copy = nest.copy();
        guest.setItemInHand(MAIN_HAND, copy);
        release(guest, home.below(), true);
        release(owner, home.below(), false);
        w.setBlockAndUpdate(home, Blocks.STONE.defaultBlockState());
        release(owner, home.below(), true);
        h.assertTrue(token.equals(GripNest.receipt(nest)) && token.equals(GripNest.receipt(copy)),
                "Other player, ordinary click and obstructed landing leave the receipt untouched");
        w.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
        release(owner, home.below(), true);
        h.assertTrue(GripNest.receipt(nest) == null && nest.get(DataComponents.ITEM_NAME)
                .equals(DriftCrew.NEST.components().get(DataComponents.ITEM_NAME)), "The empty nest has its old name");
        var returned = w.getEntitiesOfClass(GripHare.class, new AABB(home), GripHare::isBaby);
        h.assertTrue(returned.size() == 1 && returned.getFirst().bredBy(owner) && returned.getFirst().getAge() == -217
                && returned.getFirst().getHealth() == 5 && "Otter".equals(returned.getFirst().getName().getString()),
                "One kit arrived with age, name, health and breeder");
        guest.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        owner.setItemInHand(MAIN_HAND, copy);
        release(owner, home.west().below(), true);
        h.assertTrue(GripNest.receipt(copy) == null
                && w.getEntitiesOfClass(GripHare.class, new AABB(home).inflate(2), GripHare::isBaby).size() == 1,
                "A stale copy cannot duplicate the kit");
        h.succeed();
    }

    @GameTest(structure=ARENA,maxTicks=320)
    public void unpackAtHomeAfterJourneyAndPackedSave(GameTestHelper h) {
        var world = h.getLevel();
        var home = h.absolutePos(new BlockPos(6, 2, 6));
        world.setBlockAndUpdate(home.below(), DriftBelt.DECK.defaultBlockState());
        var visitor = keeper(h, home);
        var belt = world.getServer().getLevel(Spaceflight.BELT);
        var source = belt == null ? world : belt;
        var berth = belt == null ? home.east(4) :
                DriftCrew.hareLedge(DriftHarbor.center(belt.getSeed(), new BlockPos(3870,0,-3270)), false);
        var ticket=net.minecraft.server.level.TicketType.ENDER_PEARL;
        var target=net.minecraft.world.level.ChunkPos.containing(berth);
        source.getChunkSource().addTicketWithRadius(ticket,target,3);
        h.onEachTick(()->{
            if(h.getTick()%20==0)source.getChunkSource().addTicketWithRadius(ticket,target,3);
        });
        source.getChunkAt(berth);
        if (source == world) source.setBlockAndUpdate(berth.below(), DriftBelt.DECK.defaultBlockState());
        visitor.teleportTo(source, berth.getX()+.5, berth.getY(), berth.getZ()+2.0, Set.of(), 180, 15, true);
        visitor.hasChangedDimension();
        // A synchronous chunk request only guarantees the terrain. Breeding and pickup require the
        // entity manager to have attached the destination chunk after interdimensional travel.
        h.startSequence().thenWaitUntil(() -> h.assertTrue(
                source.isPositionEntityTicking(berth) && source.isPositionEntityTicking(berth.west())
                && source.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(berth).pack())
                && source.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(berth.west()).pack()),
                "Waiting for Belt entities")).thenExecute(() -> {
            var a = hare(source, berth);
            var b = hare(source, berth.west());
            a.setInLove(visitor);
            b.setInLove(visitor);
            a.spawnChildFromBreeding(source, b);
            var kit = source.getEntitiesOfClass(GripHare.class, new AABB(berth), GripHare::isBaby).getFirst();
            kit.setCustomName(Component.literal("Pippin"));
            kit.setOnGround(true);
            visitor.setItemInHand(MAIN_HAND, new ItemStack(DriftCrew.NEST));
            kit.mobInteract(visitor, MAIN_HAND);
            var receipt = GripNest.receipt(visitor.getMainHandItem());
            h.assertTrue(kit.isRemoved() && receipt != null, "Kit boarded at the sorting apron");
            a.discard();
            b.discard();
            visitor.teleportTo(world, home.getX()+.5, home.getY(), home.getZ()+2.0, Set.of(), 180, 15, true);
            visitor.hasChangedDimension();
            var owner = visitor.getUUID();
            TestPlayers.leave(visitor);

            // Reload the actual save codec as well as logging out with a packed nest.
            var storage = world.getServer().overworld().getDataStorage();
            var ops = world.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            var saved = GripNest.Passage.CODEC.encodeStart(ops, GripNest.Passage.of(world)).getOrThrow();
            storage.set(GripNest.Passage.TYPE, GripNest.Passage.CODEC.parse(ops, saved).getOrThrow());

            var back = TestPlayers.again(h, owner);
            back.teleportTo(world, home.getX()+.5, home.getY(), home.getZ()+2.0, Set.of(), 180, 15, true);
            back.hasChangedDimension();
            h.assertTrue(receipt.equals(GripNest.receipt(back.getMainHandItem())), "The packed receipt survived login");
            release(back, home.below(), true);
            var kits = world.getEntitiesOfClass(GripHare.class, new AABB(home), GripHare::isBaby);
            h.assertTrue(kits.size() == 1 && kits.getFirst().bredBy(back)
                    && "Pippin".equals(kits.getFirst().getName().getString()), "Named kit returned home after save");
            if (source != world) System.out.println("Verified Grip Hare from Drift Harbor to home after packed login and save");
        }).thenExecute(()->source.getChunkSource().removeTicketWithRadius(ticket,target,3)).thenSucceed();
    }
}
