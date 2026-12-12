package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.Creamery.*;

public final class MoonDairyGameTests {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static void run(ServerLevel w,Creamery machine,int seconds){
        for(int i=0;i<seconds;i++)machine.advance(w);
    }
    private static Creamery put(ServerLevel w,BlockPos at,Block block){
        w.setBlockAndUpdate(at,block.defaultBlockState());
        return (Creamery)w.getBlockEntity(at);
    }
    private static int count(ServerPlayer p,Block item){return p.getInventory().countItem(item.asItem());}
    private static void click(ServerPlayer p,BlockPos at,ItemStack stack){
        p.setItemInHand(HAND,stack);
        ChoirGameTests.use(p,at);
    }
    private static void near(ServerPlayer p,BlockPos at){p.teleportTo(at.getX()+.5,at.getY(),at.getZ()+2.5);}
    private static int loose(ServerLevel w,BlockPos at,Block item){
        return w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2)).stream()
            .filter(e->e.getItem().is(item.asItem())).mapToInt(e->e.getItem().getCount()).sum();
    }

    @GameTest public void saltTradeOrFourWedges(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        near(p,at);
        w.setBlockAndUpdate(at,Blocks.CRAFTING_TABLE.defaultBlockState());
        p.getInventory().add(new ItemStack(CLOUD,4));
        p.getInventory().add(new ItemStack(RiverWork.SALT));
        MarsFirstFlightGameTests.top(p,at);
        MarsFirstFlightGameTests.make(p,ROSE_WHEEL,1," C CSC C ",
                java.util.Map.of('C',CLOUD,'S',RiverWork.SALT));
        p.closeContainer();
        h.assertTrue(count(p,CLOUD)==0 && p.getInventory().countItem(RiverWork.SALT)==0,"Paid both farms");
        var offers=Lunaryan.stock(Lunaryan.Role.DAIRY,LunarDistricts.Kind.BELL);
        h.assertTrue(offers.stream().anyMatch(o->o.getCostA().is(ROSE_WHEEL.asItem()) && o.getCostA().getCount()==1
                && o.getResult().is(Spaceflight.SELENITE.asItem()) && o.getResult().getCount()==6),"Whole wheel export");
        h.assertTrue(java.util.Arrays.stream(CheeseFair.WHEELS).noneMatch(b->b==ROSE_WHEEL),"Keep the four local varieties");
        w.setBlockAndUpdate(at,Blocks.STONE.defaultBlockState());
        MarsFirstFlightGameTests.hold(p,ROSE_WHEEL);
        MarsFirstFlightGameTests.top(p,at);
        var q=at.above();
        for(int n=4;n>0;n--){
            var state=w.getBlockState(q);
            h.assertTrue(state.is(ROSE_WHEEL) && state.getValue(PORTIONS)==n,"Visible quarters "+n);
            var drops=Block.getDrops(state,w,q,null);
            h.assertTrue(drops.size()==1 && drops.getFirst().is((n==4 ? ROSE_WHEEL : ROSE).asItem())
                    && drops.getFirst().getCount()==(n==4 ? 1 : n),"Break pays only remaining portions");
            MarsFirstFlightGameTests.top(p,q);
        }
        h.assertTrue(w.isEmptyBlock(q) && count(p,ROSE)==4,"Four plated wedges");
        h.succeed();
    }

    @GameTest public void hangingClothKeepsOneBatch(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,3,1));
        near(p,at);
        w.setBlockAndUpdate(at.above(),Blocks.STONE.defaultBlockState());
        var bag=put(w,at,CLOTH);
        h.assertTrue(!bag.canPlaceItem(INPUT,new ItemStack(FRESH)) && bag.canPlaceItem(INPUT,new ItemStack(BUNDLE)),
                "Hang drained curds only");
        click(p,at,new ItemStack(BUNDLE));
        h.assertTrue(p.getMainHandItem().isEmpty() && bag.remaining()==60,"One batch");
        run(w,bag,30);
        h.assertTrue(w.getBlockState(at).getValue(VIEW)==2,"Damp hem");
        p.setShiftKeyDown(true);
        click(p,at,ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        h.assertTrue(count(p,BUNDLE)==1 && bag.isEmpty(),"Cancel returns the curds");
        MarsFirstFlightGameTests.hold(p,BUNDLE);
        ChoirGameTests.use(p,at);
        run(w,bag,59);
        h.assertTrue(bag.remaining()==1 && bag.getItem(OUT).isEmpty(),"Restart from zero");
        run(w,bag,1);
        h.assertTrue(w.getBlockState(at).getValue(VIEW)==3 && bag.getItem(OUT).is(CLOUD.asItem()),"Gold hem");
        click(p,at,ItemStack.EMPTY);
        h.assertTrue(count(p,CLOUD)==1 && bag.isEmpty(),"Collect once");
        click(p,at,new ItemStack(BUNDLE));
        run(w,bag,20);
        w.destroyBlock(at.above(),false);
        h.assertTrue(w.isEmptyBlock(at) && loose(w,at,CLOTH)==1 && loose(w,at,BUNDLE)==1
            && loose(w,at,CLOUD)==0,"Losing the beam drops linen and the unfinished batch once");
        h.succeed();
    }

    @GameTest public void ranchReportSharesMilkButLeavesCowsAndInventoryAlone(GameTestHelper h){
        var w=h.getLevel();
        // Keep the whole herd inside this test's active chunk. Adjacent test
        // plots can contain other cattle or cross into an inactive chunk.
        var origin=h.absolutePos(BlockPos.ZERO);
        var c=new BlockPos((origin.getX() & ~15)+8,203,(origin.getZ() & ~15)+8).north(18);
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        var east=MoonCow.TYPE.create(w,EntitySpawnReason.COMMAND);
        var west=MoonCow.TYPE.create(w,EntitySpawnReason.COMMAND);
        var calf=MoonCow.TYPE.create(w,EntitySpawnReason.COMMAND);
        var outside=MoonCow.TYPE.create(w,EntitySpawnReason.COMMAND);
        var hand=Lunaryan.Role.RANCHER.type.create(w,EntitySpawnReason.COMMAND);
        calf.setBaby(true);
        for(var cow:java.util.List.of(east,west,calf,outside)){
            var pos=c.offset(cow==west ? -5 : cow==calf ? 7 : 5,1,cow==outside ? 21 : 18);
            cow.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            h.assertTrue(w.addFreshEntity(cow),"Spawn test herd");
        }
        near(a,east.blockPosition());
        near(b,west.blockPosition());
        var initial=MilkRounds.count(w,c,a);
        h.assertTrue(initial.adults()==2 && initial.ready()==2 && initial.calves()==1
            && initial.nearest()==east && initial.side()==1,"Visitor A sees the east adult, ignoring the stray. Found "+initial);
        h.assertTrue(MilkRounds.count(w,c,b).nearest()==west,"Visitor B gets their own nearest cow");
        a.setItemInHand(HAND,new ItemStack(TIN));
        MilkRounds.ask(hand,a,c);
        h.assertTrue(a.getItemInHand(HAND).is(TIN.asItem()) && MilkRounds.count(w,c,a).ready()==2,
                "Calling spends neither the can nor the milk");
        east.mobInteract(a,HAND);
        var next=MilkRounds.count(w,c,b);
        h.assertTrue(next.ready()==1 && next.side()==-1 && next.nearest()==west,"One shared milking");
        b.setItemInHand(HAND,new ItemStack(TIN));
        west.mobInteract(b,HAND);
        var waiting=MilkRounds.count(w,c,a);
        h.assertTrue(waiting.ready()==0 && waiting.nearest()==null && waiting.soonest()==MoonCow.REFILL,
                "Resting cows report the actual refill clock");
        east.discard();west.discard();
        h.assertTrue(MilkRounds.count(w,c,a).adults()==0 && MilkRounds.count(w,c,a).calves()==1,"Calves only");
        calf.discard();outside.discard();
        h.assertTrue(MilkRounds.count(w,c,a).calves()==0,"Empty pens");
        h.succeed();
    }

    @GameTest
    public void realHandsMakeCheeseAndReturnTheTinAndLiveStarter(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(191);
        var p=TestPlayers.survivor(h);near(p,at);
        try{
            var vat=put(w,at,VAT);
            click(p,at,new ItemStack(CULTURE));click(p,at,new ItemStack(MILK));
            h.assertTrue(vat.batch()==Batch.DRAIN && p.getMainHandItem().isEmpty(),"Both ingredients installed");
            run(w,vat,44);
            h.assertTrue(vat.getItem(OUT).isEmpty() && vat.remaining()==1,"Nothing before draining");
            run(w,vat,2);
            h.assertTrue(vat.getItem(OUT).is(BUNDLE.asItem()) && vat.getItem(CAN).is(TIN.asItem()),"One curd bundle and empty tin");
            // Keep the same selected slot empty while collecting subsequent items.
            for(int i=0;i<3;i++){
                p.getInventory().setSelectedSlot(i+2);
                ChoirGameTests.use(p,at);
            }
            h.assertTrue(count(p,BUNDLE)==1 && count(p,TIN)==1 && count(p,CULTURE)==1,"Exactly one of each");
            h.assertTrue(vat.getItem(STARTER).is(CULTURE.asItem()),"The mother remains");
            p.setShiftKeyDown(true);p.getInventory().setSelectedSlot(8);ChoirGameTests.use(p,at);p.setShiftKeyDown(false);
            h.assertTrue(vat.isEmpty() && count(p,CULTURE)==2,"Recover the mother once");
            var press=put(w,at,PRESS);
            int input=p.getInventory().findSlotMatchingItem(new ItemStack(BUNDLE));
            p.getInventory().setSelectedSlot(input);ChoirGameTests.use(p,at);
            run(w,press,25);ChoirGameTests.use(p,at);
            h.assertTrue(count(p,FRESH)==1 && count(p,BUNDLE)==0 && press.isEmpty(),"One whole wheel");
        } finally{w.removeBlock(at,false);}
        h.succeed();
    }

    @GameTest
    public void hoppersMeterOneBatchAndCannotPullInputs(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(192);
        try{
            var vat=put(w,at,VAT);
            w.setBlockAndUpdate(at.below(),Blocks.HOPPER.defaultBlockState());
            var hopper=(HopperBlockEntity)w.getBlockEntity(at.below());
            var spare=HopperBlockEntity.addItem(null,vat,new ItemStack(MILK,4),Direction.UP);
            h.assertTrue(spare.getCount()==4 && vat.isEmpty(),"Bulk transfer stays intact");
            w.setBlockAndUpdate(at.above(),Blocks.HOPPER.defaultBlockState());
            var feed=(HopperBlockEntity)w.getBlockEntity(at.above());
            feed.setItem(0,spare);
            HopperBlockEntity.pushItemsTick(w,at.above(),w.getBlockState(at.above()),feed);
            h.assertTrue(feed.getItem(0).getCount()==3 && vat.getItem(INPUT).getCount()==1,"Hopper feeds one can");
            feed.clearContent();w.removeBlock(at.above(),false);
            h.assertTrue(!HopperBlockEntity.suckInItems(w,hopper),"No access to the waiting milk");
            h.assertTrue(HopperBlockEntity.addItem(null,vat,new ItemStack(CULTURE),Direction.WEST).isEmpty(),"Side starter");
            run(w,vat,45);
            for(int i=0;i<3;i++)h.assertTrue(HopperBlockEntity.suckInItems(w,hopper),"Drain output "+i);
            h.assertTrue(!HopperBlockEntity.suckInItems(w,hopper),"Mother never leaks");
            h.assertTrue(hopper.countItem(BUNDLE.asItem())==1 && hopper.countItem(TIN.asItem())==1
                && hopper.countItem(CULTURE.asItem())==1 && vat.getItem(STARTER).getCount()==1,"Complete tally");
            h.assertTrue(HopperBlockEntity.addItem(null,vat,new ItemStack(MILK),Direction.UP).isEmpty(),"Can start again");
            run(w,vat,3);w.removeBlock(at,false);
            h.assertTrue(loose(w,at,MILK)==1 && loose(w,at,CULTURE)==1 && loose(w,at,BUNDLE)==0,"Break returns only inputs in flight");
        } finally{w.removeBlock(at.above(),false);w.removeBlock(at,false);w.removeBlock(at.below(),false);}
        h.succeed();
    }

    @GameTest
    public void rackPausesOnChangedConditionsAndCancelsCleanly(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(193);
        var p=TestPlayers.survivor(h);near(p,at);
        try{
            var rack=put(w,at,RACK);
            rack.setItem(INPUT,new ItemStack(FRESH));
            h.assertTrue(rack.batch()==Batch.SWISS,"Open shelf makes Swiss");
            run(w,rack,40);
            w.setBlockAndUpdate(at.east(),LunarChoir.LIGHT.defaultBlockState());
            run(w,rack,100);
            h.assertTrue(rack.remaining()==50 && rack.getItem(OUT).isEmpty(),"Changing climate cannot swap recipes or advance");
            w.removeBlock(at.east(),false);run(w,rack,50);
            h.assertTrue(rack.removeItem(OUT,1).is(SWISS_WHEEL.asItem()),"Resumed Swiss");
            w.setBlockAndUpdate(at.east(),LunarChoir.LIGHT.defaultBlockState());
            rack.setItem(INPUT,new ItemStack(FRESH));run(w,rack,119);
            p.setShiftKeyDown(true);rack.touch(p);p.setShiftKeyDown(false);
            h.assertTrue(count(p,FRESH)==1 && rack.isEmpty(),"Cancelled without loss");
            rack.setItem(INPUT,new ItemStack(FRESH));run(w,rack,1);
            h.assertTrue(rack.remaining()==119,"New wheel starts fresh");
            run(w,rack,119);
            h.assertTrue(rack.getItem(OUT).is(AGED.asItem()),"Star Glass ages Sunward Gold indoors");
        } finally{w.removeBlock(at,false);w.removeBlock(at.east(),false);}
        h.succeed();
    }

    @GameTest
    public void aRealDarkCellarProducesBlue(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(203);
        for(var p:BlockPos.betweenClosed(at.offset(-2,-2,-2),at.offset(2,2,2))){
            if(Math.max(Math.abs(p.getY()-at.getY()),Math.max(Math.abs(p.getX()-at.getX()),Math.abs(p.getZ()-at.getZ())))==2)
                w.setBlockAndUpdate(p.immutable(),Blocks.STONE.defaultBlockState());
        }
        var rack=put(w,at,RACK);
        h.runAfterDelay(15,()->{
            try{
                rack.setItem(INPUT,new ItemStack(FRESH));
                h.assertTrue(rack.batch()==Batch.BLUE,"A covered unlit shelf makes Eclipse Blue");
                run(w,rack,150);
                h.assertTrue(rack.getItem(OUT).is(BLUE_WHEEL.asItem()),"Collect luminous cheese");
            } finally{
                for(var p:BlockPos.betweenClosed(at.offset(-2,-2,-2),at.offset(2,2,2)))w.removeBlock(p.immutable(),false);
            }
            h.succeed();
        });
    }

    @GameTest
    public void cutWheelsOnlyDropTheRemainingWedges(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(194);
        var p=TestPlayers.survivor(h);
        try{
            w.setBlockAndUpdate(at.below(),TILE.defaultBlockState());
            for(var wheel:new Block[]{SWISS_WHEEL,BLUE_WHEEL}){
                w.setBlockAndUpdate(at,wheel.defaultBlockState());
                for(int left=4;left>0;left--){
                    var drops=Block.getDrops(w.getBlockState(at),w,at,null);
                    h.assertTrue(drops.size()==1 && drops.getFirst().is((left==4 ? wheel : wedge(wheel)).asItem())
                        && drops.getFirst().getCount()==(left==4 ? 1 : left),"Drop balance at "+left);
                    ChoirGameTests.press(p,at);
                }
                h.assertTrue(w.isEmptyBlock(at) && count(p,wedge(wheel))==4,"All four servings and no extra board");
            }
        } finally{w.removeBlock(at,false);w.removeBlock(at.below(),false);}
        h.succeed();
    }

    @GameTest
    public void carrierNeedsSpaceCalvesGrowAndMilkHasACooldown(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(195);
        var p=TestPlayers.survivor(h);near(p,at);
        try{
            w.setBlockAndUpdate(at.below(),TILE.defaultBlockState());
            var hit=new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false);
            p.setItemInHand(HAND,new ItemStack(CARRIER));
            w.setBlockAndUpdate(at,Blocks.STONE.defaultBlockState());
            CARRIER.useOn(new UseOnContext(p,HAND,hit));
            h.assertTrue(p.getMainHandItem().is(CARRIER),"Blocked carrier preserved");
            w.removeBlock(at,false);CARRIER.useOn(new UseOnContext(p,HAND,hit));
            var cows=w.getEntitiesOfClass(MoonCow.class,new AABB(at));
            h.assertTrue(cows.size()==1 && p.getMainHandItem().isEmpty(),"Exactly one imported animal");
            var cow=cows.getFirst();
            p.setItemInHand(HAND,new ItemStack(TIN,3));cow.mobInteract(p,HAND);
            h.assertTrue(cow.isBaby() && count(p,MILK)==0 && cow.isFood(new ItemStack(CLOVER)),"Calf needs clover, gives no milk");
            cow.setAge(0);cow.mobInteract(p,HAND);cow.mobInteract(p,HAND);
            h.assertTrue(count(p,MILK)==1 && count(p,TIN)==2,"An adult fills a single tin");
            var mate=MoonCow.TYPE.create(w,EntitySpawnReason.BREEDING);
            h.assertTrue(cow.getBreedOffspring(w,mate)!=null,"Renewable herd");
            cow.discard();
        } finally{w.removeBlock(at,false);w.removeBlock(at.below(),false);}
        h.succeed();
    }

    @GameTest
    public void cloverBedRegrowsWithoutLosingItsSeed(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(BlockPos.ZERO).atY(196);
        var p=TestPlayers.survivor(h);
        w.setBlockAndUpdate(at,BED.defaultBlockState());
        w.setBlockAndUpdate(at.east(),LunarChoir.LIGHT.defaultBlockState());
        h.runAfterDelay(12,()->{
            try{
                for(int harvest=1;harvest<=2;harvest++){
                    for(int i=0;i<3;i++)w.getBlockState(at).randomTick(w,at,w.getRandom());
                    ChoirGameTests.press(p,at);ChoirGameTests.press(p,at);
                    h.assertTrue(w.getBlockState(at).getValue(AGE)==0 && p.getInventory().countItem(CLOVER)==3*harvest,"One ripe harvest");
                }
            } finally{w.removeBlock(at,false);w.removeBlock(at.east(),false);}
            h.succeed();
        });
    }

    @GameTest
    public void connectedBaysKeepSeparateWheelsAndTimers(GameTestHelper h) {
        var w = h.getLevel();
        var player = TestPlayers.survivor(h);
        var center = h.absolutePos(BlockPos.ZERO).above(30);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var side = front.getClockWise();
            var left = center.relative(side);
            var right = center.relative(side.getOpposite());
            var middle = RACK.defaultBlockState().setValue(StationFittings.FACE,front);
            w.setBlockAndUpdate(center,middle);
            var active = (Creamery)w.getBlockEntity(center);
            active.setItem(INPUT,new ItemStack(FRESH));
            run(w,active,46);
            int remaining = active.remaining();
            h.assertTrue(active.batch()==Batch.SWISS && remaining==44,"Airing wheel at halfway");
            player.setYRot(front.getOpposite().toYRot());
            for (var pos : java.util.List.of(left,right)) {
                w.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
                var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false);
                player.setItemInHand(HAND,new ItemStack(RACK));
                var ctx = new net.minecraft.world.item.context.BlockPlaceContext(new UseOnContext(player,HAND,hit));
                w.setBlockAndUpdate(pos,RACK.getStateForPlacement(ctx));
            }
            var row = w.getBlockState(center);
            h.assertTrue(row.getValue(AgingRack.LEFT) && row.getValue(AgingRack.RIGHT),"Middle joins both sides " + front);
            h.assertTrue(w.getBlockState(left).getValue(AgingRack.RIGHT) && !w.getBlockState(left).getValue(AgingRack.LEFT),
                    "Placement caps the outer end");
            var mirrored = w.getBlockState(left).mirror(Mirror.LEFT_RIGHT);
            h.assertTrue(mirrored.getValue(AgingRack.LEFT) && !mirrored.getValue(AgingRack.RIGHT),"Mirror swaps end posts");
            var other = (Creamery)w.getBlockEntity(right);
            h.assertTrue(HopperBlockEntity.addItem(null,other,new ItemStack(FRESH),Direction.UP).isEmpty(),"Feed right bay");
            run(w,other,90);
            h.assertTrue(other.removeItem(OUT,1).is(SWISS_WHEEL.asItem()) && other.getItem(OUT).isEmpty(),"One independent output");
            w.removeBlock(left,false);
            w.setBlockAndUpdate(right,middle.setValue(StationFittings.FACE,front.getOpposite()));
            row=w.getBlockState(center);
            h.assertTrue(!row.getValue(AgingRack.LEFT) && !row.getValue(AgingRack.RIGHT),"Split and reversed bays have end posts");
            h.assertTrue(w.getBlockEntity(center)==active && active.remaining()==remaining && row.getValue(VIEW)==2,
                    "Join changes keep wheel, stage and elapsed time");
            run(w,active,remaining);
            h.assertTrue(active.removeItem(OUT,1).is(SWISS_WHEEL.asItem()) && active.isEmpty(),"Original wheel completes once");
            for (var pos : java.util.List.of(center,right,left.below(),right.below())) w.removeBlock(pos,false);
        }
        h.succeed();
    }

    @GameTest
    public void twoFarmersAndAHopperCanOnlyCollectOneWheel(GameTestHelper h) {
        var w=h.getLevel();
        var at=h.absolutePos(BlockPos.ZERO).atY(199);
        var owner=TestPlayers.survivor(h);
        var helper=TestPlayers.survivor(h);
        near(owner,at);
        near(helper,at);
        try {
            var rack=put(w,at,RACK);
            w.setBlockAndUpdate(at.east(),RACK.defaultBlockState());
            w.setBlockAndUpdate(at.below(),Blocks.HOPPER.defaultBlockState());
            var hopper=(HopperBlockEntity)w.getBlockEntity(at.below());
            click(owner,at,new ItemStack(FRESH));
            run(w,rack,90);
            click(helper,at,ItemStack.EMPTY);
            click(owner,at,ItemStack.EMPTY);
            h.assertTrue(!HopperBlockEntity.suckInItems(w,hopper),"Hand collection already claimed this wheel");
            h.assertTrue(count(helper,SWISS_WHEEL)==1 && count(owner,SWISS_WHEEL)==0,"Helper receives it exactly once");
            click(owner,at,new ItemStack(FRESH));
            run(w,rack,90);
            h.assertTrue(HopperBlockEntity.suckInItems(w,hopper),"Hopper can collect the next wheel first");
            click(owner,at,ItemStack.EMPTY);
            h.assertTrue(count(owner,SWISS_WHEEL)==0 && hopper.countItem(SWISS_WHEEL.asItem())==1 && rack.isEmpty(),
                    "Second wheel is only in the hopper");
        } finally {
            w.removeBlock(at.east(),false);
            w.removeBlock(at,false);
            w.removeBlock(at.below(),false);
        }
        h.succeed();
    }
}
