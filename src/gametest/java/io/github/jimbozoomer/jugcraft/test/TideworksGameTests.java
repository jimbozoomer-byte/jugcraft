package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.Tides;
import io.github.jimbozoomer.jugcraft.agriculture.Tideworks;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.machine.JugcraftMachines;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TideworksGameTests {
    private static final BlockPos AT=new BlockPos(4,4,4);
    private static final String ARENA="jugcraft-test:tatterlace_arena";
    private static Block piece(String id) { return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("tidal_"+id)); }
    private void basin(GameTestHelper h) {
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            h.setBlock(AT.offset(x,-3,z),Blocks.STONE);
            h.setBlock(AT.offset(x,-2,z),x==0 && z==0 ? Blocks.WATER : Blocks.STONE);
            h.setBlock(AT.offset(x,-1,z),Math.abs(x)<2 && Math.abs(z)<2 ? Blocks.WATER : Blocks.STONE);
        }
        h.setBlock(AT,piece("generator"));
    }

    @GameTest(maxTicks=40)
    public void fullCycleForecastAndDawnBoundaries(GameTestHelper h) {
        h.assertTrue(Tides.clock(0).equals("06:00") && Tides.clock(-6000).equals("00:00"),"Use the Minecraft dawn clock");
        h.assertTrue(Tides.peak(0,true)==72 && Tides.peak(96000,true)==72 && Tides.peak(48000,false)==20,"Spring and neap peaks");
        h.assertTrue(Tides.height(0)==15 && Tides.output(0,false)==12 && Tides.signal(0,true)<15,"Slack is distinct from peak flow");
        for(long t=-96000;t<=192000;t+=43) {
            h.assertTrue(Tides.output(t,true)==Tides.output(t+192000,true) && Tides.height(t)==Tides.height(t+192000),"Lunar repeat");
            h.assertTrue(Tides.output(t,true)>Tides.output(t,false) && Tides.output(t,true)<=72,"Bounded coastal bonus");
            long hi=Tides.next(t,true),lo=Tides.next(t,false);
            h.assertTrue(hi>t && lo>t && hi-t<=13715 && lo-t<=13715,"Next turn is ahead by at most one tide");
            h.assertTrue(Tides.height(hi)==15 && Tides.height(lo)==0 && !Tides.rising(hi) && Tides.rising(lo),"Turns match plot");
        }
        h.succeed();
    }

    @GameTest(structure=ARENA,maxTicks=110)
    public void stationRequiresStillWaterPausesSavesAndOnlyExports(GameTestHelper h) {
        basin(h);
        var l=h.getLevel();
        var pos=h.absolutePos(AT);
        h.assertTrue(Tideworks.check(l,pos).isEmpty(),"Still basin works inland under a roof");
        h.setBlock(AT.below(2),Blocks.STONE);
        h.assertTrue(Tideworks.check(l,pos).contains("Deepen"),"Center depth matters");
        h.setBlock(AT.below(2),Blocks.WATER);
        h.setBlock(AT.below().west(),Blocks.STONE);
        h.assertTrue(!Tideworks.check(l,pos).isEmpty(),"No missing intake tiles");
        h.setBlock(AT.below().west(),Blocks.WATER);
        h.setBlock(AT.above(2),Blocks.STONE);
        h.runAfterDelay(24,()->{
            var power=EnergyStorage.SIDED.find(l,pos,Direction.NORTH);
            h.assertTrue(power!=null && power.getAmount()>0 && !power.supportsInsertion(),"Generates export-only JE");
            h.assertTrue(l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Animated running state");
            h.setBlock(AT.west(),Blocks.REDSTONE_BLOCK);
            h.runAfterDelay(22,()->{
                long paused=power.getAmount();
                h.assertTrue(!l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Redstone stops rotor");
                h.runAfterDelay(23,()->{
                    h.assertTrue(power.getAmount()==paused,"Paused generation");
                    var registry=l.registryAccess();
                    var saved=l.getBlockEntity(pos).saveWithoutMetadata(registry);
                    h.setBlock(AT,Blocks.AIR);
                    h.setBlock(AT,piece("generator"));
                    l.getBlockEntity(pos).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,registry,saved));
                    var restored=EnergyStorage.SIDED.find(l,pos,Direction.UP);
                    h.assertTrue(restored.getAmount()==paused,"Exact stored JE across reload");
                    var sink=new SimpleEnergyStorage(2000,2000,0,()->{});
                    h.assertTrue(EnergyNetworks.move(restored,sink,300)==128 && restored.getAmount()==paused-128,
                            "Bounded extraction works during a pause");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(structure=ARENA,maxTicks=90)
    public void placeDirectlyOnWaterWithoutLosingTheSource(GameTestHelper h) {
        basin(h);
        var l=h.getLevel();
        var pos=h.absolutePos(AT);
        h.setBlock(AT,Blocks.AIR);
        var p=TestPlayers.survivor(h);
        p.snapTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,0,90);
        for(String id:new String[]{"buoy","generator"}) {
            var item=new ItemStack(piece(id));
            p.setItemInHand(InteractionHand.MAIN_HAND,item);
            item.getItem().use(l,p,InteractionHand.MAIN_HAND);
            h.assertTrue(l.getBlockState(pos).is(piece(id)) && l.getBlockState(pos.below()).is(Blocks.WATER)
                    && item.isEmpty(),"Float "+id+" using exactly one item");
            h.setBlock(AT,Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest(structure=ARENA,maxTicks=90)
    public void stationFeedsAnExistingMachineAcrossCopperCable(GameTestHelper h) {
        basin(h);
        h.setBlock(AT.east(2),JugcraftMachines.MACHINES.get(MachineKind.CRUSHER));
        h.setBlock(AT.east(),JugcraftMachines.COPPER_CABLE);
        h.runAfterDelay(40,()->{
            var power=EnergyStorage.SIDED.find(h.getLevel(),h.absolutePos(AT.east(2)),Direction.WEST);
            h.assertTrue(power!=null && power.getAmount()>0,"A real cable carries tidal energy into the crusher");
            h.succeed();
        });
    }

    @GameTest(structure=ARENA,maxTicks=80)
    public void gaugeSwitchesComparatorModeAndBellTracksHighWater(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var l=h.getLevel();
        var pos=h.absolutePos(AT);
        p.setPos(Vec3.atBottomCenterOf(pos.north()));
        h.setBlock(AT,piece("gauge"));
        h.setBlock(AT.east(),piece("bell"));
        h.runAfterDelay(24,()->{
            var s=l.getBlockState(pos);
            h.assertTrue(!s.getValue(Tideworks.CURRENT) && Math.abs(s.getValue(Tideworks.DIAL)-Tides.height(Sky.time(l)))<=1,"Default height");
            p.setShiftKeyDown(true);
            s.useWithoutItem(l,p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
            var current=l.getBlockState(pos);
            h.assertTrue(current.getValue(Tideworks.CURRENT) && current.getValue(Tideworks.DIAL)==Tides.signal(Sky.time(l),true),"Gold dial follows current");
            var bell=l.getBlockState(pos.east());
            int signal=bell.getSignal(l,pos.east(),Direction.SOUTH);
            h.assertTrue(signal==(bell.getValue(BlockStateProperties.LIT)?15:0),"Bell lamp and redstone agree");
            h.succeed();
        });
    }
}
