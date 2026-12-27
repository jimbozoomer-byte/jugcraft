package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.space.Bellwater.*;

public final class LunarBellwaterGameTests {
    private static void grow(ServerLevel level, BlockPos pos) {
        level.getBlockState(pos).randomTick(level, pos, level.getRandom());
    }

    @GameTest public void farmNeedsWaterAndLeavesBrood(GameTestHelper h) {
        var w = h.getLevel();
        var pos = h.absolutePos(new BlockPos(1, 2, 1));
        var first = TestPlayers.survivor(h);
        var second = TestPlayers.survivor(h);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MUSSEL, 2));
        w.setBlockAndUpdate(pos, TRAY.defaultBlockState());
        ChoirGameTests.use(first, pos);
        h.assertTrue(first.getMainHandItem().getCount()==2 && w.getBlockState(pos).getValue(COLONY)==0,
                "A dry basket keeps the starter in hand");
        w.setBlockAndUpdate(pos, stocked(0));
        ChoirGameTests.use(first, pos);
        ChoirGameTests.use(first, pos);
        h.assertTrue(first.getMainHandItem().getCount()==1 && w.getBlockState(pos).getValue(COLONY)==1,
                "Plant once even on a repeat click");
        grow(w, pos);
        h.assertTrue(w.getBlockState(pos).getValue(COLONY)==1, "One isolated waterlogged block cannot feed the colony");
        w.setBlockAndUpdate(pos.north(), Blocks.WATER.defaultBlockState());
        w.setBlockAndUpdate(pos, w.getBlockState(pos).setValue(BlockStateProperties.WATERLOGGED, false));
        grow(w, pos);
        h.assertTrue(w.getBlockState(pos).getValue(COLONY)==1, "A drained bed keeps its brood and stops growing");
        w.setBlockAndUpdate(pos, stocked(1));
        grow(w, pos);
        h.assertTrue(w.getBlockState(pos).getValue(COLONY)==2, "The first growth tick fills out the bed");
        grow(w, pos);
        first.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ChoirGameTests.use(first, pos);
        ChoirGameTests.use(second, pos);
        h.assertTrue(first.getInventory().countItem(MUSSEL)==2 && first.getInventory().countItem(NACRE)==1,
                "Open shells yield one harvest");
        h.assertTrue(second.getInventory().countItem(MUSSEL)==0 && w.getBlockState(pos).getValue(COLONY)==1,
                "A second visitor finds the young brood");
        for (int age=0; age<=3; age++) {
            var drops = Block.getDrops(stocked(age), w, pos, null);
            h.assertTrue(drops.stream().filter(stack->stack.is(MUSSEL)).mapToInt(ItemStack::getCount).sum()==(age==0?0:1)
                    && drops.stream().anyMatch(stack->stack.is(TRAY.asItem())),"Moving the basket returns the correct starter");
        }
        w.removeBlock(pos,false);
        w.removeBlock(pos.north(),false);
        h.succeed();
    }

    @GameTest public void tradeOneLoadFromThePilotsHold(GameTestHelper h) {
        var pilot = TestPlayers.survivor(h);
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(1,2,1));
        var boat = MarketSkiff.TYPE.create(world,EntitySpawnReason.TRIGGERED);
        var keeper = Lunaryan.Role.SHELLKEEPER.type.create(world,EntitySpawnReason.TRIGGERED);
        try {
            boat.snapTo(Vec3.atBottomCenterOf(pos),0,0);
            keeper.snapTo(Vec3.atBottomCenterOf(pos.east(2)),90,0);
            world.addFreshEntity(boat);
            world.addFreshEntity(keeper);
            pilot.snapTo(Vec3.atBottomCenterOf(pos.west()),-90,0);
            boat.interact(pilot,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(pilot.getVehicle()==boat,"Board the skiff before showing a sample");
            pilot.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MUSSEL));
            boat.setItem(0,new ItemStack(MUSSEL,3));
            boat.setItem(8,new ItemStack(MUSSEL,6));
            boat.setItem(9,new ItemStack(NACRE,4));
            var bystander=TestPlayers.survivor(h);
            var tally=JettyRounds.tally(pilot);
            h.assertTrue(tally!=null && tally.loads()==2 && tally.contents().getString().contains("9/8")
                    && tally.contents().getString().contains("4/4") && tally.contents().getString().contains("0/2"),
                    "Combine split stacks and count each full order against the keeper's prices");
            h.assertTrue(JettyRounds.tally(bystander)==null && boat.countItem(MUSSEL)==9
                    && boat.countItem(NACRE)==4 && pilot.getInventory().countItem(Spaceflight.SELENITE.asItem())==0,
                    "Only the pilot gets a tally. No sale or transfer during inspection");
            bystander.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MUSSEL));
            h.assertTrue(!MarketSkiff.landCatch(bystander,InteractionHand.MAIN_HAND)
                    && boat.countItem(MUSSEL)==9,"A bystander cannot sell the pilot's catch");
            keeper.interact(pilot,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(boat.countItem(MUSSEL)==1 && boat.countItem(NACRE)==4
                    && pilot.getInventory().countItem(Spaceflight.SELENITE.asItem())==1
                    && pilot.getMainHandItem().getCount()==1,"One complete load across two cargo slots");
            keeper.interact(pilot,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(boat.countItem(MUSSEL)==1 && pilot.getInventory().countItem(Spaceflight.SELENITE.asItem())==1,
                    "Leave an incomplete second load on board");
            h.assertTrue(JettyRounds.tally(pilot).loads()==1,"Recount the remaining nacre order immediately");
            pilot.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            keeper.interact(pilot,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(pilot.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu,"Ordinary trade from the skiff");
        } finally {
            pilot.closeContainer();
            pilot.stopRiding();
            boat.discard();
            keeper.discard();
        }
        h.succeed();
    }

    @GameTest public void shorehandReadsTheBedsWithoutPickingThem(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(1,2,1));
        var c=pos.offset(-12,1,-14);
        try {
            w.setBlockAndUpdate(pos,stocked(2));
            h.assertTrue(JettyRounds.inspect(w,c,p).dry()==1,"An isolated brood still needs open water");
            w.setBlockAndUpdate(pos.north(),Blocks.WATER.defaultBlockState());
            h.assertTrue(JettyRounds.inspect(w,c,p).growing()==1,"The adjacent water lane feeds the bed");
            grow(w,pos);
            var ripe=JettyRounds.inspect(w,c,p);
            h.assertTrue(ripe.ready()==1 && pos.equals(ripe.nearest()) && w.getBlockState(pos).getValue(COLONY)==3
                    && p.getInventory().countItem(MUSSEL)==0,"Mark a ripe basket and leave its contents alone");
            ChoirGameTests.use(p,pos);
            var picked=JettyRounds.inspect(w,c,p);
            h.assertTrue(picked.ready()==0 && picked.nearest()==null && picked.growing()==1
                    && p.getInventory().countItem(MUSSEL)==2,"Actual harvesting immediately changes the next report");
            w.setBlockAndUpdate(pos,stocked(0));
            h.assertTrue(JettyRounds.inspect(w,c,p).empty()==1,"Call out a vacant basket");
        } finally {
            w.removeBlock(pos,false);
            w.removeBlock(pos.north(),false);
        }
        h.succeed();
    }

    @GameTest public void seededQuayAndOldMarketStock(GameTestHelper h) {
        var stock = Lunaryan.stock(Lunaryan.Role.DAIRY, LunarDistricts.Kind.BELL);
        h.assertTrue(stock.stream().anyMatch(offer->offer.getResult().is(TRAY.asItem()))
                && stock.stream().anyMatch(offer->offer.getResult().is(MUSSEL)),
                "Existing traders can supply a new home garden");
        var jobs = Lunaryan.stock(Lunaryan.Role.SHELLKEEPER,LunarDistricts.Kind.BELL);
        h.assertTrue(jobs.stream().anyMatch(offer->offer.getBaseCostA().is(MUSSEL)
                && offer.getBaseCostA().getCount()==8 && offer.getResult().is(Spaceflight.SELENITE.asItem())),
                "A landing of eight mussels pays one selenite");
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w!=null) {
            var center = LunarGameTests.find(w,LunarDistricts.Kind.BELL).center();
            for (int x : new int[]{12,15,18}) for (int z : new int[]{14,19}) {
                var pos = center.offset(x,-1,z);
                w.getChunkAt(pos);
                var state = w.getBlockState(pos);
                h.assertTrue(state.is(TRAY) && state.getFluidState().is(Fluids.WATER)
                        && state.getValue(COLONY)>0, "Occupied wet native basket at "+pos);
                h.assertTrue(w.getBlockState(pos.east()).is(Blocks.WATER), "A free water lane beside each colony");
            }
            var jetty = center.offset(14,0,15);
            h.assertTrue(w.getBlockState(jetty).is(LunarTimber.local(LunarDistricts.Kind.BELL).planks)
                    && w.getBlockState(jetty.above()).isAir(), "Walk out on the willow jetty");
            var skiff=MarketSkiff.TYPE.create(w,EntitySpawnReason.TRIGGERED);
            for(int x=8;x<=20;x++) {
                var keel=center.offset(x,-1,17);
                w.getChunkAt(keel);
                skiff.snapTo(keel.getX()+.5,keel.getY()+.90,keel.getZ(),-90,0);
                h.assertTrue(w.getFluidState(keel).is(Fluids.WATER)
                        && w.getFluidState(keel.north()).is(Fluids.WATER) && w.getFluidState(keel.south()).is(Fluids.WATER)
                        && w.noCollision(skiff,skiff.getBoundingBox()),"Clear water for a loaded hull at "+keel);
            }
            var post=center.offset(23,1,15);
            w.getChunkAt(post);
            h.assertTrue(JettyRounds.staffedPier(w,center),"A real Shell Keeper counter and jetty admit the shorehand");
            var p=TestPlayers.survivor(h);
            var beds=JettyRounds.inspect(w,center,p);
            h.assertTrue(beds.ready()>=2 && beds.growing()+beds.ready()==6,
                    "Both rows of three are wet and at least the western pair have matured");
            h.assertTrue(!JettyRounds.staffedPier(w,center.north(4)),"Unmarked streets cannot gain a shorehand");
            h.assertTrue(w.getBlockState(post.below()).is(MoonTown.COUNTER) && w.isEmptyBlock(post)
                    && w.isEmptyBlock(post.above()),"The keeper fits behind the sorting table");
            h.assertTrue(w.getBlockState(center.offset(22,2,14)).is(CHOWDER), "Chowder on the sorting counter");
        }
        h.succeed();
    }
}
