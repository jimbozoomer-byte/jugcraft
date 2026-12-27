package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import java.util.Set;
import static io.github.jimbozoomer.jugcraft.space.DriftBelt.*;

public final class DriftBeltGameTests {
    @GameTest public void ferryRemembersIndividualDocks(GameTestHelper h){
        var w=h.getLevel();
        var first=TestPlayers.survivor(h);var second=TestPlayers.survivor(h);
        var a=h.absolutePos(new BlockPos(1,2,1));var b=a.east(30);
        HarborPassage.sailed(first,a);HarborPassage.sailed(second,b);
        h.assertTrue(a.equals(HarborPassage.lastDock(first)) && b.equals(HarborPassage.lastDock(second)),
                "Each crewmember has their own Overworld address");
        HarborPassage.sailed(first,b.east());
        h.assertTrue(b.east().equals(HarborPassage.lastDock(first)) && b.equals(HarborPassage.lastDock(second)),
                "A later launch updates just its own travelers");
        h.assertTrue(!HarborPassage.reserve(first,a),"A copy at home cannot book passage");
        var belt=w.getServer().getLevel(Spaceflight.BELT);
        if(belt!=null){
            var c=DriftHarbor.center(belt.getSeed(),a);
            h.assertTrue(HarborPassage.publicCounter(belt,c.offset(-1,1,-6)) && HarborPassage.publicCounter(belt,c.offset(1,1,-6))
                    && !HarborPassage.publicCounter(belt,c.offset(-12,1,-5)),"Only the pair of harbor desks sell passage");
        }
        h.succeed();
    }

    private static void visit(ServerPlayer p,ServerLevel w,BlockPos at){
        w.getChunkAt(at); // Mock connections do not tick player view tickets.
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,true);
        p.hasChangedDimension();
    }
    private static void passage(ServerPlayer p){
        p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"jugcraft passage");
    }

    @GameTest(maxTicks=140) public void strandedCrewReturnsWithoutMovingTheShip(GameTestHelper h){
        var home=h.getLevel();
        var orbit=home.getServer().getLevel(Spaceflight.ORBIT);
        if(orbit==null){h.succeed();return;}
        var pilot=TestPlayers.survivor(h);
        var crew=TestPlayers.survivor(h);
        var dock=h.absolutePos(BlockPos.ZERO).atY(185);
        var old=home.getBlockState(dock.below());
        home.setBlockAndUpdate(dock.below(),Spaceflight.PAD.defaultBlockState());
        HarborPassage.sailed(crew,dock);
        HarborPassage.sailed(pilot,dock.east(20));
        var at=new BlockPos(235,152,-170);
        visit(pilot,orbit,at);
        visit(crew,orbit,at.north(3));
        var witness=TestPlayers.survivor(h);
        visit(witness,orbit,at.east(6));
        var ship=Spaceflight.LANDER.create(orbit,EntitySpawnReason.EVENT);
        ship.snapTo(Vec3.atBottomCenterOf(at));
        ship.hold.setItem(0,new ItemStack(Spaceflight.FUEL,2));
        ship.hold.setItem(1,new ItemStack(Spaceflight.HULL,13));
        h.assertTrue(orbit.addFreshEntity(ship),"Spawn the stranded lander");
        ship.interact(pilot,InteractionHand.MAIN_HAND,Vec3.ZERO);
        ship.interact(crew,InteractionHand.MAIN_HAND,Vec3.ZERO);
        h.assertTrue(ship.guest()==crew && !HarborPassage.fromExit(crew),"No ferry while mounted");
        TestPlayers.leave(pilot);
        h.assertTrue(ship.isAlive() && crew.getVehicle()==ship,"The second rider keeps the ship present");
        crew.stopRiding();
        h.assertTrue(at.equals(FlightReading.last(crew)),"Dismount saved the crew member's exit");
        crew.snapTo(Vec3.atBottomCenterOf(at.north(3)));
        crew.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Spaceflight.WINDOW,3));
        passage(crew);
        h.runAfterDelay(90,()->{
            h.assertTrue(crew.level()==orbit,"Five seconds are required");
            passage(crew);
        });
        h.runAfterDelay(107,()->{
            try{
                h.assertTrue(crew.level()==home && crew.blockPosition().equals(dock),
                        "A repeated command neither restarts the timer nor uses the pilot's dock");
                h.assertTrue(crew.getInventory().countItem(Spaceflight.WINDOW.asItem())==3,
                        "The passenger keeps all three windows: "+crew.getMainHandItem());
                h.assertTrue(witness.level()==orbit && ship.level()==orbit && ship.isAlive(),
                        "The unbooked witness and ship remain in orbit: "+ship.getRemovalReason());
                h.assertTrue(ship.fuel()==2 && ship.hold.getItem(1).getCount()==13
                        && ship.owns(pilot) && !ship.owns(crew),"The hold, fuel and captain stay with the ship");
            }finally{
                ship.discard();
                home.setBlockAndUpdate(dock.below(),old);
            }
            h.succeed();
        });
    }

    @GameTest(maxTicks=140) public void exitBookingsCannotFollowAnotherWorldOrTraveler(GameTestHelper h){
        var server=h.getLevel().getServer();
        var moon=server.getLevel(Spaceflight.MOON);
        var mars=server.getLevel(Spaceflight.MARS);
        if(moon==null || mars==null){h.succeed();return;}
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        var at=new BlockPos(233,183,222);
        visit(a,moon,at);
        visit(b,moon,at);
        FlightReading.left(a,moon,at);
        h.assertTrue(!HarborPassage.fromExit(b),"No boarding on another traveler's exit");
        a.snapTo(Vec3.atBottomCenterOf(at.above(6)));
        h.assertTrue(!HarborPassage.fromExit(a),"Range includes height");
        a.snapTo(Vec3.atBottomCenterOf(at));
        h.assertTrue(HarborPassage.fromExit(a),"Reserve on the Moon");
        visit(a,mars,at);
        FlightReading.left(a,mars,at);
        visit(b,mars,at);
        FlightReading.left(b,mars,at);
        h.assertTrue(HarborPassage.fromExit(b),"Reserve on Mars");
        b.snapTo(Vec3.atBottomCenterOf(at.south(6)));
        h.runAfterDelay(6,()->b.snapTo(Vec3.atBottomCenterOf(at)));
        h.runAfterDelay(107,()->{
            h.assertTrue(a.level()==mars && b.level()==mars,"Changing world or stepping away cancels boarding");
            h.succeed();
        });
    }

    @GameTest public void oldChartActionsAndBeltBerth(GameTestHelper h) {
        for(var port:Port.values())
            h.assertTrue(Port.fromButton(port.chartButton())==port,"Round-trip chart action for "+port);
        h.assertTrue(Port.fromButton(4)==null && Port.fromButton(5)==null,"Foundation and cancel keep their protocol IDs");
        var w=h.getLevel().getServer().getLevel(Spaceflight.BELT);
        if(w!=null) {
            var from=new BlockPos(1556,20,89);
            var c=DriftHarbor.center(w.getSeed(),from);
            var berth=DriftHarbor.berth(w.getSeed(),from);
            var arrival=Port.BELT.approach(w,berth);
            h.assertTrue(arrival!=null && Math.abs(arrival.y-(c.getY()+21))<.1,"First approach "+arrival+" expecting deck "+berth+" on "+w.getBlockState(berth.below())+" height "+w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,berth.getX(),berth.getZ()));
            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)
                h.assertTrue(w.getBlockState(berth.offset(dx,-1,dz)).is(DECK),"A full landing footprint");
            for(int x=-43;x<=43;x++) {
                var p=c.offset(x,0,4);w.getChunkAt(p);
                h.assertTrue(!w.getBlockState(p).isAir() && w.isEmptyBlock(p.above()) && w.isEmptyBlock(p.above(2)),
                    "Walking route from the wreck to the mine at "+p);
            }
            var pot=c.offset(8,3,-8);
            h.assertTrue(w.getBlockState(pot).is(GARDEN) && w.getBlockState(pot.above()).is(BRINE),"Ice-fed gallery");
            h.assertTrue(w.isEmptyBlock(c.offset(0,-32,0)),"Open vacuum beneath the harbor");
            h.assertTrue(Spaceflight.vacuum(w) && Spaceflight.microgravity(w),"Belt suit and controls");
        }
        h.succeed();
    }

    @GameTest public void glasshouseBerthAndBeds(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.BELT);
        if(w==null){h.succeed();return;}
        var c=DriftHarbor.center(w.getSeed(),new BlockPos(-3200,0,2100));
        var pad=DriftGlasshouse.berth(c);
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
            var pos=pad.offset(u,0,v);w.getChunkAt(pos);
            h.assertTrue(w.getBlockState(pos.below()).is(DECK) && w.isEmptyBlock(pos) && w.isEmptyBlock(pos.above(2)),
                    "Glasshouse landing space at "+pos);
        }
        for(int v=-8;v<=11;v++){
            var pos=c.offset(51,4,v-44);w.getChunkAt(pos);
            h.assertTrue(w.getBlockState(pos.below()).is(DECK) && w.isEmptyBlock(pos) && w.isEmptyBlock(pos.above()),
                    "Walk to the growing beds at "+pos);
        }
        int ripe=0,empty=0;
        for(int x:new int[]{46,55})for(int v=-8;v<=3;v+=3){
            var pos=c.offset(x,4,v-44);w.getChunkAt(pos);
            if(MineralBeds.atStage(w,pos,0))empty++;
            if(MineralBeds.atStage(w,pos,3))ripe++;
        }
        h.assertTrue(empty==2 && ripe==2,"Different ages on both growing benches "+empty+"/"+ripe);
        h.succeed();
    }

    @GameTest public void micaCuttingsAndSharing(GameTestHelper h){
        var w=h.getLevel();var pos=h.absolutePos(new BlockPos(1,2,1));
        var first=TestPlayers.survivor(h);var second=TestPlayers.survivor(h);
        w.setBlockAndUpdate(pos.below(),BRECCIA.defaultBlockState());
        w.setBlockAndUpdate(pos,MineralBeds.BED.defaultBlockState());
        first.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MineralBeds.FAN));
        ChoirGameTests.use(first,pos);
        h.assertTrue(!first.getMainHandItem().isEmpty(),"A dry bed keeps the cutting");
        w.setBlockAndUpdate(pos.below(),SEAM.defaultBlockState());
        ChoirGameTests.use(first,pos);
        h.assertTrue(first.getMainHandItem().isEmpty() && MineralBeds.atStage(w,pos,1),"One cutting takes");
        w.setBlockAndUpdate(pos.below(),BRECCIA.defaultBlockState());
        w.getBlockState(pos).randomTick(w,pos,w.getRandom());
        h.assertTrue(w.getBlockState(pos).getValue(MineralBeds.CROP)==1,"Dry substrate stalls growth");
        w.setBlockAndUpdate(pos.below(),BRINE.defaultBlockState());
        for(int i=0;i<2;i++)w.getBlockState(pos).randomTick(w,pos,w.getRandom());
        ChoirGameTests.use(second,pos);ChoirGameTests.use(first,pos);
        h.assertTrue(second.getInventory().countItem(MineralBeds.FAN)==2 && first.getInventory().countItem(MineralBeds.FAN)==0
                && MineralBeds.atStage(w,pos,1),"One harvest leaves a rooted bed for the next player");
        h.succeed();
    }

    @GameTest(maxTicks=480) public void burrowbeeCarriesSporesBetweenBeds(GameTestHelper h){
        var w=h.getLevel();
        var start=h.absolutePos(new BlockPos(1,3,1));
        var donor=start.east();var receiver=start.west();
        for(var floor:BlockPos.betweenClosed(start.offset(-3,-1,-2),start.offset(3,-1,2))){
            w.setBlockAndUpdate(floor,SEAM.defaultBlockState());
            boolean edge=Math.abs(floor.getX()-start.getX())==3 || Math.abs(floor.getZ()-start.getZ())==2;
            w.setBlockAndUpdate(floor.above(),(edge?Blocks.GLASS:Blocks.AIR).defaultBlockState());
            w.setBlockAndUpdate(floor.above(2),(edge?Blocks.GLASS:Blocks.AIR).defaultBlockState());
        }
        w.setBlockAndUpdate(donor,MineralBeds.BED.defaultBlockState().setValue(MineralBeds.CROP,3));
        w.setBlockAndUpdate(receiver,MineralBeds.BED.defaultBlockState());
        var bee=DriftCrew.BEE.create(w,EntitySpawnReason.EVENT);
        bee.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(start),0,0);w.addFreshEntity(bee);
        boolean[] loaded={false};
        h.succeedWhen(()->{
            if(bee.spores() && !loaded[0]){
                var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
                bee.saveWithoutId(saved);var restored=DriftCrew.BEE.create(w,EntitySpawnReason.LOAD);
                restored.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),saved.buildResult()));
                h.assertTrue(restored.spores(),"A loaded worker keeps the spores");loaded[0]=true;
            }
            h.assertTrue(loaded[0] && w.getBlockState(receiver).getValue(MineralBeds.CROP)>0 && !bee.spores(),"Worker seeded the second bed. Alive "+bee.isAlive()+" at "+bee.position()+" donor "+donor+" receiver "+receiver+" loaded once "+loaded[0]+" spores "+bee.spores()+" digging "+bee.digging()+" stages "+w.getBlockState(donor)+"/"+w.getBlockState(receiver));
            h.assertTrue(MineralBeds.atStage(w,donor,3),"The donor can still be picked");
            bee.discard();
        });
    }

    @GameTest public void rootGardensNeedIceAndRegrow(GameTestHelper h) {
        var w=h.getLevel();
        var pos=h.absolutePos(new BlockPos(1,2,1));
        var first=TestPlayers.survivor(h);
        var second=TestPlayers.survivor(h);
        w.setBlockAndUpdate(pos.above(),BRECCIA.defaultBlockState());
        w.setBlockAndUpdate(pos,GARDEN.defaultBlockState());
        w.getBlockState(pos).randomTick(w,pos,w.getRandom());
        h.assertTrue(w.getBlockState(pos).getValue(RootSling.LENGTH)==0,"Dry rock cannot feed roots");
        w.setBlockAndUpdate(pos.above(),SEAM.defaultBlockState());
        for(int i=0;i<3;i++)w.getBlockState(pos).randomTick(w,pos,w.getRandom());
        ChoirGameTests.use(first,pos);
        ChoirGameTests.use(second,pos);
        h.assertTrue(first.getInventory().countItem(ROOT)==3 && second.getInventory().countItem(ROOT)==0
                && w.getBlockState(pos).getValue(RootSling.LENGTH)==0,"One harvest per mature sling");
        w.setBlockAndUpdate(pos.above(),BRINE.defaultBlockState());
        w.getBlockState(pos).randomTick(w,pos,w.getRandom());
        h.assertTrue(w.getBlockState(pos).getValue(RootSling.LENGTH)==1,"A harvested sling regrows");
        w.setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        h.assertTrue(w.isEmptyBlock(pos),"Breaking the anchor takes down the sling");
        h.succeed();
    }

    @GameTest public void fedGrazerRemembersItsSingleMolt(GameTestHelper h) {
        var w=h.getLevel();
        var grazer=DriftCrew.GRAZER.create(w,EntitySpawnReason.TRIGGERED);
        var first=TestPlayers.survivor(h);
        var second=TestPlayers.survivor(h);
        var pen=h.absolutePos(new BlockPos(2,1,2));
        grazer.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pen));
        for(var owner:new ServerPlayer[]{first,second}){
            owner.teleportTo(w,pen.getX()+.5,pen.getY(),pen.getZ()+1.5,Set.of(),180,15,true);
            owner.getInventory().setSelectedSlot(8);
            owner.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        }
        grazer.mobInteract(first,InteractionHand.MAIN_HAND);
        grazer.mobInteract(second,InteractionHand.MAIN_HAND);
        h.assertTrue(first.getInventory().countItem(PLATE)==2 && second.getInventory().countItem(PLATE)==0
                && !grazer.loose(),"One scale harvest shared between two ranchers: "+first.getInventory().countItem(PLATE)
                +"/"+second.getInventory().countItem(PLATE)+", loose "+grazer.loose());
        first.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ROOT));
        long due=w.getServer().overworld().getGameTime()+StoneGrazer.GROW_TICKS;
        grazer.mobInteract(first,InteractionHand.MAIN_HAND);
        h.assertTrue(first.getMainHandItem().isEmpty(),"One root pays for a new molt");
        var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
        grazer.saveWithoutId(saved);
        var restored=DriftCrew.GRAZER.create(w,EntitySpawnReason.LOAD);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),saved.buildResult()));
        restored.updateMolt(due-1);
        h.assertTrue(!restored.loose(),"Reloading a fed grazer cannot skip the wait");
        restored.updateMolt(due);
        restored.mobInteract(second,InteractionHand.MAIN_HAND);
        h.assertTrue(second.getInventory().countItem(PLATE)==2 && !restored.loose(),"Fed adult regrew a harvest");
        var calf=grazer.getBreedOffspring(w,restored);
        calf.setBaby(true);
        calf.mobInteract(second,InteractionHand.MAIN_HAND);
        h.assertTrue(!calf.loose() && second.getInventory().countItem(PLATE)==2,"Calves grow up before molting");
        h.succeed();
    }

    @GameTest public void twoPilotsCanCopyTheSameManifest(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(Spaceflight.BELT);
        if(w==null){h.succeed();return;}
        var c=DriftHarbor.center(w.getSeed(),new BlockPos(-1500,0,700));
        var site=WreckLocker.site(c);
        w.getChunkAt(site);
        h.assertTrue(w.getBlockState(site).is(LOCKER),"Original locker in the broken haulage pier");
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        for(ServerPlayer p: new ServerPlayer[]{a,b}){
            p.teleportTo(w,site.getX()+.5,site.getY(),site.getZ()+2.5,Set.of(),180,20,true);
            ChoirGameTests.use(p,site);
            p.getInventory().setSelectedSlot(8);
            ChoirGameTests.use(p,site);
            h.assertTrue(p.getInventory().countItem(TALLY)==1,"A pilot cannot copy the same manifest twice");
        }
        h.assertTrue(GuildLedger.of(w).flags("tow_manifest/"+c.asLong()+"/"+a.getUUID())==1
                && GuildLedger.of(w).flags("tow_manifest/"+c.asLong()+"/"+b.getUUID())==1,"Independent visitor records");
        var replica=site.south();
        var original=w.getBlockState(replica);
        try{
            w.setBlockAndUpdate(replica,LOCKER.defaultBlockState());
            int before=b.getInventory().countItem(TALLY);
            ChoirGameTests.use(b,replica);
            h.assertTrue(b.getInventory().countItem(TALLY)==before,"Relocated props have no manifest");
        }finally{w.setBlockAndUpdate(replica,original);}
        var offers=HarborSalvager.stock();
        h.assertTrue(offers.stream().anyMatch(offer->offer.getResult().is(Spaceflight.AIR)
                && offer.satisfiedBy(new ItemStack(Spaceflight.CYLINDER),new ItemStack(PLATE))
                && !offer.satisfiedBy(ItemStack.EMPTY,new ItemStack(PLATE))),"A refill needs the empty cylinder");
        h.succeed();
    }

    @GameTest public void reusablePatternPaysForEachHullPanel(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(1,1,1));
        var w=h.getLevel();
        p.teleportTo(w,pos.getX()+.5,pos.getY(),pos.getZ()+2.5,Set.of(),180,15,true);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(HarborFittings.CUTTER_ROLL));
        w.setBlockAndUpdate(pos,DECK.defaultBlockState());
        ChoirGameTests.use(p,pos);
        h.assertTrue(w.getBlockState(pos).is(DECK),"Bare pattern needs a molt");
        p.getInventory().add(new ItemStack(PLATE,2));
        ChoirGameTests.use(p,pos);
        h.assertTrue(w.getBlockState(pos).is(HarborFittings.CUTTER) && p.getMainHandItem().is(HarborFittings.CUTTER_ROLL)
                && p.getInventory().countItem(PLATE)==1,"Paid one molt and kept the cutter roll");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(HarborFittings.HAULER_ROLL));
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                net.minecraft.core.Direction.UP,pos,false);
        p.gameMode.useItemOn(p,w,p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
        h.assertTrue(p.getInventory().countItem(PLATE)==1 && w.getBlockState(pos).is(HarborFittings.CUTTER),
                "Finished hull resists a second stamp");
        w.setBlockAndUpdate(pos,DECK.defaultBlockState());
        ChoirGameTests.use(p,pos);
        h.assertTrue(w.getBlockState(pos).is(HarborFittings.HAULER) && p.getInventory().countItem(PLATE)==0,
                "Ice tender roll applies its own livery");
        w.setBlockAndUpdate(pos,HarborFittings.PLATE.defaultBlockState());
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.PAPER));
        ChoirGameTests.use(p,pos);
        h.assertTrue(p.getMainHandItem().is(net.minecraft.world.item.Items.PAPER),"A decorative plate cannot make rubbings");
        h.succeed();
    }
}
