package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.train.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

public class RailwayGameTests {
    private static final String ARENA="jugcraft-test:tatterlace_arena";
    private static final BlockPos STOP=new BlockPos(12,1,24);
    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("railway_"+id));
    }
    private static void line(GameTestHelper h,int y) {
        for(int z=2;z<46;z++) {
            var p=new BlockPos(12,y,z);
            h.setBlock(p,p.equals(STOP)?block("station_bed"):Blocks.STONE);
            h.setBlock(p.above(),Blocks.RAIL);
        }
    }
    private static <T extends TrainCar> T put(GameTestHelper h,T car,int y,int z) {
        var l=h.getLevel();
        car.place(TrackPoint.onRail(l,h.absolutePos(new BlockPos(12,y+1,z)),new Vec3(0,0,1)));
        l.addFreshEntity(car);
        return car;
    }
    private static Locomotive engine(GameTestHelper h,int y,int z,int notch) {
        var e=put(h,new Locomotive(JugcraftTrains.LOCOMOTIVE,h.getLevel()),y,z);
        e.setFuel(4000);
        e.setNotch(notch);
        return e;
    }
    private static boolean stopped(GameTestHelper h,Locomotive e) {
        return e.speed()==0 && h.absolutePos(STOP.above()).equals(e.track().rail()) && Math.abs(e.track().t()-.5)<.00001;
    }
    private static int aspect(GameTestHelper h,BlockPos p) {
        return h.getLevel().getBlockState(h.absolutePos(p)).getValue(Railway.ASPECT);
    }
    @GameTest(structure=ARENA,maxTicks=440)
    public void boardsWithoutBurningFuelSavesAndLeavesAgain(GameTestHelper h) {
        var l=h.getLevel();
        line(h,1);
        var signal=STOP.east(3).above();
        h.setBlock(signal,block("signal"));
        var e=engine(h,1,5,4);
        h.runAfterDelay(45,()->h.assertTrue(aspect(h,signal)==1,"Clear approach"));
        h.runAfterDelay(140,()->{
            h.assertTrue(stopped(h,e),"Full speed train should brake to the middle of the bed, at "+e.track()+" speed "+e.speed());
            h.assertTrue(aspect(h,signal)==2,"Boarding lamp");
            var save=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,l.registryAccess());
            e.saveWithoutId(save);
            int fuel=e.fuel();
            e.discard();
            var copy=new Locomotive(JugcraftTrains.LOCOMOTIVE,l);
            copy.load(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),save.buildResult()));
            l.addFreshEntity(copy);
            h.runAfterDelay(110,()->h.assertTrue(stopped(h,copy)&&copy.fuel()==fuel,"Saved boarding and no idle burn"));
            h.runAfterDelay(190,()->{
                h.assertTrue(copy.getZ()>h.absolutePos(STOP).getZ()+1 && copy.speed()>0 && copy.notch()==4,"Resume original notch on time");
                h.succeed();
            });
        });
    }
    @GameTest(structure=ARENA,maxTicks=430)
    public void redHoldsReverseOnlyOnTheMatchingLevel(GameTestHelper h) {
        line(h,1);
        line(h,7);
        var signal=STOP.east(4).above(2);
        h.setBlock(signal,block("board"));
        h.setBlock(STOP.west(),Blocks.REDSTONE_BLOCK);
        var low=engine(h,1,37,-2);
        var high=engine(h,7,37,-2);
        h.runAfterDelay(145,()->{
            h.assertTrue(stopped(h,low)&&aspect(h,signal)==3,"Reverse train must obey red");
            h.assertTrue(high.getZ()<h.absolutePos(STOP).getZ()-2,"Overpass must stay clear");
        });
        h.runAfterDelay(337,()->{
            h.assertTrue(stopped(h,low),"Still held after boarding");
            h.setBlock(STOP.west(),Blocks.AIR);
        });
        h.runAfterDelay(370,()->{
            h.assertTrue(low.speed()<0 && aspect(h,signal)==1,"Depart in reverse on clear");
            h.succeed();
        });
    }
    @GameTest(structure=ARENA)
    public void editRequiresSightAndCurrentPlan(GameTestHelper h) {
        line(h,1);
        var p=TestPlayers.survivor(h);
        var bed=h.absolutePos(STOP);
        var dim=p.level().dimension().identifier().toString();
        var next=new Railway.Plan("Night Mail",5,3,0);
        h.assertTrue(next.departure(17899,100)==18000 && next.departure(17901,100)==21000,"Board before departure and roll late arrivals forward");
        h.assertTrue(Railway.clock(18000).equals("00:00") && Railway.clock(23999).equals("05:59"),"Midnight and dawn");
        h.assertTrue(!new Railway.Plan("bad",0,2,96).valid(),"Invalid signal schedule");
        var change=new Railway.Edit(dim,bed,bed,Railway.Plan.DEFAULT,next);
        p.setPos(Vec3.atCenterOf(bed.east(3).below()));
        p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(bed));
        h.setBlock(STOP.east(),Blocks.STONE);
        h.assertTrue(!Railway.edit(p,change),"Cannot edit through a wall");
        // Respect the real edit cooldown so each rejection exercises the intended check.
        h.setBlock(STOP.east(),Blocks.AIR);
        h.setBlock(STOP.east(3).below(),Blocks.STONE);
        h.runAfterDelay(6,()->{
            p.setPos(Vec3.atCenterOf(bed.east(3).below()));
            p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(bed));
            h.assertTrue(Railway.edit(p,change),"Owner can edit the exposed bed");
        });
        h.runAfterDelay(12,()->{
            p.setPos(Vec3.atCenterOf(bed.east(3).below()));
            p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(bed));
            h.assertTrue(!Railway.edit(p,change),"Stale board cannot overwrite a newer plan");
            h.assertTrue(((Railway.Stop)p.level().getBlockEntity(bed)).plan().equals(next),"Edited plan stored");
            h.succeed();
        });
    }
    @GameTest(structure=ARENA,maxTicks=300)
    public void aFutureServiceHoldsAfterBoardingAndRemovingTheBedReleasesIt(GameTestHelper h) {
        line(h,1);
        var l=h.getLevel();
        var p=TestPlayers.survivor(h);
        var bed=h.absolutePos(STOP);
        p.setPos(Vec3.atCenterOf(bed.east(3).below()));
        p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(bed));
        int quarter=(int)Math.floorMod(Math.floorDiv(l.getOverworldClockTime()+6000,250L)+20,96L);
        var later=new Railway.Plan("Late service",5,24,quarter);
        h.assertTrue(Railway.edit(p,new Railway.Edit(l.dimension().identifier().toString(),bed,bed,Railway.Plan.DEFAULT,later)),"Set future departure");
        var e=engine(h,1,16,4);
        h.runAfterDelay(222,()->{
            h.assertTrue(stopped(h,e),"Remain until departure, even after five seconds of boarding");
            h.setBlock(STOP,Blocks.STONE);
        });
        h.runAfterDelay(250,()->{
            h.assertTrue(e.speed()>0,"Replacing the controller with an ordinary support releases a live throttle");
            h.succeed();
        });
    }
    @GameTest(structure=ARENA,maxTicks=65)
    public void benchesJoinAtBothEndsAndAnAmbiguousBoardGoesDark(GameTestHelper h) {
        line(h,1);
        var pos=STOP.east(2).above();
        h.setBlock(pos,block("board"));
        h.setBlock(STOP.east(4),block("station_bed"));
        var center=STOP.west(5);
        for(var d:Direction.Plane.HORIZONTAL) {
            var here=center.relative(d,3);
            var side=d.getClockWise();
            var state=block("bench").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,d);
            h.setBlock(here,state);
            h.setBlock(here.relative(side),state);
            h.setBlock(here.relative(side.getOpposite()),state);
            var joined=h.getLevel().getBlockState(h.absolutePos(here));
            for(String key:new String[]{"clockwise","counterclockwise"}) {
                var prop=joined.getBlock().getStateDefinition().getProperty(key);
                h.assertTrue(Boolean.TRUE.equals(joined.getValue(prop)),"Bench arm should disappear on "+key+" side facing "+d);
            }
        }
        h.runAfterDelay(24,()->{
            h.assertTrue(aspect(h,pos)==0,"Equal distance is ambiguous");
            h.setBlock(STOP.east(4),Blocks.AIR);
        });
        h.runAfterDelay(49,()->{
            h.assertTrue(aspect(h,pos)==1,"A single linked bed is clear");
            h.succeed();
        });
    }
    @GameTest(structure=ARENA,maxTicks=180)
    public void freightNeedsConsentAndMovesOnlyMatchingGoodsThatFit(GameTestHelper h) {
        line(h,1);
        var l=h.getLevel();
        var w=put(h,new CargoWagon(JugcraftTrains.CARGO_WAGON,l),1,24);
        var p=TestPlayers.survivor(h);
        p.setPos(w.getX()+1,w.getY(),w.getZ()-2);
        var a=STOP.above().east(2);
        var b=STOP.above(2).west(2);
        h.setBlock(a,block("loader").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        h.setBlock(b,block("unloader").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
        h.setBlock(a.east(),Blocks.BARREL);
        h.setBlock(b.west(),Blocks.BARREL);
        h.setBlock(b.above(),Blocks.REDSTONE_BLOCK);
        var from=(Container)l.getBlockEntity(h.absolutePos(a.east()));
        var to=(Container)l.getBlockEntity(h.absolutePos(b.west()));
        from.setItem(0,new ItemStack(Items.DIRT,9));
        from.setItem(1,new ItemStack(Items.DIAMOND,12));
        for(int i=0;i<to.getContainerSize();i++)to.setItem(i,new ItemStack(Items.DIRT,64));
        to.setItem(0,new ItemStack(Items.DIAMOND,61));
        var pos=h.absolutePos(a);
        var stack=new ItemStack(Items.DIAMOND);
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        l.getBlockState(pos).useItemOn(stack,l,p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
        h.runAfterDelay(32,()->{
            h.assertTrue(from.getItem(1).getCount()==12 && w.cargo().isEmpty(),"Opt out by default");
            p.setShiftKeyDown(true);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block("loader")));
            w.use(p,InteractionHand.MAIN_HAND);
            h.assertTrue(w.freightEnabled(),"Opt in with a chute");
        });
        h.runAfterDelay(68,()->{
            h.assertTrue(from.getItem(0).getCount()==9 && from.getItem(1).isEmpty() && w.cargo().countItem(Items.DIAMOND)==12,"Filter and pause");
            h.setBlock(b.above(),Blocks.AIR);
        });
        h.runAfterDelay(108,()->{
            h.assertTrue(to.getItem(0).getCount()==64 && w.cargo().countItem(Items.DIAMOND)==9,"Transfer only what fits");
            h.succeed();
        });
    }
}
