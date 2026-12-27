package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.*;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;

public final class LineReview implements FabricClientGameTest {
    private static final BlockPos P=new BlockPos(0,130,0);
    private static void check(boolean ok,String why) {if(!ok)throw new AssertionError(why);}
    private static void press(ClientGameTestContext c,String label) {
        c.runOnClient(mc->{
            var key=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(b->b.visible && b.active && b.getMessage().getString().contains(label))
                    .min(java.util.Comparator.comparingInt(b->b.getMessage().getString().length())).orElseThrow();
            key.onPress(new KeyEvent(257,0,0));
        });
        c.waitTicks(5);
    }
    private static void shot(ClientGameTestContext c,String name) {
        c.runOnClient(mc->mc.gui.toastManager().clear());
        c.waitTicks(4);
        c.takeScreenshot("line_"+name);
    }
    private static void photo(ClientGameTestContext c,TestSingleplayerContext w,String name,String view) {
        w.getServer().runCommand("tp @p "+view);
        c.waitTicks(12);
        w.getConnection().waitForChunksRender();
        shot(c,name);
    }
    private static void housings(ClientGameTestContext c,TestSingleplayerContext w) {
        var server=w.getServer();
        server.runCommand("time set 1000");
        server.runCommand("weather clear");
        server.runCommand("fill -8 130 -3 8 135 6 air");
        server.runCommand("fill -6 130 -2 6 133 -2 minecraft:deepslate_tiles");
        server.runCommand("fill -5 130 -1 5 130 -1 minecraft:polished_andesite");
        server.runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            var l=p.level();
            String[] order={"solid_heat_generator","electric_heat_generator","fluid_heat_generator","radioisotope_heat_generator",
                "liquid_heat_exchanger","steam_generator","steam_kinetic_generator","manual_kinetic_generator","electric_kinetic_generator",
                "wind_kinetic_generator","water_kinetic_generator","radioisotope_generator","stirling_generator","stirling_kinetic_generator"};
            for(int i=0;i<order.length;i++) {
                var at=P.offset(i%7-3,1+i/7,-1);
                l.setBlockAndUpdate(at,IndustrialHeat.BLOCKS.get(order[i]).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.SOUTH));
                var n=(IndustrialHeat.Node)l.getBlockEntity(at);
                n.owner=p.getUUID();
                if(i==0)n.setItem(0,new ItemStack(Items.COAL));
                if(i==1)n.energy.setAmount(8000);
            }
            for(int x:new int[]{-4,4}) {
                l.setBlockAndUpdate(P.offset(x,1,-1),Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                l.setBlockAndUpdate(P.offset(x,2,-1),Blocks.LANTERN.defaultBlockState());
            }
        });
        c.getInput().pressKey(o->o.keyToggleGui);
        try {
            photo(c,w,"fourteen","0.5 130 4.4 180 -4");
            photo(c,w,"heater","-1.5 130 1.0 165 2");
            photo(c,w,"steam","3.9 130 1.1 151 4");
            server.runCommand("setblock 4 131 1 minecraft:barrier");
            photo(c,w,"covers","4.5 132 1.5 142 30");
        } finally {c.getInput().pressKey(o->o.keyToggleGui);}
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -8 129 -8 8 129 8 minecraft:stone_bricks");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("setblock 6 128 -5 minecraft:stone");
            server.runOnServer(s->{
                var l=s.overworld();
                for(int page=0;page<2;page++) {
                    BlockPos base=page==0?P.offset(-6,0,-5):P.offset(6,-1,-5);
                    for(var part:ExampleLines.all().get(page).parts())
                        l.setBlockAndUpdate(part.at(base,Rotation.NONE),part.state(Rotation.NONE));
                }
                var smelter=(WorkshopEntity)l.getBlockEntity(P.offset(-4,0,-5));
                smelter.setItem(WorkshopEntity.INPUT,new ItemStack(Items.RAW_IRON));
            });
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var l=p.level();
                l.setBlockAndUpdate(P,JugcraftMachines.MACHINES.get(MachineKind.BATTERY_BOX).defaultBlockState().setValue(MachineBlock.FACING,Direction.EAST));
                l.setBlockAndUpdate(P.east(),JugcraftMachines.COPPER_CABLE.defaultBlockState());
                l.setBlockAndUpdate(P.west(),IndustrialHeat.BLOCKS.get("stirling_generator").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.WEST));
                var cell=(MachineBlockEntity)l.getBlockEntity(P);
                cell.clickBatteryButton(21);
                ((SimpleEnergyStorage)cell.energyFor(null)).setAmount(39000);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FactoryDiagnostics.DEBUGGER));
            });
            w.getConnection().waitForChunksRender();
            c.getInput().holdKey(o->o.keyShift);
            c.waitTicks(6);
            c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(P).add(0,0,.5),Direction.SOUTH,P,false)));
            c.waitForScreen(LineMeterScreen.class);
            c.getInput().releaseKey(o->o.keyShift);
            c.waitTicks(15);
            c.runOnClient(mc->{
                var sample=((LineMeter)mc.player.containerMenu).latest();
                check(sample!=null && sample.state().getString().contains("Reserve"),"Live battery policy");
            });
            press(c,"East");
            shot(c,"joint");
            press(c,"Stored amounts");
            for(int i=0;i<23;i++) {
                int amount=39000+(i<14?i*1550:21700-(i-14)*720);
                server.runOnServer(s->((SimpleEnergyStorage)((MachineBlockEntity)s.overworld().getBlockEntity(P)).energyFor(null)).setAmount(amount));
                c.waitTicks(10);
            }
            c.runOnClient(mc->check(((LineMeter)mc.player.containerMenu).latest().state().getString().contains("available"),"Live reserve latch released"));
            shot(c,"history");
            server.runOnServer(s->s.overworld().setBlockAndUpdate(P.east(2),
                    Juganism.Station.SMELTER.block.defaultBlockState()));
            c.waitTicks(28);
            press(c,"Sent here");
            c.runOnClient(mc->{
                var s=((LineMeter)mc.player.containerMenu).latest().sent();
                check(s.faces().get(Direction.EAST.ordinal()).charge()>0 && s.faces().get(Direction.WEST.ordinal()).charge()==0,
                    "Only the loaded side reports real deliveries");
            });
            shot(c,"sent");
            server.runCommand("setblock 0 131 2 minecraft:stone");
            server.runCommand("setblock 0 130 2 minecraft:stone");
            c.waitTicks(20);
            c.runOnClient(mc->check(mc.gui.screen()==null,"Losing line of sight closes the meter"));
            server.runCommand("fill 0 130 2 0 131 2 minecraft:air");
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var l=p.level();
                l.removeBlock(P.west(),false);
                l.setBlockAndUpdate(P,IndustrialHeat.BLOCKS.get("steam_generator").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.WEST));
                var node=(IndustrialHeat.Node)l.getBlockEntity(P);
                node.owner=p.getUUID();
                node.input.fill(Fluids.WATER,10000);
                node.output.fill(IndustrialHeat.STEAM.fluid(),15200);
                p.getInventory().setItem(1,new ItemStack(io.github.jimbozoomer.jugcraft.logistics.JugcraftLogistics.BRASS_WRENCH));
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            });
            c.waitTicks(6);
            c.runOnClient(mc->{
                check(mc.player.getMainHandItem().isEmpty(),"Empty hand");
                mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(P).add(0,0,.5),Direction.SOUTH,P,false));
            });
            c.waitForScreen(IndustrialHeatScreen.class);
            c.waitTicks(6);
            shot(c,"boiler");
            press(c,"Outlet");
            server.runOnServer(s->check(((IndustrialHeat.Node)s.overworld().getBlockEntity(P)).sending(),"Auto outlet button reaches server"));
            press(c,"How it works");
            shot(c,"instructions");
            c.runOnClient(mc->mc.gui.screen().onClose());
            c.waitTicks(4);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(InteractionHand.MAIN_HAND,p.getInventory().removeItem(1,1));
            });
            c.waitTicks(5);
            c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(P).add(0,0,.5),Direction.SOUTH,P,false)));
            c.waitTicks(6);
            server.runOnServer(s->{
                var node=(IndustrialHeat.Node)s.overworld().getBlockEntity(P);
                check(node.facing()==Direction.NORTH && node.sending() && node.input.millibuckets()==10000
                        && node.output.millibuckets()==15200,"Wrench turns boiler in place and keeps settings and both fluids");
                s.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FactoryDiagnostics.DEBUGGER));
            });
            server.runCommand("tp @p 0.5 130 4.5 180 -80");
            c.waitTicks(10);
            c.runOnClient(mc->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND));
            c.waitForScreen(LinePlans.class);
            press(c,"Sun");
            press(c,"Start + test");
            shot(c,"sun_smelter");
            press(c,"Steam");
            press(c,"+");
            press(c,"Next");
            shot(c,"diagram");
            press(c,"Start + test");
            shot(c,"startup");
            press(c,"Coal to wire");
            press(c,"Turn 90");
            shot(c,"rotated");
            for(int i=0;i<3;i++)press(c,"Turn 90");
            press(c,"Pin at my feet");
            shot(c,"wire");
            press(c,"Parts");
            shot(c,"parts");
            press(c,"Battery");
            c.waitForScreen(BuildListScreen.class);
            c.runOnClient(mc->mc.gui.screen().onClose());
            c.waitForScreen(LineParts.class);
            press(c,"Back");
            press(c,"Done");
            server.runOnServer(s->{
                var l=s.overworld();
                var parts=ExampleLines.all().get(2).parts();
                for(int i=0;i<4;i++)l.setBlockAndUpdate(parts.get(i).at(P.south(4),Rotation.NONE),
                    parts.get(i).state(i==2?Rotation.CLOCKWISE_180:Rotation.NONE));
            });
            photo(c,w,"outline","2.5 130 8.3 180 16");
            c.runOnClient(mc->check(mc.level.getBlockState(P.south(4).east(4)).isAir(),"Pin never places a missing cable"));
            server.runOnServer(s->{
                var l=s.overworld();
                var load=(WorkshopEntity)l.getBlockEntity(P.offset(-4,0,-5));
                check(load.countItem(Items.IRON_INGOT)==1 && load.getItem(WorkshopEntity.INPUT).isEmpty(),
                        "Daylight alone smelts iron through the Basic Energy Cube");
                var tank=(io.github.jimbozoomer.jugcraft.fluid.FluidTankBlockEntity)l.getBlockEntity(P.offset(6,1,-5));
                check(tank.storage.getAmount()>0 && l.getFluidState(P.offset(6,-1,-5)).isSource(),
                        "Daylight drives the pump and the spring remains");
            });
            housings(c,w);
        }
    }
}
