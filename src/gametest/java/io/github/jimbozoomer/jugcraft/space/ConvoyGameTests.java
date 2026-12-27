package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.space.ChoirGameTests.use;
import static io.github.jimbozoomer.jugcraft.space.Convoy.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_2;

/** Start at actual generated berths. Change only the visitors' positions, gear and supplies. */
public final class ConvoyGameTests {
    private static BlockPos berth(GameTestHelper h, ServerLevel w, int row) {
        var site = LunarDistricts.of(w).site(w.getSeed(), 12, row);
        var c = ConvoyPlan.center(site);
        w.getChunkAt(c);
        h.assertTrue(real(w,c), "Public lunar berth at " + c);
        return c;
    }

    private static ServerPlayer visitor(GameTestHelper h, ServerLevel w, BlockPos floor) {
        var p = TestPlayers.survivor(h);
        ReliefCrewGameTests.visit(p,w,floor.above());
        // A freshly joined player can be holding a guide, which takes precedence on sneak-use.
        p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return p;
    }

    private static void stand(ServerPlayer p, BlockPos floor) {
        p.snapTo(Vec3.atBottomCenterOf(floor.above()));
        p.setDeltaMovement(Vec3.ZERO);
    }

    private static void sneakUse(ServerPlayer p, BlockPos at) {
        p.setShiftKeyDown(true);
        try { use(p,at); }
        finally { p.setShiftKeyDown(false); }
    }

    @GameTest public void dockAndPublicBerthMakeARoundTrip(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        var c = berth(h,w,8);
        var dock = c.north(32);
        w.getChunkAt(dock);
        h.assertTrue(w.getBlockState(dock).is(Relief.DOCK), "Start aboard the relief ferry");
        var p = visitor(h,w,dock.north());
        sneakUse(p,dock);
        h.assertTrue(p.blockPosition().equals(c.north().above()), "Sneak-use on the ferry reaches the public berth");
        use(p,c);
        h.assertTrue(p.blockPosition().equals(dock.north().above()), "Ordinary use on the berth returns to the ferry");
        sneakUse(p,dock);
        h.assertTrue(p.blockPosition().equals(c.north().above()) && done(p,c) == 0,
                "Return trip is available without committing to an investigation");
        h.succeed();
    }

    private static void hold(ServerPlayer p, BlockPos c) {
        stand(p,c.south(31));
        use(p,c.south(33).above());
    }

    private static void exchange(GameTestHelper h, ServerPlayer p, BlockPos c) {
        var ramp = c.south(16);
        stand(p,ramp.north());
        p.setItemInHand(MAIN_HAND,new ItemStack(MoonDairy.CURD,8));
        use(p,ramp);
        use(p,ramp);
        h.assertTrue(done(p,c) == (LEAD|CLEAR) && p.getMainHandItem().getCount() == 4,
                "A second press on the ramp spends no more cargo");
        h.assertTrue(p.level().getEntitiesOfClass(DracoJailer.class,new AABB(c.south(25)).inflate(9)).isEmpty(),
                "The cargo route summons no jailer");
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
    }

    private static int projections(ServerPlayer p) { return p.getInventory().countItem(MEMORY.asItem()); }

    @GameTest public void recordingLeadsToOneRescueAndARepeatableDairyTrade(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        var c = berth(h,w,10);
        for (var floor : new BlockPos[]{c.west(19),c.east(19),c.south(16),c.south(33)}) w.getChunkAt(floor);
        var p = visitor(h,w,c.west(17));
        use(p,c.west(19).above());
        h.assertTrue(done(p,c) == 0, "The real, already-cut breakfast gives no freight seal");
        var ramp = c.south(16);
        stand(p,ramp.north());
        p.setItemInHand(MAIN_HAND,new ItemStack(MoonDairy.CURD,4));
        use(p,ramp);
        h.assertTrue(done(p,c) == 0 && p.getMainHandItem().getCount() == 4, "No exchange before finding a lead");
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
        stand(p,c.east(17));
        use(p,c.east(19).above());
        hold(p,c);
        h.assertTrue(done(p,c) == LEAD, "The recorded cup reveals the route but cannot release the prisoners");
        stand(p,ramp.north());
        p.setItemInHand(MAIN_HAND,new ItemStack(MoonDairy.CURD,3));
        use(p,ramp);
        h.assertTrue(done(p,c) == LEAD && p.getMainHandItem().getCount() == 3, "Keep an incomplete offer");
        exchange(h,p,c);
        hold(p,c);
        hold(p,c);
        int rescued = LEAD|CLEAR|FREE;
        var family = c.west(9);
        stand(p,c.west(7));
        use(p,family);
        h.assertTrue(done(p,c) == rescued && projections(p) == 0, "A greeting leaves the choice open");

        // The choice requires an empty hand. Leave that as the only free slot for the gift.
        var bag = p.getInventory();
        for (int slot = 0; slot < 36; slot++) bag.setItem(slot,new ItemStack(Items.STONE,64));
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
        sneakUse(p,family);
        h.assertTrue(p.getMainHandItem().is(MEMORY.asItem()) && projections(p) == 1 && done(p,c) == (rescued|FAMILY),
                "Sending the memory home gives one projection in the last free slot");
        bag.setItem(11,bag.removeItemNoUpdate(bag.getSelectedSlot()));
        stand(p,c.east(7));
        sneakUse(p,c.east(9));
        h.assertTrue(projections(p) == 1 && done(p,c) == (rescued|FAMILY), "Another recipient cannot pay again or change consent");
        stand(p,c.west(7));
        p.setItemInHand(MAIN_HAND,new ItemStack(MoonDairy.CURD,4));
        use(p,family);
        h.assertTrue(p.getMainHandItem().getCount() == 4 && bag.countItem(MoonDairy.GOLD.asItem()) == 0,
                "No curd lost when there is no space for the wedge");
        bag.setItem(12,ItemStack.EMPTY);
        use(p,family);
        use(p,family);
        h.assertTrue(p.getMainHandItem().isEmpty() && bag.countItem(MoonDairy.GOLD.asItem()) == 2,
                "Two successful trades spend four curds and stack two wedges");

        // Place the actual award on the pier and cycle the three views in both directions.
        var floor = c.south(6);
        var frame = floor.above();
        stand(p,c.south(4));
        h.assertTrue(w.isEmptyBlock(frame), "Clear spot on the public pier");
        try {
            p.setItemInHand(MAIN_HAND,bag.removeItemNoUpdate(11));
            use(p,floor);
            h.assertTrue(w.getBlockState(frame).is(MEMORY) && w.getBlockState(frame).getValue(AGE_2) == 0
                    && projections(p) == 0, "Survival placement spends the one award");
            for (int next : new int[]{1,2,0}) {
                use(p,frame);
                h.assertTrue(w.getBlockState(frame).getValue(AGE_2) == next, "Advance to frame " + next);
            }
            sneakUse(p,frame);
            h.assertTrue(w.getBlockState(frame).getValue(AGE_2) == 2, "Rewind wraps to the last frame");
            stand(p,c.west(7));
            sneakUse(p,family);
            h.assertTrue(projections(p) == 0 && done(p,c) == (rescued|FAMILY), "A placed award cannot be claimed again");
        } finally {
            if (w.getBlockState(frame).is(MEMORY)) w.removeBlock(frame,false);
        }
        h.succeed();
    }

    private static ConvoyCrew actor(GameTestHelper h, ServerLevel w, BlockPos floor) {
        var feet = floor.above();
        var cast = w.getEntitiesOfClass(ConvoyCrew.class,new AABB(feet), m -> m.blockPosition().equals(feet));
        h.assertTrue(cast.size() == 1, "One crew member at " + feet);
        return cast.getFirst();
    }

    private static void checkCast(GameTestHelper h, ServerPlayer p, BlockPos c, boolean rescued) {
        var w = p.level();
        for (int side : new int[]{-1,1}) {
            var prisoner = actor(h,w,c.offset(3*side,0,34));
            var returned = actor(h,w,c.offset(-19,0,2*side));
            var recording = actor(h,w,c.offset(19,0,2*side));
            h.assertTrue(prisoner.broadcastToPlayer(p) == !rescued && returned.broadcastToPlayer(p) == rescued,
                    "Each visitor sees the living passenger in exactly one place");
            h.assertTrue(recording.broadcastToPlayer(p), "The passenger in the recording stays visible");
        }
        h.assertTrue(actor(h,w,c.east(21)).broadcastToPlayer(p), "The extra guest remains part of the recording");
    }

    @GameTest(maxTicks = 360)
    public void sharedBerthShowsEachVisitorTheirOwnRescueAndRemembersConsent(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        var c = berth(h,w,12);
        var chunk = ChunkPos.containing(c);
        // The cells are two chunks south of the landing. The mock connections send no view updates.
        // A failed test automatically loses these simulation tickets within forty ticks.
        w.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL,chunk,4);
        h.onEachTick(() -> {
            if (h.getTick() % 20 == 0) w.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL,chunk,4);
        });
        var p = visitor(h,w,c.west(7));
        var q = visitor(h,w,c.north(2));
        var invoice = c.north(4).above(2);
        h.startSequence().thenWaitUntil(() -> {
            for (var floor : new BlockPos[]{c.west(19), c, c.east(21), c.south(16), c.south(34)})
                h.assertTrue(w.isPositionEntityTicking(floor) && w.areEntitiesLoaded(ChunkPos.containing(floor).pack()),
                        "Waiting for the crew's chunk at " + floor);
        }).thenExecute(() -> {
            ConvoyCrew.staff(w,c);
            ConvoyCrew.staff(w,c);
            var survivor = actor(h,w,c.west(9));
            var grey = actor(h,w,c.east(9));
            checkCast(h,p,c,false);
            checkCast(h,q,c,false);
            h.assertTrue(survivor.interact(p,MAIN_HAND,Vec3.ZERO).consumesAction() && done(p,c) == 0,
                    "The survivor points out the second ship");
            h.assertTrue(grey.interact(p,MAIN_HAND,Vec3.ZERO) == InteractionResult.FAIL && done(p,c) == 0,
                    "No remote conversation across the pier");
            use(q,invoice);
            h.assertTrue(done(q,c) == LEAD && done(p,c) == 0, "The invoice works without visiting the recording");
            stand(p,c.east(7));
            grey.interact(p,InteractionHand.OFF_HAND,Vec3.ZERO);
            h.assertTrue(done(p,c) == 0, "No duplicate conversation from the other hand");
            grey.interact(p,MAIN_HAND,Vec3.ZERO);
            h.assertTrue(done(p,c) == LEAD, "A Grey can supply the same lead in person");

            exchange(h,p,c);
            hold(q,c);
            h.assertTrue(done(q,c) == LEAD, "One visitor cannot release passengers on another's payment");
            checkCast(h,p,c,false);
            hold(p,c);
            checkCast(h,p,c,true);
            checkCast(h,q,c,false);
            stand(p,c.east(7));
            p.setShiftKeyDown(true);
            try { grey.interact(p,MAIN_HAND,Vec3.ZERO); }
            finally { p.setShiftKeyDown(false); }
            h.assertTrue(done(p,c) == (LEAD|CLEAR|FREE|ARCHIVE) && projections(p) == 1, "One donation to the Grey archive");

            var id = p.getUUID();
            TestPlayers.leave(p);
            var back = TestPlayers.again(h,id);
            ReliefCrewGameTests.visit(back,w,c.west(7).above());
            checkCast(h,back,c,true);
            checkCast(h,q,c,false);
            h.assertTrue(done(back,c) == (LEAD|CLEAR|FREE|ARCHIVE) && projections(back) == 1,
                    "Rejoining preserves the receipt and its award");
            exchange(h,q,c);
            hold(q,c);
            checkCast(h,q,c,true);
            stand(q,c.north(2));
            sneakUse(q,invoice);
            h.assertTrue(done(q,c) == (LEAD|CLEAR|FREE|PRIVATE) && projections(q) == 1,
                    "The second visitor can keep the recording private");
            h.assertTrue(done(back,c) == (LEAD|CLEAR|FREE|ARCHIVE) && projections(back) == 1,
                    "The archive donation remains independent of the second choice");
        }).thenExecute(() -> w.getChunkSource().removeTicketWithRadius(TicketType.ENDER_PEARL,chunk,4))
          .thenSucceed();
    }
}
