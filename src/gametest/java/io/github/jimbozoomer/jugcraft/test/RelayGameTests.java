package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.StockRelay;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import java.util.HashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.*;

public final class RelayGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(10,4,10);
    private static final FluidVariant WATER=FluidVariant.of(Fluids.WATER);

    @GameTest(structure=ROOM)
    public void everyThresholdAndHistory(GameTestHelper h) {
        for(int low=0;low<15;low++)for(int high=low+1;high<=15;high++)for(boolean fill:new boolean[]{true,false}) {
            var s=new StockRelay.Setting(low,high,fill);
            for(int n=-1;n<=15;n++)for(boolean before:new boolean[]{false,true}) {
                boolean expected=n>=0 && (n<=low?fill:n>=high?!fill:before);
                h.assertTrue(s.power(n,before)==expected,"Both edges inclusive and memory inside");
            }
            for(int i=-1;i<9;i++)s.edit(i);
        }
        h.succeed();
    }

    static void build(ServerLevel l,int guide,BlockPos base,Rotation turn) {
        var used=new HashSet<BlockPos>();
        if(guide==11) {
            l.setBlockAndUpdate(base.below(),Blocks.STONE.defaultBlockState());
            for(var d:Direction.Plane.HORIZONTAL)l.setBlockAndUpdate(base.relative(d),Blocks.STONE.defaultBlockState());
        }
        for(var part:ExampleLines.all().get(guide).parts()) {
            var at=part.at(base,turn);
            if(!used.add(at))throw new AssertionError("Overlapping alert layout");
            l.setBlockAndUpdate(at,part.state(turn));
            if(!part.matches(l.getBlockState(at),turn))throw new AssertionError("Wrong alert facing "+at);
        }
    }
    private static boolean lit(ServerLevel l,BlockPos p){return l.getBlockState(p).getValue(BlockStateProperties.LIT);}
    private static void drain(FluidTankBlockEntity tank,long amount) {
        try(var tx=Transaction.openOuter()){
            if(tank.storage.extract(WATER,amount,tx)!=amount)throw new AssertionError("Drain failed");
            tx.commit();
        }
    }

    @GameTest(structure=ROOM,maxTicks=150)
    public void bellRemembersAndLosesSensor(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        build(l,8,p,Rotation.CLOCKWISE_90);
        var relay=p.south(2);
        var bell=p.south(3);
        var tank=(FluidTankBlockEntity)l.getBlockEntity(p);
        long half=tank.storage.getCapacity()/2;
        h.runAfterDelay(8,()->{
            h.assertTrue(lit(l,relay) && lit(l,bell),"Empty tank activates the bell");
            for(var d:Direction.values())h.assertTrue(l.getSignal(relay,d)==(d==Direction.NORTH?15:0),"Output points south only");
            UtilityGameTests.fill(tank,WATER,half);
        });
        h.runAfterDelay(30,()->{
            h.assertTrue(lit(l,bell),"Climbing through the band holds power");
            UtilityGameTests.fill(tank,WATER,half);
        });
        h.runAfterDelay(55,()->{
            h.assertTrue(!lit(l,bell),"Full bank resets bell");
            drain(tank,half);
        });
        h.runAfterDelay(80,()->{
            h.assertTrue(!lit(l,bell),"Falling through the same band stays silent");
            drain(tank,half);
        });
        h.runAfterDelay(105,()->{
            h.assertTrue(lit(l,bell),"Rearmed after emptying");
            l.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
        });
        h.runAfterDelay(130,()->{
            h.assertTrue(!lit(l,bell) && l.getBlockState(relay).getValue(StockRelay.DIAL)==0,"Missing sensor is quiet");
            h.succeed();
        });
    }

    static StockRelay.Menu open(ServerPlayer player,BlockPos pos) {
        player.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+2.5,180,24);
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        player.gameMode.useItemOn(player,player.level(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
        return (StockRelay.Menu)player.containerMenu;
    }
    @GameTest(structure=ROOM,maxTicks=100)
    public void highStockAndAccess(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        build(l,9,p,Rotation.CLOCKWISE_180);
        var v=TestPlayers.survivor(h);
        var relay=p.west(2);
        var menu=open(v,relay);
        h.assertTrue(menu.clickMenuButton(v,4),"High mode");
        var box=(Container)l.getBlockEntity(p);
        for(int i=0;i<box.getContainerSize();i++)box.setItem(i,new ItemStack(Items.DIRT,64));
        h.runAfterDelay(5,()->{
            h.assertTrue(menu.clickMenuButton(v,7),"Full preset");
            var n=l.getBlockEntity(relay);
            var tag=n.saveWithoutMetadata(l.registryAccess());
            n.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),tag));
            menu.broadcastChanges();
            h.assertTrue(menu.settings().equals(new StockRelay.Setting(10,15,false)),"Limits and mode saved");
            v.snapTo(v.getX()+20,v.getY(),v.getZ(),0,0);
            h.assertFalse(menu.clickMenuButton(v,4),"Cannot operate remotely");
        });
        h.runAfterDelay(30,()->{
            h.assertTrue(lit(l,p.west(3)),"Green full indicator");
            box.clearContent();
        });
        h.runAfterDelay(55,()->{
            h.assertFalse(lit(l,p.west(3)),"Green resets");
            h.succeed();
        });
    }

    @GameTest(structure=ROOM,maxTicks=135)
    public void batteryAndAutomaticSpring(GameTestHelper h) {
        var l=h.getLevel();
        var a=h.absolutePos(P);
        var b=a.south(6);
        build(l,10,b,Rotation.COUNTERCLOCKWISE_90);
        var cell=(SimpleEnergyStorage)((MachineBlockEntity)l.getBlockEntity(b)).energyFor(null);
        build(l,11,a,Rotation.NONE);
        var pump=(ElectricPumpBlockEntity)l.getBlockEntity(a.above());
        pump.configure(new PumpControl(PumpControl.Mode.HIGH,false,62));
        ((SimpleEnergyStorage)((MachineBlockEntity)l.getBlockEntity(a.above().east())).energyFor(null)).setAmount(40000);
        var tank=(FluidTankBlockEntity)l.getBlockEntity(a.above().west(3));
        var relay=a.above().west();
        h.runAfterDelay(18,()->{
            h.assertTrue(lit(l,b.north(3)),"Empty cell lights red");
            cell.setAmount(cell.getCapacity());
            h.assertTrue(lit(l,relay) && tank.storage.amount>0,"Low bank starts actual pump and sends water");
            UtilityGameTests.fill(tank,WATER,tank.storage.getCapacity()-tank.storage.amount);
        });
        h.runAfterDelay(44,()->{
            h.assertTrue(!lit(l,b.north(3)),"Charged cell extinguishes warning");
            h.assertTrue(!lit(l,relay) && !pump.running(l),"Full bank cuts pump signal");
            drain(tank,tank.storage.amount/2);
        });
        h.runAfterDelay(70,()->{
            h.assertTrue(!lit(l,relay) && !pump.running(l),"No chatter after small draw");
            drain(tank,tank.storage.amount);
        });
        h.runAfterDelay(103,()->{
            h.assertTrue(lit(l,relay) && pump.running(l) && tank.storage.amount>0,"Automatic refill restarts");
            h.succeed();
        });
    }
}
