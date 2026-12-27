package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.*;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;

public final class LineGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(6,4,7);
    private static ServerPlayer operator(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        h.setBlock(P.south(2).below(),Blocks.STONE);
        var v=Vec3.atBottomCenterOf(h.absolutePos(P.south(2)));
        p.snapTo(v.x,v.y,v.z,180,24);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FactoryDiagnostics.DEBUGGER));
        return p;
    }
    private static MachineBlockEntity machine(GameTestHelper h,BlockPos at,MachineKind k,Direction d) {
        h.setBlock(at,JugcraftMachines.MACHINES.get(k).defaultBlockState().setValue(MachineBlock.FACING,d));
        return h.getBlockEntity(at,MachineBlockEntity.class);
    }
    private static IndustrialHeat.Node heat(GameTestHelper h,ServerPlayer p,BlockPos at,String kind,Direction d) {
        h.setBlock(at,IndustrialHeat.BLOCKS.get(kind).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,d));
        var node=h.getBlockEntity(at,IndustrialHeat.Node.class);
        node.owner=p.getUUID();
        return node;
    }
    private static void route(GameTestHelper h,ServerPlayer p,MachineBlockEntity m) {
        var menu=(MachineMenu)m.createMenu(2,p.getInventory(),p);
        p.containerMenu=menu;
        h.assertTrue(menu.clickMenuButton(p,SideConfig.Layout.RIGHT.button),"Set line direction");
        p.containerMenu=p.inventoryMenu;
    }

    private static void assemble(GameTestHelper h,ServerPlayer p,int page,BlockPos base,Rotation turn) {
        var used=new java.util.HashSet<BlockPos>();
        for(var part:ExampleLines.all().get(page).parts()) {
            var pos=part.at(base,turn);
            h.assertTrue(used.add(pos),"Distinct numbered positions");
            h.setBlock(pos,part.state(turn));
            h.assertTrue(part.matches(h.getBlockState(pos),turn),"Placed part agrees with guide");
            if(part.facing()!=null)h.assertFalse(part.matches(part.state(turn.getRotated(Rotation.CLOCKWISE_90)),turn),"Flags wrong orientation");
            if(h.getLevel().getBlockEntity(h.absolutePos(pos)) instanceof IndustrialHeat.Node node)node.owner=p.getUUID();
        }
    }
    @GameTest(structure=ROOM,maxTicks=220)
    public void rotatedCascade(GameTestHelper h) {
        var p=operator(h);
        // East becomes north. The two loads retain the exact charge from one batch.
        assemble(h,p,3,P,Rotation.COUNTERCLOCKWISE_90);
        h.assertTrue(LineSurvey.read(p,h.absolutePos(P.above().north()),Direction.NORTH,0)
                .faces().get(Direction.NORTH.ordinal()).tip().contains("Send Shaft"),"Guide identifies a shaft load");
        for(int stage=1;stage<=3;stage++) {
            int i=stage;
            h.runAfterDelay(i*6,()->enableStage(h,p,i));
        }
        var heater=h.getBlockEntity(P.above(3).south(),IndustrialHeat.Node.class);
        var steam=LineDispatch.open(h.getLevel(),h.absolutePos(P.above(2)));
        h.runAfterDelay(21,()->heater.setItem(0,new ItemStack(Items.COAL)));
        var tank=h.getBlockEntity(P,FluidTankBlockEntity.class);
        var bottom=h.getBlockEntity(P.above().north(2),MachineBlockEntity.class);
        var top=h.getBlockEntity(P.above(2).north(2),MachineBlockEntity.class);
        h.succeedWhen(()->{
            h.assertTrue(tank.storage.getAmount()==100*FluidNetworks.DROPLETS_PER_MB,"Recover all 100 mB at the bottom, got "+tank.storage.getAmount());
            h.assertTrue(top.energyFor(null).getAmount()==400 && bottom.energyFor(null).getAmount()==200,
                    "Separate shafts deliver 400 and 200 JE, got "+top.energyFor(null).getAmount()+" and "+bottom.energyFor(null).getAmount());
            var totals=steam.read().faces();
            h.assertTrue(totals.get(Direction.DOWN.ordinal()).droplets()==1000*FluidNetworks.DROPLETS_PER_MB
                    && totals.get(Direction.NORTH.ordinal()).rotation()==400,"Meter separates recovered steam and accepted shaft work");
            steam.close();
        });
    }
    private static void enableStage(GameTestHelper h,ServerPlayer p,int i) {
        var node=h.getBlockEntity(P.above(i),IndustrialHeat.Node.class);
        var menu=node.createMenu(1,p.getInventory(),p);
        p.containerMenu=menu;
        if(i==3) {
            h.assertTrue(menu.clickMenuButton(p,0),"Select superheated steam");
            node.input.fill(Fluids.WATER,100);
        }
        h.assertTrue(menu.clickMenuButton(p,1),"Enable this outlet");
        p.containerMenu=p.inventoryMenu;
    }

    @GameTest(structure=ROOM)
    public void countOnlyAcceptedCharge(GameTestHelper h) {
        var p=operator(h);
        var pos=h.absolutePos(P);
        var cell=machine(h,P,MachineKind.BATTERY_BOX,Direction.EAST);
        h.setBlock(P.east(),Juganism.Station.SMELTER.block);
        var supply=(SimpleEnergyStorage)cell.energyFor(null);
        var sink=h.getBlockEntity(P.east(),WorkshopEntity.class).energy();
        supply.setAmount(4096);
        ((BatteryEnergyStorage)supply).tickPolicy();
        sink.setAmount(sink.getCapacity()-5);
        var one=LineDispatch.open(h.getLevel(),pos);
        try(var two=LineDispatch.open(h.getLevel(),pos)) {
            for(int i=0;i<2;i++)EnergyNetworks.pushToNeighbors(h.getLevel(),pos,cell.energyFor(Direction.EAST),256,java.util.List.of(Direction.EAST));
            one.close();
            sink.setAmount(sink.getCapacity()-7);
            EnergyNetworks.pushToNeighbors(h.getLevel(),pos,cell.energyFor(Direction.EAST),256,java.util.List.of(Direction.EAST));
            h.assertTrue(one.read().faces().get(Direction.EAST.ordinal()).charge()==5,"Closed viewer saw only five accepted units");
            h.assertTrue(two.read().faces().get(Direction.EAST.ordinal()).charge()==12,"Second viewer remains independent");
            h.assertTrue(supply.getAmount()==4096-12,"Probes never spend charge or count attempted transfers");
        } finally {one.close();}
        h.succeed();
    }

    @GameTest(structure=ROOM,maxTicks=260)
    public void solarLayout(GameTestHelper h) {
        var p=operator(h);
        assemble(h,p,0,P,Rotation.CLOCKWISE_180);
        var cell=h.getBlockEntity(P.west(),io.github.jimbozoomer.jugcraft.juganism.EnergyCubeEntity.class);
        var load=h.getBlockEntity(P.west(2),WorkshopEntity.class);
        h.assertTrue(load.workshop==Juganism.Station.SMELTER.block,"The guide uses the craftable Energized Smelter");
        var trace=LineSurvey.read(p,cell.getBlockPos(),Direction.WEST,0);
        h.assertTrue(trace.faces().get(Direction.EAST.ordinal()).tip().contains("Receive JE")
                && trace.faces().get(Direction.WEST.ordinal()).tip().contains("Send JE"),"Rotated generator, cube and smelter agree on power flow");
        var ports=LineSurvey.read(p,load.getBlockPos(),Direction.EAST,0);
        h.assertTrue(ports.faces().get(Direction.EAST.ordinal()).tip().contains("Receive JE")
                && ports.faces().get(Direction.UP.ordinal()).here().contains("Items in")
                && ports.faces().get(Direction.DOWN.ordinal()).here().contains("Items out"),"Probe reads the live smelter ports");
        // Cover the generator so exactly one base batch must come from storage, even in daylight.
        h.setBlock(P.above(),Blocks.STONE);
        cell.energy().setAmount(10000);
        load.setItem(WorkshopEntity.INPUT,new ItemStack(Items.RAW_IRON));
        h.succeedWhen(()->{
            h.assertTrue(load.countItem(Items.IRON_INGOT)==1 && load.getItem(WorkshopEntity.INPUT).isEmpty(),"One raw iron smelted");
            h.assertTrue(cell.energy().getAmount()==0 && load.energy().getAmount()==0,"One ingot consumes exactly 10,000 JE");
        });
    }

    @GameTest(structure=ROOM,maxTicks=1400)
    public void coalToWire(GameTestHelper h) {
        var p=operator(h);
        assemble(h,p,2,P.west(3),Rotation.NONE);
        var source=h.getBlockEntity(P.west(3),IndustrialHeat.Node.class);
        var press=h.getBlockEntity(P.south(),MachineBlockEntity.class);
        var drawer=h.getBlockEntity(P.east().south(),MachineBlockEntity.class);
        var end=P.east(2).south();
        route(h,p,press);
        route(h,p,drawer);
        source.setItem(0,new ItemStack(Items.COAL,4));
        press.setItem(0,new ItemStack(Items.COPPER_INGOT));
        var report=LineSurvey.read(p,h.absolutePos(P.west()),Direction.EAST,0);
        h.assertTrue(report.faces().get(Direction.EAST.ordinal()).tip().contains("Send JE"),"Battery front feeds cable");
        h.assertTrue(report.faces().get(Direction.WEST.ordinal()).tip().contains("Receive JE"),"Rear receives Stirling power");
        var wire=BuiltInRegistries.ITEM.getValue(Jugcraft.id("copper_wire"));
        h.succeedWhen(()->{
            var store=(Container)h.getLevel().getBlockEntity(h.absolutePos(end));
            h.assertTrue(store.countItem(wire)==3,"One ingot reaches the barrel as three wires using only heat");
            h.assertTrue(press.isEmpty() && drawer.isEmpty() && source.getItem(0).getCount()<4,"Fuel consumed once, no retained products");
        });
    }

    @GameTest(structure=ROOM)
    public void reserveAndVisibility(GameTestHelper h) {
        var p=operator(h);
        var cell=machine(h,P,MachineKind.BATTERY_BOX,Direction.EAST);
        var energy=(BatteryEnergyStorage)cell.energyFor(null);
        cell.clickBatteryButton(21);
        energy.setAmount(40000);energy.tickPolicy();
        var pos=h.absolutePos(P);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos).add(0,0,.5),Direction.SOUTH,pos,false);
        h.assertTrue(LineMeter.visible(p,hit),"Probe can see the front of the block");
        energy.setAmount(56000);energy.tickPolicy();
        var report=LineSurvey.read(p,pos,Direction.EAST,0);
        h.assertTrue(report.state().getString().contains("Reserve") && report.remedy().getString().contains("60000"),"Show actual restart threshold");
        h.assertTrue(energy.getAmount()==56000 && !energy.aboveReserve(),"Observation does not spend charge or release latch");
        energy.setAmount(60000);energy.tickPolicy();
        h.assertTrue(LineSurvey.read(p,pos,Direction.EAST,0).state().getString().contains("available"),"Report resumes at 15 percent");
        h.setBlock(P.south(),Blocks.STONE);
        h.setBlock(P.south().above(),Blocks.STONE);
        h.assertFalse(LineMeter.visible(p,hit),"Opaque wall closes access");
        h.setBlock(P.south(),Blocks.AIR);
        h.setBlock(P.south().above(),Blocks.AIR);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        h.assertFalse(LineMeter.visible(p,hit),"Losing the probe closes access");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void pressureAndWrongFront(GameTestHelper h) {
        var p=operator(h);
        var hot=heat(h,p,P.west(),"electric_heat_generator",Direction.NORTH);
        var boiler=heat(h,p,P,"steam_generator",Direction.WEST);
        boiler.input.fill(Fluids.WATER,1);
        boiler.step(h.getLevel());
        h.assertTrue(HeatAdvice.read(boiler)==HeatAdvice.LINK && boiler.input.millibuckets()==1,"Bad alignment");
        h.setBlock(P.west(),hot.getBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.EAST));
        boiler.step(h.getLevel());
        h.assertTrue(HeatAdvice.read(boiler)==HeatAdvice.HEAT,"Aligned but cold");
        hot.heat=4;
        boiler.output.fill(IndustrialHeat.STEAM.fluid(),15200);
        boiler.step(h.getLevel());
        h.assertTrue(HeatAdvice.read(boiler)==HeatAdvice.PRESSURE && hot.heat==4 && boiler.input.millibuckets()==1,"Headroom preserved");
        h.succeed();
    }

    @GameTest(structure=ROOM,maxTicks=80)
    public void steamThroughPipe(GameTestHelper h) {
        var p=operator(h);
        var boiler=heat(h,p,P,"steam_generator",Direction.WEST);
        var turbine=heat(h,p,P.below(2),"steam_kinetic_generator",Direction.EAST);
        h.setBlock(P.below(),JugcraftFluids.BRONZE_FLUID_PIPE);
        boiler.output.fill(IndustrialHeat.STEAM.fluid(),100);
        boiler.step(h.getLevel());
        h.assertTrue(!boiler.sending() && boiler.output.millibuckets()==100,"Original outlet is passive");
        var menu=boiler.createMenu(1,p.getInventory(),p);
        h.assertFalse(menu.clickMenuButton(p,1),"Stale menu rejected");
        p.containerMenu=menu;
        h.assertTrue(menu.clickMenuButton(p,1) && boiler.sending(),"Enable auto outlet");
        p.containerMenu=p.inventoryMenu;
        h.assertTrue(boiler.saveWithoutMetadata(h.getLevel().registryAccess()).getBooleanOr("send_down",false),"Choice persists");
        h.setBlock(P.above(),Blocks.REDSTONE_BLOCK);
        boiler.step(h.getLevel());
        h.assertTrue(boiler.output.millibuckets()==100 && HeatAdvice.read(boiler)==HeatAdvice.SIGNAL,"Redstone pauses sending");
        h.setBlock(P.above(),Blocks.AIR);
        h.succeedWhen(()->{
            h.assertTrue(boiler.output.millibuckets()==0 && turbine.input.millibuckets()==0
                    && turbine.output.millibuckets()==10 && turbine.shaftCredit()==20,"100 steam becomes 10 water and 20 retained work");
            h.assertTrue(HeatAdvice.read(turbine)==HeatAdvice.CREDIT,"Specific disconnected shaft advice");
        });
    }

    @GameTest(structure=ROOM,maxTicks=75)
    public void pumpingFromBattery(GameTestHelper h) {
        var p=operator(h);
        assemble(h,p,1,P.below(),Rotation.NONE);
        var pump=h.getBlockEntity(P,ElectricPumpBlockEntity.class);
        var tank=h.getBlockEntity(P.above(),FluidTankBlockEntity.class);
        var cell=h.getBlockEntity(P.west(),MachineBlockEntity.class);
        h.assertTrue(LineSurvey.read(p,h.absolutePos(P),Direction.SOUTH,0).state().getString().contains("charge"),"Pump explains missing power");
        ((SimpleEnergyStorage)cell.energyFor(null)).setAmount(2000);
        h.succeedWhen(()->{
            var trace=LineSurvey.read(p,h.absolutePos(P),Direction.SOUTH,0);
            h.assertTrue(tank.storage.getAmount()>0 && pump.deliveryMb()>0 && trace.state().getString().equals("Pumping"),"Actual delivery reaches tank");
            h.assertTrue(trace.gauges().get(3).value()==pump.deliveryMb(),"Meter reads real stroke");
        });
    }
}
