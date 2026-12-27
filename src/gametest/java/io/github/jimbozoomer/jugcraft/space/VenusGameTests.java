package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.OrchidFlotilla.*;

public final class VenusGameTests {
    @GameTest public void openBerthAndConnectedNurseries(GameTestHelper h){
        h.assertTrue(Port.fromButton(7)==Port.VENUS && Port.fromButton(6)==Port.BELT && Port.fromButton(4)==null
                && Port.fromButton(5)==null,"Old flight chart buttons and the new Venus button");
        var w=h.getLevel().getServer().getLevel(Spaceflight.VENUS);
        if(w==null){h.succeed();return;}
        var from=new BlockPos(-1490,65,747);
        var c=center(w.getSeed(),from);var pad=Port.VENUS.firstBerth(w.getSeed(),from);
        var entry=Port.VENUS.approach(w,pad);
        h.assertTrue(entry!=null && Math.abs(entry.y-pad.getY()-20)<.1,"Arrival "+entry+" for "+pad
                +" above "+w.getBlockState(pad.below())+" at height "+w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,pad.getX(),pad.getZ())
                +" in "+w.dimension());
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
            h.assertTrue(w.getBlockState(pad.offset(x,-1,z)).is(TIMBER),"A full-width landing deck");
        for(int x=-32;x<=32;x++){
            int off=Integer.signum(-x)*(Math.abs(x)>=18?2:Math.abs(x)>=13?1:0);
            var p=c.offset(x,off,0);
            w.getChunkAt(p);
            h.assertTrue(!w.getBlockState(p).getCollisionShape(w,p).isEmpty() && w.isEmptyBlock(p.above())
                    && w.isEmptyBlock(p.above(2)),"Walkable gangway at "+p);
        }
        for(int z=0;z<=26;z++)h.assertTrue(w.getBlockState(c.south(z)).is(TIMBER),"The open quay reaches the market");
        h.assertTrue(w.getBlockState(c.offset(-29,3,3)).is(BED) && w.getBlockState(c.offset(29,-1,3)).is(BED),
                "Living orchids at two working heights");
        w.getChunkAt(c.offset(32,-2,-26));
        h.assertTrue(w.getBlockState(c.offset(32,-1,-19)).is(GATE) && w.getBlockState(c.offset(31,-2,-26)).is(TIMBER),
                "A working hurdle opens onto the sheep pen floor");
        for(int z=-18;z<=-12;z++)h.assertTrue(!w.getBlockState(c.offset(32,-2,z)).isAir() && w.isEmptyBlock(c.offset(32,-1,z)),
                "A clear walkway joins the lower garden and pen");
        h.assertTrue(w.isEmptyBlock(c.below(35)) && Spaceflight.vacuum(w) && !Spaceflight.microgravity(w),
                "Open air under the hull, suit required, normal gravity");
        h.succeed();
    }

    @GameTest(maxTicks=140) public void onlyWorkingLandingLightsBoardTheFerry(GameTestHelper h){
        var home=h.getLevel();
        var venus=home.getServer().getLevel(Spaceflight.VENUS);
        if(venus==null){h.succeed();return;}
        var c=center(venus.getSeed(),new BlockPos(1490,65,-747));
        for(int x:new int[]{-9,9})for(int z:new int[]{21,28}){
            var post=c.offset(x,1,z);
            h.assertTrue(venus.getBlockState(post).is(LAMP) && HarborPassage.publicLight(venus,post),
                    "The four existing apron lights mark ferry stops");
        }
        var light=c.offset(9,1,28);
        var broken=c.offset(-9,1,28);
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        var dock=h.absolutePos(BlockPos.ZERO).atY(183);
        var old=home.getBlockState(dock.below());
        home.setBlockAndUpdate(dock.below(),Spaceflight.PAD.defaultBlockState());
        HarborPassage.sailed(a,dock);
        a.teleportTo(venus,light.getX()-.5,light.getY(),light.getZ()+.5,java.util.Set.of(),0,0,true);
        b.teleportTo(venus,broken.getX()+1.5,broken.getY(),broken.getZ()+.5,java.util.Set.of(),0,0,true);
        a.hasChangedDimension();b.hasChangedDimension();
        h.assertTrue(!HarborPassage.fromExit(a),"A first visitor has no personal exit");
        var copy=light.north();
        var previous=venus.getBlockState(copy);
        venus.setBlockAndUpdate(copy,LAMP.defaultBlockState());
        h.assertTrue(!HarborPassage.reserve(a,copy),"A nearby copy cannot board");
        venus.setBlockAndUpdate(copy,previous);
        // Clear new-player guide items so this is a real empty-hand use.
        for(var p:java.util.List.of(a,b)){
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            p.setShiftKeyDown(true);
        }
        ChoirGameTests.press(a,light);
        ChoirGameTests.press(b,broken);
        a.setShiftKeyDown(false);b.setShiftKeyDown(false);
        venus.removeBlock(broken,false);
        h.runAfterDelay(5,()->venus.setBlockAndUpdate(broken,LAMP.defaultBlockState()));
        h.runAfterDelay(107,()->{
            try{
                h.assertTrue(a.level()==home && a.blockPosition().equals(dock),
                        "Public ferry expected at "+dock+" but traveler was in "+a.level().dimension()+" at "+a.blockPosition());
                h.assertTrue(b.level()==venus,"Replacing a broken beacon cannot revive a canceled booking");
            }finally{
                home.setBlockAndUpdate(dock.below(),old);
            }
            h.succeed();
        });
    }

    @GameTest public void gardenerCanKeepAndHarvestBothColors(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));
        var first=TestPlayers.survivor(h);var second=TestPlayers.survivor(h);
        w.setBlockAndUpdate(at.below(),LAMP.defaultBlockState());
        w.setBlockAndUpdate(at,BED.defaultBlockState());
        first.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.DYE.pick(DyeColor.PINK)));
        ChoirGameTests.use(first,at);
        h.assertTrue(!w.getBlockState(at).getValue(OrchidBasket.AMBER) && first.getMainHandItem().isEmpty(),"Pink cuttings take on new shoots");
        w.setBlockAndUpdate(at,w.getBlockState(at).setValue(OrchidBasket.STAGE,1));
        first.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(POLLEN));
        ChoirGameTests.use(first,at);
        h.assertTrue(w.getBlockState(at).getValue(OrchidBasket.STAGE)==2 && first.getMainHandItem().isEmpty(),"Hand pollination consumes one measure");
        w.setBlockAndUpdate(at,w.getBlockState(at).setValue(OrchidBasket.STAGE,3));
        ChoirGameTests.use(second,at);ChoirGameTests.use(first,at);
        h.assertTrue(second.getInventory().countItem(NECTAR)==2 && second.getInventory().countItem(POLLEN)==1
                && first.getInventory().countItem(NECTAR)==0 && w.getBlockState(at).getValue(OrchidBasket.STAGE)==0
                && !w.getBlockState(at).getValue(OrchidBasket.AMBER),"One ripe crop, two visitors and a living rose rootstock");
        h.succeed();
    }

    @GameTest(maxTicks=550) public void mothFliesBetweenOppositeBlooms(GameTestHelper h){
        var w=h.getLevel();var start=h.absolutePos(new BlockPos(1,3,1));
        var gold=start.west(2);var rose=start.east(2);
        for(var p:BlockPos.betweenClosed(start.offset(-3,-1,-2),start.offset(3,3,2))){
            w.setBlockAndUpdate(p,p.getY()==start.getY()-1?TIMBER.defaultBlockState():Blocks.AIR.defaultBlockState());
        }
        var open=BED.defaultBlockState().setValue(OrchidBasket.STAGE,1);
        w.setBlockAndUpdate(gold,open);w.setBlockAndUpdate(rose,open.setValue(OrchidBasket.AMBER,false));
        var m=OrchidCrew.MOTH.create(w,EntitySpawnReason.EVENT);
        m.snapTo(Vec3.atBottomCenterOf(gold.above()),0,0);w.addFreshEntity(m);
        boolean[] carried={false};
        h.succeedWhen(()->{
            if(m.pollen()!=0 && !carried[0]){
                var data=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
                m.saveWithoutId(data);
                var restored=OrchidCrew.MOTH.create(w,EntitySpawnReason.LOAD);
                restored.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),data.buildResult()));
                h.assertTrue(restored.pollen()==m.pollen(),"Pollen survives a chunk unload");carried[0]=true;
            }
            h.assertTrue(carried[0] && w.getBlockState(rose).getValue(OrchidBasket.STAGE)>=2,
                    "The moth carries gold pollen to the rose basket");
        });
    }

    @GameTest public void flowerSearchCrossesSectionsAndRechecksClearance(GameTestHelper h) {
        var world = h.getLevel();
        var near = h.absolutePos(new BlockPos(1, 3, 1));
        var edge = new BlockPos((near.getX() >> 4) << 4, ((near.getY() >> 4) + 1) << 4, near.getZ());
        var lower = edge.west().below();
        var upper = edge.east().above();
        var moth = OrchidCrew.MOTH.create(world, EntitySpawnReason.EVENT);
        moth.snapTo(Vec3.atCenterOf(edge), 0, 0);
        var bloom = BED.defaultBlockState().setValue(OrchidBasket.STAGE, 1);
        var savedLower = world.getBlockState(lower);
        var savedUpper = world.getBlockState(upper);
        var savedCover = world.getBlockState(lower.above());
        var savedSky = world.getBlockState(upper.above());
        try {
            world.setBlockAndUpdate(lower, bloom);
            world.setBlockAndUpdate(upper, bloom);
            world.setBlockAndUpdate(lower.above(), Blocks.AIR.defaultBlockState());
            world.setBlockAndUpdate(upper.above(), Blocks.AIR.defaultBlockState());
            java.util.function.Supplier<BlockPos> find = () -> PollinatorSearch.nearest(moth, 9, 3, 100,
                    state -> state.is(BED) && state.getValue(OrchidBasket.STAGE) == 1, pos -> true);
            h.assertTrue(lower.equals(find.get()), "Equal distances retain the old scan order");
            world.setBlockAndUpdate(lower.above(), GLASS.defaultBlockState());
            h.assertTrue(upper.equals(find.get()), "A covered bloom cannot be visited");
            world.setBlockAndUpdate(upper, bloom.setValue(OrchidBasket.STAGE, 2));
            h.assertTrue(find.get() == null, "A stale palette entry cannot attract a moth");
        } finally {
            world.setBlockAndUpdate(lower, savedLower);
            world.setBlockAndUpdate(upper, savedUpper);
            world.setBlockAndUpdate(lower.above(), savedCover);
            world.setBlockAndUpdate(upper.above(), savedSky);
            moth.discard();
        }
        h.succeed();
    }

    @GameTest public void fleeceIsRenewableAndLambsKeepTheirCoats(GameTestHelper h){
        var w=h.getLevel();
        var sheep=OrchidCrew.SHEEP.create(w,EntitySpawnReason.EVENT);
        var here=h.absolutePos(new BlockPos(1,1,1));
        sheep.snapTo(Vec3.atBottomCenterOf(here),0,0);w.addFreshEntity(sheep);
        var who=TestPlayers.survivor(h);
        who.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.SHEARS));
        sheep.mobInteract(who,InteractionHand.MAIN_HAND);
        h.assertTrue(!sheep.readyForShearing() && who.getMainHandItem().getDamageValue()==1,"One clip wears the shears once");
        var drops=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(here).inflate(2),
                e->e.getItem().is(FLEECE));
        h.assertTrue(drops.size()==1 && drops.getFirst().getItem().getCount()>=2,"Two or three float-fleece tufts");
        sheep.growCoat(Long.MAX_VALUE);
        h.assertTrue(!sheep.coated(),"Sheared fleece needs nectar");
        who.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(NECTAR));
        sheep.mobInteract(who,InteractionHand.MAIN_HAND);
        h.assertTrue(who.getMainHandItem().isEmpty(),"Feeding spends one nectar bell");
        var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
        sheep.saveWithoutId(saved);
        var reloaded=OrchidCrew.SHEEP.create(w,EntitySpawnReason.LOAD);
        reloaded.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),saved.buildResult()));
        long now=w.getServer().overworld().getGameTime();
        reloaded.growCoat(now+BalloonSheep.REGROW_TICKS-1);
        h.assertTrue(!reloaded.coated(),"The fleece is still growing after a save");
        reloaded.growCoat(now+BalloonSheep.REGROW_TICKS);
        h.assertTrue(reloaded.readyForShearing(),"A fed adult grows its fleece back");
        var lamb=reloaded.getBreedOffspring(w,sheep);lamb.setAge(-1200);
        h.assertTrue(lamb.coated() && !lamb.readyForShearing(),"Lambs cannot be clipped");
        h.succeed();
    }

    @GameTest public void roostKeeperCanMoveTheHomeGarden(GameTestHelper h){
        var w=h.getLevel();var keeper=TestPlayers.survivor(h);var visitor=TestPlayers.survivor(h);
        var moth=OrchidCrew.MOTH.create(w,EntitySpawnReason.EVENT);
        var pos=h.absolutePos(new BlockPos(1,2,1));moth.snapTo(Vec3.atBottomCenterOf(pos),0,0);
        keeper.setShiftKeyDown(true);visitor.setShiftKeyDown(true);
        keeper.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(NECTAR,2));
        moth.mobInteract(keeper,InteractionHand.MAIN_HAND);moth.mobInteract(keeper,InteractionHand.MAIN_HAND);
        h.assertTrue(moth.atHomeWorld() && keeper.getMainHandItem().getCount()==1,"Teach the roost once");
        var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());moth.saveWithoutId(saved);
        var kept=OrchidCrew.MOTH.create(w,EntitySpawnReason.LOAD);
        kept.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),saved.buildResult()));
        kept.snapTo(Vec3.atBottomCenterOf(pos.east(4)),0,0);
        visitor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(NECTAR));
        kept.mobInteract(visitor,InteractionHand.MAIN_HAND);
        h.assertTrue(kept.atHomeWorld() && visitor.getMainHandItem().getCount()==1,"The flock remembers its keeper");
        kept.mobInteract(keeper,InteractionHand.MAIN_HAND);
        h.assertTrue(keeper.getMainHandItem().isEmpty(),"The keeper can teach a new garden");
        h.succeed();
    }

    @GameTest public void glassProtectsTheLowlandGarden(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.VENUS);
        if(w==null){h.succeed();return;}
        var pos=new BlockPos(-1330,83,740);w.getChunkAt(pos);
        var open=BED.defaultBlockState();
        w.setBlockAndUpdate(pos,open);w.setBlockAndUpdate(pos.east(),LAMP.defaultBlockState());
        h.assertTrue(!OrchidBasket.canRipen(w,pos),"The low cloud sea holds back an exposed orchid");
        w.setBlockAndUpdate(pos.above(3),GLASS.defaultBlockState());
        h.assertTrue(OrchidBasket.canRipen(w,pos),"Roof glass admits light and protects the flower");
        w.setBlockAndUpdate(pos.above(3),Blocks.STONE.defaultBlockState());
        h.assertTrue(!OrchidBasket.canRipen(w,pos),"An ordinary stone ceiling cannot admit growing light");
        h.succeed();
    }

    @GameTest public void greenhouseStockHasAirAndReturnFuel(GameTestHelper h){
        var offers=OrchidApothecary.stock();
        h.assertTrue(offers.stream().anyMatch(o->o.getResult().is(Spaceflight.AIR) && o.getCostB().is(NECTAR))
                && offers.stream().anyMatch(o->o.getResult().is(Spaceflight.FUEL))
                && offers.stream().anyMatch(o->o.getResult().is(PANE.asItem())),"Locally harvested goods buy a refill, passage and glass");
        h.succeed();
    }
}
